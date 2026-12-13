package org.ronininc.kingmaker.pixel;

import java.util.Locale;
import java.util.regex.Pattern;

final class DeviceHelp {
    enum Action { NONE, APPS, CAPABILITIES, MODELS }
    private static final Pattern APPS=Pattern.compile(
        "^(?:(?:where (?:is|are) |show (?:me )?|open |find |take me to )(?:(?:my|the|all|all my) )?(?:app page|apps page|app drawer|app list|apps)|(?:all apps|app drawer))$");
    private static final Pattern HELP=Pattern.compile(
        "^(?:what (?:can you|are you able to|can ronin) do(?: (?:right now|offline|on this phone))?|what do you have access to|what are your (?:features|capabilities)|help|show (?:me )?what you can do)$");
    private static final Pattern MODELS=Pattern.compile(
        "^(?:what model (?:is running|are you using)|(?:check|show)(?: me)? (?:the |my )?(?:phone model|model status|local model)|is (?:the |my )?(?:local model|phone model|qwen) (?:on|ready|installed)|set up (?:my |the )?(?:phone model|qwen))$");
    private DeviceHelp() {}
    static Action parse(String phrase){
        if(phrase==null||phrase.length()>110)return Action.NONE;
        String s=phrase.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ")
            .replaceFirst("[.!?]+$","").replaceFirst("^(?:(?:hey|yo)(?: ronin| kingmaker)?[, ]+)?(?:please )?(?:(?:can|could|would) you )?","");
        if(APPS.matcher(s).matches())return Action.APPS;
        if(HELP.matcher(s).matches())return Action.CAPABILITIES;
        if(MODELS.matcher(s).matches())return Action.MODELS;
        return Action.NONE;
    }
}
