package com.vinixy.vista.core;

import java.util.stream.IntStream;

/** Paints a theme's landscape as a picture, for the menus and for previews. */
public final class Backdrop {
    private static final int PLAIN = 0x7F000000;

    private Backdrop() {
    }

    /** ARGB pixels, row by row. */
    public static int[] paint(Look look, int width, int height) {
        return paint(look, width, height, 78 * Math.min(1, width / (height * 1.6)) / width);
    }

    /** scale is how many degrees of the sky one pixel shows. */
    static int[] paint(Look look, int width, int height, double scale) {
        int[] out = new int[width * height];
        double across = scale * width;
        double bottom = -3.5;
        // The great body goes to the right of the middle, where menus leave room.
        double left = 252 - across * 0.62;
        IntStream.range(0, height).parallel().forEach(row -> {
            double up = bottom + (height - row - 0.5) * scale;
            for (int column = 0; column < width; column++) {
                out[row * width + column] = point(look, left + (column + 0.5) * scale, up, scale);
            }
        });
        stars(look, out, width, height, scale);
        for (int i = 0; i < out.length; i++) {
            out[i] |= 0xFF000000;
        }
        return out;
    }

    private static int point(Look look, double degrees, double up, double pixel) {
        int color = look.gradient(Math.max(0, up) * 1.35);
        if (look.nebula() != 0) {
            double warp = Noise.cloud(degrees * 0.05, up * 0.05, 61) * 3;
            double gas = Math.max(0, Noise.cloud(degrees * 0.045 + warp, up * 0.07 + warp, 62) * 1.7 - 0.72);
            int tint = Colors.mix(look.nebula(), 0xFF7FC0, Noise.cloud(degrees * 0.04, up * 0.04, 63));
            color = Colors.mix(color, tint, Math.min(0.75, gas) * Math.clamp(up / 9, 0, 1));
        }
        if (look.aurora()) {
            color = aurora(color, degrees, up);
        }
        // Marks plain sky until something is painted over it.
        color = color & 0xFFFFFF | PLAIN;
        Look.Body body = look.body();
        if (body != Look.Body.NONE) {
            double x = (degrees - body.direction) / (body.size / 2);
            double y = (body.height * 0.86 - up) / (body.size / 2);
            if (Math.abs(x) < 1 && Math.abs(y) < 1) {
                int over = body.piece().sample(x, y);
                double cover = (over >>> 24) / 255.0;
                color = Colors.mix(color, multiply(over, body.tint), cover) & 0xFFFFFF | (cover < 0.25 ? PLAIN : 0);
            }
        }
        Scenery scenery = look.scenery();
        for (int layer = 0; layer < scenery.layers; layer++) {
            double high = scenery.high(layer, degrees);
            double low = scenery.low(layer, degrees);
            double cover = Math.clamp((high - up) / pixel + 0.5, 0, 1) * Math.clamp((up - low) / pixel + 0.5, 0, 1);
            if (cover > 0) {
                int land = scenery.color(look, layer, degrees, Math.min(up, high), low, high);
                if (scenery == Scenery.CITY && Scenery.window(layer, degrees, up, high)) {
                    land = Colors.mix(land, 0xFFE2A8, 0.3 + 0.3 * layer);
                }
                color = Colors.mix(color, land, cover) & 0xFFFFFF;
            }
        }
        return color;
    }

    private static int aurora(int color, double degrees, double up) {
        int[] tint = {0x3FD0C9, 0x6EE7A0, 0xB388FF};
        for (int i = 0; i < 3; i++) {
            double base = 13 + i * 6 + 4 * Math.sin(degrees * 0.07 + i * 2) + 2 * Math.sin(degrees * 0.19 + i);
            double height = (up - base) / (13 + 5 * Noise.smooth(degrees * 0.5, 180, 70 + i));
            if (height > -0.08 && height < 1) {
                double rays = 0.5 + 0.5 * Noise.smooth(degrees * 1.6, 576, 73 + i);
                double light = (height < 0 ? 1 + height / 0.08 : Math.pow(1 - height, 1.8)) * rays;
                color = Colors.mix(color, tint[i], 0.62 * light);
            }
        }
        return color;
    }

    private static void stars(Look look, int[] out, int width, int height, double scale) {
        int count = (int) (look.stars() * 420);
        for (int i = 0; i < count; i++) {
            double cx = Noise.at(i, 81) * width;
            double cy = Math.pow(Noise.at(i, 82), 1.3) * height * 0.8;
            double radius = (0.09 + 0.3 * Math.pow(Noise.at(i, 83), 8)) / scale;
            double shine = 0.35 + 0.65 * Noise.at(i, 84);
            int reach = (int) Math.ceil(radius * 4) + 1;
            for (int y = Math.max(0, (int) cy - reach); y < Math.min(height, cy + reach); y++) {
                for (int x = Math.max(0, (int) cx - reach); x < Math.min(width, cx + reach); x++) {
                    int old = out[y * width + x];
                    if (old >>> 24 != PLAIN >>> 24) {
                        continue;
                    }
                    double d = Math.hypot(x + 0.5 - cx, y + 0.5 - cy) / Math.max(0.6, radius);
                    out[y * width + x] = Colors.mix(old, 0xFFFFFF, shine * Math.exp(-d * d * 1.2)) & 0xFFFFFF | PLAIN;
                }
            }
        }
    }

    static int multiply(int a, int b) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= (a >> shift & 255) * (b >> shift & 255) / 255 << shift;
        }
        return result;
    }
}
