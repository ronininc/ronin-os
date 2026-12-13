package org.ronininc.kingmaker.pixel;
public final class NotificationBriefChecks {
    static void check(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        check(NotificationBrief.parse("Could you read that Instagram message?").action()==NotificationBrief.Action.READ);
        check(NotificationBrief.parse("Read that to me").action()==NotificationBrief.Action.READ);
        check(NotificationBrief.parse("Now build it").action()==NotificationBrief.Action.BUILD);
        check(NotificationBrief.parse("Ask Kingmaker to build this: Draft a test").direction().equals("Draft a test"));
        check(NotificationBrief.parse("Reply to that and just say yes")==null);
        check(NotificationBrief.parse("Read all Instagram messages")==null);
        check(NotificationBrief.parse("Build a website")==null);
        check(NotificationBrief.excerpt("Hello\nworld",30).equals("Hello world"));
        check(NotificationBrief.excerpt("😀😀😀",2).equals("😀😀…"));
        System.out.println("9 notification command and excerpt checks passed");
    }
}
