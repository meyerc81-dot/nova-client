package dev.nova.gui;

import dev.nova.NovaClient;
import dev.nova.config.ConfigManager;
import dev.nova.config.GuiSettings;
import dev.nova.module.Category;
import dev.nova.module.Module;
import dev.nova.setting.*;
import dev.nova.util.Draw;
import dev.nova.util.Keys;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.*;

/** Nova Client menu. Opened with RIGHT SHIFT. Input is polled via GLFW so it is independent of screen-input API changes. */
public class ClickGuiScreen extends Screen {
    private static final int SIDE = 108;
    private static final String[] TABS = {"Visuals", "HUD", "Player", "Settings"};

    interface Action { void run(int btn); }
    interface Drag { void run(double mx); }
    static final class Hit { int x, y, w, h; Action click; Drag drag; boolean clipped; }

    private final long openAt = System.nanoTime();
    private long last = openAt;
    private float dt = 0.016f;
    private boolean closing; private long closeAt;
    private int tab; private float tabY = -1;
    private float scroll, scrollTarget, contentH;
    private final List<Hit> hits = new ArrayList<>();
    private Hit active;
    private Module binding; private final boolean[] prevKeys = new boolean[400];
    private ColorSetting openColor;
    private final Map<String, Float> anims = new HashMap<>();
    private final Map<ColorSetting, Float> colorAnim = new HashMap<>();
    private Theme prevTheme; private float themeFade = 1f;
    private final boolean[] mouseDown = new boolean[2];
    private boolean prevMenuKey = true;
    private int wx, wy, ww, wh, cx, cy, cw, ch;
    private int accent, accent2, cardCol, cardHover, textCol, dimCol;

    public ClickGuiScreen() { super(Component.literal("Nova Client")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void onClose() {
        if (!closing) { closing = true; closeAt = System.nanoTime(); }
    }

    @Override public void removed() { ConfigManager.save(NovaClient.I.modules); }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrollTarget = Draw.clamp(scrollTarget - (float) scrollY * 26f, 0f, Math.max(0f, contentH - ch));
        return true;
    }

    private float anim(String key, float target, float speed) {
        float c = anims.getOrDefault(key, target);
        c += (target - c) * Math.min(1f, dt * speed * GuiSettings.speed.f());
        anims.put(key, c);
        return c;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private boolean inContent(double mx, double my) { return in(mx, my, cx, cy, cw, ch); }

    private void hit(int x, int y, int w, int h, boolean clipped, Action click, Drag drag) {
        if (clipped && (y + h < cy || y > cy + ch)) return;
        Hit hh = new Hit(); hh.x = x; hh.y = y; hh.w = w; hh.h = h; hh.click = click; hh.drag = drag; hh.clipped = clipped;
        hits.add(hh);
    }

    // ------------------------------------------------------------ input (polled)
    private void pollInput(int mx, int my) {
        long win = GLFW.glfwGetCurrentContext();
        for (int b = 0; b < 2; b++) {
            boolean d = GLFW.glfwGetMouseButton(win, b) == GLFW.GLFW_PRESS;
            if (d && !mouseDown[b] && !closing) press(mx, my, b);
            if (!d && mouseDown[b] && b == 0) active = null;
            mouseDown[b] = d;
        }
        if (mouseDown[0] && active != null && active.drag != null) active.drag.run(mx);

        boolean menuKey = Keys.down(NovaClient.MENU_KEY);
        if (binding != null) {
            for (int k = 32; k < 349; k++) {
                boolean d = Keys.down(k);
                if (d && !prevKeys[k]) {
                    if (k == GLFW.GLFW_KEY_ESCAPE) { /* cancel */ }
                    else if (k == GLFW.GLFW_KEY_DELETE || k == GLFW.GLFW_KEY_BACKSPACE) binding.key = -1;
                    else binding.key = k;
                    binding = null; break;
                }
            }
            for (int k = 32; k < 349; k++) prevKeys[k] = Keys.down(k);
        } else if (menuKey && !prevMenuKey) onClose();
        prevMenuKey = menuKey;
    }

    private void press(int mx, int my, int btn) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!in(mx, my, h.x, h.y, h.w, h.h)) continue;
            if (h.clipped && !inContent(mx, my)) continue;
            if (h.drag != null && btn == 0) { active = h; h.drag.run(mx); }
            if (h.click != null) h.click.run(btn);
            return;
        }
    }

    // ------------------------------------------------------------ render
    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        dt = Math.min(0.05f, (now - last) / 1e9f); last = now;
        float t = (now - openAt) / 1e9f;
        float open = Draw.ease(Math.min(1f, t / 0.35f));
        if (closing) {
            float c = Math.min(1f, (now - closeAt) / 1e9f / 0.2f);
            open *= 1f - c;
            if (c >= 1f) { Draw.alpha = 1f; this.minecraft.setScreen(null); return; }
        }
        lastMouseY = mouseY;
        pollInput(mouseX, mouseY);
        try {
            draw(g, mouseX, mouseY, t, open);
        } finally { Draw.alpha = 1f; }
    }

    private void draw(GuiGraphics g, int mx, int my, float t, float open) {
        Theme cur = Themes.current();
        if (themeFade < 1f) themeFade = Math.min(1f, themeFade + dt * 2.5f);
        Theme prev = prevTheme != null ? prevTheme : cur;
        accent = Draw.lerp(prev.accent, cur.accent, themeFade); accent2 = Draw.lerp(prev.accent2, cur.accent2, themeFade);
        cardCol = Draw.lerp(prev.card, cur.card, themeFade); cardHover = Draw.lerp(prev.cardHover, cur.cardHover, themeFade);
        textCol = Draw.lerp(prev.text, cur.text, themeFade); dimCol = Draw.lerp(prev.dim, cur.dim, themeFade);

        // per-frame animation state
        for (Module m : NovaClient.I.modules.all) {
            m.expandAnim += ((m.expanded ? 1f : 0f) - m.expandAnim) * Math.min(1f, dt * 12f);
            m.toggleAnim += ((m.enabled ? 1f : 0f) - m.toggleAnim) * Math.min(1f, dt * 12f);
            for (Setting s : m.settings) if (s instanceof ColorSetting c) colorAnim.putIfAbsent(c, 0f);
        }
        for (Map.Entry<ColorSetting, Float> e : colorAnim.entrySet())
            e.setValue(e.getValue() + (((openColor == e.getKey()) ? 1f : 0f) - e.getValue()) * Math.min(1f, dt * 12f));

        hits.clear();
        Draw.alpha = open;

        // screen dim
        int a1 = (int) (255 * GuiSettings.dim.value * open * 0.8f), a2 = (int) (255 * GuiSettings.dim.value * open);
        g.fillGradient(0, 0, width, height, (a1 << 24) | (cur.accent & 0x3F3F3F), a2 << 24);

        ww = Math.min(540, width - 24); wh = Math.min(330, height - 24);
        wx = (width - ww) / 2; wy = (height - wh) / 2;

        g.pose().pushMatrix();
        g.pose().translate(0, (1f - open) * 16f);

        Draw.rrect(g, wx - 1, wy - 1, ww + 2, wh + 2, 6, Draw.mul(accent, 0.6f));
        Draw.rrect(g, wx, wy, ww, wh, 5, 0xFF0B0B10);
        g.enableScissor(wx, wy, wx + ww, wy + wh);

        if (GuiSettings.particles.value) {
            if (themeFade < 1f) {
                float base = Draw.alpha;
                Draw.alpha = base * (1f - themeFade); prev.paint(g, wx, wy, ww, wh, t);
                Draw.alpha = base * themeFade; cur.paint(g, wx, wy, ww, wh, t);
                Draw.alpha = base;
            } else cur.paint(g, wx, wy, ww, wh, t);
        } else g.fillGradient(wx, wy, wx + ww, wy + wh, Draw.a(cur.top), Draw.a(cur.bottom));

        sidebar(g, mx, my, t);

        cx = wx + SIDE + 12; cw = ww - SIDE - 24; cy = wy + 40; ch = wh - 40 - 22;
        header(g, t);

        scroll += (scrollTarget - scroll) * Math.min(1f, dt * 14f);
        g.enableScissor(cx - 2, cy, cx + cw + 2, cy + ch);
        int y0 = cy - (int) scroll, y = y0;
        if (tab == 3) y = settingsTab(g, mx, my, t, y);
        else {
            Category cat = Category.values()[tab];
            for (Module m : NovaClient.I.modules.of(cat)) y += card(g, m, cx, y, cw, mx, my) + 6;
        }
        contentH = y - y0;
        scrollTarget = Draw.clamp(scrollTarget, 0f, Math.max(0f, contentH - ch));
        g.disableScissor();

        // scrollbar
        if (contentH > ch) {
            int bh = Math.max(16, (int) (ch * ch / contentH));
            int by = cy + (int) ((ch - bh) * (scroll / Math.max(1f, contentH - ch)));
            Draw.rrect(g, cx + cw + 3, by, 2, bh, 1, Draw.mul(accent, 0.7f));
        }
        Draw.text(g, "RSHIFT: close   |   Left click: toggle   |   Right click: settings", cx, wy + wh - 13, Draw.mul(dimCol, 0.8f));

        g.disableScissor();
        g.pose().popMatrix();
    }

    private void sidebar(GuiGraphics g, int mx, int my, float t) {
        g.fill(wx, wy, wx + SIDE, wy + wh, Draw.a(0x77000000));
        g.fill(wx + SIDE, wy, wx + SIDE + 1, wy + wh, Draw.mul(accent, 0.35f * Draw.alpha));
        // logo with orbiting dot
        Draw.gradText(g, "NOVA", wx + 14, wy + 13, 2.0f, accent, accent2, t * 2f, 1f);
        Draw.scaled(g, "C L I E N T", wx + 15, wy + 33, 0.8f, dimCol, false);
        float ox = wx + SIDE - 20 + (float) Math.cos(t * 2f) * 6, oy = wy + 22 + (float) Math.sin(t * 2f) * 3;
        Draw.circle(g, (int) ox, (int) oy, 2, accent2, 1);

        for (int i = 0; i < TABS.length; i++) {
            int ty = i < 3 ? wy + 56 + i * 26 : wy + wh - 54;
            if (tabY < 0) tabY = ty;
            if (i == tab) tabY += (ty - tabY) * Math.min(1f, dt * 14f);
            final int idx = i;
            boolean hov = in(mx, my, wx + 8, ty, SIDE - 16, 22);
            float hv = anim("tab" + i, hov ? 1f : 0f, 14f);
            if (hv > 0.02f && i != tab) Draw.rrect(g, wx + 8, ty, SIDE - 16, 22, 4, Draw.mul(accent, 0.12f * hv));
            int col = i == tab ? 0xFFFFFFFF : Draw.lerp(dimCol, textCol, hv);
            Draw.text(g, TABS[i], wx + 22 + (int) (hv * 2), ty + 7, col);
            hit(wx + 8, ty, SIDE - 16, 22, false, b -> { tab = idx; scrollTarget = 0; scroll = 0; }, null);
        }
        int hy = (int) tabY;
        Draw.rrect(g, wx + 8, hy, SIDE - 16, 22, 4, Draw.mul(accent, 0.26f));
        Draw.rect(g, wx + 8, hy + 4, 2, 14, accent);
        Draw.text(g, "v1.0  Nova", wx + 14, wy + wh - 14, Draw.mul(dimCol, 0.7f));
    }

    private void header(GuiGraphics g, float t) {
        String title = TABS[tab];
        Draw.gradText(g, title, cx, wy + 12, 1.6f, accent, accent2, t * 1.5f, 0f);
        if (tab < 3) {
            List<Module> l = NovaClient.I.modules.of(Category.values()[tab]);
            int on = 0; for (Module m : l) if (m.enabled) on++;
            Draw.textR(g, on + "/" + l.size() + " enabled", cx + cw, wy + 18, dimCol);
        } else Draw.textR(g, "Themes & interface", cx + cw, wy + 18, dimCol);
        Draw.rect(g, cx, wy + 34, cw, 1, Draw.mul(accent, 0.3f));
    }

    // ------------------------------------------------------------ module card
    private int settingsHeight(Module m) {
        int h = 8;
        for (Setting s : m.settings) if (s.visible.getAsBoolean()) h += rowHeight(s);
        return h + 18 + 4;
    }

    private int rowHeight(Setting s) {
        if (s instanceof NumberSetting) return 28;
        if (s instanceof ColorSetting c) return 18 + (int) (70 * colorAnim.getOrDefault(c, 0f));
        return 18;
    }

    private int card(GuiGraphics g, Module m, int x, int y, int w, int mx, int my) {
        final int hh = 28;
        int total = hh + (int) (settingsHeight(m) * m.expandAnim);
        boolean hov = inContent(mx, my) && in(mx, my, x, y, w, hh);
        float hv = anim("h:" + m.name, hov ? 1f : 0f, 14f);
        Draw.rrect(g, x, y, w, total, 5, Draw.lerp(cardCol, cardHover, hv));
        if (m.toggleAnim > 0.01f) {
            Draw.rrect(g, x, y, w, total, 5, Draw.mul(accent, 0.14f * m.toggleAnim));
            Draw.rrect(g, x, y + 5, 3, hh - 10, 1, Draw.mul(accent, m.toggleAnim));
        }
        Draw.text(g, m.name, x + 12, y + (GuiSettings.descriptions.value ? 6 : 10), Draw.lerp(textCol, 0xFFFFFFFF, m.toggleAnim));
        if (GuiSettings.descriptions.value) Draw.scaled(g, m.description, x + 12, y + 17, 0.75f, dimCol, false);

        // toggle switch
        int sx = x + w - 36, sy = y + 8;
        Draw.rrect(g, sx, sy, 26, 12, 6, Draw.lerp(0xFF2A2A34, accent, m.toggleAnim));
        Draw.circle(g, sx + 6 + (int) (14 * m.toggleAnim), sy + 6, 4, 0xFFFFFFFF, 1);
        hit(x, y, w, hh, true, b -> { if (b == 0) m.toggle(); else if (b == 1) m.expanded = !m.expanded; }, null);

        // expand chevron
        int ax = x + w - 54, ay = y + 14;
        float rot = m.expandAnim;
        Draw.line(g, ax, ay - 2 + rot * 4, 5, 1, 40 - rot * 80, dimCol);
        Draw.line(g, ax + 5, ay + 1 + rot * -1, 5, 1, -40 + rot * 80, dimCol);
        hit(ax - 4, y, 20, hh, true, b -> m.expanded = !m.expanded, null);

        if (m.expandAnim > 0.01f) {
            g.enableScissor(x, Math.max(y + hh, cy), x + w, Math.min(y + total, cy + ch));
            boolean live = m.expandAnim > 0.95f;
            int sy2 = y + hh + 6;
            for (Setting s : m.settings) {
                if (!s.visible.getAsBoolean()) continue;
                sy2 += drawSetting(g, s, x, sy2, w, mx, my, live);
            }
            // keybind row
            boolean listening = binding == m;
            String label = listening ? "..." : Keys.name(m.key);
            Draw.text(g, "Keybind", x + 12, sy2 + 5, dimCol);
            int bw = Math.max(46, Draw.tw(label) + 14), bx = x + w - 10 - bw;
            Draw.rrect(g, bx, sy2 + 1, bw, 14, 4, listening ? Draw.mul(accent, 0.6f) : 0xFF1C1C26);
            Draw.textC(g, label, bx + bw / 2, sy2 + 4, 0xFFFFFFFF);
            if (live) hit(bx, sy2, bw, 16, true, b -> {
                if (b == 0) { binding = m; for (int k = 32; k < 349; k++) prevKeys[k] = Keys.down(k); }
                else m.key = -1;
            }, null);
            g.disableScissor();
        }
        return total;
    }

    // ------------------------------------------------------------ setting rows
    private int drawSetting(GuiGraphics g, Setting s, int x, int y, int w, int mx, int my, boolean live) {
        final int px = x + 12, rw = w - 24;
        if (s instanceof BoolSetting b) {
            Draw.text(g, s.name, px, y + 5, textCol);
            float a = anim("b:" + System.identityHashCode(b), b.value ? 1f : 0f, 16f);
            int sx = x + w - 34;
            Draw.rrect(g, sx, y + 3, 22, 11, 5, Draw.lerp(0xFF2A2A34, accent, a));
            Draw.circle(g, sx + 5 + (int) (12 * a), y + 8, 4, 0xFFFFFFFF, 1);
            if (live) hit(x, y, w, 18, true, bt -> b.value = !b.value, null);
            return 18;
        }
        if (s instanceof NumberSetting n) {
            Draw.text(g, s.name, px, y + 3, textCol);
            String val = n.step >= 1 ? String.valueOf((int) n.value) : String.format("%.2f", n.value);
            Draw.textR(g, val, px + rw, y + 3, dimCol);
            int ty = y + 17; float f = (float) ((n.value - n.min) / (n.max - n.min));
            Draw.rrect(g, px, ty, rw, 4, 2, 0xFF22222C);
            Draw.rrect(g, px, ty, Math.max(4, (int) (rw * f)), 4, 2, accent);
            Draw.circle(g, px + (int) (rw * f), ty + 2, 5, 0xFFFFFFFF, 1);
            if (live) hit(px - 4, y + 10, rw + 8, 16, true, bt -> {}, mxx -> n.set(n.min + Draw.clamp((float) ((mxx - px) / rw), 0f, 1f) * (n.max - n.min)));
            return 28;
        }
        if (s instanceof ModeSetting md) {
            Draw.text(g, s.name, px, y + 5, textCol);
            int bw = Math.max(56, Draw.tw(md.value) + 18), bx = x + w - 10 - bw;
            Draw.rrect(g, bx, y + 1, bw, 15, 4, 0xFF1C1C26);
            Draw.textC(g, md.value, bx + bw / 2, y + 5, 0xFFFFFFFF);
            Draw.text(g, "<", bx + 4, y + 5, dimCol); Draw.text(g, ">", bx + bw - 9, y + 5, dimCol);
            if (live) hit(bx, y, bw, 17, true, bt -> md.cycle(bt == 0 ? 1 : -1), null);
            return 18;
        }
        if (s instanceof ColorSetting c) {
            Draw.text(g, s.name, px, y + 5, textCol);
            Draw.rrect(g, x + w - 38, y + 3, 28, 12, 4, 0xFF000000 | (c.argb() & 0xFFFFFF));
            Draw.outline(g, x + w - 38, y + 3, 28, 12, Draw.mul(0xFFFFFFFF, 0.4f));
            float pa = colorAnim.getOrDefault(c, 0f);
            if (live) hit(x, y, w, 18, true, bt -> openColor = (openColor == c) ? null : c, null);
            if (pa > 0.02f) {
                g.enableScissor(x, Math.max(y + 18, cy), x + w, Math.min(y + 18 + (int) (70 * pa), cy + ch));
                int py = y + 22, sw = 128, shh = 48;
                int hueRgb = Draw.hsb(c.h, 1f, 1f);
                for (int i = 0; i < sw; i++)
                    g.fillGradient(px + i, py, px + i + 1, py + shh, Draw.a(Draw.lerp(0xFFFFFFFF, hueRgb, i / (float) sw)), Draw.a(0xFF000000));
                Draw.outline(g, px, py, sw, shh, Draw.mul(0xFFFFFFFF, 0.3f));
                Draw.circle(g, px + (int) (c.s * sw), py + (int) ((1f - c.b) * shh), 3, 0xFFFFFFFF, 1);
                Draw.circle(g, px + (int) (c.s * sw), py + (int) ((1f - c.b) * shh), 2, 0xFF000000 | (Draw.hsb(c.h, c.s, c.b) & 0xFFFFFF), 1);
                int hx = px + sw + 12, hw = rw - sw - 12;
                for (int i = 0; i < hw; i++) g.fill(hx + i, py, hx + i + 1, py + 10, Draw.a(Draw.hsb(i / (float) hw, 1f, 1f)));
                Draw.rect(g, hx + (int) (c.h * hw) - 1, py - 2, 3, 14, 0xFFFFFFFF);
                Draw.text(g, "Rainbow", hx, py + 20, textCol);
                float ra = anim("r:" + System.identityHashCode(c), c.rainbow ? 1f : 0f, 16f);
                Draw.rrect(g, hx + hw - 24, py + 19, 22, 11, 5, Draw.lerp(0xFF2A2A34, accent, ra));
                Draw.circle(g, hx + hw - 24 + 5 + (int) (12 * ra), py + 24, 4, 0xFFFFFFFF, 1);
                g.disableScissor();
                if (live && openColor == c) {
                    final int fpy = py, fhx = hx, fhw = hw;
                    hit(px, py, sw, shh, true, bt -> {}, mxx -> {
                        c.s = Draw.clamp((float) ((mxx - px) / sw), 0f, 1f);
                        int myy = Math.round(lastMouseY);
                        c.b = 1f - Draw.clamp((float) (myy - fpy) / shh, 0f, 1f);
                    });
                    hit(fhx, py - 2, fhw, 14, true, bt -> {}, mxx -> c.h = Draw.clamp((float) ((mxx - fhx) / fhw), 0f, 0.999f));
                    hit(fhx, py + 17, fhw, 15, true, bt -> c.rainbow = !c.rainbow, null);
                }
            }
            return 18 + (int) (70 * pa);
        }
        return 18;
    }

    private float lastMouseY;

    // ------------------------------------------------------------ settings tab
    private int settingsTab(GuiGraphics g, int mx, int my, float t, int y) {
        Draw.text(g, "THEME", cx, y + 2, dimCol);
        y += 14;
        int cwc = (cw - 8) / 2, chh = 66;
        for (int i = 0; i < Themes.ALL.length; i++) {
            Theme th = Themes.ALL[i];
            int gx = cx + (i % 2) * (cwc + 8), gy = y + (i / 2) * (chh + 8);
            boolean sel = Themes.current() == th;
            boolean hov = inContent(mx, my) && in(mx, my, gx, gy, cwc, chh);
            float hv = anim("th" + i, hov ? 1f : 0f, 14f);
            Draw.rrect(g, gx - 1, gy - 1, cwc + 2, chh + 2, 5, sel ? Draw.lerp(accent, accent2, 0.5f + 0.5f * (float) Math.sin(t * 3f)) : Draw.mul(0xFFFFFFFF, 0.08f + 0.2f * hv));
            if (gy + chh > cy && gy < cy + ch) {
                g.enableScissor(Math.max(gx, cx), Math.max(gy, cy), Math.min(gx + cwc, cx + cw), Math.min(gy + chh, cy + ch));
                th.paint(g, gx, gy, cwc, chh, t);
                g.fillGradient(gx, gy + chh - 26, gx + cwc, gy + chh, 0, Draw.a(0xCC000000));
                g.disableScissor();
            }
            Draw.text(g, th.name, gx + 8, gy + chh - 22, th.text);
            Draw.scaled(g, th.tagline, gx + 8, gy + chh - 11, 0.75f, th.dim, false);
            if (sel) Draw.text(g, "ACTIVE", gx + cwc - 8 - Draw.tw("ACTIVE"), gy + 6, 0xFFFFFFFF);
            final int fi = i;
            hit(gx, gy, cwc, chh, true, b -> {
                if (Themes.ALL[fi] != Themes.current()) { prevTheme = Themes.current(); GuiSettings.theme = fi; themeFade = 0f; }
            }, null);
        }
        y += 2 * (chh + 8) + 6;
        Draw.text(g, "INTERFACE", cx, y, dimCol);
        y += 14;
        int top = y;
        int total = 8;
        for (Setting s : GuiSettings.ALL) total += rowHeight(s);
        Draw.rrect(g, cx, top, cw, total, 5, cardCol);
        int sy = top + 6;
        for (Setting s : GuiSettings.ALL) sy += drawSetting(g, s, cx, sy, cw, mx, my, true);
        return sy + 4;
    }
}
