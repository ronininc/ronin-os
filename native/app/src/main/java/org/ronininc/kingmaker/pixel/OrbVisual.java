package org.ronininc.kingmaker.pixel;

import android.content.Context;
import android.graphics.ImageDecoder;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.AtomicFile;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;

final class OrbVisual {
    private OrbVisual() {}
    private static final int MAX_BYTES = 16 * 1024 * 1024;
    private static final int MAX_DISPLAY = 768;
    private static File local(Context context) { return new File(context.getFilesDir(), "orb-visual"); }
    private static Drawable decode(ImageDecoder.Source source) throws IOException {
        return ImageDecoder.decodeDrawable(source, (decoder, info, ignored) -> {
            int w = info.getSize().getWidth(), h = info.getSize().getHeight();
            if (w <= 0 || h <= 0 || ((long) w) * h > 64_000_000L)
                throw new IllegalArgumentException("Image is too large");
            float scale = Math.min(1f, MAX_DISPLAY / (float)Math.max(w, h));
            decoder.setTargetSize(Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)));
        });
    }
    static long revision(Context context) { return local(context).lastModified(); }
    static Drawable load(Context context) {
        var file = local(context);
        if (!file.exists() || file.length() > MAX_BYTES) return null;
        try { return decode(ImageDecoder.createSource(file)); }
        catch (IOException | IllegalArgumentException ex) { return null; }
    }
    static Drawable select(Context context, Uri uri) throws IOException {
        if (!"content".equals(uri.getScheme())) throw new IOException("Not a picked image");
        byte[] bytes;
        try (var in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("No image selected");
            bytes = in.readNBytes(MAX_BYTES + 1);
        }
        if (bytes.length == 0 || bytes.length > MAX_BYTES) throw new IOException("Image exceeds 16 MB");
        Drawable result = decode(ImageDecoder.createSource(ByteBuffer.wrap(bytes)));
        var file = new AtomicFile(local(context));
        var out = file.startWrite();
        try {
            out.write(bytes);
            file.finishWrite(out);
        } catch (IOException ex) {
            file.failWrite(out);
            throw ex;
        }
        return result;
    }
    static void reset(Context context) { new AtomicFile(local(context)).delete(); }
}
