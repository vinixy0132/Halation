package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Headgear.Place;

/** Black cloth with thunderclouds that glow from inside, and lightning that runs through them. */
final class BandStorm {
    private static final double U = Voxels.UNIT;
    /** Where each bolt strikes, from 0 to 1 once around the head. The pictures in art/pixel/band_storm.py start there. */
    private static final double[] STRIKES = {52 / 304.0, 112 / 304.0, 20 / 304.0, 190 / 304.0, 262 / 304.0};
    /** Every second bolt can be seen from the front, and none comes twice in a row. */
    private static final int[] ORDER = {0, 3, 2, 1, 0, 4, 2, 3, 0, 1, 2, 4};
    private static final double EVERY = 3.6;
    /** The clouds light up for this long before the bolt breaks out of them. */
    private static final double BEFORE = 0.45;
    private static final int BLUE = 0xFF3A7BFF;

    private BandStorm() {
    }

    static Piece make(Dye dye, Paper paper) {
        int blue = dye.light(BLUE);
        Sculpt band = Sculpt.of("px-band-storm", dye, paper);
        Sculpt knot = Sculpt.of("px-band-storm-knot", dye, paper);
        Sculpt crawl = Sculpt.of("px-band-storm-crawl", dye, paper);
        Sculpt[] bolts = new Sculpt[STRIKES.length];
        for (int i = 0; i < bolts.length; i++) {
            bolts[i] = Sculpt.of("px-band-storm-bolt-" + i, dye, paper);
        }
        Sculpt[] ends = {Sculpt.of("px-band-storm-left", dye, paper), Sculpt.of("px-band-storm-right", dye, paper)};
        Sculpt[] veins = {Sculpt.of("px-band-storm-left-vein", dye, paper), Sculpt.of("px-band-storm-right-vein", dye, paper)};
        Place tied = new Place(0, -11.6 * U, 0).pitch(-0.07);
        Voxels.Bend cloth = p -> {
            p[1] += 11 * U;
            tied.at(p);
        };
        // A hair outside the lower clouds and inside the higher ones, so that a bolt goes behind those.
        Voxels.Bend above = p -> {
            p[0] *= 1.006;
            p[2] *= 1.006;
            cloth.at(p);
        };
        return (pose, on) -> {
            double t = pose.time;
            double wild = Math.clamp(0.6 * pose.speed + 0.8 * pose.fall, 0, 1);
            // Running adds to the clock, so that strikes come sooner but never jump.
            double clock = t + 0.6 * pose.run;
            long number = (long) Math.floor(clock / EVERY);
            int now = ORDER[(int) Math.floorMod(number, (long) ORDER.length)];
            double since = clock - number * EVERY - BEFORE;
            double strike = STRIKES[now];

            double before = 0.45 * smooth((since + BEFORE) / BEFORE) * Math.exp(-Math.max(0, since) * 1.6);
            // Far away in the clouds something glows now and then.
            double front = 0.30 * swell(t, 5.3, 1.7, 0);
            double left = 0.30 * swell(t, 6.1, 1.9, 2.2);
            double right = 0.30 * swell(t, 7.3, 1.8, 4.1);
            band.draw(on.solid(), cloth);
            knot.draw(on.solid(), cloth);
            band.glow(on.shine(), (argb, x, y, z) -> {
                double around = LivingBands.around(x, z);
                double lit = 0.10 + 0.05 * Math.sin(2 * Math.PI * (around * 2 - t * 0.09)) + 0.10 * wild;
                lit += front * LivingBands.near(around, 0.10, 0.10) + left * LivingBands.near(around, 0.38, 0.12)
                        + right * LivingBands.near(around, 0.87, 0.12);
                double gap = apart(around, strike);
                if (gap < 0.24) {
                    lit += LivingBands.near(around, strike, 0.09) * before + 0.4 * bolt(since, gap) * LivingBands.near(around, strike, 0.24);
                }
                return Colors.fade(argb, lit);
            });
            bolts[now].at(above);
            // Between two strikes the bolt is dark everywhere, so there is nothing to work out.
            boolean struck = since > 0 && since < 3;
            bolts[now].gleam(on.shine(), (argb, x, y, z) -> {
                if (!struck) {
                    return 0;
                }
                double gap = apart(LivingBands.around(x, z), strike);
                return cooled(blue, bolt(since, gap));
            });
            crawl.at(above);
            double[] ways = new double[3];
            for (int i = 0; i < ways.length; i++) {
                ways[i] = creep(t * 0.7 + i * 1.37) * 0.043 * (i == 1 ? -1 : 1) + i * 0.36;
            }
            crawl.gleam(on.shine(), (argb, x, y, z) -> {
                double around = LivingBands.around(x, z);
                double lit = 0;
                for (double way : ways) {
                    lit += LivingBands.near(around, way, 0.018 + 0.012 * wild);
                }
                return cooled(blue, lit * (0.6 + 0.3 * wild));
            });
            ends(pose, on, ends, veins, blue, now == 3 ? since : -1, wild);

            double[] at = place(strike);
            above.at(at);
            double flash = Math.exp(-Math.max(0, since) * 4.5) * smooth((since + 0.1) / 0.18);
            on.soft().billboard(Sprite.GLOW, at[0], at[1], at[2], 0.17, 0, Colors.fade(blue, 0.4 * flash));
        };
    }

    /** How far apart two places around the head are, at most one half. */
    private static double apart(double a, double b) {
        return Math.abs(((a - b) % 1 + 1.5) % 1 - 0.5);
    }

    private static double smooth(double x) {
        double k = Math.clamp(x, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** Slowly up and down again within long, once in every seconds. */
    private static double swell(double time, double every, double lasts, double offset) {
        double t = (time + offset) % every;
        return t < lasts ? Math.pow(Math.sin(Math.PI * t / lasts), 2) : 0;
    }

    /** Goes one step a unit of time, most of it at once, and then waits. */
    private static double creep(double time) {
        double whole = Math.floor(time);
        return whole + smooth((time - whole) * 1.5);
    }

    /** How bright a bolt is at a distance from where it struck. It runs out from there, and its light dies away slowly. */
    private static double bolt(double since, double gap) {
        double own = since - gap * 0.8;
        if (own <= 0) {
            return 0;
        }
        double after = Math.max(0, own - 0.16);
        return smooth(own / 0.10) * (0.62 * Math.exp(-after * 7) + 0.38 * Math.exp(-after * 1.3)) * (1 - smooth((own - 1.7) / 0.8));
    }

    /** White hot while it is bright. Its afterglow is blue, as white that only gets dimmer would look grey. */
    private static int cooled(int blue, double much) {
        if (much <= 0) {
            return 0;
        }
        return Colors.fade(Colors.mix(blue, Colors.WHITE, smooth((much - 0.25) / 0.5)), Math.min(1, much * 1.35));
    }

    /** The place on the band at this part of the way around the head. */
    private static double[] place(double around) {
        double a = 9.6 * U;
        double way = around * 4 % 4;
        int side = (int) way;
        double s = (way - side) * 2 * a - a;
        return new double[] {side == 0 ? s : side == 1 ? a : side == 2 ? -s : -a, -11 * U, side == 0 ? -a : side == 1 ? s : side == 2 ? a : -s};
    }

    /** The two ends hang from the knot and stream out in the wind, like {@link Headgear#streamers}. since is for the bolt at the knot. */
    private static void ends(Motion.Pose pose, Piece.Layers on, Sculpt[] ends, Sculpt[] veins, int blue, double since, double wild) {
        for (int i = 0; i < 2; i++) {
            int hand = i == 0 ? 1 : -1;
            double length = (i == 0 ? 17 : 14) * U;
            double wave = pose.time * (i == 0 ? 2.1 : 2.4) + pose.run * 9 + i * 1.9;
            double wind = 0.30 + 0.78 * pose.speed * pose.speed + 0.6 * pose.swayZ + 0.9 * pose.fall;
            // They hang from a head that nods, but never into it.
            double angle = Math.clamp(wind - pose.nod, 0.28, 2.3);
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            double high = 0.014 + 0.034 * pose.speed + 0.02 * pose.air;
            Voxels.Bend bend = p -> {
                double k = p[1] / length;
                double twist = hand * 0.25 * k + (0.12 + 0.35 * pose.speed) * k * Math.sin(wave * 0.7 - k * 2.6);
                double wide = p[0] * Math.cos(twist) - p[2] * Math.sin(twist);
                double off = p[0] * Math.sin(twist) + p[2] * Math.cos(twist) + high * k * Math.sin(wave - k * 4.5);
                double down = p[1];
                p[0] = hand * (0.032 + 0.085 * k) + wide + pose.swayX * 1.1 * k + high * 0.5 * k * Math.sin(wave * 0.8 - k * 3);
                p[1] = -10.3 * U + down * cos - off * sin + pose.swayY * 0.5 * k;
                p[2] = 10.1 * U + down * sin + off * cos;
            };
            ends[i].draw(on.solid(), bend);
            double far = swell(pose.time, 6.7, 1.8, i * 1.1);
            ends[i].glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.10 + 0.10 * wild + 0.3 * far + 0.9 * bolt(since, 0.12 + 0.25 * y / length)));
            veins[i].at(bend);
            double spark = creep(pose.time * 0.55 + i * 0.6) * 0.17 % 1.5 - 0.2;
            veins[i].gleam(on.shine(), (argb, x, y, z) -> {
                double k = y / length;
                double gap = 0.12 + 0.25 * k;
                double struck = bolt(since, gap);
                double near = Math.abs(k - spark) / (0.07 + 0.05 * wild);
                double small = near < 1 ? (0.5 + 0.5 * Math.cos(Math.PI * near)) * (0.55 + 0.4 * wild) : 0;
                return cooled(blue, Math.max(struck, small));
            });
        }
    }
}
