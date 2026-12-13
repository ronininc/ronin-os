package org.ronininc.kingmaker.pixel;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Only explicit user commands create a local dialer or compose intent. */
record LocalCommsCommand(Kind kind, String recipient, String body) {
    enum Kind { DIAL, SMS, EMAIL }
    private static final Pattern PREFIX = Pattern.compile(
        "^(?:hey (?:kingmaker|ronin)[, ]+)?(?:please[, ]+)?(?:(?:can|could|would|will) you(?: please)? )?(?:please )?",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern DIAL = Pattern.compile("^(?:call|dial|phone)\\s+(.+)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern DRAFT = Pattern.compile(
        "^(?:(?:draft(?: an?)? |send(?: an?)? )?(text(?: message)?|sms|email|e-mail)(?: to)?|message)\\s+(.+?)(?:(?:\\s*,?\\s+(?:saying|that says|and say|with the message)\\s+|\\s*:\\s*)(.+))?$",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern EMAIL = Pattern.compile(
        "^([A-Za-z0-9][A-Za-z0-9._+%-]{0,63})@[A-Za-z0-9](?:[A-Za-z0-9.-]*[A-Za-z0-9])?\\.[A-Za-z]{2,24}$");
    private static final Map<String,String> DIGITS = Map.of("zero","0","one","1","two","2","three","3","four","4","five","5",
            "six","6","seven","7","eight","8","nine","9");
    static LocalCommsCommand parse(String phrase) {
        if (phrase == null || phrase.length() > 1600 || phrase.codePoints().anyMatch(Character::isISOControl)) return null;
        String s = PREFIX.matcher(phrase.strip()).replaceFirst("");
        var draft = DRAFT.matcher(s);
        if (draft.matches()) {
            String verb=draft.group(1), to=address(draft.group(2));
            if (to.isEmpty() || to.length() > 120) return null;
            Kind kind = verb != null && (verb.equalsIgnoreCase("email") || verb.equalsIgnoreCase("e-mail")) ? Kind.EMAIL : Kind.SMS;
            String body = draft.group(3) == null ? "" : draft.group(3).strip();
            if (body.length() > 1200) return null;
            return new LocalCommsCommand(kind,to,body);
        }
        var dial = DIAL.matcher(s);
        if (dial.matches()) {
            String to=address(dial.group(1));
            if (!to.isEmpty() && to.length() <= 120) return new LocalCommsCommand(Kind.DIAL,to,"");
        }
        return null;
    }
    private static String address(String s) {
        return s.strip().replaceFirst("[.!?]+$", "").strip();
    }
    static String addressFor(Kind kind,String raw) {
        if (raw == null || raw.length() > 120) return null;
        if (kind == Kind.EMAIL) {
            String candidate = raw.strip().replaceAll("(?i)\\s+at\\s+","@").replaceAll("(?i)\\s+dot\\s+",".");
            return EMAIL.matcher(candidate).matches() ? candidate : null;
        }
        String number = raw.strip().toLowerCase(Locale.ROOT)
                .replaceFirst("^plus\\s+","+" ).replaceAll("^\\+\\s+","+" );
        if (number.matches("[+0-9 ()-]+")) number = number.replaceAll("[ ()-]","");
        else {
            boolean plus=number.startsWith("+");
            StringBuilder out = new StringBuilder(plus?"+":"");
            for (String part : number.substring(plus?1:0).split("[ -]+")) {
                if (part.matches("[0-9]+")) out.append(part);
                else if (DIGITS.containsKey(part)) out.append(DIGITS.get(part));
                else return null;
            }
            number=out.toString();
        }
        return number.matches("\\+?[0-9]{3,15}") ? number : null;
    }
}
