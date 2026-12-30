package com.vinixy.vista.core;

import com.vinixy.vista.core.Headgear.Place;

/** Cherry blossoms at night: a branch across midnight blue silk, a pale moon and petals that come off. */
final class BandBlossom {
    private static final double U = Voxels.UNIT;
    private static final double[] LONG = {16.5 * U, 13.5 * U};
    /** Seconds between two breaths of wind. Like all periods here it is a part of an hour, after which the clock starts again. */
    private static final double GUST = 9;
    /** How far around the head the moon is. */
    private static final double MOON = 5.4 / 76;
    private static final int PETALS = 4;
    private static final double LIFE = 7.2;
    /** Flowers that lose petals: how far they are around the head and how high. None of them is in front of the eyes. */
    private static final double[][] FROM = {{20.9, -10.9}, {24, -9.8}, {30.6, -10.6}, {38.6, -10.6}, {59.4, -11.2}, {21.5, -9.6}};

    private BandBlossom() {
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt band = Sculpt.of("px-band-blossom", dye, paper);
        Sculpt knot = Sculpt.of("px-band-blossom-knot", dye, paper);
        Sculpt petal = Sculpt.of("px-band-blossom-petal", dye, paper);
        Sculpt[] ends = {Sculpt.of("px-band-blossom-left", dye, paper), Sculpt.of("px-band-blossom-right", dye, paper)};
        Place tied = new Place(0, -11.6 * U, 0).pitch(-0.07);
        return (pose, on) -> {
            double t = pose.time;
            band.draw(on.solid(), p -> {
                stir(p, t, pose.speed);
                // The knot pulls the cloth together.
                p[1] = -11 * U + (p[1] + 11 * U) * (p[2] < 0 ? 1 : 0.62 + 0.38 * smooth(Math.abs(p[0]) / (8 * U)));
                p[1] += 11 * U;
                tied.at(p);
            });
            band.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, light(t, LivingBands.around(x, z))));
            knot.draw(on.solid(), p -> {
                p[1] += 11 * U;
                tied.at(p);
            });
            for (int i = 0; i < 2; i++) {
                hang(pose, on, ends[i], i == 0 ? 1 : -1, LONG[i]);
                ends[i].glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, light(t, 0.6 + y)));
            }
            for (int i = 0; i < PETALS; i++) {
                fall(pose, on, petal, i);
            }
            glide(pose, on, petal);
        };
    }

    /** A soft light goes around once in twenty seconds, and every breath of wind brings a short one along the branch. */
    private static double light(double t, double around) {
        double slow = LivingBands.near(around, t / 20 % 1, 0.17);
        double moon = LivingBands.near(around, MOON, 0.045) * (0.5 + 0.1 * Math.sin(t * Math.TAU / 6));
        return 0.16 + moon + 0.6 * slow + 0.65 * breath(t, around);
    }

    /** The wind comes from the front and runs back along the head. From 0 to 1. */
    private static double breath(double t, double around) {
        double at = (t + 2.2) / GUST % 1 * 2.4 - 0.25;
        double d = Math.abs(around - at) / 0.22;
        return d > 1 ? 0 : 0.5 + 0.5 * Math.cos(Math.PI * d);
    }

    /** The petals of the flowers that stand out furthest tremble in the wind. */
    private static void stir(double[] p, double t, double speed) {
        double out = Math.max(Math.abs(p[0]), Math.abs(p[2])) - 9.5 * U;
        if (out < 0.4 * U) {
            return;
        }
        double around = LivingBands.around(p[0], p[2]);
        double much = U * (0.05 + 0.13 * breath(t, around) + 0.06 * speed);
        p[1] += much * Math.sin(t * Math.TAU * 0.8 + around * 40);
        double side = much * Math.sin(t * Math.TAU * 0.6 + around * 30);
        if (Math.abs(p[2]) > Math.abs(p[0])) {
            p[0] += side;
        } else {
            p[2] += side;
        }
    }

    /** An end of the cloth: creased along its middle, it swings from the knot and its tip follows late. */
    private static void hang(Motion.Pose pose, Piece.Layers on, Sculpt end, int hand, double length) {
        double wave = pose.time * Math.TAU * 0.4 + pose.run * 9 + (hand > 0 ? 0 : 1.9);
        double wind = 0.3 + 0.78 * pose.speed * pose.speed + 0.6 * pose.swayZ + 0.9 * pose.fall;
        // They hang from a head that nods, but never into it.
        double angle = Math.clamp(wind - pose.nod, 0.26, 2.3);
        double high = 0.014 + 0.034 * pose.speed + 0.02 * pose.air;
        double splay = hand * (0.2 + 0.08 * pose.speed);
        end.draw(on.solid(), p -> {
            double t = p[1] / length;
            double twist = hand * 0.25 * (1 - t) + (0.14 + 0.35 * pose.speed) * t * Math.sin(wave * 0.7 - t * 2.6);
            p[0] *= 0.42 + 0.5 * smooth(t * 2.4) - 0.12 * smooth(t * 3 - 2);
            p[1] += hand * p[0] * 1.1 * smooth(t * 3 - 2);
            double crease = Math.abs(p[0]) * (0.75 - 0.45 * t);
            double flat = p[2] - crease;
            double wide = p[0] * Math.cos(twist) - flat * Math.sin(twist);
            double off = p[0] * Math.sin(twist) + flat * Math.cos(twist) + high * t * Math.sin(wave - t * 4.5);
            // Steep where it leaves the knot, then it bends with the wind.
            double a = angle * (0.55 + 0.6 * t);
            double down = p[1];
            p[0] = hand * 1.1 * U + wide + down * splay + pose.swayX * 1.1 * t + high * 0.5 * t * Math.sin(wave * 0.8 - t * 3);
            p[1] = -10.4 * U + down * Math.cos(a) - off * Math.sin(a) + pose.swayY * 0.5 * t;
            p[2] = 11.1 * U + down * Math.sin(a) + off * Math.cos(a);
        });
    }

    /** One petal: it lets go of a flower, rocks from side to side as it sinks and turns over while it does. */
    private static void fall(Motion.Pose pose, Piece.Layers on, Sculpt petal, int i) {
        double life = pose.time / LIFE + (double) i / PETALS;
        int turn = (int) life;
        double age = life - turn;
        double[] from = FROM[(int) (Noise.at(turn * PETALS + i, 41) * FROM.length)];
        double[] at = place(from[0]);
        double rock = age * 15 + i;
        double free = smooth(age);
        double away = 11 * U + 0.16 * free;
        double x = at[0] * away + at[1] * 0.055 * free * Math.sin(rock) + 0.4 * pose.swayX * free;
        double z = at[1] * away - at[0] * 0.055 * free * Math.sin(rock) + free * (0.1 + 0.55 * pose.speed);
        double y = from[1] * U + 0.42 * age * age + 0.018 * free * Math.cos(rock * 2);
        double size = Math.min(1, Math.min(age * 9, (1 - age) * 6));
        show(on, petal, new Place(x, y, z).yaw(Math.atan2(at[0], -at[1]) + 2.2 * free).pitch(0.9 * free * Math.sin(rock + 1))
                .roll(i + 1.1 * free * Math.cos(rock)).size(size));
    }

    /** Now and then the wind carries one from the left temple across the forehead, past the moon and out of sight. */
    private static void glide(Motion.Pose pose, Piece.Layers on, Sculpt petal) {
        double age = Math.min(1, (pose.time + 16) / 18 % 1 * 3);
        double angle = 0.72 - 2.9 * age * (0.6 + 0.4 * age);
        double x = Math.sin(angle);
        double z = -Math.cos(angle);
        // Around the head like the cloth, but with round corners.
        double away = (10.9 + 1.2 * age) * U / Math.pow(Math.pow(x, 8) + Math.pow(z, 8), 0.125);
        double y = (-11.9 + 0.8 * Math.sin(age * 11)) * U;
        double size = smooth(age * 8) * smooth((1 - age) * 6);
        show(on, petal, new Place(x * away, y, z * away).yaw(angle + 0.5 * Math.sin(age * 9)).pitch(0.7 * Math.sin(age * 13)).roll(age * 11).size(size));
    }

    private static void show(Piece.Layers on, Sculpt petal, Place spot) {
        petal.draw(on.solid(), p -> {
            // The rim curls up like a small bowl.
            p[2] -= (p[0] * p[0] + p[1] * p[1]) * 9;
            spot.at(p);
        });
        petal.glow(on.shine(), (argb, px, py, pz) -> Colors.fade(argb, 0.5));
    }

    private static double smooth(double t) {
        double k = Math.clamp(t, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** The direction out of the cloth, at a way around the head in units from the right end of the forehead. */
    private static double[] place(double way) {
        int side = (int) (way / 19);
        double s = (way - side * 19 - 9.5) / 9.5;
        return switch (side) {
            case 0 -> new double[] {s, -1};
            case 1 -> new double[] {1, s};
            case 2 -> new double[] {-s, 1};
            default -> new double[] {-1, -s};
        };
    }
}
