package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Headgear.Place;
import java.util.Arrays;

/** White cotton on which a brush stroke of ink paints itself around the head and sinks away again. */
final class BandInk {
    private static final double U = Voxels.UNIT;
    /** Half as wide as the band is on every side of the head, in units like everything here that is not said to be in blocks. */
    private static final double HALF = 9.5;
    private static final double ROUND = 8 * HALF;
    /** How far from the middle of the head the cloth really is. The outer layer of a skin ends at 9. */
    private static final double CLOSE = 9.2;
    /** Seconds from one stroke to the next, how long the brush is on its way, and when the ink begins to go. */
    private static final double EVERY = 13;
    private static final double PAINT = 3.4;
    private static final double GOES = 9;
    /** Shifts the beginning, so that nobody has to wait for the first stroke. */
    private static final double SHIFT = 5.7;
    private static final double START = 1;
    private static final double LONG = 72;

    private static final int WET = 0xFF081338;
    private static final int DRY = 0xFF14307A;
    private static final int THIN = 0xFF4E7CC8;
    private static final int WASH = 0xFFA6C4F0;
    private static final int TIP = 0xFF2F86FF;

    private BandInk() {
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt cloth = Sculpt.of("px-band-ink", dye, paper);
        Sculpt stroke = Sculpt.of("px-band-ink-stroke", dye, paper);
        Sculpt knot = Sculpt.of("px-band-ink-knot", dye, paper);
        Sculpt[] ends = {Sculpt.of("px-band-ink-left", dye, paper), Sculpt.of("px-band-ink-right", dye, paper)};
        int wet = own(dye, WET);
        int dry = own(dye, DRY);
        int thin = own(dye, THIN);
        int wash = own(dye, WASH);
        int tip = dye.light(TIP);
        int gloss = dye.light(0xFFCFE2FF);
        Place tied = new Place(0, -11.1 * U, 0).pitch(-0.07);
        Clock cotton = new Clock();
        Clock ink = new Clock();
        return (pose, on) -> {
            double t = (pose.time + SHIFT) % EVERY;
            cotton.again();
            cloth.draw(on.solid(), p -> wrap(p, 0, tied), (argb, x, y, z) -> {
                int i = cotton.at(x, 0);
                double since = t - cotton.kept[i + 1] - 0.3;
                if (since <= 0 || since >= 2.6) {
                    return argb;
                }
                double stain = smooth(0, 1.1, since) * smooth(2.6, 1.1, since);
                return Colors.mix(argb, wash, 0.55 * stain * cotton.kept[i + 2] * smooth(2.3, 0.4, Math.abs(y / U)));
            });
            knot.draw(on.solid(), p -> {
                p[2] += (CLOSE + 0.05) * U;
                tied.at(p);
            });
            ink.again();
            stroke.draw(on.solid(), p -> {
                int i = ink.at(p[0], p[1]);
                double age = t - ink.kept[i];
                double there = smooth(0, 0.11, age) * smooth(2.3, 1.2, t - ink.kept[i + 1]);
                p[2] *= there * (0.12 + 0.30 * Math.exp(-Math.max(0, age) * 0.6));
                wrap(p, (-0.35 + 0.47 * there) * U, tied);
            }, (argb, x, y, z) -> {
                int i = ink.at(x, y);
                double age = Math.max(0, t - ink.kept[i]);
                int color = Colors.mix(wet, dry, smooth(0.2, 3.5, age) * (0.55 - 0.45 * z / U));
                double gone = t - ink.kept[i + 1];
                return gone <= 0 ? color : Colors.mix(Colors.mix(color, thin, smooth(0, 1.1, gone)), wash, smooth(0.8, 2, gone));
            });
            if (t < GOES + 2) {
                // A glint follows the dry stroke twice before it fades.
                double glint = t < 4 ? -9 : (t - 4) * 34 % 95 - 7;
                ink.again();
                stroke.glow(on.shine(), (argb, x, y, z) -> {
                    int i = ink.at(x, y);
                    double age = t - ink.kept[i];
                    double there = smooth(0.05, 0.2, age) * smooth(0.6, 0, t - ink.kept[i + 1]);
                    return there == 0 ? 0 : Colors.fade(gloss, there
                            * (0.12 + 0.6 * Math.exp(-age * 0.55) + 0.8 * near(x / U + ROUND / 2 - glint, 7)));
                });
            }
            if (t < PAINT + 1.2) {
                ink.again();
                stroke.gleam(on.shine(), (argb, x, y, z) -> {
                    double age = t - ink.kept[ink.at(x, y)];
                    return age < 0 || age > 0.8 ? 0 : Colors.fade(tip, 0.95 * smooth(0, 0.05, age) * Math.exp(-age * 7));
                });
            }
            // The brush itself is not there, only the light on the wet edge that it would push along.
            double[] p = {(tip(t) - 1 - ROUND / 2) * U, 0, 0};
            wrap(p, 0.6 * U, tied);
            on.soft().billboard(Sprite.GLOW, p[0], p[1], p[2], 0.085, 0,
                    Colors.fade(tip, 0.3 * smooth(0.25, 0.6, t) * smooth(PAINT, PAINT - 0.5, t)));
            // What sinks into the cloth runs down to the ends.
            double run = (t - GOES - 1.2) * 7;
            tails(pose, on, ends, (argb, x, y, z) -> {
                double damp = near(y / U - run, 4.5);
                return damp == 0 ? argb : Colors.mix(argb, wash, 0.75 * damp);
            });
        };
    }

    /** When the ink comes and goes at each point of a model. This never changes, and models ask for their points always in the same order. */
    private static final class Clock {
        private double[] kept = new double[3 * 1024];
        private int known;
        private int next;

        /** Before anything is drawn. */
        void again() {
            next = 0;
        }

        /** Where the numbers of the next point begin: when it is painted, when it fades and how much of a stain it takes. */
        int at(double x, double y) {
            int i = next;
            next += 3;
            if (next > known) {
                if (next > kept.length) {
                    kept = Arrays.copyOf(kept, kept.length * 2);
                }
                double w = x / U + ROUND / 2;
                double v = y / U;
                kept[i] = painted(w, v);
                kept[i + 1] = fades(w, v);
                kept[i + 2] = smooth(0.5, 5, w) * smooth(ROUND - 1, 62, w);
                known = next;
            }
            return i;
        }
    }

    /** From 1 at 0 down to 0 at this distance. */
    private static double near(double d, double wide) {
        return Math.abs(d) >= wide ? 0 : 0.5 + 0.5 * Math.cos(Math.PI * d / wide);
    }

    private static int own(Dye dye, int color) {
        return dye.own() ? color : dye.over(color);
    }

    private static double smooth(double from, double to, double x) {
        double s = Math.clamp((x - from) / (to - from), 0, 1);
        return s * s * (3 - 2 * s);
    }

    /** When the brush comes by. It presses down slowly, runs, and slows down again. Some hairs come a little later. */
    private static double painted(double w, double v) {
        double u = (w - START) / LONG;
        return PAINT * (u + 0.095 * Math.sin(Math.TAU * u)) + 0.035 * (1 + Math.sin(v * 5.1) * Math.sin(v * 2.3 + 1)) + 0.05;
    }

    /** Where the brush is at a time. */
    private static double tip(double t) {
        double low = START;
        double high = START + LONG;
        for (int i = 0; i < 20; i++) {
            double middle = (low + high) / 2;
            if (painted(middle, 0) < t) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return low;
    }

    /** When the ink begins to sink into the cloth, not everywhere at once. The forehead keeps it longest. */
    private static double fades(double w, double v) {
        return GOES + 0.7 * (1 - w / ROUND) + 0.3 * Math.sin(w * 0.55 + 1.3 * Math.sin(v * 1.1)) * Math.sin(w * 0.23 + v * 0.9);
    }

    /** Lays what is flat around the head: x is the way around, and what faces -z ends up outside. Corners stay sharp. */
    private static void wrap(double[] p, double up, Place tied) {
        double a = CLOSE * U;
        double off = up - p[2];
        double way = Math.clamp(p[0] / U + ROUND / 2, 0, ROUND);
        int side = Math.min(3, (int) (way / (2 * HALF)));
        double s = way - side * 2 * HALF - HALF;
        double along = s * CLOSE / HALF * U + (Math.abs(s) > HALF - 1e-3 ? Math.signum(s) * off : 0);
        double out = a + off;
        p[0] = side == 0 ? along : side == 1 ? out : side == 2 ? -along : -out;
        p[2] = side == 0 ? -out : side == 1 ? along : side == 2 ? out : -along;
        tied.at(p);
    }

    /** The two ends hang from the knot and stream out in the wind. One is longer and heavier. */
    private static void tails(Motion.Pose pose, Piece.Layers on, Sculpt[] ends, Voxels.Light light) {
        for (int i = 0; i < 2; i++) {
            int hand = i == 0 ? 1 : -1;
            double length = (i == 0 ? 17 : 14) * U;
            double wave = pose.time * (i == 0 ? 2.1 : 2.5) + pose.run * 8.5 + i * 1.9;
            double wind = 0.30 + 0.05 * i + 0.78 * pose.speed * pose.speed + 0.6 * pose.swayZ + 0.9 * pose.fall;
            // They hang from a head that nods, but never into it.
            double angle = Math.clamp(wind - pose.nod, 0.3, 2.3);
            double high = 0.012 + 0.036 * pose.speed + 0.02 * pose.air;
            ends[i].draw(on.solid(), p -> {
                double down = p[1];
                double t = down / length;
                // The cloth gives way more toward its end, so it hangs in a curve.
                double lean = angle * (0.82 + 0.3 * t);
                double twist = (0.12 + 0.35 * pose.speed) * t * Math.sin(wave * 0.7 - t * 2.6) - hand * 0.12;
                double wide = p[0] * Math.cos(twist) - p[2] * Math.sin(twist);
                double off = p[0] * Math.sin(twist) + p[2] * Math.cos(twist) + high * t * Math.sin(wave - t * 4.5);
                p[0] = hand * (0.035 + 0.12 * t - 0.03 * t * t) + wide + pose.swayX * 1.1 * t + high * 0.5 * t * Math.sin(wave * 0.8 - t * 3);
                p[1] = -10.4 * U + down * Math.cos(lean) - off * Math.sin(lean) + pose.swayY * 0.5 * t;
                p[2] = 10.3 * U + down * Math.sin(lean) + off * Math.cos(lean);
            }, light);
        }
    }
}
