package com.vinixy.vista.core;

/** Shapes and ways of placing them that the rebuilt kill effects share. */
final class ClassicKit {
    /** Paints one square of a picture on the floor; 0 leaves it empty. */
    interface Floor {
        int at(double x, double z);
    }

    /** Where a model stands: stretched, turned by roll, pitch and yaw in the order of Scene.box, then moved. */
    static final class Spot implements Voxels.Bend {
        private final double x;
        private final double y;
        private final double z;
        private final double[] m;

        Spot(double x, double y, double z, double yaw, double pitch, double roll, double wide, double tall, double deep) {
            this.x = x;
            this.y = y;
            this.z = z;
            double cy = Math.cos(yaw);
            double sy = Math.sin(yaw);
            double cp = Math.cos(pitch);
            double sp = Math.sin(pitch);
            double cr = Math.cos(roll);
            double sr = Math.sin(roll);
            m = new double[] {(cr * cy + sr * sp * sy) * wide, (cr * sp * sy - sr * cy) * tall, cp * sy * deep,
                sr * cp * wide, cr * cp * tall, -sp * deep,
                (sr * sp * cy - cr * sy) * wide, (sr * sy + cr * sp * cy) * tall, cp * cy * deep};
        }

        Spot(double x, double y, double z, double yaw, double pitch, double roll, double size) {
            this(x, y, z, yaw, pitch, roll, size, size, size);
        }

        @Override
        public void at(double[] p) {
            double px = p[0];
            double py = p[1];
            double pz = p[2];
            p[0] = x + m[0] * px + m[1] * py + m[2] * pz;
            p[1] = y + m[3] * px + m[4] * py + m[5] * pz;
            p[2] = z + m[6] * px + m[7] * py + m[8] * pz;
        }
    }

    static final int[] SMOKE = Pix.ramp(0x5A5560, 7);
    static final int[] CLOUD = {0xFF6F86B4, 0xFF8FA5CC, 0xFFB2C4E0, 0xFFD2DFF0, 0xFFEAF1F9, 0xFFF8FBFF, 0xFFFFFFFF};
    static final int[] STONE = Pix.ramp(0x85878C, 7);
    static final int[] GOLD = Pix.ramp(0xE9A820, 7);
    static final int[] SOUL = {0xFF0B3D52, 0xFF12667C, 0xFF1C93A6, 0xFF35BFCB, 0xFF6FE3E2, 0xFFB4F7F0, 0xFFF0FFFC};
    static final int[] FIRE = {0xFF7A1608, 0xFFB52A0A, 0xFFE34E0C, 0xFFF9801A, 0xFFFFB22E, 0xFFFFDC5E, 0xFFFFF7C4};
    /** What burning gas goes through while it cools: smoke, embers, orange, yellow, white. */
    private static final int[] HEAT = {0xFF28252C, 0xFF45404A, 0xFF69626C, 0xFF5E3A36, 0xFF9A2F14, 0xFFD94A0C, 0xFFFB7E17,
            0xFFFFAE2C,
        0xFFFFD850, 0xFFFFF3B4, 0xFFFFFFFF};
    /** Smoke that has cooled down completely still needs room for a darker underside. */
    static final double COOL = 0.1;
    private static final double[] FLICKER = {1, 0.35, 0.95, 0.5, 0.85, 0.4, 0.7, 0.55, 0.5, 0.3};

    private ClassicKit() {
    }

    // ---- placing

    /** A scene inside a turned and stretched place, for things built out of boxes. */
    static Scene in(Scene s, Spot spot) {
        return new Scene(bent(s.solid, spot), bent(s.glow, spot), s.width, s.height, s.viewer, s.color, 1);
    }

    private static Brush bent(Brush b, Voxels.Bend bend) {
        double[] p = new double[3];
        return new Brush((x, y, z, u, v, argb) -> {
            p[0] = x;
            p[1] = y;
            p[2] = z;
            bend.at(p);
            b.raw(p[0], p[1], p[2], u, v, argb);
        }, b.plain);
    }

    /** Voxels are made for the texture of worn things; here every corner uses the white spot of this one. */
    private static Brush plain(Brush b) {
        return new Brush((x, y, z, u, v, argb) -> b.point(b.plain, x, y, z, 0.5, 0.5, argb));
    }

    static void model(Scene s, Voxels v, Voxels.Bend spot) {
        v.draw(plain(s.solid), spot);
    }

    static void model(Scene s, Voxels v, Voxels.Bend spot, Voxels.Light light) {
        v.draw(plain(s.solid), spot, light);
    }

    /** Draws the parts of a model that shine: light gives 0 for all others. */
    static void shine(Scene s, Voxels v, Voxels.Bend spot, Voxels.Light light) {
        v.draw(plain(s.glow), spot, light);
    }

    /** The turn that makes the front of a model, which is towards -z, look at the local player. */
    static double facing(Scene s) {
        return Math.atan2(-s.viewer[0], -s.viewer[2]);
    }

    static int tone(int[] ramp, double t) {
        return Pix.tone(ramp, t);
    }

    /** From 0 for cold smoke to 1 for white heat, blending between the steps. */
    static int heat(double h) {
        double at = Math.clamp(h, 0, 1) * (HEAT.length - 1);
        int i = Math.min(HEAT.length - 2, (int) at);
        return Colors.mix(HEAT[i], HEAT[i + 1], at - i);
    }

    // ---- on the floor

    /** A picture made of flat squares, so marks on the floor look like pixel art. */
    static void floor(Brush b, double y, double reach, double cell, Floor paint) {
        int n = (int) Math.ceil(reach / cell);
        double h = cell / 2;
        for (int i = -n; i < n; i++) {
            for (int j = -n; j < n; j++) {
                double x = (i + 0.5) * cell;
                double z = (j + 0.5) * cell;
                int argb = paint.at(x, z);
                if (argb >>> 24 >= 3) {
                    b.point(b.plain, x - h, y, z - h, 0.5, 0.5, argb);
                    b.point(b.plain, x - h, y, z + h, 0.5, 0.5, argb);
                    b.point(b.plain, x + h, y, z + h, 0.5, 0.5, argb);
                    b.point(b.plain, x + h, y, z - h, 0.5, 0.5, argb);
                }
            }
        }
    }

    /** How far out a blot reaches in this direction, about 1, with tongues and bays. */
    static double ragged(double x, double z, int salt) {
        double turn = Math.atan2(z, x) / Math.TAU + 0.5;
        return 0.72 + 0.42 * Noise.smooth(turn * 11, 11, salt) + 0.16 * Noise.smooth(turn * 27, 27, salt + 1);
    }

    static double grain(double x, double z, int salt) {
        return Noise.at((int) Math.floor(x * 64) * 131 + (int) Math.floor(z * 64), 640 + salt);
    }

    /** Burnt ground: black in the middle, ash at the rim, with embers that go out one after the other. */
    static void scorch(Scene s, double t, double radius, double life, int ember) {
        double grown = radius * Scene.out(t, 0, 0.3) * (1 - 0.999 * Scene.ease(t, life - 0.45, 0.45));
        if (t <= 0 || grown < 0.03) {
            return;
        }
        int salt = 610 + (int) (s.rnd(1, 31) * 20);
        double cell = radius > 2 ? 0.16 : 0.125;
        floor(s.solid, 0.021, grown * 1.3, cell, (x, z) -> {
            double r = Math.hypot(x, z) / (grown * ragged(x, z, salt));
            double g = grain(x, z, 1);
            return r + g * 0.25 > 1.08 ? 0 : tone(SMOKE, 0.02 + 0.42 * r * r + 0.16 * g);
        });
        floor(s.glow, 0.03, grown * 1.1, cell, (x, z) -> {
            double r = Math.hypot(x, z) / (grown * ragged(x, z, salt));
            double g = grain(x, z, 2);
            double hot = (1.1 - r) * (0.4 + g) * (1 - Scene.ease(t, 0.1 + g * life * 0.6, life * 0.3));
            return g < 0.45 || r > 1 ? 0 : Colors.fade(Colors.mix(ember, Colors.WHITE, hot - 0.5),
                    hot * (0.7 + 0.3 * Math.sin(t * 9 + g * 40)));
        });
    }

    /** Flat jagged lines that fork while they grow outwards over the floor, and get thinner before they go. */
    static void cracks(Scene s, double t, int count, double length, double thick, double life, double y, int argb, Brush b) {
        double left = thick * (1 - Scene.ease(t, life - 0.4, 0.4));
        if (t <= 0 || left < 0.004) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double a = Math.TAU * (i + 0.5 * s.rnd(i, 55)) / count;
            double x = 0;
            double z = 0;
            for (int k = 0; k < 6; k++) {
                int key = i * 11 + k;
                double grown = Scene.out(t, k * 0.05, 0.08);
                if (grown <= 0) {
                    break;
                }
                a += (s.rnd(key, 56) - 0.5) * 1.1;
                double part = length / 6 * (0.7 + 0.6 * s.rnd(key, 57)) * grown;
                double nx = x + Math.cos(a) * part;
                double nz = z + Math.sin(a) * part;
                strip(s, x, z, nx, nz, left * (1 - k * 0.14), y, argb, b);
                if (k > 0 && k < 5 && s.rnd(key, 58) > 0.4) {
                    double fork = a + (s.rnd(key, 59) > 0.5 ? 0.9 : -0.9);
                    double far = length / 7 * (0.5 + 0.8 * s.rnd(key, 59)) * Scene.out(t, k * 0.05 + 0.08, 0.12);
                    strip(s, nx, nz, nx + Math.cos(fork) * far, nz + Math.sin(fork) * far, left * (0.55 - k * 0.06), y,
                            argb, b);
                }
                x = nx;
                z = nz;
            }
        }
    }

    private static void strip(Scene s, double x0, double z0, double x1, double z1, double thick, double y, int argb,
            Brush b) {
        double length = Math.hypot(x1 - x0, z1 - z0);
        s.box((x0 + x1) / 2, y, (z0 + z1) / 2, thick, 0.012, length + thick * 0.5, Math.atan2(x1 - x0, z1 - z0), 0, 0,
                argb, b);
    }

    /** A closed ring of blocks lying around the middle. A colour of 0 leaves a gap. */
    static void arcs(Scene s, int n, double r, double thick, double high, double y, double turn, Brush b, int... colors) {
        if (r <= 0.02 || thick <= 0 || high <= 0) {
            return;
        }
        double length = 2 * (r + thick / 2) * Math.tan(Math.PI / n);
        for (int k = 0; k < n; k++) {
            double a = Math.TAU * k / n + turn;
            s.box(Math.cos(a) * r, y, Math.sin(a) * r, thick, high, length, -a, 0, 0, colors[k % colors.length], b);
        }
    }

    /** Dust pushed outwards over the floor in small rolling puffs. */
    static void dust(Scene s, double t, int count, double from, double to, double size, double life, int[] ramp) {
        if (t < 0 || t > life) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double a = Math.TAU * (i + 0.7 * s.rnd(i, 32)) / count;
            double own = Math.clamp(t / life / (0.7 + 0.3 * s.rnd(i, 33)), 0, 1);
            double r = Scene.lerp(from, to * (0.8 + 0.3 * s.rnd(i, 34)), Scene.out(own, 0, 1));
            double big = size * (0.7 + 0.6 * s.rnd(i, 35)) * Math.sin(Math.PI * Math.pow(own, 0.45));
            puff(s, Math.cos(a) * r, big * 0.36 + own * 0.12, Math.sin(a) * r, big, a + own * 2, ramp);
        }
    }

    // ---- clouds and fire

    /** One lump of cloud, light on top and dark below. */
    static void puff(Scene s, double x, double y, double z, double size, double turn, int[] ramp) {
        puff(s, x, y, z, size, turn, tone(ramp, 0.92), tone(ramp, 0.62), tone(ramp, 0.3));
    }

    static void puff(Scene s, double x, double y, double z, double size, double turn, int top, int body, int low) {
        if (size < 0.015) {
            return;
        }
        double c = Math.cos(turn) * size;
        double n = Math.sin(turn) * size;
        s.box(x, y, z, size, size * 0.6, size * 0.92, turn, 0, 0, body, s.solid);
        s.box(x + c * 0.06, y + size * 0.3, z - n * 0.06, size * 0.7, size * 0.36, size * 0.66, turn, 0, 0, top, s.solid);
        s.box(x, y - size * 0.28, z, size * 0.76, size * 0.3, size * 0.7, turn, 0, 0, low, s.solid);
        s.box(x + c * 0.44, y - size * 0.05, z - n * 0.44, size * 0.4, size * 0.4, size * 0.5, turn, 0, 0,
                Colors.mix(top, body, 0.5), s.solid);
        s.box(x - c * 0.4 + n * 0.2, y - size * 0.1, z + n * 0.4 + c * 0.2, size * 0.42, size * 0.36, size * 0.42,
                turn, 0, 0, Colors.mix(body, low, 0.4), s.solid);
        if (size > 0.3) {
            // Patches of light and shade that stand out a little, so large lumps are not plain.
            s.box(x - c * 0.16, y + size * 0.12, z + n * 0.16, size * 0.42, size * 0.24, size * 0.97, turn, 0, 0,
                    Colors.mix(body, top, 0.55), s.solid);
            s.box(x + n * 0.12, y - size * 0.14, z + c * 0.12, size * 1.04, size * 0.2, size * 0.34, turn, 0, 0,
                    Colors.mix(body, low, 0.55), s.solid);
            s.box(x + c * 0.14 - n * 0.1, y + size * 0.4, z - n * 0.14 - c * 0.1, size * 0.4, size * 0.26, size * 0.36,
                    turn, 0, 0, Colors.mix(top, Colors.WHITE, 0.3), s.solid);
        }
    }

    /** A ball of burning gas: white hot at first, then every lump cools down to smoke while the whole cloud rises. */
    static void fireball(Scene s, double t, int count, double y, double radius, double rise, double size, double life) {
        if (t < 0 || t > life) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double late = 0.12 * s.rnd(i, 36);
            double own = Math.clamp((t - late) / (life - late), 0, 1);
            double up = 1 - 2 * (i + 0.5) / count;
            double flat = Math.sqrt(1 - up * up);
            double a = i * 2.399963;
            double r = radius * (0.35 + 0.65 * s.rnd(i, 37)) * Scene.out(own, 0, 0.5);
            double lift = rise * own * (0.45 + 0.8 * s.rnd(i, 38));
            double big = size * (0.65 + 0.7 * s.rnd(i, 39)) * Scene.out(own, 0, 0.14) * (1 - Math.pow(own, 2.4));
            double hot = Math.max(COOL, 1.1 - own * (1.5 + 0.9 * s.rnd(i, 40)) + 0.1 * up);
            puff(s, Math.cos(a) * flat * r, Math.max(big * 0.45, y + up * r * 0.8 + lift), Math.sin(a) * flat * r, big,
                    a + own * 1.4, heat(hot + 0.09), heat(hot), heat(hot - 0.1));
            if (hot > 0.42 && big > 0.03) {
                s.box(Math.cos(a) * flat * r, Math.max(big * 0.45, y + up * r * 0.8 + lift), Math.sin(a) * flat * r,
                        big * 1.1, big * 0.8, big * 1.05,
                        a + own * 1.4, 0, 0, Colors.fade(heat(hot - 0.22), Math.min(0.6, (hot - 0.42) * 1.6)), s.glow);
            }
        }
        double fire = Math.max(0, 1 - t / (life * 0.45));
        s.light(Atlas.Sprite.GLOW, 0, y + rise * 0.2 * t, 0, radius * 2.4, 0, Colors.fade(0xFFFF8A2A, 0.75 * fire));
    }

    /**
     * One flame standing on y: a hot core you cannot see through inside a shell of light, both leaning and flickering.
     * Its colours run from the dark tip to the bright foot along the ramp.
     */
    static void flame(Scene s, double x, double y, double z, double size, double time, int index, int[] ramp) {
        if (size < 0.03) {
            return;
        }
        double at = y;
        for (int k = 0; k < WIDE.length; k++) {
            double jump = Noise.smooth(time * 9 + index * 3.7 + k * 0.6, 97, 620 + k);
            double tall = size * (0.24 - 0.012 * k) * (0.75 + 0.5 * jump);
            double wide = size * WIDE[k] * (0.85 + 0.3 * jump);
            double lean = size * 0.06 * k * Math.sin(time * 7 - k * 0.7 + index * 2.1);
            double side = size * 0.05 * k * Math.cos(time * 5.3 - k * 0.6 + index * 1.3);
            double turn = index + k * 0.35 + time * 0.8;
            s.box(x + lean, at + tall / 2, z + side, wide * 0.68, tall, wide * 0.68, turn, 0, 0, tone(ramp, 0.88 - 0.11 * k),
                    s.solid);
            s.box(x + lean, at + tall / 2, z + side, wide, tall * 0.96, wide, turn, 0, 0,
                    Colors.fade(tone(ramp, 0.46 - 0.05 * k), 0.5), s.glow);
            at += tall * 0.92;
        }
        // Now and then a bit tears off and burns out above the tip.
        double off = (time * 1.9 + index * 0.37) % 1;
        double bit = size * 0.16 * (1 - off);
        s.box(x + size * 0.2 * Math.sin(index + time * 4), at + size * 0.6 * off, z, bit, bit, bit, off * 3, 0, 0,
                tone(ramp, 0.5), s.solid);
    }

    private static final double[] WIDE = {0.4, 0.52, 0.5, 0.4, 0.29, 0.19, 0.1};

    // ---- things that break

    /**
     * Pieces of something that filled a space wide and tall above y. They fly off outwards, tumble so that they land flat,
     * lie still and shrink away at the end of their life.
     */
    static void rubble(Scene s, double t, int count, double y, double wide, double tall, double speed, double up,
            double size,
                       double life, int... colors) {
        if (t < 0 || t > life) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double a = i * 2.399963 + 0.5 * s.rnd(i, 101);
            double from = wide / 2 * Math.sqrt(s.rnd(i, 102));
            double high = y + tall * s.rnd(i, 103);
            double fast = speed * (0.35 + 0.65 * s.rnd(i, 104));
            double rise = up * (0.3 + 0.7 * s.rnd(i, 105));
            double big = size * (0.55 + 0.9 * s.rnd(i, 106));
            double thin = big * (0.45 + 0.4 * s.rnd(i, 107));
            double rest = 0.025 + thin / 2;
            double land = (rise + Math.sqrt(rise * rise + 36 * Math.max(0, high - rest))) / 18;
            double air = Math.min(t, land);
            double slide = air + 0.16 * Scene.out(t, land, 0.35);
            double left = 1 - Scene.ease(t, life - 0.45 + 0.1 * s.rnd(i, 108), 0.35);
            double r = from + fast * slide;
            s.box(Math.cos(a) * r, high + rise * air - 9 * air * air + (t > land ? thin / 2 * (left - 1) : 0),
                    Math.sin(a) * r, big * left, thin * left,
                    big * (0.6 + 0.5 * s.rnd(i, 109)) * left, a + 5 * (s.rnd(i, 110) - 0.5) * slide,
                            (land - air) * (5 + 7 * s.rnd(i, 111)),
                    (land - air) * 4 * (s.rnd(i, 112) - 0.5), colors[(int) (s.rnd(i, 113) * colors.length)], s.solid);
        }
    }

    /** Burning lumps thrown far out, each dragging a tail of fire and smoke behind it. */
    static void comets(Scene s, double t, int count, double y, double speed, double up, double size, double life) {
        if (t < 0 || t > life) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double a = Math.TAU * (i + 0.6 * s.rnd(i, 114)) / count;
            double fast = speed * (0.6 + 0.4 * s.rnd(i, 115));
            double rise = up * (0.55 + 0.45 * s.rnd(i, 116));
            double land = (rise + Math.sqrt(rise * rise + 36 * y)) / 18;
            for (int k = 0; k < 7; k++) {
                double at = t - k * 0.05;
                if (at < 0) {
                    break;
                }
                double fly = Math.min(at, land);
                double r = fast * fly;
                double h = Math.max(0.08, y + rise * fly - 9 * fly * fly);
                double old = Math.max(0, at - land) + k * 0.05;
                double big = size * (k == 0 ? 1 : 0.95 - 0.09 * k)
                        * (1 - Scene.ease(t, land + 0.1 + (life - land - 0.4) * s.rnd(i, 117), 0.3))
                        * (k > 0 && at > land ? 0 : 1);
                if (k == 0) {
                    s.box(Math.cos(a) * r, h, Math.sin(a) * r, big, big, big, a + fly * 6, fly * 8, 0, 0xFF3A2C2E, s.solid);
                    s.box(Math.cos(a) * r, h, Math.sin(a) * r, big * 1.12, big * 0.4, big * 1.12, a + fly * 6, fly * 8, 0,
                            heat(0.72 - old * 0.6), s.solid);
                    s.light(Atlas.Sprite.GLOW, Math.cos(a) * r, h, Math.sin(a) * r, big * 2.4, 0,
                            Colors.fade(0xFFFF7A22, 0.7 - old * 0.6));
                } else {
                    double hot = 0.95 - k * 0.12 - t * 0.25;
                    s.box(Math.cos(a) * r, h + 0.02 * k, Math.sin(a) * r, big, big, big, a + k, k + fly * 3, 0, heat(hot),
                            s.solid);
                }
            }
        }
    }

    // ---- light

    /** A strike from the sky with branches. It flares up again a few times and jumps to a second shape. */
    static void bolt(Scene s, double t, double x, double z, double tall, double thick, double life, int argb, int index) {
        if (t < 0 || t > life) {
            return;
        }
        double strength = FLICKER[Math.min(FLICKER.length - 1, (int) (t * 24))] * (1 - Math.pow(t / life, 2));
        int shape = index * 400 + (t < 0.13 ? 0 : 200);
        double thin = thick * (0.55 + 0.45 * strength);
        int parts = (int) Math.ceil(tall / 0.52);
        double[] at = {x, 0, z};
        for (int i = 1; i <= parts; i++) {
            double loose = Math.min(1, i * 0.3) * 0.62;
            double[] to = {x + (s.rnd(shape + i, 41) - 0.5) * loose + 0.12 * i * (s.rnd(shape, 42) - 0.5),
                tall * i / parts + (s.rnd(shape + i, 43) - 0.5) * 0.3,
                        z + (s.rnd(shape + i, 44) - 0.5) * loose + 0.12 * i * (s.rnd(shape, 45) - 0.5)};
            streak(s, at, to, thin, argb, strength);
            if (i > 1 && i < 15 && s.rnd(shape + i, 46) > 0.52) {
                double a = s.rnd(shape + i, 47) * Math.TAU;
                double[] from = to;
                for (int b = 0; b < 4; b++) {
                    a += (s.rnd(shape + i * 7 + b, 48) - 0.5) * 1.8;
                    double[] tip = {from[0] + Math.cos(a) * 0.32, from[1] - 0.12 - 0.3 * s.rnd(shape + i * 7 + b, 49),
                            from[2] + Math.sin(a) * 0.32};
                    if (tip[1] > 0.05) {
                        streak(s, from, tip, thin * (0.55 - b * 0.12), argb, strength * 0.8);
                        from = tip;
                    }
                }
            }
            at = to;
        }
        s.glow.ground(Atlas.Sprite.GLOW, x, 0.04, z, 2.6, 0, Colors.fade(argb, 0.8 * strength));
        s.light(Atlas.Sprite.GLOW, x, 0.4, z, 1.5, 0, Colors.fade(argb, 0.7 * strength));
    }

    private static void streak(Scene s, double[] a, double[] b, double thick, int argb, double strength) {
        s.bar(a[0], a[1], a[2], b[0], b[1], b[2], thick * 0.8, Colors.mix(argb, Colors.WHITE, 0.85), s.solid);
        s.bar(a[0], a[1], a[2], b[0], b[1], b[2], thick * 2.2, Colors.fade(argb, 0.6 * strength), s.glow);
        s.bar(a[0], a[1], a[2], b[0], b[1], b[2], thick * 3.8, Colors.fade(argb, 0.13 * strength), s.glow);
    }

    /** A soft flash. It is weaker for somebody who stands close, so that it never whites out their view. */
    static void flash(Scene s, double t, double x, double y, double z, double size, double life, int argb) {
        double away = Math.hypot(Math.hypot(s.viewer[0] - x, s.viewer[1] + 1.6 - y), s.viewer[2] - z);
        s.flash(t, x, y, z, size, life, Colors.fade(argb, Math.clamp(0.4 + away / 9, 0.4, 0.95)));
    }

    /** Streaks shooting out evenly to all sides. They stretch, sink, twinkle and go out. */
    static void star(Scene s, double t, double x, double y, double z, int count, double radius, double thick, double life,
                     double fall, int... colors) {
        if (t < 0 || t > life) {
            return;
        }
        double left = 1 - t / life;
        for (int i = 0; i < count; i++) {
            double up = 1 - 2 * (i + 0.5) / count;
            double flat = Math.sqrt(1 - up * up);
            double a = i * 2.399963;
            double far = radius * (0.8 + 0.3 * s.rnd(i, 50));
            double head = far * Scene.out(t, 0, life * 0.75);
            double tail = far * Scene.out(t, life * 0.1, life * 0.85) * 0.94;
            double sink = fall * t * t;
            double old = Math.max(0, t - life * 0.16);
            double late = fall * old * old;
            int argb = colors[i % colors.length];
            double wink = left > 0.45 ? 1 : 0.35 + 0.65 * Noise.at(i * 17 + (int) (t * 20), 630);
            double dx = Math.cos(a) * flat;
            double dz = Math.sin(a) * flat;
            s.bar(x + dx * tail, y + up * tail - late, z + dz * tail, x + dx * head, y + up * head - sink, z + dz * head,
                    thick * Math.sqrt(left), Colors.fade(argb, Math.min(1, left * 1.8) * wink), s.glow);
            double dot = thick * 1.5 * Math.sqrt(left);
            s.box(x + dx * head, y + up * head - sink, z + dz * head, dot, dot, dot, a, up, 0,
                    Colors.mix(argb, Colors.WHITE, 0.45), s.solid);
            s.light(Atlas.Sprite.GLOW, x + dx * head, y + up * head - sink, z + dz * head, thick * 4.5 * left, 0,
                    Colors.fade(argb, 0.7 * wink));
        }
    }

    /** Wedges of light standing behind something, turned to the local player. */
    static void rays(Scene s, double x, double y, double z, int count, double length, double turn, int argb) {
        double yaw = facing(s);
        double rx = Math.cos(yaw);
        double rz = -Math.sin(yaw);
        int none = argb & 0xFFFFFF;
        for (int i = 0; i < count; i++) {
            double a = Math.TAU * i / count + turn;
            double far = length * (i % 2 == 0 ? 1 : 0.68);
            double wide = i % 2 == 0 ? 0.13 : 0.08;
            double bx = Math.cos(a - wide) * far;
            double by = Math.sin(a - wide) * far;
            double cx = Math.cos(a + wide) * far;
            double cy = Math.sin(a + wide) * far;
            s.glow.point(s.glow.plain, x, y, z, 0.5, 0.5, argb);
            s.glow.point(s.glow.plain, x + rx * bx, y + by, z + rz * bx, 0.5, 0.5, none);
            s.glow.point(s.glow.plain, x + rx * cx, y + cy, z + rz * cx, 0.5, 0.5, none);
            s.glow.point(s.glow.plain, x, y, z, 0.5, 0.5, argb);
        }
    }

    /** Small bits of light drifting up from the floor around the middle. */
    static void motes(Scene s, double t, int count, double radius, double rise, double size, double life, int... colors) {
        for (int i = 0; i < count; i++) {
            double start = s.rnd(i, 51) * life * 0.6;
            double own = (t - start) / (life * 0.4);
            if (own <= 0 || own >= 1) {
                continue;
            }
            double a = i * 2.399963 + own * 1.5;
            double r = radius * Math.sqrt(s.rnd(i, 52));
            double big = size * Math.sin(Math.PI * own) * (0.6 + 0.8 * s.rnd(i, 53));
            double y = own * rise * (0.6 + 0.6 * s.rnd(i, 54));
            int argb = colors[i % colors.length];
            s.box(Math.cos(a) * r, y + 0.05, Math.sin(a) * r, big, big, big, a, own * 4, 0, argb, s.solid);
            s.light(Atlas.Sprite.GLOW, Math.cos(a) * r, y + 0.05, Math.sin(a) * r, big * 2.6, 0, Colors.fade(argb, 0.8));
        }
    }

    // ---- figures

    /** Somebody in plain clothes made of boxes, 1.8 blocks tall, looking towards -z. lift raises the arms. */
    static void figure(Scene s, double lift, int[] ramp) {
        for (int side = -1; side <= 1; side += 2) {
            s.box(side * 0.12, 0.33, 0, 0.215, 0.66, 0.22, 0, 0, 0, tone(ramp, side < 0 ? 0.36 : 0.3), s.solid);
            s.box(side * 0.12, 0.05, -0.02, 0.225, 0.1, 0.27, 0, 0, 0, tone(ramp, 0.16), s.solid);
            double a = lift * 2.5;
            double y = 1.27 - Math.cos(a) * 0.27;
            double z = -Math.sin(a) * 0.27;
            s.box(side * 0.335, y, z, 0.2, 0.64, 0.21, 0, -a, side * 0.08, tone(ramp, 0.56), s.solid);
        }
        s.box(0, 1.0, 0, 0.45, 0.68, 0.23, 0, 0, 0, tone(ramp, 0.46), s.solid);
        s.box(0, 1.13, -0.008, 0.3, 0.42, 0.23, 0, 0, 0, tone(ramp, 0.62), s.solid);
        s.box(0, 0.7, 0, 0.46, 0.07, 0.24, 0, 0, 0, tone(ramp, 0.2), s.solid);
        s.box(0, 1.56, 0, 0.44, 0.44, 0.44, 0, 0, 0, tone(ramp, 0.76), s.solid);
        s.box(0, 1.71, 0.01, 0.47, 0.17, 0.46, 0, 0, 0, tone(ramp, 0.32), s.solid);
        for (int side = -1; side <= 1; side += 2) {
            s.box(side * 0.1, 1.54, -0.222, 0.08, 0.07, 0.01, 0, 0, 0, tone(ramp, 0.05), s.solid);
        }
    }

    /**
     * The ghost that leaves a body, standing on y. Its tail waves; gone runs from 0 to 1 and lets it come apart from the
     * tail upwards. reach lifts its arms, stretch pulls it long while it flies.
     */
    static void ghost(Scene s, double x, double y, double z, double yaw, double pitch, double size, double time,
            double reach,
                      double gone) {
        if (size <= 0.02 || gone >= 1) {
            return;
        }
        Spot spot = new Spot(x, y, z, yaw, pitch, 0.06 * Math.sin(time * 2.2), size);
        Voxels.Bend wave = p -> {
            double loose = Math.max(0, 1 - p[1] / 0.56);
            p[0] += 0.09 * loose * Math.sin(time * 5.5 + p[1] * 9);
            p[2] += 0.12 * loose * loose + 0.05 * loose * Math.sin(time * 4.1 + p[1] * 7);
            spot.at(p);
        };
        Voxels.Light apart = (argb, px, py, pz) -> {
            double keep = py / 0.95 + 0.35 * (Noise.at((int) (px * 32) * 31 + (int) (py * 32) * 57 + (int) (pz * 32) * 91,
                    640) - 0.5);
            return gone > 0 && keep < gone * 1.4 - 0.2 ? 0 : argb;
        };
        model(s, ClassicModels.GHOST, wave, apart);
        for (int side = -1; side <= 1; side += 2) {
            double a = 0.5 + reach * 1.7 + 0.18 * Math.sin(time * 3.2 + side);
            Spot arm = new Spot(side * 0.17, 0.5, -0.03, 0, 0, side * a, 1);
            Voxels.Bend hand = p -> {
                arm.at(p);
                spot.at(p);
            };
            if (gone < 0.6) {
                model(s, ClassicModels.GHOST_ARM, hand);
            }
        }
        double light = 1 - gone;
        s.light(Atlas.Sprite.GLOW, x, y + 0.55 * size, z, 1.15 * size, 0, Colors.fade(0xFF49C8DA, 0.42 * light));
    }
}
