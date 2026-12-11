package dev.nova.config;

import dev.nova.setting.*;

import java.util.List;

public final class GuiSettings {
    private GuiSettings() {}
    public static final BoolSetting particles = new BoolSetting("Animated Backgrounds", true);
    public static final NumberSetting dim = new NumberSetting("Background Dim", 0.45, 0.0, 0.9, 0.05);
    public static final NumberSetting speed = new NumberSetting("Animation Speed", 1.0, 0.5, 2.0, 0.1);
    public static final BoolSetting descriptions = new BoolSetting("Show Descriptions", true);
    public static final List<Setting> ALL = List.of(particles, dim, speed, descriptions);
    public static int theme = 0;
}
