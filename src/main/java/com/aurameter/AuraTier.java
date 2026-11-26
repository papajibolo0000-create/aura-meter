package com.aurameter;

public enum AuraTier {
    COOKED("Cooked", 0xFF4D4D, Long.MIN_VALUE, 0),
    MID("Mid", 0xE0E0E0, 0, 1000),
    MAIN("Main Character", 0x00F5D4, 1000, 5000),
    GOAT("GOAT", 0xFFD700, 5000, Long.MAX_VALUE);

    public final String label;
    public final int rgb;
    public final long min, next;

    AuraTier(String label, int rgb, long min, long next) {
        this.label = label; this.rgb = rgb; this.min = min; this.next = next;
    }

    public static AuraTier of(long aura) {
        if (aura < 0) return COOKED;
        if (aura < 1000) return MID;
        if (aura < 5000) return MAIN;
        return GOAT;
    }

    /** 0..1 progress towards the next tier. */
    public float progress(long aura) {
        switch (this) {
            case COOKED: return clamp((aura + 1000) / 1000.0);
            case GOAT: return 1f;
            default: return clamp((aura - min) / (double) (next - min));
        }
    }

    public String nextLabel() {
        switch (this) {
            case COOKED: return "MID";
            case MID: return "MAIN";
            case MAIN: return "GOAT";
            default: return "MAX";
        }
    }

    private static float clamp(double v) { return (float) Math.max(0, Math.min(1, v)); }
}
