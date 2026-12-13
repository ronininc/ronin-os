package org.ronininc.kingmaker.pixel;

import java.util.Locale;

/** Presentation state only; the controller must supply authenticated Bridge events. */
final class CallState {
    enum Phase { IDLE, INCOMING, CONNECTING, LISTENING, THINKING, SPEAKING, CLOSED }
    Phase phase = Phase.IDLE;
    boolean minimized, speaker, muted;
    long connectedAt = -1L;

    boolean incoming() {
        if (phase != Phase.IDLE && phase != Phase.CLOSED) return false;
        reset(Phase.INCOMING);
        return true;
    }
    boolean begin() {
        if (phase != Phase.IDLE && phase != Phase.INCOMING && phase != Phase.CLOSED) return false;
        reset(Phase.CONNECTING);
        return true;
    }
    boolean verifyConnected(long monotonicMs) {
        if (phase != Phase.CONNECTING || monotonicMs < 0) return false;
        connectedAt = monotonicMs;
        phase = Phase.LISTENING;
        return true;
    }
    void setResponsePhase(Phase next) {
        if (connectedAt >= 0 && (next == Phase.LISTENING || next == Phase.THINKING || next == Phase.SPEAKING)) phase = next;
    }
    void minimize() { if (phase == Phase.CONNECTING || connectedAt >= 0) minimized = true; }
    void restore() { minimized = false; }
    void end() { reset(Phase.CLOSED); }

    private void reset(Phase next) {
        phase = next;
        minimized = false;
        speaker = false;
        muted = false;
        connectedAt = -1L;
    }
    String clock(long monotonicMs) {
        if (phase == Phase.INCOMING) return "Incoming call";
        if (phase == Phase.CONNECTING) return "Connecting…";
        if (connectedAt < 0L) return "00:00";
        long elapsed = Math.max(0L, monotonicMs - connectedAt) / 1000L;
        return elapsed >= 3600
                ? String.format(Locale.ROOT, "%d:%02d:%02d", elapsed / 3600, elapsed / 60 % 60, elapsed % 60)
                : String.format(Locale.ROOT, "%02d:%02d", elapsed / 60, elapsed % 60);
    }
}
