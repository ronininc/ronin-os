package org.ronininc.kingmaker.pixel;
public final class LocalCommsChecks {
    static void test(boolean pass){ if(!pass) throw new AssertionError(); }
    public static void main(String[] args){
        var sms=LocalCommsCommand.parse("Could you text Mom saying I’ll be late?");
        test(sms!=null&&sms.kind()==LocalCommsCommand.Kind.SMS);
        test(sms.recipient().equals("Mom")&&sms.body().equals("I’ll be late?"));
        var mail=LocalCommsCommand.parse("Draft an email to sam at example dot com: Meeting tomorrow");
        test(mail!=null&&mail.kind()==LocalCommsCommand.Kind.EMAIL);
        test(mail.body().equals("Meeting tomorrow"));
        test(LocalCommsCommand.addressFor(mail.kind(),mail.recipient()).equals("sam@example.com"));
        var call=LocalCommsCommand.parse("Hey Ronin, could you call plus one five five five one two three four five six seven?");
        test(call!=null&&call.kind()==LocalCommsCommand.Kind.DIAL);
        test(LocalCommsCommand.addressFor(call.kind(),call.recipient()).equals("+15551234567"));
        test(LocalCommsCommand.addressFor(LocalCommsCommand.Kind.DIAL,"*#123#")==null);
        test(LocalCommsCommand.addressFor(LocalCommsCommand.Kind.EMAIL,"x@y.com?bcc=a@b.com")==null);
        test(LocalCommsCommand.parse("How can I call Mom?")==null);
        test(LocalCommsCommand.parse("Open Maps")==null);
        test(LocalCommsCommand.parse("Text Mom:\nhello")==null);
        System.out.println("12 communication-command checks passed");
    }
}
