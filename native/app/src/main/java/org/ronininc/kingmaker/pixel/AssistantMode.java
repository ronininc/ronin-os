package org.ronininc.kingmaker.pixel;

enum AssistantMode {
    MUTED("Muted"), AMBIENT("Ambient"), OFF("Off");
    final String label;
    AssistantMode(String value) { label = value; }
    boolean voiceAllowed() { return this == AMBIENT; }
    boolean agentAllowed() { return this != OFF; }
    static AssistantMode stored(String value) {
        try { return value == null ? MUTED : valueOf(value); }
        catch (IllegalArgumentException error) { return MUTED; }
    }
}
