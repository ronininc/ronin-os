package org.ronininc.kingmaker.pixel;

import java.util.ArrayDeque;

/**
 * The last few camera frames, in memory only, and the rule that picks the one a spoken command
 * travels with. One object lives as long as one opening of the camera. No Android imports, so
 * native/verification can check it. All times are on one clock.
 */
final class LookFrames {
    static final long EVERY_MS = 400, KEEP_MS = 35_000, LEAD_MS = 300;
    static final int LONGEST_SIDE = 1280, JPEG_QUALITY = 80;
    static final long MAX_HELD_BYTES = 24L * 1024 * 1024;
    private static final int GREY_SIDE = 160;

    record Frame(long at, byte[] jpeg, double sharpness) {}

    private final ArrayDeque<Frame> held = new ArrayDeque<>();
    private long bytes, lastTaken;
    private boolean started, closed;

    /** True about every 400 ms; asking marks the frame as taken. */
    synchronized boolean due(long now) {
        if (closed || (started && now - lastTaken < EVERY_MS)) return false;
        started = true;
        lastTaken = now;
        return true;
    }

    synchronized boolean add(Frame frame) {
        if (closed || frame == null || frame.jpeg() == null || frame.jpeg().length == 0
                || frame.jpeg().length > PhoneFileGrant.MAX_PICTURE_BYTES) return false;
        held.addLast(frame);
        bytes += frame.jpeg().length;
        while (bytes > MAX_HELD_BYTES) dropOldest();
        forgetBefore(frame.at() - KEEP_MS);
        return true;
    }

    /**
     * The sharpest frame from 0.3 s before the speech began to its end, else the newest. A frame
     * older than the 35 s limit is never chosen, even if the camera has stopped delivering.
     */
    synchronized Frame choose(long speechBegan, long speechEnded) {
        forgetBefore(speechEnded - KEEP_MS);
        Frame best = null;
        for (Frame frame : held) {
            if (frame.at() < speechBegan - LEAD_MS || frame.at() > speechEnded) continue;
            if (best == null || frame.sharpness() >= best.sharpness()) best = frame;
        }
        return best != null ? best : held.peekLast();
    }

    synchronized void close() {
        closed = true;
        held.clear();
        bytes = 0;
    }

    synchronized int count() { return held.size(); }
    synchronized long bytes() { return bytes; }
    synchronized long oldest() { return held.isEmpty() ? -1 : held.peekFirst().at(); }

    private void forgetBefore(long time) {
        while (!held.isEmpty() && held.peekFirst().at() < time) dropOldest();
    }
    private void dropOldest() { bytes -= held.removeFirst().jpeg().length; }

    /** Mean squared step between neighbours on a small grey copy. {@code luma} may carry colour after it. */
    static double sharpness(byte[] luma, int width, int height) {
        if (luma == null || width < 1 || height < 1 || luma.length < (long) width * height) return 0;
        int cell = Math.max(1, (Math.max(width, height) + GREY_SIDE - 1) / GREY_SIDE);
        int across = width / cell, down = height / cell;
        if (across < 2 || down < 2) return 0;
        double[] above = null;
        double energy = 0;
        for (int row = 0; row < down; row++) {
            double[] grey = new double[across];
            for (int y = row * cell; y < (row + 1) * cell; y++)
                for (int x = 0; x < across * cell; x++) grey[x / cell] += luma[y * width + x] & 255;
            for (int x = 0; x < across; x++) grey[x] /= cell * cell;
            if (above != null) for (int x = 0; x + 1 < across; x++) {
                double right = above[x + 1] - above[x], below = grey[x] - above[x];
                energy += right * right + below * below;
            }
            above = grey;
        }
        return energy / ((across - 1.0) * (down - 1));
    }
}
