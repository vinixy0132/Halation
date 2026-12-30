package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Headgear.Place;

/** What the companions have in common: how they float, look around, blink and when they do something rare. */
final class PetMoves {
    static final double U = Voxels.UNIT;

    private PetMoves() {
    }

    /** Beside the head and a little late when the player moves. It sinks slowly and is caught faster, as something with weight. */
    static Place hover(Motion.Pose pose, double bob, double speed, double lift) {
        double t = pose.time;
        double a = t * speed;
        return new Place(0.77 + pose.swayX * (pose.swayX < 0 ? 0.45 : 0.8) + 0.018 * Math.sin(t * 0.83),
                -0.33 + bob * (Math.sin(a) + 0.24 * Math.sin(2 * a + 0.6)) + pose.swayY * 0.65 + 0.04 * pose.crouch - lift,
                0.05 + Math.max(-0.05, pose.swayZ) * 1.5 + 0.02 * Math.sin(t * 0.61 + 1));
    }

    /** Looks ahead most of the time and turns around to the viewer behind the player for a while. */
    static double look(double time) {
        double t = time % 13;
        double back = ease((t - 5) / 0.9) - ease((t - 10) / 0.9);
        double glance = 0.42 * (ease((t - 1.4) / 0.35) - ease((t - 2.7) / 0.35))
                - 0.5 * (ease((t - 3.1) / 0.4) - ease((t - 4.4) / 0.45))
                + 0.4 * (ease((t - 6.9) / 0.35) - ease((t - 7.9) / 0.35)) - 0.3 * (ease((t - 8.4) / 0.35) - ease((t - 9.4) / 0.35));
        return 2.8 * back + glance;
    }

    /** From 0 to 1 with a soft start and end. */
    static double ease(double t) {
        double x = Math.clamp(t, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** Up between a and b, down between c and d. */
    static double hold(double t, double a, double b, double c, double d) {
        return ease((t - a) / (b - a)) - ease((t - c) / (d - c));
    }

    /** How far eyes are open: they close for a moment every few seconds, now and then twice. */
    static double open(double time) {
        return 1 - 0.92 * Math.max(Headgear.flick(time, 4.3, 0.2, 0), Headgear.flick(time, 8.6, 0.18, 8.3));
    }

    /** Seconds since the rare act began. Between two of them this only grows further. */
    static double since(double time, double every, double offset) {
        return (time + offset) % every;
    }

    /** Which act it is, to take turns. */
    static int round(double time, double every, double offset) {
        return (int) ((time + offset) / every);
    }

    /** A bend that goes through several places, the innermost first. */
    static Voxels.Bend chain(Voxels.Bend... all) {
        return p -> {
            for (Voxels.Bend b : all) {
                b.at(p);
            }
        };
    }

    static void glow(Brush soft, double[] at, double size, int color) {
        soft.billboard(Sprite.GLOW, at[0], at[1], at[2], size, 0, color);
    }

    /** A spark that is a small square, as everything else is made of cubes. */
    static void cube(Brush soft, double x, double y, double z, double size, int color) {
        soft.billboard(Sprite.SOLID, x, y, z, size, 0, color);
        soft.billboard(Sprite.GLOW, x, y, z, size * 3.4, 0, Colors.fade(color, 0.45));
    }
}
