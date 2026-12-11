package dev.nova.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting {
    public double value, min, max, step;
    public NumberSetting(String name, double def, double min, double max, double step) {
        super(name); this.value = def; this.min = min; this.max = max; this.step = step;
    }
    public NumberSetting showIfNum(BoolSetting b) { this.visible = () -> b.value; return this; }
    public float f() { return (float) value; }
    public int i() { return (int) Math.round(value); }
    public void set(double v) {
        if (step > 0) v = Math.round(v / step) * step;
        value = Math.max(min, Math.min(max, v));
    }
    @Override public JsonElement save() { return new JsonPrimitive(value); }
    @Override public void load(JsonElement e) { try { set(e.getAsDouble()); } catch (Exception ignored) {} }
}
