package com.vinixy.vista.core;

/** Pictures of things in the sky, computed at start-up into one texture. */
public enum SkyArt implements Region {
    SUN(0, 0, 512, 512), MOON(512, 0, 512, 512), PLANET(1024, 0, 512, 512), ECLIPSE(0, 512, 512, 512),
    NEBULA(512, 512, 512, 512), STAR(1024, 512, 128, 128), SOLID(1160, 520, 16, 16), STREAK(1024, 700, 256, 32);

    public static final int WIDTH = 1536;
    public static final int HEIGHT = 1024;

    private final int x;
    private final int y;
    private final int width;
    private final int height;

    SkyArt(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    @Override
    public float u(double amount) {
        return (float) ((x + 0.5 + amount * (width - 1)) / WIDTH);
    }

    @Override
    public float v(double amount) {
        return (float) ((y + 0.5 + amount * (height - 1)) / HEIGHT);
    }

    public static int[] pixels() {
        int[] out = new int[WIDTH * HEIGHT];
        for (SkyArt s : values()) {
            java.util.stream.IntStream.range(0, s.height).parallel().forEach(row -> {
                for (int column = 0; column < s.width; column++) {
                    out[(s.y + row) * WIDTH + s.x + column] =
                            s.sample((column + 0.5) / s.width * 2 - 1, (row + 0.5) / s.height * 2 - 1);
                }
            });
        }
        return out;
    }

    /** Colour at a point of the picture, where both directions go from -1 to 1 and y points down. */
    int sample(double x, double y) {
        double r = Math.hypot(x, y);
        return switch (this) {
            case SOLID -> 0xFFFFFFFF;
            case SUN -> {
                double core = 1 - step(0.3, 0.33, r);
                double halo = Math.pow(Math.max(0, 1 - r), 2.6) * 0.95 + 0.4 * Math.exp(-Math.max(0, r - 0.3) * 14);
                int color = Colors.mix(0xFFB066, 0xFFF3D0, Math.max(core, 1 - r * 1.5));
                yield argb(Math.max(core, halo * edge(r)), color);
            }
            case MOON -> moon(x, y, r);
            case PLANET -> planet(x, y);
            case ECLIPSE -> eclipse(x, y, r);
            case NEBULA -> {
                double warpX = Noise.cloud(x * 2 + 5, y * 2, 21) - 0.5;
                double warpY = Noise.cloud(x * 2, y * 2 + 9, 22) - 0.5;
                double body = Noise.cloud(x * 2.4 + warpX * 2.4 + 3, y * 2.4 + warpY * 2.4, 23);
                double veins = 1 - Math.abs(Noise.cloud(x * 3 + warpY * 3, y * 3 + warpX * 3 + 7, 24) * 2 - 1);
                double shape = Math.max(0, body * 1.5 - 0.42) * (0.55 + 0.6 * veins * veins);
                yield argb(shape * Math.pow(Math.max(0, 1 - r), 0.8) * 1.15, 0xFFFFFF);
            }
            case STAR -> {
                double cross = Math.exp(-Math.abs(x) * 26) * Math.max(0, 1 - Math.abs(y))
                        + Math.exp(-Math.abs(y) * 26) * Math.max(0, 1 - Math.abs(x));
                yield argb(edge(r) * (1.4 * Math.exp(-r * r * 60) + 0.35 * Math.exp(-r * 6) + 0.4 * cross), 0xFFFFFF);
            }
            case STREAK -> argb(Math.pow((x + 1) / 2, 2.4) * Math.exp(-y * y * 7) * (1 - step(0.93, 1, x)), 0xFFFFFF);
        };
    }

    private static int moon(double x, double y, double r) {
        double size = 0.62;
        if (r > size + 0.01) {
            double halo = 0.42 * Math.exp(-(r - size) * 9) + 0.14 * Math.pow(Math.max(0, 1 - r) / (1 - size), 1.5);
            return argb(halo * edge(r), 0xDCE6FF);
        }
        double z = Math.sqrt(Math.max(0, 1 - r * r / size / size));
        double u = x / size;
        double v = y / size;
        double stretch = 1 / (0.45 + 0.55 * z);
        double sea = step(0.5, 0.66, Noise.cloud(u * stretch * 1.7 + 4, v * stretch * 1.7 + 2, 31));
        double light = 0.95 - 0.2 * sea + 0.12 * (Noise.cloud(u * stretch * 7, v * stretch * 7, 32) - 0.5);
        for (int i = 0; i < 46; i++) {
            double a = Noise.at(i, 33) * Math.TAU;
            double d = Math.sqrt(Noise.at(i, 34)) * 0.93;
            double radius = 0.018 + 0.1 * Math.pow(Noise.at(i, 35), 4);
            double cx = Math.cos(a) * d;
            double cy = Math.sin(a) * d;
            // Craters look flatter towards the moon's edge.
            double along = (u - cx) * Math.cos(a) + (v - cy) * Math.sin(a);
            double across = -(u - cx) * Math.sin(a) + (v - cy) * Math.cos(a);
            double c = Math.hypot(along / Math.sqrt(Math.max(0.05, 1 - d * d)), across) / radius;
            if (c < 1.5) {
                double side = ((u - cx) + (v - cy)) / radius * 0.7;
                light += c < 1 ? -0.09 - 0.1 * side * -1 * (1 - c) : 0.1 * (1 - (c - 1) * 2);
                light += 0.09 * Math.exp(-Math.pow((c - 1) * 7, 2)) * side;
            }
        }
        light *= 0.88 + 0.12 * Math.pow(z, 0.5);
        int color = Colors.mix(0x5E6A94, 0xFFFBEF, light);
        return argb(1 - step(size - 0.006, size + 0.004, r) + 0.42 * step(size - 0.006, size + 0.004, r), color);
    }

    private static int planet(double px, double py) {
        double tilt = 0.38;
        double x = px * Math.cos(tilt) + py * Math.sin(tilt);
        double y = -px * Math.sin(tilt) + py * Math.cos(tilt);
        double size = 0.47;
        double r = Math.hypot(x, y);
        double ringY = y / 0.24;
        double ring = Math.hypot(x, ringY);
        int color = 0;
        double alpha = 0;
        if (r < size + 0.004) {
            double z = Math.sqrt(Math.max(0.01, 1 - r * r / size / size));
            double v = y / size;
            double u = x / size / (0.4 + 0.6 * z);
            double swirl = 0.13 * (Noise.cloud(u * 1.6 + 3, v * 7, 41) - 0.5) + 0.05 * Math.sin(u * 7 + v * 24);
            double band = Noise.smooth((v + swirl + 1) * 6.5, 40, 42);
            color = Colors.mix(0x5B3FA8, 0xF7B7C8, band);
            color = Colors.mix(color, 0xFFE7C9, step(0.62, 0.85, Noise.smooth((v + swirl) * 11 + 30, 80, 43)) * 0.7);
            // Lit from the upper left, with a glowing rim of air.
            double sun = Math.clamp(-px / size * 0.62 - py / size * 0.5 + z * 0.68, 0, 1);
            color = Colors.mix(0x140A33, color, 0.12 + 0.88 * Math.pow(sun, 0.8));
            color = Colors.mix(color, 0xC9A8FF, Math.pow(1 - z, 3) * (0.25 + 0.6 * sun));
            // The ring throws a thin shadow on the planet.
            double shadow = Math.exp(-Math.pow((y - 0.07) / 0.022, 2)) * 0.5;
            color = Colors.mix(color, 0x140A33, shadow);
            alpha = 1 - 0.6 * step(size - 0.004, size + 0.004, r);
        } else {
            alpha = 0.34 * Math.exp(-(r - size) * 15) * edge(Math.hypot(px, py));
            color = 0xB890FF;
        }
        boolean front = y > 0 || r > size;
        if (ring > 0.6 && ring < 0.97 && front) {
            double t = (ring - 0.6) / 0.37;
            double grain = 0.35 + 0.65 * Noise.smooth(t * 26, 64, 44);
            double cover = grain * step(0, 0.05, t) * (1 - step(0.93, 1, t)) * (1 - 0.9 * Math.exp(-Math.pow((t - 0.62) / 0.03, 2)));
            // The far side of the ring passes through the planet's shadow.
            double dark = y < 0 && x > 0.1 && x < 0.62 ? 0.35 : 1;
            int ice = Colors.mix(0xB59AE8, 0xFFE4D6, Noise.smooth(t * 9, 20, 45));
            color = Colors.mix(color, Colors.mix(0x140A33, ice, dark), alpha < 0.02 ? 1 : cover);
            alpha = Math.max(alpha, cover * 0.95);
        }
        return argb(alpha, color);
    }

    private static int eclipse(double x, double y, double r) {
        double size = 0.36;
        double angle = Math.atan2(y, x) / Math.TAU + 0.5;
        double rays = 0.55 * Noise.smooth(angle * 18, 18, 51) + 0.45 * Noise.smooth(angle * 60, 60, 52);
        double off = Math.max(0, r - size);
        double corona = 0.75 * Math.exp(-off * (9 - 5 * rays)) + 0.9 * Math.exp(-off * 60);
        int color = Colors.mix(0xFF5A34, 0xFFF0CF, Math.exp(-off * 16));
        double disc = 1 - step(size - 0.008, size + 0.006, r);
        return argb(Math.max(disc, corona * edge(r)), Colors.mix(color, 0x0A0206, disc));
    }

    /** Fades out before the border of the picture. */
    private static double edge(double r) {
        return 1 - step(0.8, 0.99, r);
    }

    static double step(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static int argb(double alpha, int rgb) {
        return (int) Math.round(Math.clamp(alpha, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
    }
}
