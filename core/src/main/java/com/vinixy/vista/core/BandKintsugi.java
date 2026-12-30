package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Headgear.Place;

/** Broken black lacquer that is held together by molten light. */
final class BandKintsugi {
    private static final double U = Voxels.UNIT;
    /** Once around the head, in units, from the right end of the forehead. */
    private static final double LONG = 76;
    /** Where the lacquer was hit, along the band and down it. The light comes from there. */
    private static final double HIT = 12.4;
    /** The model has each shard in a row and a layer of its own. */
    private static final double ROW = 8;
    private static final double LAYER = 20;
    /** Shards that lift one after the other, about every second one in front. Number in the model, middle along the band and down it, half as wide. */
    private static final double[][] LOOSE = {{8, 9.0, 1.3, 4.1}, {7, 28.9, 1.2, 4.8}, {13, 13.8, -1.6, 2.5}, {10, -10.5, 1.3, 3.6},
        {6, 6.4, -1.1, 5.1}, {9, -19.1, -1.3, 3.5}, {11, 17.1, 1.5, 4.0}, {12, -5.3, 1.3, 3.2}};
    /** Where seams meet, along the band and down it, and how large the light in the air is there. */
    private static final double[][] MEET = {{HIT, -0.3, 0.14}, {8, 0.7, 0.08}, {27.2, -0.5, 0.10},
        {31.6, 0.9, 0.08}, {-6.2, -0.2, 0.10}, {-12.4, 0.7, 0.08}};
    private static final double LIFTS = 4.5;

    private BandKintsugi() {
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt bed = Sculpt.of("px-band-kintsugi-bed", dye, paper);
        Sculpt shards = Sculpt.of("px-band-kintsugi", dye, paper);
        Sculpt silk = Sculpt.of("px-band-kintsugi-silk", dye, paper);
        Sculpt knot = Sculpt.of("px-band-kintsugi-knot", dye, paper);
        Sculpt[] ends = {Sculpt.of("px-band-kintsugi-left", dye, paper), Sculpt.of("px-band-kintsugi-right", dye, paper)};
        double[] length = {17, 14.5};
        Place tied = new Place(0, -11.6 * U, 0).pitch(-0.07);
        int blue = dye.light(0xFF2F7DFF);
        return (pose, on) -> {
            double t = pose.time;
            double[] loose = LOOSE[(int) (t / LIFTS) % LOOSE.length];
            double lift = lift(t % LIFTS);
            Voxels.Bend around = p -> around(p, tied);
            bed.draw(on.solid(), around);
            bed.glow(on.shine(), (argb, x, y, z) -> {
                double u = x / U + LONG / 2;
                double v = y / U;
                double under = lift * Math.clamp(1.6 - Math.hypot(ring(u - loose[1]) / loose[3], (v - loose[2]) / 2.2), 0, 1);
                return Colors.fade(argb, Math.min(1, flow(t, far(u) + v * 0.6) + under));
            });
            silk.draw(on.solid(), around);
            silk.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, flow(t, 33)));
            shards.draw(on.solid(), p -> {
                double z = p[2] / U;
                double w = Math.rint(z / LAYER) * LAYER - z;
                boolean lifted = number(p[1], p[2]) == loose[0] && w > 0.4;
                // It also moves off to the rim of the band, so that the seam opens and shows more light.
                p[1] -= (Math.rint(p[1] / U / ROW) * ROW - (lifted ? 0.32 * lift * Math.signum(loose[2]) : 0)) * U;
                p[2] = -(w + (lifted ? 0.55 * lift : 0)) * U;
                around(p, tied);
            });
            shards.glow(on.shine(), (argb, x, y, z) -> {
                double v = y / U - Math.rint(y / U / ROW) * ROW;
                return Colors.fade(argb, Math.min(1, flow(t, far(x / U + LONG / 2) + v * 0.6) + (number(y, z) == loose[0] ? lift : 0)));
            });
            // The windows in the lacquer light up as a player turns, and slowly by themselves.
            shards.gleam(on.shine(), (argb, x, y, z) -> {
                double turn = Math.max(0, Math.sin(x / U * Math.TAU * 4 / LONG - t * Math.TAU / 7.2 + pose.swayX * 14));
                return Colors.fade(argb, 0.35 * turn * turn * turn);
            });
            double[] at = new double[3];
            for (double[] meet : MEET) {
                at[0] = (meet[0] - LONG / 2) * U;
                at[1] = meet[1] * U;
                at[2] = -1.3 * U;
                around(at, tied);
                on.soft().billboard(Sprite.GLOW, at[0], at[1], at[2], meet[2], 0, Colors.fade(blue, 0.7 * (flow(t, far(meet[0])) - 0.2)));
            }
            knot.draw(on.solid(), p -> {
                p[2] += 9.4 * U;
                tied.at(p);
            });
            for (int i = 0; i < 2; i++) {
                ends[i].draw(on.solid(), hang(pose, i == 0 ? 1 : -1, length[i]));
                ends[i].glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, flow(t, 36 + y / U)));
            }
        };
    }

    private static double number(double y, double z) {
        return (Math.rint(z / U / LAYER) + 1) * 15 + Math.rint(y / U / ROW) + 7;
    }

    /** How far a place on the band is from where it was hit. */
    private static double far(double u) {
        return Math.abs(ring(u - HIT));
    }

    private static double ring(double way) {
        return way - LONG * Math.rint(way / LONG);
    }

    /** The light at a distance from the hit: never dark, always moving outward, and every few seconds a strong pulse. */
    private static double flow(double t, double far) {
        double calm = 0.30 + 0.10 * Math.sin(far * 0.42 - t * Math.TAU / 2.5);
        double since = ((t - far / 19) % 3.6 + 3.6) % 3.6;
        double pulse = since < 0.18 ? since / 0.18 : Math.exp((0.18 - since) * 2.4);
        return Math.min(1, calm + 0.8 * pulse);
    }

    /** Up quickly, a moment of rest, and down again. */
    private static double lift(double t) {
        double up = Math.clamp(t / 0.45, 0, 1);
        double down = Math.clamp((t - 1.1) / 0.8, 0, 1);
        return up * up * (3 - 2 * up) * (1 - down * down * (3 - 2 * down));
    }

    /** Lays the flat strip around the head: x runs along it, y down and z to the head. */
    private static void around(double[] p, Place tied) {
        double u = p[0] / U + LONG / 2;
        u -= LONG * Math.floor(u / LONG);
        int side = Math.min(3, (int) (u / 19));
        double out = 9 - p[2] / U;
        double s = (u - side * 19 - 9.5) / 9.5 * out;
        p[0] = (side == 0 ? s : side == 1 ? out : side == 2 ? -s : -out) * U;
        p[2] = (side == 0 ? -out : side == 1 ? s : side == 2 ? out : -s) * U;
        tied.at(p);
    }

    /** An end of the silk. It starts under the knot, hangs over the hair and streams out behind a runner. */
    private static Voxels.Bend hang(Motion.Pose pose, int hand, double length) {
        double wave = pose.time * Math.TAU / 2.5 + pose.run * 8 + (hand > 0 ? 0 : 2.1);
        double wind = 0.30 + 0.80 * pose.speed * pose.speed + 0.6 * pose.swayZ + 0.9 * pose.fall + (hand > 0 ? 0 : 0.06);
        double angle = Math.clamp(wind - pose.nod, 0.26, 2.3);
        double high = 0.012 + 0.034 * pose.speed + 0.02 * pose.air;
        return p -> {
            double t = p[1] / U / length;
            double twist = hand * 0.25 * (1 - t) + (0.12 + 0.35 * pose.speed) * t * Math.sin(wave * 0.7 - t * 2.6);
            double wide = p[0] * Math.cos(twist) - p[2] * Math.sin(twist);
            double off = p[0] * Math.sin(twist) + p[2] * Math.cos(twist) + high * t * Math.sin(wave - t * 4.5);
            double lean = angle + 0.5 * (0.5 - t) * (1 - pose.speed);
            double down = p[1];
            p[0] = hand * (0.028 + 0.10 * t) + wide + pose.swayX * 1.1 * t + high * 0.5 * t * Math.sin(wave * 0.8 - t * 3);
            p[1] = -10.4 * U + down * Math.cos(lean) - off * Math.sin(lean) + pose.swayY * 0.5 * t;
            p[2] = 10.6 * U + down * Math.sin(lean) + off * Math.cos(lean);
        };
    }
}
