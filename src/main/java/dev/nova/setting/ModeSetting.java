package dev.nova.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ModeSetting extends Setting {
    public String value; public final String[] modes;
    public ModeSetting(String name, String def, String... modes) { super(name); this.value = def; this.modes = modes; }
    public boolean is(String m) { return value.equals(m); }
    public int index() { for (int i = 0; i < modes.length; i++) if (modes[i].equals(value)) return i; return 0; }
    public void cycle(int dir) { value = modes[(index() + dir + modes.length) % modes.length]; }
    @Override public JsonElement save() { return new JsonPrimitive(value); }
    @Override public void load(JsonElement e) {
        try { String s = e.getAsString(); for (String m : modes) if (m.equals(s)) value = s; } catch (Exception ignored) {}
    }
}
