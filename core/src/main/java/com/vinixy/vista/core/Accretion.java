package com.vinixy.vista.core;

/**
 * The black hole on a cape. A flat ring of glowing matter turns around it, and its light is bent, so the far side of the
 * ring shows above and below the hole as well.
 */
final class Accretion {
    private static final int W = Posters.W;
    private static final int H = Posters.H;
    private static final double X = 80;
    private static final double Y = 104;
    /** The radius of the dark part in pixels. All other distances are measured in it. */
    private static final double HOLE = 23;
    private static final double NEAR = 1.3;
    private static final double FAR = 3.3;
    private static final double FLAT = 0.21;
    private static final double COS = Math.cos(-0.26);
    private static final double SIN = Math.sin(-0.26);

    /** For each pixel that changes: where it is, its colour, how bright it can get, and where in the waves it is. */
    private final int[] at = new int[W * H * 2];
    private final int[] color = new int[W * H * 2];
    private final float[] much = new float[W * H * 2];
    private final float[] slow = new float[W * H * 2];
    private final float[] fast = new float[W * H * 2];
    private int count;
    private final int[] dark = new int[W * H];
    private int darkCount;
    /** Pixels before this one lie behind the hole, those after it in front. */
    private final int before;
    private final int hot;

    Accretion(Dye dye) {
        hot = dye.own() ? 0xFFFFF4DA : dye.over(0xFFFFF4DA);
        int[] tones = {0xFF5A22D8, 0xFFB44BE8, 0xFFFF9A3C, 0xFFFFD27A, hot};
        for (int i = 0; i < tones.length; i++) {
            tones[i] = dye.own() ? tones[i] : dye.over(tones[i]);
        }
        for (int i = 0; i < W * H; i++) {
            double dx = (i % W + 0.5 - X) / HOLE;
            double dy = (i / W + 0.5 - Y) / HOLE;
            double d = Math.hypot(dx, dy);
            double x = dx * COS + dy * SIN;
            double y = dy * COS - dx * SIN;
            if (d < 1) {
                dark[darkCount++] = i;
            }
            // The far side: seen flat behind the hole, and once more bent around its rim.
            if (d >= 0.97 && y < 0) {
                add(i, x, y / FLAT, 0.8, tones);
            }
            if (d >= 0.97 && d < 2) {
                double bent = y < 0 ? 1 : 0.6;
                double r = (NEAR + (d - 1) * 1.9) / d;
                add(i, x * r, y * r, 0.95 * bent * (1 - (d - 0.97)), tones);
            }
        }
        before = count;
        for (int i = 0; i < W * H; i++) {
            double dx = (i % W + 0.5 - X) / HOLE;
            double dy = (i / W + 0.5 - Y) / HOLE;
            double x = dx * COS + dy * SIN;
            double y = dy * COS - dx * SIN;
            if (y >= 0) {
                add(i, x, y / FLAT, 1, tones);
            }
        }
    }

    private static double rings(double r) {
        return 0.45 + 0.75 * Noise.flat(r * 11, 3.5, 351) - 0.35 * smooth(0.55, 0.7, Noise.flat(r * 5, 9.5, 352));
    }

    /** x and y are a place in the ring, seen from straight above. */
    private void add(int pixel, double x, double y, double amount, int[] tones) {
        double r = Math.hypot(x, y);
        double a = Math.atan2(y, x);
        double k = (r - NEAR) / (FAR - NEAR);
        if (k <= 0 || k >= 1) {
            return;
        }
        // Seen from the side one pixel covers many thin rings, so it shows their average.
        double rings = 0;
        for (int i = -4; i <= 4; i++) {
            rings += rings(Math.hypot(x, y + i * 0.11 / HOLE / FLAT)) / 9;
        }
        // What comes towards you looks brighter than what moves away.
        double bright = amount * smooth(0, 0.07, k) * Math.pow(1 - k, 0.9) * rings * (1.12 - 0.42 * Math.cos(a));
        if (bright < 0.02) {
            return;
        }
        at[count] = pixel;
        color[count] = tone(tones, Math.clamp((1 - k) * 0.95 + 0.25 * (rings - 0.6) - 0.1 * Math.cos(a), 0, 1));
        much[count] = (float) bright;
        slow[count] = (float) (2 * a + 7 * Noise.flat(r * 2.2, 5.5, 353));
        fast[count] = (float) (5 * a + 11 * Noise.flat(r * 3.1, 7.5, 354));
        count++;
    }

    private static int tone(int[] tones, double t) {
        double p = t * (tones.length - 1);
        int i = Math.min(tones.length - 2, (int) p);
        return Colors.mix(tones[i], tones[i + 1], p - i);
    }

    private static double smooth(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    void paint(int[] out, double t) {
        for (int i = 0; i < darkCount; i++) {
            out[dark[i]] = 0xFF020104;
        }
        lay(out, t, 0, before);
        falling(out, t, false);
        // The last light that still gets away runs around the rim as a thin line.
        for (int y = (int) (Y - HOLE) - 3; y <= Y + HOLE + 3; y++) {
            for (int x = (int) (X - HOLE) - 3; x <= X + HOLE + 3; x++) {
                double off = Math.abs(Math.hypot(x + 0.5 - X, y + 0.5 - Y) - HOLE) / 1.1;
                if (off < 1) {
                    light(out, y * W + x, hot, 0.9 * (1 - off));
                }
            }
        }
        lay(out, t, before, count);
        falling(out, t, true);
    }

    private void lay(int[] out, double t, int from, int to) {
        for (int i = from; i < to; i++) {
            double wave = 0.72 + 0.26 * Math.sin(slow[i] + t * 1.5) + 0.2 * Math.sin(fast[i] + t * 4.2);
            light(out, at[i], color[i], much[i] * wave * 1.35);
        }
    }

    /** Crumbs that are pulled in on a spiral and get faster on the way. */
    private void falling(int[] out, double t, boolean front) {
        for (int i = 0; i < 20; i++) {
            double life = (t * (0.07 + 0.04 * Noise.at(i, 355)) + Noise.at(i, 356)) % 1;
            double r = NEAR + (FAR + 0.3 - NEAR) * Math.pow(1 - life, 0.7);
            double a = Math.TAU * Noise.at(i, 357) - 9 * life * life - 2 * life;
            double x = Math.cos(a) * r;
            double y = Math.sin(a) * r * FLAT;
            if (y >= 0 != front || !front && Math.hypot(x, y) < 1.05) {
                continue;
            }
            int px = (int) (X + (x * COS - y * SIN) * HOLE);
            int py = (int) (Y + (x * SIN + y * COS) * HOLE);
            double glow = Math.min(1, 6 * life * (1 - life) + 0.2);
            for (int k = 0; k < 9; k++) {
                int nx = px + k % 3 - 1;
                int ny = py + k / 3 - 1;
                if (nx >= 0 && nx < W && ny >= 0 && ny < H) {
                    light(out, ny * W + nx, hot, glow * (k == 4 ? 1 : k % 2 == 1 ? 0.45 : 0.12));
                }
            }
        }
    }

    /** Adds light to a pixel, so bright things on top of each other get brighter. */
    private static void light(int[] out, int i, int argb, double amount) {
        double m = Math.clamp(amount, 0, 1.4);
        int c = out[i];
        int r = Math.min(255, (int) ((c >> 16 & 255) * (1 - 0.6 * Math.min(1, m)) + (argb >> 16 & 255) * m));
        int g = Math.min(255, (int) ((c >> 8 & 255) * (1 - 0.6 * Math.min(1, m)) + (argb >> 8 & 255) * m));
        int b = Math.min(255, (int) ((c & 255) * (1 - 0.6 * Math.min(1, m)) + (argb & 255) * m));
        out[i] = 0xFF000000 | r << 16 | g << 8 | b;
    }
}
