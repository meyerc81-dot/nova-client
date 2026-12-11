package dev.nova.module;

import dev.nova.setting.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    public final String name, description; public final Category category;
    public boolean enabled; public int key = -1;
    public final List<Setting> settings = new ArrayList<>();
    // animation state (GUI / module list)
    public float toggleAnim, expandAnim, hudAnim; public boolean expanded;
    public boolean keyWasDown;

    protected Module(String name, String description, Category category) {
        this.name = name; this.description = description; this.category = category;
    }
    protected <T extends Setting> T add(T s) { settings.add(s); return s; }
    public static Minecraft mc() { return Minecraft.getInstance(); }

    public Module on() { enabled = true; return this; }
    public void setEnabled(boolean v) {
        if (v == enabled) return;
        enabled = v;
        if (v) onEnable(); else onDisable();
    }
    public void toggle() { setEnabled(!enabled); }

    public void onEnable() {}
    public void onDisable() {}
    public void onTick(Minecraft mc) {}
    public void onHud(GuiGraphics g, Minecraft mc) {}
}
