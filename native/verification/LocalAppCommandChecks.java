package org.ronininc.kingmaker.pixel;
public final class LocalAppCommandChecks {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        check(LocalAppCommand.parse("Could you pull up my wallet?").wallet());
        check(LocalAppCommand.parse("Hey Kingmaker, please open Google Pay.").wallet());
        check(LocalAppCommand.parse("Can you please open the camera app?").label().equals("camera"));
        check(LocalAppCommand.parse("Bring up Google Maps, please!").label().equals("google maps"));
        check(LocalAppCommand.parse("open app called Files").label().equals("files"));
        check(LocalAppCommand.parse("What is a wallet?") == null);
        check(LocalAppCommand.parse("Pay Rebecca $30") == null);
        check(LocalAppCommand.parse("Open wallet and then pay Rebecca") == null);
        System.out.println("8 voice app-command checks passed");
    }
}
