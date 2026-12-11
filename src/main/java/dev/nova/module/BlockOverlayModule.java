package dev.nova.module;

import dev.nova.setting.*;

public class BlockOverlayModule extends Module {
    public final ModeSetting style = add(new ModeSetting("Style", "Fill + Outline", "Fill + Outline", "Outline", "Fill"));
    public final ModeSetting anim = add(new ModeSetting("Animation", "Wave", "Wave", "Pulse", "Rainbow", "Gradient", "None"));
    public final ColorSetting color = add(new ColorSetting("Color", 0xD63FFF));
    public final ColorSetting color2 = add(new ColorSetting("Second Color", 0x3FE0FF));
    public final NumberSetting speed = add(new NumberSetting("Animation Speed", 1.0, 0.1, 4.0, 0.1));
    public final NumberSetting width = add(new NumberSetting("Outline Width", 0.02, 0.005, 0.06, 0.005));
    public final NumberSetting fillAlpha = add(new NumberSetting("Fill Opacity", 0.25, 0.0, 1.0, 0.05));
    public final BoolSetting glow = add(new BoolSetting("Glow", true));
    public final BoolSetting xray = add(new BoolSetting("See Through Walls", false));

    public BlockOverlayModule() {
        super("Block Overlay", "Animated, recolourable block outline and fill", Category.VISUALS);
    }
}
