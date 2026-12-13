package org.ronininc.kingmaker.pixel;

import java.util.Locale;

/** Exact voice or text switch; no remainder is dispatched as a turn. */
enum OrbAgent {
    STUDIO("studio","Kingmaker · Ronin Studio","ronin"),
    OROSOLU("orosolu","Kingmaker · OroSolu Studio","orosolu"),
    MUSE("muse","Muse",null),
    GROK("grok","Grok Bot",null);

    final String id;
    final String label;
    final String workspace;
    OrbAgent(String id,String label,String workspace){this.id=id;this.label=label;this.workspace=workspace;}
    boolean cloud(){return workspace==null;}
    boolean matchesStudio(String verifiedWorkspace){return !cloud()&&workspace.equals(verifiedWorkspace);}
    java.util.List<String> badges(){
        return !cloud()?java.util.List.of("solomon","kingmaker","hermes","openbot"):java.util.List.of(id);
    }
    private static final java.util.regex.Pattern SWITCH_PREFIX = java.util.regex.Pattern.compile(
        "^open +(?:orosolu +(?:studio|kingmaker)|grok +bot|grokbot|grok|kingmaker|studio|solomon|muse)(?:\\b|$)",
        java.util.regex.Pattern.CASE_INSENSITIVE);
    static boolean ambiguousSwitch(String input){
        return input!=null&&open(input)==null&&SWITCH_PREFIX.matcher(input.strip()).find();
    }
    static OrbAgent open(String input){
        if(input==null||input.length()>80||input.codePoints().anyMatch(Character::isISOControl))return null;
        String s=input.strip().toLowerCase(Locale.ROOT).replaceAll(" +"," ").replaceFirst("[.!?]+$","").strip();
        return switch(s){
            case "open kingmaker","open studio","open solomon" -> STUDIO;
            case "open orosolu studio","open orosolu kingmaker" -> OROSOLU;
            case "open muse" -> MUSE;
            case "open grok bot","open grokbot","open grok" -> GROK;
            default -> null;
        };
    }
}
