package org.ronininc.kingmaker.pixel;

import java.util.Arrays;

/** Which camera frame a spoken command travels with, and that only a bounded few are ever held. */
public final class LookFramesChecks {
    private static int passed;
    public static void main(String[] args) {
        contract();
        spacing();
        bounds();
        choice();
        closing();
        sharpness();
        System.out.println(passed + " camera frame choice checks passed");
    }

    /** The other two apps keep the same numbers, so a change here is a change of the shared contract. */
    private static void contract() {
        require(LookFrames.EVERY_MS == 400 && LookFrames.KEEP_MS == 35_000 && LookFrames.LEAD_MS == 300,
                "timing contract");
        require(LookFrames.LONGEST_SIDE == 1280 && LookFrames.JPEG_QUALITY == 80, "picture contract");
        require(LookFrames.MAX_HELD_BYTES > 0 && LookFrames.MAX_HELD_BYTES <= 32L * 1024 * 1024, "memory bound");
    }

    private static void spacing() {
        var frames = new LookFrames();
        require(frames.due(1_000), "the first frame is wanted at once");
        require(!frames.due(1_001) && !frames.due(1_399), "no second frame inside 400 ms");
        require(frames.due(1_400), "a frame every 400 ms");
        require(!frames.due(1_799) && frames.due(1_833), "spacing counts from the last frame taken");
    }

    private static void bounds() {
        var frames = new LookFrames();
        for (long at = 0; at <= 60_000; at += 400) frames.add(frame(at, 10, 1));
        require(frames.oldest() == 25_200, "nothing older than 35 s is held: " + frames.oldest());
        require(frames.count() == 88, "one frame per 400 ms over 35 s: " + frames.count());

        var heavy = new LookFrames();
        for (int n = 0; n < 100; n++) heavy.add(frame(n * 400L, 1024 * 1024, 1));
        require(heavy.bytes() <= LookFrames.MAX_HELD_BYTES, "held bytes are bounded: " + heavy.bytes());
        require(heavy.bytes() > LookFrames.MAX_HELD_BYTES - 2L * 1024 * 1024, "only the oldest make room");
        require(heavy.choose(39_600, 39_600).at() == 39_600, "the newest frame survives the byte bound");

        var refused = new LookFrames();
        require(!refused.add(frame(0, 0, 1)), "an empty picture is refused");
        require(!refused.add(frame(0, 8_000_001, 1)), "a picture over 8 MB is refused");
        require(!refused.add(null), "no picture is refused");
        require(refused.count() == 0 && refused.bytes() == 0, "a refused picture is not held");
    }

    private static void choice() {
        var none = new LookFrames();
        require(none.choose(0, 1_000) == null, "no frame, no picture");

        // Speech from 10.0 s to 12.0 s. The window opens 300 ms early and closes with the speech.
        var frames = new LookFrames();
        frames.add(frame(9_699, 10, 99));
        frames.add(frame(9_700, 10, 5));
        frames.add(frame(10_800, 10, 8));
        frames.add(frame(12_000, 10, 7));
        frames.add(frame(12_001, 10, 98));
        require(frames.choose(10_000, 12_000).at() == 10_800, "the sharpest frame of the speech");
        require(frames.choose(10_000, 10_500).at() == 9_700, "0.3 s before the speech counts, no earlier");
        require(frames.choose(12_000, 12_000).at() == 12_000, "the end of the speech counts, no later");
        require(frames.choose(20_000, 21_000).at() == 12_001, "else the newest");
        require(frames.choose(1_000, 2_000).at() == 12_001, "else the newest, also when all are later");
        require(frames.choose(12_000, 10_000) != null, "times out of order still give a frame");
        require(frames.choose(46_500, 47_001).at() == 12_001, "35 s old is still held");
        require(frames.choose(46_500, 47_002) == null, "a camera that stopped delivering gives no stale picture");

        var level = new LookFrames();
        level.add(frame(100, 10, 4));
        level.add(frame(500, 10, 4));
        level.add(frame(900, 10, 3));
        require(level.choose(0, 1_000).at() == 500, "equally sharp: the later one");
        require(level.choose(0, 1_000).at() == 500 && level.count() == 3, "choosing changes nothing");
    }

    private static void closing() {
        var frames = new LookFrames();
        frames.add(frame(100, 10, 1));
        frames.close();
        require(frames.count() == 0 && frames.bytes() == 0, "closing drops every frame");
        require(frames.choose(0, 1_000) == null, "no picture after closing");
        require(!frames.add(frame(200, 10, 1)) && frames.count() == 0, "a late frame is not held after closing");
        require(!frames.due(100_000), "no frame is wanted after closing");
    }

    private static void sharpness() {
        require(LookFrames.sharpness(new byte[]{0, 10, 20, 30}, 2, 2) == 500, "10 across and 20 down is 100 + 400");
        require(LookFrames.sharpness(filled(320, 240, 128), 320, 240) == 0, "a flat grey picture has no edges");
        require(LookFrames.sharpness(new byte[]{(byte) 255, 0, 0, 0}, 2, 2) == 2 * 255 * 255, "bytes are unsigned");

        byte[] print = page(1280, 960);
        double sharp = LookFrames.sharpness(print, 1280, 960);
        double soft = LookFrames.sharpness(smear(print, 1280, 960, 24), 1280, 960);
        double softer = LookFrames.sharpness(smear(print, 1280, 960, 64), 1280, 960);
        require(sharp > soft * 1.5 && soft > softer * 1.5, "a moving hand scores lower: " + sharp + " " + soft + " " + softer);
        require(sharp == LookFrames.sharpness(Arrays.copyOf(print, 1280 * 960 * 3 / 2), 1280, 960), "colour is ignored");
        require(LookFrames.sharpness(new byte[]{1}, 1, 1) == 0, "one pixel has no edges");
        require(LookFrames.sharpness(new byte[3], 2, 2) == 0, "too few pixels is not a crash");
    }

    /** Dark bars on a light page, like large print. */
    private static byte[] page(int width, int height) {
        byte[] grey = filled(width, height, 220);
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                if ((x / 40) % 2 == 0 && (y / 60) % 2 == 0) grey[y * width + x] = 20;
        return grey;
    }
    /** Average along the direction of movement, as a camera does while the hand moves. */
    private static byte[] smear(byte[] grey, int width, int height, int length) {
        byte[] out = new byte[grey.length];
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++) {
                int sum = 0;
                for (int k = 0; k < length; k++) sum += grey[y * width + Math.min(width - 1, x + k)] & 255;
                out[y * width + x] = (byte) (sum / length);
            }
        return out;
    }
    private static byte[] filled(int width, int height, int value) {
        byte[] grey = new byte[width * height];
        Arrays.fill(grey, (byte) value);
        return grey;
    }
    private static LookFrames.Frame frame(long at, int bytes, double sharpness) {
        return new LookFrames.Frame(at, new byte[bytes], sharpness);
    }
    private static void require(boolean yes, String what) {
        if (!yes) throw new AssertionError(what);
        passed++;
    }
}
