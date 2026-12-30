package com.vinixy.vista.core;

import com.vinixy.vista.core.PixelModel.Place;

/** Jump marks made of matter: the floor itself, blossom, fire and ice. */
final class JumpForces {
    private static final double GOLDEN = 2.399963;

    /** Petals row by row from the base to the tip: how far each half begins and ends from the middle, in cells. */
    private static final double[][] PETAL = {{0, 0.7}, {0, 1.6}, {0, 2.5}, {0, 3.2}, {0, 3.7}, {0, 3.8}, {0, 3.4},
        {0.7, 2.7}, {1.4, 2.1}};
    private static final double[][] SMALL_PETAL = {{0, 0.7}, {0, 1.5}, {0, 2}, {0, 1.8}, {0.4, 1.3}};
    private static final int[] BLOSSOM = {0xFFA83E72, 0xFFD5648F, 0xFFEE87AD, 0xFFFBA6C3, 0xFFFFC6D8, 0xFFFFE4EC};
    private static final int[] FIRE = {0xFF5C1410, 0xFFB42C10, 0xFFEE6412, 0xFFFFA224, 0xFFFFDC5A, 0xFFFFFAD0};
    private static final int[] ICE = {0xFF3E6CB0, 0xFF6EA0DC, 0xFFA2CDF0, 0xFFD2ECFB, 0xFFFFFFFF};

    private JumpForces() {
    }

    // ---- the floor

    /** The floor breaks into plates that heave outwards one row after the other and settle again. */
    static void shockwave(Scene s, double t) {
        int[] c = Pix.ramp(Colors.mix(s.color, 0xFF8E8A92, 0.4) & 0xFFFFFF, 6);
        double turn = s.rnd(0, 350) * Math.TAU;
        for (int ring = 0; ring < 5; ring++) {
            int count = 7 + ring * 3;
            double in = 0.1 + ring * 0.245;
            for (int i = 0; i < count; i++) {
                int id = ring * 30 + i;
                double own = (t - 0.055 * ring - 0.025 * s.rnd(id, 351)) / 0.42;
                if (own <= 0 || own >= 1) {
                    continue;
                }
                double heave = Math.sin(Math.PI * Math.pow(own, 0.55));
                double gap = 0.045 + 0.25 * Scene.ease(own, 0.72, 0.28);
                double a = turn * (ring % 2 == 0 ? 1 : -1) + Math.TAU * (i + gap) / count;
                double b = a + Math.TAU * (1 - gap * 2) / count;
                double tall = heave * s.rnd(id, 352, 0.14, 0.26) * (1.15 - 0.12 * ring);
                double push = 0.05 * heave;
                double shrink = 0.11 * Scene.ease(own, 0.72, 0.28);
                plate(s.solid, in + push + shrink, in + 0.225 + push - shrink, a, b, tall * 0.35, tall, own > 0.9 ? 0 : 0.012,
                        c[3 + (s.rnd(id, 353) > 0.6 ? 1 : 0)], c[5], c[1], c[2]);
            }
        }
        double left = 1 - Scene.ease(t, 0.5, 0.45);
        for (int i = 0; i < 7; i++) {
            // Light shows through the gaps while the plates are up; the cracks close last.
            double angle = Math.TAU * (i + 0.6 * s.rnd(i, 354)) / 7;
            double x = 0;
            double z = 0;
            for (int part = 0; part < 4; part++) {
                double grown = Scene.out(t, part * 0.05, 0.09);
                double way = angle + (s.rnd(i * 5 + part, 355) - 0.5) * 1.2;
                double nx = x + Math.cos(way) * 0.29 * grown;
                double nz = z + Math.sin(way) * 0.29 * grown;
                double wide = 0.055 * left;
                JumpFloor.line(s.solid, x, z, wide * (1 - part * 0.24), nx, nz, wide * (0.76 - part * 0.24), 0.016,
                        c[0]);
                JumpFloor.line(s.glow, x, z, wide * (2.4 - part * 0.5), nx, nz, wide * (1.9 - part * 0.5), 0.02,
                        Colors.fade(s.color, 0.9 * (1 - Scene.ease(t, 0.15, 0.5))));
                x = nx;
                z = nz;
            }
        }
        double front = Scene.out(t, 0, 0.62);
        JumpFloor.curtain(s.glow, 0.25 + 1.2 * front, 0.3 * (1 - front), 0.12, Colors.fade(s.color, 0.6 * (1 - front)));
        for (int i = 0; i < 12; i++) {
            double angle = Math.TAU * (i + 0.7 * s.rnd(i, 356)) / 12;
            double own = Math.clamp((t - 0.05) / s.rnd(i, 357, 0.55, 0.8), 0, 1);
            double far = 0.45 + 1.0 * Scene.out(own, 0, 1) * s.rnd(i, 358, 0.8, 1.05);
            double size = 0.15 * s.rnd(i, 359, 0.6, 1) * Math.sin(Math.PI * Math.pow(own, 0.4));
            s.cube(Math.cos(angle) * far, size / 2 + 0.16 * own, Math.sin(angle) * far, size, angle + own, own,
                    Colors.mix(c[4], 0xFFD8D4CC, 0.55));
        }
        s.burst(t, 11, 0, 0.05, 0, 1.6, 3.8, 0.075, 0.85, s.solid, c[1], c[3], c[5]);
    }

    /** A piece of a ring with a slanted top: low at the middle, high at the outside, with a lit outer edge. */
    private static void plate(Brush b, double in, double out, double a, double e, double low, double high, double foot,
            int top, int edge, int front, int side) {
        double lip = out - 0.045;
        double mid = Scene.lerp(low, high, (lip - in) / (out - in));
        double[] x = {Math.cos(a), Math.cos(e)};
        double[] z = {Math.sin(a), Math.sin(e)};
        JumpFloor.quad(b, x[0] * in, low, z[0] * in, x[1] * in, low, z[1] * in, x[1] * lip, mid, z[1] * lip, x[0] * lip, mid,
                z[0] * lip, top);
        JumpFloor.quad(b, x[0] * lip, mid, z[0] * lip, x[1] * lip, mid, z[1] * lip, x[1] * out, high, z[1] * out, x[0] * out,
                high, z[0] * out, edge);
        JumpFloor.quad(b, x[0] * out, high, z[0] * out, x[1] * out, high, z[1] * out, x[1] * out, foot, z[1] * out,
                x[0] * out, foot, z[0] * out, front);
        JumpFloor.quad(b, x[0] * in, low, z[0] * in, x[1] * in, low, z[1] * in, x[1] * in, foot, z[1] * in, x[0] * in, foot,
                z[0] * in, front);
        for (int k = 0; k < 2; k++) {
            JumpFloor.quad(b, x[k] * in, low, z[k] * in, x[k] * out, high, z[k] * out, x[k] * out, foot, z[k] * out,
                    x[k] * in, foot, z[k] * in, side);
        }
    }

    // ---- blossom

    /** A large blossom opens on the floor. Then a gust takes its petals and carries them around and up. */
    static void petals(Scene s, double t) {
        double turn = s.rnd(0, 360) * Math.TAU;
        double open = Scene.pop(t, 0, 0.26);
        for (int i = 0; i < 10; i++) {
            boolean inner = i >= 5;
            double own = t - (inner ? 0.3 : 0.37) - 0.022 * (i % 5);
            double life = s.rnd(i, 361, 0.5, 0.58);
            if (own > life) {
                continue;
            }
            double loose = Math.max(0, own);
            double angle = turn + (i % 5 + (inner ? 0.5 : 0)) * Math.TAU / 5 + 2.3 * Scene.out(loose, 0, 0.8);
            double far = 0.05 + 0.85 * Scene.out(loose, 0, 0.75) * (inner ? 0.8 : 1);
            double high = 0.03 + (inner ? 0.02 : 0) + 1.5 * loose * (1.25 - loose) * s.rnd(i, 362, 0.65, 1);
            // The hinge is at the heart: upright like a bud first, almost flat when it is open.
            double hinge = Scene.lerp(0.25, inner ? 1.12 : 1.42, open) + loose * s.rnd(i, 363, 3, 5);
            double size = (inner ? 0.06 : 0.088) * Math.min(1.05, 0.35 + 0.65 * open)
                    * (1 - Scene.ease(loose, life * 0.5, life * 0.5));
            petal(s.solid, PETAL, Place.at(Math.cos(angle) * far, high, Math.sin(angle) * far, Math.PI / 2 - angle, hinge,
                    loose * 2.2 * (i % 2 == 0 ? 1 : -1), size), 0.024, inner ? 1 : 0);
        }
        double heart = Scene.pop(t, 0.02, 0.2) * (1 - Scene.ease(t, 0.34, 0.16));
        for (int i = 0; i < 6; i++) {
            double angle = turn + i * Math.TAU / 6;
            double far = i == 0 ? 0 : 0.085 * heart;
            s.box(Math.cos(angle) * far, 0.09 * heart + (i == 0 ? 0.03 : 0), Math.sin(angle) * far, 0.075 * heart, 0.09 * heart,
                    0.075 * heart, angle, 0, 0, i % 2 == 0 ? 0xFFFFD35E : 0xFFE89A2C, s.solid);
        }
        for (int i = 0; i < 16; i++) {
            // Small ones that the gust brings along.
            double own = t - 0.06 - 0.24 * s.rnd(i, 364);
            double life = s.rnd(i, 365, 0.55, 0.7);
            if (own < 0 || own > life) {
                continue;
            }
            double out = Scene.out(own, 0, 0.7);
            double angle = turn + i * GOLDEN + 2.6 * out;
            double far = 0.45 + s.rnd(i, 366, 0.25, 0.85) * out;
            double high = 0.04 + s.rnd(i, 367, 0.8, 2.6) * own * Math.max(0, 1 - own / life * 0.85);
            double size = s.rnd(i, 368, 0.034, 0.05) * Math.min(1, own * 9) * (1 - Scene.ease(own, life * 0.6, life * 0.4));
            petal(s.solid, SMALL_PETAL, Place.at(Math.cos(angle) * far, high, Math.sin(angle) * far, -angle,
                    1.2 + own * s.rnd(i, 369, 3, 7), i + own * 3, size), 0.05, i % 3 == 0 ? 1 : 0);
        }
    }

    /** One side is lighter than the other, and the petal is bent upwards along its length. */
    private static void petal(Brush b, double[][] rows, Place at, double bend, int pale) {
        if (Math.abs(at.x(1, 0, 0) - at.x(0, 0, 0)) + Math.abs(at.y(1, 0, 0) - at.y(0, 0, 0))
                + Math.abs(at.z(1, 0, 0) - at.z(0, 0, 0)) < 1e-3) {
            return;
        }
        for (int j = 0; j < rows.length; j++) {
            double z0 = -bend * j * j;
            double z1 = -bend * (j + 1) * (j + 1);
            int tone = Math.min(4, j * 5 / rows.length);
            for (int side = -1; side <= 1; side += 2) {
                double from = rows[j][0] * side;
                double to = rows[j][1] * side;
                // The outer edge comes up a little, like a shallow bowl.
                double rise = 0.35 * rows[j][1];
                int argb = BLOSSOM[Math.min(5, tone + pale + (side > 0 ? 1 : 0))];
                JumpFloor.quad(b, at.x(from, j, z0), at.y(from, j, z0), at.z(from, j, z0), at.x(from, j + 1, z1),
                        at.y(from, j + 1, z1), at.z(from, j + 1, z1), at.x(to, j + 1, z1 - rise), at.y(to, j + 1, z1 - rise),
                        at.z(to, j + 1, z1 - rise), at.x(to, j, z0 - rise), at.y(to, j, z0 - rise), at.z(to, j, z0 - rise),
                        argb);
            }
        }
    }

    // ---- fire

    /** A wall of fire runs outwards in a circle, tears into tongues and leaves a burnt ring that glows out. */
    static void flames(Scene s, double t) {
        double r = Scene.lerp(0.3, 1.1, Scene.out(t, 0, 0.55));
        double high = Scene.pop(t, 0, 0.16) * (1 - Scene.ease(t, 0.3, 0.52));
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.014, 0, 1.9, 0, Colors.fade(FIRE[2], 0.65 * (1 - Scene.ease(t, 0.15, 0.6))));
        burnt(s, t, r);
        wall(s, t, r * 0.7, 0.55 * high * (1 - Scene.ease(t, 0.2, 0.3)), 36, 6, 370);
        wall(s, t, r, 0.95 * high, 80, 11, 380);
        for (int i = 0; i < 14; i++) {
            double angle = i * GOLDEN;
            double own = (t - s.rnd(i, 390, 0.04, 0.4)) / s.rnd(i, 391, 0.4, 0.58);
            if (own <= 0 || own >= 1) {
                continue;
            }
            double far = r * s.rnd(i, 392, 0.8, 1.1) + 0.05 * Math.sin(t * 11 + i);
            HitEffects.hot(s, Math.cos(angle) * far, 0.2 + s.rnd(i, 393, 0.6, 1.2) * Scene.out(own, 0, 1.3),
                    Math.sin(angle) * far, 0.055 * (1 - own * own), 0.8, 0.6, FIRE[4 - (int) (own * 3)]);
        }
    }

    /** Pixels of fire on a drum around the middle. The tongues touch at their feet, so it stays one wall until it dies. */
    private static void wall(Scene s, double t, double r, double high, int columns, int tongues, int salt) {
        double pixel = JumpFloor.PIXEL;
        if (high < pixel * 2.5) {
            return;
        }
        double[] middle = new double[tongues];
        double[] tall = new double[tongues];
        double[] wide = new double[tongues];
        double[] sway = new double[tongues];
        for (int i = 0; i < tongues; i++) {
            middle[i] = (i + 0.5 * s.rnd(i, salt)) / tongues;
            // Each one flares up and ducks in its own beat.
            tall[i] = high * (0.72 + 0.28 * Math.sin(t * s.rnd(i, salt + 1, 13, 21) + i * 2.4)) * s.rnd(i, salt + 2, 0.55, 1.2);
            wide[i] = s.rnd(i, salt + 3, 0.6, 0.85) / tongues * Math.min(1, high * 1.35);
            // All of them are blown the same way, so the fire seems to run around.
            sway[i] = (0.55 + 0.25 * Math.sin(t * 9 + i * 1.7)) / tongues;
        }
        int rows = (int) Math.ceil(high * 1.2 / pixel);
        for (int k = 0; k < columns; k++) {
            double at = (k + 0.5) / columns;
            int start = 0;
            int last = -1;
            for (int j = 0; j <= rows; j++) {
                double y = (j + 0.5) * pixel;
                double heat = 0;
                for (int i = 0; i < tongues && j < rows; i++) {
                    double u = y / tall[i];
                    if (u < 1) {
                        double off = at - middle[i] - sway[i] * u * u;
                        off = Math.abs(off - Math.rint(off)) / (wide[i] * (1 - Math.sqrt(u * Math.sqrt(u))));
                        heat = Math.max(heat, (1 - off) * (1.15 - 0.75 * u));
                    }
                }
                int tone = heat <= 0 ? -1 : heat < 0.13 ? 1 : heat < 0.32 ? 2 : heat < 0.52 ? 3 : heat < 0.8 ? 4 : 5;
                if (tone != last) {
                    if (last >= 0) {
                        flame(s, r, k, columns, start * pixel, j * pixel, last);
                    }
                    start = j;
                    last = tone;
                }
            }
        }
    }

    private static void flame(Scene s, double r, int k, int columns, double y0, double y1, int tone) {
        double a = Math.TAU * k / columns;
        double b = Math.TAU * (k + 1) / columns;
        // The wall leans outwards the way it runs.
        double r0 = r + 0.22 * y0;
        double r1 = r + 0.22 * y1;
        double ca = Math.cos(a);
        double sa = Math.sin(a);
        double cb = Math.cos(b);
        double sb = Math.sin(b);
        JumpFloor.quad(s.solid, ca * r0, y0 + 0.015, sa * r0, ca * r1, y1 + 0.015, sa * r1, cb * r1, y1 + 0.015, sb * r1,
                cb * r0, y0 + 0.015, sb * r0, FIRE[tone]);
        if (tone == 5) {
            JumpFloor.quad(s.glow, ca * r0 * 1.01, y0 + 0.015, sa * r0 * 1.01, ca * r1 * 1.01, y1 + 0.015, sa * r1 * 1.01,
                    cb * r1 * 1.01, y1 + 0.015, sb * r1 * 1.01, cb * r0 * 1.01, y0 + 0.015, sb * r0 * 1.01,
                    Colors.fade(FIRE[3], 0.4));
        }
    }

    private static void burnt(Scene s, double t, double r) {
        double cold = Scene.ease(t, 0.3, 0.6);
        double gone = Scene.ease(t, 0.62, 0.38);
        if (gone >= 1) {
            return;
        }
        int shift = (int) (s.rnd(0, 394) * 1000);
        JumpFloor g = new JumpFloor();
        g.fill(1.2, (x, z) -> {
            double far = Math.sqrt(x * x + z * z);
            double in = 0.2 + 0.68 * (r - 0.3) / 0.8;
            if (far > r + 0.16 || far < in - 0.25) {
                return -1;
            }
            double edge = 0.5 * (Noise.flat(x * 5 + 40, z * 5 + 40, shift) - 0.5);
            if (far > r + 0.08 + edge * 0.3 || far < in + edge) {
                return -1;
            }
            int cell = (int) Math.floor(x / JumpFloor.PIXEL) * 97 + (int) Math.floor(z / JumpFloor.PIXEL);
            double grain = Noise.at(cell, 395 + shift);
            // Embers go out one by one, then the ash falls apart.
            double glow = Noise.flat(x * 7 + 90, z * 7 + 90, shift + 1) + 0.25 * grain - 0.7 * cold;
            return grain < gone ? -1 : glow > 0.72 ? 3 : glow > 0.55 ? 2 : glow > 0.42 ? 1 : 0;
        });
        g.draw(s, 0.014, 0, 0, 0b1100, 0xFF241418, 0xFF5C1A14, FIRE[1], FIRE[3]);
    }

    // ---- ice

    /** Frost shoots out into a crystal with six arms, which then bursts into its pieces. */
    static void snow(Scene s, double t) {
        double turn = s.rnd(0, 400) * Math.PI / 3;
        double burst = Math.max(0, t - 0.52);
        double size = 1 - Scene.ease(burst, 0.02, 0.36);
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.014, 0, 1.7, 0, Colors.fade(ICE[1], 0.5 * (1 - Scene.ease(t, 0.1, 0.7))));
        frost(s, t, turn);
        double flash = Math.exp(-Math.abs(t - 0.52) * 14);
        int lit = Colors.mix(ICE[3], ICE[4], 0.4 + flash);
        int shade = Colors.mix(ICE[1], ICE[3], flash);
        for (int arm = 0; arm < 6 && size > 0; arm++) {
            double a = turn + arm * Math.PI / 3;
            double slide = 0.2 * Scene.out(burst, 0, 0.35);
            blade(s, t, 0.3 + 0.7 * size, a, slide, 0, 0.5, 0, 0.17 * size, 0.12 * size, 0.02, lit, shade);
            blade(s, t, 0.3 + 0.7 * size, a, slide * 1.7, 0.5, 1.22, 0, 0.12 * size, 0, 0.1, lit, shade);
            for (int side = -1; side <= 1; side += 2) {
                blade(s, t, 0.3 + 0.7 * size, a, slide * 1.2, 0.3, 0.3, side, 0.1 * size, 0, 0.1, lit, shade);
                blade(s, t, 0.3 + 0.7 * size, a, slide * 1.5, 0.56, 0.36, side, 0.1 * size, 0, 0.15, lit, shade);
                blade(s, t, 0.3 + 0.7 * size, a, slide * 1.9, 0.84, 0.2, side, 0.08 * size, 0, 0.21, lit, shade);
            }
        }
        for (int i = 0; i < 12; i++) {
            // Powder that is pushed away when the feet leave the floor.
            double angle = i * GOLDEN + turn;
            double own = Math.clamp(t / s.rnd(i, 401, 0.45, 0.62), 0, 1);
            double far = 0.2 + 0.95 * Scene.out(own, 0, 1) * s.rnd(i, 402, 0.65, 1.1);
            double puff = 0.16 * s.rnd(i, 403, 0.6, 1) * Math.sin(Math.PI * Math.pow(own, 0.4));
            s.cube(Math.cos(angle) * far, puff / 2 + 0.2 * own * (1 - own) * 4 * s.rnd(i, 404), Math.sin(angle) * far, puff,
                    angle + own, own, i % 3 == 0 ? ICE[3] : ICE[4]);
        }
        for (int i = 0; i < 7; i++) {
            // Splinters fly up when it bursts, and glint.
            double angle = turn + (i + s.rnd(i, 405)) * Math.TAU / 7;
            double own = burst / s.rnd(i, 406, 0.36, 0.48);
            if (own <= 0 || own >= 1) {
                continue;
            }
            double far = s.rnd(i, 407, 0.35, 0.9) + 0.35 * Scene.out(own, 0, 1);
            Motes.FLAKE.draw(s.solid, Math.cos(angle) * far, 0.08 + 2.6 * own * (1.05 - own) * s.rnd(i, 408, 0.6, 1),
                    Math.sin(angle) * far, 0.034 * Scene.pop(own, 0, 0.2) * (1 - Scene.ease(own, 0.6, 0.4)), i + own * 3,
                    0.5 * Math.sin(own * 6 + i), own * 3, Motes.ICE);
        }
    }

    /**
     * One crystal of the flake. For an arm, side is 0 and it runs from one distance to another; a branch starts at from and
     * is as long as to says, slanted to its side.
     */
    private static void blade(Scene s, double t, double left, double angle, double slide, double from, double to, int side, double wide0,
            double wide1, double start, int lit, int shade) {
        double grown = Scene.pop(t, start, side == 0 ? 0.16 : 0.18);
        if (grown <= 0) {
            return;
        }
        double way = angle + side * Math.PI / 3;
        double x0 = Math.cos(angle) * (from + slide) + Math.cos(way) * slide * Math.abs(side);
        double z0 = Math.sin(angle) * (from + slide) + Math.sin(way) * slide * Math.abs(side);
        double length = (side == 0 ? to - from : to) * grown * left;
        JumpFloor.ridge(s.solid, x0, z0, wide0 * Math.min(1, grown), x0 + Math.cos(way) * length, z0 + Math.sin(way) * length,
                wide1, 0.55, lit, shade);
    }

    /** Rime on the floor between the arms, thicker near them. */
    private static void frost(Scene s, double t, double turn) {
        double front = 1.3 * Scene.out(t, 0.04, 0.4);
        double gone = Scene.ease(t, 0.46, 0.3);
        if (gone >= 1) {
            return;
        }
        JumpFloor g = new JumpFloor();
        g.fill(1.25, (x, z) -> {
            double far = Math.sqrt(x * x + z * z);
            double a = Math.atan2(z, x) - turn;
            double off = Math.abs(a - Math.rint(a / (Math.PI / 3)) * Math.PI / 3);
            int cell = (int) Math.floor(x / JumpFloor.PIXEL) * 97 + (int) Math.floor(z / JumpFloor.PIXEL);
            double grain = Noise.at(cell, 409);
            double reach = 1.08 - 0.66 * off / (Math.PI / 6);
            if (far > front || far > (reach + 0.1 * (grain - 0.5)) * (1 - gone)) {
                return -1;
            }
            return far > reach - 0.1 ? 1 : 0;
        });
        g.draw(s, 0.012, 0, 0, 0, 0xFF31507E, ICE[1]);
    }
}
