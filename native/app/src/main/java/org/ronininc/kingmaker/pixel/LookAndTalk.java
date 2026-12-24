package org.ronininc.kingmaker.pixel;

import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraAccessException;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.Consumer;

/**
 * The live camera beside the orb. It opens only from its own button and wears a red mark for as long
 * as it is on. It hands the chosen frame to a spoken command and never sends or saves anything itself.
 */
final class LookAndTalk {
    /** The screen stays awake for the camera, so a camera nobody talks to turns itself off. */
    private static final long UNUSED_MS = 180_000;
    private static final int RED = 0xffff4d4d;
    private final AssistantActivity home;
    private final FrameLayout field;
    private final View orb;
    private final FrameLayout.LayoutParams resting; // the orb while the camera is closed
    private final ViewGroup.LayoutParams share;     // and the usual share of the screen around it
    private final Button button;
    private final Runnable opened;
    private final Consumer<String> closed;
    private final Runnable unused = () -> close("Camera closed after 3 minutes without a question");
    private FrameLayout stage;
    private TextView mark, note;
    private SurfaceView view;
    private LookCamera camera;
    private LookFrames frames;
    private boolean front;
    private int orientation;

    LookAndTalk(AssistantActivity home, FrameLayout field, View orb, Runnable wanted, Runnable opened, Consumer<String> closed) {
        this.home = home; this.field = field; this.orb = orb; this.opened = opened; this.closed = closed;
        resting = new FrameLayout.LayoutParams((FrameLayout.LayoutParams) orb.getLayoutParams());
        share = field.getLayoutParams();
        button = home.iconButton("Open the camera and talk about what it sees", RoninIcons.Glyph.LOOK, wanted);
        if (!home.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) button.setVisibility(View.GONE);
        field.addView(button, new FrameLayout.LayoutParams(dp(52), dp(52), Gravity.END | Gravity.CENTER_VERTICAL));
        field.addOnLayoutChangeListener((v, left, top, right, bottom, ol, ot, or, ob) -> {
            if (right - left != or - ol || bottom - top != ob - ot) field.post(this::place);
        });
    }

    boolean isOpen() { return stage != null; }
    /** The open camera's recent frames, or null while the camera is closed. */
    LookFrames frames() { return frames; }

    /** Only after a tap on the camera button and Android's own permission. */
    void open() {
        if (isOpen()) return;
        front = !LookCamera.has(home, false);
        orientation = home.getRequestedOrientation();
        // Turning the phone would rebuild this screen and close the camera. Pictures are upright either way.
        home.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
        stage = new FrameLayout(home);
        stage.setKeepScreenOn(true);
        stage.setAccessibilityPaneTitle("The camera is on"); // A screen reader says it as the live view appears.
        var border = new GradientDrawable();
        border.setStroke(dp(3), RED);
        stage.setForeground(border);
        mark = label();
        mark.setContentDescription("The camera is on");
        mark.setMaxLines(1);
        var on = new SpannableString("●  CAMERA ON");
        on.setSpan(new ForegroundColorSpan(RED), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        mark.setText(on);
        mark.setPadding(dp(10), dp(6), dp(12), dp(6));
        mark.setBackground(home.surface(0xf0200507, RED, 16));
        place(mark, -2, -2, Gravity.TOP | Gravity.START);
        var close = home.iconButton("Close the camera", RoninIcons.Glyph.CLOSE, () -> close(null));
        place(close, dp(48), dp(48), Gravity.TOP | Gravity.END);
        if (LookCamera.has(home, !front)) {
            var flip = home.iconButton("Flip the camera", RoninIcons.Glyph.FLIP, this::flip);
            place(flip, dp(48), dp(48), Gravity.TOP | Gravity.END);
            ((FrameLayout.LayoutParams) flip.getLayoutParams()).topMargin = dp(64);
        }
        note = label();
        note.setPadding(dp(12), dp(9), dp(12), dp(9));
        note.setBackground(home.surface(0xe6101013, 0xff55534e, 16));
        note.setEllipsize(TextUtils.TruncateAt.END);
        place(note, -1, -2, Gravity.BOTTOM);
        field.addView(stage, 0, new FrameLayout.LayoutParams(0, 0));
        button.setVisibility(View.GONE);
        makeRoom();
        used();
        start();
        if (isOpen()) opened.run();
    }

    private void start() {
        frames = new LookFrames();
        LookCamera[] self = new LookCamera[1];
        try {
            self[0] = LookCamera.find(home, front, frames, why -> { if (camera == self[0]) close(why); });
        } catch (CameraAccessException | RuntimeException unavailable) { self[0] = null; }
        var next = camera = self[0];
        if (next == null) { close("No usable camera on this phone"); return; }
        view = new SurfaceView(home);
        view.getHolder().setFixedSize(next.live().getWidth(), next.live().getHeight());
        view.getHolder().addCallback(new SurfaceHolder.Callback() {
            private boolean started;
            @Override public void surfaceCreated(SurfaceHolder holder) {}
            @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
                if (started || camera != next || width != next.live().getWidth() || height != next.live().getHeight()) return;
                started = true;
                next.start(holder.getSurface());
            }
            @Override public void surfaceDestroyed(SurfaceHolder holder) { if (camera == next) close(null); }
        });
        view.setContentDescription(front ? "Live view of the front camera" : "Live view of the rear camera");
        stage.addView(view, 0, new FrameLayout.LayoutParams(-1, -1));
        place();
    }

    /** Many phones allow one open camera, so the other one waits until this one is off. */
    private void flip() {
        if (!isOpen() || camera == null) return;
        used();
        var last = camera;
        camera = null; frames = null;
        stage.removeView(view);
        front = !front;
        last.close(() -> { if (isOpen() && camera == null) start(); });
    }

    /** Turns the camera off and drops its frames. {@code why} is null when the owner closed it or left. */
    void close(String why) {
        if (!isOpen()) return;
        field.removeCallbacks(unused);
        var last = camera;
        camera = null; frames = null;
        if (last != null) last.close(null);
        field.removeView(stage);
        stage = null; mark = null; note = null; view = null;
        orb.setLayoutParams(new FrameLayout.LayoutParams(resting));
        field.setLayoutParams(share);
        button.setVisibility(View.VISIBLE);
        home.setRequestedOrientation(orientation);
        closed.accept(why);
    }

    /** Words over the live view, because the typing panel with its status line stays shut. */
    void note(String text) { note(text, null); }
    void note(String text, Runnable open) {
        if (!isOpen()) return;
        note.setText(text);
        note.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
        note.setOnClickListener(open == null ? null : v -> open.run());
        note.setClickable(open != null);
    }

    /** The owner spoke or got an answer: keep the camera for another while. */
    void used() {
        field.removeCallbacks(unused);
        if (isOpen()) field.postDelayed(unused, UNUSED_MS);
    }

    /** On a phone held sideways the rows under the orb leave almost no height, so they make way until the camera closes. */
    private void makeRoom() {
        var rows = (View) field.getParent();
        int room = rows.getHeight() - rows.getPaddingBottom() - field.getTop();
        if (field.getHeight() < dp(260) && room > field.getHeight())
            field.setLayoutParams(new LinearLayout.LayoutParams(-1, room));
    }

    /** The orb goes under or beside the live view, whichever leaves the picture larger. */
    private void place() {
        int width = field.getWidth(), height = field.getHeight();
        if (width == 0 || height == 0) return;
        button.setTranslationY(Math.min(resting.height * .36f, Math.max(0, height / 2f - dp(66))));
        if (!isOpen() || camera == null) return;
        float shape = camera.shape();
        int small = Math.max(dp(84), Math.min(dp(132), Math.min(width, height) / 3)), caption = dp(40);
        int above = Math.min(width, Math.round((height - caption - small - dp(6)) * shape));
        int left = Math.min(width - small - dp(12), Math.round((height - caption) * shape));
        boolean beside = left > above;
        int w = Math.max(dp(1), Math.max(left, above)), h = Math.round(w / shape);
        stage.setLayoutParams(new FrameLayout.LayoutParams(w, h, Gravity.TOP | (beside ? Gravity.START : Gravity.CENTER_HORIZONTAL)));
        mark.setTextSize(13);
        shrink(mark, w - dp(108), mark.getPaint().measureText(mark.getText().toString()));
        int under = Math.max(dp(36), h - dp(150)); // what the two buttons leave
        note.setTextSize(15);
        shrink(note, under, 2 * note.getLineHeight());
        note.setMaxLines(Math.max(2, Math.min(5, under / note.getLineHeight())));
        var size = new FrameLayout.LayoutParams(small, small, beside ? Gravity.END | Gravity.CENTER_VERTICAL : Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        if (!beside) size.bottomMargin = caption;
        orb.setLayoutParams(size);
    }

    /** Large text in a small view gets a little smaller, so nothing ever covers the mark or a button. */
    private static void shrink(TextView text, float room, float needed) {
        if (room > 0 && needed > room) text.setTextSize(TypedValue.COMPLEX_UNIT_PX, text.getTextSize() * room / needed);
    }
    private void place(View child, int width, int height, int gravity) {
        var size = new FrameLayout.LayoutParams(width, height, gravity);
        size.setMargins(dp(10), dp(10), dp(10), dp(10));
        stage.addView(child, size);
    }
    private TextView label() {
        var text = new TextView(home);
        text.setTextColor(0xfff6f4ef);
        return text;
    }
    private int dp(int value) { return Math.round(value * home.getResources().getDisplayMetrics().density); }
}
