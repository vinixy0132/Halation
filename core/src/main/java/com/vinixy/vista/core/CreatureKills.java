package com.vinixy.vista.core;

import static com.vinixy.vista.core.NewKills.GOLDEN;
import static com.vinixy.vista.core.NewKills.QUARTER;
import static com.vinixy.vista.core.NewKills.blot;
import static com.vinixy.vista.core.NewKills.figure;
import static com.vinixy.vista.core.NewKills.front;
import static com.vinixy.vista.core.NewKills.puffs;
import static com.vinixy.vista.core.Scene.ease;
import static com.vinixy.vista.core.Scene.hold;
import static com.vinixy.vista.core.Scene.lerp;
import static com.vinixy.vista.core.Scene.out;
import static com.vinixy.vista.core.Scene.pop;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.KillModels.Figure;
import com.vinixy.vista.core.PixelModel.Place;

/** The new kill effects with something alive in them, or at least with a face. */
final class CreatureKills {
    private CreatureKills() {
    }

    // ---- butterflies

    /** The body comes apart into butterflies that climb in a spiral and scatter. */
    static void butterflies(Scene s, double t) {
        Place body = figure(s, 0, 1, 1);
        // What is left of the body flakes away under the swarm, from the head down.
        double line = lerp(38, -6, ease(t, 0, 0.75));
        if (t < 0.8) {
            for (int i = 0; i < Figure.COUNT; i++) {
                double over = Figure.Y[i] + 6 * s.rnd(i, 130) - line;
                if (over < 0) {
                    // Patches in the colours of the wings, so the body already looks like a sleeping swarm.
                    int patch = (Figure.X[i] + Figure.Y[i] / 4) / 4 * 5 + (Figure.Y[i] + Figure.X[i] / 3) / 4 * 7
                            + Figure.Z[i] / 4;
                    int[] ramp = KillModels.PATCHES[(patch * 3 + patch / 5) % 5];
                    int tone = (Figure.Y[i] + Figure.X[i] / 3) % 4 == 0 ? 0 : 2 + (int) (s.rnd(i, 131) * 2.4);
                    Figure.cell(s.solid, body, i, 0, over > -3 ? ramp[6] : ramp[tone]);
                }
            }
        }
        int count = 37;
        double[] now = new double[3];
        double[] next = new double[3];
        for (int i = 0; i < count; i++) {
            double top = 1 - (i + 0.5) / count;
            double start = 0.05 + (1 - top) * 0.5 + 0.12 * s.rnd(i, 132);
            double own = t - start;
            if (own < -0.12) {
                continue;
            }
            fly(s, i, top, own, now);
            fly(s, i, top, own + 0.03, next);
            double big = 0.026 + 0.016 * s.rnd(i, 133);
            double end = 2.75 + 0.35 * s.rnd(i, 134);
            double size = big * pop(own, -0.12, 0.3) * (1 - ease(t, end, 0.3));
            if (size <= 0) {
                continue;
            }
            double yaw = Math.atan2(next[0] - now[0], next[2] - now[2]);
            double beat = own * (7.5 + 2.5 * s.rnd(i, 135)) * Math.TAU * 0.62 + i;
            // Quick strokes, then a short glide with the wings held up.
            double glide = Math.max(0, Math.sin(own * 3.1 + i * 1.7) - 0.55);
            double flap = lerp(0.35 + 0.85 * Math.sin(beat), 0.75, Math.min(1, glide * 2.5));
            double bob = -0.05 * Math.sin(beat - 0.6) * Math.min(1, Math.max(0, own) * 3);
            Place at = Place.at(now[0], now[1] + bob, now[2], yaw, -0.55 + 0.2 * Math.cos(beat),
                    0.35 * Math.sin(own * 4 + i), size);
            PixelModel wing = KillModels.WINGS[(i * 3 + i / 7) % 5];
            for (int side = -1; side <= 1; side += 2) {
                // The picture lies flat with its upper edge towards the head, then the wing is folded up.
                Place on = at.with(Place.at(side * 0.4, 0, 0, 0, 0, side * flap, 1))
                        .with(Place.at(0, 0, 0, 0, QUARTER, 0, 1)).stretched(side, 1, 1);
                wing.draw(s.solid, on);
            }
            KillModels.BUTTERFLY.draw(s.solid, at.stretched(1.7, 1.7, 1));
            if (i % 2 == 0 && own > 0.1) {
                for (int k = 1; k < 4; k++) {
                    fly(s, i, top, own - k * 0.07, next);
                    double dust = 0.035 * (1 - k / 5.0) * size / big;
                    s.box(next[0], next[1] - 0.05 * k, next[2], dust, dust, dust, k + own * 5, 0.6, 0,
                            KillModels.SPARKLE[(i / 2 + k) % 4], s.glow);
                }
            }
        }
    }

    /** Where butterfly i is, own seconds after it left the body. top is how high on the body it sat. */
    private static void fly(Scene s, int i, double top, double own, double[] at) {
        double go = Math.max(0, own);
        double a = i * GOLDEN + 0.35 * go + 2.6 * go * go / (0.6 + go) * (0.8 + 0.4 * s.rnd(i, 136));
        double wide = top > 0.75 ? 0.24 : 0.36;
        double leave = Math.max(0, go - 1.3 - 0.5 * s.rnd(i, 137));
        double r = wide + (0.55 + 0.75 * s.rnd(i, 138)) * (1 - Math.exp(-go * 1.8)) + leave * leave * 1.5;
        r += 0.1 * Math.sin(go * 6 + i * 2) * Math.min(1, go * 2);
        at[0] = Math.cos(a) * r;
        at[1] = top * s.height * 0.95 + (0.5 + 0.75 * s.rnd(i, 139)) * go * (0.5 + 0.35 * go)
                + 0.09 * Math.sin(go * 7 + i) * Math.min(1, go);
        at[2] = Math.sin(a) * r;
    }

    // ---- bats

    /** A dark cloud bursts and a colony of bats swirls out of it. */
    static void bats(Scene s, double t) {
        puffs(s, t, 19, 0.55, 0.75, 1.2, 0.62, 0.85, KillModels.DUSK);
        puffs(s, t - 0.1, 11, 0, 1.5, 0.3, 0.4, 0.9, KillModels.DUSK);
        s.burst(t, 18, 0, 1, 0, 4.2, 3.4, 0.12, 1.1, s.solid, 0xFF1D1628, 0xFF574070, 0xFF8C3E64);
        s.flash(t, 0, 1, 0, 1.7, 0.35, 0xFFB04CFF);
        s.ring(t, 0.03, 0.3, 2.4, 0.5, 0xFF8A4CE0);
        double[] now = new double[3];
        double[] next = new double[3];
        for (int i = 0; i < 18; i++) {
            double own = t - 0.1 - 0.026 * i;
            if (own <= 0) {
                continue;
            }
            swirl(s, i, own, now);
            swirl(s, i, own + 0.03, next);
            double size = (i == 0 ? 0.06 : 0.03 + 0.014 * s.rnd(i, 140)) * pop(own, 0, 0.3) * (1
                    - ease(t, 2.25 + 0.2 * s.rnd(i, 141), 0.35));
            if (size <= 0) {
                continue;
            }
            double dx = next[0] - now[0];
            double dz = next[2] - now[2];
            double beat = own * (i == 0 ? 3.4 : 4.6 + 1.6 * s.rnd(i, 142)) * Math.TAU + i;
            double stroke = Math.sin(beat);
            Place at = Place.at(now[0], now[1] - stroke * size * 2.2, now[2], Math.atan2(dx, dz),
                    -0.3 * Math.atan2(next[1] - now[1], Math.hypot(dx, dz)) - 0.1, -0.35 * Math.cos(own * 3 + i), size);
            KillModels.BAT.draw(s.solid, at.stretched(1.25, 1.25, 1.25));
            for (int side = -1; side <= 1; side += 2) {
                // The hand follows the arm a little later, which gives the beat its whip.
                double arm = 0.15 + 0.75 * stroke;
                double hand = -0.2 + 0.75 * Math.sin(beat - 1.1);
                Place shoulder = at.with(Place.at(side * 2.2, 1.4, 0, side * 0.15, 0, side * arm, 1));
                Place wrist = shoulder.with(Place.at(side * 6.98, 0, 0, side * 0.25, 0, side * hand, 0.94));
                Place flat = Place.at(0, 0, 0, 0, QUARTER - 0.35, 0, 1).stretched(side, 1, 1);
                KillModels.BAT_ARM.draw(s.solid, shoulder.with(flat));
                KillModels.BAT_HAND.draw(s.solid, wrist.with(flat));
            }
            for (int k = 1; k < 5 && i % 2 == 0; k++) {
                swirl(s, i, Math.max(0, own - k * 0.06), next);
                double puff = size * (5 - k) * 0.75;
                s.box(next[0], next[1], next[2], puff, puff, puff, k + i, 0.5, 0, k % 2 == 0 ? 0xFF3E2D52 : 0xFF2B2038,
                        s.solid);
            }
        }
    }

    private static void swirl(Scene s, int i, double own, double[] at) {
        double turn = i % 3 == 0 ? -1 : 1;
        double a = i * GOLDEN + turn * (3.4 * own + 0.5 * Math.sin(own * 2.4 + i));
        double r = 0.25 + (i == 0 ? 0.6 : 0.95 + 0.7 * s.rnd(i, 143)) * out(own, 0, 1.1) + Math.max(0, own - 1.2) * 1.3;
        at[0] = Math.cos(a) * r + 0.12 * Math.sin(own * 9 + i * 3);
        at[1] = 1 + (i == 0 ? 1.1 : 1.35 * s.rnd(i, 144) - 0.35) * out(own, 0, 0.8) + own * (0.35 + 0.35 * s.rnd(i, 145))
                + 0.14 * Math.sin(own * 6 + i * 2);
        at[2] = Math.sin(a) * r + 0.12 * Math.cos(own * 8 + i);
    }

    // ---- skull

    static final double BONES = 2.12;

    /** A skull climbs out of green smoke, laughs, flares its eyes and falls to pieces. */
    static void skull(Scene s, double t) {
        puffs(s, t, 34, 0, 1.15, 1, 0.75, 1.4, KillModels.MURK);
        puffs(s, t - 0.7, 24, 0, 1.6, 0.4, 0.55, 1.8, KillModels.MURK);
        s.glow.ground(Sprite.GLOW, 0, 0.03, 0, 2.6, 0, Colors.fade(0xFF4CFF7A, 0.45 * hold(t, 0, 0.3, 2.2, 0.5)));
        double facing = front(s);
        double rise = ease(t, 0.12, 0.72);
        double[] laughs = {0.92, 1.16, 1.4, 1.64};
        double jaw = 0;
        for (double at : laughs) {
            double p = (t - at) / 0.24;
            jaw = Math.max(jaw, p > 0 && p < 1 ? Math.sin(Math.PI * Math.pow(p, 0.7)) : 0);
        }
        double roar = ease(t, 1.86, 0.14);
        double gape = Math.max(jaw * 0.42, roar * 0.62);
        double size = 0.108 * lerp(0.45, 1, rise) * pop(t, 0.08, 0.3) * (1 + 0.1 * roar);
        double y = lerp(-0.5, 1.62, rise) + 0.1 * jaw + 0.06 * Math.sin(t * 3);
        double shake = roar * Math.sin(t * 80) * 0.025;
        Place head = Place.at(0, y, 0, facing + shake + 0.14 * Math.sin(t * 2.4), -0.05 - gape * 0.45,
                0.07 * Math.sin(t * 7) * jaw, size);
        double flare = 0.6 + 0.25 * jaw + 0.75 * roar;
        if (t < BONES) {
            KillModels.SKULL.draw(s.solid, head);
            KillModels.JAW.draw(s.solid, head.with(Place.at(0, 1.4, -4, 0, gape * 1.3, 0, 1)));
            double lit = ease(t, 0.55, 0.25) * flare;
            for (int side = -1; side <= 1; side += 2) {
                eye(s, t, head, side * 4.1, lit, size, facing);
            }
            s.light(Sprite.GLOW, head.x(0, -0.5, 5), head.y(0, -0.5, 5), head.z(0, -0.5, 5), 1.2 * gape, 0,
                    Colors.fade(0xFF3CE86A, 0.7 * gape));
            return;
        }
        double own = t - BONES;
        s.flash(own, 0, 1.9, 0, 2.7, 0.4, 0xFF7CFF9A);
        s.ring(own, 0.04, 0.4, 2.7, 0.5, 0xFF5CFF7E);
        // Every few sides of the model become a cube of the same colour that flies away from the middle.
        Place whole = Place.at(0, 1.62, 0, facing, 0, 0, 0.115);
        PixelModel m = KillModels.SKULL;
        int step = Math.max(1, m.sides() / 210);
        for (int i = 0; i < m.sides(); i += step) {
            double mx = m.middle(i, 0);
            double my = m.middle(i, 1);
            double mz = m.middle(i, 2);
            double fast = 1 + 2.1 * s.rnd(i, 200);
            double p = out(own, 0, 0.9);
            double x = whole.x(mx, my, mz);
            double z = whole.z(mx, my, mz);
            double h = whole.y(mx, my, mz) + (my - 5) * 0.12 * fast * p + 1.2 * own - 4.2 * own * own;
            double cube = 0.115 * (0.8 + 0.8 * s.rnd(i, 201)) * (1 - ease(own, 0.35 + 0.15 * s.rnd(i, 202), 0.36));
            s.box(x * (1 + 0.85 * fast * p), Math.max(cube / 2, h), z * (1 + 0.85 * fast * p), cube, cube, cube, i
                    + own * 6 * s.rnd(i, 203), own * 5, 0,
                    m.color(i, null), s.solid);
        }
        for (int i = 0; i < 14; i++) {
            double a = i * GOLDEN;
            double size2 = 0.1 * (1 - ease(own, 0.2, 0.6));
            s.box(Math.cos(a) * own * 1.6, 1.9 + own * (0.8 + 1.8 * s.rnd(i, 204)), Math.sin(a) * own * 1.6, size2,
                    size2, size2, a, a, 0, 0xFF7CFFA0, s.glow);
        }
    }

    /** A flame made of squares that burns in an eye socket and licks upwards. */
    private static void eye(Scene s, double t, Place head, double x, double lit, double size, double yaw) {
        if (lit <= 0) {
            return;
        }
        for (int i = 0; i < 9; i++) {
            double p = (i / 9.0 + t * 1.9) % 1;
            double w = size * (i == 0 ? 2.4 : 2.3 * (1 - p)) * Math.min(1.3, lit);
            double up = i == 0 ? 0 : p * 5.5 * lit;
            double side = i == 0 ? 0 : Math.sin(i * 2.1 + t * 9) * 0.9 * p;
            double out = 5.2 + (i == 0 ? 0 : p * 5 * Math.min(1, lit));
            s.box(head.x(x + side, 6.9 + up, out), head.y(x + side, 6.9 + up, out), head.z(x + side, 6.9 + up, out), w,
                    w, w * 0.5, yaw, 0, 0,
                    i == 0 ? 0xFFD6FFB0 : i % 3 == 0 ? 0xFF24A848 : p < 0.35 ? 0xFF9CFF86 : 0xFF3FDC6A, i % 3 == 0
                            && i > 0 ? s.glow : s.solid);
        }
        s.light(Sprite.GLOW, head.x(x, 7, 9.5), head.y(x, 7, 9.5), head.z(x, 7, 9.5), size * 5.5 * lit, 0,
                Colors.fade(0xFF2CD860, 0.36 * Math.min(1, lit)));
    }

    // ---- slime

    static final double LANDED = 0.34;
    static final double BURST = 1.36;

    /** A huge slime drops in, wobbles, holds its breath and bursts into small ones that hop away. */
    static void slime(Scene s, double t) {
        double facing = front(s);
        if (t < BURST) {
            double fall = Math.clamp(t / LANDED, 0, 1);
            double y = 4.4 * (1 - fall * fall);
            double since = t - LANDED;
            double tall = 1 + 0.2 * fall;
            if (since > 0) {
                tall = 1 - 0.55 * Math.exp(-since * 4.2) * Math.cos(since * 15) * Math.min(1, since * 18 + 0.4);
                double hold = ease(t, 1.02, 0.24);
                tall = lerp(tall, 0.72, hold) + 0.5 * ease(t, BURST - 0.08, 0.08);
            }
            double wide = 1 / Math.sqrt(Math.max(0.3, tall)) + 0.25 * ease(t, BURST - 0.08, 0.08);
            jelly(s, 0, y, 0, facing, 0.118 * Math.min(1, t * 12), wide, tall, since > 0 ? 0.08 * Math.sin(since * 21)
                    * Math.exp(-since * 3) : 0);
            double shadow = 1.3 * fall * wide;
            s.box(0, 0.012, 0, shadow, 0.02, shadow, facing, 0, 0, 0xFF22381F, s.solid);
            goo(s, since, 26, 0.35, 2.4, 0.13, 0.9);
        } else {
            double own = t - BURST;
            goo(s, own, 60, 0.9, 3.4, 0.17, 1.1);
            s.flash(own, 0, 0.9, 0, 2.1, 0.3, 0xFF9CFF5A);
            for (int i = 0; i < 9; i++) {
                small(s, own, i);
            }
        }
        if (t > LANDED) {
            s.ring(t - LANDED, 0.03, 0.5, 2.4, 0.45, 0xFF8CE85A);
            blot(s, facing, 0.115 * out(t, LANDED, 0.25) * (1 + 0.22 * out(t, BURST, 0.3)) * (1 - ease(t, 2.2, 0.38)),
                    KillModels.GOO);
        }
    }

    /** Drops thrown out in a flat crown. */
    private static void goo(Scene s, double own, int count, double y, double speed, double size, double life) {
        s.burst(own, count, 0, y, 0, speed, 3.2, size, life, s.solid, KillModels.GOO[2], KillModels.GOO[4],
                KillModels.GOO[5], KillModels.GOO[3]);
    }

    /** One small slime: three hops outwards, each lower, then it melts. */
    private static void small(Scene s, double own, int i) {
        double hop = 0.3 + 0.07 * s.rnd(i, 250);
        double a = Math.TAU * i / 9 + 0.4 * s.rnd(i, 251);
        int n = (int) (own / hop);
        double p = own / hop - n;
        double high = (0.95 + 0.5 * s.rnd(i, 252)) * Math.pow(0.55, n);
        double y = 4 * high * p * (1 - p) + (n == 0 ? 0.5 * (1 - p) : 0);
        double r = 0.4 + 1.75 * (1 - Math.pow(0.62, own / hop)) * (0.8 + 0.4 * s.rnd(i, 253));
        double squash = Math.exp(-Math.min(p, 1 - p) * hop * 38);
        double tall = 1.12 - 0.5 * squash;
        double size = (0.03 + 0.013 * s.rnd(i, 254)) * (1 - ease(own, 0.8 + 0.1 * s.rnd(i, 255), 0.32));
        jelly(s, Math.cos(a) * r, y, Math.sin(a) * r, QUARTER - a, size, 1 / Math.sqrt(tall), tall, 0);
    }

    private static void jelly(Scene s, double x, double y, double z, double yaw, double size, double wide, double tall,
            double lean) {
        if (size <= 0.001) {
            return;
        }
        Place at = Place.at(x, y + 0.004, z, yaw, lean, lean * 0.6, size).stretched(wide, tall, wide);
        KillModels.SLIME_SHELL.draw(s.solid, at);
        // The core lags behind the skin.
        KillModels.SLIME_CORE.draw(s.solid, at.with(Place.at(0, 0, 0, 0, lean * 1.5, 0, 1)));
        KillModels.SLIME_SKIN.draw(s.glow, at, null, (argb, px, py, pz) -> Colors.fade(argb, 0.34));
    }
}
