package dev.nova.module;

import dev.nova.NovaClient;
import dev.nova.setting.*;
import dev.nova.util.Draw;
import dev.nova.util.Keys;
import dev.nova.util.Stats;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** All the small modules. */
public final class Mods {
    private Mods() {}

    // ======================= HUD =======================
    public static class Watermark extends Module {
        public final BoolSetting fps = add(new BoolSetting("Show FPS", true));
        public final ColorSetting c1 = add(new ColorSetting("Color 1", 0xB36BFF));
        public final ColorSetting c2 = add(new ColorSetting("Color 2", 0xFF5FD2));
        public Watermark() { super("Watermark", "Nova Client logo in the corner", Category.HUD); }
        @Override public void onHud(GuiGraphics g, Minecraft mc) {
            float ph = System.currentTimeMillis() / 400f;
            int c1v = c1.argb(), c2v = c2.argb();
            Draw.gradText(g, "NOVA", 5, 5, 1.6f, c1v, c2v, ph, 1f);
            Draw.scaled(g, "CLIENT", 5 + 4 * 1.6f * 8.2f, 9, 1.0f, 0xFFB8B8D0, true);
            if (fps.value) Draw.textShadow(g, Stats.fps + " FPS", 6, 20, 0xFFCFCFE8);
        }
    }

    public static class ModuleList extends Module {
        public final ColorSetting c1 = add(new ColorSetting("Color 1", 0xB36BFF));
        public final ColorSetting c2 = add(new ColorSetting("Color 2", 0xFF5FD2));
        public ModuleList() { super("Module List", "Animated list of enabled modules", Category.HUD); }
        @Override public void onHud(GuiGraphics g, Minecraft mc) {
            List<Module> list = new ArrayList<>();
            for (Module m : NovaClient.I.modules.all) {
                m.hudAnim += ((m.enabled ? 1f : 0f) - m.hudAnim) * 0.18f;
                if (m != this && m.hudAnim > 0.02f) list.add(m);
            }
            list.sort((a, b) -> Draw.tw(b.name) - Draw.tw(a.name));
            int y = 4, sw = g.guiWidth();
            int i = 0;
            for (Module m : list) {
                int w = Draw.tw(m.name) + 8;
                float e = Draw.ease(m.hudAnim);
                int x = sw - (int) (w * e) - 2;
                int col = Draw.lerp(c1.argb(), c2.argb(), 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 600.0 + i * 0.5));
                Draw.rect(g, x, y, w, 11, ((int) (0x70 * e) << 24) | 0x0A0A12);
                Draw.rect(g, sw - 2, y, 2, 11, col);
                Draw.textShadow(g, m.name, x + 4, y + 2, col);
                y += (int) (11 * e); i++;
            }
        }
    }

    public static class Fps extends HudModule {
        public Fps() { super("FPS", "Frames per second", 1, 8); }
        @Override protected List<String> lines(Minecraft mc) { return List.of("FPS: " + Stats.fps); }
    }
    public static class Cps extends HudModule {
        public Cps() { super("CPS", "Clicks per second", 1, 13); }
        @Override protected List<String> lines(Minecraft mc) { return List.of("CPS: " + Stats.lcps() + " | " + Stats.rcps()); }
    }
    public static class Coordinates extends HudModule {
        public final BoolSetting decimals = add(new BoolSetting("Decimals", true));
        public Coordinates() { super("Coordinates", "XYZ position", 1, 18); }
        @Override protected List<String> lines(Minecraft mc) {
            String f = decimals.value ? "%.1f" : "%.0f";
            return List.of("X: " + String.format(f, mc.player.getX()), "Y: " + String.format(f, mc.player.getY()), "Z: " + String.format(f, mc.player.getZ()));
        }
    }
    public static class Ping extends HudModule {
        public Ping() { super("Ping", "Server latency", 1, 30); }
        @Override protected List<String> lines(Minecraft mc) {
            if (mc.getConnection() == null) return List.of();
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            return List.of("Ping: " + (info == null ? 0 : info.getLatency()) + "ms");
        }
    }
    public static class Clock extends HudModule {
        public final BoolSetting twelve = add(new BoolSetting("12 Hour", false));
        public Clock() { super("Clock", "Real time clock", 1, 35); }
        @Override protected List<String> lines(Minecraft mc) {
            return List.of(LocalTime.now().format(DateTimeFormatter.ofPattern(twelve.value ? "hh:mm a" : "HH:mm")));
        }
    }
    public static class Speed extends HudModule {
        public Speed() { super("Speed", "Blocks per second", 1, 40); }
        @Override protected List<String> lines(Minecraft mc) { return List.of(String.format("%.2f b/s", Stats.bps)); }
    }
    public static class Direction extends HudModule {
        public Direction() { super("Direction", "Facing direction", 1, 45); }
        @Override protected List<String> lines(Minecraft mc) {
            String n = mc.player.getDirection().getName();
            return List.of(Character.toUpperCase(n.charAt(0)) + n.substring(1) + " (" + Math.round(mc.player.getYRot() % 360f) + ")");
        }
    }
    public static class Memory extends HudModule {
        public Memory() { super("Memory", "RAM usage", 1, 50); }
        @Override protected List<String> lines(Minecraft mc) {
            Runtime r = Runtime.getRuntime();
            long used = (r.totalMemory() - r.freeMemory()) >> 20, max = r.maxMemory() >> 20;
            return List.of("RAM: " + used + "/" + max + " MB");
        }
    }
    public static class Combo extends HudModule {
        public Combo() { super("Combo", "Hit combo counter", 50, 62); }
        @Override protected List<String> lines(Minecraft mc) { return Stats.combo > 0 ? List.of(Stats.combo + " Combo") : List.of(); }
    }
    public static class ServerInfo extends HudModule {
        public ServerInfo() { super("Server", "Current server address", 1, 55); }
        @Override protected List<String> lines(Minecraft mc) {
            return List.of(mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "Singleplayer");
        }
    }

    public static class Potions extends HudModule {
        public Potions() { super("Potion Status", "Active potion effects", 1, 70); }
        @Override protected List<String> lines(Minecraft mc) {
            List<String> out = new ArrayList<>();
            for (MobEffectInstance e : mc.player.getActiveEffects()) {
                int sec = e.getDuration() / 20;
                String time = e.isInfiniteDuration() ? "**:**" : (sec / 60) + ":" + String.format("%02d", sec % 60);
                out.add(e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + " - " + time);
            }
            return out;
        }
    }

    public static class Armor extends HudModule {
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        public Armor() { super("Armor Status", "Armor and durability", 98, 50); background.value = false; }
        @Override protected int[] measure(Minecraft mc) { return new int[]{44, 4 * 18 - 2}; }
        @Override protected void draw(GuiGraphics g, Minecraft mc, int argb) {
            for (int i = 0; i < 4; i++) {
                ItemStack s = mc.player.getItemBySlot(SLOTS[i]);
                if (s.isEmpty()) continue;
                g.renderItem(s, 0, i * 18);
                if (s.isDamageableItem()) {
                    int left = s.getMaxDamage() - s.getDamageValue();
                    float f = left / (float) s.getMaxDamage();
                    int c = Draw.lerp(0xFFFF4040, 0xFF50FF70, f);
                    Draw.textShadow(g, String.valueOf(left), 19, i * 18 + 4, c);
                }
            }
        }
    }

    public static class Keystrokes extends HudModule {
        private final float[] anim = new float[7];
        public Keystrokes() { super("Keystrokes", "WASD, space and mouse buttons", 1, 40); }
        @Override protected int[] measure(Minecraft mc) { return new int[]{70, 86}; }
        private void key(GuiGraphics g, int i, String label, int x, int y, int w, int h, boolean down, String sub) {
            anim[i] += ((down ? 1f : 0f) - anim[i]) * 0.3f;
            int bg = Draw.lerp(0x80000000, 0xD0FFFFFF, anim[i]);
            Draw.rrect(g, x, y, w, h, 3, bg);
            int fg = Draw.lerp(0xFFFFFFFF, 0xFF101018, anim[i]);
            if (sub == null) Draw.textC(g, label, x + w / 2, y + (h - 8) / 2, fg);
            else { Draw.textC(g, label, x + w / 2, y + 3, fg); Draw.scaled(g, sub, x + w / 2f - Draw.tw(sub) * 0.35f, y + 14, 0.7f, fg, false); }
        }
        @Override protected void draw(GuiGraphics g, Minecraft mc, int argb) {
            var o = mc.options;
            key(g, 0, "W", 24, 0, 22, 22, o.keyUp.isDown(), null);
            key(g, 1, "A", 0, 24, 22, 22, o.keyLeft.isDown(), null);
            key(g, 2, "S", 24, 24, 22, 22, o.keyDown.isDown(), null);
            key(g, 3, "D", 48, 24, 22, 22, o.keyRight.isDown(), null);
            key(g, 4, "SPACE", 0, 48, 70, 14, o.keyJump.isDown(), null);
            key(g, 5, "LMB", 0, 64, 34, 22, Keys.mouse(0), Stats.lcps() + " cps");
            key(g, 6, "RMB", 36, 64, 34, 22, Keys.mouse(1), Stats.rcps() + " cps");
        }
    }

    // ======================= VISUALS / PLAYER =======================
    public static class Fullbright extends Module {
        public Fullbright() { super("Fullbright", "See in the dark", Category.VISUALS); }
        @Override public void onTick(Minecraft mc) {
            if (mc.player != null && !mc.player.hasEffect(MobEffects.NIGHT_VISION))
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1000000, 0, false, false, false));
        }
        @Override public void onDisable() {
            Minecraft mc = mc();
            if (mc.player != null) mc.player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    public static class Zoom extends Module {
        public final NumberSetting fov = add(new NumberSetting("Zoom FOV", 30, 30, 80, 1));
        public final ModeSetting key = add(new ModeSetting("Hold Key", "C", "C", "Z", "V", "B", "X"));
        private boolean zooming; private double orig, cur;
        public Zoom() { super("Zoom", "Hold a key to zoom in", Category.VISUALS); }
        @Override public void onTick(Minecraft mc) {
            if (mc.player == null) return;
            boolean held = mc.screen == null && Keys.down(key.value.charAt(0));
            if (held && !zooming) { orig = mc.options.fov().get(); cur = orig; zooming = true; }
            if (zooming) {
                double target = held ? fov.value : orig;
                cur += (target - cur) * 0.4;
                mc.options.fov().set((int) Math.round(cur));
                if (!held && Math.abs(cur - orig) < 1) { mc.options.fov().set((int) Math.round(orig)); zooming = false; }
            }
        }
        @Override public void onDisable() {
            if (zooming) { mc().options.fov().set((int) Math.round(orig)); zooming = false; }
        }
    }

    public static class NoClouds extends Module {
        private CloudStatus prev;
        public NoClouds() { super("No Clouds", "Hide vanilla clouds", Category.VISUALS); }
        @Override public void onTick(Minecraft mc) {
            if (mc.options.cloudStatus().get() != CloudStatus.OFF) { prev = mc.options.cloudStatus().get(); mc.options.cloudStatus().set(CloudStatus.OFF); }
        }
        @Override public void onDisable() { mc().options.cloudStatus().set(prev != null ? prev : CloudStatus.FANCY); }
    }

    public static class ToggleSprint extends Module {
        public ToggleSprint() { super("Toggle Sprint", "Always sprint while moving forward", Category.PLAYER); }
        @Override public void onTick(Minecraft mc) {
            var p = mc.player;
            if (p != null && mc.options.keyUp.isDown() && !p.isShiftKeyDown() && !p.horizontalCollision && !p.isUsingItem()
                    && p.getFoodData().getFoodLevel() > 6) p.setSprinting(true);
        }
    }
}
