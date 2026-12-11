package dev.nova.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import dev.nova.NovaClient;
import dev.nova.module.BlockOverlayModule;
import dev.nova.util.Draw;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4fc;

public final class BlockOverlayRenderer {
    private BlockOverlayRenderer() {}

    private static final long START = System.nanoTime();
    // per-frame state
    private static BufferBuilder buf; private static Matrix4fc pose; private static Vec3 cam;
    private static BlockOverlayModule mod; private static float t, alphaMul;

    private static int colorAt(double x, double y, double z) {
        float s = mod.speed.f();
        int c1 = mod.color.argb(), c2 = mod.color2.argb();
        switch (mod.anim.value) {
            case "Rainbow": return Draw.hsb(t * 0.2f * s + (float) (x + y + z) * 0.12f, 0.75f, 1f);
            case "Wave": return Draw.lerp(c1, c2, 0.5f + 0.5f * (float) Math.sin((x + y + z) * 3.0 - t * 3f * s));
            case "Gradient": return Draw.lerp(c1, c2, 0.5f + 0.5f * (float) Math.sin(t * 2f * s));
            default: return c1;
        }
    }

    private static void vert(double wx, double wy, double wz, float alpha) {
        int c = colorAt(wx, wy, wz);
        buf.addVertex(pose, (float) (wx - cam.x), (float) (wy - cam.y), (float) (wz - cam.z))
                .setColor(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, alpha * alphaMul);
    }

    private static void quad(double x1, double y1, double z1, double x2, double y2, double z2,
                             double x3, double y3, double z3, double x4, double y4, double z4, float a) {
        vert(x1, y1, z1, a); vert(x2, y2, z2, a); vert(x3, y3, z3, a); vert(x4, y4, z4, a);
    }

    private static void box(double x0, double y0, double z0, double x1, double y1, double z1, float a) {
        quad(x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, a);
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, a);
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, a);
        quad(x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, a);
        quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, a);
        quad(x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, a);
    }

    private static void edges(double x0, double y0, double z0, double x1, double y1, double z1, double th, float a) {
        for (double yy : new double[]{y0, y1}) for (double zz : new double[]{z0, z1}) box(x0 - th, yy - th, zz - th, x1 + th, yy + th, zz + th, a);
        for (double xx : new double[]{x0, x1}) for (double zz : new double[]{z0, z1}) box(xx - th, y0 - th, zz - th, xx + th, y1 + th, zz + th, a);
        for (double xx : new double[]{x0, x1}) for (double yy : new double[]{y0, y1}) box(xx - th, yy - th, z0 - th, xx + th, yy + th, z1 + th, a);
    }

    public static void render(WorldRenderContext ctx) {
        mod = NovaClient.I.modules.overlay;
        if (!mod.enabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState st = mc.level.getBlockState(pos);
        if (st.isAir()) return;
        VoxelShape shape = st.getShape(mc.level, pos);
        if (shape.isEmpty()) return;

        cam = ctx.worldState().cameraRenderState.pos;
        pose = ctx.matrices().last().pose();
        t = (System.nanoTime() - START) / 1e9f;
        alphaMul = mod.anim.is("Pulse") ? 0.55f + 0.45f * (float) Math.sin(t * 3f * mod.speed.f()) : 1f;

        RenderPipeline pipe = mod.xray.value ? Gpu.XRAY : Gpu.ALPHA;
        buf = Gpu.begin(pipe);
        boolean fill = !mod.style.is("Outline"), outline = !mod.style.is("Fill");
        double e = 0.002, th = mod.width.value / 2;
        for (AABB bb : shape.toAabbs()) {
            double x0 = pos.getX() + bb.minX - e, y0 = pos.getY() + bb.minY - e, z0 = pos.getZ() + bb.minZ - e;
            double x1 = pos.getX() + bb.maxX + e, y1 = pos.getY() + bb.maxY + e, z1 = pos.getZ() + bb.maxZ + e;
            if (fill) box(x0, y0, z0, x1, y1, z1, mod.fillAlpha.f());
            if (outline) {
                edges(x0, y0, z0, x1, y1, z1, th, 0.95f);
                if (mod.glow.value) {
                    edges(x0, y0, z0, x1, y1, z1, th * 2.6, 0.18f);
                    edges(x0, y0, z0, x1, y1, z1, th * 4.5, 0.07f);
                }
            }
        }
        Gpu.end(pipe, buf);
        buf = null;
    }
}
