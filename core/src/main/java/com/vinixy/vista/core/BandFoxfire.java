package com.vinixy.vista.core;

import com.vinixy.vista.core.Headgear.Place;

/** Kitsunebi: a black band in cold blue flames that never burns away. */
final class BandFoxfire {
    private static final double U = Voxels.UNIT;
    /** From the middle of the head to the outside of the cloth, and from there to the knot along the cloth. */
    private static final double WALL = 9.5 * U;
    private static final double KNOT = 4 * WALL;
    private static final double HEM = -13.5 * U;
    private static final double LONG = 19 * U;
    /** How many flames wander along the hem on each side of the head. */
    private static final int SIDE = 5;
    private static final int[] KIND = {0, 2, 1, 3, 2};
    /** The part of a flame's time in which it burns. */
    private static final double BURN = 0.87;
    private static final double GUST = 5.6;

    private BandFoxfire() {
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt band = Sculpt.of("px-foxfire-band", dye, paper);
        Sculpt knot = Sculpt.of("px-foxfire-knot", dye, paper);
        Sculpt[] tails = {Sculpt.of("px-foxfire-left", dye, paper), Sculpt.of("px-foxfire-right", dye, paper)};
        Sculpt[] tongues = new Sculpt[4];
        for (int i = 0; i < tongues.length; i++) {
            tongues[i] = Sculpt.of("px-foxfire-flame-" + i, dye, paper);
        }
        Place tied = new Place(0, -11.6 * U, 0).pitch(-0.07);
        return (pose, on) -> {
            double t = pose.time;
            band.draw(on.solid(), p -> seat(p, tied));
            band.glow(on.shine(), (argb, x, y, z) -> {
                double s = back(x, z);
                double edge = Math.clamp((-11.6 * U - y) / U, 0, 1) * (0.6 + 0.4 * Math.sin(s / U * 0.5 - t * 2.3));
                return Colors.fade(argb, Math.max(edge, ember(t, s / U + (x > 0 ? 0 : 90), y / U + 11) + 0.6 * gust(t, s)));
            });
            knot.draw(on.solid(), p -> seat(p, tied));
            knot.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.6 + 0.3 * Math.sin(t * 1.3 - 8) + 0.4 * gust(t, KNOT)));
            for (int i = 0; i < 2 * SIDE; i++) {
                tongue(pose, on, tongues[KIND[i / 2]], tied, i);
            }
            for (int i = 0; i < 2; i++) {
                tail(pose, on, tails[i], i == 0 ? 1 : -1);
            }
        };
    }

    private static void seat(double[] p, Place tied) {
        p[1] += 11 * U;
        tied.at(p);
    }

    /** How far a place on the band is from the middle of the forehead, along the cloth on its side of the head. */
    private static double back(double x, double z) {
        double side = Math.abs(x);
        return Math.abs(z) >= side ? z < 0 ? side : KNOT - side : 2 * WALL + z;
    }

    /** Every few seconds the fire flares up on the forehead and that runs to the back and out into the ends. */
    private static double gust(double t, double s) {
        double front = (t % GUST / 1.9 * 80 - 12) * U;
        double d = Math.abs(s - front) / (9 * U);
        return d > 1 ? 0 : 0.5 + 0.5 * Math.cos(Math.PI * d);
    }

    /** From a way along the cloth and a distance from it to a place at the head. */
    private static void around(double[] p, double s, double y, double off, int hand) {
        double out = WALL + off;
        double x = s < WALL ? s : s < 3 * WALL ? out : KNOT - s;
        double z = s < WALL ? -out : s < 3 * WALL ? s - 2 * WALL : out;
        p[0] = hand * x;
        p[1] = y;
        p[2] = z;
    }

    /** How much the threads glow at a place in units. The warm places wander slowly to the back and breathe. */
    private static double ember(double t, double along, double down) {
        double a = Math.sin(along * 0.42 - t * 0.55 + 1.1 * down) + Math.sin(along * 0.23 - t * 0.31 - 0.7 * down + 2);
        double breath = 0.8 + 0.2 * Math.sin(t * 1.9 + along * 0.2);
        return Math.clamp((a - 0.45) / 1.1, 0, 1) * breath;
    }

    private static void tongue(Motion.Pose pose, Piece.Layers on, Sculpt flame, Place tied, int i) {
        int hand = i % 2 == 0 ? 1 : -1;
        double t = pose.time;
        double life = (t * 0.085 + pose.run * 0.10 + (i / 2 + (hand > 0 ? 0 : 0.45)) / SIDE) % 1;
        // At the knot it goes out and slips back to the forehead inside the cloth, so that nothing ever jumps.
        double s0 = (1.5 + 35 * (life < BURN ? life / BURN : (1 - life) / (1 - BURN))) * U;
        double part = Math.clamp(Math.min(life / 0.07, (BURN - life) / 0.09), 0, 1);
        double born = part * part * (3 - 2 * part);
        double tall = born * (0.42 + 0.10 * Math.min(1, life * 3) + 0.08 * Math.sin(t * 4.7 + i * 2.1) + 0.06 * Math.sin(t * 7.9 + i * 4.3)
                + 0.18 * gust(t, s0)) * (1 - 0.18 * pose.speed);
        double wide = 0.55 + 0.45 * born;
        double lean = 0.30 + 0.95 * pose.speed + 0.5 * pose.swayZ - hand * 1.2 * pose.swayX;
        flame.mirrored(hand < 0).draw(on.solid(), p -> {
            double up = -p[1];
            double free = Math.max(0, up / U - 1);
            double sway = 0.055 * free * Math.sin(t * 5.3 - free * 0.95 + i * 1.7);
            double s = s0 + p[0] * wide + (lean * free * free * 0.16 + sway) * U * tall;
            double off = born * (0.25 * U - p[2] + 0.02 * free * U) - 0.25 * U;
            s = Math.clamp(s, 0, KNOT);
            // Bent around a corner its pieces would cut through the cloth there.
            double corner = Math.min(Math.abs(s - WALL), Math.abs(s - 3 * WALL)) / U;
            off += born * 0.65 * U * Math.max(0, 1 - corner / 2.0);
            around(p, s, HEM + 0.9 * U - up * tall, off, hand);
            seat(p, tied);
        });
        flame.glow(on.shine(), (argb, x, y, z) -> argb);
    }

    private static void tail(Motion.Pose pose, Piece.Layers on, Sculpt end, int hand) {
        double wave = pose.time * 2.6 + pose.run * 9 + (hand > 0 ? 0 : 1.9);
        // Their weight keeps them below the knot, only a fall lifts them above it.
        double wind = 0.34 + 0.78 * pose.speed * pose.speed + 0.6 * pose.swayZ + 0.9 * pose.fall;
        double angle = Math.clamp(wind - pose.nod, 0.3, 2.3);
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double high = 0.012 + 0.034 * pose.speed + 0.02 * pose.air;
        double t = pose.time;
        end.draw(on.solid(), p -> {
            double down = p[1] / LONG;
            double twist = (0.1 + 0.35 * pose.speed) * down * Math.sin(wave * 0.7 - down * 2.6);
            double side = p[0] * Math.cos(twist) - p[2] * Math.sin(twist);
            double off = p[0] * Math.sin(twist) + p[2] * Math.cos(twist) + high * down * Math.sin(wave - down * 4.5);
            // The burning tip flickers faster than cloth moves.
            double lick = Math.max(0, down - 0.55);
            side += 0.05 * lick * Math.sin(t * 6.1 - down * 9 + hand);
            double run = p[1];
            p[0] = hand * (0.05 + 0.09 * down) + side + pose.swayX * 1.1 * down + high * 0.5 * down * Math.sin(wave * 0.8 - down * 3);
            p[1] = -11.1 * U + run * cos - off * sin + pose.swayY * 0.5 * down;
            p[2] = 10.6 * U + run * sin + off * cos;
        });
        end.glow(on.shine(), (argb, x, y, z) -> {
            double down = y / U;
            double burning = Math.clamp((down - 5.5) / 1.5, 0, 1) * (0.94 + 0.06 * Math.sin(t * 3.1 - down * 0.5 + hand));
            return Colors.fade(argb, Math.max(burning, ember(t, 38 + down + 90 * hand, x / U) + 0.6 * gust(t, KNOT + y)));
        });
    }
}
