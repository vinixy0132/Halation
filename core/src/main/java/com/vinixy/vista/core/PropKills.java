package com.vinixy.vista.core;

import static com.vinixy.vista.core.NewKills.GOLDEN;
import static com.vinixy.vista.core.NewKills.QUARTER;
import static com.vinixy.vista.core.NewKills.front;
import static com.vinixy.vista.core.NewKills.tile;
import static com.vinixy.vista.core.NewKills.tones;
import static com.vinixy.vista.core.Scene.ease;
import static com.vinixy.vista.core.Scene.hold;
import static com.vinixy.vista.core.Scene.lerp;
import static com.vinixy.vista.core.Scene.out;
import static com.vinixy.vista.core.Scene.pop;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.PixelModel.Place;

/** The new kill effects that are staged with things: a chest, a heart, a loudspeaker, flowers and swords. */
final class PropKills {
    private PropKills() {
    }

    // ---- coin rain

    /** A treasure chest pops up, flies open and throws coins and gems that bounce and come to rest. */
    static void coinRain(Scene s, double t) {
        double end = 1 - ease(t, 2.62, 0.36);
        double facing = front(s);
        double open = 0.42;
        double shake = hold(t, 0.22, 0.05, open - 0.04, 0.05) * Math.sin(t * 70) * 0.05;
        double kick = Math.exp(-Math.max(0, t - open) * 7) * (t > open ? Math.sin((t - open) * 26) : 0);
        double squash = pop(t, 0, 0.26);
        double size = 0.066 * end;
        Place chest = Place.at(0, 0.004, 0, facing + shake, 0, shake * 0.8, size)
                .stretched(squash * (1 - 0.12 * kick), squash * (1 + 0.2 * kick), squash * (1 - 0.12 * kick));
        KillModels.CHEST.draw(s.solid, chest);
        double lid = 1.9 * pop(t, open, 0.35) + 0.08 * Math.max(0, shake * 20);
        KillModels.LID.draw(s.solid, chest.with(Place.at(0, 9.03, -6, 0, -lid, 0, 1)));
        double shine = hold(t, open, 0.12, 1.9, 0.6);
        s.light(Sprite.GLOW, 0, 0.75, 0, 1.25 * shine, 0, Colors.fade(0xFFFFC23C, 0.75 * shine));
        s.flash(t - open, 0, 0.8, 0, 2, 0.35, 0xFFFFE08A);
        for (int i = 0; i < 9; i++) {
            double a = i * GOLDEN + t * 0.3;
            double wide = 0.24 + 0.5 * s.rnd(i, 150);
            beam(s.glow, a, wide, 0.62, 1.5 + 1.2 * s.rnd(i, 151), Colors.fade(0xFFFFCE54, 0.28 * shine));
        }
        s.wave(t, 14, 0.4, 1.3, 0.13, 0.4, s.solid, 0xFF9C8462, 0xFF7C6549);
        for (int i = 0; i < 62; i++) {
            coin(s, t - open - 0.03 - 0.017 * i, i, end);
        }
    }

    /** A thin fan of light standing on a point. */
    private static void beam(Brush b, double a, double spread, double from, double length, int argb) {
        double x = Math.cos(a);
        double z = Math.sin(a);
        int none = Colors.fade(argb, 0);
        for (int side = -1; side <= 1; side += 2) {
            b.point(b.plain, x * 0.1, from, z * 0.1, 0.5, 0.5, argb);
            b.point(b.plain, x * 0.1 - z * 0.05 * side, from, z * 0.1 + x * 0.05 * side, 0.5, 0.5, argb);
            b.point(b.plain, x * spread - z * 0.16 * side, from + length, z * spread + x * 0.16 * side, 0.5, 0.5, none);
            b.point(b.plain, x * spread, from + length, z * spread, 0.5, 0.5, none);
        }
    }

    /** One piece of treasure: thrown up, two hops, then flat on the floor. */
    private static void coin(Scene s, double own, int i, double end) {
        if (own <= 0) {
            return;
        }
        boolean gem = i % 6 == 5;
        double rest = gem ? 0.1 : 0.022 + (i % 5) * 0.006;
        double up = 5.2 + 2.6 * s.rnd(i, 152);
        double g = 13;
        double y0 = 0.62;
        double first = (up + Math.sqrt(up * up + 2 * g * (y0 - rest))) / g;
        double hop = up * 0.34;
        double second = first + 2 * hop / g;
        double small = hop * 0.4;
        double still = second + 2 * small / g;
        double a = i * GOLDEN + 0.4 * s.rnd(i, 153);
        double speed = (0.95 + 1.15 * Math.sqrt(s.rnd(i, 154))) / first;
        double y = rest;
        double way = speed * Math.min(own, first);
        if (own < first) {
            y = y0 + up * own - g / 2 * own * own;
        } else if (own < second) {
            y = rest + hop * (own - first) - g / 2 * (own - first) * (own - first);
        } else if (own < still) {
            y = rest + small * (own - second) - g / 2 * (own - second) * (own - second);
        }
        way += speed * 0.45 * Math.clamp(own - first, 0, still - first);
        double x = Math.cos(a) * way;
        double z = Math.sin(a) * way;
        double left = Math.max(0, 1 - own / still);
        double size = Math.min(1, own * 9) * end;
        if (gem) {
            KillModels.GEMS[i / 6 % 4].draw(s.solid, Place.at(x, y, z, a + left * 9, left * 5, 1.1 * (1 - left)
                    + left * 7, 0.034 * size));
        } else {
            // Ends on a multiple of a half turn, so the coin lies flat.
            double tumble = QUARTER + left * Math.PI * (3 + i % 3);
            KillModels.COIN.draw(s.solid, Place.at(x, y, z, a * 3 + left * 4, tumble, 0, 0.037 * size));
        }
        double glint = Math.sin(own * 5 + i * 1.9) - 0.82;
        if (glint > 0 && i % 2 == 0) {
            s.light(Sprite.SPARK, x, y + 0.05, z, glint * 1.7 * end, 0.3, gem ? 0xFFE8FFFF : 0xFFFFF0B8);
        }
    }

    // ---- heartbreak

    static final double SPLIT = 1.28;
    static final double SHATTER = 1.68;

    /** A big heart beats twice, a crack runs down it, the halves lean apart and shatter into small hearts. */
    static void heartbreak(Scene s, double t) {
        double facing = front(s);
        double middle = 1.85;
        for (int i = 0; i < 2; i++) {
            double beat = t - 0.4 - i * 0.36;
            s.ring(beat, 0.03, 0.4, 2.2, 0.5, 0xFFFF4A6C);
            s.flash(beat, 0, middle, 0, 2.2, 0.35, 0xFFB02040);
        }
        if (t < SHATTER) {
            double beat = 0;
            for (int i = 0; i < 2; i++) {
                double p = t - 0.32 - i * 0.36;
                beat += p > 0 ? 0.2 * Math.exp(-p * 11) * Math.sin(Math.min(Math.PI, p * 26)) * 2.2 : 0;
            }
            double size = 0.096 * pop(t, 0, 0.3) * (1 + beat);
            double glow = beat * 0.4;
            double fear = hold(t, 0.98, 0.1, SPLIT, 0.05) * Math.sin(t * 90) * 0.02;
            double front = lerp(22, -2, ease(t, 0.98, 0.26));
            double fall = ease(t, SPLIT, 0.34);
            double p = (t - SPLIT) / (SHATTER - SPLIT);
            double tense = p > 0.75 ? (p - 0.75) * 4 : 0;
            Place all = Place.at(0, middle + 0.05 * Math.sin(t * 4), 0, facing + fear, 0, fear, size);
            for (int side = -1; side <= 1; side += 2) {
                Place half = all.with(Place.at(side * fall * 2.6, -8 - fall * 0.8, 0, side * fall * 0.25, 0,
                        -side * fall * 0.3, 1))
                        .with(Place.at(0, 8, 0, 0, 0, 0, 1 + 0.06 * tense));
                PixelModel m = side < 0 ? KillModels.HEART_LEFT : KillModels.HEART_RIGHT;
                m.draw(s.solid, half, null, (argb, x, y, z) -> {
                    boolean cracked = y > front - 9 && Math.abs(x - KillModels.crack((int) Math.floor(y + 9))) < 1.1;
                    int own = cracked ? Colors.mix(argb, 0xFF3A0818, 0.72) : argb;
                    return Colors.mix(own, Colors.WHITE, tense * 0.6 + glow);
                });
            }
            // A line of light runs along the crack while it opens.
            double bright = hold(t, 0.98, 0.05, 1.3, 0.3);
            for (int y = 0; y < 20 && bright > 0; y++) {
                if (y > front && y < front + 9) {
                    s.box(all.x(KillModels.crack(y), y - 8.5, 6.2), all.y(KillModels.crack(y), y - 8.5, 6.2),
                            all.z(KillModels.crack(y), y - 8.5, 6.2),
                            size * 1.2, size, size * 0.4, facing, 0, 0,
                                    Colors.fade(0xFFFFD0C0, bright * (1 - (y - front) / 9)), s.glow);
                }
            }
            return;
        }
        double own = t - SHATTER;
        s.flash(own, 0, middle, 0, 2.6, 0.4, 0xFFFF5A78);
        s.burst(own, 44, 0, middle, 0, 3, 3.6, 0.15, 0.9, s.solid, KillModels.RED[1], KillModels.RED[3],
                KillModels.RED[4], KillModels.RED[5]);
        for (int i = 0; i < 40; i++) {
            double h = 1 - 2 * (i + 0.5) / 40;
            double a = i * GOLDEN;
            double wide = Math.sqrt(1 - h * h);
            double far = (0.9 + 1.1 * s.rnd(i, 160)) * out(own, 0, 0.7);
            double x = Math.cos(a) * wide * (0.45 + far);
            double z = Math.sin(a) * wide * (0.45 + far);
            double y = middle + h * (0.6 + 0.7 * far) + 0.9 * own - 1.1 * own * own * s.rnd(i, 161);
            double size = (0.03 + 0.024 * s.rnd(i, 162)) * pop(own, 0, 0.2) * (1 - ease(own, 0.45 + 0.15 * s.rnd(i, 163),
                    0.3));
            if (size > 0) {
                KillModels.SMALL_HEART.draw(s.solid, Place.at(x, Math.max(0.15, y), z,
                        facing + 0.8 * Math.sin(own * 5 + i), 0, 0.5 * Math.sin(own * 4 + i * 2), size));
            }
        }
    }

    // ---- music

    static final double BEAT = 0.5;
    static final double BEAT_START = 0.3;

    /** How strongly the last beat still thumps, from 1 down to 0. */
    private static double thump(double t) {
        double since = t - BEAT_START;
        return since < 0 || since > 5 * BEAT ? 0 : Math.exp(-(since % BEAT) * 8);
    }

    /** A loudspeaker thumps inside a circle of equaliser bars and every beat blows out a few notes. */
    static void music(Scene s, double t) {
        int[] c = tones(s);
        double end = 1 - ease(t, 2.6, 0.36);
        double hit = thump(t) * end;
        double facing = front(s);
        double p = pop(t, 0, 0.3);
        double jump = 0.16 * Math.max(0, Math.sin(Math.min(Math.PI, (t - BEAT_START) % BEAT * 9))) * (t > BEAT_START
                ? end : 0);
        Place box = Place.at(0, 0.03 + jump * 0.5, 0, facing, 0, 0.05 * Math.sin((t - BEAT_START) * Math.TAU) * end,
                0.074 * p * end)
                .stretched(1 + 0.08 * hit, 1 - 0.1 * hit + jump * 0.3, 1 + 0.08 * hit);
        KillModels.SPEAKER.draw(s.solid, box, c);
        KillModels.WOOFER.draw(s.solid, box.with(Place.at(0, 8, 3.7 + 2.4 * hit, 0, 0, 0, 1)), c);
        KillModels.TWEETER.draw(s.solid, box.with(Place.at(0, 19, 3.7 + 1.3 * thump(t + BEAT / 2), 0, 0, 0, 1)), c);
        s.light(Sprite.GLOW, box.x(0, 8, 8), box.y(0, 8, 8), box.z(0, 8, 8), 0.9, 0, Colors.fade(s.color, 0.55 * hit));

        int bars = 28;
        for (int i = 0; i < bars; i++) {
            double a = Math.TAU * i / bars + facing;
            double in = pop(t, 0.05 + 0.012 * i, 0.25) * end;
            double wave = 0.5 + 0.5 * Math.sin(i * 1.35 + t * 7) * Math.cos(i * 0.6 - t * 4.3);
            double level = in * (1.4 + 3.2 * wave * wave + (2.5 + 5 * s.rnd(i + (int) ((t - BEAT_START) / BEAT + 1) * 31,
                    170)) * hit);
            double x = Math.sin(a) * 1.55;
            double z = Math.cos(a) * 1.55;
            double wide = Math.min(1, 2 * in);
            for (int k = 0; k < level && k < 10; k++) {
                double part = Math.min(1, level - k);
                s.box(x, 0.06 + k * 0.125, z, 0.2 * wide, 0.1 * part, 0.13 * wide, a, 0, 0, k > 6 ? 0xFFFFFFFF
                        : c[Math.min(6, 3 + k / 2)], k > 4 ? s.glow : s.solid);
            }
            double peak = 0.1 + Math.min(10, level + 0.4) * 0.125;
            s.box(x, peak, z, 0.2 * in, 0.035, 0.13 * in, a, 0, 0, 0xFFFFFFFF, s.solid);
            tile(s, Math.sin(a) * 1.8, 0.015, Math.cos(a) * 1.8, 0.1 * in, -a, Colors.fade(s.color, 0.2 + 0.7 * hit));
        }
        for (int beat = 0; beat < 5; beat++) {
            double own = t - BEAT_START - beat * BEAT;
            s.ring(own, 0.03 + beat * 0.002, 0.5, 2.5, 0.5, s.color);
            for (int i = 0; i < 4; i++) {
                int id = beat * 4 + i;
                double q = own / (1.15 + 0.3 * s.rnd(id, 171));
                if (q <= 0 || q >= 1) {
                    continue;
                }
                double a = facing + (i < 2 ? 1 : -1) * (0.9 + i % 2 * 1.1) + (s.rnd(id, 172) - 0.5) * 0.9 + q * 0.8;
                double r = 0.65 + 1.25 * out(q, 0, 1);
                double pulse = 1 + 0.25 * thump(t);
                double size = (0.034 + 0.014 * s.rnd(id, 173)) * pop(q, 0, 0.18) * (1 - ease(q, 0.75, 0.25)) * pulse * end;
                if (size > 0) {
                    double y = 1.2 + 2.1 * q + 0.14 * Math.sin(q * 9 + id);
                    KillModels.NOTES[id % 2].draw(s.solid, Place.at(Math.sin(a) * r, y, Math.cos(a) * r, facing
                            + 0.5 * Math.sin(q * 7 + id), 0,
                            0.3 * Math.sin(q * 8 + id), size), id % 3 == 0 ? KillModels.GOLD : c);
                    s.light(Sprite.GLOW, Math.sin(a) * r, y, Math.cos(a) * r, 0.42, 0,
                            Colors.fade(s.color, 0.35 * (1 - q) * end));
                }
            }
        }
    }

    // ---- roses

    /** Thorny vines wind upwards, roses open along them and let their petals go. */
    static void roses(Scene s, double t) {
        double wither = ease(t, 3.1, 0.45);
        int rose = 0;
        for (int v = 0; v < 3; v++) {
            int parts = 26;
            double grown = parts * ease(t, 0.02 + v * 0.08, 1.15);
            double[] a = new double[3];
            double[] b = new double[3];
            for (int i = 0; i < parts && i < grown; i++) {
                double tip = Math.min(1, grown - i);
                vine(s, v, i, a);
                vine(s, v, i + tip, b);
                double thick = lerp(0.12, 0.05, (double) i / parts) * Math.min(1, (grown - i) * 0.3) * (1 - wither);
                s.bar(a[0], a[1], a[2], b[0], b[1], b[2], thick, KillModels.GREEN[2 + (i + v) % 3], s.solid);
                double turn = i * 2.1 + v;
                if (i % 2 == 0) {
                    s.box(a[0] + Math.cos(turn) * thick * 0.75, a[1] + thick * 0.3, a[2] + Math.sin(turn) * thick * 0.75,
                            thick * 0.85, thick * 0.4,
                            thick * 0.4, -turn, 0, 0.5, KillModels.WOOD[5], s.solid);
                }
                if (i % 3 == 1) {
                    double leaf = 0.058 * pop(t, 0.05 + v * 0.08 + i * 0.042, 0.3) * (1 - wither);
                    if (leaf > 0) {
                        KillModels.LEAF.draw(s.solid, Place.at(a[0], a[1], a[2], turn, 1.0 + 0.15 * Math.sin(t * 3 + i),
                                0, leaf));
                    }
                }
                if (i > 6 && (i + v * 2) % 7 == 0 || i == parts - 1) {
                    double out = i == parts - 1 ? 0 : 0.1;
                    double start = 0.35 + i * 0.042 + v * 0.06;
                    rose(s, t, rose++, b[0] * (1 + out), b[1] + 0.05, b[2] * (1 + out), Math.atan2(b[0], b[2]),
                            i == parts - 1 ? 0.45 : 1.1,
                            start, (i == parts - 1 ? 1.35 : 1) * (1 - wither));
                }
            }
        }
        // Shoots creep over the floor.
        for (int i = 0; i < 6; i++) {
            double way = Math.TAU * i / 6 + 0.4;
            double x = Math.cos(way) * 0.5;
            double z = Math.sin(way) * 0.5;
            for (int k = 0; k < 5; k++) {
                double part = out(t, 0.1 + k * 0.09, 0.14);
                double next = way + 0.42 * (k + 1) * (i % 2 == 0 ? 1 : -1);
                double nx = x + Math.cos(next) * 0.27 * part;
                double nz = z + Math.sin(next) * 0.27 * part;
                if (part > 0) {
                    s.bar(x, 0.035, z, nx, 0.035, nz, (0.08 - k * 0.011) * (1 - wither), KillModels.GREEN[1 + k % 3],
                            s.solid);
                }
                if (k % 2 == 1) {
                    double leaf = 0.04 * pop(t, 0.2 + k * 0.09, 0.3) * (1 - wither);
                    if (leaf > 0) {
                        KillModels.LEAF.draw(s.solid, Place.at(x, 0.05, z, -next + (k == 1 ? 0.6 : 2.4), 1.25, 0, leaf));
                    }
                }
                x = nx;
                z = nz;
            }
        }
        for (int i = 0; i < 38; i++) {
            double own = t - 1.35 - 1.1 * s.rnd(i, 180);
            if (own <= 0) {
                continue;
            }
            double a = i * GOLDEN;
            double y0 = 0.8 + 1.7 * s.rnd(i, 181);
            double speed = 0.85 + 0.4 * s.rnd(i, 182);
            double land = y0 / speed;
            double go = Math.min(own, land);
            double r = 0.55 + 0.35 * s.rnd(i, 183) + 0.55 * go * s.rnd(i, 184);
            double swing = Math.sin(go * 4.5 + i);
            double size = 0.042 * pop(own, 0, 0.2) * (1 - ease(t, 3.15 + 0.1 * s.rnd(i, 185), 0.33));
            if (size > 0) {
                double loose = Math.min(1, (land - go) * 4);
                KillModels.PETAL.draw(s.solid, Place.at(Math.cos(a + go * 0.5) * r + 0.12 * swing * loose, 0.02
                        + i % 6 * 0.004 + y0 - speed * go,
                        Math.sin(a + go * 0.5) * r, a + go * 2, QUARTER + 0.7 * swing * loose,
                                0.6 * Math.cos(go * 4 + i) * loose, size));
            }
        }
    }

    /** A point on a vine; i counts its parts from the root. */
    private static void vine(Scene s, int v, double i, double[] at) {
        double p = i / 26;
        double a = Math.TAU * v / 3 + p * 5.2 + s.rnd(v, 186);
        double r = 0.72 - 0.3 * Math.sin(p * 2.6) + 0.16 * p + 0.05 * Math.sin(i * 1.3 + v);
        at[0] = Math.cos(a) * r;
        at[1] = p * (2.1 + 0.32 * v) + 0.04 * Math.sin(i * 0.9);
        at[2] = Math.sin(a) * r;
    }

    /** Three rings of petals around a bud. They stand upright while it is closed and fold outwards as it opens. */
    private static void rose(Scene s, double t, int id, double x, double y, double z, double yaw, double lean,
            double start, double size) {
        double grown = pop(t, start, 0.35) * size * 0.022;
        double open = ease(t, start + 0.15, 0.7);
        if (grown <= 0) {
            return;
        }
        Place at = Place.at(x, y, z, yaw, lean + 0.06 * Math.sin(t * 2.5 + id), 0, grown);
        for (int ring = 0; ring < 3; ring++) {
            int petals = 3 + ring;
            for (int i = 0; i < petals; i++) {
                double a = Math.TAU * i / petals + ring * 0.7 + 1.2 * (1 - open);
                double tilt = (0.12 + ring * 0.44) * (0.25 + 0.75 * open);
                Place petal = at.with(Place.at(0, 0, 0, a, tilt, 0, 1)).with(Place.at(0, 5.5 - ring * 0.7, 1.4
                        + ring * 1.3 * open, 0, 0, 0, 1));
                KillModels.ROSE[ring].draw(s.solid, petal);
            }
        }
        for (int i = 0; i < 3; i++) {
            Place green = at.with(Place.at(0, -1, 0, i * 2.1 + 0.4, 1.35, 0, 1.5));
            KillModels.LEAF.draw(s.solid, green);
        }
    }

    // ---- sword rain

    static final int SWORDS = 9;
    static final double BIG_FALL = 1.78;

    static double fall(int i) {
        return 0.68 + i * 0.105;
    }

    /** Swords of light form in a circle overhead, drop one after another, and a great one lands in the middle. */
    static void swordRain(Scene s, double t) {
        int[] c = tones(s);
        double glow = hold(t, 0, 0.35, 1.7, 0.3);
        s.glow.ground(Sprite.DOUBLE_RING, 0, 3.9, 0, 1.9 * out(t, 0, 0.4), t * 0.8, Colors.fade(s.color, 0.8 * glow));
        s.glow.ground(Sprite.DOUBLE_RING, 0, 0.03, 0, 1.9 * out(t, 0, 0.4), -t * 0.8, Colors.fade(s.color, 0.55 * glow));
        for (int i = 0; i <= SWORDS; i++) {
            boolean big = i == SWORDS;
            double drop = big ? BIG_FALL : fall(i);
            double formed = big ? 1.0 : 0.04 + i * 0.045;
            double own = t - drop;
            double a = Math.TAU * i / SWORDS + 0.35 * Math.min(t, drop);
            double r = big ? 0 : 1.4;
            double x = Math.cos(a) * r;
            double z = Math.sin(a) * r;
            double size = big ? 0.095 : 0.047;
            double top = big ? 2.35 : 2.3;
            double way = Math.clamp(own / 0.11, 0, 1);
            double lift = 0.28 * ease(own, -0.22, 0.2) * (1 - way);
            double sunk = big ? -0.42 : -0.2;
            double y = own < 0 ? top + lift + 0.05 * Math.sin(t * 5 + i) * ease(t, formed, 0.4)
                    : lerp(top + 0.28, sunk, way * way);
            double since = own - 0.11;
            // It quivers where it stuck.
            double quiver = since > 0 ? 0.16 * Math.exp(-since * 7) * Math.sin(since * 55) : 0;
            double lean = since > 0 && !big ? 0.1 : 0;
            double born = out(t, formed, 0.4);
            double leave = big ? 2.4 : 2.2 + 0.025 * i;
            double line = lerp(-3, 37, ease(t, leave, 0.4));
            if (born <= 0) {
                continue;
            }
            Place at = Place.at(x, y, z, -a + QUARTER, 0, 0, size).stretched(1, 1, 0.55)
                    .with(Place.at(0, 0, 0, 0, lean + quiver, quiver * 0.6, 1));
            if (line < 36) {
                sword(s, at, size, c, 36 - 37 * born, line, born * (1 - ease(t, leave, 0.4)), ease(t, formed + 0.35, 0.2));
            }
            if (own > 0 && own < 0.24) {
                // The streak it leaves in the air.
                double fade = 1 - own / 0.24;
                s.box(x, (y + top) / 2 + size * 14, z, size * 3 * fade, top - y + size * 20, size * 3 * fade, a, 0, 0,
                        Colors.fade(s.color, 0.5 * fade), s.glow);
            }
            if (since > 0) {
                impact(s, since, x, z, big, i, c);
            }
            for (int k = 0; k < (big ? 26 : 8); k++) {
                double p = (t - leave - 0.24 * s.rnd(i * 40 + k, 190)) / 0.34;
                if (p > 0 && p < 1) {
                    double py = 36 * s.rnd(i * 40 + k, 191);
                    double px = 5 * (s.rnd(i * 40 + k, 192) - 0.5);
                    double cube = size * 1.4 * (1 - p);
                    s.box(at.x(px, py, 0) + 0.1 * Math.sin(p * 5 + k), at.y(px, py, 0) + p * 1.3, at.z(px, py, 0), cube,
                            cube, cube, k + p, 0, 0,
                            c[4 + k % 3], k % 2 == 0 ? s.glow : s.solid);
                }
            }
        }
    }

    /** One sword of light, there from the row `shown` upwards and already dissolved below the row `line`. */
    private static void sword(Scene s, Place at, double size, int[] c, double shown, double line, double strength,
            double shine) {
        if (shown <= -1 && line <= -3) {
            KillModels.SWORD.draw(s.solid, at, c);
        } else {
            KillModels.SWORD_ROWS.draw(s.solid, at, c, (argb, px, py, pz) -> {
                double ragged = 2.5 * Noise.at((int) (px * 3 + 40) * 31 + (int) py * 7, 623);
                if (py < shown || py + ragged < line) {
                    return 0;
                }
                double hot = Math.max(1 - (py - shown) / 5, 1 - (py + ragged - line) / 5);
                return Colors.mix(argb, Colors.WHITE, Math.clamp(hot, 0, 0.9));
            });
        }
        // A thin skin of light around the blade.
        int skin = Colors.fade(s.color, 0.16 * strength * shine);
        KillModels.SWORD.draw(s.glow, at.stretched(1.35, 1.01, 2), c, (argb, px, py, pz) -> py > 25 ? 0 : skin);
        s.light(Sprite.GLOW, at.x(0, 14, 0), at.y(0, 14, 0), at.z(0, 14, 0), size * 13, 0,
                Colors.fade(s.color, 0.32 * strength));
    }

    private static void impact(Scene s, double since, double x, double z, boolean big, int id, int[] c) {
        double life = big ? 0.7 : 0.45;
        if (since < life) {
            double p = since / life;
            s.glow.ground(Sprite.RING, x, 0.035, z, (big ? 2.6 : 0.8) * out(p, 0, 1), 0, Colors.fade(s.color, 1 - p));
            s.flash(since, x, 0.25, z, big ? 1.7 : 0.6, 0.25, Colors.mix(s.color, Colors.WHITE, 0.5));
            for (int i = 0; i < (big ? 22 : 7); i++) {
                double a = i * GOLDEN + id;
                double r = (big ? 1.7 : 0.55) * out(p, 0, 1) * (0.5 + 0.5 * s.rnd(id * 30 + i, 193));
                double size = (big ? 0.13 : 0.075) * (1 - p) * (0.6 + s.rnd(id * 30 + i, 194));
                s.box(x + Math.cos(a) * r, 0.05 + (big ? 3 : 1.7) * p * (1 - p) * s.rnd(id * 30 + i, 195), z
                        + Math.sin(a) * r, size, size, size, a, p * 5, 0,
                        i % 3 == 0 ? c[5] : KillModels.SLATE[2 + i % 3], s.solid);
            }
        }
        // Slits of light where the floor was cut.
        double hold = hold(since, 0, 0.06, 2.45 - (big ? BIG_FALL : fall(id)), 0.4);
        for (int i = 0; i < (big ? 6 : 3); i++) {
            double a = i * Math.TAU / (big ? 6 : 3) + id * 1.7;
            double l = (big ? 0.95 : 0.34) * (0.7 + 0.5 * s.rnd(id * 9 + i, 196)) * hold;
            s.bar(x, 0.022, z, x + Math.cos(a) * l, 0.022, z + Math.sin(a) * l, (big ? 0.06 : 0.035) * hold,
                    Colors.fade(s.color, hold), s.glow);
        }
    }
}
