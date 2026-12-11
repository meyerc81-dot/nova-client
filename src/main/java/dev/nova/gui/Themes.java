package dev.nova.gui;

import dev.nova.config.GuiSettings;
import dev.nova.util.Draw;
import net.minecraft.client.gui.GuiGraphics;

public final class Themes {
    private Themes() {}

    public static final Theme[] ALL = {new Crimson(), new Snowy(), new Hive(), new Dragon()};

    public static Theme current() { return ALL[Math.floorMod(GuiSettings.theme, ALL.length)]; }

    private static void bg(GuiGraphics g, int x, int y, int w, int h, int top, int bottom) {
        g.fillGradient(x, y, x + w, y + h, Draw.a(top), Draw.a(bottom));
    }

    // -------------------------------------------------- 1) RED, animated
    static final class Crimson extends Theme {
        Crimson() { super("Crimson", "Animated red embers", 0xFFFF2D4A, 0xFFFF8A3D, 0xFF160407, 0xFF3A0A12, 0xCC2A0A10, 0xDD4A1018, 0xFFFFE9E9, 0xFFC99A9F); }
        @Override public void paint(GuiGraphics g, int x, int y, int w, int h, float t) {
            bg(g, x, y, w, h, top, bottom);
            float p = 0.5f + 0.5f * (float) Math.sin(t * 1.3f);
            Draw.glow(g, x + w * 0.25f + (float) Math.sin(t * 0.5f) * 40, y + h * 0.95f, h * 0.7f, 0xFF2030, 0.22f + 0.12f * p);
            Draw.glow(g, x + w * 0.85f + (float) Math.cos(t * 0.4f) * 30, y + h * 0.15f, h * 0.5f, 0xCC0011, 0.14f + 0.08f * (1 - p));
            // sweeping light beam
            float bx = ((t * 60f) % (w + 160)) - 80;
            for (int i = 0; i < 60; i += 2) {
                float f = 1f - Math.abs(i - 30) / 30f;
                g.fill((int) (x + bx + i), y, (int) (x + bx + i + 2), y + h, Draw.col(0xFF3040, 0.07f * f));
            }
            // embers
            for (int i = 0; i < 46; i++) {
                float sp = 12 + Draw.rand(i * 7 + 2) * 34;
                float yy = h - ((t * sp + Draw.rand(i * 7 + 4) * h * 3) % (h + 12));
                float xx = Draw.rand(i * 7 + 1) * w + (float) Math.sin(t * 1.5f + i) * 6;
                int s = 1 + (int) (Draw.rand(i * 7 + 3) * 2.5f);
                float a = 0.2f + 0.8f * Math.max(0f, yy / h);
                g.fill((int) (x + xx), (int) (y + yy), (int) (x + xx) + s, (int) (y + yy) + s, Draw.col(Draw.rand(i) > 0.5f ? 0xFF6A2A : 0xFFB04A, a));
            }
            // lava wave
            for (int c = 0; c < w; c += 2) {
                float hh = 7 + (float) Math.sin(c * 0.06f + t * 2f) * 3 + (float) Math.sin(c * 0.13f - t * 1.4f) * 2;
                g.fill(x + c, (int) (y + h - hh), x + c + 2, y + h, Draw.col(0xFF2A3A, 0.38f));
            }
        }
    }

    // -------------------------------------------------- 2) SNOWY FALL
    static final class Snowy extends Theme {
        Snowy() { super("Snowy Fall", "Quiet winter snowfall", 0xFF7FD6FF, 0xFFD8F1FF, 0xFF0A1B30, 0xFF1D4B70, 0xCC102A44, 0xDD1B4264, 0xFFF2FAFF, 0xFFA9C6DD); }
        @Override public void paint(GuiGraphics g, int x, int y, int w, int h, float t) {
            bg(g, x, y, w, h, top, bottom);
            Draw.glow(g, x + w * 0.5f, y - 20, w * 0.55f, 0x6FD0FF, 0.12f + 0.04f * (float) Math.sin(t * 0.7f));
            for (int i = 0; i < 90; i++) {
                float size = 1 + Draw.rand(i * 5 + 1) * 2.6f;
                float sp = 9 + size * 13;
                float yy = ((t * sp + Draw.rand(i * 5 + 2) * h * 3) % (h + 10)) - 5;
                float xx = Draw.rand(i * 5 + 3) * w + (float) Math.sin(t * 0.8f + i) * 9;
                int s = (int) size; float a = 0.45f + 0.55f * Draw.rand(i * 5 + 4);
                int px = (int) (x + xx), py = (int) (y + yy);
                if (s >= 3) { g.fill(px - 1, py, px + 2, py + 1, Draw.col(0xFFFFFF, a)); g.fill(px, py - 1, px + 1, py + 2, Draw.col(0xFFFFFF, a)); }
                g.fill(px, py, px + Math.max(1, s - 1), py + Math.max(1, s - 1), Draw.col(0xFFFFFF, a));
            }
            for (int c = 0; c < w; c += 2) {
                float hh = 11 + (float) Math.sin(c * 0.05f) * 3 + (float) Math.sin(c * 0.11f + 1f) * 2;
                g.fill(x + c, (int) (y + h - hh), x + c + 2, y + h, Draw.col(0xEAF6FF, 0.85f));
            }
        }
    }

    // -------------------------------------------------- 3) BEE HIVE
    static final class Hive extends Theme {
        Hive() { super("Bee Hive", "Honeycomb and busy bees", 0xFFFFC21A, 0xFFFF8A00, 0xFF1C1204, 0xFF47300A, 0xCC2E1E06, 0xDD4A310A, 0xFFFFF4D6, 0xFFD2B47A); }
        @Override public void paint(GuiGraphics g, int x, int y, int w, int h, float t) {
            bg(g, x, y, w, h, top, bottom);
            float r = 18f, hh = r * 0.866f;
            int cols = (int) (w / (1.5f * r)) + 2, rows = (int) (h / (2 * hh)) + 2;
            for (int cx = -1; cx < cols; cx++) {
                for (int cy = -1; cy < rows; cy++) {
                    float px = x + cx * 1.5f * r, py = y + cy * 2 * hh + (cx % 2 != 0 ? hh : 0);
                    int id = (cx + 3) * 31 + (cy + 3);
                    float pulse = 0.5f + 0.5f * (float) Math.sin(t * 1.2f + Draw.rand(id) * 6.28f);
                    if (Draw.rand(id + 99) > 0.78f) {   // glowing honey cell
                        for (int dy = (int) -hh; dy <= hh; dy += 2) {
                            float half = r - Math.abs(dy) / hh * (r / 2f);
                            g.fill((int) (px - half) + 1, (int) (py + dy), (int) (px + half) - 1, (int) (py + dy) + 2, Draw.col(0xFFB020, 0.10f + 0.14f * pulse));
                        }
                    }
                    int lc = Draw.col(0xFFC21A, 0.20f);
                    Draw.line(g, px - r / 2, py - hh, (int) r, 1, 0, lc);
                    Draw.line(g, px + r / 2, py - hh, (int) r, 1, 60, lc);
                    Draw.line(g, px + r, py, (int) r, 1, 120, lc);
                }
            }
            // bees
            for (int i = 0; i < 7; i++) {
                float sp = 22 + Draw.rand(i * 3 + 1) * 28;
                float bx = ((t * sp + Draw.rand(i * 3 + 2) * (w + 60)) % (w + 60)) - 30;
                float by = Draw.rand(i * 3 + 3) * (h - 40) + 12 + (float) Math.sin(t * 3f + i) * 8;
                bee(g, (int) (x + bx), (int) (y + by), t, i);
            }
        }
        private void bee(GuiGraphics g, int bx, int by, float t, int i) {
            int flap = (int) (Math.sin(t * 40f + i) * 2);
            g.fill(bx - 2, by - 5 + flap, bx + 2, by - 2, Draw.col(0xFFFFFF, 0.55f));
            g.fill(bx + 1, by - 5 - flap, bx + 5, by - 2, Draw.col(0xFFFFFF, 0.55f));
            g.fill(bx, by - 2, bx + 8, by + 3, Draw.a(0xFFFFC21A));
            g.fill(bx + 2, by - 2, bx + 3, by + 3, Draw.a(0xFF1A1205));
            g.fill(bx + 5, by - 2, bx + 6, by + 3, Draw.a(0xFF1A1205));
            g.fill(bx + 8, by - 1, bx + 10, by + 2, Draw.a(0xFF1A1205));
            g.fill(bx - 2, by, bx, by + 1, Draw.a(0xFF1A1205));
        }
    }

    // -------------------------------------------------- 4) DRAGON'S EMPIRE
    static final class Dragon extends Theme {
        Dragon() { super("Dragon's Empire", "Gold, fire and dragonflight", 0xFFF2B134, 0xFFD6281E, 0xFF0A0305, 0xFF2B0709, 0xCC1E0608, 0xDD3A0C10, 0xFFFFEFD0, 0xFFCFA98A); }
        @Override public void paint(GuiGraphics g, int x, int y, int w, int h, float t) {
            bg(g, x, y, w, h, top, bottom);
            Draw.glow(g, x + w * 0.5f, y + h * 1.05f, w * 0.55f, 0xFF4A10, 0.22f + 0.06f * (float) Math.sin(t * 1.1f));
            // mountain silhouette
            for (int c = 0; c < w; c += 3) {
                float m = 22 + (float) Math.abs(Math.sin(c * 0.021f + 1f)) * 26 + (float) Math.sin(c * 0.09f) * 4;
                g.fill(x + c, (int) (y + h - m), x + c + 3, y + h, Draw.a(0xFF0B0204));
            }
            // embers
            for (int i = 0; i < 40; i++) {
                float sp = 10 + Draw.rand(i * 7 + 2) * 30;
                float yy = h - ((t * sp + Draw.rand(i * 7 + 4) * h * 3) % (h + 12));
                float xx = Draw.rand(i * 7 + 1) * w + (float) Math.sin(t * 1.2f + i) * 7;
                g.fill((int) (x + xx), (int) (y + yy), (int) (x + xx) + 2, (int) (y + yy) + 2, Draw.col(0xFF8A2A, 0.3f + 0.7f * Math.max(0f, yy / h)));
            }
            dragon(g, x, y, w, h, t);
        }
        private void dragon(GuiGraphics g, int x, int y, int w, int h, float t) {
            float phase = (t / 16f) % 1f;
            float hx = x + w * (1.25f - 1.55f * phase), by = y + h * 0.28f + (float) Math.sin(phase * 12.56f) * h * 0.06f;
            int body = Draw.a(0xFF2A0509), edge = Draw.a(0xFF6A1010);
            for (int i = 16; i >= 0; i--) {
                float sx = hx + i * 9f, sy = by + (float) Math.sin(t * 3f + i * 0.55f) * 7f;
                int r = Math.max(2, 7 - i / 3);
                Draw.circle(g, (int) sx, (int) sy, r + 1, edge, 1);
                Draw.circle(g, (int) sx, (int) sy, r, body, 1);
                if (i % 2 == 0 && i > 0) g.fill((int) sx - 1, (int) sy - r - 3, (int) sx + 1, (int) sy - r, Draw.a(0xFFF2B134));
                if (i == 4 || i == 5) {   // wings
                    float flap = (float) Math.sin(t * 5f) * 22f;
                    for (int k = 0; k < 3; k++) Draw.line(g, sx, sy - r, 30 - k * 6, 2, -75 + flap - k * 14, i == 4 ? 0xFF4A0A0E : 0xFF35070B);
                }
            }
            float hy = by + (float) Math.sin(t * 3f) * 7f;
            Draw.circle(g, (int) hx - 3, (int) hy, 8, body, 1);
            g.fill((int) hx - 9, (int) hy - 1, (int) hx - 4, (int) hy + 3, body);
            g.fill((int) hx - 4, (int) hy - 3, (int) hx - 2, (int) hy - 1, Draw.a(0xFFF2B134));   // eye
            Draw.line(g, hx - 1, hy - 6, 8, 2, -130, 0xFFF2B134);   // horns
            Draw.line(g, hx + 2, hy - 6, 8, 2, -110, 0xFFF2B134);
            for (int k = 0; k < 8; k++) {   // fire breath
                float f = (t * 3f + k * 0.37f) % 1f;
                g.fill((int) (hx - 10 - f * 36), (int) (hy + 1 + (Draw.rand(k) - 0.5f) * f * 10), (int) (hx - 8 - f * 36), (int) (hy + 3 + (Draw.rand(k) - 0.5f) * f * 10), Draw.col(k % 2 == 0 ? 0xFFB030 : 0xFF4A1A, 1f - f));
            }
        }
    }
}
