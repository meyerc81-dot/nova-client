package dev.nova.module;

import dev.nova.setting.*;
import dev.nova.util.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

/** Module that draws a small panel on the HUD. */
public abstract class HudModule extends Module {
    public final NumberSetting x = add(new NumberSetting("Position X %", 1, 0, 100, 0.5));
    public final NumberSetting y = add(new NumberSetting("Position Y %", 1, 0, 100, 0.5));
    public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.05));
    public final BoolSetting background = add(new BoolSetting("Background", true));
    public final NumberSetting bgAlpha = add(new NumberSetting("Background Opacity", 0.4, 0.0, 1.0, 0.05)).showIfNum(background);
    public final BoolSetting shadow = add(new BoolSetting("Text Shadow", true));
    public final ColorSetting color = add(new ColorSetting("Text Color", 0xFFFFFF));

    protected HudModule(String name, String desc, double px, double py) {
        super(name, desc, Category.HUD);
        x.value = px; y.value = py;
    }

    /** Lines for simple modules. */
    protected List<String> lines(Minecraft mc) { return List.of(); }

    /** @return {width, height} in unscaled px (0 width = draw nothing). */
    protected int[] measure(Minecraft mc) {
        List<String> l = lines(mc);
        int w = 0;
        for (String s : l) w = Math.max(w, Draw.tw(s));
        return new int[]{w, l.size() * 10 - 1};
    }

    protected void draw(GuiGraphics g, Minecraft mc, int argb) {
        int i = 0;
        for (String s : lines(mc)) {
            if (shadow.value) Draw.textShadow(g, s, 0, i * 10, argb); else Draw.text(g, s, 0, i * 10, argb);
            i++;
        }
    }

    @Override public void onHud(GuiGraphics g, Minecraft mc) {
        if (mc.player == null) return;
        int[] d = measure(mc);
        if (d[0] <= 0) return;
        int pad = background.value ? 4 : 0;
        int w = d[0] + pad * 2, h = d[1] + pad * 2;
        float s = scale.f();
        int px = (int) ((g.guiWidth() - w * s) * x.value / 100.0);
        int py = (int) ((g.guiHeight() - h * s) * y.value / 100.0);
        g.pose().pushMatrix();
        g.pose().translate(px, py);
        g.pose().scale(s, s);
        if (background.value) Draw.rrect(g, 0, 0, w, h, 3, ((int) (bgAlpha.value * 255) << 24) | 0x0B0B14);
        g.pose().translate(pad, pad);
        draw(g, mc, color.argb());
        g.pose().popMatrix();
    }
}
