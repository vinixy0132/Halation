package com.vinixy.vista.core;

import com.vinixy.vista.core.ClassicKit.Spot;

/** The rebuilt kill effects that hit hard: lightning, blades, explosions, ice, a shockwave, fire and a meteor. */
final class ClassicBlasts {
    static final int[] BLOOD = {0xFF3D0716, 0xFF5F0A1C, 0xFF860F22, 0xFFAF1628, 0xFFD62A33, 0xFFF0504A, 0xFFFF9A86};
    private static final int[] ICE = {0xFF2F6FB0, 0xFF4B93CC, 0xFF6FB4E2, 0xFF98D0F0, 0xFFBFE6F8, 0xFFE2F6FD, 0xFFFFFFFF};
    private static final int[] COLD = Pix.ramp(0x5E7086, 7);
    private static final int[] CLOTH = Pix.ramp(0x7A7F8C, 7);

    private ClassicBlasts() {
    }

    // ---- lightning

    static void lightning(Scene s, double t) {
        int blue = 0xFF6FB4FF;
        ClassicKit.scorch(s, t - 0.02, 1.25, 2.36, 0xFF8FD0FF);
        ClassicKit.bolt(s, t, 0, 0, 11, 0.1, 0.42, blue, 1);
        ClassicKit.bolt(s, t - 0.35, 0.12, -0.08, 11, 0.075, 0.5, 0xFF9A8CFF, 2);
        ClassicKit.flash(s, t, 0, 0.8, 0, 2.6, 0.28, 0xFFD8ECFF);
        ClassicKit.flash(s, t - 0.35, 0, 0.6, 0, 1.9, 0.25, 0xFFCFD0FF);
        for (int k = 0; k < 2; k++) {
            double own = t - 0.35 * k;
            if (own > 0 && own < 0.5) {
                double r = Scene.lerp(0.3, 2.7 - 0.5 * k, Scene.out(own, 0, 0.5));
                double left = 1 - own / 0.5;
                ClassicKit.arcs(s, 28, r, 0.1 * left, 0.1 * left, 0.06, 0.1 * k, s.solid, 0xFFFFFFFF, 0xFFCDE6FF);
                ClassicKit.arcs(s, 28, r, 0.32 * left, 0.16 * left, 0.06, 0.1 * k, s.glow, Colors.fade(blue, 0.5 * left));
            }
        }
        // Veins of light stay burnt into the floor and dim.
        double dim = 1 - Scene.ease(t, 0.5, 1.4);
        if (t < 1.95) {
            ClassicKit.cracks(s, t, 9, 2.6, 0.13, 1.95, 0.032, 0xFF1D2740, s.solid);
            ClassicKit.cracks(s, t, 9, 2.6, 0.08, 1.95, 0.042, Colors.fade(0xFFBFE2FF, 0.95 * dim), s.glow);
            ClassicKit.cracks(s, t, 9, 2.6, 0.3, 1.95, 0.037, Colors.fade(blue, 0.35 * dim), s.glow);
        }
        for (int i = 0; i < 9; i++) {
            crawl(s, t, i, blue);
        }
        ClassicKit.rubble(s, t - 0.02, 22, 0.4, 0.4, 1.1, 3.6, 5.5, 0.09, 1.3, 0xFFFFE66B, 0xFFFFFFFF, 0xFFA9D6FF);
        for (int i = 0; i < 9; i++) {
            double own = (t - 0.5 - 0.09 * i) / 1.05;
            if (own > 0 && own < 1) {
                double a = i * 2.399963;
                double r = 0.42 * Math.sqrt(s.rnd(i, 120)) + 0.2 * own;
                ClassicKit.puff(s, Math.cos(a) * r, 0.15 + 1.7 * own, Math.sin(a) * r,
                        0.36 * Math.sin(Math.PI * Math.pow(own, 0.6)), a + own, ClassicKit.SMOKE);
            }
        }
    }

    /** A spark that jumps along the floor and finds a new way many times a second. */
    private static void crawl(Scene s, double t, int i, int argb) {
        int step = (int) (t * 16);
        double life = 1.75;
        int key = i * 61 + step * 13;
        if (t > life || s.rnd(key, 121) < 0.25 + 0.55 * t / life) {
            return;
        }
        double a = Math.TAU * i / 9 + s.rnd(key, 122);
        double r = 0.25 + 1.2 * s.rnd(key, 123);
        double x = Math.cos(a) * r;
        double z = Math.sin(a) * r;
        double y = 0.05;
        double thick = 0.035 * (1 - 0.5 * t / life);
        for (int k = 0; k < 5; k++) {
            a += (s.rnd(key + k, 124) - 0.5) * 2.4;
            double nx = x + Math.cos(a) * 0.2;
            double nz = z + Math.sin(a) * 0.2;
            double ny = k == 4 ? 0.04 : 0.05 + 0.3 * s.rnd(key + k, 125);
            s.bar(x, y, z, nx, ny, nz, thick, 0xFFF4FBFF, s.solid);
            s.bar(x, y, z, nx, ny, nz, thick * 3.4, Colors.fade(argb, 0.55), s.glow);
            x = nx;
            y = ny;
            z = nz;
        }
        s.light(Atlas.Sprite.GLOW, x, y, z, 0.3, 0, Colors.fade(argb, 0.7));
    }

    // ---- blood

    static void blood(Scene s, double t) {
        pool(s, t - 0.62, 1.35, 2.18);
        slash(s, t, 0.62, 1);
        slash(s, t - 0.2, -0.62, -1);
        spray(s, t - 0.1, 44, 0, 1);
        spray(s, t - 0.3, 56, 100, -1);
        ClassicKit.flash(s, t - 0.06, 0, 1, 0, 1.1, 0.22, 0xFFFF5A4A);
        ClassicKit.flash(s, t - 0.26, 0, 1, 0, 1.3, 0.25, 0xFFFF5A4A);
        // A red mist hangs where the cuts crossed.
        for (int i = 0; i < 12; i++) {
            double own = (t - 0.2 - 0.02 * i) / 0.75;
            if (own > 0 && own < 1) {
                double a = i * 2.399963;
                double r = 0.55 * Scene.out(own, 0, 1);
                double size = 0.17 * Math.sin(Math.PI * Math.pow(own, 0.5));
                s.box(Math.cos(a) * r, 0.8 + 0.7 * s.rnd(i, 126) - 0.35 * own * own, Math.sin(a) * r, size, size, size,
                        a + own * 2, own, 0, ClassicKit.tone(BLOOD, 0.3 + 0.5 * s.rnd(i, 127)), s.solid);
            }
        }
        for (int i = 0; i < 12; i++) {
            leap(s, t - 0.85 - 0.068 * i, i);
        }
    }

    /** A drop jumps out of the pool, falls back in and sends a ripple over it. */
    private static void leap(Scene s, double t, int i) {
        double air = 0.34 + 0.16 * s.rnd(i, 138);
        double a = i * 2.399963 + 0.6;
        double r = 0.2 + 0.7 * s.rnd(i, 139);
        double x = Math.cos(a) * r;
        double z = Math.sin(a) * r;
        if (t > 0 && t < air) {
            double p = t / air;
            double y = 0.05 + 5 * air * air * 4 * p * (1 - p);
            double size = 0.13 * Math.min(1, p * 6);
            // Long while it is fast, round at the top.
            double pull = 0.7 + 1.1 * Math.abs(1 - 2 * p);
            s.box(x, y, z, size, size * pull, size, a, 0, 0, BLOOD[4 + i % 2], s.solid);
            double tail = size * pull * 0.8 * Math.signum(1 - 2 * p);
            s.box(x, y - tail, z, size * 0.6, size * 0.6, size * 0.6, a, 0, 0, BLOOD[3], s.solid);
        }
        double own = (t - air) / 0.42;
        if (own > 0 && own < 1) {
            Scene there = ClassicKit.in(s, new Spot(x, 0, z, a, 0, 0, 1));
            ClassicKit.arcs(there, 12, 0.08 + 0.4 * Scene.out(own, 0, 1), 0.07 * (1 - own), 0.03, 0.045, 0, there.solid,
                    BLOOD[5], BLOOD[6]);
        }
    }

    /** A curved cut that sweeps across the body and thins out behind its tip. */
    private static void slash(Scene s, double t, double lean, int side) {
        if (t < 0 || t > 0.5) {
            return;
        }
        Scene in = ClassicKit.in(s, new Spot(0, 1.0, 0, ClassicKit.facing(s), 0, lean, 1));
        double head = Scene.lerp(-1, 1, Scene.out(t, 0, 0.14));
        double tail = Scene.lerp(-1.1, 1, Scene.ease(t, 0.1, 0.36));
        int parts = 22;
        for (int i = 0; i < parts; i++) {
            double u = -1 + 2.0 * (i + 0.5) / parts;
            if (u > head || u < tail) {
                continue;
            }
            double thick = 0.27 * Math.pow(Math.cos(u * Math.PI / 2), 0.7) * (1 - Scene.ease(t, 0.14, 0.34));
            double x = side * u * 1.55;
            double y = 0.5 * (1 - u * u) - 0.25;
            double turn = Math.atan2(-u * side, 1.55);
            in.box(x, y, -0.32, 0.17, thick, 0.05, 0, 0, turn, ClassicKit.tone(BLOOD, 0.62), in.solid);
            in.box(x, y + thick * 0.3, -0.335, 0.17, thick * 0.34, 0.05, 0, 0, turn, 0xFFFFE3DA, in.solid);
            in.box(x, y, -0.32, 0.18, thick * 1.9, 0.02, 0, 0, turn, Colors.fade(0xFFFF2A2A, 0.45), in.glow);
        }
    }

    /** Drops fly off in arcs, stretched along their way, and leave a square splash where they land. */
    private static void spray(Scene s, double t, int count, int salt, int side) {
        if (t <= 0) {
            return;
        }
        for (int i = salt; i < salt + count; i++) {
            double a = i * 2.399963 + 0.4 * side;
            double push = 1 + 0.5 * Math.cos(a - (side > 0 ? 0.4 : 3.5));
            double fast = (0.8 + 2.4 * s.rnd(i, 128)) * push;
            double up = 0.6 + 3.6 * s.rnd(i, 129);
            double from = 0.75 + 0.6 * s.rnd(i, 130);
            double size = 0.035 + 0.06 * s.rnd(i, 131);
            double land = (up + Math.sqrt(up * up + 36 * (from - 0.03))) / 18;
            int argb = ClassicKit.tone(BLOOD, 0.35 + 0.5 * s.rnd(i, 132));
            double c = Math.cos(a);
            double n = Math.sin(a);
            if (t < land) {
                double y = from + up * t - 9 * t * t;
                double back = Math.min(t, 0.035);
                double r0 = 0.15 + fast * (t - back);
                double r1 = 0.15 + fast * t;
                double y0 = from + up * (t - back) - 9 * (t - back) * (t - back);
                s.bar(c * r0, y0, n * r0, c * r1, y, n * r1, size, argb, s.solid);
                s.box(c * r1, y, n * r1, size * 1.25, size * 1.25, size * 1.25, a, 0, 0, Colors.mix(argb, 0xFFFF8A78, 0.25),
                        s.solid);
            } else {
                double r = 0.15 + fast * land;
                // Splashes further in are swallowed by the puddle.
                double wide = r < 1.15 ? 0 : size * (1.8 + 1.6 * Scene.out(t, land, 0.12))
                        * (1 - Scene.ease(t, 1.95 + 0.25 * s.rnd(i, 133), 0.25));
                s.box(c * r, 0.018 + 0.0002 * (i % 50), n * r, wide, 0.024, wide, 0, 0, 0, argb, s.solid);
                s.box(c * (r + wide * 0.9), 0.018, n * (r + wide * 0.9), wide * 0.45, 0.02, wide * 0.45, 0, 0, 0, argb,
                        s.solid);
                double hop = t - land;
                double bit = size * 0.6 * (1 - hop / 0.22);
                if (hop < 0.22) {
                    s.cube(c * (r + 0.6 * hop), 0.05 + 1.6 * hop - 9 * hop * hop, n * (r + 0.6 * hop), bit, argb);
                }
            }
        }
    }

    /** A puddle in pixels with a dark rim and a few glints that move over it. */
    static void pool(Scene s, double t, double radius, double life) {
        double grown = radius * Scene.out(t, 0, 0.9) * (1 - 0.999 * Scene.ease(t, life - 0.45, 0.43));
        if (t <= 0 || grown < 0.04) {
            return;
        }
        int salt = 700 + (int) (s.rnd(3, 134) * 20);
        ClassicKit.floor(s.solid, 0.024, grown * 1.3, 0.1, (x, z) -> {
            double r = Math.hypot(x, z) / (grown * ClassicKit.ragged(x, z, salt));
            if (r > 1) {
                return 0;
            }
            double shine = Noise.flat(x * 5 + 30 + t * 0.5, z * 5 + 30, 703);
            double tone = r > 0.88 ? 0.22 : 0.5 - 0.12 * r + (shine > 0.76 ? 0.42 : shine > 0.68 ? 0.2 : 0);
            return ClassicKit.tone(BLOOD, tone);
        });
    }

    // ---- explosion

    static void explosion(Scene s, double t) {
        double boom = t - 0.7;
        if (boom < 0) {
            boolean blink = t > 0.16 && t < 0.24 || t > 0.36 && t < 0.44 || t > 0.52 && t < 0.58 || t > 0.64;
            double swell = 1 + 0.24 * Math.pow(Scene.ease(t, 0.42, 0.28), 2) + 0.02 * Math.sin(t * 60) * t;
            double size = 1.7 * Scene.pop(t, 0, 0.18) * swell;
            double hop = 0.3 * Math.max(0, Math.sin(Math.min(1, t / 0.22) * Math.PI));
            Spot place = new Spot(0, hop, 0, 0.5, 0, 0, size, size * (2 - swell), size);
            // The fuse burns down before it goes off.
            double fuse = 0.62 - 0.12 * t / 0.7;
            ClassicKit.model(s, ClassicModels.TNT, place, (argb, x, y, z) -> y > fuse ? 0 : blink
                    ? Colors.mix(argb, Colors.WHITE, 0.72) : argb);
            double tip = hop + fuse * size * (2 - swell);
            s.light(Atlas.Sprite.SPARK, 0, tip, 0, 0.34 + 0.1 * Math.sin(t * 70), t * 9, 0xFFFFD27A);
            s.light(Atlas.Sprite.GLOW, 0, tip, 0, 0.4, 0, 0xB0FF9A30);
            for (int i = 0; i < 14; i++) {
                double own = t * 3.2 + i / 14.0;
                double age = (own - Math.floor(own)) * 0.3;
                double a = i * 2.399963 + Math.floor(own);
                double small = 0.05 * (1 - age / 0.3);
                s.cube(Math.cos(a) * 1.1 * age, tip + 1.3 * age - 7 * age * age, Math.sin(a) * 1.1 * age, small, 0xFFFFE08A);
            }
            return;
        }
        ClassicKit.scorch(s, boom, 1.7, 2.28, 0xFFFF7A22);
        ClassicKit.cracks(s, boom, 9, 3, 0.17, 2.1, 0.034, 0xFF17131A, s.solid);
        ClassicKit.cracks(s, boom, 9, 3, 0.09, 1.2, 0.044, Colors.fade(0xFFFF8A2A, 0.8 * (1 - Math.min(1, boom / 1.1))),
                s.glow);
        ClassicKit.flash(s, boom, 0, 1, 0, 3, 0.3, 0xFFFFF0C8);
        ClassicKit.flash(s, boom, 0, 1, 0, 3.2, 0.6, 0xFFFF8A2A);
        ClassicKit.fireball(s, boom, 42, 0.95, 1.4, 1.5, 0.72, 1.75);
        ClassicKit.star(s, boom, 0, 1, 0, 24, 2.7, 0.08, 0.5, 1, 0xFFFFE07A, 0xFFFF9A2B, 0xFFFFF7D8);
        ClassicKit.dust(s, boom, 24, 0.6, 3.5, 0.46, 0.9, ClassicKit.SMOKE);
        double front = Scene.lerp(0.4, 3.7, Scene.out(boom, 0, 0.45));
        double left = 1 - Math.min(1, boom / 0.45);
        ClassicKit.arcs(s, 32, front, 0.4 * left, 0.1 * left, 0.08, 0, s.glow, Colors.fade(0xFFFFC36B, 0.8 * left));
        ClassicKit.comets(s, boom, 7, 0.9, 3.4, 6.4, 0.17, 1.8);
        ClassicKit.rubble(s, boom, 44, 0.3, 0.9, 1.2, 4.2, 6.5, 0.2, 2.1, ClassicKit.STONE[2], ClassicKit.STONE[3],
                ClassicKit.STONE[5], 0xFF8A5E3C, 0xFF6B4630, 0xFFC93A30, 0xFFF1E9DC);
    }

    // ---- frost

    static void frost(Scene s, double t) {
        double crack = t - 1.3;
        snowflake(s, t);
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.035, 0, 2.6, 0,
                Colors.fade(0xFF6FC4FF, 0.4 * Scene.hold(t, 0, 0.5, 2.3, 0.7)));
        if (crack < 0) {
            iceBlock(s, t);
        } else {
            ClassicKit.flash(s, crack, 0, 1, 0, 2.7, 0.32, 0xFFD6F2FF);
            ClassicKit.rubble(s, crack, 110, 0.1, 1.2, 1.7, 3.6, 4.6, 0.18, 1.75, ICE[1], ICE[2], ICE[3], ICE[4], ICE[5],
                    ICE[3], ICE[6]);
            ClassicKit.star(s, crack, 0, 1, 0, 26, 2.1, 0.06, 0.55, 0.8, 0xFFFFFFFF, 0xFF9FDBFF);
            ClassicKit.dust(s, crack, 26, 0.7, 3.2, 0.4, 0.95, ClassicKit.CLOUD);
            for (int i = 0; i < 12; i++) {
                splinter(s, crack, i);
            }
        }
        for (int i = 0; i < 14; i++) {
            // Snow piles up around the foot of the block and slumps when it bursts.
            double a = i * 2.399963;
            double r = 0.55 + 0.45 * s.rnd(i, 140) + 0.4 * Scene.out(crack, 0, 0.4);
            double size = (0.32 + 0.24 * s.rnd(i, 141)) * Scene.pop(t, 0.1 + 0.03 * i,
                    0.4) * (1 - Scene.ease(t, 2.3 + 0.03 * i, 0.4));
            ClassicKit.puff(s, Math.cos(a) * r, size * 0.16, Math.sin(a) * r, size, a, ClassicKit.CLOUD);
        }
        for (int i = 0; i < 34; i++) {
            double start = 2.0 * s.rnd(i, 142);
            double own = (t - start) / 1.1;
            if (own > 0 && own < 1) {
                double a = i * 2.399963 + 0.6 * own;
                double r = 0.5 + 1.5 * Math.sqrt(s.rnd(i, 143)) + (crack > 0 ? 0.4 * own : 0);
                double y = 2.5 * s.rnd(i, 144) + 0.6 - own * 0.8;
                double size = 0.15 * Math.sin(Math.PI * own) * (0.6 + 0.7 * s.rnd(i, 145));
                s.light(Atlas.Sprite.SNOW, Math.cos(a) * r, Math.max(0.1, y), Math.sin(a) * r, size, a + t, 0xFFE8F7FF);
            }
        }
    }

    /** The figure stands in a clear block that grows from the floor up, with crystals pushing out around it. */
    private static void iceBlock(Scene s, double t) {
        double shake = 0.018 * Scene.ease(t, 1.0, 0.3) * Math.sin(t * 90);
        double cold = Scene.ease(t, 0.05, 0.5);
        int[] skin = new int[CLOTH.length];
        for (int i = 0; i < skin.length; i++) {
            skin[i] = Colors.mix(CLOTH[i], COLD[i], cold);
        }
        ClassicKit.figure(ClassicKit.in(s, new Spot(shake, 0.02, 0, ClassicKit.facing(s), 0, 0, 0.95)),
                0.22 * Scene.ease(t, 0, 0.3), skin);
        double grow = Scene.out(t, 0.15, 0.5);
        if (grow > 0) {
            Scene in = ClassicKit.in(s, new Spot(shake, 0, 0, ClassicKit.facing(s) + 0.2, 0, 0, 1));
            double h = 1.98 * grow;
            double w = 0.56;
            for (int k = 0; k < 4; k++) {
                double x = k % 2 == 0 ? -w : w;
                double z = k < 2 ? -w : w;
                in.box(x, h / 2, z, 0.07, h, 0.07, 0, 0, 0, ICE[4], in.solid);
                double cx = k < 2 ? 0 : k == 2 ? -w : w;
                double cz = k == 0 ? -w : k == 1 ? w : 0;
                boolean along = k < 2;
                in.box(cx, h, cz, along ? 2 * w + 0.08 : 0.08, 0.07, along ? 0.08 : 2 * w + 0.08, 0, 0, 0, ICE[5], in.solid);
                for (int j = 0; j < 7; j++) {
                    // Icicles along the upper edge and lumps along the lower one.
                    double u = (j + 0.5) / 7 * 2 * w - w;
                    double drop = Math.min(h - 0.1, 0.1 + 0.42 * Math.pow(s.rnd(k * 9 + j, 154), 1.6));
                    double ix = along ? u : cx;
                    double iz = along ? cz : u;
                    in.box(ix, h - drop / 2, iz, 0.1, drop, 0.1, 0, 0, 0, ICE[4 + j % 2], in.solid);
                    in.box(ix, h - drop - 0.04, iz, 0.05, 0.1, 0.05, 0, 0, 0, ICE[3], in.solid);
                    double lump = 0.1 + 0.2 * s.rnd(k * 9 + j, 155);
                    in.box(ix, lump / 2, iz, 0.13, lump, 0.13, 0, 0, 0, ICE[2 + j % 3], in.solid);
                }
                in.box(cx, 0.06, cz, along ? 2 * w + 0.09 : 0.09, 0.12, along ? 0.09 : 2 * w + 0.09, 0, 0, 0, ICE[2],
                        in.solid);
            }
            in.box(0, h / 2, 0, 2 * w, h, 2 * w, 0, 0, 0, Colors.fade(0xFF4AA3DC, 0.3), in.glow);
            for (int j = 0; j < 7; j++) {
                // A cap of snow that has slipped a little to one side.
                double a = j * 2.399963;
                double r = j == 0 ? 0 : 0.36;
                double wide = j == 0 ? 0.62 : 0.24 + 0.2 * s.rnd(j, 156);
                in.box(Math.cos(a) * r, h + 0.05 - 0.004 * j, Math.sin(a) * r, wide, j == 0 ? 0.13 : 0.08, wide, 0, 0, 0,
                        ClassicKit.tone(ClassicKit.CLOUD, j == 0 ? 0.95 : 0.6 + 0.05 * j), in.solid);
            }
            // Slanted reflections and trapped bubbles on the two sides in view.
            for (int k = 0; k < 4; k++) {
                double at = 0.5 + 0.4 * k;
                if (at + 0.25 < h) {
                    double tall = 0.34 - 0.05 * k;
                    in.box(-0.36 + 0.17 * k, at, -w - 0.01, 0.07, tall, 0.01, 0, 0, -0.6, 0xC0E8F8FF, in.glow);
                    in.box(w + 0.01, at + 0.1, 0.34 - 0.17 * k, 0.01, tall, 0.07, 0, -0.6, 0, 0xC0E8F8FF, in.glow);
                    in.box(0.36 - 0.15 * k, at - 0.2, -w - 0.01, 0.05, 0.05, 0.01, 0, 0, 0, 0x90BFE6F8, in.glow);
                    in.box(w + 0.01, at - 0.12, -0.3 + 0.1 * k, 0.01, 0.05, 0.05, 0, 0, 0, 0x90BFE6F8, in.glow);
                }
            }
            double split = Scene.ease(t, 0.95, 0.33);
            if (split > 0) {
                fissures(in, split, w);
            }
        }
        for (int i = 0; i < 18; i++) {
            double a = Math.TAU * i / 18 + 0.3 * s.rnd(i, 146);
            boolean big = i % 3 == 0;
            double length = (big ? 1.35 + 0.65 * s.rnd(i, 147) : 0.45 + 0.5 * s.rnd(i, 147)) * Scene.pop(t,
                    0.2 + 0.5 * s.rnd(i, 148), 0.28);
            double lean = 0.45 + 0.35 * s.rnd(i, 149);
            double r = big ? 0.72 : 0.95 + 0.35 * s.rnd(i, 150);
            if (length > 0.01) {
                s.solid.shard(Math.cos(a) * r, -0.06, Math.sin(a) * r, Math.cos(a) * lean, 1, Math.sin(a) * lean, length,
                        length * (big ? 0.13 : 0.17), ICE[1 + i % 4]);
            }
        }
    }

    /** White cracks that run over the sides of the block shortly before it bursts. */
    private static void fissures(Scene in, double grown, double w) {
        for (int i = 0; i < 6; i++) {
            double u = 0;
            double v = 1.0;
            double a = Math.TAU * i / 6 + 0.4;
            for (int k = 0; k < 4 && grown > k * 0.25; k++) {
                double part = Math.min(1, (grown - k * 0.25) * 4);
                a += (Noise.at(i * 9 + k, 720) - 0.5) * 1.3;
                double nu = Math.clamp(u + Math.cos(a) * 0.24 * part, -w, w);
                double nv = Math.clamp(v + Math.sin(a) * 0.3 * part, 0.05, 1.9);
                in.bar(u, v, -w - 0.02, nu, nv, -w - 0.02, 0.035, ICE[6], in.solid);
                in.bar(w + 0.02, v, -u, w + 0.02, nv, -nu, 0.035, ICE[6], in.solid);
                u = nu;
                v = nv;
            }
        }
    }

    private static void splinter(Scene s, double t, int i) {
        double a = Math.TAU * i / 12 + s.rnd(i, 151);
        double fast = 2.2 + 2 * s.rnd(i, 152);
        double up = 3 + 2.2 * s.rnd(i, 153);
        double y = 0.9 + up * t - 9 * t * t;
        double size = 0.5 * (1 - Scene.ease(t, 0.35, 0.4));
        if (y > 0 && size > 0.01) {
            double turn = t * 11 + i;
            s.solid.shard(Math.cos(a) * fast * t, y, Math.sin(a) * fast * t, Math.cos(turn), Math.sin(turn), Math.sin(a),
                    size, size * 0.17, ICE[2 + i % 4]);
        }
    }

    /** Ice flowers over the floor as one big six-armed snowflake in pixels. */
    private static void snowflake(Scene s, double t) {
        double grown = 2.6 * Scene.out(t, 0.05, 0.75);
        double melt = Scene.ease(t, 2.3, 0.75);
        if (melt >= 1) {
            return;
        }
        ClassicKit.floor(s.solid, 0.022, 2.6, 0.1, (x, z) -> {
            double r = Math.hypot(x, z);
            double g = ClassicKit.grain(x, z, 7);
            if (r > grown || g < melt * 1.02) {
                return 0;
            }
            double turn = Math.atan2(z, x);
            double fold = Math.abs(turn - Math.round(turn / (Math.PI / 3)) * Math.PI / 3);
            double along = r * Math.cos(fold);
            double across = r * Math.sin(fold);
            boolean arm = across < 0.075;
            for (double at = 0.75; at < 2.3; at += 0.5) {
                double d = along - at;
                arm |= d > 0 && d < 0.42 - 0.08 * at && Math.abs(across - d * 1.5) < 0.075;
            }
            boolean plate = r < 0.55 + 0.25 * Math.cos(fold * 6) || r > 1.0 && r < 1.12 && fold > 0.2;
            if (arm || plate) {
                return ClassicKit.tone(ICE, 0.96 - 0.17 * r + 0.18 * (g - 0.5));
            }
            return g > 0.9 && r < grown * 0.85 ? ICE[3] : 0;
        });
    }

    // ---- shockwave

    static void shockwave(Scene s, double t) {
        int lime = 0xFF7CFF5A;
        ClassicKit.cracks(s, t, 11, 4, 0.24, 2.3, 0.02, 0xFF15161B, s.solid);
        ClassicKit.cracks(s, t, 11, 4, 0.12, 1.9, 0.03, Colors.fade(lime, 0.95 * (1 - Scene.ease(t, 0.6, 1.2))), s.glow);
        ClassicKit.flash(s, t, 0, 0.4, 0, 2.6, 0.3, 0xFFEFFFE8);
        front(s, t, 3.9, 0.55, 0.75, lime);
        front(s, t - 0.2, 3.5, 0.5, 0.5, 0xFFFFFFFF);
        front(s, t - 0.42, 2.6, 0.5, 0.3, lime);
        // The ground answers once more, weaker.
        front(s, t - 0.98, 3, 0.55, 0.4, lime);
        for (int ring = 0; ring < 3; ring++) {
            int count = 7 + ring * 6;
            for (int k = 0; k < count; k++) {
                slab(s, t, ring, k, count);
            }
        }
        // A column of pressed air jumps up from the middle.
        double air = t / 0.45;
        if (air < 1) {
            double w = 0.55 * (1 - air * 0.7);
            s.glow.lathe(18, w, 0.05, w * 0.55, 3.2 * Scene.out(air, 0, 1), Colors.fade(0xFFE6FFDC, 0.7 * (1 - air)),
                    0x00E6FFDC);
            s.glow.lathe(18, w * 0.5, 0.05, w * 0.3, 2.6 * Scene.out(air, 0, 1), Colors.fade(Colors.WHITE, 0.8 * (1 - air)),
                    0x00FFFFFF);
        }
        ClassicKit.dust(s, t - 0.03, 34, 0.6, 3.8, 0.5, 1.1, ClassicKit.STONE);
        ClassicKit.rubble(s, t, 38, 0.05, 1.6, 0.2, 3.2, 7, 0.17, 1.9, ClassicKit.STONE[1], ClassicKit.STONE[2],
                ClassicKit.STONE[3], ClassicKit.STONE[4], ClassicKit.STONE[5]);
    }

    /** A ring of light running outwards with a low wall of light standing on it. */
    private static void front(Scene s, double t, double far, double life, double tall, int argb) {
        double own = t / life;
        if (own <= 0 || own >= 1) {
            return;
        }
        double r = Scene.lerp(0.3, far, Scene.out(own, 0, 1));
        double left = 1 - own;
        double h = tall * Math.sin(Math.PI * Math.pow(own, 0.6));
        ClassicKit.arcs(s, 40, r, 0.13 * left + 0.02, 0.1 * left + 0.02, 0.09, 0, s.solid,
                Colors.mix(argb, Colors.WHITE, 0.55), Colors.mix(argb, Colors.WHITE, 0.25));
        s.glow.lathe(40, r, 0.03, r + 0.12, h, Colors.fade(argb, 0.75 * Math.sqrt(left)), argb & 0xFFFFFF);
        s.glow.lathe(40, r, 0.04, Math.max(0, r - 0.7), 0.045, Colors.fade(argb, 0.45 * left), argb & 0xFFFFFF);
    }

    /** A piece of floor that is thrown up when the wave passes under it, drops back crooked and sinks away. */
    private static void slab(Scene s, double t, int ring, int k, int count) {
        int i = ring * 40 + k;
        double pass = 0.02 + ring * 0.12 + 0.03 * s.rnd(i, 160);
        double own = t - pass;
        double a = Math.TAU * (k + ring * 0.5) / count + 0.12 * (s.rnd(i, 161) - 0.5);
        double r = 0.72 + ring * 0.8;
        double size = 0.5 + 0.24 * s.rnd(i, 162);
        double high = (1.15 - ring * 0.22) * (0.7 + 0.6 * s.rnd(i, 163));
        double air = 0.42;
        double p = Math.clamp(own / air, 0, 1);
        double y = 4 * high * p * (1 - p);
        double after = Math.max(0, own - air);
        y += 0.09 * Math.exp(-6 * after) * Math.abs(Math.sin(after * 18)) * (after > 0 ? 1 : 0);
        double again = Math.clamp((t - 1 - ring * 0.1 - 0.05 * s.rnd(i, 163)) / 0.3, 0, 1);
        y += 1.1 * (1 - 0.25 * ring) * again * (1 - again);
        double gone = Scene.ease(t, 1.66 - 0.14 * ring + 0.35 * s.rnd(i, 164), 0.32);
        double tip = 0.7 * Math.sin(Math.PI * p) + 0.2 * Math.sin(Math.PI * again) + 0.13 * (s.rnd(i, 165) + 0.3) * p;
        if (own <= 0 || gone >= 1) {
            return;
        }
        r += 0.14 * p;
        size *= 1 - gone * 0.9;
        double base = -0.02 + y + 0.05 * p - 0.16 * gone;
        int top = ClassicKit.tone(ClassicKit.STONE, 0.5 + 0.35 * s.rnd(i, 166));
        Scene in = ClassicKit.in(s, new Spot(Math.cos(a) * r, base, Math.sin(a) * r, -a, 0, -tip, 1));
        in.box(0, 0.03, 0, size, 0.12, size * 0.92, 0, 0, 0, top, in.solid);
        in.box(0, -0.08, 0, size * 0.84, 0.13, size * 0.78, 0, 0, 0, 0xFF6B4A35, in.solid);
        in.box(size * 0.16, 0.094, size * 0.1, size * 0.5, 0.02, size * 0.42, 0, 0, 0, Colors.mix(top, Colors.WHITE, 0.16),
                in.solid);
    }

    // ---- inferno

    static void inferno(Scene s, double t) {
        double burst = t - 2.2;
        ClassicKit.scorch(s, t, 2.3, 3.16, 0xFFFF6A1A);
        magma(s, t);
        for (int i = 0; i < 20; i++) {
            // The fire runs outwards along the floor and leaves two rings of flames.
            double a = Math.TAU * i / 20 + 0.25 * s.rnd(i, 170);
            boolean far = i % 2 == 0;
            double r = Scene.lerp(0.3, far ? 2.5 : 1.55, Scene.out(t, 0.02 * (i % 3), 0.5));
            double size = (far ? 0.7 : 0.95) * (0.75 + 0.5 * s.rnd(i, 171)) * Scene.pop(t, 0.02 * (i % 3), 0.4)
                    * (1 - Scene.ease(t, 2.25 + 0.4 * s.rnd(i, 172), 0.4));
            ClassicKit.flame(s, Math.cos(a) * r, 0.02, Math.sin(a) * r, size, t, i, ClassicKit.FIRE);
        }
        if (burst < 0.06) {
            pillar(s, t);
        }
        double ring = t / 0.6;
        if (ring < 1) {
            double r = Scene.lerp(0.4, 3.3, Scene.out(ring, 0, 1));
            ClassicKit.arcs(s, 30, r, 0.22 * (1 - ring), 0.24 * (1 - ring), 0.1, 0, s.solid, ClassicKit.FIRE[5],
                    ClassicKit.FIRE[3], ClassicKit.FIRE[4]);
            s.glow.lathe(30, r, 0.03, r + 0.1, 0.9 * (1 - ring), Colors.fade(0xFFFF7A22, 0.7 * (1 - ring)), 0x00FF7A22);
        }
        ClassicKit.motes(s, t, 40, 1.6, 4.0, 0.075, 2.6, 0xFFFFB22E, 0xFFFFE07A, 0xFFFF6A1A);
        ClassicKit.flash(s, burst, 0, 1.8, 0, 3, 0.45, 0xFFFFC060);
        ClassicKit.star(s, burst, 0, 1.8, 0, 30, 2.4, 0.09, 0.6, 1, 0xFFFFE07A, 0xFFFF9A2B, 0xFFFF6A1A);
        ClassicKit.fireball(s, burst, 30, 1.7, 1.2, 0.9, 0.52, 0.94);
        ClassicKit.comets(s, burst, 8, 1.8, 3.2, 3.2, 0.13, 0.9);
    }

    /** Three tongues of fire wound around a white-hot core, turning fast. */
    private static void pillar(Scene s, double t) {
        double tall = 3.7 * Scene.out(t, 0.12, 0.6);
        double squeeze = 1 - 0.45 * Scene.ease(t, 1.95, 0.25);
        double open = Scene.ease(t, 0.05, 0.4) * squeeze;
        int steps = 24;
        for (int k = 0; k < steps; k++) {
            double u = (double) k / steps;
            double y = u * 3.7 + 0.1;
            if (y > tall) {
                break;
            }
            double pulse = 1 + 0.16 * Math.sin(t * 13 - k * 0.7);
            double bow = 0.16 * u * Math.sin(t * 4.2 - k * 0.24);
            double side = 0.16 * u * Math.cos(t * 3.4 - k * 0.2);
            double r = (0.72 - 0.5 * Math.pow(u, 0.7) + 0.12 * Math.sin(u * 9 - t * 6)) * open;
            if (k % 2 == 0) {
                double core = (0.5 - 0.36 * u) * pulse * open;
                s.box(bow, y, side, core, 0.34, core, t * 5 + k * 0.4, 0, 0,
                        ClassicKit.tone(ClassicKit.FIRE, 0.95 - 0.36 * u), s.solid);
                s.box(bow, y, side, core * 2.1, 0.32, core * 2.1, -t * 4 + k * 0.4, 0, 0, Colors.fade(0xFFFF7A1A, 0.3),
                        s.glow);
            }
            for (int arm = 0; arm < 3; arm++) {
                double a = Math.TAU * arm / 3 + k * 0.4 - t * 10;
                double size = (0.36 - 0.2 * u) * pulse * open;
                double tone = 0.7 - 0.5 * u - 0.12 * arm;
                double x = bow + Math.cos(a) * r;
                double z = side + Math.sin(a) * r;
                s.box(x, y, z, size, 0.27, size * 1.35, -a, 0.35, 0, ClassicKit.tone(ClassicKit.FIRE, tone), s.solid);
                s.box(x, y, z, size * 1.6, 0.3, size * 1.9, -a, 0.35, 0,
                        Colors.fade(ClassicKit.tone(ClassicKit.FIRE, tone - 0.1), 0.35), s.glow);
            }
        }
        s.light(Atlas.Sprite.GLOW, 0, tall * 0.45, 0, 2.6, 0, Colors.fade(0xFFFF7A1A, 0.45 * open));
    }

    /** Glowing seams between the burnt pixels, flowing outwards. */
    private static void magma(Scene s, double t) {
        double reach = 2.2 * Scene.out(t, 0.1, 0.7);
        double left = 1 - Scene.ease(t, 2.4, 0.6);
        ClassicKit.floor(s.glow, 0.034, reach, 0.125, (x, z) -> {
            double r = Math.hypot(x, z) / (reach * ClassicKit.ragged(x, z, 731));
            double seam = Math.abs(Noise.flat(x * 2.3 + 40, z * 2.3 + 40, 730) - 0.5);
            double hot = (1 - r) * (1 - seam * 9) * left * (0.75 + 0.25 * Math.sin(r * 9 - t * 7));
            return r > 1 || hot < 0.05 ? 0 : Colors.fade(hot > 0.5 ? 0xFFFFC34A : 0xFFFF6A1A, 0.35 + hot);
        });
    }

    // ---- meteor

    static void meteor(Scene s, double t) {
        double hit = t - 1.2;
        double a = 2.2 + 1.2 * s.rnd(9, 180);
        if (hit < 0) {
            target(s, t);
            double fear = Scene.ease(t, 0.25, 0.4);
            double shake = 0.02 * fear * Math.sin(t * 70);
            ClassicKit.figure(ClassicKit.in(s, new Spot(shake, 0.02, 0, ClassicKit.facing(s), 0, 0,
                    Scene.pop(t, 0, 0.2) * 0.95)), fear, CLOTH);
            for (int k = 34; k > 0; k--) {
                double[] p = path(t - k * 0.016, a);
                double wild = 0.05 + 0.022 * k;
                double size = (0.95 - 0.018 * k) * (0.6 + 0.5 * s.rnd(k + (int) (t * 30), 181));
                double hot = 0.98 - 0.029 * k;
                if (t - k * 0.016 > 0) {
                    ClassicKit.puff(s, p[0] + wild * (s.rnd(k, 182) - 0.5) * 2, p[1] + wild * (s.rnd(k, 183) - 0.3) * 2,
                            p[2] + wild * (s.rnd(k, 184) - 0.5) * 2,
                            size, k + t * 4, ClassicKit.heat(hot), ClassicKit.heat(hot - 0.1), ClassicKit.heat(hot - 0.22));
                }
            }
            double[] p = path(t, a);
            Spot place = new Spot(p[0], p[1], p[2], t * 3, t * 7, 0.4, 2.5);
            ClassicKit.model(s, ClassicModels.METEOR, place);
            ClassicKit.shine(s, ClassicModels.METEOR, place, (argb, x, y, z) -> argb == ClassicModels.LAVA
                    || argb == ClassicModels.LAVA_CORE ? Colors.fade(argb, 0.35) : 0);
            s.light(Atlas.Sprite.GLOW, p[0], p[1], p[2], 2.4, 0, 0xB0FF8A2A);
            return;
        }
        crater(s, hit);
        ClassicKit.flash(s, hit, 0, 0.9, 0, 3.5, 0.34, 0xFFFFF2CC);
        ClassicKit.flash(s, hit, 0, 1, 0, 3.6, 0.75, 0xFFFF7A22);
        ClassicKit.fireball(s, hit, 36, 0.8, 1.65, 2.1, 0.78, 1.8);
        ClassicKit.star(s, hit, 0, 0.8, 0, 28, 3.3, 0.1, 0.55, 1, 0xFFFFE07A, 0xFFFF9A2B, 0xFFFFF7D8);
        ClassicKit.dust(s, hit, 26, 0.8, 3.8, 0.55, 1.0, ClassicKit.SMOKE);
        double own = hit / 0.6;
        if (own < 1) {
            double r = Scene.lerp(0.5, 4, Scene.out(own, 0, 1));
            ClassicKit.arcs(s, 36, r, 0.3 * (1 - own), 0.34 * (1 - own), 0.12, 0, s.solid, ClassicKit.FIRE[5],
                    ClassicKit.FIRE[3], ClassicKit.FIRE[2]);
            s.glow.lathe(36, r, 0.03, r + 0.15, 1.1 * (1 - own), Colors.fade(0xFFFF8A2A, 0.8 * (1 - own)), 0x00FF8A2A);
        }
        ClassicKit.comets(s, hit, 9, 0.7, 3.6, 7.2, 0.2, 1.9);
        ClassicKit.rubble(s, hit, 40, 0.3, 1, 0.9, 4, 7, 0.24, 2.1, 0xFF3A2C2E, 0xFF574447, 0xFF6E5A5B, 0xFF8A3A22,
                ClassicKit.STONE[2], 0xFF2A2226);
        ClassicKit.motes(s, hit, 20, 1.3, 2.6, 0.07, 1.9, 0xFFFFB22E, 0xFFFF6A1A);
    }

    /** Where the rock is: one straight fall that gets faster. */
    private static double[] path(double t, double a) {
        double p = Math.clamp(t / 1.2, 0, 1);
        double e = 1 - (0.35 * p + 0.65 * p * p);
        return new double[] {Math.cos(a) * 3.6 * e, 0.7 + 8 * e, Math.sin(a) * 3.6 * e};
    }

    /** A shadow in loose pixels and a sight that closes in on the spot. */
    private static void target(Scene s, double t) {
        double near = t / 1.2;
        double reach = 1.35 * Scene.ease(t, 0, 1.1);
        ClassicKit.floor(s.solid, 0.02, 1.5, 0.1, (x, z) -> {
            boolean check = ((int) Math.floor(x * 10 + 0.01) + (int) Math.floor(z * 10 + 0.01)) % 2 == 0;
            double r = Math.hypot(x, z);
            return r < reach * 0.6 || r < reach && check ? 0xFF1C1A22 : 0;
        });
        double alarm = 0.6 + 0.4 * Math.sin(t * (14 + 14 * near));
        double open = Scene.pop(t, 0, 0.35);
        double r = (2.3 - 0.75 * near) * open;
        for (int k = 0; k < 4; k++) {
            double a = Math.TAU * k / 4 + t * 1.6;
            for (int j = -4; j <= 4; j++) {
                double b = a + j * 0.085;
                s.box(Math.cos(b) * r, 0.05, Math.sin(b) * r, 0.11, 0.05, r * 0.09, -b, 0, 0, Math.abs(j) == 4 ? 0xFFFFB04A
                        : 0xFFFF3B2A, s.solid);
            }
            s.box(Math.cos(a) * (r - 0.25), 0.05, Math.sin(a) * (r - 0.25), 0.36, 0.05, 0.09, -a, 0, 0, 0xFFFF3B2A, s.solid);
        }
        s.glow.lathe(36, r + 0.1, 0.04, r - 0.35, 0.041, Colors.fade(0xFFFF3B2A, 0.7 * alarm), 0x00FF3B2A);
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.045, 0, 2.2, 0, Colors.fade(0xFFFF5A2A, 0.5 * near * near));
    }

    private static void crater(Scene s, double t) {
        double shut = Scene.ease(t, 1.72, 0.4);
        ClassicKit.scorch(s, t, 2.3, 2.18, 0xFFFF7A22);
        ClassicKit.cracks(s, t, 11, 3.7, 0.22, 2.1, 0.034, 0xFF1A1418, s.solid);
        ClassicKit.cracks(s, t, 11, 3.7, 0.12, 2.1, 0.044, Colors.fade(0xFFFF8A2A, 0.9 * (1 - Scene.ease(t, 0.4, 1.4))),
                s.glow);
        double r = 0.95 * Scene.out(t, 0, 0.15) * (1 - 0.999 * shut);
        double cool = Scene.ease(t, 0.3, 1.5);
        if (r > 0.03) {
            ClassicKit.floor(s.solid, 0.05, r * 1.2, 0.1, (x, z) -> {
                double in = Math.hypot(x, z) / (r * ClassicKit.ragged(x, z, 740));
                double flow = Noise.cloud(x * 2.4 + 20 + t * 0.4, z * 2.4 + 20, 741);
                return in > 1 ? 0 : ClassicKit.heat(1.15 - in * 0.45 - cool * 0.5 + (flow - 0.5) * 0.9);
            });
            s.glow.ground(Atlas.Sprite.GLOW, 0, 0.07, 0, 1.9, 0,
                    Colors.fade(0xFFFF7A22, 0.75 * (1 - cool * 0.7) * (1 - shut)));
        }
        for (int i = 0; i < 16; i++) {
            double a = Math.TAU * i / 16 + 0.2 * s.rnd(i, 185);
            double size = (0.38 + 0.32 * s.rnd(i, 186)) * Scene.pop(t, 0.02, 0.22) * (1 - shut);
            double far = 1.12 + 0.2 * s.rnd(i, 187);
            int rock = ClassicKit.tone(ClassicKit.SMOKE, 0.12 + 0.45 * s.rnd(i, 188));
            s.box(Math.cos(a) * far, 0.1, Math.sin(a) * far, size, size * 0.8, size * 1.1, -a, 0.3 * (s.rnd(i, 189) - 0.5),
                    0.6, rock, s.solid);
            s.box(Math.cos(a) * (far - 0.1), 0.1 + size * 0.22, Math.sin(a) * (far - 0.1), size * 0.6, size * 0.6,
                    size * 0.7, -a, 0, 0.75,
                    i % 3 == 0 ? ClassicKit.heat(0.72 - cool * 0.5) : Colors.mix(rock, Colors.WHITE, 0.14), s.solid);
        }
    }
}
