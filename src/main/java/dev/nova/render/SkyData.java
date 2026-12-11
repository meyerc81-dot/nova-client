package dev.nova.render;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

/**
 * Procedural purple/pink nebula baked into per-vertex colours of a sphere mesh (generated on a worker thread).
 * Two palettes (A: magenta/pink, B: violet/cyan) are blended at runtime so the whole sky slowly shifts colour.
 */
public final class SkyData {
    private SkyData() {}

    public static final class Mesh {
        public int lon, lat;
        public float[] x, y, z;
        public float[] ar, ag, ab, br, bg, bb;   // palettes (base layer)
        public float[] wr, wg, wb, wa;           // wisp layer (additive)
    }

    public static volatile Mesh base;
    public static volatile float progress;
    private static volatile boolean running;
    public static volatile int builtQuality = -1;

    public static final int[][] QUALITY = {{128, 64}, {192, 96}, {256, 128}};
    public static final String[] QUALITY_NAMES = {"Low", "Medium", "High"};

    public static boolean ready() { return base != null; }

    public static synchronized void request(int quality) {
        if (running || quality == builtQuality) return;
        running = true; progress = 0f;
        Thread t = new Thread(() -> {
            try { base = generate(QUALITY[quality][0], QUALITY[quality][1]); builtQuality = quality; }
            catch (Throwable e) { e.printStackTrace(); }
            finally { running = false; progress = 1f; }
        }, "Nova-SkyGen");
        t.setDaemon(true);
        t.start();
    }

    // ---------------- noise ----------------
    private static float h(int x, int y, int z) {
        int n = x * 374761393 + y * 668265263 + z * 1274126177;
        n = (n ^ (n >>> 13)) * 1103515245; n ^= n >>> 16;
        return (n & 0xFFFFFF) / 16777216f;
    }
    private static float vn(float x, float y, float z) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
        float xf = x - xi, yf = y - yi, zf = z - zi;
        float u = xf * xf * (3 - 2 * xf), v = yf * yf * (3 - 2 * yf), w = zf * zf * (3 - 2 * zf);
        float c000 = h(xi, yi, zi), c100 = h(xi + 1, yi, zi), c010 = h(xi, yi + 1, zi), c110 = h(xi + 1, yi + 1, zi);
        float c001 = h(xi, yi, zi + 1), c101 = h(xi + 1, yi, zi + 1), c011 = h(xi, yi + 1, zi + 1), c111 = h(xi + 1, yi + 1, zi + 1);
        float x00 = c000 + (c100 - c000) * u, x10 = c010 + (c110 - c010) * u;
        float x01 = c001 + (c101 - c001) * u, x11 = c011 + (c111 - c011) * u;
        float y0 = x00 + (x10 - x00) * v, y1 = x01 + (x11 - x01) * v;
        return y0 + (y1 - y0) * w;
    }
    private static float fbm(float x, float y, float z, int oct) {
        float s = 0, a = 0.5f, f = 1, n = 0;
        for (int i = 0; i < oct; i++) { s += a * vn(x * f, y * f, z * f); n += a; a *= 0.5f; f *= 2.03f; }
        return s / n;
    }
    private static float sm(float a, float b, float x) { float t = Math.max(0f, Math.min(1f, (x - a) / (b - a))); return t * t * (3 - 2 * t); }
    private static float mix(float a, float b, float t) { return a + (b - a) * t; }

    private static final float[][] LIGHTS = {norm(0.62f, 0.25f, -0.74f), norm(-0.78f, -0.10f, 0.62f), norm(0.10f, 0.50f, 0.86f)};
    private static float[] norm(float x, float y, float z) { float l = (float) Math.sqrt(x * x + y * y + z * z); return new float[]{x / l, y / l, z / l}; }

    // palette: base, purple, magenta, pink, white, blue
    private static final float[][] PAL_A = {{0.016f, 0.008f, 0.055f}, {0.27f, 0.03f, 0.47f}, {0.80f, 0.14f, 0.65f}, {1.0f, 0.49f, 0.80f}, {1.0f, 0.88f, 0.98f}, {0.16f, 0.27f, 0.82f}};
    private static final float[][] PAL_B = {{0.010f, 0.012f, 0.060f}, {0.12f, 0.05f, 0.55f}, {0.45f, 0.25f, 0.95f}, {0.55f, 0.75f, 1.0f}, {0.90f, 0.95f, 1.0f}, {0.10f, 0.60f, 0.90f}};

    private static void palette(float[][] p, float dens, float n, float hot, float bl, float dust, float glow, float[] out) {
        for (int c = 0; c < 3; c++) {
            float v = p[0][c];
            v = mix(v, p[1][c], dens);
            v = mix(v, p[2][c], sm(0.45f, 0.9f, dens * n * 1.5f));
            v = mix(v, p[3][c], hot * dens);
            v += p[4][c] * hot * hot * hot * 0.55f;
            v = mix(v, p[5][c], bl * dens * 0.5f);
            v *= 1f - 0.5f * dust * dens;
            v += (0.78f + 0.2f * c) * glow * (c == 1 ? 0.8f : 1f);
            out[c] = Math.max(0f, Math.min(1f, v));
        }
    }

    private static Mesh generate(int lon, int lat) {
        Mesh m = new Mesh(); m.lon = lon; m.lat = lat;
        int n = (lon + 1) * (lat + 1);
        m.x = new float[n]; m.y = new float[n]; m.z = new float[n];
        m.ar = new float[n]; m.ag = new float[n]; m.ab = new float[n];
        m.br = new float[n]; m.bg = new float[n]; m.bb = new float[n];
        m.wr = new float[n]; m.wg = new float[n]; m.wb = new float[n]; m.wa = new float[n];
        AtomicInteger done = new AtomicInteger();
        IntStream.rangeClosed(0, lat).parallel().forEach(i -> {
            double la = (0.5 - i / (double) lat) * Math.PI;
            float[] oa = new float[3], ob = new float[3];
            for (int j = 0; j <= lon; j++) {
                double lo = (j / (double) lon - 0.5) * 2 * Math.PI;
                float dx = (float) (Math.cos(la) * Math.sin(lo)), dy = (float) Math.sin(la), dz = (float) (Math.cos(la) * Math.cos(lo));
                int v = i * (lon + 1) + j;
                m.x[v] = dx; m.y[v] = dy; m.z[v] = dz;

                float px = dx * 2f, py = dy * 2f, pz = dz * 2f;
                float w1 = fbm(px + 5.2f, py + 1.3f, pz + 8.7f, 3), w2 = fbm(px * 1.3f - 3.1f, py * 1.3f + 4.4f, pz * 1.3f + 0.5f, 3);
                float nn = fbm(px + w1 * 1.8f, py + w2 * 1.8f, pz + w1 * 1.2f, 5);
                float fil = 1f - Math.abs(fbm(px * 2.2f + w2 * 2f, py * 2.2f + w1 * 2f, pz * 2.2f, 4) * 2f - 1f); fil = fil * fil * fil;
                float dens = sm(0.34f, 0.76f, nn);
                float hot = sm(0.5f, 0.95f, nn * 0.65f + fil * 0.6f);
                float bl = sm(0.52f, 0.78f, fbm(px * 0.9f + 20f, py * 0.9f, pz * 0.9f - 7f, 3));
                float dust = sm(0.5f, 0.8f, fbm(px * 1.6f - 9f, py * 1.6f + 3f, pz * 1.6f, 3));
                float glow = 0f;
                for (float[] L : LIGHTS) {
                    float d = Math.max(0f, dx * L[0] + dy * L[1] + dz * L[2]);
                    glow += (float) Math.pow(d, 45) * 0.35f + (float) Math.pow(d, 10) * 0.08f;
                }
                palette(PAL_A, dens, nn, hot, bl, dust, glow, oa);
                palette(PAL_B, dens, nn, hot, bl, dust, glow, ob);
                m.ar[v] = oa[0]; m.ag[v] = oa[1]; m.ab[v] = oa[2];
                m.br[v] = ob[0]; m.bg[v] = ob[1]; m.bb[v] = ob[2];

                // wisp layer: thin bright filaments
                float q1 = fbm(px * 1.5f + 40f, py * 1.5f - 11f, pz * 1.5f + 3f, 3);
                float q2 = 1f - Math.abs(fbm(px * 3.1f + q1 * 2.5f, py * 3.1f - q1 * 2.5f, pz * 3.1f + 9f, 4) * 2f - 1f);
                q2 = (float) Math.pow(q2, 5) * sm(0.35f, 0.7f, q1);
                m.wa[v] = Math.min(1f, q2 * 1.2f);
                float tt = fbm(px + 77f, py, pz - 5f, 2);
                m.wr[v] = mix(0.95f, 0.55f, tt); m.wg[v] = mix(0.35f, 0.55f, tt); m.wb[v] = mix(0.95f, 1.0f, tt);
            }
            progress = done.incrementAndGet() / (float) (lat + 1);
        });
        return m;
    }
}
