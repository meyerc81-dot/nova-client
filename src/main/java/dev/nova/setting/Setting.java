package dev.nova.setting;

import com.google.gson.JsonElement;
import java.util.function.BooleanSupplier;

public abstract class Setting {
    public final String name;
    public BooleanSupplier visible = () -> true;

    protected Setting(String name) { this.name = name; }

    public Setting showIf(BooleanSupplier s) { this.visible = s; return this; }
    public abstract JsonElement save();
    public abstract void load(JsonElement e);
}
