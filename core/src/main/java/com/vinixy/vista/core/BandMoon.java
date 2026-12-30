package com.vinixy.vista.core;

import com.vinixy.vista.core.Headgear.Place;

/** A night sea under the moon: sheets of waves that travel around the head one behind the other. */
final class BandMoon {
    private static final double U = Voxels.UNIT;
    /** Once around the head, in units. */
    private static final double ROUND = 76;
    /** Where the moon stands, as a way from the right end of the forehead. */
    private static final double MOON = 12.75;
    /** How far to both sides of the moon its light reaches on the water. */
    private static final double LIT = 6.5;
    private static final double LONG = 17 * U;
    /** Where the big waves stand up: beside the moon and at two places behind it. */
    private static final double BREAK = 8 / ROUND;
    private static final int DROPS = 6;
    /** Each has its way around the head and how far it is below the middle of the band. */
    private static final double[][] STARS = {{4.6, -1.4}, {21.1, -1.9}, {24.4, -0.6}, {33.6, -2.1}, {39.4, -1.1}, {43.9, -1.9}, {52.6, -1.9},
        {57.1, -0.9}, {65.4, -2.1}, {70.4, -1.1}};

    private BandMoon() {
    }

    /** One sheet of water: how far it is from the head, how many laps it makes in an hour and how much it heaves. */
    private record Sheet(Sculpt model, double out, int laps, double surge, double heave, double phase) {
        double way(Motion.Pose pose) {
            return turn(pose.time, laps) * ROUND + surge * Math.sin(wave(pose.time, 780) + phase) + pose.run * laps * 0.03;
        }
    }

    /** Whole laps in an hour, as the clock starts again after one. */
    private static double turn(double time, int laps) {
        return time * laps / 3600;
    }

    private static double wave(double time, int laps) {
        return 2 * Math.PI * turn(time, laps);
    }

    /** Lays a place around the head, with corners that are a little round so that the water does not break there. */
    private static void wrap(double[] p, double way, double out) {
        double w = (way % ROUND + ROUND) % ROUND;
        int side = Math.min(3, (int) (w / 19));
        double s = w - side * 19 - 9.5;
        double along = s;
        double off = 9.25 + out;
        double over = Math.abs(s) - 7.75;
        if (over > 0) {
            double sin = Math.sin(over * Math.PI / 7);
            // The water is flat between its cuts, so at the corners it needs more room.
            double far = 1.5 + out + 0.9 * sin;
            along = Math.signum(s) * (7.75 + far * sin);
            off = 7.75 + far * Math.sqrt(1 - sin * sin);
        }
        p[0] = (side == 0 ? along : side == 1 ? off : side == 2 ? -along : -off) * U;
        p[2] = (side == 0 ? -off : side == 1 ? along : side == 2 ? off : -along) * U;
    }

    /** How far a place is from the moon along the band. */
    private static double fromMoon(double way) {
        return Math.abs(((way - MOON) % ROUND + 1.5 * ROUND) % ROUND - ROUND / 2);
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt band = Sculpt.of("px-moon-band", dye, paper);
        Sculpt knot = Sculpt.of("px-moon-knot", dye, paper);
        Sculpt[] ends = {Sculpt.of("px-moon-tail-left", dye, paper), Sculpt.of("px-moon-tail-right", dye, paper)};
        Sheet[] sheets = {new Sheet(Sculpt.of("px-moon-far", dye, paper), 0.25, 62, 0.4, 0.16, 0),
            new Sheet(Sculpt.of("px-moon-mid", dye, paper), 0.45, 112, 0.7, 0.2, 2.1),
            new Sheet(Sculpt.of("px-moon-near", dye, paper), 0.99, 168, 0.9, 0.24, 4.2)};
        Sheet[] great = {new Sheet(Sculpt.of("px-moon-great", dye, paper), 0.72, 200, 0.7, 0, 0),
            new Sheet(Sculpt.of("px-moon-great", dye, paper), 0.72, 200, 0.7, 0, 0)};
        Sculpt glint = Sculpt.of("px-moon-glint", dye, paper);
        Sculpt drop = Sculpt.of("px-moon-drop", dye, paper);
        double[] rise = new double[(int) ROUND * 4 + 1];
        Place tied = new Place(0, -11.6 * U, 0).pitch(-0.07);
        return (pose, on) -> {
            double t = pose.time;
            band.draw(on.solid(), tied);
            band.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.27));
            stars(on, tied, t);
            knot.draw(on.solid(), tied);
            for (Sheet s : sheets) {
                double way = s.way(pose);
                // Worked out once for every column of cubes, as many corners share one.
                for (int i = 0; i < rise.length; i++) {
                    double w = i / 4.0 - ROUND / 2 + way;
                    rise[i] = s.heave * Math.sin(2 * Math.PI * 3 * w / ROUND - wave(t, 900) + s.phase) + slosh(pose, w);
                }
                s.model.draw(on.solid(), p -> {
                    double w = p[0] / U + way;
                    double high = Math.clamp((2.75 - p[1] / U) / 2, 0, 1);
                    p[1] += rise[(int) Math.round((p[0] / U + ROUND / 2) * 4)] * high * U;
                    wrap(p, w, s.out - p[2] / U);
                    tied.at(p);
                });
                shine(s.model, on, way, t);
            }
            for (int i = 0; i < 2; i++) {
                Sheet s = great[i];
                double way = s.way(pose) + i * ROUND / 2;
                double sunk = 3.6 * (1 - Math.pow(0.5 + 0.5 * Math.cos(2 * Math.PI * 3 * (way / ROUND - BREAK)), 0.8));
                s.model.draw(on.solid(), p -> {
                    double w = p[0] / U + way;
                    double y = p[1] / U;
                    // It rises out of the sea and sinks back, never below the edge of the band.
                    p[1] = Math.min(Math.max(y, 2.5), y + sunk + slosh(pose, w)) * U;
                    wrap(p, w, s.out - p[2] / U);
                    tied.at(p);
                });
                // The wave is 17 long, from 6 behind this place to 11 before it.
                if (fromMoon(way + 2.5) < 8.5 + LIT) {
                    shine(s.model, on, way, t);
                }
                spray(on, tied, drop, way, sunk);
            }
            glints(on, tied, glint, t);
            tails(pose, on, ends);
        };
    }

    /** Foam thrown off the crest. Every drop has its own moment, comes down in the sea and goes back unseen. */
    private static void spray(Piece.Layers on, Place tied, Sculpt drop, double way, double sunk) {
        double at = (3 * (way / ROUND - BREAK) % 1 + 1.5) % 1 - 0.5;
        for (int i = 0; i < DROPS; i++) {
            double since = at + 0.1 - 0.02 * i;
            double age = Math.clamp(since / 0.24, 0, 1);
            double back = 1 - Math.clamp((since - 0.24) / 0.1, 0, 1);
            double size = Math.sin(Math.PI * age) * (0.28 + 0.09 * (i * 5 % 4));
            double along = 7.2 + (i % 3) * 0.6 + age * (2.6 + 0.9 * (i * 7 % 4)) * back;
            double down = Math.min(2.3, -0.9 + sunk + age * (age * 5.4 - 2.2 - 0.5 * (i * 3 % 4)) * back);
            drop.draw(on.solid(), p -> {
                double low = p[1] / U * size;
                double w = way + along + p[0] / U * size;
                p[1] = (down + low) * U;
                wrap(p, w, 1 + 0.3 * age - p[2] / U * size);
                tied.at(p);
            });
        }
    }

    /** The light of the moon lies in strokes on the water. They grow and shrink around the place below it. */
    private static void glints(Piece.Layers on, Place tied, Sculpt glint, double t) {
        glint.at(p -> {
            double row = Math.floor(p[1] / U * 2 - 0.2);
            double wide = 0.7 + 0.4 * Math.sin(wave(t, 1300) + row * 1.9);
            // The two upper ones lie on the sheet further back.
            double out = row < 2 ? 0.48 : 1.02;
            double way = MOON + p[0] / U * wide + 0.3 * Math.sin(wave(t, 800) + row * 2.3);
            p[1] += 0.55 * U;
            wrap(p, way, out - p[2] / U);
            tied.at(p);
        });
        glint.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.62 + 0.25 * Math.sin(wave(t, 2100) + Math.floor(y / U * 2 - 0.2) * 2.6)));
    }

    private static void stars(Piece.Layers on, Place tied, double t) {
        double[] p = new double[3];
        for (int i = 0; i < STARS.length; i++) {
            p[1] = STARS[i][1] * U;
            wrap(p, STARS[i][0], 0.12);
            tied.at(p);
            double lit = Math.pow(0.5 + 0.5 * Math.sin(wave(t, 700 + i * 37) + i * 2.4), 3);
            on.soft().billboard(Atlas.Sprite.SPARK, p[0], p[1], p[2], (0.5 + 0.8 * lit) * U, 0, Colors.fade(0xFFCFE0FF, 0.25 + 0.6 * lit));
        }
    }

    /** The water runs to one side when the head turns and up when the player drops. */
    private static double slosh(Motion.Pose pose, double way) {
        return Math.clamp(pose.swayX * 2.4 * Math.sin(2 * Math.PI * (way / ROUND - 0.125)) + pose.swayY * 1.5, -0.7, 0.7);
    }

    /** The moon lies on the water below it and breaks up on the waves that pass. */
    private static void shine(Sculpt model, Piece.Layers on, double way, double t) {
        model.glow(on.shine(), (argb, x, y, z) -> {
            double w = x / U + way;
            double far = fromMoon(w);
            if (far > LIT) {
                return 0;
            }
            double broken = 0.55 + 0.3 * Math.sin(w * 2.2 + wave(t, 2400)) * Math.sin(y / U * 2 + wave(t, 1700));
            return Colors.fade(argb, (0.5 + 0.5 * Math.cos(Math.PI * far / LIT)) * broken);
        });
    }

    private static void tails(Motion.Pose pose, Piece.Layers on, Sculpt[] ends) {
        for (int i = -1; i <= 1; i += 2) {
            int hand = i;
            double wave = pose.time * 2.1 + pose.run * 9 + (i > 0 ? 0 : 1.9);
            // Even at a sprint their weight keeps them below the height of the knot. Only a fall lifts them above it.
            double wind = 0.34 + 0.78 * pose.speed * pose.speed + 0.6 * pose.swayZ + 0.9 * pose.fall;
            double angle = Math.clamp(wind - pose.nod, 0.3, 2.3);
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            double high = 0.014 + 0.034 * pose.speed + 0.02 * pose.air;
            Sculpt end = ends[i > 0 ? 0 : 1];
            double beat = wave(pose.time, 1100) + hand;
            double push = 0.7 * Math.sin(beat) * U;
            double lift = 0.35 * Math.cos(beat) * U;
            end.draw(on.solid(), p -> {
                rock(p, push, lift);
                double t = p[1] / LONG;
                double twist = (0.12 + 0.35 * pose.speed) * t * Math.sin(wave * 0.7 - t * 2.6);
                double flat = Math.cos(twist);
                double lean = Math.sin(twist);
                double wide = p[0] * flat - p[2] * lean;
                double off = p[0] * lean + p[2] * flat + high * t * Math.sin(wave - t * 4.5);
                double down = p[1];
                p[0] = hand * (0.045 + 0.1 * t) + wide + pose.swayX * 1.1 * t + high * 0.5 * t * Math.sin(wave * 0.8 - t * 3);
                p[1] = -10.9 * U + down * cos - off * sin + pose.swayY * 0.5 * t;
                p[2] = 10.6 * U + down * sin + off * cos;
            });
            end.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.22 + 0.2 * Math.sin(wave(pose.time, 1500) + x / U * 1.5 + hand)));
        }
    }

    /** The two sheets on the end of the cloth rock against each other. They stay where they are at its edges. */
    private static void rock(double[] p, double push, double lift) {
        double z = p[2] / U;
        if (z < 0.4) {
            return;
        }
        double sheet = z < 0.76 ? 1 : -1;
        double edge = Math.min(1, Math.abs(p[0] / U) / 2.4);
        double high = Math.clamp((16.5 - p[1] / U) / 3, 0, 1);
        p[0] += sheet * push * (1 - edge * edge) * high;
        p[1] += sheet * lift * high;
    }
}
