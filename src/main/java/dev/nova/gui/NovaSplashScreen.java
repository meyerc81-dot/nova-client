package dev.nova.gui;

import dev.nova.render.SkyData;
import dev.nova.util.Draw;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Launch animation shown once, right before the title screen. */
public class NovaSplashScreen extends Screen {
    private static final float TOTAL = 5.4f, FADE_AT = 4.6f;
    private static final String[] STATUS = {"Initializing Nova core", "Loading modules", "Generating nebula skybox", "Calibrating planets", "Compiling interface", "Ready"};
    private final Screen next;
    private final long start = System.nanoTime();
    private boolean done;

    public NovaSplashScreen(Screen next) { super(Component.literal("Nova Client")); this.next = next; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { /* cannot be closed with ESC; plays to the end */ }

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        float t = (System.nanoTime() - start) / 1e9f;
        // hold on the bar until the sky has been generated (max +6s)
        boolean skyReady = SkyData.ready() || t > TOTAL + 6f;
        if (t >= TOTAL && skyReady && !done) { done = true; Draw.alpha = 1f; this.minecraft.setScreen(next); return; }
        float fade = t > FADE_AT ? Math.min(1f, (t - FADE_AT) / (TOTAL - FADE_AT)) : 0f;
        if (t >= TOTAL) fade = 1f;
        Draw.alpha = 1f - fade;
        try { draw(g, t, fade, skyReady); } finally { Draw.alpha = 1f; }
    }

    private void draw(GuiGraphics g, float t, float fade, boolean skyReady) {
        int w = width, h = height, cx = w / 2, cy = h / 2 - 14;
        g.fillGradient(0, 0, w, h, Draw.a(0xFF05010D), Draw.a(0xFF170626));
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 1.6f);
        Draw.glow(g, w * 0.30f, h * 0.35f, h * 0.55f, 0x8A2BE2, 0.16f + 0.05f * pulse);
        Draw.glow(g, w * 0.72f, h * 0.62f, h * 0.50f, 0xFF3FB4, 0.12f + 0.05f * (1 - pulse));
        // twinkling stars
        for (int i = 0; i < 140; i++) {
            float tw = 0.3f + 0.7f * (0.5f + 0.5f * (float) Math.sin(t * (1 + Draw.rand(i) * 3) + i));
            g.fill((int) (Draw.rand(i * 3 + 1) * w), (int) (Draw.rand(i * 3 + 2) * h), (int) (Draw.rand(i * 3 + 1) * w) + 1 + (i % 7 == 0 ? 1 : 0), (int) (Draw.rand(i * 3 + 2) * h) + 1 + (i % 7 == 0 ? 1 : 0), Draw.col(0xFFFFFF, tw * 0.8f));
        }
        // orbiting planets
        int[] cols = {0xFFB36BFF, 0xFFFF5FD2, 0xFF6BD6FF};
        for (int i = 0; i < 3; i++) {
            float a = t * (0.9f - i * 0.22f) + i * 2.1f, rx = 120 + i * 38, ry = 34 + i * 12;
            int px = cx + (int) (Math.cos(a) * rx), py = cy + (int) (Math.sin(a) * ry);
            boolean front = Math.sin(a) > 0;
            if (!front) Draw.circle(g, px, py, 3 + i, Draw.mul(cols[i], 0.5f), 1);
            else { Draw.glow(g, px, py, 14, cols[i] & 0xFFFFFF, 0.35f); Draw.circle(g, px, py, 3 + i, cols[i], 1); }
        }
        // logo
        String logo = "NOVA";
        float scale = 5f; float lw = 0;
        for (char c : logo.toCharArray()) lw += (Draw.tw(String.valueOf(c)) + 3) * scale;
        lw -= 3 * scale;
        Draw.glow(g, cx, cy + 14, 90, 0xB36BFF, 0.22f + 0.08f * pulse);
        float x = cx - lw / 2f;
        for (int i = 0; i < logo.length(); i++) {
            String ch = String.valueOf(logo.charAt(i));
            float p = Draw.ease((t - (0.5f + 0.18f * i)) / 0.6f);
            float base = Draw.alpha; Draw.alpha = base * p;
            int c = Draw.lerp(0xFFB36BFF, 0xFFFF5FD2, 0.5f + 0.5f * (float) Math.sin(t * 2f + i));
            Draw.scaled(g, ch, x, cy - 4 + (1f - p) * 16f, scale, c, true);
            Draw.alpha = base;
            x += (Draw.tw(ch) + 3) * scale;
        }
        // CLIENT
        float cp = Draw.ease((t - 1.7f) / 0.8f);
        if (cp > 0) {
            float base = Draw.alpha; Draw.alpha = base * cp;
            String s = "C L I E N T";
            float spacing = (1f - cp) * 8f;
            StringBuilder sb = new StringBuilder();
            for (char c : s.toCharArray()) { sb.append(c); }
            float sx = cx - (Draw.tw(s) * 1.5f) / 2f - spacing * 2;
            Draw.scaled(g, sb.toString(), sx, cy + 44, 1.5f, 0xFFD8D0F0, false);
            Draw.alpha = base;
        }
        // progress bar
        int bw = 240, bx = cx - bw / 2, by = cy + 78;
        float raw = Draw.clamp((t - 0.7f) / 3.6f, 0f, 1f);
        float prog = raw * raw * (3f - 2f * raw);
        if (!skyReady) prog = Math.min(prog, 0.96f);
        if (t > 0.7f) {
            Draw.rrect(g, bx, by, bw, 6, 3, 0xFF1A1230);
            int fw = (int) (bw * prog);
            if (fw > 2) {
                Draw.rrect(g, bx, by, fw, 6, 3, 0xFFB36BFF);
                Draw.rect(g, bx + Math.max(0, fw - 24), by + 1, Math.min(24, fw), 4, Draw.mul(0xFFFF5FD2, 0.9f));
                float sh = ((t * 1.4f) % 1f) * (fw + 30) - 30;
                for (int i = 0; i < 30; i++) {
                    int sxp = bx + (int) sh + i;
                    if (sxp >= bx && sxp < bx + fw) g.fill(sxp, by, sxp + 1, by + 6, Draw.col(0xFFFFFF, 0.25f * (1f - Math.abs(i - 15) / 15f)));
                }
            }
            String status = STATUS[Math.min(STATUS.length - 1, (int) (prog * STATUS.length))];
            Draw.text(g, status + "...", bx, by + 12, 0xFFB8B0D8);
            Draw.textR(g, (int) (prog * 100) + "%", bx + bw, by + 12, 0xFFB8B0D8);
        }
        Draw.textC(g, "Nova Client  v1.0", cx, h - 16, Draw.mul(0xFF8D86B0, 0.8f));
    }
}
