package com.aurameter.client;

import com.aurameter.AuraPayload;
import com.aurameter.AuraTier;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

public final class AuraHud {
    private record Popup(int delta, String reason, long start) {}

    static long total = 0;
    private static double shown = 0;
    private static long lastMs = 0;
    private static final List<Popup> POPUPS = new ArrayList<>();

    private AuraHud() {}

    public static long total() { return total; }

    public static void onUpdate(AuraPayload p) {
        total = p.total();
        if (AuraConfig.popups && p.delta() != 0 && !p.reason().isEmpty()) {
            POPUPS.add(0, new Popup(p.delta(), p.reason(), Util.getMillis()));
            while (POPUPS.size() > 4) POPUPS.remove(POPUPS.size() - 1);
        }
    }

    public static void reset() { total = 0; shown = 0; POPUPS.clear(); }

    private static int argb(int a, int rgb) { return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF); }

    public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Font font = mc.font;
        long now = Util.getMillis();
        float dtSec = lastMs == 0 ? 0f : Math.min(0.1f, (now - lastMs) / 1000f);
        lastMs = now;

        double diff = total - shown;
        if (Math.abs(diff) < 0.5) shown = total;
        else shown += diff * Math.min(1.0, dtSec * 8.0);
        long val = Math.round(shown);

        AuraTier tier = AuraTier.of(total);
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        final int W = 124, H = 40, M = 8;
        String c = AuraConfig.corner;
        boolean right = c.endsWith("right");
        boolean bottom = c.startsWith("bottom");
        int x = right ? sw - W - M : M;
        int y = bottom ? sh - H - M : M;

        // glass panel
        g.fill(x, y, x + W, y + H, 0x99101418);
        g.fill(x + 1, y + 1, x + W - 1, y + 2, 0x22FFFFFF);
        g.outline(x, y, W, H, argb(0x99, tier.rgb));

        // tier + next
        g.text(font, tier.label.toUpperCase(), x + 8, y + 6, argb(255, tier.rgb), false);
        String nxt = tier == AuraTier.GOAT ? "MAX" : "> " + tier.nextLabel();
        g.text(font, nxt, x + W - 8 - font.width(nxt), y + 6, 0xFF9A9A9A, false);

        // animated counter
        g.text(font, String.format("%,d", val), x + 8, y + 18, 0xFFFFFFFF, true);

        // progress bar
        int bx = x + 8, by = y + H - 9, bw = W - 16, bh = 4;
        g.fill(bx, by, bx + bw, by + bh, 0x44FFFFFF);
        int fw = Math.round(bw * tier.progress(total));
        if (fw > 0) g.fill(bx, by, bx + fw, by + bh, argb(255, tier.rgb));

        // popups
        POPUPS.removeIf(p -> now - p.start() > 2200);
        int py = bottom ? y - 6 - 16 : y + H + 6;
        int step = bottom ? -20 : 20;
        for (Popup p : POPUPS) {
            long age = now - p.start();
            float t = Math.min(1f, age / 300f);
            float ease = 1f - (1f - t) * (1f - t) * (1f - t);
            float alpha = age > 1700 ? 1f - (age - 1700) / 500f : 1f;
            int a = (int) (alpha * 255);
            if (a < 8) continue;
            String text = (p.delta() > 0 ? "+" : "") + p.delta() + "  " + p.reason();
            int pw = font.width(text) + 14;
            int off = (int) ((1f - ease) * 40);
            int px = right ? x + W - pw + off : x - off;
            int accent = p.delta() > 0 ? 0x5EEA8A : 0xFF4D4D;
            g.fill(px, py, px + pw, py + 16, argb((int) (alpha * 0x99), 0x101418));
            g.fill(px, py, px + 2, py + 16, argb(a, accent));
            g.text(font, text, px + 8, py + 4, argb(a, accent), false);
            py += step;
        }
    }
}
