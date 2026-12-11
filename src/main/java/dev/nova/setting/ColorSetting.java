package dev.nova.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.nova.util.Draw;

public class ColorSetting extends Setting {
    public float h, s, b; public boolean rainbow;
    public ColorSetting(String name, int rgb) {
        super(name);
        float[] hsb = Draw.toHsb(rgb); h = hsb[0]; s = hsb[1]; b = hsb[2];
    }
    public ColorSetting rainbowByDefault() { rainbow = true; return this; }
    /** Opaque ARGB. */
    public int argb() {
        if (rainbow) return Draw.rainbow(1f, 0f);
        return Draw.hsb(h, s, b);
    }
    public int argb(float offset) {
        if (rainbow) return Draw.rainbow(1f, offset);
        return Draw.hsb(h, s, b);
    }
    @Override public JsonElement save() {
        JsonObject o = new JsonObject();
        o.addProperty("h", h); o.addProperty("s", s); o.addProperty("b", b); o.addProperty("rainbow", rainbow);
        return o;
    }
    @Override public void load(JsonElement e) {
        try {
            JsonObject o = e.getAsJsonObject();
            h = o.get("h").getAsFloat(); s = o.get("s").getAsFloat(); b = o.get("b").getAsFloat();
            rainbow = o.get("rainbow").getAsBoolean();
        } catch (Exception ignored) {}
    }
}
