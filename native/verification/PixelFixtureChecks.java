package org.ronininc.kingmaker.pixel;
public final class PixelFixtureChecks {
    static void check(boolean valid) { if (!valid) throw new AssertionError(); }
    public static void main(String[] args) {
        check(AssistantMode.stored(null) == AssistantMode.MUTED);
        check(!AssistantMode.MUTED.voiceAllowed() && AssistantMode.MUTED.agentAllowed());
        check(AssistantMode.AMBIENT.voiceAllowed() && !AssistantMode.OFF.voiceAllowed() && !AssistantMode.OFF.agentAllowed());
        check(DockUrl.sharedOrigin("https://studio.example/pixel-assist").equals("https://studio.example"));
        check(DockUrl.sharedOrigin("https://studio.example/pixel-assist?pair=example") == null);
        check(DockUrl.sharedOrigin("http://studio.example") == null);
        var c = new CallState();
        check(!c.verifyConnected(1000));
        check(c.incoming() && c.clock(1000).equals("Incoming call"));
        check(c.begin() && c.clock(9000).equals("Connecting…"));
        check(c.verifyConnected(9000));
        c.minimize(); check(c.minimized && c.clock(18000).equals("00:09"));
        c.restore(); check(!c.minimized && c.clock(3609000).equals("1:00:00"));
        c.end(); c.setResponsePhase(CallState.Phase.SPEAKING);
        check(c.phase == CallState.Phase.CLOSED && c.clock(3609000).equals("00:00"));
        System.out.println("Modes, host boundaries, and native call-state/timer fixtures passed.");
    }
}
