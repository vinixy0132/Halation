package com.vinixy.vista.core;

import com.vinixy.vista.core.Headgear.Place;

/** A blade forged around the brow, with a wound grip behind the temples. Light slides over it as over real bevels. */
final class BandSteel {
    private static final double U = Voxels.UNIT;
    private static final double FLAT = 8.3 * U;
    private static final int ICE = 0xFFA8D8FF;
    /** Seconds between two rays of the sun, between two lights along the temper line, and how long each of them takes. */
    private static final double SUN = 7.4;
    private static final double SUN_TAKES = 3.8;
    private static final double TEMPER = 4.3;
    private static final double TEMPER_TAKES = 2.6;

    private BandSteel() {
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt band = Sculpt.of("px-band-steel", dye, paper);
        // The same bevels once more, painted with how well each of them mirrors, so that dark steel can flash white.
        Sculpt light = Sculpt.of("px-band-steel-light", new Dye(true, 0), paper);
        Sculpt temper = Sculpt.of("px-band-steel-temper", new Dye(true, 0), paper);
        Sculpt[] ends = {Sculpt.of("px-band-steel-left", dye, paper), Sculpt.of("px-band-steel-right", dye, paper)};
        int ice = dye.light(ICE);
        Place tied = new Place(0, -11.6 * U, 0).pitch(-0.07);
        Voxels.Bend worn = p -> {
            p[1] += 11 * U;
            tied.at(p);
        };
        return (pose, on) -> {
            double t = pose.time;
            band.draw(on.solid(), worn);
            double sun = sweep(t + 1.2, SUN, SUN_TAKES) * 10.4 - 5.2;
            double sky = 0.9 * Math.sin(t * 0.42) + 0.35 * Math.sin(t * 0.97 + 1) + pose.swayX * 7;
            light.at(worn).gleam(on.shine(), (argb, x, y, z) -> {
                double at = facing(x, z) + (y + 11 * U) * 1.5;
                double broad = 0.42 * lobe(at - sky, 0.34) + 0.22 * lobe(at - sky - 0.62, 0.10);
                double sharp = 0.85 * lobe(at - sun, 0.07) + 0.4 * lobe(at - sun + 0.22, 0.035);
                return Colors.fade(Colors.mix(ice, argb, sharp), broad + sharp);
            });
            // Where the ray meets the ridge in the middle of the forehead, it bursts for a moment.
            double flare = lobe(sun, 0.16);
            double[] crest = {0, -11.4 * U, -10.95 * U};
            worn.at(crest);
            on.soft().billboard(Atlas.Sprite.SPARK, crest[0], crest[1], crest[2], 0.13 * flare, 0.4, Colors.fade(ice, 0.8 * flare));
            double run = sweep(t, TEMPER, TEMPER_TAKES) * 1.5 - 0.2;
            temper.at(worn).gleam(on.shine(), (argb, x, y, z) -> {
                double off = run - Math.abs(facing(x, z)) / 2.4;
                double lit = off < 0 ? lobe(off, 0.05) : Math.exp(-off * 5);
                return Colors.fade(ice, 0.10 + 0.9 * lit * Math.clamp(1.3 - run, 0, 1));
            });
            tails(pose, on, ends);
        };
    }

    /** From 0 to 1 while it takes that many seconds, then a pause at 1 until the next one. */
    private static double sweep(double time, double every, double takes) {
        double t = Math.min(1, time % every / takes);
        return t * t * (3 - 2 * t);
    }

    /**
     * Which way the steel looks: 0 is ahead, and it grows to both sides until the knot. It turns a little on the flat sides and
     * fast at the corners, so light glides here and jumps there, as it does on real steel.
     */
    private static double facing(double x, double z) {
        double side = Math.abs(x);
        double out = Math.max(0, side - FLAT);
        double way = z > FLAT ? 1 + Math.PI / 2 + Math.atan2(z - FLAT, out) + 0.5 * (1 - Math.min(1, side / FLAT))
                : 0.5 * Math.min(1, side / FLAT) + Math.atan2(out, Math.max(1e-6, -z - FLAT)) + 0.25 * Math.max(0, 1 + z / FLAT);
        return Math.copySign(way, x);
    }

    private static double lobe(double off, double wide) {
        double d = off / wide;
        return d * d > 9 ? 0 : Math.exp(-d * d);
    }

    /** Two ends of cloth with weights of steel: they hang calmer than plain cloth, and their tips lag behind. */
    private static void tails(Motion.Pose pose, Piece.Layers on, Sculpt[] ends) {
        double t = pose.time;
        for (int i = 0; i < 2; i++) {
            int hand = i == 0 ? 1 : -1;
            double length = (i == 0 ? 17 : 14) * U;
            double wave = t * 1.9 + pose.run * 8 + i * 1.9;
            double wind = 0.30 + 0.72 * pose.speed * pose.speed + 0.55 * pose.swayZ + 0.8 * pose.fall;
            double angle = Math.clamp(wind - pose.nod, 0.26, 2.2) + (i == 0 ? 0 : 0.05);
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            double high = 0.012 + 0.034 * pose.speed + 0.02 * pose.air;
            ends[i].draw(on.solid(), p -> {
                double r = p[1] / length;
                double twist = hand * 0.25 * (1 - r) + (0.12 + 0.3 * pose.speed) * r * Math.sin(wave * 0.7 - r * 2.4);
                double wide = p[0] * Math.cos(twist) - p[2] * Math.sin(twist);
                double off = p[0] * Math.sin(twist) + p[2] * Math.cos(twist) + high * r * Math.sin(wave - r * 4.2);
                double down = p[1];
                p[0] = hand * (0.035 + 0.10 * r) + wide + pose.swayX * r * (0.6 + 0.7 * r) + high * 0.5 * r * Math.sin(wave * 0.8 - r * 3);
                p[1] = -11.0 * U + down * cos - off * sin + pose.swayY * 0.5 * r;
                p[2] = 10.2 * U + down * sin + off * cos;
            });
            // Every so often one of the tips catches the light too.
            double flash = lobe(sweep(t + 2.2 - 0.5 * i, SUN, 1.2) - 0.5, 0.16);
            ends[i].gleam(on.shine(), (argb, x, y, z) -> Colors.fade(argb, y < length - 3.6 * U ? 0 : flash));
        }
    }
}
