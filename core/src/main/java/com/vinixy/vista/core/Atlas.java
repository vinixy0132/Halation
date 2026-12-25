package com.vinixy.vista.core;

/** Every soft shape the client draws, computed once at start-up. White pixels with alpha, so any colour can tint them. */
public final class Atlas {
    public static final int SIZE = 2048;

    public enum Sprite implements Region {
        GLOW(0, 0, 256, 256), SPARK(256, 0, 256, 256), FEATHER(512, 0, 256, 256), SOLID(768, 0, 32, 32),
        DISC(832, 0, 48, 48), NOTCH(896, 0, 48, 48),
        RING(0, 256, 256, 256), DOUBLE_RING(256, 256, 256, 256), SQUARE(512, 256, 256, 256), STAR(768, 256, 256, 256),
        SIGIL(0, 512, 512, 512), CAPE(512, 512, 320, 512),
        BUTTERFLY(1024, 0, 512, 512), MEMBRANE(1536, 0, 256, 256), FUR(1792, 0, 256, 256),
        SCALES(1536, 256, 256, 256), FELT(1792, 256, 256, 256),
        PETAL(1024, 512, 128, 128), LEAF(1152, 512, 128, 128), SNOW(1280, 512, 128, 128), FLOWER(1408, 512, 128, 128),
        HEART(1536, 512, 128, 128), DRUMSTICK(1664, 512, 128, 128), ARMOR(1792, 512, 128, 128),
        BUBBLE(1920, 512, 128, 128), FLAME(1024, 640, 128, 256), NOTE(1152, 640, 128, 128),
        EDGE(1280, 640, 256, 256);

        public final int x;
        public final int y;
        public final int width;
        public final int height;

        Sprite(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        /** Half a pixel inside the edge, so neighbouring sprites never bleed in. */
        @Override
        public float u(double amount) {
            return (float) ((x + 0.5 + amount * (width - 1)) / SIZE);
        }

        @Override
        public float v(double amount) {
            return (float) ((y + 0.5 + amount * (height - 1)) / SIZE);
        }
    }

    private Atlas() {
    }

    /** ARGB pixels, row by row. */
    public static int[] pixels() {
        int[] out = new int[SIZE * SIZE];
        java.util.Arrays.fill(out, 0x00FFFFFF);
        for (Sprite s : Sprite.values()) {
            for (int py = 0; py < s.height; py++) {
                for (int px = 0; px < s.width; px++) {
                    double u = (px + 0.5) / s.width;
                    double v = (py + 0.5) / s.height;
                    out[(s.y + py) * SIZE + s.x + px] = pixel(s, u, v, u * 2 - 1, v * 2 - 1);
                }
            }
        }
        return out;
    }

    private static int pixel(Sprite s, double u, double v, double x, double y) {
        double r = Math.hypot(x, y);
        return switch (s) {
            case SOLID -> 0xFFFFFFFF;
            case DISC -> white(1 - step(0.96, 1.0, r));
            case NOTCH -> white(step(0.96, 1.0, r));
            case GLOW -> white(Math.pow(Math.max(0, 1 - r), 2.2));
            case SPARK -> white(1.2 * Math.pow(Math.max(0, 1 - r * 2.2), 2) + flare(x, y) + flare(y, x));
            case RING -> white(outline(Math.abs(r - 0.78), 0.016) + inside(r, 0.78));
            case DOUBLE_RING -> white(outline(Math.abs(r - 0.82), 0.014)
                    + outline(Math.abs(r - 0.56), 0.01) * dashes(x, y, 24) + inside(r, 0.82) * 0.6);
            case SQUARE -> {
                double qx = Math.abs(x) - 0.56;
                double qy = Math.abs(y) - 0.56;
                double box = Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - 0.14;
                yield white(outline(Math.abs(box), 0.016) + (box < 0 ? 0.14 * Math.exp(box * 5) : 0));
            }
            case STAR -> {
                double d = star(x, y, r);
                yield white(outline(Math.abs(d), 0.015) + (d < 0 ? 0.16 * Math.exp(d * 7) : 0));
            }
            case SIGIL -> white(sigil(x, y, r));
            case FEATHER -> feather(x, v);
            case CAPE -> cape(u, v);
            case BUTTERFLY -> butterfly(u, y);
            case MEMBRANE -> {
                double vein = Math.abs(Math.sin(u * Math.PI * 4 + 1.4 * Noise.cloud(u * 3, v * 3, 91))) / (0.35 + v);
                double fine = Math.abs(Noise.cloud(u * 8, v * 8, 92) - 0.5);
                yield argb(0.97, 0.82 - 0.3 * Math.exp(-vein * 9) - 0.14 * Math.exp(-fine * 40) + 0.1 * v);
            }
            case FUR -> argb(1, 0.78 + 0.34 * (Noise.flat(u * 46, v * 7 + Noise.at((int) (u * 46), 93) * 5, 94) - 0.5)
                    + 0.14 * (Noise.flat(u * 90, v * 16, 95) - 0.5));
            case SCALES -> {
                double row = Math.floor(v * 16);
                double sx = (u * 8 + row % 2 * 0.5) % 1 * 2 - 1;
                double sy = v * 16 - row;
                double rim = Math.abs(Math.hypot(sx, sy * 1.1) - 0.95);
                yield argb(1, 0.92 - 0.32 * sy - 0.35 * Math.exp(-rim * rim * 60));
            }
            case FELT -> argb(1, 0.84 + 0.2 * (Noise.cloud(u * 16, v * 16, 96) - 0.5)
                    + 0.07 * Math.sin(u * 200) * Math.sin(v * 200));
            case PETAL -> {
                double wide = 0.62 * Math.pow(Math.sin(Math.PI * Math.min(1, v * 0.88 + 0.06)), 0.8) * (0.7 + 0.5 * (1 - v));
                double notch = v < 0.2 ? 0.16 * (1 - v / 0.2) : 0;
                double inside = Math.min(wide - Math.abs(x), Math.abs(x) - notch + 0.02);
                yield argb(step(-0.02, 0.05, inside) * step(0.02, 0.06, v), 1 - 0.32 * v * v - 0.1 * Math.exp(-Math.abs(x) * 16));
            }
            case LEAF -> {
                double wide = 0.5 * Math.pow(Math.sin(Math.PI * Math.clamp((v - 0.04) / 0.82, 0, 1)), 0.75);
                double stalk = v > 0.8 ? 0.035 : 0;
                double veins = Math.exp(-Math.abs(x) * 22) + 0.5 * Math.exp(-Math.abs(Math.sin((v * 7 + Math.abs(x) * 2.2) * Math.PI)) * 7);
                yield argb(1 - step(-0.02, 0.03, Math.abs(x) - Math.max(wide, stalk)), 0.8 + 0.15 * x - 0.22 * Math.min(1, veins));
            }
            case SNOW -> {
                double turn = Math.atan2(y, x);
                double folded = Math.abs(turn - Math.round(turn / (Math.PI / 3)) * Math.PI / 3);
                double along = r * Math.cos(folded);
                double across = r * Math.sin(folded);
                double d = along < 0.86 ? across : 9;
                for (double at : new double[] {0.3, 0.52, 0.7}) {
                    double t = along - at;
                    double branch = Math.abs(across - t * 1.4) * 0.6;
                    d = Math.min(d, t > 0 && t < 0.17 * (1.15 - at) * 1.4 ? branch : 9);
                }
                yield white(1 - step(0.025, 0.06, d) + 0.3 * Math.max(0, 1 - r) * Math.exp(-d * 8));
            }
            case FLOWER -> {
                double turn = Math.atan2(x, -y);
                double petal = Math.abs(Math.cos(turn * 2.5));
                double rim = 0.36 + 0.52 * Math.pow(petal, 0.55);
                double middle = 1 - step(0.15, 0.2, r);
                yield argb(1 - step(-0.03, 0.02, r - rim), middle > 0.5 ? 0.6 + 0.3 * Noise.cloud(x * 14, y * 14, 97)
                        : 0.86 + 0.18 * r - 0.16 * Math.exp(-petal * 9) - 0.2 * Math.exp(-(r - 0.18) * 14));
            }
            case HEART -> {
                double d = heart(x, y);
                double shine = Math.exp(-(Math.pow((x + 0.42) / 0.2, 2) + Math.pow((y + 0.36) / 0.13, 2)));
                yield argb(1 - step(-0.03, 0.03, d), 0.86 - 0.24 * step(-0.3, 1, y) - 0.2 * step(-0.16, 0, d) + 0.4 * shine);
            }
            case DRUMSTICK -> {
                double along = (x - y) * 0.7071;
                double across = (x + y) * 0.7071;
                double meat = Math.hypot((along - 0.22) / 1.15, across / (0.95 - 0.35 * along)) - 0.56;
                double bone = Math.max(Math.abs(across) - 0.13, Math.max(-along - 0.88, along));
                bone = Math.min(bone, Math.min(Math.hypot(along + 0.88, across - 0.14), Math.hypot(along + 0.88, across + 0.14)) - 0.16);
                double shine = Math.exp(-(Math.pow((along - 0.35) / 0.3, 2) + Math.pow((across + 0.24) / 0.1, 2)));
                yield meat < 0 ? argb(1, 0.82 - 0.25 * step(-0.2, 0, meat) + 0.35 * shine)
                        : argb(1 - step(-0.02, 0.03, Math.min(meat, bone)), 1);
            }
            case ARMOR -> {
                double side = Math.abs(x);
                double chest = Math.max(side - (y < -0.1 ? 0.56 : 0.56 + (y + 0.1) * -0.12), Math.max(-y - 0.62, y - 0.8));
                double shoulder = Math.max(Math.abs(side - 0.6) - 0.3, Math.abs(y + 0.42) - 0.3 - 0.12 * (0.9 - side));
                double neck = Math.hypot(side / 0.34, (y + 0.72) / 0.36) - 1;
                double d = Math.max(Math.min(chest, shoulder), -neck * 0.3);
                yield argb(1 - step(-0.02, 0.03, d), 0.9 - 0.22 * step(-0.6, 0.9, y) - 0.24 * step(-0.12, 0, d)
                        - 0.16 * Math.exp(-side * 22));
            }
            case BUBBLE -> argb((1 - step(0.76, 0.82, r)) * (0.25 + 0.75 * step(0.5, 0.74, r))
                    + 0.9 * Math.exp(-Math.pow(Math.hypot(x + 0.28, y + 0.3) / 0.13, 2)), 1);
            case FLAME -> {
                double wobble = 0.24 * (Noise.flat(u * 3, v * 5, 98) - 0.5) * (1 - v);
                double wide = 0.72 * Math.pow(v, 0.75) * Math.sqrt(Math.max(0, 1 - Math.pow((v - 0.72) / 0.28, 2) * (v > 0.72 ? 1 : 0)));
                double inside = 1 - Math.abs(x + wobble) / Math.max(0.01, wide);
                yield argb(step(0, 0.55, inside) * step(0, 0.2, v), 0.55 + 0.45 * step(0.2, 0.9, inside * (0.4 + 0.6 * v)));
            }
            case EDGE -> white(Math.pow(Math.clamp((Math.pow(Math.pow(Math.abs(x), 5) + Math.pow(Math.abs(y), 5), 0.2) - 0.6) / 0.42, 0, 1), 1.8));
            case NOTE -> {
                double head = Math.hypot((x + 0.42) * 0.9 + (y - 0.52) * 0.3, (y - 0.52) * 1.25) - 0.25;
                double second = Math.hypot((x - 0.38) * 0.9 + (y - 0.38) * 0.3, (y - 0.38) * 1.25) - 0.25;
                double stems = Math.min(Math.max(Math.abs(x + 0.2) - 0.055, Math.abs(y) - 0.52),
                        Math.max(Math.abs(x - 0.6) - 0.055, Math.abs(y + 0.13) - 0.52));
                double beam = Math.max(Math.abs(x - 0.2) - 0.45, Math.abs(y + 0.5 + (x - 0.2) * 0.17) - 0.13);
                yield white(1 - step(-0.02, 0.03, Math.min(Math.min(head, second), Math.min(stems, beam))));
            }
        };
    }

    private static double flare(double along, double across) {
        double length = Math.max(0, 1 - Math.abs(along));
        return Math.pow(length, 3) * Math.exp(-Math.abs(across) * 34 / (length + 0.15));
    }

    /** A crisp line with a soft halo on both sides. */
    private static double outline(double distance, double half) {
        return 1 - step(half, half + 0.014, distance) + 0.42 * Math.exp(-distance * distance / 0.0055);
    }

    private static double inside(double r, double rim) {
        return r < rim ? 0.16 * Math.pow(r / rim, 5) : 0;
    }

    private static double dashes(double x, double y, int count) {
        return step(-0.25, 0.1, Math.cos(Math.atan2(y, x) * count));
    }

    /** Vista's own mark: a sun over the horizon, held in a graduated dial. */
    private static double sigil(double x, double y, double r) {
        double angle = Math.atan2(y, x);
        double tick = Math.abs(Math.sin(angle * 36)) / 36 * r;
        boolean major = Math.floorMod(Math.round(angle / Math.TAU * 72), 6) == 0;
        double d = Math.abs(r - 0.93);
        d = Math.min(d, Math.abs(r - 0.8) + 0.003);
        d = Math.min(d, Math.max(tick, Math.max((major ? 0.81 : 0.87) - r, r - 0.92)));
        d = Math.min(d, Math.abs(r - 0.66) + 0.002);
        for (int i = 0; i < 6; i++) {
            double a = Math.TAU * i / 6;
            d = Math.min(d, Math.abs(Math.hypot(x - Math.cos(a) * 0.73, y - Math.sin(a) * 0.73) - 0.035));
        }
        // Rays of the sun reach out from its disc.
        double ray = Math.abs(Math.sin(angle * 8)) / 8 * r;
        d = Math.min(d, Math.max(ray, Math.max(0.36 - r, r - (Math.cos(angle * 8) > 0 ? 0.58 : 0.48))));
        d = Math.min(d, Math.abs(r - 0.28));
        for (int wave = 0; wave < 3; wave++) {
            double line = 0.05 + wave * 0.075 + 0.018 * Math.sin(x * 16 + wave * 1.7);
            d = Math.min(d, Math.max(Math.abs(y - line), r - 0.27));
        }
        return (1 - step(0.006, 0.013, d) + 0.3 * Math.exp(-d * 26)) * (1 - step(0.95, 1, r));
    }

    /** Signed distance to a five-pointed star, found on one folded half-point. */
    private static double star(double x, double y, double r) {
        double half = Math.PI / 5;
        double turn = Math.atan2(x, -y);
        double folded = Math.abs(turn - Math.round(turn / (half * 2)) * half * 2);
        double px = r * Math.cos(folded);
        double py = r * Math.sin(folded);
        double ex = 0.4 * Math.cos(half) - 0.8;
        double ey = 0.4 * Math.sin(half);
        double t = Math.clamp(((px - 0.8) * ex + py * ey) / (ex * ex + ey * ey), 0, 1);
        double distance = Math.hypot(px - 0.8 - ex * t, py - ey * t);
        return (px - 0.8) * ey - py * ex < 0 ? -distance : distance;
    }

    /** Root at the top, rounded tip at the bottom. */
    private static int feather(double x, double v) {
        double body = v < 0.6 ? step(-0.25, 0.6, v) : Math.sqrt(Math.max(0, 1 - Math.pow((v - 0.6) / 0.39, 2)));
        double alpha = 1 - step(-0.1, 0.02, Math.abs(x) - 0.88 * body);
        double strand = v * 60 - Math.abs(x) * 7;
        double barbs = 0.95 + 0.05 * Math.sin(strand * 2.6);
        double shaft = (1 - step(0.02, 0.08, Math.abs(x))) * (1 - step(0.75, 0.92, v));
        double rim = step(-0.4, 0, Math.abs(x) - 0.88 * body);
        double light = (0.66 + 0.2 * v + 0.14 * rim) * barbs * (1 - 0.14 * Math.max(0, x)) + shaft * 0.3;
        return argb(alpha, light);
    }

    private static int cape(double u, double v) {
        double wide = 320.0 / 512;
        double weave = 0.03 * Math.sin(u * 320) * Math.sin(v * 512) + 0.02 * Math.sin(u * 47) * Math.sin(v * 9);
        double light = 0.8 - 0.14 * v + weave;
        double border = Math.min(Math.min(u, 1 - u) * wide, Math.min(v, 1 - v));
        double trim = 1 - step(0.004, 0.008, Math.abs(border - 0.035));
        double px = (u - 0.5) * wide;
        double py = v - 0.36;
        double r = Math.hypot(px, py);
        double line = 0.045 + 0.012 * Math.sin(px * 40);
        double sun = (1 - step(0.115, 0.121, r)) * (1 - step(line, line + 0.006, py));
        double angle = Math.atan2(py, px);
        double ray = Math.max(Math.abs(Math.sin(angle * 8)) / 8 * r - 0.004, Math.max(0.14 - r, r - 0.185));
        double rays = (1 - step(0, 0.005, ray)) * (1 - step(-0.035, -0.025, py));
        light = mix(light, 1, Math.max(Math.max(sun, rays), trim * 0.8));
        for (int wave = 0; wave < 3; wave++) {
            double at = 0.075 + wave * 0.034 + 0.01 * Math.sin(px * 40 + wave * 1.8);
            double reach = 0.19 - wave * 0.045;
            double w = (1 - step(0.005, 0.01, Math.abs(py - at))) * (1 - step(reach, reach + 0.01, Math.abs(px)));
            light = mix(light, 0.95, w);
        }
        return argb(1, light);
    }

    /** Signed distance to a heart, negative inside. */
    private static double heart(double x, double y) {
        double px = Math.abs(x) / 1.55;
        double py = (0.82 - y) / 1.55;
        double d;
        if (px + py > 1) {
            d = Math.hypot(px - 0.25, py - 0.75) - Math.sqrt(2) / 4;
        } else {
            double m = 0.5 * Math.max(px + py, 0);
            d = Math.min(Math.hypot(px, py - 1), Math.hypot(px - m, py - m)) * Math.signum(px - py);
        }
        return d * 1.55;
    }

    /** One side of a butterfly, joined to the body at the left edge. */
    private static int butterfly(double u, double y) {
        double r = Math.hypot(u, y);
        double angle = Math.toDegrees(Math.atan2(-y, u));
        double rim;
        double wing;
        if (angle > -4) {
            wing = Math.clamp((angle + 4) / 78, 0, 1);
            rim = 1.02 * Math.pow(Math.sin(Math.PI * Math.pow(wing, 0.78)), 0.27) * (0.74 + 0.28 * wing)
                    * (1 + 0.016 * Math.sin(angle * 0.9));
        } else {
            wing = Math.clamp((-angle - 4) / 80, 0, 1);
            rim = 0.88 * Math.pow(Math.sin(Math.PI * Math.pow(wing, 0.72)), 0.27) * (0.74 + 0.26 * wing)
                    * (1 + 0.03 * Math.sin(angle * 0.7));
        }
        double alpha = 1 - step(rim - 0.012, rim + 0.004, r);
        double border = step(rim * 0.82, rim * 0.89, r + 0.016 * Math.sin(angle * 0.55)) * step(0.25, 0.5, r);
        double spots = Math.exp(-Math.pow((r / rim - 0.91) / 0.028, 2)) * step(0.4, 0.8, Math.cos(angle * 0.9));
        double vein = Math.exp(-Math.abs(Math.sin(Math.toRadians(angle * 9))) * r * 26) * step(0.1, 0.3, r);
        double eye = Math.exp(-Math.pow((r / rim - 0.62) / 0.09, 2)) * Math.exp(-Math.pow((wing - 0.45) / 0.14, 2));
        double light = 0.62 + 0.38 * r / rim - 0.42 * vein + 0.25 * eye;
        light = mix(light, 0.1, border);
        return argb(alpha * (0.86 + 0.14 * border), Math.max(light, spots));
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double step(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static int white(double alpha) {
        return argb(alpha, 1);
    }

    private static int argb(double alpha, double light) {
        int a = (int) Math.round(Math.clamp(alpha, 0, 1) * 255);
        int l = (int) Math.round(Math.clamp(light, 0, 1) * 255);
        return a << 24 | l << 16 | l << 8 | l;
    }
}
