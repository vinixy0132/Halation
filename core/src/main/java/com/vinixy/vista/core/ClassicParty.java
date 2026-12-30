package com.vinixy.vista.core;

import com.vinixy.vista.core.ClassicKit.Spot;

/** The friendly ones of the rebuilt kill effects: a cloud, a totem and a cherry tree. */
final class ClassicParty {
    private static final int[] PINK = {0xFF9A3F6E, 0xFFC25A8C, 0xFFE07DAA, 0xFFF29DC2, 0xFFFBBFD8, 0xFFFFDDEB, 0xFFFFF4F9};
    private static final int[] BARK = Pix.ramp(0x5B3A3A, 7);
    /** Lumps of the tree's crown: x, y, z, how wide, when it opens. */
    private static final double[][] CROWN = {{0, 2.72, 0, 1.3, 0}, {1.0, 2.3, 0.3, 1.0, 0.1}, {-1.0, 2.25, 0.4, 1.0, 0.16},
        {-0.2, 2.3, -1.0, 1.02, 0.06}, {0.62, 2.85, -0.55, 0.85, 0.22}, {-0.62, 2.9, -0.1, 0.85, 0.28},
                {0.3, 2.25, 0.95, 0.85, 0.2},
        {0.12, 3.18, 0.1, 0.8, 0.34}, {-0.75, 1.95, -0.5, 0.55, 0.3}, {0.95, 1.95, -0.4, 0.55, 0.26}};
    private static final Voxels BLOSSOM = blossom(5.9, 4.6);
    private static final Voxels SMALL_BLOSSOM = blossom(4, 3.3);
    /** Trunk and branches as x, y, z, radius of the thick end, then of the thin one, in blocks. */
    private static final double[][] LIMBS = {{0, 0, 0, 0.26, 0.1, 0.8, 0.06, 0.18},
            {0.1, 0.8, 0.06, 0.18, -0.1, 1.5, 0, 0.16},
        {-0.1, 1.5, 0, 0.16, 0.06, 2.5, 0.06, 0.1}, {0, 1.35, 0, 0.13, 0.85, 2.2, 0.26, 0.07},
                {-0.08, 1.6, 0, 0.12, -0.85, 2.15, 0.34, 0.07},
        {-0.05, 1.75, 0, 0.1, -0.18, 2.2, -0.85, 0.06}, {0, 0.1, 0, 0.16, 0.36, -0.05, -0.2, 0.07},
                {0, 0.1, 0, 0.16, -0.38, -0.05, -0.1, 0.07},
        {0, 0.1, 0, 0.16, 0.1, -0.05, 0.4, 0.07}};
    private static final double GRID = 1 / 11.0;
    private static final Voxels TREE = Voxels.of(-11, 0, -11, 11, 28, 11, (x, y, z) -> {
        double near = 9;
        for (double[] l : LIMBS) {
            double dx = l[4] - l[0];
            double dy = l[5] - l[1];
            double dz = l[6] - l[2];
            double t = Math.clamp(((x * GRID - l[0]) * dx + (y * GRID - l[1]) * dy + (z * GRID - l[2]) * dz)
                    / (dx * dx + dy * dy + dz * dz), 0, 1);
            double ox = x * GRID - l[0] - dx * t;
            double oy = y * GRID - l[1] - dy * t;
            double oz = z * GRID - l[2] - dz * t;
            near = Math.min(near, Math.sqrt(ox * ox + oy * oy + oz * oz) - Scene.lerp(l[3], l[7], t));
        }
        double stripe = Noise.at((int) (x + 20) * 7 + (int) (z + 20) * 13 + (int) (y / 3) * 57, 682) - 0.5;
        return near > 0 ? 0 : Pix.tone(BARK, 0.5 - x * 0.03 - z * 0.03 + stripe * 0.4 + ((int) y % 6 == 2 ? 0.16 : 0));
    });

    private ClassicParty() {
    }

    /** One lump of blossom, sizes in cubes. */
    private static Voxels blossom(double wide, double tall) {
        return Voxels.of(-6, -5, -6, 6, 5, 6, (x, y, z) -> {
            double r = Math.pow(Math.abs(x) / wide, 2.4) + Math.pow(Math.abs(y) / tall, 2.4)
                    + Math.pow(Math.abs(z) / wide, 2.4);
            double n = Noise.flat(x * 0.42 + z * 0.2 + 60, y * 0.5 + z * 0.4 + 60, 680);
            if (r > 0.72 + 0.62 * n) {
                return 0;
            }
            double bit = Noise.at((int) (x + 9) * 31 + (int) (y + 9) * 67 + (int) (z + 9) * 131, 681);
            return bit > 0.95 ? 0xFFFFF2B8 : Pix.tone(PINK, 0.5 + y / tall * 0.35 + (n - 0.5) * 0.7 + (bit - 0.5) * 0.16);
        });
    }

    // ---- poof

    static void poof(Scene s, double t) {
        ClassicKit.flash(s, t, 0, 1, 0, 1.5, 0.22, 0xFFFFFFFF);
        ClassicKit.dust(s, t, 16, 0.4, 2.2, 0.42, 0.8, ClassicKit.CLOUD);
        for (int i = 0; i < 26; i++) {
            double life = 1.15 + 0.5 * s.rnd(i, 60);
            double own = Math.clamp((t - 0.03 * (i % 4)) / life, 0, 1);
            if (own <= 0 || own >= 1) {
                continue;
            }
            double up = 1 - 2 * (i + 0.5) / 26;
            double a = i * 2.399963 + own * 0.5;
            double flat = Math.sqrt(1 - up * up);
            double r = Scene.out(own, 0, 0.45) * (0.7 + 0.5 * s.rnd(i, 61));
            // Out at once, a short rest, then every lump thins away on its own while it floats up.
            double size = 0.66 * (0.6 + 0.7 * s.rnd(i, 62)) * Scene.pop(own, 0,
                    0.22) * (1 - Math.pow(Scene.ease(own, 0.3, 0.7), 1.3));
            ClassicKit.puff(s, Math.cos(a) * flat * r, 0.95 + up * r * 0.75 + own * own * 0.9, Math.sin(a) * flat * r, size,
                    a + own, ClassicKit.CLOUD);
        }
        // Comic stars jump out of the cloud.
        for (int i = 0; i < 7; i++) {
            double own = Math.clamp((t - 0.05 - 0.03 * i) / 0.8, 0, 1);
            double a = Math.TAU * i / 7 + 0.3;
            double r = 0.5 + 1.35 * Scene.out(own, 0, 1);
            double size = 0.36 * Math.sin(Math.PI * Math.pow(own, 0.6));
            tinyStar(s, Math.cos(a) * r, 1.1 + 0.9 * s.rnd(i, 63) + own * 0.3 - own * own * 0.6, Math.sin(a) * r, size,
                    ClassicKit.facing(s), t * (i % 2 == 0 ? 3 : -3) + i, i % 2 == 0 ? 0xFFFFD84A : 0xFFFFF3B0);
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.TAU * i / 8 + s.rnd(i, 64);
            double r = (0.35 + 0.95 * s.rnd(i, 65)) * Scene.out(t, 0.02, 0.5);
            double start = 0.3 + 0.12 * s.rnd(i, 66);
            double fall = Math.max(0, t - start);
            double top = 1.0 + (1.0 + 0.5 * s.rnd(i, 67)) * Scene.out(t, 0.02, 0.4);
            double y = Math.max(0.04, top - fall * (1.15 + 0.3 * s.rnd(i, 68)));
            double air = Scene.ease(y, 0.04, 0.5);
            double swing = Math.sin(fall * 4.4 + i * 1.7);
            double size = 0.95 * Scene.ease(t, 0.04, 0.15) * (1 - Scene.ease(t, 1.75 + 0.03 * i, 0.22));
            Spot place = new Spot(Math.cos(a) * r + swing * 0.3 * air, y,
                    Math.sin(a) * r + Math.cos(fall * 4.4 + i) * 0.12 * air, a + fall,
                    Math.PI / 2 * (1 - air) + air * (1.1 + 0.3 * swing), swing * 0.9 * air, size);
            ClassicKit.model(s, ClassicModels.FEATHER, place);
        }
    }

    /** A four-pointed star like in a comic. */
    private static void tinyStar(Scene s, double x, double y, double z, double size, double yaw, double roll, int argb) {
        s.box(x, y, z, size, size * 0.24, size * 0.2, yaw, 0, roll, argb, s.solid);
        s.box(x, y, z, size * 0.24, size, size * 0.2, yaw, 0, roll, argb, s.solid);
        s.box(x, y, z, size * 0.46, size * 0.46, size * 0.24, yaw, 0, roll, Colors.mix(argb, Colors.WHITE, 0.6), s.solid);
        s.light(Atlas.Sprite.GLOW, x, y, z, size * 1.1, 0, Colors.fade(argb, 0.35));
    }

    // ---- totem

    static void totem(Scene s, double t) {
        double end = Scene.ease(t, 2.28, 0.4);
        double rise = Scene.ease(t, 0, 1.0);
        double y = 0.62 + 1.25 * rise + 0.05 * Math.sin(t * 4) * rise;
        double size = 1.75 * Scene.pop(t, 0, 0.32) * (1 + 0.12 * Math.sin(Math.PI * Math.clamp((t - 2.1) / 0.4, 0, 1)));
        // It spins up from the ground and slows down until it looks at you.
        double yaw = ClassicKit.facing(s) + 7.5 * Math.pow(1 - Math.min(1, t / 1.5), 2) + 0.7 * Math.sin(t * 1.9);
        double glow = Scene.hold(t, 0.35, 0.35, 2.1, 0.45);
        ClassicKit.rays(s, 0, y + 0.1, 0, 14, 2.1, t * 0.5, Colors.fade(0xFFFFD257, 0.62 * glow));
        ClassicKit.rays(s, 0, y + 0.1, 0, 10, 1.4, -t * 0.7, Colors.fade(0xFF66FF9C, 0.4 * glow));
        s.light(Atlas.Sprite.GLOW, 0, y + 0.1, 0, 1.7, 0, Colors.fade(0xFFFFC23C, 0.5 * glow));
        if (size > 0.02 && end < 1) {
            Spot place = new Spot(0, y - 0.36 * size, 0, yaw, 0, 0.05 * Math.sin(t * 5), size);
            // At the end it turns into gold dust from the top down.
            Voxels.Light dust = (argb, px, py, pz) -> py * 32 / 23 > 1.25 - end * 1.5
                    + 0.3 * Noise.at((int) (px * 32 + 40) * 31 + (int) (py * 32) * 57 + (int) (pz * 32 + 40) * 91, 692) ? 0
                            : argb;
            ClassicKit.model(s, ClassicModels.TOTEM, place, end > 0 ? dust : null);
            double beat = 0.25 + 0.2 * Math.sin(t * 7);
            ClassicKit.shine(s, ClassicModels.TOTEM, place, (argb, px, py, pz) -> argb == ClassicModels.GEM && end < 0.3
                    ? Colors.fade(argb, beat) : 0);
        }
        for (int i = 0; i < 34; i++) {
            double own = (t - 2.32 - 0.16 * (1 - i / 34.0)) / 0.32;
            if (own > 0 && own < 1) {
                double a = i * 2.399963;
                double r = 0.36 * s.rnd(i, 72) + 0.45 * own;
                double small = 0.09 * (1 - own);
                s.box(Math.cos(a) * r, y - 0.55 + 1.2 * i / 34 + own * 0.35, Math.sin(a) * r, small, small, small, a,
                        own * 5, 0, ClassicKit.tone(ClassicKit.GOLD, 0.5 + 0.5 * s.rnd(i, 73)), s.solid);
            }
        }
        ring(s, t, 0.05, 1.55, 18, 0.16, 1.15, ClassicKit.GOLD, 0xFFFFC23C);
        ring(s, t, 0.3, 1.15, 14, 0.8, -1.7, new int[] {0xFF0E6B3A, 0xFF16914D, 0xFF22B864, 0xFF45DD86, 0xFF8CFFB4},
                0xFF45FF8E);
        ClassicKit.flash(s, t, 0, 1, 0, 1.9, 0.4, 0xFFFFE28A);
        s.burst(t, 30, 0, 1, 0, 2.4, 5.2, 0.11, 1.6, s.solid, 0xFF45DD86, 0xFFFFD24A, 0xFF8CFFB4, 0xFFFFF0B0, 0xFF22B864);
        ClassicKit.motes(s, t, 26, 1.3, 2.4, 0.06, 2.5, 0xFFFFE27A, 0xFF7DFFB0);
    }

    /** Bricks that fly together into a turning ring and fall outwards at the end. */
    private static void ring(Scene s, double t, double start, double radius, int count, double y, double speed, int[] ramp,
            int light) {
        double open = Scene.out(t, start, 0.45);
        double shut = Scene.ease(t, 2.2, 0.5);
        if (open <= 0 || shut >= 1) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double a = Math.TAU * i / count + t * speed;
            double r = radius * open + 0.35 * shut;
            double wave = 0.09 * Math.sin(a * 3 + t * 5);
            double size = (1 - shut) * open;
            double step = i % 3 == 0 ? 1.35 : 1;
            s.box(Math.cos(a) * r, y + wave, Math.sin(a) * r, 0.14 * size, 0.13 * size * step, 0.36 * radius / 1.5 * size,
                    -a, 0, 0, ClassicKit.tone(ramp, i % 3 == 0 ? 0.86 : i % 3 == 1 ? 0.6 : 0.42), s.solid);
            if (i % 3 == 0) {
                s.light(Atlas.Sprite.GLOW, Math.cos(a) * r, y + wave, Math.sin(a) * r, 0.34 * size, 0,
                        Colors.fade(light, 0.7));
            }
        }
    }

    // ---- cherry blossom

    static void cherry(Scene s, double t) {
        double end = Scene.ease(t, 3.35, 0.55);
        double sway = 0.03 * Math.sin(t * 1.9) * Scene.ease(t, 0.8, 0.6);
        double tall = Scene.pop(t, 0.02, 0.62) * (1 - end);
        double wide = (0.25 + 0.75 * Scene.pop(t, 0.12, 0.62)) * (1 - end * 0.7);
        petalFloor(s, t);
        if (tall > 0.01) {
            Spot trunk = new Spot(0, 0, 0, 0.3, 0, 0, wide * 32 * GRID, tall * 32 * GRID, wide * 32 * GRID);
            Voxels.Bend lean = p -> {
                trunk.at(p);
                p[0] += sway * p[1] * p[1] * 0.35;
            };
            ClassicKit.model(s, TREE, lean);
        }
        for (int i = 0; i < CROWN.length; i++) {
            double[] c = CROWN[i];
            double open = Scene.pop(t, 0.5 + c[4], 0.42) * (1 - Scene.ease(t, 3.2 + c[4] * 0.8, 0.42));
            double breathe = 1 + 0.025 * Math.sin(t * 2.6 + i);
            boolean small = c[3] < 0.95;
            double size = c[3] * 32 / (small ? 8 : 12) * open * breathe;
            double cx = Math.cos(0.3) * c[0] + Math.sin(0.3) * c[2];
            double cz = -Math.sin(0.3) * c[0] + Math.cos(0.3) * c[2];
            if (size > 0.02) {
                Spot place = new Spot(cx + sway * 1.6 * c[1],
                        c[1] * (0.35 + 0.65 * Math.min(1.05, tall)) + 0.02 * Math.sin(t * 2.2 + i), cz, i * 1.3, 0,
                        0.03 * Math.sin(t * 1.7 + i), size);
                ClassicKit.model(s, small ? SMALL_BLOSSOM : BLOSSOM, place);
            }
        }
        s.light(Atlas.Sprite.GLOW, 0, 2.5, 0, 2.4, 0, Colors.fade(0xFFFF8FC0, 0.22 * Scene.hold(t, 0.6, 0.5, 3.1, 0.5)));
        for (int i = 0; i < 74; i++) {
            petal(s, t, i);
        }
        // A puff of petals when the crown opens.
        s.burst(t - 0.62, 24, 0, 2.4, 0, 2.4, 2.6, 0.08, 1.5, s.solid, 0xFFFBBFD8, 0xFFFFDDEB, 0xFFF29DC2);
    }

    /** Petals sail down in wide swings; the later ones leave when the tree goes. */
    private static void petal(Scene s, double t, int i) {
        double start = 0.75 + 2.2 * s.rnd(i, 95);
        double own = t - start;
        if (own <= 0) {
            return;
        }
        double a = i * 2.399963;
        double r = 0.35 + 1.35 * Math.sqrt(s.rnd(i, 96));
        double speed = 0.95 + 0.5 * s.rnd(i, 97);
        double y = Math.max(0.03 + 0.0004 * i, 2.1 + 0.9 * s.rnd(i, 98) - own * speed);
        double air = Math.clamp((y - 0.03) * 3, 0, 1);
        double fly = Math.min(own, 2.6 / speed);
        double swing = Math.sin(fly * 3.4 + i);
        double x = Math.cos(a) * r + 0.24 * swing + 0.22 * fly;
        double z = Math.sin(a) * r + 0.2 * Math.cos(fly * 2.7 + i) - 0.1 * fly;
        double size = Scene.ease(own, 0, 0.15) * (1 - Scene.ease(t, 3.5 + 0.2 * s.rnd(i, 99), 0.25));
        double wide = 0.09 * size;
        double pitch = air * (0.5 + 0.9 * swing);
        double yaw = a + fly * 1.6;
        s.box(x, y, z, wide, 0.014, wide * 1.5, yaw, pitch, air * swing * 0.6,
                ClassicKit.tone(PINK, 0.55 + 0.4 * s.rnd(i, 100)), s.solid);
    }

    /** A ring of grass and fallen petals in pixels around the trunk. */
    private static void petalFloor(Scene s, double t) {
        double grown = 1.85 * Scene.out(t, 0.1, 0.9) * (1 - Scene.ease(t, 3.45, 0.5));
        if (grown < 0.05) {
            return;
        }
        double fallen = Scene.ease(t, 0.9, 2.2);
        ClassicKit.floor(s.solid, 0.021, grown * 1.25, 0.125, (x, z) -> {
            double r = Math.hypot(x, z) / (grown * ClassicKit.ragged(x, z, 683));
            double g = ClassicKit.grain(x, z, 5);
            if (r > 1) {
                return 0;
            }
            if (g < 0.1 + 0.62 * fallen * (1.1 - r * 0.6)) {
                return ClassicKit.tone(PINK, 0.42 + 3.1 * g % 0.5);
            }
            return r > 0.62 + 0.3 * g ? 0 : g > 0.72 ? 0xFF6FBF5A : g > 0.4 ? 0xFF579E48 : 0xFF417F3C;
        });
    }
}
