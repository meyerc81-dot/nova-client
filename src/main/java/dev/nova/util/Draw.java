package dev.nova.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** 2D drawing helpers on top of GuiGraphics. All colours are ARGB. */
public final class Draw {
    /** Global alpha multiplier (used for fade in/out animations). */
    public static float alpha = 1f;

    private Draw() {}

    public static Minecraft mc() { return Minecraft.getInstance(); }

    public static float clamp(float v, float lo, float hi) { return v < lo ? lo : Math.min(v, hi); }
    public static float ease(float t) { t = clamp(t, 0f, 1f); float i = 1f - t; return 1f - i * i * i; }
    public static float smooth(float a, float b, float x) { float t = clamp((x - a) / (b - a), 0f, 1f); return t * t * (3f - 2f * t); }

    public static int mul(int c, float a) {
        int al = (int) (((c >>> 24) & 255) * clamp(a, 0f, 1f));
        return (al << 24) | (c & 0xFFFFFF);
    }
    /** Apply the global alpha. */
    public static int a(int c) { return mul(c, alpha); }
    /** rgb + alpha (0..1), global alpha applied. */
    public static int col(int rgb, float a) { return a(mul(0xFF000000 | (rgb & 0xFFFFFF), a)); }

    public static int lerp(int a, int b, float t) {
        t = clamp(t, 0f, 1f);
        int aa = (int) (((a >>> 24) & 255) + (((b >>> 24) & 255) - ((a >>> 24) & 255)) * t);
        int ar = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int ag = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int ab = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (aa << 24) | (ar << 16) | (ag << 8) | ab;
    }

    public static int hsb(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        float hh = h * 6f; int i = (int) hh; float f = hh - i;
        float p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float r, g, b;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    public static float[] toHsb(int rgb) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float d = max - min, h = 0;
        if (d > 0) {
            if (max == r) h = ((g - b) / d) % 6f;
            else if (max == g) h = (b - r) / d + 2f;
            else h = (r - g) / d + 4f;
            h /= 6f; if (h < 0) h += 1f;
        }
        return new float[]{h, max == 0 ? 0 : d / max, max};
    }

    public static int rainbow(float speed, float offset) {
        return hsb((System.currentTimeMillis() % 100000L) / 1000f * speed * 0.1f + offset, 0.75f, 1f);
    }

    /** Deterministic hash noise in [0,1). */
    public static float rand(int seed) {
        int h = seed * 0x9E3779B1;
        h ^= h >>> 15; h *= 0x85EBCA6B; h ^= h >>> 13; h *= 0xC2B2AE35; h ^= h >>> 16;
        return (h & 0xFFFFFF) / 16777216f;
    }

    // ---- shapes ----
    public static void rect(GuiGraphics g, int x, int y, int w, int h, int c) {
        if (w <= 0 || h <= 0) return;
        g.fill(x, y, x + w, y + h, a(c));
    }

    public static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
        if (w <= 0 || h <= 0) return;
        c = a(c);
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) { g.fill(x, y, x + w, y + h, c); return; }
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, c);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, c);
        }
        g.fill(x, y + r, x + w, y + h - r, c);
    }

    public static void outline(GuiGraphics g, int x, int y, int w, int h, int c) {
        c = a(c);
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y + 1, x + 1, y + h - 1, c);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, c);
    }

    public static void circle(GuiGraphics g, int cx, int cy, int r, int c, int step) {
        if (r <= 0) return;
        c = a(c);
        for (int dy = -r; dy < r; dy += step) {
            int half = (int) Math.sqrt((double) r * r - (double) dy * dy);
            g.fill(cx - half, cy + dy, cx + half, cy + Math.min(dy + step, r), c);
        }
    }

    /** Soft radial glow made of stacked translucent discs. */
    public static void glow(GuiGraphics g, float cx, float cy, float r, int rgb, float strength) {
        int steps = 6;
        for (int k = 0; k < steps; k++) {
            float rr = r * (1f - k / (float) steps);
            circle(g, (int) cx, (int) cy, (int) rr, mul(0xFF000000 | (rgb & 0xFFFFFF), strength / steps), 2);
        }
    }

    /** Rotated line/rectangle starting at (x,y), going 'len' pixels at 'deg' degrees. */
    public static void line(GuiGraphics g, float x, float y, int len, int thick, float deg, int c) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().rotate((float) Math.toRadians(deg));
        g.fill(0, -thick / 2, len, thick - thick / 2, a(c));
        g.pose().popMatrix();
    }

    // ---- text ----
    public static int tw(String s) { return mc().font.width(s); }
    public static void text(GuiGraphics g, String s, int x, int y, int c) { g.drawString(mc().font, s, x, y, a(c), false); }
    public static void textShadow(GuiGraphics g, String s, int x, int y, int c) { g.drawString(mc().font, s, x, y, a(c), true); }
    public static void textR(GuiGraphics g, String s, int xRight, int y, int c) { text(g, s, xRight - tw(s), y, c); }
    public static void textC(GuiGraphics g, String s, int cx, int y, int c) { text(g, s, cx - tw(s) / 2, y, c); }

    public static void scaled(GuiGraphics g, String s, float x, float y, float scale, int c, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawString(mc().font, s, 0, 0, a(c), shadow);
        g.pose().popMatrix();
    }

    /** Text whose characters ripple between two colours. */
    public static void gradText(GuiGraphics g, String s, float x, float y, float scale, int c1, int c2, float phase, float spacing) {
        float cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            float t = 0.5f + 0.5f * (float) Math.sin(phase + i * 0.8f);
            scaled(g, ch, cx, y, scale, lerp(c1, c2, t), false);
            cx += (tw(ch) + spacing) * scale;
        }
    }
}
