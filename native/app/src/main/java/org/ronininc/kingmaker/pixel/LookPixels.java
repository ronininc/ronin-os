package org.ronininc.kingmaker.pixel;

import java.nio.ByteBuffer;

/** Which way is up, which size to ask the camera for, and an upright copy of a frame. No Android imports. */
final class LookPixels {
    /** Same meaning as android.media.Image.Plane. */
    record Plane(ByteBuffer bytes, int rowStride, int pixelStride) {}
    /** NV21: brightness, then red and blue differences in pairs at half size. */
    record Picture(byte[] nv21, int width, int height) {}
    /** Android promises a live view and pictures at the same time only up to this size. */
    private static final int LIVE_LONGEST = 1920, LIVE_SHORTEST = 1080;

    private LookPixels() {}

    /** Nearest quarter turn. A phone lying flat reports no angle, so the last known way up stays. */
    static int held(int degrees, int last) { return degrees < 0 ? last : (degrees + 45) / 90 * 90 % 360; }

    /** Display.getRotation() is the turn of the drawing, opposite to the turn of the phone. */
    static int heldFromDisplay(int rotation) { return (4 - rotation) % 4 * 90; }

    /** Clockwise degrees that make the sensor's picture upright. */
    static int turn(int sensor, int held, boolean front) { return (sensor + (front ? -held : held) + 360) % 360; }

    /** Index of the largest size whose longest side is within the picture contract, or -1. */
    static int pick(int[][] sizes) {
        int best = -1;
        if (sizes != null) for (int i = 0; i < sizes.length; i++) {
            if (Math.max(sizes[i][0], sizes[i][1]) > LookFrames.LONGEST_SIDE) continue;
            if (best < 0 || area(sizes[i]) > area(sizes[best])) best = i;
        }
        return best;
    }

    /** Index of a live view size with the picture's shape, so the owner sees exactly what is sent, or -1. */
    static int sameShape(int[][] sizes, int width, int height) {
        int best = -1;
        if (sizes != null) for (int i = 0; i < sizes.length; i++) {
            int w = sizes[i][0], h = sizes[i][1];
            if (w == width && h == height) return i;
            if (Math.max(w, h) > LIVE_LONGEST || Math.min(w, h) > LIVE_SHORTEST
                    || Math.abs((long) w * height - (long) h * width) * 50 > (long) h * width) continue;
            if (best < 0 || area(sizes[i]) > area(sizes[best])) best = i;
        }
        return best;
    }

    /** Copy camera planes (Y, U, V) into one upright NV21 picture, turned clockwise by a quarter turn or none. */
    static Picture upright(Plane[] planes, int sourceWidth, int sourceHeight, int turn) {
        int width = sourceWidth & ~1, height = sourceHeight & ~1;
        if (width < 2 || height < 2 || planes.length != 3) throw new IllegalArgumentException("Camera frame");
        byte[] out = new byte[width * height * 3 / 2];
        copy(planes[0], width, height, turn, out, 0, 1);
        copy(planes[2], width / 2, height / 2, turn, out, width * height, 2);
        copy(planes[1], width / 2, height / 2, turn, out, width * height + 1, 2);
        boolean sideways = turn == 90 || turn == 270;
        return new Picture(out, sideways ? height : width, sideways ? width : height);
    }

    private static void copy(Plane plane, int width, int height, int turn, byte[] out, int base, int gap) {
        var from = plane.bytes().duplicate();
        byte[] row = new byte[(width - 1) * plane.pixelStride() + 1];
        for (int y = 0; y < height; y++) {
            from.position(y * plane.rowStride());
            from.get(row);
            // Where this row's first value lands, and how far on each next value goes.
            int first, step;
            switch (turn) {
                case 0 -> { first = y * width; step = 1; }
                case 90 -> { first = height - 1 - y; step = height; }
                case 180 -> { first = (height - y) * width - 1; step = -1; }
                case 270 -> { first = (width - 1) * height + y; step = -height; }
                default -> throw new IllegalArgumentException("Quarter turns only");
            }
            for (int x = 0, at = base + first * gap; x < width; x++, at += step * gap) out[at] = row[x * plane.pixelStride()];
        }
    }
    private static long area(int[] size) { return (long) size[0] * size[1]; }
}
