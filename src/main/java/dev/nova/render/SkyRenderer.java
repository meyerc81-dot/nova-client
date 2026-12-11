package dev.nova.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import dev.nova.NovaClient;
import dev.nova.module.NovaSkyModule;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.Random;

public final class SkyRenderer {
    private SkyRenderer() {}

    private static final long START = System.nanoTime();
    private static final int STARS = 1400;
    private static float[] sDir, sRight, sUp, sSize, sPhase, sSpeed, sCol;
    private static final Vector3f LIGHT = new Vector3f(-0.55f, 0.45f, 0.70f).normalize();

    private static final class Planet {
        final float size, speed, incl, node, phase, bands, spin, tilt, ringTilt;
        final float[] c1, c2, halo, ring;
        Planet(float size, float speed, float incl, float node, float phase, float bands, float spin, float tilt,
               float[] c1, float[] c2, float[] halo, float[] ring, float ringTilt) {
            this.size = size; this.speed = speed; this.incl = incl; this.node = node; this.phase = phase; this.bands = bands;
            this.spin = spin; this.tilt = tilt; this.c1 = c1; this.c2 = c2; this.halo = halo; this.ring = ring; this.ringTilt = ringTilt;
        }
    }

    private static final Planet[] PLANETS = {
            new Planet(0.085f, 0.050f, 0.45f, 0.4f, 0.0f, 14, 0.15f, 0.25f, new float[]{0.93f, 0.72f, 0.42f}, new float[]{0.72f, 0.42f, 0.20f}, new float[]{1f, 0.7f, 0.4f}, new float[]{0.85f, 0.75f, 0.6f}, 0.45f),
            new Planet(0.034f, 0.110f, -0.60f, 1.7f, 2.0f, 6, 0.30f, 0.1f, new float[]{0.70f, 0.90f, 1.0f}, new float[]{0.35f, 0.60f, 0.95f}, new float[]{0.5f, 0.8f, 1f}, null, 0),
            new Planet(0.052f, 0.075f, 1.00f, 3.0f, 4.0f, 9, 0.20f, -0.3f, new float[]{0.85f, 0.32f, 0.18f}, new float[]{0.45f, 0.12f, 0.10f}, new float[]{1f, 0.4f, 0.25f}, null, 0),
            new Planet(0.062f, 0.060f, 0.12f, 2.2f, 1.0f, 11, 0.12f, 0.4f, new float[]{0.80f, 0.50f, 0.95f}, new float[]{0.40f, 0.20f, 0.70f}, new float[]{0.8f, 0.4f, 1f}, new float[]{0.7f, 0.55f, 0.9f}, -0.35f),
            new Planet(0.025f, 0.170f, -1.10f, 0.8f, 5.0f, 5, 0.40f, 0f, new float[]{0.30f, 0.90f, 0.70f}, new float[]{0.10f, 0.50f, 0.50f}, new float[]{0.3f, 1f, 0.8f}, null, 0),
            new Planet(0.018f, 0.220f, 0.80f, 4.5f, 3.0f, 3, 0.50f, 0f, new float[]{0.75f, 0.75f, 0.78f}, new float[]{0.45f, 0.45f, 0.50f}, new float[]{0.8f, 0.8f, 1f}, null, 0),
    };

    private static void initStars() {
        if (sDir != null) return;
        Random r = new Random(1337);
        sDir = new float[STARS * 3]; sRight = new float[STARS * 3]; sUp = new float[STARS * 3];
        sSize = new float[STARS]; sPhase = new float[STARS]; sSpeed = new float[STARS]; sCol = new float[STARS * 3];
        for (int i = 0; i < STARS; i++) {
            Vector3f d = new Vector3f((float) r.nextGaussian(), (float) r.nextGaussian(), (float) r.nextGaussian()).normalize();
            Vector3f right = new Vector3f(d).cross(0, 1, 0);
            if (right.lengthSquared() < 1e-4f) right.set(1, 0, 0);
            right.normalize();
            Vector3f up = new Vector3f(d).cross(right).normalize();
            sDir[i * 3] = d.x; sDir[i * 3 + 1] = d.y; sDir[i * 3 + 2] = d.z;
            sRight[i * 3] = right.x; sRight[i * 3 + 1] = right.y; sRight[i * 3 + 2] = right.z;
            sUp[i * 3] = up.x; sUp[i * 3 + 1] = up.y; sUp[i * 3 + 2] = up.z;
            float rr = r.nextFloat();
            sSize[i] = 0.4f + rr * rr * rr * 2.4f;
            sPhase[i] = r.nextFloat() * 6.28f; sSpeed[i] = 0.6f + r.nextFloat() * 2.4f;
            float k = r.nextFloat();
            if (k < 0.55f) { sCol[i * 3] = 1f; sCol[i * 3 + 1] = 1f; sCol[i * 3 + 2] = 1f; }
            else if (k < 0.8f) { sCol[i * 3] = 0.7f; sCol[i * 3 + 1] = 0.8f; sCol[i * 3 + 2] = 1f; }
            else { sCol[i * 3] = 1f; sCol[i * 3 + 1] = 0.7f; sCol[i * 3 + 2] = 0.95f; }
        }
    }

    private static void v(BufferBuilder b, Matrix4fc m, float x, float y, float z, float r, float g, float bl, float a) {
        b.addVertex(m, x, y, z).setColor(r, g, bl, a);
    }

    /** Soft disc facing the viewer: quads (c,c,p1,p2) fading from centre alpha to 0. */
    private static void halo(BufferBuilder b, Matrix4fc m, Vector3f c, Vector3f u, Vector3f w, float rad, float r, float g, float bl, float a0) {
        int k = 20;
        for (int i = 0; i < k; i++) {
            double a1 = i * Math.PI * 2 / k, a2 = (i + 1) * Math.PI * 2 / k;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1), c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
            v(b, m, c.x, c.y, c.z, r, g, bl, a0);
            v(b, m, c.x, c.y, c.z, r, g, bl, a0);
            v(b, m, c.x + (u.x * c1 + w.x * s1) * rad, c.y + (u.y * c1 + w.y * s1) * rad, c.z + (u.z * c1 + w.z * s1) * rad, r, g, bl, 0f);
            v(b, m, c.x + (u.x * c2 + w.x * s2) * rad, c.y + (u.y * c2 + w.y * s2) * rad, c.z + (u.z * c2 + w.z * s2) * rad, r, g, bl, 0f);
        }
    }

    private static void basis(Vector3f d, Vector3f u, Vector3f w) {
        u.set(d).cross(0, 1, 0);
        if (u.lengthSquared() < 1e-4f) u.set(1, 0, 0);
        u.normalize();
        w.set(d).cross(u).normalize();
    }

    public static void render(WorldRenderContext ctx) {
        NovaSkyModule mod = NovaClient.I.modules.sky;
        if (!mod.enabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (!mod.allDims.value && mc.level.dimension() != Level.OVERWORLD) return;
        SkyData.request(mod.quality.index());
        SkyData.Mesh mesh = SkyData.base;
        if (mesh == null) return;
        initStars();

        float t = (System.nanoTime() - START) / 1e9f * mod.speed.f();
        Matrix4fc pose = ctx.matrices().last().pose();
        float d = mc.options.renderDistance().get() * 16f;
        float R = Math.min(Math.max(2.2f * d, 90f), 3.0f * d);
        float Rp = R * 0.82f, Rs = R * 0.97f;

        int tc = mod.tint.argb();
        float tr = ((tc >> 16) & 255) / 255f, tg = ((tc >> 8) & 255) / 255f, tb = (tc & 255) / 255f;
        float bright = mod.brightness.f() * (0.93f + 0.07f * (float) Math.sin(t * 0.7f));
        float mixAB = 0.5f + 0.5f * (float) Math.sin(t * 0.12f);

        // ---------- 1) nebula base (opaque, replaces vanilla sky) ----------
        Matrix4f m1 = new Matrix4f(pose).rotateY(t * 0.010f).rotateX(0.30f);
        BufferBuilder b = Gpu.begin(Gpu.ALPHA);
        int W = mesh.lon + 1;
        for (int i = 0; i < mesh.lat; i++) {
            for (int j = 0; j < mesh.lon; j++) {
                int[] idx = {i * W + j, i * W + j + 1, (i + 1) * W + j + 1, (i + 1) * W + j};
                for (int v : idx) {
                    float r = (mesh.ar[v] + (mesh.br[v] - mesh.ar[v]) * mixAB) * bright * tr;
                    float g = (mesh.ag[v] + (mesh.bg[v] - mesh.ag[v]) * mixAB) * bright * tg;
                    float bl = (mesh.ab[v] + (mesh.bb[v] - mesh.ab[v]) * mixAB) * bright * tb;
                    v(b, m1, mesh.x[v] * R, mesh.y[v] * R, mesh.z[v] * R, r, g, bl, 1f);
                }
            }
        }
        Gpu.end(Gpu.ALPHA, b);

        // ---------- 2) additive: wisps, stars, glows, halos ----------
        b = Gpu.begin(Gpu.ADD);
        Matrix4f m2 = new Matrix4f(pose).rotateY(-t * 0.017f).rotateZ(1.1f).rotateX(t * 0.004f);
        float wp = 0.65f + 0.35f * (float) Math.sin(t * 0.5f);
        float Rw = R * 0.99f;
        for (int i = 0; i < mesh.lat; i += 2) {
            for (int j = 0; j < mesh.lon; j += 2) {
                int[] idx = {i * W + j, i * W + Math.min(j + 2, mesh.lon), Math.min(i + 2, mesh.lat) * W + Math.min(j + 2, mesh.lon), Math.min(i + 2, mesh.lat) * W + j};
                float amax = 0;
                for (int v : idx) amax = Math.max(amax, mesh.wa[v]);
                if (amax < 0.02f) continue;
                for (int v : idx) v(b, m2, mesh.x[v] * Rw, mesh.y[v] * Rw, mesh.z[v] * Rw, mesh.wr[v] * tr, mesh.wg[v] * tg, mesh.wb[v] * tb, mesh.wa[v] * 0.45f * wp * bright);
            }
        }

        if (mod.stars.value) {
            Matrix4f m3 = new Matrix4f(pose).rotateY(t * 0.004f);
            for (int i = 0; i < STARS; i++) {
                float tw = 0.5f + 0.5f * (float) Math.sin(t * sSpeed[i] * 2.5f + sPhase[i]);
                float a = (0.25f + 0.75f * tw) * bright;
                float s = Rs * 0.0026f * sSize[i] * (0.8f + 0.4f * tw);
                float cx = sDir[i * 3] * Rs, cy = sDir[i * 3 + 1] * Rs, cz = sDir[i * 3 + 2] * Rs;
                float rx = sRight[i * 3] * s, ry = sRight[i * 3 + 1] * s, rz = sRight[i * 3 + 2] * s;
                float ux = sUp[i * 3] * s, uy = sUp[i * 3 + 1] * s, uz = sUp[i * 3 + 2] * s;
                float r = sCol[i * 3], g = sCol[i * 3 + 1], bl = sCol[i * 3 + 2];
                v(b, m3, cx - rx - ux, cy - ry - uy, cz - rz - uz, r, g, bl, a);
                v(b, m3, cx + rx - ux, cy + ry - uy, cz + rz - uz, r, g, bl, a);
                v(b, m3, cx + rx + ux, cy + ry + uy, cz + rz + uz, r, g, bl, a);
                v(b, m3, cx - rx + ux, cy - ry + uy, cz - rz + uz, r, g, bl, a);
            }
        }

        Vector3f u = new Vector3f(), w = new Vector3f();
        if (mod.novaStar.value) {
            Vector3f c = new Vector3f(LIGHT).mul(Rp * 1.05f);
            basis(LIGHT, u, w);
            float p = 0.85f + 0.15f * (float) Math.sin(t * 1.3f);
            halo(b, pose, c, u, w, R * 0.14f, 0.55f, 0.6f, 1f, 0.10f * p * bright);
            halo(b, pose, c, u, w, R * 0.05f, 0.8f, 0.8f, 1f, 0.35f * p * bright);
            halo(b, pose, c, u, w, R * 0.016f, 1f, 1f, 1f, 0.95f * bright);
        }

        Vector3f[] dirs = new Vector3f[PLANETS.length];
        if (mod.planets.value) {
            for (int i = 0; i < PLANETS.length; i++) {
                Planet p = PLANETS[i];
                float ang = p.phase + t * p.speed;
                Vector3f dir = new Vector3f((float) Math.cos(ang), 0, (float) Math.sin(ang)).rotateX(p.incl).rotateY(p.node);
                dirs[i] = dir;
                Vector3f c = new Vector3f(dir).mul(Rp);
                basis(dir, u, w);
                halo(b, pose, c, u, w, Rp * p.size * 1.9f, p.halo[0], p.halo[1], p.halo[2], 0.30f * bright);
            }
        }
        Gpu.end(Gpu.ADD, b);

        // ---------- 3) planets (alpha) ----------
        if (!mod.planets.value) return;
        b = Gpu.begin(Gpu.ALPHA);
        for (int i = 0; i < PLANETS.length; i++) {
            Planet p = PLANETS[i];
            Vector3f dir = dirs[i];
            Vector3f c = new Vector3f(dir).mul(Rp);
            float rp = Rp * p.size;
            if (p.ring != null) ring(b, pose, p, c, rp, dir, true, bright);
            body(b, pose, p, c, rp, dir, t, bright);
            if (p.ring != null) ring(b, pose, p, c, rp, dir, false, bright);
        }
        Gpu.end(Gpu.ALPHA, b);
    }

    private static void body(BufferBuilder b, Matrix4fc m, Planet p, Vector3f c, float rp, Vector3f dir, float t, float bright) {
        int stacks = 14, slices = 22;
        float cosT = (float) Math.cos(p.tilt), sinT = (float) Math.sin(p.tilt);
        float spin = t * p.spin;
        float[][] col = new float[(stacks + 1) * (slices + 1)][];
        Vector3f[] nrm = new Vector3f[(stacks + 1) * (slices + 1)];
        for (int i = 0; i <= stacks; i++) {
            double phi = -Math.PI / 2 + Math.PI * i / stacks;
            for (int j = 0; j <= slices; j++) {
                double th = 2 * Math.PI * j / slices;
                Vector3f n = new Vector3f((float) (Math.cos(phi) * Math.cos(th)), (float) Math.sin(phi), (float) (Math.cos(phi) * Math.sin(th)));
                int k = i * (slices + 1) + j;
                nrm[k] = n;
                float band = n.y * cosT + n.x * sinT;
                float lon = (float) Math.atan2(n.z, n.x) + spin;
                float bb = 0.5f + 0.5f * (float) Math.sin(band * p.bands + 0.9f * Math.sin(lon * 2f + band * 4f));
                float lit = Math.max(0f, n.dot(LIGHT));
                float shade = 0.08f + 0.92f * (float) Math.pow(lit, 0.8);
                float view = Math.max(0f, -n.dot(dir));
                float rim = (float) Math.pow(1f - view, 3) * 0.6f * (0.3f + lit);
                float[] o = new float[3];
                for (int q = 0; q < 3; q++) {
                    float base = p.c1[q] + (p.c2[q] - p.c1[q]) * bb;
                    o[q] = Math.min(1f, (base * shade + p.halo[q] * rim) * bright);
                }
                col[k] = o;
            }
        }
        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                int[] idx = {i * (slices + 1) + j, i * (slices + 1) + j + 1, (i + 1) * (slices + 1) + j + 1, (i + 1) * (slices + 1) + j};
                for (int k : idx) {
                    Vector3f n = nrm[k];
                    v(b, m, c.x + n.x * rp, c.y + n.y * rp, c.z + n.z * rp, col[k][0], col[k][1], col[k][2], 1f);
                }
            }
        }
    }

    private static void ring(BufferBuilder b, Matrix4fc m, Planet p, Vector3f c, float rp, Vector3f dir, boolean back, float bright) {
        Vector3f A = new Vector3f(1, 0, 0).rotateZ(p.ringTilt), B = new Vector3f(0, 0, 1);
        float[][] bands = {{1.30f, 1.55f, 0.35f}, {1.60f, 1.95f, 0.70f}, {2.00f, 2.35f, 0.40f}};
        int seg = 40;
        for (int s = 0; s < seg; s++) {
            double a1 = s * Math.PI * 2 / seg, a2 = (s + 1) * Math.PI * 2 / seg, am = (a1 + a2) / 2;
            Vector3f mid = new Vector3f(A).mul((float) Math.cos(am)).add(new Vector3f(B).mul((float) Math.sin(am)));
            boolean isBack = mid.dot(dir) > 0;
            if (isBack != back) continue;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1), c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
            float shade = (0.35f + 0.65f * Math.max(0f, mid.dot(LIGHT) * 0.5f + 0.5f)) * bright;
            for (float[] bd : bands) {
                float r0 = bd[0] * rp, r1 = bd[1] * rp;
                float cr = p.ring[0] * shade, cg = p.ring[1] * shade, cb = p.ring[2] * shade, al = bd[2];
                v(b, m, c.x + (A.x * c1 + B.x * s1) * r0, c.y + (A.y * c1 + B.y * s1) * r0, c.z + (A.z * c1 + B.z * s1) * r0, cr, cg, cb, al);
                v(b, m, c.x + (A.x * c1 + B.x * s1) * r1, c.y + (A.y * c1 + B.y * s1) * r1, c.z + (A.z * c1 + B.z * s1) * r1, cr, cg, cb, al);
                v(b, m, c.x + (A.x * c2 + B.x * s2) * r1, c.y + (A.y * c2 + B.y * s2) * r1, c.z + (A.z * c2 + B.z * s2) * r1, cr, cg, cb, al);
                v(b, m, c.x + (A.x * c2 + B.x * s2) * r0, c.y + (A.y * c2 + B.y * s2) * r0, c.z + (A.z * c2 + B.z * s2) * r0, cr, cg, cb, al);
            }
        }
    }
}
