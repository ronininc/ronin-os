package org.ronininc.kingmaker.pixel;
import java.util.*;
public final class CapabilityIndexChecks {
    static void check(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        var action=AppCapabilityIndex.Action.SMS;
        var out=AppCapabilityIndex.actions("app.messaging",Map.of("app.messaging",Set.of(action),"other",Set.of(AppCapabilityIndex.Action.WEB)));
        check(out.equals(Set.of(AppCapabilityIndex.Action.LAUNCH,action)));
        check(AppCapabilityIndex.actions("unknown",Map.of()).equals(Set.of(AppCapabilityIndex.Action.LAUNCH)));
        var one=new AppCapabilityIndex.Listing("example.a","Messages",out);
        var two=new AppCapabilityIndex.Listing("example.b","Messages",Set.of(AppCapabilityIndex.Action.LAUNCH));
        check("messages".equals(AppCapabilityIndex.lookup("What can I do with Messages?")));
        check(AppCapabilityIndex.lookup("Open Messages")==null);
        check(AppCapabilityIndex.matching(List.of(one,two),"messages").size()==2);
        check(AppCapabilityIndex.matching(List.of(one,two),"example.a").equals(List.of(one)));
        check(AppCapabilityIndex.matching(List.of(one,two),"missing").isEmpty());
        System.out.println("7 app capability index checks passed");
    }
}
