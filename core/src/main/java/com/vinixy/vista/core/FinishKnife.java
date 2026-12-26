package com.vinixy.vista.core;

import com.vinixy.vista.core.KnifeMesh.Sheet;
import com.vinixy.vista.core.KnifeMesh.Stuff;
import com.vinixy.vista.core.Weapons.Kind;
import java.lang.ref.SoftReference;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The colours of a knife. The pattern of a finish is painted on a strip in which the blade is straight, and then laid onto
 * the blade under its light and shadow. Everything else has a plain colour of the finish.
 */
final class FinishKnife implements FinishModel {
    /** How much of the picture that FinishPaint works on belongs to the strip, in units of the knife. */
    private static final int WIDE = 32;
    private static final int HIGH = 88;
    private static final int TOP = 81;
    /** Rows between the bottom of that picture and the hinge of the blade. */
    private static final int BELOW = 10;
    private static final int UNITS = 128;
    /** The column at which the painter has the middle line of a weapon that stands upright. */
    private static final int MIDDLE = 66;
    private static final int[] STEEL = {0xFF39404C, 0xFF59616E, 0xFF7B8491, 0xFF9DA6B2, 0xFFBEC6CF, 0xFFDDE2E7, 0xFFF7F9FB};
    private static final int SHADOW = 0xFF07060E;
    private static final int LIGHT = 0xFFF6F8FF;
    private static final int TONES = 128;
    /** The outlines of the knives at each number of pixels for one unit. */
    private static final Map<List<Object>, SoftReference<FinishShape>> SHAPES = new ConcurrentHashMap<>();

    private final Knife knife;
    private final KnifeMesh mesh;
    private final Finish finish;
    private final int seed;
    private final double wear;
    private final boolean soft;
    /** Pixels for one unit. A moving finish keeps many strips, so they are coarser. */
    private final int fine;
    /** The colour of each stuff for each tone. */
    private final int[][] colors = new int[Stuff.values().length][];

    /** soft: for a knife that is seen from far away. */
    FinishKnife(Knife knife, Finish finish, int seed, double wear, boolean soft) {
        this.knife = knife;
        this.finish = finish;
        this.seed = seed;
        this.wear = wear;
        this.soft = soft;
        mesh = KnifeModel.of(knife);
        fine = soft ? 3 : finish.moves() ? 4 : 6;
        boolean plain = finish == Finish.NONE;
        colors[Stuff.METAL.ordinal()] = tones(plain ? 0x767E8B : finish.metal, 0);
        colors[Stuff.GRIP.ordinal()] = tones(plain ? 0x24262D : finish.grip, 0.04);
        colors[Stuff.ACCENT.ordinal()] = tones(plain ? 0xB0302E : finish.accent, 0);
        colors[Stuff.STEEL.ordinal()] = tones(0xB4BBC4, 0);
        // Only for the gaps between the surfaces in the picture, which nothing shows.
        colors[Stuff.BLADE.ordinal()] = colors[Stuff.STEEL.ordinal()];
        colors[Stuff.DARK.ordinal()] = tones(0x101116, 0);
        colors[Stuff.EDGE.ordinal()] = tones(0xD2D8DF, 0.03);
    }

    /** From dark to light, evenly, with the plain colour in the middle. */
    private static int[] tones(int rgb, double lift) {
        int[] ramp = Pix.ramp(rgb, 9);
        int[] out = new int[TONES];
        for (int i = 0; i < TONES; i++) {
            double t = Math.clamp((double) i / (TONES - 1) + lift, 0, 1) * (ramp.length - 1);
            int k = Math.min((int) t, ramp.length - 2);
            out[i] = Colors.mix(ramp[k], ramp[k + 1], t - k);
        }
        return out;
    }

    @Override
    public int size() {
        return UNITS * fine;
    }

    /** All skins of a knife share this one, because measuring it takes longer than painting. Nobody writes into it. */
    FinishShape shape() {
        FinishShape[] found = new FinishShape[1];
        SHAPES.compute(List.of(knife, fine), (k, known) -> {
            found[0] = known == null ? null : known.get();
            if (found[0] != null) {
                return known;
            }
            found[0] = outline();
            return new SoftReference<>(found[0]);
        });
        return found[0];
    }

    /** Bare steel in the outline of the blade, a little larger than the blade itself. */
    private FinishShape outline() {
        int size = size();
        int[] item = new int[size * size];
        byte[] parts = new byte[item.length];
        double[] reach = KnifeModel.reach(knife);
        for (int row = 0; row < size; row++) {
            double y = UNITS - BELOW - (row + 0.5) / fine;
            if (y < reach[0] - 2 || y > reach[1] + 2) {
                continue;
            }
            double[] side = KnifeModel.sides(knife, Math.clamp(y, reach[0], reach[1]));
            for (int column = 0; column < size; column++) {
                double x = (column + 0.5) / fine - MIDDLE;
                if (x > side[0] - 2.2 && x < side[1] + 2.2) {
                    double brushed = Noise.flat(x / 11, y * 1.6, 71);
                    item[row * size + column] = Pix.tone(STEEL, 0.55 + 0.04 * (brushed - 0.5));
                    parts[row * size + column] = FinishShape.BLADE;
                }
            }
        }
        return new FinishShape(item, size, Kind.SWORD, parts);
    }

    /** Only the strip with the blade is kept. */
    @Override
    public FinishPaint.Picture wrap(int[] color, int[] glow) {
        int wide = WIDE * fine;
        int[] c = new int[wide * HIGH * fine];
        int[] g = new int[c.length];
        for (int i = 0; i < c.length; i++) {
            int from = (i / wide + (UNITS - BELOW - TOP) * fine) * size() + i % wide + (MIDDLE - WIDE / 2) * fine;
            c[i] = FinishShape.solid(color[from]) ? color[from] : STEEL[3];
            g[i] = glow[from];
        }
        return new FinishPaint.Picture(wide, c, g);
    }

    @Override
    public FinishPaint.Picture dressed(FinishPaint.Picture strip) {
        Sheet s = mesh.blade;
        int[] color = new int[s.stuff.length];
        int[] glow = new int[color.length];
        boolean shines = strip.glows();
        for (int i = 0; i < color.length; i++) {
            if (s.stuff[i] != Stuff.BLADE.ordinal()) {
                color[i] = plain(s, i);
                continue;
            }
            double x = (s.straight[i * 2] + WIDE / 2.0) * fine - 0.5;
            double y = (TOP - s.straight[i * 2 + 1]) * fine - 0.5;
            double light = s.tone[i] / 127.0 - 0.5;
            int c = between(strip.color(), strip.size(), x, y);
            color[i] = light < 0 ? Colors.mix(c, SHADOW, Math.min(0.94, -light * 1.9)) : Colors.mix(c, LIGHT, light * 1.25);
            if (shines) {
                int g = between(strip.glow(), strip.size(), x, y);
                int alpha = (int) ((g >>> 24) * Math.clamp(1 + light * 1.4, 0, 1));
                glow[i] = alpha == 0 ? 0 : alpha << 24 | g & 0xFFFFFF;
            }
        }
        return picture(s, color, glow, shines);
    }

    @Override
    public FinishPaint.Picture body() {
        Sheet s = mesh.body;
        int[] color = new int[s.stuff.length];
        for (int i = 0; i < color.length; i++) {
            color[i] = plain(s, i);
        }
        return picture(s, color, new int[color.length], false);
    }

    private FinishPaint.Picture picture(Sheet s, int[] color, int[] glow, boolean shines) {
        return new FinishPaint.Picture(s.width, soft ? s.softened(color, 5) : color, soft && shines ? s.softened(glow, 5) : glow);
    }

    private int plain(Sheet s, int i) {
        int stuff = s.stuff[i];
        int tone = s.tone[i];
        int c = colors[stuff][tone];
        if (wear > 0 && (stuff == Stuff.METAL.ordinal() || stuff == Stuff.ACCENT.ordinal())) {
            // The colour comes off at the rims first, where the light catches them.
            double rim = 0.5 * Math.max(0, tone / 127.0 - 0.4);
            double needed = 0.9 - wear * 0.45;
            // The clouds go up to 1, and most places are too dark to get there even then.
            if (rim + 0.601 > needed
                    && 0.6 * Noise.cloud(i % s.width / 9.0, i / s.width / 9.0, 900 + seed) + rim > needed) {
                c = colors[Stuff.STEEL.ordinal()][tone];
            }
        }
        return c;
    }

    /** The colour between four pixels. What cannot be seen does not count. */
    private static int between(int[] argb, int wide, double x, double y) {
        int high = argb.length / wide;
        int x0 = Math.clamp((int) Math.floor(x), 0, wide - 2);
        int y0 = Math.clamp((int) Math.floor(y), 0, high - 2);
        double fx = Math.clamp(x - x0, 0, 1);
        double fy = Math.clamp(y - y0, 0, 1);
        double a = 0;
        double r = 0;
        double g = 0;
        double b = 0;
        for (int k = 0; k < 4; k++) {
            int c = argb[(y0 + (k >> 1)) * wide + x0 + (k & 1)];
            double w = ((k & 1) == 0 ? 1 - fx : fx) * (k < 2 ? 1 - fy : fy) * (c >>> 24);
            a += w;
            r += w * (c >> 16 & 255);
            g += w * (c >> 8 & 255);
            b += w * (c & 255);
        }
        return a < 0.5 ? 0 : (int) Math.round(a) << 24 | (int) Math.round(r / a) << 16 | (int) Math.round(g / a) << 8
                | (int) Math.round(b / a);
    }
}
