package org.ronininc.kingmaker.pixel;

import java.util.*;
import java.util.regex.Pattern;

/** Pure local contract. Intent support is not permission to read an app or perform an action. */
final class AppCapabilityIndex {
    private static final Pattern ASK=Pattern.compile("(?i)^(?:what can i do (?:with|in)|what can you do (?:with|in)|show capabilities for) (.{1,80}?)\\s*[?!.]*$");
    enum Action {
        LAUNCH("Open app","launch"), DIAL("Open a dialer","dial_preview"), SMS("Open a text draft","sms_draft"),
        EMAIL("Open an email draft","email_draft"), WEB("Open HTTPS links","open_https");
        final String label,id;
        Action(String a,String b){label=a;id=b;}
    }
    record Listing(String id,String label,Set<Action> actions){
        Listing { actions=Set.copyOf(actions); }
    }
    static String lookup(String text){
        var m=ASK.matcher(text==null?"":text.strip());
        return m.matches()?LocalAppCommand.key(m.group(1)):null;
    }
    static List<Listing> matching(Collection<Listing> rows,String key){
        if(key==null||key.isBlank())return List.of();
        return rows.stream().filter(x->key.equals(LocalAppCommand.key(x.label()))||key.equals(x.id())).toList();
    }
    static Set<Action> actions(String pkg,Map<String,? extends Set<Action>> detected){
        var out=EnumSet.of(Action.LAUNCH);
        var local=detected.get(pkg);
        if(local!=null)out.addAll(local);
        return Set.copyOf(out);
    }
}
