package org.ronininc.kingmaker.pixel;

import java.nio.ByteBuffer;
import java.util.Arrays;

/** A frame must come out upright whatever way the phone is held, with colour following brightness. */
public final class LookPixelsChecks {
    private static int passed;
    public static void main(String[] args) {
        turns();
        holding();
        sizes();
        upright();
        System.out.println(passed + " upright camera picture checks passed");
    }

    /** Expected values follow the JPEG orientation rule in Android's camera2 documentation. */
    private static void turns() {
        int[][] rear = {{0, 90}, {90, 180}, {180, 270}, {270, 0}};
        for (int[] row : rear) require(LookPixels.turn(90, row[0], false) == row[1], "rear camera held at " + row[0]);
        int[][] front = {{0, 270}, {90, 180}, {180, 90}, {270, 0}};
        for (int[] row : front) require(LookPixels.turn(270, row[0], true) == row[1], "front camera held at " + row[0]);
        require(LookPixels.turn(0, 0, false) == 0 && LookPixels.turn(270, 270, false) == 180, "unusual sensors");
    }

    private static void holding() {
        require(LookPixels.held(0, 90) == 0 && LookPixels.held(44, 90) == 0 && LookPixels.held(45, 0) == 90, "nearest quarter");
        require(LookPixels.held(134, 0) == 90 && LookPixels.held(180, 0) == 180 && LookPixels.held(300, 0) == 270, "every quarter");
        require(LookPixels.held(315, 90) == 0 && LookPixels.held(359, 90) == 0, "just before upright is upright");
        require(LookPixels.held(-1, 270) == 270, "lying flat keeps the last known way up");
        // Display.getRotation() counts the drawing, which turns the other way from the phone.
        require(LookPixels.heldFromDisplay(0) == 0 && LookPixels.heldFromDisplay(1) == 270
                && LookPixels.heldFromDisplay(2) == 180 && LookPixels.heldFromDisplay(3) == 90, "way up from the display");
    }

    private static void sizes() {
        int[][] pixel = {{4032, 3024}, {1920, 1440}, {1920, 1080}, {1280, 960}, {1280, 720}, {640, 480}, {320, 240}};
        require(LookPixels.pick(pixel) == 3, "the largest picture within 1280");
        require(LookPixels.pick(new int[][]{{1920, 1080}, {640, 480}, {176, 144}}) == 1, "never over 1280");
        require(LookPixels.pick(new int[][]{{960, 1280}, {720, 1280}}) == 0, "an upright sensor");
        require(LookPixels.pick(new int[][]{{4032, 3024}}) == -1 && LookPixels.pick(new int[0][]) == -1
                && LookPixels.pick(null) == -1, "no usable size is reported, not guessed");
        int[][] screens = {{1920, 1080}, {1280, 720}, {1440, 1080}, {640, 480}};
        require(LookPixels.sameShape(screens, 1280, 960) == 2, "the live view has the shape of the picture");
        require(LookPixels.sameShape(new int[][]{{1280, 960}, {1920, 1440}}, 1280, 960) == 0, "same size is enough");
        require(LookPixels.sameShape(new int[][]{{1920, 1080}}, 1280, 960) == -1, "no live view of another shape");
        require(LookPixels.sameShape(new int[][]{{1920, 1440}, {1440, 1080}, {640, 480}}, 1280, 960) == 1,
                "never a live view larger than Android promises beside the pictures");
    }

    private static void upright() {
        for (int[] size : new int[][]{{6, 4}, {4, 6}, {8, 8}, {2, 2}}) {
            for (int turn : new int[]{0, 90, 180, 270}) {
                for (int chromaStep : new int[]{1, 2}) {
                    for (int padding : new int[]{0, 5}) check(size[0], size[1], turn, chromaStep, padding);
                }
            }
        }
        // A sensor's odd last row or column has no colour of its own; it is left out, not misread.
        var odd = LookPixels.upright(new Source(7, 5, 1, 0).planes(), 7, 5, 90);
        require(odd.width() == 4 && odd.height() == 6 && odd.nv21().length == 36, "odd sizes round down");
        boolean refused = false;
        try { LookPixels.upright(new Source(6, 4, 1, 0).planes(), 6, 4, 45); }
        catch (IllegalArgumentException expected) { refused = true; }
        require(refused, "only quarter turns");
    }

    private static void check(int width, int height, int turn, int chromaStep, int padding) {
        var source = new Source(width, height, chromaStep, padding);
        var out = LookPixels.upright(source.planes(), width, height, turn);
        String name = width + "x" + height + " turned " + turn + " step " + chromaStep + " padding " + padding;
        boolean sideways = turn == 90 || turn == 270;
        if (out.width() != (sideways ? height : width) || out.height() != (sideways ? width : height)
                || out.nv21().length != width * height * 3 / 2) throw new AssertionError(name + " size");
        // Follow every source pixel to where a clockwise turn must put it, rather than repeating the code's own mapping.
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++) {
                int[] at = moved(x, y, width, height, turn);
                if (out.nv21()[at[1] * out.width() + at[0]] != source.luma(x, y)) throw new AssertionError(name + " luma " + x + "," + y);
            }
        int base = width * height;
        for (int y = 0; y < height / 2; y++)
            for (int x = 0; x < width / 2; x++) {
                int[] at = moved(x, y, width / 2, height / 2, turn);
                int spot = base + at[1] * out.width() + at[0] * 2;
                if (out.nv21()[spot] != source.red(x, y) || out.nv21()[spot + 1] != source.blue(x, y))
                    throw new AssertionError(name + " colour " + x + "," + y);
            }
        require(true, name);
    }
    private static int[] moved(int x, int y, int width, int height, int turn) {
        for (int quarter = 0; quarter < turn / 90; quarter++) {
            int nextX = height - 1 - y, nextY = x;
            x = nextX; y = nextY;
            int swap = width; width = height; height = swap;
        }
        return new int[]{x, y};
    }

    /** Planes laid out like android.media.Image: padded rows, and a last row that stops at its last value. */
    private record Source(int width, int height, int chromaStep, int padding) {
        byte luma(int x, int y) { return (byte) (1 + y * width + x); }
        byte red(int x, int y) { return (byte) (150 + y * (width / 2) + x); }
        byte blue(int x, int y) { return (byte) (200 + y * (width / 2) + x); }
        LookPixels.Plane[] planes() {
            int across = width / 2, down = height / 2;
            byte[] y = room(width, height, 1), u = room(across, down, chromaStep), v = room(across, down, chromaStep);
            for (int row = 0; row < height; row++) for (int x = 0; x < width; x++) y[row * (width + padding) + x] = luma(x, row);
            for (int row = 0; row < down; row++)
                for (int x = 0; x < across; x++) {
                    int spot = row * (across * chromaStep + padding) + x * chromaStep;
                    u[spot] = blue(x, row); v[spot] = red(x, row);
                }
            return new LookPixels.Plane[]{
                    new LookPixels.Plane(ByteBuffer.wrap(y), width + padding, 1),
                    new LookPixels.Plane(ByteBuffer.wrap(u), across * chromaStep + padding, chromaStep),
                    new LookPixels.Plane(ByteBuffer.wrap(v), across * chromaStep + padding, chromaStep)};
        }
        private byte[] room(int across, int down, int step) {
            byte[] bytes = new byte[(down - 1) * (across * step + padding) + (across - 1) * step + 1];
            Arrays.fill(bytes, (byte) 111);
            return bytes;
        }
    }
    private static void require(boolean yes, String what) {
        if (!yes) throw new AssertionError(what);
        passed++;
    }
}
