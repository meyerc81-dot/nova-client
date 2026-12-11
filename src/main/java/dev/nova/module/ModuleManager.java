package dev.nova.module;

import dev.nova.util.Keys;
import dev.nova.util.Stats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public class ModuleManager {
    public final List<Module> all = new ArrayList<>();
    public final NovaSkyModule sky = new NovaSkyModule();
    public final BlockOverlayModule overlay = new BlockOverlayModule();

    public ModuleManager() {
        all.add(sky.on());
        all.add(overlay.on());
        all.add(new Mods.Fullbright());
        all.add(new Mods.Zoom());
        all.add(new Mods.NoClouds());

        all.add(new Mods.Watermark().on());
        all.add(new Mods.ModuleList().on());
        all.add(new Mods.Fps().on());
        all.add(new Mods.Cps().on());
        all.add(new Mods.Coordinates().on());
        all.add(new Mods.Keystrokes().on());
        all.add(new Mods.Ping());
        all.add(new Mods.Clock());
        all.add(new Mods.Speed());
        all.add(new Mods.Direction());
        all.add(new Mods.Memory());
        all.add(new Mods.Combo());
        all.add(new Mods.ServerInfo());
        all.add(new Mods.Potions());
        all.add(new Mods.Armor());

        all.add(new Mods.ToggleSprint());
    }

    public List<Module> of(Category c) {
        List<Module> l = new ArrayList<>();
        for (Module m : all) if (m.category == c) l.add(m);
        return l;
    }

    public void tick(Minecraft mc) {
        Stats.tick(mc);
        for (Module m : all) {
            if (m.key >= 0 && mc.screen == null) {
                boolean d = Keys.down(m.key);
                if (d && !m.keyWasDown) m.toggle();
                m.keyWasDown = d;
            }
            if (m.enabled) m.onTick(mc);
        }
    }

    public void hud(GuiGraphics g) {
        Stats.frame();
        dev.nova.util.Draw.alpha = 1f;
        Minecraft mc = Minecraft.getInstance();
        for (Module m : all) if (m.enabled) m.onHud(g, mc);
    }
}
