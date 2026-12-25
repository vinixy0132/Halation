package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Motes.Speck;

/** Paints the mark left on the floor by a jump. Everything stays low, so it never hides where you land. */
final class JumpEffects {
    static final double SECONDS = 1.05;

    /** Moon, sun, hourglass, water, key, drop, seeds and chest: plain signs that belong to no alphabet or emblem. */
    private static final Speck[] RUNES = {
        rune(".111.", "11...", "1....", "11...", ".111."),
        rune(".111.", "1...1", "1.1.1", "1...1", ".111."),
        rune("11111", ".1.1.", "..1..", ".1.1.", "11111"),
        rune(".1..1", "1.11.", ".....", ".1..1", "1.11."),
        rune(".11..", "1..1.", ".11..", ".1...", ".111."),
        rune("..1..", ".1.1.", "1...1", "1...1", ".111."),
        rune("1.1.1", ".....", "1.1.1", ".....", "1.1.1"),
        rune("11111", "1...1", "1.1.1", "1...1", "11111")};

    private JumpEffects() {
    }

    static void draw(Visuals.JumpStyle style, Scene s, double t) {
        switch (style) {
            case NONE -> {
            }
            case RING -> ring(s, t);
            case DOUBLE_RING -> doubleRing(s, t);
            case SQUARE -> square(s, t);
            case STAR -> star(s, t);
            case SHOCKWAVE -> shockwave(s, t);
            case PETALS -> petals(s, t);
            case FLAMES -> flames(s, t);
            case SNOW -> snow(s, t);
            case RUNES -> runes(s, t);
            case PIXELS -> pixels(s, t);
        }
    }

    private static Speck rune(String... rows) {
        return new Speck(0, rows);
    }

    // ---- shared pieces

    /** A flat bar on the floor from one point to another, with light around it. */
    private static void line(Scene s, double x0, double z0, double x1, double z1, double y, double thick, int argb) {
        s.bar(x0, y, z0, x1, y, z1, thick, argb, s.solid);
        s.bar(x0, y, z0, x1, y, z1, thick * 2.4, Colors.fade(argb, 0.25), s.glow);
    }

    /** A dashed circle. dash is how much of each part is filled. */
    private static void circle(Scene s, double r, double y, int parts, double dash, double turn, double thick,
            int... colors) {
        if (thick < 0.002) {
            return;
        }
        for (int i = 0; i < parts; i++) {
            double a = turn + Math.TAU * i / parts;
            double b = a + Math.TAU * dash / parts;
            line(s, Math.cos(a) * r, Math.sin(a) * r, Math.cos(b) * r, Math.sin(b) * r, y, thick, colors[i % colors.length]);
        }
    }

    private static void sprite(Scene s, Sprite sprite, double y, double size, double turn, int argb) {
        s.glow.ground(sprite, 0, y, 0, size, turn, argb);
    }

    // ---- the styles

    /** A bright circle runs out and knocks little blocks into the air. */
    private static void ring(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        double p = Math.clamp(t / 0.75, 0, 1);
        double r = Scene.lerp(0.25, 1.35, Scene.out(p, 0, 1));
        sprite(s, Sprite.RING, 0.025, r / 0.78, 0, Colors.fade(s.color, 1 - p * p));
        sprite(s, Sprite.GLOW, 0.02, 1.5, 0, Colors.fade(s.color, 0.35 * (1 - p)));
        circle(s, r * 0.82, 0.03, 16, 0.55, t * 1.6, 0.03 * (1 - p), c[3], c[4]);
        for (int i = 0; i < 26; i++) {
            double angle = Math.TAU * (i + 0.5 * s.rnd(i, 200)) / 26;
            double at = s.rnd(i, 201, 0.45, 1.3);
            // Each block hops when the circle passes it.
            double own = t - 0.75 * (1 - Math.cbrt(1 - (at - 0.25) / 1.1));
            double hop = own / s.rnd(i, 202, 0.36, 0.5);
            if (hop < 0 || hop > 1) {
                continue;
            }
            double size = 0.075 * Math.min(1, 6 * hop) * (1 - hop * hop);
            double far = at + 0.16 * hop;
            HitEffects.hot(s, Math.cos(angle) * far, size / 2 + s.rnd(i, 203, 0.5, 1.4) * hop * (1 - hop),
                    Math.sin(angle) * far, size, angle + own * 5, own * 6, c[2 + i % 3]);
        }
    }

    /** Two circles, and two dashed ones that turn against each other; one of them lifts off like a halo. */
    private static void doubleRing(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        double p = Math.clamp(t / 0.95, 0, 1);
        double r = Scene.lerp(0.25, 1.35, Scene.out(p, 0, 1));
        double turn = 1.8 * Scene.out(t, 0, 0.95);
        sprite(s, Sprite.DOUBLE_RING, 0.025, r / 0.82, turn, Colors.fade(s.color, 1 - p * p));
        sprite(s, Sprite.GLOW, 0.02, 1.4, 0, Colors.fade(s.color, 0.35 * (1 - p)));
        double thick = 0.05 * Scene.hold(t, 0, 0.08, 0.5, 0.45);
        circle(s, r * 0.84, 0.035, 12, 0.6, -turn * 1.3, thick, c[3], c[2]);
        double lift = Scene.ease(t, 0.1, 0.8);
        circle(s, r * 0.58 * (1 - 0.35 * lift), 0.04 + 0.75 * lift, 9, 0.7, turn * 1.8, thick * 0.9, c[4], c[3], c[3]);
        for (int i = 0; i < 18; i++) {
            double angle = i * 2.399963 + turn;
            double own = Math.clamp((t - s.rnd(i, 205, 0.05, 0.4)) / 0.5, 0, 1);
            double at = r * (i % 2 == 0 ? 0.84 : 0.58);
            HitEffects.hot(s, Math.cos(angle) * at, 0.04 + own * s.rnd(i, 206, 0.3, 0.9), Math.sin(angle) * at,
                    0.045 * Math.sin(Math.PI * own), 0, 0, c[2 + i % 3]);
        }
    }

    /** A frame with solid corners that snaps open, and tiles that pop up inside it. */
    private static void square(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        double open = Scene.pop(t, 0, 0.34);
        double gone = Scene.ease(t, 0.62, 0.36);
        double turn = Math.PI / 4 * (1 - Scene.out(t, 0, 0.4)) + 0.5 * gone;
        double half = Math.max(0.05, 0.98 * open + 0.2 * gone);
        // The sprite's square ends at 0.7 of its size.
        sprite(s, Sprite.SQUARE, 0.025, half * 0.86 / 0.7, -turn, Colors.fade(s.color, 1 - gone));
        sprite(s, Sprite.GLOW, 0.02, 1.5, 0, Colors.fade(s.color, 0.35 * (1 - Scene.ease(t, 0, 0.7))));
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        double thick = 0.07 * Scene.out(t, 0, 0.08) * (1 - gone);
        double leg = 0.34 * open;
        for (int corner = 0; corner < 4; corner++) {
            double sx = corner == 0 || corner == 3 ? 1 : -1;
            double sz = corner < 2 ? 1 : -1;
            for (int side = 0; side < 2; side++) {
                double ax = sx * half;
                double az = sz * half;
                double bx = side == 0 ? ax - sx * leg : ax;
                double bz = side == 1 ? az - sz * leg : az;
                line(s, ax * cos - az * sin, ax * sin + az * cos, bx * cos - bz * sin, bx * sin + bz * cos, 0.035, thick,
                        c[side == 0 ? 3 : 4]);
            }
            double jump = 0.5 * Math.sin(Math.PI * Math.clamp((t - 0.12) / 0.5, 0, 1));
            HitEffects.hot(s, (sx * cos - sz * sin) * half, 0.05 + jump, (sx * sin + sz * cos) * half,
                    0.09 * Scene.out(t, 0.05, 0.1) * (1 - gone), -turn + t * 4, 0, c[4]);
        }
        for (int gz = -2; gz <= 2; gz++) {
            for (int gx = -2; gx <= 2; gx++) {
                int ring = Math.max(Math.abs(gx), Math.abs(gz));
                double own = Math.clamp((t - 0.04 - 0.1 * ring) / 0.42, 0, 1);
                if ((gx + gz & 1) != 0 || own <= 0 || own >= 1) {
                    continue;
                }
                double x = gx * 0.31;
                double z = gz * 0.31;
                double size = 0.24 * Math.sin(Math.PI * Math.sqrt(own));
                double y = 0.02 + 0.16 * Math.sin(Math.PI * own);
                s.box(x * cos - z * sin, y, x * sin + z * cos, size, 0.03, size, -turn, 0, 0, c[1 + ring + (gx + 2) % 2],
                        s.solid);
            }
        }
    }

    /** A star opens on the floor and throws a small one from each tip. */
    private static void star(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        int[] bright = Motes.bright(s.color);
        double open = Scene.pop(t, 0, 0.35);
        double gone = Scene.ease(t, 0.55, 0.42);
        double turn = 0.9 * Scene.out(t, 0, 1);
        double size = 1.35 * open + 0.15 * gone;
        sprite(s, Sprite.STAR, 0.03, size, turn, Colors.fade(s.color, 1 - gone));
        sprite(s, Sprite.GLOW, 0.02, 1.5, 0, Colors.fade(s.color, 0.35 * (1 - Scene.ease(t, 0, 0.7))));
        for (int i = 0; i < 5; i++) {
            // The sprite's first tip points to -z.
            double angle = turn - Math.PI / 2 + Math.TAU * i / 5;
            double tip = size * 0.8;
            double own = t - 0.1 - 0.02 * i;
            double fly = Math.clamp(own / 0.75, 0, 1);
            double inner = angle + Math.PI / 5;
            line(s, Math.cos(inner) * 0.12 * open, Math.sin(inner) * 0.12 * open, Math.cos(inner) * size * 0.3,
                    Math.sin(inner) * size * 0.3, 0.035, 0.045 * (1 - gone) * Math.min(1, open), c[4]);
            if (own > 0 && fly < 1) {
                double far = tip + 0.3 * fly;
                double height = 0.12 + 2.6 * fly * (1 - fly) * 0.75;
                Motes.STAR.draw(s.solid, Math.cos(angle) * far, height, Math.sin(angle) * far,
                        0.032 * Scene.pop(own, 0, 0.16) * (1 - Scene.ease(fly, 0.7, 0.3)), own * 6 + i, 0,
                        0.2 * Math.sin(own * 8), bright);
                s.light(Sprite.GLOW, Math.cos(angle) * far, height, Math.sin(angle) * far, 0.22 * (1 - fly), 0,
                        Colors.fade(s.color, 0.5));
            }
        }
        for (int i = 0; i < 20; i++) {
            double angle = i * 2.399963;
            double own = Math.clamp((t - s.rnd(i, 210, 0, 0.3)) / 0.55, 0, 1);
            double far = 0.3 + s.rnd(i, 211) * 0.9;
            HitEffects.hot(s, Math.cos(angle) * far, 0.03 + 0.6 * s.rnd(i, 212) * own, Math.sin(angle) * far,
                    0.045 * Math.sin(Math.PI * own), 0, 0, c[3 + i % 3]);
        }
    }

    /** The floor itself heaves: rings of blocks rise and sink one after the other, with dust in front of them. */
    private static void shockwave(Scene s, double t) {
        int[] c = Pix.ramp(Colors.mix(s.color, 0xFF8E8A92, 0.45) & 0xFFFFFF, 6);
        double front = Scene.out(t, 0, 0.8);
        sprite(s, Sprite.RING, 0.025, (0.25 + 1.25 * front) / 0.78, 0,
                Colors.fade(s.color, 0.8 * (1 - Scene.ease(t, 0.2, 0.55))));
        for (int ring = 0; ring < 5; ring++) {
            int count = 8 + ring * 5;
            double r = 0.38 + ring * 0.235;
            for (int i = 0; i < count; i++) {
                int id = ring * 40 + i;
                double own = (t - 0.02 - ring * 0.07 - 0.03 * s.rnd(id, 220)) / 0.4;
                if (own <= 0 || own >= 1) {
                    continue;
                }
                double angle = Math.TAU * (i + 0.5 * (ring % 2)) / count;
                double tall = (0.2 - ring * 0.018) * s.rnd(id, 221, 0.6, 1.2) * Math.sin(Math.PI * Math.sqrt(own));
                double wide = s.rnd(id, 222, 0.14, 0.19) * Math.min(1, 5 * (1 - own));
                double x = Math.cos(angle) * r;
                double z = Math.sin(angle) * r;
                // Leaning outwards, as if pushed from the middle.
                s.box(x, tall / 2, z, wide, tall, wide, -angle, 0, -0.35 * Math.sin(Math.PI * own), c[1 + id % 3], s.solid);
                s.box(x, tall + 0.012, z, wide * 0.8, 0.024, wide * 0.8, -angle, 0, -0.35 * Math.sin(Math.PI * own), c[4],
                        s.solid);
            }
        }
        for (int i = 0; i < 18; i++) {
            double angle = Math.TAU * (i + 0.7 * s.rnd(i, 223)) / 18;
            double own = Math.clamp((t - 0.04 * s.rnd(i, 224)) / 0.75, 0, 1);
            double far = 0.3 + 1.15 * Scene.out(own, 0, 1) * s.rnd(i, 225, 0.8, 1.05);
            double size = 0.17 * s.rnd(i, 226, 0.6, 1) * Math.sin(Math.PI * Math.pow(own, 0.45));
            s.cube(Math.cos(angle) * far, 0.06 + 0.22 * own, Math.sin(angle) * far, size, angle + own, own,
                    Colors.mix(c[4], 0xFFD8D4CC, 0.6));
        }
        s.burst(t, 16, 0, 0.05, 0, 1.7, 3.6, 0.07, 0.85, s.solid, c[1], c[2], c[4]);
        s.cracks(t, 6, 0.95, 0.035, 0.9, c[0], s.solid);
    }

    /** A gust whirls petals up and lets them sail away. */
    private static void petals(Scene s, double t) {
        for (int i = 0; i < 46; i++) {
            double own = t - 0.12 * s.rnd(i, 230);
            double life = s.rnd(i, 231, 0.75, 0.93);
            if (own < 0 || own > life) {
                continue;
            }
            double out = Scene.out(own, 0, 0.8);
            double angle = i * 2.399963 + 2.6 * out;
            double r = 0.18 + s.rnd(i, 232, 0.35, 1.15) * out;
            double high = s.rnd(i, 233, 0.1, 0.62);
            double y = 0.05 + high * 3.4 * out * Math.max(0, 1 - own / life * 0.95) + 0.04 * Math.sin(own * 9 + i);
            double size = s.rnd(i, 234, 0.024, 0.035) * Math.min(1, own * 9) * Math.min(1, (life - own) * 6);
            Motes.PETAL.draw(s.solid, Math.cos(angle) * r, Math.max(0.03, y), Math.sin(angle) * r, size,
                    -angle + 1.2 * Math.sin(own * 5 + i), -1.2 + own * 4 * s.rnd(i, 235), i,
                    i % 3 == 0 ? Motes.PALE : Motes.BLOSSOM);
        }
        for (int i = 0; i < 5; i++) {
            double angle = Math.TAU * i / 5 + 1.6 * Scene.out(t, 0, 0.7);
            double r = 0.3 + 0.62 * Scene.out(t, 0, 0.55);
            double size = 0.032 * Scene.pop(t, 0.03 * i, 0.22) * (1 - Scene.ease(t, 0.7 + 0.03 * i, 0.2));
            Motes.FLOWER.draw(s.solid, Math.cos(angle) * r, 0.045 + 0.3 * Math.sin(Math.PI * Math.clamp(t / 0.6, 0, 1)),
                    Math.sin(angle) * r, size, -angle, -Math.PI / 2 + 0.7 * Math.sin(Math.PI * Math.clamp(t / 0.6, 0, 1)),
                    t * 4, Motes.BLOSSOM);
        }
        sprite(s, Sprite.RING, 0.025, (0.2 + 1.1 * Scene.out(t, 0, 0.7)) / 0.78, 0,
                Colors.fade(Motes.BLOSSOM[2], 0.5 * (1 - Scene.ease(t, 0.1, 0.6))));
    }

    /** Fire runs outwards in a circle and dies down to glowing crumbs. */
    private static void flames(Scene s, double t) {
        double fade = 1 - Scene.ease(t, 0.3, 0.6);
        sprite(s, Sprite.GLOW, 0.02, 1.9, 0, Colors.fade(Motes.FIRE[2], 0.6 * fade * Scene.out(t, 0, 0.1)));
        for (int wave = 0; wave < 2; wave++) {
            int count = wave == 0 ? 9 : 5;
            for (int i = 0; i < count; i++) {
                double own = t - 0.02 - wave * 0.13 - 0.05 * s.rnd(i + wave * 20, 240);
                double life = s.rnd(i + wave * 20, 241, 0.55, 0.78);
                if (own < 0 || own > life) {
                    continue;
                }
                double angle = Math.TAU * (i + 0.5 * s.rnd(i + wave * 20, 242)) / count;
                double r = 0.25 + (wave == 0 ? 0.9 : 0.5) * Scene.out(own, 0, 0.7);
                double tall = s.rnd(i + wave * 20, 243, 0.65, 1.1) * Scene.pop(own, 0, 0.16)
                        * (1 - Scene.ease(own, life * 0.35, life * 0.65));
                Speck frame = Motes.FLAMES[(int) (own * 15 + i) % 3];
                double size = 0.066 * tall;
                double x = Math.cos(angle) * r;
                double z = Math.sin(angle) * r;
                for (int k = 0; k < 2; k++) {
                    // Two crossed pictures, so there is a flame from every side.
                    frame.draw(s.solid, x, frame.height * size / 2 + 0.01, z, size, angle + k * Math.PI / 2, 0, 0,
                            Motes.FIRE);
                }
                s.light(Sprite.GLOW, x, size * 4, z, size * 8, 0, Colors.fade(Motes.FIRE[2], 0.35));
            }
        }
        for (int i = 0; i < 24; i++) {
            double angle = i * 2.399963;
            double r = 0.2 + 0.95 * Math.sqrt(s.rnd(i, 244));
            double glow = Scene.hold(t, 0.25 * r, 0.06, 0.5 + 0.2 * s.rnd(i, 245), 0.25);
            double size = s.rnd(i, 246, 0.07, 0.15) * glow;
            s.box(Math.cos(angle) * r, 0.012 + 0.0006 * i, Math.sin(angle) * r, size, 0.02, size, 0, 0, 0,
                    i % 3 == 0 ? Motes.FIRE[2] : 0xFF2A1A1C, s.solid);
            double rise = Math.clamp((t - s.rnd(i, 247, 0.05, 0.45)) / 0.5, 0, 1);
            HitEffects.hot(s, Math.cos(angle) * r + 0.06 * Math.sin(t * 12 + i), 0.1 + 0.9 * rise * s.rnd(i, 248, 0.5, 1),
                    Math.sin(angle) * r, 0.05 * Math.sin(Math.PI * rise), 0, 0, Motes.FIRE[4 - (int) (rise * 2.9)]);
        }
    }

    /** Frost draws a large flake on the floor, square by square, while snow is thrown up. */
    private static void snow(Scene s, double t) {
        for (int k = 0; k <= 13; k++) {
            for (int arm = 0; arm < 4; arm++) {
                frost(s, t, arm, k, 0);
                // Side branches, longest in the middle of an arm.
                int start = k <= 4 ? 4 : k <= 9 ? 8 : 12;
                int reach = k - start;
                if (reach > 0 && reach <= (start == 8 ? 3 : 1)) {
                    frost(s, t, arm, k, reach);
                    frost(s, t, arm, k, -reach);
                }
                if (k > 0 && k < 8) {
                    frost(s, t, arm, k, k);
                }
                if (k == 6 || k == 7) {
                    frost(s, t, arm, k, 4);
                    frost(s, t, arm, 4, k);
                }
            }
        }
        for (int i = 0; i < 16; i++) {
            double angle = i * 2.399963;
            double own = Math.clamp((t - 0.03 * s.rnd(i, 250)) / 0.6, 0, 1);
            double far = 0.2 + 0.85 * Scene.out(own, 0, 1) * s.rnd(i, 251, 0.6, 1.1);
            double size = 0.17 * s.rnd(i, 252, 0.6, 1) * Math.sin(Math.PI * Math.pow(own, 0.4));
            s.cube(Math.cos(angle) * far, 0.05 + 0.25 * own, Math.sin(angle) * far, size, angle + own, own,
                    Motes.FROST[2 + i % 3]);
        }
        for (int i = 0; i < 12; i++) {
            double angle = i * 2.399963 + 1;
            double own = t - 0.04 - 0.1 * s.rnd(i, 253);
            double far = 0.25 + 0.75 * Scene.out(own, 0, 0.6) * s.rnd(i, 254, 0.6, 1.2);
            double y = 0.1 + s.rnd(i, 255, 0.6, 1.1) * Scene.out(own, 0, 0.45) - 0.55 * Math.max(0, own - 0.25);
            double size = s.rnd(i, 256, 0.02, 0.033) * Scene.pop(own, 0, 0.18) * (1 - Scene.ease(t, 0.68 + 0.02 * i, 0.12));
            Motes.FLAKE.draw(s.solid, Math.cos(angle) * far, y, Math.sin(angle) * far, size, i + own * 2,
                    0.3 * Math.sin(own * 5 + i), own * 2, Motes.ICE);
        }
        sprite(s, Sprite.GLOW, 0.02, 1.5, 0, Colors.fade(Motes.FROST[1], 0.4 * (1 - Scene.ease(t, 0.1, 0.7))));
    }

    /** One square of the frost flake: along an arm and across it. */
    private static void frost(Scene s, double t, int arm, int along, int across) {
        double cell = 0.092;
        double start = 0.028 * (along + 0.5 * Math.abs(across));
        double size = cell * 0.98 * Scene.pop(t, start, 0.12) * (1 - Scene.ease(t, 0.62 + 0.4 * start, 0.22));
        double x = (arm == 0 ? along : arm == 1 ? -across : arm == 2 ? -along : across) * cell;
        double z = (arm == 0 ? across : arm == 1 ? along : arm == 2 ? -across : -along) * cell;
        int tone = along + Math.abs(across);
        s.box(x, 0.016, z, size, 0.03, size, 0, 0, 0, Motes.FROST[tone < 4 ? 4 : tone % 3 == 0 ? 1 : tone % 2 == 0 ? 2 : 3],
                s.solid);
    }

    /** A seal draws itself, its signs light up one after the other, turn and rise away. */
    private static void runes(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        double gone = Scene.ease(t, 0.66, 0.34);
        double turn = 0.5 * t + 1.2 * Scene.out(t, 0, 0.6) + 1.5 * gone * gone;
        double r = 1.18 * (1 + 0.08 * gone);
        double thick = 0.035 * (1 - gone);
        sprite(s, Sprite.GLOW, 0.02, 1.8, 0, Colors.fade(s.color, 0.45 * Scene.hold(t, 0, 0.25, 0.5, 0.4)));
        seal(s, t, r, 40, 1, turn, thick, c[3]);
        seal(s, t - 0.05, r * 0.66, 28, -1, turn, thick * 0.8, c[2]);
        circle(s, r * 1.09, 0.03, 24, 0.3, -turn * 0.7, thick * 0.9 * Scene.out(t, 0.2, 0.15), c[2]);
        // Two squares make the eight-pointed star in the middle.
        for (int i = 0; i < 8; i++) {
            double a = -turn * 1.4 + Math.TAU * i / 8;
            double b = a + Math.TAU / 4;
            double drawn = Scene.out(t, 0.1 + 0.02 * i, 0.16);
            double ax = Math.cos(a) * r * 0.62;
            double az = Math.sin(a) * r * 0.62;
            if (drawn > 0) {
                line(s, ax, az, Scene.lerp(ax, Math.cos(b) * r * 0.62, drawn), Scene.lerp(az, Math.sin(b) * r * 0.62, drawn),
                        0.03 + 0.001 * i, thick * 0.7, c[i % 2 == 0 ? 2 : 3]);
            }
        }
        for (int i = 0; i < 8; i++) {
            double lit = t - 0.1 - 0.045 * i;
            if (lit < 0) {
                continue;
            }
            double angle = turn + Math.TAU * i / 8;
            double far = r * 0.83;
            double up = Scene.ease(t, 0.5 + 0.03 * i, 0.4);
            double y = 0.04 + 0.7 * up * up;
            double size = 0.052 * Scene.pop(lit, 0, 0.14) * (1 - Scene.ease(t, 0.72 + 0.03 * i, 0.12));
            // White when it lights up, then the chosen colour. It stands up while it rises.
            int color = Colors.mix(c[5], c[3], lit / 0.25);
            double yaw = Math.atan2(-Math.cos(angle), -Math.sin(angle));
            double pitch = -Math.PI / 2 * (1 - 0.8 * up);
            RUNES[i].draw(s.solid, Math.cos(angle) * far, y, Math.sin(angle) * far, size, yaw, pitch, 0, 0, color);
            RUNES[i].draw(s.glow, Math.cos(angle) * far, y + 0.012, Math.sin(angle) * far, size * 1.12, yaw, pitch, 0, 0,
                    Colors.fade(s.color, 0.6));
            s.glow.ground(Sprite.GLOW, Math.cos(angle) * far, 0.035, Math.sin(angle) * far, 0.3, 0,
                    Colors.fade(s.color, 0.8 * Math.max(0.2, 1 - lit * 4) * (1 - gone)));
        }
        for (int i = 0; i < 16; i++) {
            double angle = i * 2.399963 + turn;
            double own = Math.clamp((t - s.rnd(i, 260, 0.2, 0.6)) / 0.4, 0, 1);
            double far = r * s.rnd(i, 261, 0.3, 1);
            HitEffects.hot(s, Math.cos(angle) * far, 0.04 + 0.7 * own, Math.sin(angle) * far,
                    0.035 * Math.sin(Math.PI * own), 0, 0, c[3 + i % 2]);
        }
    }

    /** A circle that is drawn from two sides until it closes. */
    private static void seal(Scene s, double t, double r, int parts, int way, double turn, double thick, int argb) {
        double drawn = Scene.out(t, 0, 0.24) * parts / 2;
        for (int i = 0; i < parts; i++) {
            double full = Math.clamp(drawn - i % (parts / 2), 0, 1);
            double a = way * (turn + Math.TAU * i / parts);
            double b = a + way * Math.TAU * full / parts;
            if (full > 0 && thick > 0.002) {
                line(s, Math.cos(a) * r, Math.sin(a) * r, Math.cos(b) * r, Math.sin(b) * r, 0.03, thick, argb);
            }
        }
    }

    /** Squares of the floor turn over in a wave that runs outwards. */
    private static void pixels(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        double cell = 0.2;
        for (int gz = -6; gz <= 6; gz++) {
            for (int gx = -6; gx <= 6; gx++) {
                double far = Math.hypot(gx, gz);
                int id = (gz + 6) * 13 + gx + 6;
                if (far > 6.3) {
                    continue;
                }
                double start = 0.055 * far + 0.03 * s.rnd(id, 270);
                double flip = Math.clamp((t - start) / 0.3, 0, 1);
                if (flip <= 0) {
                    continue;
                }
                double gone = Scene.ease(t, start + 0.34 + 0.14 * s.rnd(id, 271), 0.14);
                double turn = Math.PI * Scene.ease(flip, 0, 1);
                double size = cell * (0.35 + 0.57 * Scene.out(flip, 0, 0.5)) * (1 - gone);
                double y = 0.016 + Math.sin(turn) * (cell / 2 + 0.16);
                // The side that shows first is dark, the other one bright.
                boolean over = flip > 0.5;
                int tone = (gx + gz & 1) == 0 ? 3 : 2;
                int color = c[over ? Math.min(5, tone + (s.rnd(id, 272) > 0.82 ? 2 : 0)) : tone - 1];
                double way = far == 0 ? 0 : Math.atan2(gx, gz);
                // Snapped to the four directions, so the squares stay on their grid.
                way = Math.round(way / (Math.PI / 2)) * Math.PI / 2;
                s.box(gx * cell, y, gz * cell, size, 0.028, size, way, turn, 0, color, s.solid);
                if (over && flip < 1) {
                    s.glow.ground(Sprite.GLOW, gx * cell, y + 0.03, gz * cell, cell * 0.9, 0,
                            Colors.fade(s.color, 0.5 * (1 - flip)));
                }
            }
        }
        for (int i = 0; i < 14; i++) {
            double angle = i * 2.399963;
            double far = s.rnd(i, 273, 0.2, 1.15);
            double own = Math.clamp((t - 0.05 - far * 0.28) / 0.5, 0, 1);
            double size = Math.ceil(3 * (1 - own)) / 3 * 0.07;
            if (own > 0 && own < 1) {
                HitEffects.hot(s, Math.cos(angle) * far, 0.05 + 2.2 * own * (1 - own) * s.rnd(i, 274, 0.6, 1.2),
                        Math.sin(angle) * far, size, 0, 0, c[3 + i % 3]);
            }
        }
    }
}
