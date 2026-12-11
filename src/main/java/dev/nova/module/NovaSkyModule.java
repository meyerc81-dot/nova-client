package dev.nova.module;

import dev.nova.render.SkyData;
import dev.nova.setting.*;

public class NovaSkyModule extends Module {
    public final BoolSetting planets = add(new BoolSetting("Planets", true));
    public final BoolSetting stars = add(new BoolSetting("Stars", true));
    public final BoolSetting novaStar = add(new BoolSetting("Nova Star", true));
    public final NumberSetting speed = add(new NumberSetting("Animation Speed", 1.0, 0.1, 5.0, 0.1));
    public final NumberSetting brightness = add(new NumberSetting("Brightness", 1.0, 0.3, 1.6, 0.05));
    public final ColorSetting tint = add(new ColorSetting("Tint", 0xFFFFFF));
    public final ModeSetting quality = add(new ModeSetting("Quality", "Medium", SkyData.QUALITY_NAMES));
    public final BoolSetting allDims = add(new BoolSetting("All Dimensions", false));

    public NovaSkyModule() {
        super("Nova Sky", "Animated nebula sky with orbiting planets", Category.VISUALS);
    }
}
