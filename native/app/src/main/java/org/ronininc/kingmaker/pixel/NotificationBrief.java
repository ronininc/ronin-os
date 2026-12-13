package org.ronininc.kingmaker.pixel;

import java.util.regex.Pattern;

final class NotificationBrief {
    enum Action { READ, BUILD }
    record Request(Action action,String direction){}
    private static final String PREFIX="^(?:hey(?:[, ]+(?:ronin|kingmaker))?[, ]+)?(?:(?:can|could|would) you )?(?:please )?";
    private static final Pattern READ=Pattern.compile(PREFIX+"(?:read (?:me |out )?(?:that|this|the|my)(?: (?:latest|last))? (?:instagram (?:notification|message)|notification|message)|read (?:that|this) to me|what did (?:that|the) instagram (?:notification|message) say)[.!?]*$",Pattern.CASE_INSENSITIVE);
    private static final Pattern BUILD=Pattern.compile(PREFIX+"(?:(?:ask|tell) kingmaker to )?(?:now )?build (?:this|that|it)(?:[,:] (.{1,400}))?[.!?]*$",Pattern.CASE_INSENSITIVE);
    private NotificationBrief() {}
    static Request parse(String phrase) {
        if(phrase==null || phrase.length()>550)return null;
        String text=phrase.strip();
        if(READ.matcher(text).matches())return new Request(Action.READ,"");
        var m=BUILD.matcher(text);
        return m.matches() ? new Request(Action.BUILD,m.group(1)==null?"Draft a scoped build task for this request.":m.group(1).strip()) : null;
    }
    static String excerpt(String input,int max) {
        if(input==null)return "";
        String value=input.replaceAll("[\\p{Cc}\\p{Cf}]+"," ").replaceAll("\\s+"," ").strip();
        int length=value.codePointCount(0,value.length());
        if(length<=max)return value;
        return value.substring(0,value.offsetByCodePoints(0,max)).stripTrailing()+"…";
    }
}
