package com.vinixy.vista.core;

/** A small picture painted pixel by pixel, with a few brushes that know how to shade like pixel art. */
final class Pix {
    final int w;
    final int h;
    final int[] c;

    Pix(int w, int h) {
        this.w = w;
        this.h = h;
        c = new int[w * h];
    }

    int get(int x, int y) {
        return x < 0 || y < 0 || x >= w || y >= h ? 0 : c[y * w + x];
    }

    void set(int x, int y, int argb) {
        if (x >= 0 && y >= 0 && x < w && y < h) {
            c[y * w + x] = argb;
        }
    }

    boolean solid(int x, int y) {
        return get(x, y) >>> 24 > 24;
    }

    void rect(int x, int y, int width, int height, int argb) {
        for (int i = 0; i < width * height; i++) {
            set(x + i % width, y + i / width, argb);
        }
    }

    void disc(double cx, double cy, double r, int argb) {
        for (int y = (int) (cy - r); y <= cy + r; y++) {
            for (int x = (int) (cx - r); x <= cx + r; x++) {
                if (Math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= r) {
                    set(x, y, argb);
                }
            }
        }
    }

    /** Rows of letters, one letter for each pixel. Letters are looked up in keys; anything else stays empty. */
    void stamp(int x, int y, String keys, int[] colors, String... rows) {
        for (int j = 0; j < rows.length; j++) {
            for (int i = 0; i < rows[j].length(); i++) {
                int k = keys.indexOf(rows[j].charAt(i));
                if (k >= 0) {
                    set(x + i, y + j, colors[k]);
                }
            }
        }
    }

    /**
     * Tones of one colour from dark to light. Shadows lean towards blue and lights towards yellow, the way painted
     * pixel art does it; plain darkening looks dull.
     */
    static int[] ramp(int rgb, int tones) {
        float[] hsv = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        int[] out = new int[tones];
        for (int i = 0; i < tones; i++) {
            double t = (double) i / (tones - 1) * 2 - 1.1;
            double hue = hsv[0] + (t < 0 ? toward(hsv[0], 0.7) * 0.2 * -t : toward(hsv[0], 0.14) * 0.22 * t);
            double sat = Math.clamp(hsv[1] * (t < 0 ? 1 - t * 0.25 : 1 - t * 0.55) + (t < 0 ? -t * 0.06 : 0), 0, 1);
            double val = Math.clamp(t < 0 ? hsv[2] * (1 + t * 0.72) : hsv[2] + (1 - hsv[2]) * t * 0.85, 0, 1);
            out[i] = 0xFF000000 | java.awt.Color.HSBtoRGB((float) hue, (float) sat, (float) val) & 0xFFFFFF;
        }
        return out;
    }

    private static double toward(double hue, double goal) {
        double d = goal - hue;
        return d > 0.5 ? d - 1 : d < -0.5 ? d + 1 : d;
    }

    static int tone(int[] ramp, double t) {
        return ramp[Math.clamp((int) Math.floor(t * ramp.length), 0, ramp.length - 1)];
    }

    /** A tapered stroke lit from above, for bones, twigs and claws. */
    void stroke(double x0, double y0, double x1, double y1, double r0, double r1, int[] ramp) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double length = Math.max(1e-6, Math.hypot(dx, dy));
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double t = Math.clamp(((x + 0.5 - x0) * dx + (y + 0.5 - y0) * dy) / length / length, 0, 1);
                double ox = x + 0.5 - x0 - dx * t;
                double oy = y + 0.5 - y0 - dy * t;
                double r = r0 + (r1 - r0) * t;
                if (Math.hypot(ox, oy) <= r) {
                    set(x, y, tone(ramp, 0.55 - 0.4 * (oy + ox * 0.4) / Math.max(0.6, r) + 0.12 * (Noise.at(x * 31 + y, 401) - 0.5)));
                }
            }
        }
    }

    /**
     * One feather from its root to its tip: a dark rim, a light shaft, slanted barbs and a few splits at the edge.
     * light shifts all tones, so feathers further back can be darker.
     */
    void feather(double x0, double y0, double x1, double y1, double half, double light, int[] ramp, int seed) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double length = Math.max(1e-6, Math.hypot(dx, dy));
        dx /= length;
        dy /= length;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double along = (x + 0.5 - x0) * dx + (y + 0.5 - y0) * dy;
                double across = -(x + 0.5 - x0) * dy + (y + 0.5 - y0) * dx;
                double t = along / length;
                if (t < 0 || t > 1) {
                    continue;
                }
                // The feather curves a little towards its tip.
                across += half * 0.5 * t * t;
                double wide = half * Math.min(1, 0.45 + t * 2.2) * Math.pow(1 - Math.pow(t, 3.2), 0.6);
                double split = Noise.at((int) ((along - Math.abs(across) * 0.8) / 2.6), 410 + seed);
                if (split > 0.8 && Math.abs(across) > wide * 0.35 && t > 0.3 || Math.abs(across) > wide) {
                    continue;
                }
                double s = across / Math.max(0.5, wide);
                double tone = light + 0.16 * t - 0.1 * s;
                tone += Math.abs(across) < 0.55 ? 0.16 : 0;
                tone -= Math.abs(s) > 0.72 ? 0.2 : 0;
                tone += ((int) Math.floor(along - Math.abs(across) * 0.8) % 3 == 0 ? -0.09 : 0.02) + 0.08 * (Noise.at(x * 57 + y, 411 + seed) - 0.5);
                set(x, y, tone(ramp, tone));
            }
        }
    }

    /** Fills a closed shape with a colour for each point. */
    void shape(double[][] corners, Paint paint) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (inside(corners, x + 0.5, y + 0.5)) {
                    int argb = paint.at(x, y);
                    if (argb >>> 24 != 0) {
                        set(x, y, argb);
                    }
                }
            }
        }
    }

    interface Paint {
        int at(int x, int y);
    }

    static boolean inside(double[][] p, double x, double y) {
        boolean in = false;
        for (int i = 0, j = p.length - 1; i < p.length; j = i++) {
            if (p[i][1] > y != p[j][1] > y && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) {
                in = !in;
            }
        }
        return in;
    }

    /** Darkens the pixels at the border of everything painted so far. */
    void rim(double amount) {
        int[] old = c.clone();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (old[y * w + x] >>> 24 > 24 && (hole(old, x - 1, y) || hole(old, x + 1, y) || hole(old, x, y - 1) || hole(old, x, y + 1))) {
                    c[y * w + x] = Colors.mix(old[y * w + x], 0xFF120C1C, amount);
                }
            }
        }
    }

    private boolean hole(int[] old, int x, int y) {
        return x < 0 || y < 0 || x >= w || y >= h || old[y * w + x] >>> 24 <= 24;
    }
}
