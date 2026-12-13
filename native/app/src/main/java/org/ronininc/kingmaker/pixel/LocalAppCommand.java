package org.ronininc.kingmaker.pixel;

import java.util.Locale;
import java.util.regex.Pattern;

/** One explicitly named launch and no follow-up actions. */
record LocalAppCommand(String label, boolean wallet) {
    private static final Pattern VERB = Pattern.compile(
        "^(?:open(?: up)?|launch|start|pull up|bring up|show me|take me to) (.+)$");
    private static final Pattern SHELL = Pattern.compile(
        "^(?:hey (?:kingmaker|ronin)[, ]+)?(?:please[, ]+)?(?:(?:can|could|would|will) you(?: please)? )?(?:please )?");
    static String key(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT).strip().replaceAll("\\s+", " ");
    }
    static LocalAppCommand parse(String phrase) {
        if (phrase == null || phrase.length() > 180) return null;
        String text = key(phrase).replaceFirst("[.!?]+$", "").replaceFirst("[, ]+please$", "");
        text = SHELL.matcher(text).replaceFirst("");
        var match = VERB.matcher(text);
        if (!match.matches()) return null;
        String item = match.group(1).replaceFirst("^(?:the |my )?(?:app (?:called )?)?", "")
                .replaceFirst(" app$", "").strip();
        if (item.isEmpty() || item.length() > 70 || item.matches(".*(?:;|\\n|\\band then\\b|\\bthen pay\\b).*"))
            return null;
        if (item.equals("wallet") || item.equals("google wallet") || item.equals("google pay") || item.equals("gpay"))
            return new LocalAppCommand("Wallet", true);
        return new LocalAppCommand(item, false);
    }
}
