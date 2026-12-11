package dev.nova.config;

import com.google.gson.*;
import dev.nova.module.Module;
import dev.nova.module.ModuleManager;
import dev.nova.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
    private ConfigManager() {}
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nova-client.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void save(ModuleManager mm) {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("theme", GuiSettings.theme);
            JsonObject gui = new JsonObject();
            for (Setting s : GuiSettings.ALL) gui.add(s.name, s.save());
            root.add("gui", gui);
            JsonObject mods = new JsonObject();
            for (Module m : mm.all) {
                JsonObject o = new JsonObject();
                o.addProperty("enabled", m.enabled);
                o.addProperty("key", m.key);
                JsonObject st = new JsonObject();
                for (Setting s : m.settings) st.add(s.name, s.save());
                o.add("settings", st);
                mods.add(m.name, o);
            }
            root.add("modules", mods);
            Files.writeString(FILE, GSON.toJson(root));
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void load(ModuleManager mm) {
        try {
            if (!Files.exists(FILE)) return;
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            if (root.has("theme")) GuiSettings.theme = root.get("theme").getAsInt();
            if (root.has("gui")) {
                JsonObject gui = root.getAsJsonObject("gui");
                for (Setting s : GuiSettings.ALL) if (gui.has(s.name)) s.load(gui.get(s.name));
            }
            JsonObject mods = root.getAsJsonObject("modules");
            if (mods == null) return;
            for (Module m : mm.all) {
                if (!mods.has(m.name)) continue;
                JsonObject o = mods.getAsJsonObject(m.name);
                if (o.has("enabled")) m.enabled = o.get("enabled").getAsBoolean();
                if (o.has("key")) m.key = o.get("key").getAsInt();
                if (o.has("settings")) {
                    JsonObject st = o.getAsJsonObject("settings");
                    for (Setting s : m.settings) if (st.has(s.name)) s.load(st.get(s.name));
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}
