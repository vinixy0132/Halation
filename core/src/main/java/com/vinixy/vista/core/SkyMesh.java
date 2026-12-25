package com.vinixy.vista.core;

import java.util.Comparator;
import java.util.stream.IntStream;

/** A whole sky as quads around the viewer, in three parts that are drawn one after the other. */
public final class SkyMesh {
    private static final double RADIUS = 45;
    private static final int SIDES = 48;

    private SkyMesh() {
    }

    /** Smooth colours from the horizon to the top. Below the horizon it lets the game's fog show. */
    public static void dome(Look look, Brush brush) {
        double[] stops = {-4, 1, 4, 8, 12, 16, 22, 28, 36, 46, 58, 72, 90};
        for (int i = 0; i + 1 < stops.length; i++) {
            int low = look.gradient(stops[i]) | (i == 0 ? 0 : 0xFF000000);
            int high = look.gradient(stops[i + 1]) | 0xFF000000;
            for (int side = 0; side < SIDES; side++) {
                double a = 360.0 * side / SIDES;
                double b = 360.0 * (side + 1) / SIDES;
                onDome(brush, a, stops[i], low);
                onDome(brush, b, stops[i], low);
                onDome(brush, b, stops[i + 1], high);
                onDome(brush, a, stops[i + 1], high);
            }
        }
    }

    /** Stars, coloured clouds of gas and the aurora. These turn slowly. */
    public static void lights(Look look, Brush brush) {
        if (look.nebula() != 0) {
            for (int i = 0; i < 16; i++) {
                double turn = Noise.at(i, 1) * 360;
                double up = 12 + Noise.at(i, 2) * 70;
                int color = Colors.mix(look.nebula(), i % 3 == 0 ? 0x4B7BFF : i % 3 == 1 ? 0xFF6FB5 : look.nebula(), 0.45);
                picture(brush, SkyArt.NEBULA, turn, up, 60 + 45 * Noise.at(i, 3), Noise.at(i, 4) * 6,
                        0x9A000000 | color & 0xFFFFFF);
            }
        }
        // All around in order, so that those behind the viewer can be left out together.
        int[] stars = IntStream.range(0, (int) (look.stars() * 1500)).boxed()
                .sorted(Comparator.comparingDouble(i -> Noise.at(i, 9))).mapToInt(i -> i).toArray();
        for (int i : stars) {
            double up = Math.toDegrees(Math.asin(Noise.at(i, 5)));
            double big = Math.pow(Noise.at(i, 6), 9);
            int tint = Noise.at(i, 7) < 0.3 ? 0xBFD2FF : Noise.at(i, 7) > 0.8 ? 0xFFE3C2 : 0xFFFFFF;
            double shine = (0.35 + 0.65 * Noise.at(i, 8)) * Math.clamp(up / 14, 0, 1);
            picture(brush, SkyArt.STAR, Noise.at(i, 9) * 360, up, 0.7 + 3.4 * big, 0,
                    Colors.fade(0xFF000000 | tint, shine));
        }
        if (look.aurora()) {
            curtain(brush, 62, 34, 0.0, 0x6EE7A0);
            curtain(brush, 48, 28, 1.9, 0x3FD0C9);
            curtain(brush, 36, 30, 3.7, 0xB388FF);
        }
    }

    /** The great body and the land on the horizon, in front of everything else. */
    public static void front(Look look, Brush brush) {
        Look.Body body = look.body();
        if (body != Look.Body.NONE) {
            picture(brush, body.piece(), body.direction, body.height, body.size, 0, 0xFF000000 | body.tint);
        }
        Scenery scenery = look.scenery();
        int steps = scenery == Scenery.CITY || scenery == Scenery.PINES || scenery == Scenery.SNOW_PEAKS ? 2160 : 1080;
        double width = 360.0 / steps;
        double[] part = {0, 0.4, 0.62, 0.8, 0.92, 1};
        for (int layer = 0; layer < scenery.layers; layer++) {
            for (int i = 0; i < steps; i++) {
                double a = i * width;
                double b = (i + 1) * width;
                double highA = scenery.high(layer, a);
                double highB = scenery.high(layer, b);
                double lowA = Math.max(-5, scenery.low(layer, a));
                double lowB = Math.max(-5, scenery.low(layer, b));
                if (highA <= lowA && highB <= lowB) {
                    continue;
                }
                for (int p = 0; p + 1 < part.length; p++) {
                    land(brush, look, layer, a, lowA, highA, part[p]);
                    land(brush, look, layer, b, lowB, highB, part[p]);
                    land(brush, look, layer, b, lowB, highB, part[p + 1]);
                    land(brush, look, layer, a, lowA, highA, part[p + 1]);
                }
            }
            if (scenery == Scenery.CITY) {
                windows(brush, layer);
            }
        }
    }

    private static void land(Brush brush, Look look, int layer, double degrees, double low, double high, double part) {
        double height = low + (Math.max(low, high) - low) * part;
        int color = look.scenery().color(look, layer, degrees, height, low, high);
        double solid = look.scenery() == Scenery.ISLANDS ? 1 : Math.clamp((height + 4) / 4, 0, 1);
        onDome(brush, degrees, height, (int) (solid * 255) << 24 | color);
    }

    private static void windows(Brush brush, int layer) {
        double w = Scenery.WINDOW;
        int across = (int) (360 / w);
        for (int i = 0; i < across; i++) {
            for (int row = 1; row < 34; row++) {
                double degrees = (i + 0.25) * w;
                double height = (row + 0.27) * w;
                if (Scenery.window(layer, degrees, height, Scenery.CITY.high(layer, degrees))) {
                    int color = Colors.fade(0xFFFFE2A8, 0.3 + 0.3 * layer);
                    onDome(brush, i * w + 0.02, row * w, color);
                    onDome(brush, (i + 0.5) * w, row * w, color);
                    onDome(brush, (i + 0.5) * w, (row + 0.55) * w, color);
                    onDome(brush, i * w + 0.02, (row + 0.55) * w, color);
                }
            }
        }
    }

    private static void onDome(Brush brush, double degrees, double up, int argb) {
        double a = Math.toRadians(degrees);
        double b = Math.toRadians(up);
        brush.point(SkyArt.SOLID, Math.cos(a) * Math.cos(b) * RADIUS, Math.sin(b) * RADIUS,
                Math.sin(a) * Math.cos(b) * RADIUS, 0.5, 0.5, argb);
    }

    /** A square picture facing the viewer. Size is the angle it fills, in degrees. */
    static void picture(Brush brush, Region region, double degrees, double up, double size, double turn, int argb) {
        double a = Math.toRadians(degrees);
        double b = Math.toRadians(up);
        double half = Math.tan(Math.toRadians(size / 2)) * RADIUS;
        double[] middle = {Math.cos(a) * Math.cos(b) * RADIUS, Math.sin(b) * RADIUS, Math.sin(a) * Math.cos(b) * RADIUS};
        double[] right = {-Math.sin(a), 0, Math.cos(a)};
        double[] top = {-Math.cos(a) * Math.sin(b), Math.cos(b), -Math.sin(a) * Math.sin(b)};
        for (int c = 0; c < 4; c++) {
            double x = c == 1 || c == 2 ? 1 : -1;
            double y = c >= 2 ? 1 : -1;
            double rx = (x * Math.cos(turn) - y * Math.sin(turn)) * half;
            double ry = (x * Math.sin(turn) + y * Math.cos(turn)) * half;
            brush.point(region, middle[0] + right[0] * rx + top[0] * ry, middle[1] + right[1] * rx + top[1] * ry,
                    middle[2] + right[2] * rx + top[2] * ry, (x + 1) / 2, (1 - y) / 2, argb);
        }
    }

    /** A hanging ribbon made of fine vertical rays: a bright lower edge that fades upward. */
    private static void curtain(Brush brush, double distance, double height, double phase, int rgb) {
        int steps = 420;
        for (int i = 0; i < steps; i++) {
            for (int part = 0; part < 3; part++) {
                ray(brush, i, steps, part, distance, height, phase, rgb);
                ray(brush, i, steps, part + 1, distance, height, phase, rgb);
                ray(brush, i + 1, steps, part + 1, distance, height, phase, rgb);
                ray(brush, i + 1, steps, part, distance, height, phase, rgb);
            }
        }
    }

    private static final double[] RAY_HEIGHT = {-0.1, 0.06, 0.4, 1};
    private static final double[] RAY_LIGHT = {0, 1, 0.42, 0};

    private static void ray(Brush brush, int i, int steps, int stop, double distance, double height, double phase,
                            int rgb) {
        double angle = Math.TAU * i / steps;
        double d = distance + 9 * Math.sin(3 * angle + phase) + 4 * Math.sin(7 * angle + phase * 2);
        double base = 30 + 5 * Math.sin(2 * angle + phase);
        double glow = 0.5 + 0.5 * Math.sin(2 * angle + phase) * Math.cos(3 * angle);
        double fine = 0.45 + 0.55 * Noise.smooth(i / 4.0, steps / 4, (int) (phase * 10))
                * (0.6 + 0.4 * Noise.smooth(i / 1.5, (int) (steps / 1.5), 40));
        double reach = 0.55 + 0.6 * Noise.smooth(i / 7.0, steps / 7, 41);
        int alpha = (int) (190 * glow * fine * RAY_LIGHT[stop]);
        brush.point(SkyArt.SOLID, Math.cos(angle) * d, base + height * RAY_HEIGHT[stop] * reach, Math.sin(angle) * d,
                0.5, 0.5, alpha << 24 | (stop == 1 ? Colors.mix(rgb, 0xFFFFFF, 0.3) & 0xFFFFFF : rgb));
    }
}
