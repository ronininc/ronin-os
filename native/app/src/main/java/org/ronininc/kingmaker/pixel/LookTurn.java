package org.ronininc.kingmaker.pixel;

import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * One spoken turn and the one picture chosen while it was said, bound together before anything is
 * sent, so a picture cannot join other words later. The picture is null when the camera was on but
 * gave none; those words are never sent as if it had.
 */
record LookTurn(String words, byte[] picture) {
    private static final Pattern POINTS = Pattern.compile("\\b(?:this|that|these|those|it|here|there)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern INSTAGRAM = Pattern.compile("\\binstagram (?:notification|message)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern MINE = Pattern.compile("\\b(?:my|latest|last)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PRINTED = Pattern.compile("\\b(?:number|address)\\b", Pattern.CASE_INSENSITIVE);

    LookTurn {
        words = words == null ? "" : words.strip();
        if (words.isEmpty()) throw new IllegalArgumentException("A picture never travels without words");
        if (PhoneFileGrant.pictureFormat(picture) == null) picture = null;
    }

    /** The same one-turn grant a phone text file uses. */
    PhoneFileGrant grant() { return new PhoneFileGrant(picture); }

    static boolean points(String words) { return words != null && POINTS.matcher(words).find(); }

    /**
     * Without the camera the phone's own commands come first, and still do for "open Maps" or "call mom".
     * With it on, words that point at what is seen ("read this to me", "call the number on the sign")
     * or that name no app on this phone ("show me the defects") are for the agent.
     */
    static boolean staysOnPhone(String words, Predicate<String> installedApp) {
        if (words == null || words.isBlank()) return false;
        String said = words.strip();
        if (OrbAgent.open(said) != null || OrbAgent.ambiguousSwitch(said)
                || DeviceHelp.parse(said) != DeviceHelp.Action.NONE || INSTAGRAM.matcher(said).find()) return true;
        var notice = NotificationBrief.parse(said);
        if (notice != null) return notice.action() == NotificationBrief.Action.READ && MINE.matcher(said).find();
        String app = AppCapabilityIndex.lookup(said);
        if (app != null) return installedApp.test(app);
        var draft = LocalCommsCommand.parse(said);
        if (draft != null) return knownRecipient(draft);
        var launch = LocalAppCommand.parse(said);
        return launch != null && (launch.wallet() || installedApp.test(LocalAppCommand.key(launch.label())));
    }

    private static boolean knownRecipient(LocalCommsCommand draft) {
        String to = draft.recipient();
        if (LocalCommsCommand.addressFor(draft.kind(), to.replaceFirst("(?i)^(?:the )?(?:phone )?number ", "")) != null) return true;
        return !points(to) && !PRINTED.matcher(to).find();
    }
}
