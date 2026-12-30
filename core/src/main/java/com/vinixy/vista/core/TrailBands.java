package com.vinixy.vista.core;

import com.vinixy.vista.core.TrailPath.Point;

/** Trails that are one unbroken body: a braid of light, a line of fire, a wake in the snow and a rainbow. */
final class TrailBands {
    private static final int[] FIRE = {0xFF6A1610, 0xFFBE300E, 0xFFF06A12, 0xFFFFA824, 0xFFFFDE5E, 0xFFFFFAD0};
    private static final int[] WAKE = {0xFF6FA2D6, 0xFF8FBDE6, 0xFFC4E2F5, 0xFFFFFFFF};
    private static final int[] BOW = {0xFFF2445A, 0xFFFF8A34, 0xFFFFD23E, 0xFF5FD65A, 0xFF3FB8F5, 0xFF4C6CF0, 0xFFA457EE};
    /** How thin the trail is where each colour of the rainbow ends, so that its end is frayed. */
    private static final double[] FRAY = {0.2, 0.04, 0.28, 0, 0.16, 0.06, 0.24};

    private TrailBands() {
    }

    /** Rounds the front off, so the trail comes out of the player's back instead of starting with a cut. */
    static double nose(Point p, double over) {
        double t = Math.clamp(p.ahead() / over, 0, 1);
        return Math.sqrt(t * (2 - t));
    }

    static void dot(Brush solid, Brush glow, double x, double y, double z, double size, int argb) {
        solid.billboard(solid.plain, x, y, z, size, 0, argb);
        glow.billboard(Atlas.Sprite.GLOW, x, y, z, size * 4, 0, Colors.fade(argb, 0.3));
    }

    /** Goes through the tones of a palette from its end to its start as amount falls from 1 to 0. */
    static int blend(int[] c, double amount) {
        double at = Math.clamp(amount, 0, 1) * (c.length - 1);
        int i = Math.min(c.length - 2, (int) at);
        return Colors.mix(c[i], c[i + 1], at - i);
    }

    /** Three cords of light wound around each other. They come loose behind the player and run together into one point. */
    static void braid(TrailPath path, double seconds, int color, Brush solid, Brush glow) {
        int[] r = Pix.ramp(color & 0xFFFFFF, 6);
        int[] tones = {r[0], r[1], color, Colors.mix(color, Colors.WHITE, 0.4), Colors.WHITE};
        int[] low = {r[0], r[0], r[1], r[2], color};
        Point[] way = path.points;
        double[][] last = new double[3][];
        double[][] next = new double[3][];
        for (int i = 0; i < way.length; i++) {
            Point p = way[i];
            double nose = nose(p, 0.9);
            double wide = Math.sqrt(p.wide());
            double r3 = 0.3 * wide * (0.25 + 0.75 * nose);
            double high = 0.4 + 0.55 * p.wide();
            double thick = 0.052 * p.wide() * (0.35 + 0.65 * nose);
            for (int k = 0; k < 3; k++) {
                double turn = p.number() * 0.62 + k * Math.TAU / 3 - seconds * 2.4;
                double side = Math.cos(turn) * r3;
                next[k] = new double[] {side, high + Math.sin(turn) * r3 * 0.9, thick};
            }
            if (i > 0) {
                Point o = way[i - 1];
                for (int k = 0; k < 3; k++) {
                    cord(solid, o, last[k], p, next[k], k == 0 ? 0.12 : 0, tones, low);
                }
                double wa = 0.3 * o.wide();
                double wb = 0.3 * p.wide() * nose;
                double ya = 0.4 + 0.55 * o.wide();
                int ca = Colors.fade(color, 0.42 * o.wide());
                int cb = Colors.fade(color, 0.42 * p.wide());
                // The light between the cords is strongest in the middle, so it needs two halves each way.
                for (int side = -1; side <= 1; side += 2) {
                    veil(glow, o, 0, ya, wa * side, ya, ca, p, 0, high, wb * side, high, cb);
                    veil(glow, o, 0, ya, 0, ya + wa * side, ca, p, 0, high, 0, high + wb * side, cb);
                }
            }
            double[][] swap = last;
            last = next;
            next = swap;
        }
    }

    /** Fades out from the first edge to the second. */
    private static void veil(Brush b, Point p, double a0, double y0, double a1, double y1, int pc, Point q, double b0,
            double z0, double b1, double z1, int qc) {
        b.point(b.plain, p.x() + p.ax() * a0, p.y() + y0, p.z() + p.az() * a0, 0.5, 0.5, pc);
        b.point(b.plain, p.x() + p.ax() * a1, p.y() + y1, p.z() + p.az() * a1, 0.5, 0.5, pc & 0xFFFFFF);
        b.point(b.plain, q.x() + q.ax() * b1, q.y() + z1, q.z() + q.az() * b1, 0.5, 0.5, qc & 0xFFFFFF);
        b.point(b.plain, q.x() + q.ax() * b0, q.y() + z0, q.z() + q.az() * b0, 0.5, 0.5, qc);
    }

    /** A piece of a cord with four sides: bright above and dark below. a and b hold side, height and thickness. */
    private static void cord(Brush brush, Point p, double[] a, Point q, double[] b, double lift, int[] tones, int[] low) {
        for (int side = 0; side < 4; side++) {
            double x0 = side == 0 ? -1 : side == 2 ? 1 : 0;
            double y0 = side == 1 ? 1 : side == 3 ? -1 : 0;
            double x1 = side == 3 ? -1 : side == 1 ? 1 : 0;
            double y1 = side == 0 ? 1 : side == 2 ? -1 : 0;
            int[] c = side < 2 ? tones : low;
            double shade = side == 1 ? -0.1 : 0;
            TrailPath.strip(brush, p, a[0] + x0 * a[2], a[1] + y0 * a[2], a[0] + x1 * a[2], a[1] + y1 * a[2],
                    blend(c, p.wide() + lift + shade), q, b[0] + x0 * b[2], b[1] + y0 * b[2], b[0] + x1 * b[2],
                    b[1] + y1 * b[2], blend(c, q.wide() + lift + shade));
        }
    }

    /** A burning line. Two sheets of pixels lean apart like an open book, and their tongues are blown to the back. */
    static void fire(TrailPath path, double seconds, Brush solid, Brush glow) {
        Point[] way = path.points;
        for (int i = 1; i < way.length; i++) {
            Point o = way[i - 1];
            Point p = way[i];
            double number = (o.number() + p.number()) / 2;
            double wide = (o.wide() + p.wide()) / 2;
            double high = 1.25 * Math.pow(wide, 0.85) * (0.2 + 0.8 * nose(p, 0.8));
            if (o.ahead() - p.ahead() < 1e-4) {
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                sheet(solid, o, p, number, high, side, seconds);
            }
            for (int side = -1; side <= 1; side += 2) {
                veil(glow, o, 0, 0.03, side * 0.6 * o.wide(), 0.03, Colors.fade(FIRE[2], 0.55 * o.wide()), p, 0, 0.03,
                        side * 0.6 * p.wide(), 0.03, Colors.fade(FIRE[2], 0.55 * p.wide()));
            }
            if (path.holds(i, 1)) {
                ember(p, seconds, solid, glow);
            }
        }
    }

    /** One column of a sheet. Its tones come from the tongues near this place on the way. */
    private static void sheet(Brush b, Point o, Point p, double number, double high, int side, double seconds) {
        double pixel = 0.075;
        int rows = (int) Math.ceil(high * 1.15 / pixel);
        int start = 0;
        int last = -1;
        int near = (int) Math.floor(number / 1.7);
        int salt = side > 0 ? 630 : 640;
        double[] beat = new double[5];
        double[] tall = new double[5];
        double[] foot = new double[5];
        for (int k = 0; k < 5; k++) {
            int i = near - 1 + k;
            beat[k] = Math.sin(seconds * (11 + 7 * Noise.at(i, salt)) + i * 2.4 + side);
            tall[k] = high * (0.55 + 0.6 * Noise.at(i, salt + 1)) * (0.82 + 0.18 * beat[k]);
            foot[k] = (i + 0.5 * Noise.at(i, salt + 2)) * 1.7;
        }
        for (int j = 0; j <= rows; j++) {
            double y = (j + 0.5) * pixel;
            double heat = 0;
            for (int k = 0; k < 5 && j < rows; k++) {
                double u = y / tall[k];
                if (u >= 1) {
                    continue;
                }
                double off = Math.abs(number - foot[k] + (1.5 + 0.5 * beat[k]) * u * u) / (1.2 * (1 - u * (1.2 - 0.2 * u)));
                heat = Math.max(heat, (1 - off) * (1.15 - 0.75 * u));
            }
            int tone = heat <= 0 ? -1 : heat < 0.12 ? 1 : heat < 0.32 ? 2 : heat < 0.54 ? 3 : heat < 0.82 ? 4 : 5;
            if (tone != last) {
                if (last >= 0) {
                    double y0 = start * pixel + 0.015;
                    double y1 = j * pixel + 0.015;
                    double a0 = side * (0.05 + 0.42 * y0);
                    double a1 = side * (0.05 + 0.42 * y1);
                    TrailPath.strip(b, o, a0, y0, a1, y1, FIRE[last], p, a0, y0, a1, y1, FIRE[last]);
                }
                start = j;
                last = tone;
            }
        }
    }

    private static void ember(Point p, double seconds, Brush solid, Brush glow) {
        int id = (int) Math.rint(p.number());
        double sway = 0.07 * Math.sin(seconds * 6 + id * 2.1);
        double side = (Noise.at(id, 650) - 0.5) * 0.7 + sway;
        double high = 0.25 + 0.5 * p.wide() + (0.4 + 0.8 * Noise.at(id, 651)) * p.age();
        dot(solid, glow, p.x() + p.ax() * side, p.y() + high, p.z() + p.az() * side,
                0.032 * Math.sqrt(p.wide()) * nose(p, 0.5), blend(FIRE, 0.25 + 0.7 * p.wide()));
    }

    /** The way through deep snow: a wave curls over on both sides, spreads and sinks, and leaves a white track. */
    static void snow(TrailPath path, double seconds, Brush solid) {
        Point[] way = path.points;
        double[][] last = new double[2][];
        double[][] next = new double[2][];
        for (int i = 0; i < way.length; i++) {
            Point p = way[i];
            double nose = nose(p, 0.9);
            for (int k = 0; k < 2; k++) {
                // Lumps in the wave stay where they were thrown up.
                double lump = 0.72 + 0.5 * Noise.smooth(p.number() * 0.8, 1 << 20, 660 + k);
                double high = 0.62 * Math.pow(p.wide(), 1.2) * lump * (0.15 + 0.85 * nose);
                double out = 0.08 + 0.24 * Scene.out(p.age(), 0, 1) + 0.05 * nose;
                next[k] = new double[] {out * Math.min(1, p.wide() * 3), high};
            }
            if (i > 0) {
                Point o = way[i - 1];
                for (int k = 0; k < 2; k++) {
                    wave(solid, o, last[k], p, next[k], k == 0 ? -1 : 1);
                }
                // The trodden track in the middle is grey next to the fresh snow at its sides.
                for (int side = -1; side <= 1; side += 2) {
                    double a = last[side < 0 ? 0 : 1][0] * side;
                    double b = next[side < 0 ? 0 : 1][0] * side;
                    double rough = 0.35 + 0.4 * Noise.at((int) Math.floor(p.number() * 2 - 1e-6), 664 + side);
                    TrailPath.strip(solid, o, 0, 0.014, a * rough, 0.014, 0xFFA9C8E2, p, 0, 0.014, b * rough, 0.014, 0xFFA9C8E2);
                    TrailPath.strip(solid, o, a * rough, 0.014, a, 0.014, 0xFFE9F5FC, p, b * rough, 0.014, b, 0.014, 0xFFE9F5FC);
                }
                if (path.holds(i, 1)) {
                    powder(p, seconds, solid);
                }
            }
            double[][] swap = last;
            last = next;
            next = swap;
        }
    }

    /** From the foot up to the crest and over it. a and b hold how far out the foot is and how high the crest. */
    private static void wave(Brush brush, Point o, double[] a, Point p, double[] b, int side) {
        double[] out = {0, 0.08, 0.26, 0.56};
        double[] up = {0, 0.55, 0.92, 1};
        for (int k = 0; k < 3; k++) {
            int argb = WAKE[k + 1];
            TrailPath.strip(brush, o, side * (a[0] + out[k] * a[1]), 0.012 + up[k] * a[1], side * (a[0] + out[k + 1] * a[1]),
                    0.012 + up[k + 1] * a[1], argb, p, side * (b[0] + out[k] * b[1]), 0.012 + up[k] * b[1],
                    side * (b[0] + out[k + 1] * b[1]), 0.012 + up[k + 1] * b[1], argb);
        }
        // The back of the wave.
        TrailPath.strip(brush, o, side * (a[0] + 0.56 * a[1]), 0.012 + a[1], side * (a[0] + 0.4 * a[1]), 0.012, WAKE[0], p,
                side * (b[0] + 0.56 * b[1]), 0.012 + b[1], side * (b[0] + 0.4 * b[1]), 0.012, WAKE[0]);
    }

    private static void powder(Point p, double seconds, Brush solid) {
        int id = (int) Math.rint(p.number());
        double size = Math.sqrt(p.wide()) * nose(p, 0.7);
        for (int k = 0; k < 4; k++) {
            int side = k % 2 == 0 ? 1 : -1;
            double own = p.age() * (0.8 + 0.5 * Noise.at(id, 670 + k));
            double far = side * (0.3 + 0.55 * Scene.out(own, 0, 1) * Noise.at(id, 674 + k));
            double high = 0.35 + 1.9 * own * (0.75 - own) * (0.5 + Noise.at(id, 678 + k));
            if (k == 0 && id % 3 == 0) {
                Motes.FLAKE.draw(solid, p.x() + p.ax() * far, p.y() + 0.3 + Math.max(0, high), p.z() + p.az() * far, 0.026 * size,
                        id + seconds * 1.6, 0.3 * Math.sin(seconds * 3 + id), seconds * 2 + id, Motes.ICE);
            } else {
                solid.billboard(solid.plain, p.x() + p.ax() * far, p.y() + Math.max(0.03, high), p.z() + p.az() * far,
                        (0.018 + 0.026 * Noise.at(id, 682 + k)) * size, 0, WAKE[1 + k % 3]);
            }
        }
    }

    /** Seven bands side by side, arched like the real thing. Light runs along them, and at the end they fray. */
    static void rainbow(TrailPath path, double seconds, Brush solid, Brush glow) {
        int bands = BOW.length;
        double[] at = new double[bands + 1];
        double[] high = new double[bands + 1];
        for (int k = 0; k <= bands; k++) {
            double angle = Math.PI * (0.08 + 0.84 * k / bands);
            at[k] = -Math.cos(angle) * 0.46;
            high[k] = Math.sin(angle) * 0.36;
        }
        Point[] way = path.points;
        for (int i = 1; i < way.length; i++) {
            Point o = way[i - 1];
            Point p = way[i];
            double ya = 0.34 + lift(o, seconds);
            double yb = 0.34 + lift(p, seconds);
            double wa = spread(o);
            double wb = spread(p);
            double shine = Math.sin((o.number() + p.number()) * 0.42 + seconds * 9);
            for (int k = 0; k < bands; k++) {
                double left = Math.clamp((p.wide() - FRAY[k]) * 7, 0, 1);
                double before = Math.clamp((o.wide() - FRAY[k]) * 7, 0, 1);
                if (left <= 0) {
                    continue;
                }
                double ma = (at[k] + at[k + 1]) / 2 * wa;
                double ha = (high[k] + high[k + 1]) / 2 * wa;
                double mb = (at[k] + at[k + 1]) / 2 * wb;
                double hb = (high[k] + high[k + 1]) / 2 * wb;
                double da = (at[k + 1] - at[k]) / 2 * wa * before;
                double ea = (high[k + 1] - high[k]) / 2 * wa * before;
                double db = (at[k + 1] - at[k]) / 2 * wb * left;
                double eb = (high[k + 1] - high[k]) / 2 * wb * left;
                int c = shine > 0.8 ? Colors.mix(BOW[k], Colors.WHITE, 0.45) : shine > 0.55
                        ? Colors.mix(BOW[k], Colors.WHITE, 0.2) : BOW[k];
                TrailPath.strip(solid, o, ma - da, ya + ha - ea, ma + da, ya + ha + ea, c, p, mb - db, yb + hb - eb, mb + db,
                        yb + hb + eb, c);
                if (k == 0 || k == bands - 1) {
                    // A lip on both sides makes it look like something with thickness.
                    double edge = k == 0 ? -1 : 1;
                    int dark = Colors.mix(BOW[k], 0xFF2A1450, 0.45);
                    TrailPath.strip(solid, o, ma + da * edge, ya + ha + ea * edge, ma + da * edge * 0.8,
                            ya + ha + ea * edge - 0.06 * wa * before, dark, p, mb + db * edge, yb + hb + eb * edge,
                            mb + db * edge * 0.8, yb + hb + eb * edge - 0.06 * wb * left, dark);
                }
            }
            if (path.holds(i, 1)) {
                int id = (int) Math.rint(p.number());
                double side = (Noise.at(id, 690) - 0.5) * 1.1;
                double wink = 0.6 + 0.4 * Math.sin(seconds * 10 + id * 1.9);
                dot(solid, glow, p.x() + p.ax() * side, p.y() + 0.55 + 0.35 * Noise.at(id, 691) + 0.35 * p.age(),
                        p.z() + p.az() * side, 0.028 * wink * Math.sqrt(p.wide()) * nose(p, 0.6),
                        Colors.mix(BOW[Math.floorMod(id, bands)], Colors.WHITE, 0.6));
            }
        }
    }

    private static double lift(Point p, double seconds) {
        return 0.06 * Math.sin(p.number() * 0.7 + seconds * 5) * Math.min(1, p.ahead()) * p.wide() + 0.14 * p.wide();
    }

    private static double spread(Point p) {
        return Math.pow(p.wide(), 0.6) * (0.3 + 0.7 * nose(p, 0.7));
    }
}
