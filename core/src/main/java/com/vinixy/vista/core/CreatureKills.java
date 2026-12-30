package com.vinixy.vista.core;

import static com.vinixy.vista.core.NewKills.GOLDEN;
import static com.vinixy.vista.core.NewKills.QUARTER;
import static com.vinixy.vista.core.NewKills.blot;
import static com.vinixy.vista.core.NewKills.front;
import static com.vinixy.vista.core.NewKills.puffs;
import static com.vinixy.vista.core.Scene.ease;
import static com.vinixy.vista.core.Scene.hold;
import static com.vinixy.vista.core.Scene.lerp;
import static com.vinixy.vista.core.Scene.out;
import static com.vinixy.vista.core.Scene.pop;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.PixelModel.Place;

/** The new kill effects with something alive in them, or at least with a face. */
final class CreatureKills {
    private CreatureKills() {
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
