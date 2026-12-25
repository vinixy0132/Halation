package com.vinixy.vista.core;

import static com.vinixy.vista.core.NewKills.figure;
import static com.vinixy.vista.core.NewKills.front;
import static com.vinixy.vista.core.NewKills.tile;
import static com.vinixy.vista.core.NewKills.tones;
import static com.vinixy.vista.core.Scene.ease;
import static com.vinixy.vista.core.Scene.hold;
import static com.vinixy.vista.core.Scene.pop;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.KillModels.Figure;
import com.vinixy.vista.core.PixelModel.Place;

/** The new kill effects in which the body behaves like a picture on a screen. */
final class ScreenKills {
    private ScreenKills() {
    }

    // ---- pixelate

    /** The body is deleted from the feet up: its cubes come loose, fly off sideways and change colour. */
    static void pixelate(Scene s, double t) {
        int[] c = tones(s);
        int[] other = Pix.ramp(turned(s.color, 0.32), 7);
        double facing = front(s);
        double cell = s.height / 32;
        Place body = figure(s, 0, 1, 1);
        // The height, in cells, up to which cubes have come loose. It goes on past the head, so the last ones keep flying.
        double line = -5 + 22 * Math.max(0, t - 0.12) - 3 * (1 - ease(t, 0.12, 1));
        double wx = Math.cos(facing);
        double wz = -Math.sin(facing);
        for (int i = 0; i < Figure.COUNT; i++) {
            double y = Figure.Y[i];
            double over = line - y - 5 * s.rnd(i, 210) + (Figure.X[i] < 8 ? 1.2 : 0);
            if (over < 0) {
                int argb = Figure.COLOR[i] >>> 24 == 0xFF ? Figure.COLOR[i] : c[Figure.COLOR[i] & 7];
                boolean hot = over > -1.6;
                if (over > -5 && !hot) {
                    argb = Colors.mix(argb, c[5], 0.35 * (1 + over / 5) + (Figure.X[i] / 2 + Figure.Y[i] / 2) % 2 * 0.2);
                }
                double jolt = hot ? 0.6 * s.rnd(i, 211) : 0;
                Figure.cell(s.solid, body, i, jolt, hot ? 0xFFFFFFFF : argb);
                continue;
            }
            double p = over / (14 + 11 * s.rnd(i, 212));
            if (p >= 1 || i % 3 == 0) {
                continue;
            }
            double go = p * p * 0.6 + p * 0.4;
            // It leaves in steps, the way a slow screen would draw it.
            double x = body.x(Figure.X[i] - 7.5, 0, 0) + body.x(0, 0, Figure.Z[i] - 3.5);
            double z = body.z(Figure.X[i] - 7.5, 0, 0) + body.z(0, 0, Figure.Z[i] - 3.5);
            double away = go * (0.6 + 2.2 * s.rnd(i, 213));
            double back = (s.rnd(i, 214) - 0.5) * 1.3 * go;
            double up = go * (0.2 + 2 * s.rnd(i, 215)) + 0.05 * Math.sin(over + i);
            double size = cell * (1.1 + 1.3 * Math.pow(s.rnd(i, 216), 2)) * (1 - Math.pow(p, 2.5))
                    * (1 - ease(t, 2.25, 0.33));
            int tone = p < 0.12 ? 0xFFFFFFFF : p < 0.55 ? c[5 - (int) (p * 5)] : other[4 - (int) (p * 2.5)];
            s.box(x + wx * away + wz * back, (y + 0.5) * cell + up, z + wz * away - wx * back, size, size, size * 0.5,
                    facing, 0, 0, tone, i % 7 == 1 ? s.glow : s.solid);
        }
        // The bar over the head that empties as the body goes.
        double shown = pop(t, 0, 0.2) * (1 - ease(t, 2, 0.2));
        double done = Math.clamp((line + 8) / 45, 0, 1);
        double h = s.height + 0.42;
        if (shown > 0) {
            Place bar = Place.at(0, h, 0, facing, 0, 0, 0.06 * shown);
            panel(s, bar, 0, 0, -0.6, 21, 4.6, 0xFFF4F1EA);
            panel(s, bar, 0, 0, -0.3, 20, 3.6, 0xFF1A1622);
            for (int i = 0; i < 12; i++) {
                if (i < (1 - done) * 12) {
                    panel(s, bar, i * 1.55 - 8.5, 0, 0.1, 1.2, 2.4, c[i < 4 ? 3 : i < 8 ? 4 : 5]);
                }
            }
        }
        for (int i = 0; i < 40; i++) {
            int x = i % 8 - 4;
            int z = i / 8 - 2;
            double lit = hold(t, 0.1 + 0.8 * s.rnd(i, 217), 0.05, 0.5 + 1.4 * s.rnd(i, 218), 0.25);
            tile(s, x * 0.24 + 0.12, 0.016, z * 0.24, 0.1, 0, Colors.fade(c[4], 0.55 * lit));
        }
    }

    /** A colour some way around the colour wheel. */
    private static int turned(int rgb, double amount) {
        float[] hsv = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        return java.awt.Color.HSBtoRGB(hsv[0] + (float) amount, Math.max(0.6f, hsv[1]), Math.max(0.7f, hsv[2])) & 0xFFFFFF;
    }

    /** An upright plate in the cells of a place, seen from the front. */
    private static void panel(Scene s, Place at, double x, double y, double z, double w, double h, int argb) {
        KillModels.PLATE.draw(s.solid, at.with(Place.at(x, y, z, 0, 0, 0, 1)).stretched(w, h, 0.2), null,
                (own, px, py, pz) -> argb);
    }

    // ---- glitch

    static final double CUT = 1.72;

    /** The body flickers in slices of red, green and blue until the picture collapses into a line. */
    static void glitch(Scene s, double t) {
        double facing = front(s);
        int frame = (int) (t * 16);
        double wild = Math.max(1 - ease(t, 0.15, 0.2), Math.max(hold(t, 0.75, 0.05, 0.98, 0.1), ease(t, 1.35, 0.3)));
        double cut = ease(t, CUT, 0.12);
        double thin = 1 - ease(t, CUT + 0.14, 0.2);
        double flat = Math.max(0.012, 1 - cut);
        double mid = s.height * 0.55;
        double grow = 1 + 1.2 * cut;
        if (thin <= 0) {
            glitchEnd(s, t);
            return;
        }
        double[] shift = new double[32];
        for (int y = 0; y < 32; y++) {
            int slice = y / 3 + (int) (s.rnd(frame, 220) * 3);
            double r = s.rnd(slice * 17 + frame * 131, 221);
            shift[y] = r > 0.86 - 0.5 * wild ? (s.rnd(slice * 17 + frame * 131, 222) - 0.5) * (3 + 13 * wild) : 0;
        }
        Place body = figure(s, mid * (1 - flat), grow, flat);
        int[] c = KillModels.SLATE;
        boolean hidden = wild > 0.4 && s.rnd(frame, 223) > 0.68;
        if (!hidden && cut < 0.6) {
            double scan = 32 - (t * 38) % 40;
            for (int i = 0; i < Figure.COUNT; i++) {
                int y = Figure.Y[i];
                if (wild > 0.3 && s.rnd(y / 2 * 7 + frame * 57, 224) > 0.9) {
                    continue;
                }
                int argb = Figure.COLOR[i] >>> 24 == 0xFF ? Figure.COLOR[i] : KillModels.CLOTH[Figure.COLOR[i] & 7];
                argb = Colors.mix(argb, y % 2 == 0 ? c[0] : c[4], y % 2 == 0 ? 0.4 : 0.12);
                argb = Math.abs(y - scan) < 2 ? Colors.mix(argb, Colors.WHITE, 0.55) : argb;
                Figure.cell(s.solid, body, i, shift[y], argb);
            }
        }
        int[] light = {0xFFFF1E46, 0xFF1EFF5A, 0xFF2A54FF};
        for (int k = 0; k < 3; k++) {
            double base = (k - 1) * (1.3 + 1.4 * wild) + (wild > 0.3 ? (s.rnd(frame * 3 + k, 225) - 0.5) * 5 * wild : 0);
            Place ghost = body.with(Place.at(base, 0, (k - 1) * 0.3, 0, 0, 0, 1));
            for (int y = 0; y < 32; y++) {
                double half = y >= 12 && y < 24 ? 8 : 4;
                double strength = (hidden ? 0.85 : 0.62) * (y % 2 == 0 ? 0.7 : 1);
                strip(s.glow, ghost, shift[y] * (1 + 0.35 * (k - 1)), y + 0.12, half + 3 * cut, 0.76 + cut * 1.5, 0,
                        Colors.fade(light[k], strength));
            }
        }
        if (cut > 0) {
            Place line = Place.at(0, mid, 0, facing, 0, 0, 1);
            strip(s.glow, line, 0, -0.02, 1.7 * cut * thin, 0.04, 0.02, 0xFFFFFFFF);
            strip(s.glow, line, 0, -0.05, 1.9 * cut * thin, 0.1, 0.02, 0x9060A0FF);
            s.light(Sprite.GLOW, 0, mid, 0, 1.1 * cut * thin, 0, 0xA0C8E0FF);
        }
        broken(s, t, frame, facing, wild, 1 - cut);
    }

    /** Torn pieces around the body: cubes without a texture, bars of noise and lines that sweep through. */
    private static void broken(Scene s, double t, int frame, double facing, double wild, double left) {
        for (int i = 0; i < 9; i++) {
            int step = (int) (t * (5 + i % 4) + i * 0.37);
            double show = s.rnd(i * 19 + step * 71, 230);
            if (show < 0.5 - 0.35 * wild || left <= 0) {
                continue;
            }
            double a = Math.TAU * s.rnd(i * 19 + step * 71, 231);
            double r = 0.45 + 0.75 * s.rnd(i * 19 + step * 71, 232);
            double y = 0.15 + s.height * 1.05 * s.rnd(i * 19 + step * 71, 233);
            double size = (0.035 + 0.05 * s.rnd(i * 19 + step * 71, 234)) * left;
            KillModels.MISSING.draw(s.solid, Place.at(Math.sin(a) * r, y, Math.cos(a) * r, facing, 0, 0, size)
                    .stretched(i % 3 == 0 ? 2 : 1, 1, 1));
        }
        Place screen = Place.at(0, 0, 0, facing, 0, 0, 1);
        for (int i = 0; i < 6; i++) {
            double y = s.height * 1.15 * s.rnd(i + frame * 37, 235);
            double w = 0.25 + 0.75 * s.rnd(i + frame * 37, 236);
            double x = (s.rnd(i + frame * 37, 237) - 0.5) * 1.1;
            if (s.rnd(i + frame * 37, 238) < 0.35 + 0.65 * wild) {
                int argb = i % 3 == 0 ? 0xFF2AF0FF : i % 3 == 1 ? 0xFFFF2AC8 : 0xFFFFFFFF;
                strip(s.glow, screen, x, y, w * left, 0.028, 0.28, Colors.fade(argb, 0.7));
            }
        }
        for (int i = 0; i < 70; i++) {
            // Two patches of snow, like a channel without a station.
            int patch = i / 35;
            double px = (s.rnd(patch + frame / 2 * 11, 239) - 0.5) * 1.2 + i % 7 * 0.07;
            double py = 0.2 + s.height * 0.8 * s.rnd(patch + frame / 2 * 11, 240) + i % 35 / 7 * 0.07;
            double grey = s.rnd(i + frame * 97, 241);
            if (left > 0.5 && wild > 0.25 && grey > 0.35) {
                strip(s.glow, screen, px, py, 0.03, 0.06, 0.3, Colors.fade(0xFFFFFFFF, grey * 0.8));
            }
        }
        for (int i = 0; i < 26; i++) {
            double a = Math.TAU * s.rnd(i, 242);
            double r = 0.3 + 1.1 * s.rnd(i, 243);
            double lit = s.rnd(i + frame * 13, 244) > 0.55 ? 0.5 * left : 0;
            tile(s, Math.round(Math.cos(a) * r / 0.2) * 0.2, 0.016 + i * 0.0002, Math.round(Math.sin(a) * r / 0.2) * 0.2,
                    0.09, 0,
                    Colors.fade(i % 3 == 0 ? 0xFFFF2A5A : i % 3 == 1 ? 0xFF2AFF7A : 0xFF3A6AFF, lit));
        }
    }

    /** A dot in the middle of the dark screen and a few dead pixels. */
    private static void glitchEnd(Scene s, double t) {
        double own = t - CUT - 0.34;
        double mid = s.height * 0.55;
        double dot = 0.05 * (1 - ease(own, 0, 0.12));
        s.box(0, mid, 0, dot, dot, dot, 0, 0, 0, 0xFFFFFFFF, s.glow);
    }

    /** A level strip facing the front of a place, x and y being the middle of its lower edge. */
    private static void strip(Brush b, Place at, double x, double y, double half, double tall, double z, int argb) {
        for (int c = 0; c < 4; c++) {
            double px = c == 1 || c == 2 ? x + half : x - half;
            double py = c >= 2 ? y + tall : y;
            b.point(b.plain, at.x(px, py, z), at.y(px, py, z), at.z(px, py, z), 0.5, 0.5, argb);
        }
    }
}
