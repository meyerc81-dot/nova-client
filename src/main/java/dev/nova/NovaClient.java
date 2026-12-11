package dev.nova;

import dev.nova.config.ConfigManager;
import dev.nova.gui.ClickGuiScreen;
import dev.nova.gui.NovaSplashScreen;
import dev.nova.module.ModuleManager;
import dev.nova.render.BlockOverlayRenderer;
import dev.nova.render.Gpu;
import dev.nova.render.SkyData;
import dev.nova.render.SkyRenderer;
import dev.nova.util.Keys;
import dev.nova.util.Stats;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

public class NovaClient implements ClientModInitializer {
    public static NovaClient I;
    public static final int MENU_KEY = GLFW.GLFW_KEY_RIGHT_SHIFT;
    public ModuleManager modules;
    private boolean splashShown, menuDown = true, openRequested;
    private static final int[] MENU_KEYS = {GLFW.GLFW_KEY_RIGHT_SHIFT, GLFW.GLFW_KEY_INSERT, GLFW.GLFW_KEY_RIGHT_CONTROL};

    public static boolean anyMenuKey() {
        for (int k : MENU_KEYS) if (Keys.down(k)) return true;
        return false;
    }

    /** Checked every frame AND every tick so short key taps are never missed. */
    private void pollMenu(Minecraft mc) {
        boolean down = anyMenuKey();
        if (down && !menuDown && mc.screen == null) openRequested = true;
        menuDown = down;
    }

    @Override public void onInitializeClient() {
        I = this;
        Gpu.init();
        modules = new ModuleManager();
        ConfigManager.load(modules);
        SkyData.request(modules.sky.quality.index());   // start generating the nebula during launch

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("nova_client", "hud"),
                (graphics, deltaTracker) -> { modules.hud(graphics); pollMenu(Minecraft.getInstance()); });
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(ctx -> {
            SkyRenderer.render(ctx);
            BlockOverlayRenderer.render(ctx);
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity) { Stats.combo++; Stats.lastHitMs = System.currentTimeMillis(); }
            return InteractionResult.PASS;
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(c -> ConfigManager.save(modules));
    }

    private void tick(Minecraft mc) {
        if (!splashShown && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            splashShown = true;
            mc.setScreen(new NovaSplashScreen(mc.screen));
            return;
        }
        pollMenu(mc);
        if (openRequested) {
            openRequested = false;
            if (mc.screen == null) mc.setScreen(new ClickGuiScreen());
        }
        modules.tick(mc);
    }
}
