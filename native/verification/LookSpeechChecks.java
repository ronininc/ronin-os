package org.ronininc.kingmaker.pixel;

/** One spoken command and the picture of that moment: a picture never joins other words. */
public final class LookSpeechChecks {
    private static int passed;
    private static LookFrames camera;
    public static void main(String[] args) {
        ordinary();
        oneTurnOnePicture();
        chosenWhenTheSpeechEnds();
        noPicture();
        missingEvents();
        System.out.println(passed + " words and picture binding checks passed");
    }

    private static void ordinary() {
        camera = null;
        var speech = listen(1_000);
        speech.began(1_400); speech.ended(3_000);
        require(speech.turn("open Maps", 3_300) == null, "with the camera closed a spoken turn is an ordinary turn");
    }

    private static void oneTurnOnePicture() {
        camera = new LookFrames();
        camera.add(frame(900, 1, 9)); camera.add(frame(2_000, 2, 5)); camera.add(frame(2_400, 3, 4));
        var first = listen(1_000);
        first.began(1_500); first.ended(2_600);
        var one = first.turn("what is this", 2_900);
        require(one.words().equals("what is this") && one.picture()[63] == 2, "the sharpest picture of the first command");

        camera.add(frame(5_000, 4, 3)); camera.add(frame(5_400, 5, 2));
        var second = listen(4_700);
        second.began(4_900); second.ended(5_500);
        var two = second.turn("and this", 5_900);
        require(two.picture()[63] == 4, "a later command gets a picture of its own time, not a sharper old one");
        require(one.picture()[63] == 2 && one.words().equals("what is this"), "an earlier turn is not changed by a later one");

        camera.add(frame(8_000, 6, 8));
        var stopped = listen(7_800);
        stopped.began(7_900);
        // The first listening was cut off. The next one starts from nothing.
        var next = listen(9_000);
        camera.add(frame(9_500, 7, 1));
        next.began(9_300); next.ended(9_900);
        require(next.turn("how much", 10_000).picture()[63] == 7, "a cut off command leaves nothing behind for the next");
    }

    private static void chosenWhenTheSpeechEnds() {
        camera = new LookFrames();
        camera.add(frame(1_000, 1, 2));
        var speech = listen(900);
        speech.began(950); speech.ended(1_200);
        camera.add(frame(1_300, 2, 99));
        require(speech.turn("what is this", 1_600).picture()[63] == 1, "what the camera sees afterwards does not replace the picture");

        var closing = listen(1_700);
        camera.add(frame(1_800, 3, 1));
        closing.began(1_750); closing.ended(1_900);
        camera.close(); camera = null;
        require(closing.turn("and this", 2_200).picture()[63] == 3, "closing the camera after the words keeps their picture");
    }

    private static void noPicture() {
        camera = new LookFrames();
        var early = listen(1_000);
        early.began(1_100); early.ended(1_500);
        var turn = early.turn("what is this", 1_700);
        require(turn != null && turn.picture() == null, "a camera without a frame yet is reported, not ignored");

        var late = listen(2_000);
        late.began(2_100); late.ended(2_500);
        camera.add(frame(2_600, 1, 1));
        require(late.turn("what is this", 2_700).picture()[63] == 1, "the first frame may arrive just after the words");

        var closed = listen(3_000);
        closed.began(3_100);
        camera.close(); camera = null;
        closed.ended(3_500);
        var words = closed.turn("what is this", 3_700);
        require(words != null && words.picture() == null, "closing the camera in the middle is reported, not ignored");

        var opened = listen(4_000);
        opened.began(4_100);
        camera = new LookFrames();
        camera.add(frame(4_300, 9, 1));
        opened.ended(4_500);
        require(opened.turn("what is this", 4_700).picture()[63] == 9, "opening the camera while talking counts");
    }

    private static void missingEvents() {
        camera = new LookFrames();
        camera.add(frame(500, 1, 9)); camera.add(frame(1_200, 2, 3)); camera.add(frame(2_500, 3, 2));
        var noBeginning = listen(1_000);
        noBeginning.ended(2_600);
        require(noBeginning.turn("what is this", 2_700).picture()[63] == 2, "without a beginning, listening started it");
        var noEnd = listen(2_300);
        noEnd.began(2_400);
        require(noEnd.turn("what is this", 2_900).picture()[63] == 3, "without an end, the result ends it");
        var twice = listen(1_000);
        twice.began(1_100); twice.began(2_450); twice.ended(2_600);
        require(twice.turn("what is this", 2_700).picture()[63] == 2, "only the first beginning counts");
    }

    private static LookSpeech listen(long now) { return new LookSpeech(() -> camera, now); }
    private static LookFrames.Frame frame(long at, int mark, double sharpness) {
        byte[] jpeg = new byte[64];
        jpeg[0] = (byte) 0xff; jpeg[1] = (byte) 0xd8; jpeg[2] = (byte) 0xff; jpeg[63] = (byte) mark;
        return new LookFrames.Frame(at, jpeg, sharpness);
    }
    private static void require(boolean yes, String what) {
        if (!yes) throw new AssertionError(what);
        passed++;
    }
}
