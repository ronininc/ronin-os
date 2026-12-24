package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.OutputConfiguration;
import android.hardware.camera2.params.SessionConfiguration;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Size;
import android.view.OrientationEventListener;
import android.view.Surface;
import android.view.SurfaceHolder;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.function.Consumer;

/**
 * One opening of one camera: a live view for the owner and, about every 400 ms, one small upright
 * frame into {@link LookFrames}. It keeps frames in memory only and has no way to send or save them.
 */
final class LookCamera {
    private final CameraManager manager;
    private final String id;
    private final boolean front, focuses;
    private final int sensor, display;
    private final Size picture, live;
    private final LookFrames frames;
    private final Consumer<String> lost;
    private final OrientationEventListener holding;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final HandlerThread thread = new HandlerThread("Look and talk camera");
    private final Handler worker;
    private volatile int held;
    private volatile boolean closed;
    // Used on the worker only.
    private boolean opening;
    private Runnable whenOff;
    private CameraDevice device;
    private ImageReader reader;

    /** Null when this phone has no such camera or it offers no picture within 1280 px. */
    static LookCamera find(Activity activity, boolean front, LookFrames frames, Consumer<String> lost) throws CameraAccessException {
        var manager = activity.getSystemService(CameraManager.class);
        String id = id(manager, front);
        if (id == null) return null;
        var about = manager.getCameraCharacteristics(id);
        var map = about.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        if (map == null) return null;
        Size[] pictures = map.getOutputSizes(ImageFormat.YUV_420_888), views = map.getOutputSizes(SurfaceHolder.class);
        int best = LookPixels.pick(pairs(pictures));
        if (best < 0) return null;
        int same = LookPixels.sameShape(pairs(views), pictures[best].getWidth(), pictures[best].getHeight());
        return new LookCamera(activity, manager, id, front, about, pictures[best], same < 0 ? pictures[best] : views[same],
                frames, lost);
    }

    static boolean has(Activity activity, boolean front) {
        try { return id(activity.getSystemService(CameraManager.class), front) != null; }
        catch (CameraAccessException | RuntimeException unavailable) { return false; }
    }

    private static String id(CameraManager manager, boolean front) throws CameraAccessException {
        if (manager == null) return null;
        for (String id : manager.getCameraIdList()) {
            var about = manager.getCameraCharacteristics(id);
            Integer facing = about.get(CameraCharacteristics.LENS_FACING);
            int[] can = about.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
            if (facing != null && facing == (front ? CameraMetadata.LENS_FACING_FRONT : CameraMetadata.LENS_FACING_BACK)
                    && has(can, CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE)) return id;
        }
        return null;
    }

    private LookCamera(Activity activity, CameraManager manager, String id, boolean front, CameraCharacteristics about,
                       Size picture, Size live, LookFrames frames, Consumer<String> lost) {
        this.manager = manager; this.id = id; this.front = front;
        this.picture = picture; this.live = live;
        this.frames = frames; this.lost = lost;
        Integer angle = about.get(CameraCharacteristics.SENSOR_ORIENTATION);
        sensor = angle == null ? 0 : angle;
        focuses = has(about.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES), CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
        int rotation = activity.getDisplay() == null ? Surface.ROTATION_0 : activity.getDisplay().getRotation();
        display = rotation * 90;
        held = LookPixels.heldFromDisplay(rotation);
        holding = new OrientationEventListener(activity, SensorManager.SENSOR_DELAY_NORMAL) {
            @Override public void onOrientationChanged(int degrees) { held = LookPixels.held(degrees, held); }
        };
        thread.start();
        worker = new Handler(thread.getLooper());
    }

    Size live() { return live; }
    /** Width over height of the live view as it stands on the screen. */
    float shape() {
        boolean sideways = (sensor + display) % 180 != 0;
        return sideways ? live.getHeight() / (float) live.getWidth() : live.getWidth() / (float) live.getHeight();
    }

    /** Call once, when the live view's surface has the size of {@link #live()}. */
    void start(Surface view) {
        holding.enable();
        worker.post(() -> {
            if (closed) return;
            try {
                reader = ImageReader.newInstance(picture.getWidth(), picture.getHeight(), ImageFormat.YUV_420_888, 3);
                reader.setOnImageAvailableListener(this::frame, worker);
                opening = true;
                manager.openCamera(id, new CameraDevice.StateCallback() {
                    @Override public void onOpened(CameraDevice opened) {
                        opening = false; device = opened;
                        if (closed) release(); else session(view);
                    }
                    @Override public void onDisconnected(CameraDevice gone) {
                        opening = false; device = gone;
                        stop("Another app is using the camera");
                    }
                    @Override public void onError(CameraDevice broken, int code) {
                        opening = false; device = broken;
                        stop(code == ERROR_CAMERA_DISABLED ? "The camera is turned off on this phone"
                                : code == ERROR_CAMERA_IN_USE || code == ERROR_MAX_CAMERAS_IN_USE ? "Another app is using the camera"
                                : "The camera stopped working");
                    }
                }, worker);
            } catch (CameraAccessException | RuntimeException refused) {
                opening = false;
                stop("The camera could not be opened");
            }
        });
    }

    private void session(Surface view) {
        try {
            var outputs = List.of(new OutputConfiguration(view), new OutputConfiguration(reader.getSurface()));
            device.createCaptureSession(new SessionConfiguration(SessionConfiguration.SESSION_REGULAR, outputs, worker::post,
                    new CameraCaptureSession.StateCallback() {
                        @Override public void onConfigured(CameraCaptureSession session) {
                            if (closed || device == null) return;
                            try {
                                var request = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                                request.addTarget(view);
                                request.addTarget(reader.getSurface());
                                if (focuses) request.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                                session.setRepeatingRequest(request.build(), null, worker);
                            } catch (CameraAccessException | RuntimeException failed) {
                                stop("The camera could not start");
                            }
                        }
                        @Override public void onConfigureFailed(CameraCaptureSession session) { stop("The camera could not start"); }
                    }));
        } catch (CameraAccessException | RuntimeException failed) {
            stop("The camera could not start");
        }
    }

    private void frame(ImageReader source) {
        if (reader == null) return;
        try (var image = source.acquireLatestImage()) {
            long now = SystemClock.elapsedRealtime();
            if (image == null || !frames.due(now)) return;
            var parts = image.getPlanes();
            var planes = new LookPixels.Plane[parts.length];
            for (int i = 0; i < parts.length; i++)
                planes[i] = new LookPixels.Plane(parts[i].getBuffer(), parts[i].getRowStride(), parts[i].getPixelStride());
            // The pixels themselves are turned upright, so the JPEG needs no tag and carries no other data.
            var up = LookPixels.upright(planes, image.getWidth(), image.getHeight(), LookPixels.turn(sensor, held, front));
            double sharpness = LookFrames.sharpness(up.nv21(), up.width(), up.height());
            var jpeg = new ByteArrayOutputStream(256 * 1024);
            if (new YuvImage(up.nv21(), ImageFormat.NV21, up.width(), up.height(), null)
                    .compressToJpeg(new Rect(0, 0, up.width(), up.height()), LookFrames.JPEG_QUALITY, jpeg))
                frames.add(new LookFrames.Frame(now, jpeg.toByteArray(), sharpness));
        } catch (RuntimeException skipped) {
            // One lost frame. If every frame is lost, the owner is told at the next spoken command.
        }
    }

    /** Turns the camera off and drops every frame, at any moment. {@code whenOff} runs once it is really off. */
    void close(Runnable whenOff) {
        boolean queued = false;
        if (!closed) {
            closed = true;
            frames.close();
            holding.disable();
            queued = worker.post(() -> { if (whenOff != null) this.whenOff = whenOff; release(); });
        }
        // It had already stopped by itself, so nobody else would answer.
        if (!queued && whenOff != null) main.post(whenOff);
    }

    private void stop(String why) {
        boolean told = closed;
        close(null);
        release();
        if (!told) main.post(() -> lost.accept(why));
    }

    private void release() {
        // While Android is still opening the camera there is nothing to close yet; its answer comes back here.
        if (opening) return;
        if (device != null) { device.close(); device = null; }
        if (reader != null) { reader.close(); reader = null; }
        thread.quitSafely();
        if (whenOff != null) { main.post(whenOff); whenOff = null; }
    }

    private static boolean has(int[] values, int wanted) {
        if (values != null) for (int value : values) if (value == wanted) return true;
        return false;
    }
    private static int[][] pairs(Size[] sizes) {
        if (sizes == null) return new int[0][];
        var out = new int[sizes.length][];
        for (int i = 0; i < sizes.length; i++) out[i] = new int[]{sizes[i].getWidth(), sizes[i].getHeight()};
        return out;
    }
}
