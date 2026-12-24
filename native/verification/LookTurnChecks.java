package org.ronininc.kingmaker.pixel;

import java.util.Set;

/** With the camera on: which spoken words go to the agent with the picture, and which stay a phone command. */
public final class LookTurnChecks {
    private static final Set<String> INSTALLED = Set.of("maps", "instagram", "photos", "spotify");
    private static int passed;
    public static void main(String[] args) {
        for (String words : new String[]{
                "what is this", "What am I looking at?", "is this wired right", "how do I fix this",
                "read this to me", "Read that to me.", "read this message", "read the notification", "build this", "build it",
                "build this: put my name on the front", "can you build this, make it out of steel",
                "reply to that and say I am on my way",
                "what can I do with this", "What can you do with old tires?", "what can I do with that thing",
                "call this number", "call the number on the sign", "call the number", "text that number saying hello",
                "email this address", "email the address on the card", "call it",
                "show me how to fix this", "show me the defects", "show me what is wrong", "start the estimate",
                "pull up the manual for this", "take me to this address", "open this", "open the box",
                "how many screws are missing", "price it",
                "please tell me what the sign says", "hey kingmaker what does the label say"})
            require(!LookTurn.staysOnPhone(words, INSTALLED::contains), "goes with the picture: " + words);
        for (String words : new String[]{
                "open Maps", "Open maps please.", "hey ronin can you open Instagram", "show me photos", "launch spotify",
                "open wallet", "open google pay", "what can you do with Spotify?",
                "call mom", "call 555 0100", "call number five five five zero one zero zero",
                "text Sam saying look at this", "email ana at example dot com saying hello", "message John Smith",
                "what can you do", "help", "all apps", "show me my apps", "what model are you using",
                "open kingmaker", "open orosolu studio", "open muse", "open kingmaker and look at this",
                "read my latest instagram message", "read the latest message", "read my last notification",
                "what did that instagram message say", "reply to the instagram notification saying thank you"})
            require(LookTurn.staysOnPhone(words, INSTALLED::contains), "stays a phone command: " + words);
        require(!LookTurn.staysOnPhone("", INSTALLED::contains) && !LookTurn.staysOnPhone(null, INSTALLED::contains),
                "no words are not a phone command");

        require(LookTurn.points("this") && LookTurn.points("what is wrong here") && LookTurn.points("price IT"), "pointing words");
        require(!LookTurn.points("tire prices") && !LookTurn.points("the item list") && !LookTurn.points("thistle"),
                "no pointing word");

        byte[] jpeg = new byte[64];
        jpeg[0] = (byte) 0xff; jpeg[1] = (byte) 0xd8; jpeg[2] = (byte) 0xff;
        var turn = new LookTurn("  what is this  ", jpeg);
        require(turn.words().equals("what is this") && turn.picture() == jpeg, "words and picture are one object");
        require(turn.grant().consumePicture("ronin", true) == jpeg, "the same picture goes with the words");
        require(new LookTurn("what is this", null).picture() == null, "a turn can say that it has no picture");
        require(new LookTurn("what is this", new byte[]{'G', 'I', 'F', '8'}).picture() == null, "only a real picture is kept");
        boolean refused = false;
        try { new LookTurn("  ", jpeg); } catch (IllegalArgumentException expected) { refused = true; }
        require(refused, "a picture never travels without words");
        System.out.println(passed + " look and talk turn checks passed");
    }
    private static void require(boolean yes, String what) {
        if (!yes) throw new AssertionError(what);
        passed++;
    }
}
