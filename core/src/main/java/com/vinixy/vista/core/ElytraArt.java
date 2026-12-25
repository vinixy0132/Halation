package com.vinixy.vista.core;

/**
 * Puts the picture of a cape on elytra. The game has one picture for both wings and mirrors it. Here each wing has its own,
 * so that they show the whole cape when they are folded: the left wing at the top, the right one below it.
 */
public final class ElytraArt {
    /** Pixels for each pixel of the game's own picture, which is 64 x 32. */
    private static final int FINE = 16;
    public static final int W = 64 * FINE;
    public static final int H = 2 * 32 * FINE;
    /** The outside of a wing in the game's picture. The other parts are its thin edges and an empty front. */
    private static final int LEFT = 36;
    private static final int TOP = 2;
    private static final int ACROSS = 10;
    private static final int DOWN = 20;
    /** The wings are this much larger on every side than their picture. */
    private static final double PUFF = 1;
    /** Folded wings are turned by this much, out and back, around a point this far from the spine. */
    private static final double FOLD = 0.2617994;
    private static final double SHOULDER = 5;
    /** How much larger the picture is than on a cape, and how much of its edge is left out because of the frames. */
    private static final double LARGER = 1.65;
    private static final double EDGE = 0.02;

    private ElytraArt() {
    }

    /** wing is the elytra picture in use, twice as wide as high. It gives the outline and the feathers. */
    public static int[] paint(int[] cape, int capeWidth, int[] wing, int wingWidth) {
        int capeHeight = cape.length / capeWidth;
        int wingHeight = wing.length / wingWidth;
        int[] out = new int[W * H];
        long r = 0;
        long g = 0;
        long b = 0;
        int solid = 0;
        for (int c : cape) {
            if (c >>> 24 > 127) {
                r += c >> 16 & 255;
                g += c >> 8 & 255;
                b += c & 255;
                solid++;
            }
        }
        solid = Math.max(1, solid);
        int plain = 0xFF000000 | (int) (r / solid) << 16 | (int) (g / solid) << 8 | (int) (b / solid);
        double middle = 0;
        int feathers = 0;
        for (int c : wing) {
            if (c >>> 24 > 127) {
                middle += light(c);
                feathers++;
            }
        }
        middle = Math.max(1, middle / Math.max(1, feathers));
        for (int i = 0; i < out.length; i++) {
            int x = i % W;
            boolean right = i / W >= H / 2;
            int y = i / W % (H / 2);
            int from = wing[y * wingHeight / (H / 2) * wingWidth + x * wingWidth / W];
            if (from >>> 24 < 128) {
                continue;
            }
            double px = (x + 0.5) / FINE - LEFT;
            double py = (y + 0.5) / FINE - TOP;
            int color = plain;
            if (px >= 0 && py >= 0 && px < ACROSS && py < DOWN) {
                // Turned the way the folded wing hangs. The game still mirrors the right one.
                double along = px * (ACROSS + 2 * PUFF) / ACROSS - PUFF;
                double low = (py * (DOWN + 2 * PUFF) / DOWN - PUFF) * Math.cos(FOLD) - (2 + PUFF) * Math.sin(FOLD);
                double aside = SHOULDER - along * Math.cos(FOLD) + low * Math.sin(FOLD);
                double down = along * Math.sin(FOLD) + low * Math.cos(FOLD);
                double u = back(0.5 + (right ? aside : -aside) / (ACROSS * LARGER));
                double v = back(down / (16 * LARGER) + EDGE);
                color = smooth(cape, capeWidth, capeHeight, u * capeWidth - 0.5, v * capeHeight - 0.5, plain);
            }
            // The feathers only show as a little light and shade.
            double lit = Math.clamp(1 + 0.45 * (light(from) / middle - 1), 0.72, 1.12);
            out[i] = 0xFF000000 | part(color >> 16 & 255, lit) << 16 | part(color >> 8 & 255, lit) << 8 | part(color & 255, lit);
        }
        return out;
    }

    /** Turns around at the edges of the picture. */
    private static double back(double at) {
        return at < EDGE ? 2 * EDGE - at : at > 1 - EDGE ? 2 - 2 * EDGE - at : at;
    }

    private static int part(int value, double lit) {
        return Math.min(255, (int) (value * lit));
    }

    private static double light(int c) {
        return (c >> 16 & 255) * 0.3 + (c >> 8 & 255) * 0.59 + (c & 255) * 0.11;
    }

    private static int smooth(int[] cape, int w, int h, double x, double y, int plain) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        int top = Colors.mix(at(cape, w, h, x0, y0, plain), at(cape, w, h, x0 + 1, y0, plain), x - x0);
        int low = Colors.mix(at(cape, w, h, x0, y0 + 1, plain), at(cape, w, h, x0 + 1, y0 + 1, plain), x - x0);
        return Colors.mix(top, low, y - y0);
    }

    /** Torn and pointed hems leave holes in the picture. */
    private static int at(int[] cape, int w, int h, int x, int y, int plain) {
        int c = cape[Math.clamp(y, 0, h - 1) * w + Math.clamp(x, 0, w - 1)];
        return c >>> 24 > 127 ? c : plain;
    }
}
