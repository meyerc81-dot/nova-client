package dev.nova.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Runtime statistics shared by HUD modules (FPS, CPS, speed, combo). */
public final class Stats {
    private Stats() {}

    public static int fps;
    private static long lastFrame = System.nanoTime();
    private static float fpsAcc; private static int fpsFrames;

    public static double bps;
    private static Vec3 lastPos;

    public static int combo;
    public static long lastHitMs;

    private static final long[] lClicks = new long[64], rClicks = new long[64];
    private static int lN, rN; private static boolean lDown, rDown;

    public static void frame() {
        long now = System.nanoTime();
        float dt = (now - lastFrame) / 1e9f; lastFrame = now;
        fpsAcc += dt; fpsFrames++;
        if (fpsAcc >= 0.5f) { fps = Math.round(fpsFrames / fpsAcc); fpsAcc = 0; fpsFrames = 0; }

        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) {
            boolean l = Keys.mouse(0), r = Keys.mouse(1);
            long ms = System.currentTimeMillis();
            if (l && !lDown) lClicks[lN++ % 64] = ms;
            if (r && !rDown) rClicks[rN++ % 64] = ms;
            lDown = l; rDown = r;
        }
    }

    private static int count(long[] a) {
        long now = System.currentTimeMillis(); int c = 0;
        for (long t : a) if (now - t <= 1000) c++;
        return c;
    }
    public static int lcps() { return count(lClicks); }
    public static int rcps() { return count(rClicks); }

    public static void tick(Minecraft mc) {
        if (mc.player == null) { lastPos = null; combo = 0; return; }
        Vec3 p = mc.player.position();
        if (lastPos != null) {
            double dx = p.x - lastPos.x, dz = p.z - lastPos.z;
            bps = bps * 0.7 + Math.sqrt(dx * dx + dz * dz) * 20.0 * 0.3;
        }
        lastPos = p;
        if (mc.player.hurtTime > 0) combo = 0;
        if (combo > 0 && System.currentTimeMillis() - lastHitMs > 3000) combo = 0;
    }
}
