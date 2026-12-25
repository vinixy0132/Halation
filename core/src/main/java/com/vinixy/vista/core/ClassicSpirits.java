package com.vinixy.vista.core;

import com.vinixy.vista.core.ClassicKit.Spot;

/** The rebuilt kill effects from other worlds: ghosts, an ender eye, a scythe, a black hole and the end of days. */
final class ClassicSpirits {
    private static final int[] VOID = {0xFF08040F, 0xFF170A2C, 0xFF2C1154, 0xFF4D1C8A, 0xFF7B32C4, 0xFFB45CF0, 0xFFE9B4FF};
    private static final int[] OBSIDIAN = Pix.ramp(0x2C2145, 7);
    private static final int[] END_STONE = Pix.ramp(0xDCD9A0, 7);
    private static final int[] DOOM = Pix.ramp(0x8E1A1E, 7);
    private static final int[] SCULK = {0xFF05141A, 0xFF08222B, 0xFF0B323C, 0xFF0F4752, 0xFF14606B, 0xFF1C8A90, 0xFF35C8C8};
    /** Hot and white near the hole, dark and violet at the rim. */
    private static final int[] DISC = {0xFFFFFFFF, 0xFFFFF1B8, 0xFFFFD25A, 0xFFFF9A2E, 0xFFF7602F, 0xFFD23A6A, 0xFF9A2FA8,
            0xFF5E2596, 0xFF371A66};
    private static final int[] SOOT = {0xFF08060B, 0xFF100C14, 0xFF19131F, 0xFF241B2B, 0xFF30253A, 0xFF3E304A, 0xFF4E3E5C};
    private static final Voxels HOLE = Voxels.of(-8, -8, -8, 8, 8, 8, (x, y, z) -> x * x + y * y + z * z > 60 ? 0
            : 0xFF040208);

    private ClassicSpirits() {
    }

    // ---- souls

    static void souls(Scene s, double t) {
        int cyan = 0xFF3FD0DA;
        double here = Scene.hold(t, 0, 0.4, 2.25, 0.45);
        soulSand(s, t, 1.5, 2.72);
        s.glow.lathe(24, 0.95, 0.03, 0.7, 3.1, Colors.fade(cyan, 0.2 * here), cyan & 0xFFFFFF);
        s.glow.lathe(24, 0.5, 0.03, 0.35, 2.6, Colors.fade(0xFFBFFFF8, 0.2 * here), cyan & 0xFFFFFF);
        for (int k = 0; k < 2; k++) {
            double own = (t - 0.45 * k) / 0.75;
            if (own > 0 && own < 1) {
                double r = Scene.lerp(0.3, 2.0, Scene.out(own, 0, 1));
                ClassicKit.arcs(s, 24, r, 0.1 * (1 - own), 0.12 * (1 - own), 0.09, 0, s.solid, ClassicKit.SOUL[5],
                        ClassicKit.SOUL[3]);
                s.glow.lathe(24, r, 0.03, r + 0.1, 0.5 * (1 - own), Colors.fade(cyan, 0.6 * (1 - own)), cyan & 0xFFFFFF);
            }
        }
        double up = Scene.ease(t, 0.25, 2.1);
        double size = 1.5 * Scene.pop(t, 0.05, 0.4);
        ClassicKit.ghost(s, 0.24 * Math.sin(t * 2.3) * up, 0.08 + 2.45 * up, 0.16 * Math.cos(t * 1.8) * up,
                ClassicKit.facing(s) + 0.45 * Math.sin(t * 1.5), 0,
                size, t, 0.15 + 0.85 * Scene.ease(t, 0.7, 1.0), Scene.ease(t, 2.05, 0.6));
        for (int k = 0; k < 4; k++) {
            double open = Scene.pop(t, 0.08 * k, 0.35) * (1 - Scene.ease(t, 2.2 + 0.06 * k, 0.3));
            double climb = Scene.ease(t, 0.3, 1.95);
            double a = Math.TAU * k / 4 + 0.5 + t * 1.75;
            double r = 1.25 - 0.38 * climb;
            double y = 0.3 + 2.1 * climb + 0.08 * Math.sin(t * 3 + k);
            double x = Math.cos(a) * r;
            double z = Math.sin(a) * r;
            if (open > 0.02) {
                // Lanterns hang back a little while they circle.
                ClassicKit.model(s, ClassicModels.LANTERN,
                        new Spot(x, y, z, -a, 0.3 + 0.1 * Math.sin(t * 5 + k), 0.12 * Math.sin(t * 4 + k * 2), 1.25 * open));
                s.light(Atlas.Sprite.GLOW, x, y + 0.2, z, 0.62 * open, 0, Colors.fade(cyan, 0.75));
            }
            for (int j = 1; j < 9; j++) {
                double back = a - j * 0.13;
                double small = 0.075 * (1 - j / 9.0) * open * Math.min(1, t * 2);
                s.cube(Math.cos(back) * r, y + 0.12 - 0.045 * j, Math.sin(back) * r, small, back, j,
                        ClassicKit.tone(ClassicKit.SOUL, 0.95 - 0.09 * j));
            }
        }
        wisps(s, t, 12, 2.6);
        ClassicKit.motes(s, t, 30, 1.2, 2.8, 0.06, 2.6, 0xFF6FE3E2, 0xFFD8FFFB, 0xFF35BFCB);
    }

    /** Little souls that swim upwards out of the ground, each with a head and a waving tail. */
    private static void wisps(Scene s, double t, int count, double life) {
        for (int i = 0; i < count; i++) {
            double start = 0.15 + (life - 1.3) * i / count;
            double own = (t - start) / 1.1;
            if (own <= 0 || own >= 1) {
                continue;
            }
            double a = i * 2.399963;
            double r = 0.45 + 0.85 * s.rnd(i, 200);
            double shine = Math.sin(Math.PI * Math.pow(own, 0.7));
            for (int j = 0; j < 7; j++) {
                double at = own - j * 0.035;
                if (at < 0) {
                    break;
                }
                double b = a + 1.3 * at + 0.25 * Math.sin(at * 13 + i);
                double size = 0.13 * (1 - j * 0.125) * shine;
                s.box(Math.cos(b) * r, 0.05 + 2.3 * at, Math.sin(b) * r, size, size * 1.2, size, -b, 0, 0,
                        ClassicKit.tone(ClassicKit.SOUL, 0.97 - 0.11 * j), s.solid);
                if (j == 0) {
                    s.light(Atlas.Sprite.GLOW, Math.cos(b) * r, 0.05 + 2.3 * at, Math.sin(b) * r, 0.36 * shine, 0,
                            0xA03FD0DA);
                }
            }
        }
    }

    /** Dark sand in pixels with hollow faces that glow. */
    private static void soulSand(Scene s, double t, double radius, double life) {
        double grown = radius * Scene.out(t, 0, 0.45) * (1 - 0.999 * Scene.ease(t, life - 0.5, 0.48));
        if (grown < 0.04) {
            return;
        }
        int[] sand = {0xFF17120F, 0xFF241B17, 0xFF33271F, 0xFF443429, 0xFF574436};
        ClassicKit.floor(s.solid, 0.021, grown * 1.3, 0.1, (x, z) -> {
            double r = Math.hypot(x, z) / (grown * ClassicKit.ragged(x, z, 750));
            return r > 1 ? 0 : ClassicKit.tone(sand,
                    0.75 - 0.35 * r + 0.4 * (ClassicKit.grain(x, z, 11) - 0.5) - (face(x, z) ? 0.6 : 0));
        });
        ClassicKit.floor(s.glow, 0.03, grown * 1.3, 0.1, (x, z) -> {
            double r = Math.hypot(x, z) / (grown * ClassicKit.ragged(x, z, 750));
            double beat = 0.55 + 0.45 * Math.sin(t * 5 - r * 5);
            return r > 0.95 || !face(x, z) ? 0 : Colors.fade(0xFF4FE0E4, 0.85 * beat);
        });
    }

    /** Two eyes and a mouth in every cell of eight by eight pixels, some of them left out. */
    private static boolean face(double x, double z) {
        int px = (int) Math.floor(x * 10 + 400);
        int pz = (int) Math.floor(z * 10 + 400 + 3 * (px / 8 % 2));
        if (Noise.at(px / 8 * 31 + pz / 8, 751) < 0.3) {
            return false;
        }
        int u = px % 8;
        int v = pz % 8;
        return v >= 2 && v <= 3 && (u == 2 || u == 5) || v >= 5 && v <= 6 && (u == 3 || u == 4);
    }

    // ---- ender

    static void ender(Scene s, double t) {
        double pull = Scene.ease(t, 1.5, 0.45);
        double shut = Scene.ease(t, 2.0, 0.45);
        portal(s, t, 1.32 * Scene.out(t, 0.05, 0.4) * (1 - 0.999 * shut));
        double eyeY = 1.05 + 0.65 * Scene.ease(t, 0.35, 1.0);
        for (int k = 0; k < 12; k++) {
            // Frame blocks slam into place one after the other and light up.
            double a = Math.TAU * k / 12;
            double drop = Scene.ease(t, 0.03 * k, 0.16);
            double size = drop * (1 - Scene.ease(t, 1.95 + 0.015 * k, 0.3));
            double y = 0.13 + 0.9 * (1 - drop) + 0.04 * Math.sin(t * 6 + k) * pull;
            double r = 1.55 - 0.5 * Scene.ease(t, 1.95, 0.35);
            double x = Math.cos(a) * r;
            double z = Math.sin(a) * r;
            if (size <= 0.02) {
                continue;
            }
            s.box(x, y, z, 0.3 * size, 0.24 * size, 0.42 * size, -a, 0, 0, ClassicKit.tone(END_STONE, 0.45 + 0.2 * (k % 2)),
                    s.solid);
            s.box(x, y - 0.06 * size, z, 0.315 * size, 0.05 * size, 0.435 * size, -a, 0, 0, ClassicKit.tone(END_STONE, 0.2),
                    s.solid);
            s.box(x, y + 0.13 * size, z, 0.33 * size, 0.06 * size, 0.45 * size, -a, 0, 0, 0xFF2E5E57, s.solid);
            double lit = Scene.pop(t, 0.22 + 0.035 * k, 0.15);
            s.box(x, y + 0.18 * size, z, 0.16 * lit * size, 0.09 * size, 0.18 * lit * size, -a, 0, 0, ClassicModels.IRIS,
                    s.solid);
            s.light(Atlas.Sprite.GLOW, x, y + 0.2, z, 0.3 * lit * size, 0, 0xA062F5C8);
        }
        for (int k = 0; k < 14; k++) {
            shard(s, t, k, eyeY);
        }
        enderEye(s, t, eyeY);
        for (int i = 0; i < 64; i++) {
            // Violet bits are drawn in from all sides, faster and faster.
            double cycle = t * (0.9 + 0.5 * s.rnd(i, 210)) + s.rnd(i, 211);
            double own = cycle - Math.floor(cycle);
            double shine = Scene.hold(t, 0.1, 0.4, 1.8, 0.2) * Math.sin(Math.PI * own);
            double r = 1.9 * (1 - own * own) * (0.5 + 0.5 * s.rnd(i, 212));
            double a = i * 2.399963 + own * 2.6 + Math.floor(cycle);
            double y = Scene.lerp(0.1 + 2.2 * s.rnd(i, 213), eyeY, own * own);
            double size = 0.075 * shine * (0.6 + 0.8 * s.rnd(i, 214));
            s.box(Math.cos(a) * r, y, Math.sin(a) * r, size, size, size, a, own * 5, 0,
                    ClassicKit.tone(VOID, 0.6 + 0.4 * s.rnd(i, 215)), s.solid);
            s.light(Atlas.Sprite.GLOW, Math.cos(a) * r, y, Math.sin(a) * r, size * 2.2, 0, 0x90A040FF);
        }
        double burst = t - 2.05;
        ClassicKit.flash(s, burst, 0, eyeY, 0, 3, 0.4, 0xFFC070FF);
        ClassicKit.star(s, burst, 0, eyeY, 0, 34, 1.9, 0.08, 0.65, 0.6, 0xFFB45CF0, 0xFFFF7AE8, 0xFF62F5C8, 0xFFE9B4FF);
        ClassicKit.rubble(s, burst, 30, eyeY - 0.2, 0.3, 0.4, 2.6, 2.6, 0.12, 0.72, OBSIDIAN[1], OBSIDIAN[3], VOID[4],
                0xFF2E8E80, OBSIDIAN[5]);
        double own = burst / 0.6;
        if (own > 0 && own < 1) {
            double r = Scene.lerp(0.2, 2.8, Scene.out(own, 0, 1));
            ClassicKit.arcs(s, 30, r, 0.12 * (1 - own), 0.14 * (1 - own), 0.1, 0, s.solid, VOID[5], VOID[6]);
            s.glow.lathe(30, r, 0.03, r + 0.1, 0.6 * (1 - own), Colors.fade(0xFFB45CF0, 0.7 * (1 - own)), 0x00B45CF0);
        }
    }

    /** The eye looks left and right, then straight at you, blinks and closes for good. */
    private static void enderEye(Scene s, double t, double y) {
        double size = 1.65 * Scene.pop(t, 0.25, 0.35) * (1 + 0.45 * Scene.ease(t, 1.7, 0.25))
                * (1 - Scene.ease(t, 1.95, 0.1));
        if (size <= 0.02) {
            return;
        }
        double look = 0.75 * Scene.ease(t, 0.65, 0.08) - 1.5 * Scene.ease(t, 0.95, 0.09) + 0.75 * Scene.ease(t, 1.25, 0.1);
        double shake = 0.03 * Scene.ease(t, 1.5, 0.4) * Math.sin(t * 80);
        double yaw = ClassicKit.facing(s) + look + 5 * Math.pow(1 - Math.min(1, t / 0.65), 2);
        double lid = 1 - Math.exp(-Math.pow((t - 1.12) / 0.045, 2)) - Math.exp(-Math.pow((t - 1.5) / 0.045, 2))
                - Scene.ease(t, 1.82, 0.1);
        Spot place = new Spot(shake, y + 0.04 * Math.sin(t * 5), 0, yaw, 0.12 * Math.sin(t * 2.3), 0, size);
        ClassicKit.model(s, ClassicModels.EYEBALL, place, (argb, x, py, z) -> {
            boolean inside = argb == ClassicModels.IRIS || argb == 0xFF061A18 || argb == 0xFF0E4A44;
            return inside && Math.abs(py + 0.02) > 0.15 * lid ? 0xFF17605A : argb;
        });
        if (lid > 0.4) {
            ClassicKit.shine(s, ClassicModels.EYEBALL, place, (argb, x, py, z) -> argb == ClassicModels.IRIS
                    && Math.abs(py + 0.02) <= 0.15 * lid ? Colors.fade(argb, 0.45) : 0);
        }
        s.light(Atlas.Sprite.GLOW, 0, y, 0, 0.95 * size / 1.65, 0, 0x8030C8A0);
    }

    private static void shard(Scene s, double t, int k, double eyeY) {
        double start = 0.12 + 0.025 * k;
        double own = t - start;
        double fold = Scene.ease(t, 1.5 + 0.018 * k, 0.4);
        if (own <= 0 || fold >= 1) {
            return;
        }
        double a = Math.TAU * k / 14 + own * (2.6 + 5 * fold);
        double r = Scene.lerp(Scene.lerp(0.5, 1.75, Scene.out(own, 0, 0.4)) - 0.3 * Scene.ease(t, 0.7, 0.8), 0.1, fold);
        double y = Scene.lerp(1.0 + (k % 2 == 0 ? 0.4 : -0.32) + 0.12 * Math.sin(t * 3 + k), eyeY, fold);
        double size = Scene.pop(own, 0, 0.3) * (1 - fold * 0.75);
        Scene in = ClassicKit.in(s, new Spot(Math.cos(a) * r, y, Math.sin(a) * r, -a, 0.35 + fold, 0.4 * Math.sin(t * 2 + k),
                size));
        in.box(0, 0, 0, 0.17, 0.42, 0.15, 0, 0, 0, OBSIDIAN[k % 2 == 0 ? 2 : 3], in.solid);
        in.box(0.02, 0.26, 0, 0.1, 0.16, 0.09, 0, 0, 0, OBSIDIAN[4], in.solid);
        in.box(-0.02, -0.27, 0.01, 0.09, 0.16, 0.08, 0, 0, 0, OBSIDIAN[1], in.solid);
        in.box(-0.05, 0.05, -0.004, 0.05, 0.22, 0.16, 0, 0, 0, OBSIDIAN[5], in.solid);
        if (k % 2 == 0) {
            in.box(0.045, -0.06, 0, 0.035, 0.2, 0.17, 0, 0, 0, 0xFFC45CFF, in.solid);
            in.box(0.045, -0.06, 0, 0.07, 0.24, 0.2, 0, 0, 0, 0x80A040FF, in.glow);
        }
    }

    /** A hole full of slowly turning night. */
    private static void portal(Scene s, double t, double r) {
        if (r < 0.04) {
            return;
        }
        ClassicKit.floor(s.solid, 0.023, r, 0.1, (x, z) -> {
            double d = Math.hypot(x, z);
            if (d > r) {
                return 0;
            }
            double turn = Math.atan2(z, x) + 2.4 * d - t * 2.2;
            double cloud = Noise.cloud(Math.cos(turn) * d * 2.2 + 30, Math.sin(turn) * d * 2.2 + 30, 760);
            double arm = 0.5 + 0.5 * Math.sin(turn * 3);
            double star = ClassicKit.grain(x, z, 12);
            if (star > 0.965 && Math.sin(t * 6 + star * 900) > 0) {
                return 0xFFB8FFF0;
            }
            return ClassicKit.tone(VOID, 0.05 + 0.75 * cloud * arm + 0.2 * Math.pow(d / 1.3, 3));
        });
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.034, 0, r * 1.6, 0, 0x707A30D0);
        s.glow.lathe(28, r, 0.03, r * 0.8, 0.9 * Math.min(1, r), 0x489A48FF, 0x009A48FF);
    }

    // ---- soul harvest

    static void soulHarvest(Scene s, double t) {
        double cut = 0.55;
        double end = 1 - Scene.ease(t, 2.55, 0.5);
        sculk(s, t, end);
        ClassicKit.cracks(s, t - cut, 7, 2.1, 0.12, 2.5, 0.032, 0xFF061418, s.solid);
        ClassicKit.cracks(s, t - cut, 7, 2.1, 0.07, 2.5, 0.042, Colors.fade(ClassicModels.EDGE, 0.8 * end), s.glow);
        scythe(s, t);
        double own = t - cut;
        ClassicKit.flash(s, own, 0, 1.05, 0, 1.9, 0.3, 0xFF7DF3EE);
        ClassicKit.star(s, own, 0, 1.05, 0, 18, 1.5, 0.05, 0.45, 0.8, 0xFF7DF3EE, 0xFFE4FFFB);
        if (own > 0) {
            double open = Scene.out(own, 0, 0.35) * end;
            double spin = t * 2.1;
            ClassicKit.arcs(s, 26, 1.5 * open, 0.11 * open, 0.07 * open, 0.07, spin, s.solid, SCULK[2], SCULK[3], SCULK[5],
                    SCULK[2], 0);
            ClassicKit.arcs(s, 20, 1.22 * open, 0.05 * open, 0.05 * open, 0.06, -spin * 1.4, s.solid, ClassicModels.EDGE, 0);
            s.glow.lathe(26, 1.5 * open, 0.03, 1.55 * open, 0.35, Colors.fade(ClassicModels.EDGE, 0.4 * open), 0x005FE6E4);
        }
        harvested(s, t);
        ClassicKit.motes(s, own, 22, 1.2, 2.2, 0.055, 2.2, 0xFF6FE3E2, 0xFFD8FFFB);
    }

    /** The scythe is drawn back, swings down through the middle and swings out behind. */
    private static void scythe(Scene s, double t) {
        double size = 1.75 * Scene.pop(t, 0, 0.25) * (1 - Scene.ease(t, 0.85, 0.28));
        if (size <= 0.02) {
            return;
        }
        double back = Scene.ease(t, 0.18, 0.22);
        double swing = Math.pow(Scene.ease(t, 0.42, 0.24), 1.3);
        double lean = -0.12 - 0.5 * back + 1.85 * swing + 0.18 * Scene.out(t, 0.66, 0.3);
        double yaw = ClassicKit.facing(s);
        Scene in = ClassicKit.in(s, new Spot(0, 0, 0, yaw, 0, 0, 1));
        double gx = 1.05 - 0.35 * swing;
        double gy = 0.55 + 0.1 * back;
        double arm = 0.85;
        Spot flat = new Spot(gx - Math.sin(lean) * arm, gy + Math.cos(lean) * arm, -0.34, 0, 0, lean, size);
        Spot turned = new Spot(0, 0, 0, yaw, 0, 0, 1);
        Voxels.Bend place = p -> {
            flat.at(p);
            turned.at(p);
        };
        ClassicKit.model(s, ClassicModels.SCYTHE, place);
        ClassicKit.shine(s, ClassicModels.SCYTHE, place, (argb, x, y, z) -> argb == ClassicModels.EDGE
                || argb == ClassicModels.SOUL_LIGHT ? Colors.fade(argb, 0.7) : 0);
        // The edge leaves an arc of light in the air.
        double fade = 1 - Scene.ease(t, 0.62, 0.26);
        for (int k = 0; k < 26; k++) {
            double a = Scene.lerp(-0.62, 1.23, k / 25.0);
            if (a > lean || t < 0.42) {
                break;
            }
            double old = Math.clamp(1 - (lean - a) * 0.6, 0, 1) * fade * Math.min(1, 0.15 + k * 0.12);
            for (int j = 0; j < 3; j++) {
                double far = 1.75 + 0.14 * j;
                double tilt = a + 0.42;
                in.box(gx - Math.sin(tilt) * far, gy + Math.cos(tilt) * far, -0.34, 0.14, 0.15 * old, 0.03, 0, 0, tilt,
                        Colors.fade(j == 1 ? 0xFFE4FFFB : ClassicModels.EDGE, 0.75 * old), in.glow);
            }
        }
    }

    /** The soul comes out of the cut, looks around and is drawn into the one who won it. */
    private static void harvested(Scene s, double t) {
        double rise = Scene.ease(t, 0.6, 0.95);
        double away = Math.sqrt(s.viewer[0] * s.viewer[0] + s.viewer[1] * s.viewer[1] + s.viewer[2] * s.viewer[2]);
        // It stops short of the player, so that it does not cover their view. From far away it just goes up.
        boolean near = away < 48;
        double part = near ? Math.max(0, 1 - 0.9 / Math.max(0.9, away)) : 0;
        double[] goal = near ? new double[] {s.viewer[0] * part, s.viewer[1] * part + 0.75, s.viewer[2] * part}
                : new double[] {0, 7, 0};
        double yaw = ClassicKit.facing(s);
        if (t > 0.58 && t < 2.68) {
            double[] p = flight(t, rise, goal);
            double fly = Scene.ease(t, 1.5, 0.35);
            double small = 1 - 0.6 * Scene.ease(t, 2.2, 0.45);
            double turn = 6 * Math.pow(1 - Math.min(1, (t - 0.58) / 0.9), 2);
            ClassicKit.ghost(s, p[0], p[1], p[2], yaw + turn, near ? -1.15 * fly : 0, 1.35 * Scene.pop(t, 0.58, 0.3) * small,
                    t, 0.2 + 0.8 * Scene.ease(t, 0.9, 0.5), Scene.ease(t, 2.5, 0.18) * 0.99);
            for (int k = 1; k < 22; k++) {
                double at = t - k * 0.028;
                if (at < 1.45) {
                    break;
                }
                double[] q = flight(at, 1, goal);
                double size = 0.2 * (1 - k / 22.0) * small;
                double a = k * 2.4;
                double off = 0.05 + 0.014 * k;
                s.box(q[0] + Math.cos(a) * off, q[1] + 0.06 + Math.sin(a) * off, q[2] + Math.sin(a * 1.7) * off, size, size,
                        size, a + t * 3, a, 0, ClassicKit.tone(ClassicKit.SOUL, 0.98 - k * 0.035), s.solid);
                s.light(Atlas.Sprite.GLOW, q[0], q[1] + 0.06, q[2], size * 2.6, 0, 0x702FC4CE);
            }
        }
        double hit = t - 2.62;
        if (hit > 0 && near) {
            ClassicKit.flash(s, hit, goal[0], goal[1] + 0.2, goal[2], 0.8, 0.3, 0xB07DF3EE);
            ClassicKit.star(s, hit, goal[0], goal[1] + 0.2, goal[2], 16, 0.75, 0.05, 0.5, 0.5, 0xFF7DF3EE, 0xFFE4FFFB,
                    0xFF2FA8B4);
            double own = hit / 0.5;
            if (own < 1) {
                Scene there = ClassicKit.in(s, new Spot(goal[0], s.viewer[1], goal[2], 0, 0, 0, 1));
                double r = Scene.lerp(0.2, 1.4, Scene.out(own, 0, 1));
                ClassicKit.arcs(there, 20, r, 0.1 * (1 - own), 0.08 * (1 - own), 0.06, 0, there.solid, ClassicModels.EDGE,
                        SCULK[4]);
            }
        }
    }

    private static double[] flight(double t, double rise, double[] goal) {
        double p = Math.clamp((t - 1.5) / 1.12, 0, 1);
        double e = p * p * (0.4 + 0.6 * p);
        double y = 0.1 + 1.9 * rise + 0.05 * Math.sin(t * 4);
        return new double[] {goal[0] * e + 0.14 * Math.sin(t * 3) * rise * (1 - p),
                Scene.lerp(y, goal[1], e) + 0.8 * Math.sin(Math.PI * p), goal[2] * e};
    }

    /** Sculk creeps out of the wound, with veins that beat. */
    private static void sculk(Scene s, double t, double end) {
        double grown = 1.75 * Scene.out(t, 0.5, 0.7) * Math.max(0.001, end);
        if (t < 0.5 || grown < 0.04) {
            return;
        }
        ClassicKit.floor(s.solid, 0.021, grown * 1.3, 0.1, (x, z) -> {
            double r = Math.hypot(x, z) / (grown * ClassicKit.ragged(x, z, 770));
            double g = ClassicKit.grain(x, z, 13);
            double vein = Math.abs(Noise.flat(x * 2.6 + 40, z * 2.6 + 40, 771) - 0.5);
            if (r > 1 || r > 0.8 && g > 0.55) {
                return 0;
            }
            double beat = 0.5 + 0.5 * Math.sin(t * 8 - r * 7);
            return vein < 0.05 ? ClassicKit.tone(SCULK, 0.62 + 0.36 * beat) : g > 0.96 ? ClassicModels.EDGE
                    : ClassicKit.tone(SCULK, 0.05 + 0.4 * g);
        });
    }

    // ---- black hole

    static void blackHole(Scene s, double t) {
        double y = 1.95;
        double blow = t - 2.88;
        double open = Scene.pop(t, 0.1, 0.5) * (1 - Scene.ease(t, 2.6, 0.28));
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.034, 0, 2.6, 0, Colors.fade(0xFF7B32C4, 0.45 * open));
        drain(s, t);
        if (open > 0.01) {
            double grow = open * (1 + 0.1 * Scene.ease(t, 0.6, 1.9));
            double shiver = 0.02 * Scene.ease(t, 2.1, 0.5) * Math.sin(t * 95);
            ClassicKit.model(s, HOLE, new Spot(shiver, y, 0, t * 0.4, 0.3, 0.2, 2.05 * grow));
            Scene halo = ClassicKit.in(s, new Spot(shiver, y, 0, ClassicKit.facing(s), 0, 0, grow));
            for (int k = 0; k < 40; k++) {
                // Light bent around the hole: a thin upright ring, brighter where the disc comes towards you.
                double a = Math.TAU * k / 40;
                double side = 0.65 + 0.35 * Math.cos(a - 2.6);
                halo.box(Math.cos(a) * 0.62, Math.sin(a) * 0.62, 0, 0.05 + 0.03 * side, 0.105, 0.05, 0, 0, a, side > 0.8
                        ? DISC[0] : DISC[1], halo.solid);
                for (int j = 0; j < 3; j++) {
                    double far = 0.685 + 0.075 * j;
                    halo.box(Math.cos(a) * far, Math.sin(a) * far, 0, 0.075, 0.104 + 0.012 * j, 0.03, 0, 0, a,
                            Colors.fade(DISC[2 + j], (0.62 - 0.21 * j) * side), halo.glow);
                }
            }
            s.light(Atlas.Sprite.GLOW, 0, y, 0, 2.5 * grow, 0, 0x66C04AE0);
            disc(s, t, y, grow);
            for (int i = 0; i < 26; i++) {
                double cycle = t * 0.85 + s.rnd(i, 220);
                double own = cycle - Math.floor(cycle);
                double r = 0.6 + 2.6 * Math.pow(1 - own, 1.4);
                double a = i * 2.399963 + 1.4 / (r + 0.1) * 2.2 + Math.floor(cycle) * 1.7;
                double b = a - 0.16 / r;
                double h = (s.rnd(i, 221) - 0.5) * 2.4 * (r - 0.5) * 0.6;
                double shine = Math.sin(Math.PI * own) * open;
                s.bar(Math.cos(a) * r, y + h, Math.sin(a) * r, Math.cos(b) * (r + 0.14), y + h * 1.07,
                        Math.sin(b) * (r + 0.14), 0.03, Colors.fade(0xFFD9A0FF, shine), s.glow);
            }
        }
        for (int i = 0; i < 24; i++) {
            falling(s, t, i, y);
        }
        blowUp(s, blow, y);
    }

    /** Rings of hot matter; the closer to the hole, the brighter and the faster. */
    private static void disc(Scene s, double t, double y, double grow) {
        Scene in = ClassicKit.in(s, new Spot(0, y, 0, 0.5, 0.36 + 0.05 * Math.sin(t * 1.3), 0.16, grow));
        double away = Math.atan2(s.viewer[2], s.viewer[0]);
        for (int ring = 0; ring < 9; ring++) {
            double r = 0.8 + ring * 0.145;
            int count = 16 + ring * 3;
            double wide = Scene.out(t, 0.2 + 0.05 * ring, 0.4);
            double spin = t * 5.2 / Math.pow(r, 1.5);
            double length = Math.TAU * r / count;
            for (int k = 0; k < count; k++) {
                double gap = s.rnd(ring * 50 + k, 222);
                if (gap < 0.08 + ring * 0.055) {
                    continue;
                }
                double a = Math.TAU * k / count + spin;
                double toward = 0.72 + 0.28 * Math.cos(a - away - 1.3);
                double x = Math.cos(a) * r * wide;
                double z = Math.sin(a) * r * wide;
                int argb = DISC[Math.min(8, ring + (gap > 0.7 ? 1 : 0))];
                in.box(x, 0.012 * (k % 3), z, 0.11, 0.035, length * 0.96, -a, 0, 0,
                        Colors.mix(0xFF12061C, argb, 0.45 + 0.55 * toward), in.solid);
                if (ring < 7) {
                    in.box(x, 0.012 * (k % 3), z, 0.15, 0.09, length * 1.05, -a, 0, 0,
                            Colors.fade(argb, (0.42 - ring * 0.045) * toward), in.glow);
                }
            }
        }
    }

    /** A piece of the floor breaks loose, circles in, is drawn out long and swallowed. */
    private static void falling(Scene s, double t, int i, double y) {
        double start = 0.12 + 1.5 * i / 24;
        double own = (t - start) / (0.85 + 0.35 * s.rnd(i, 223));
        if (own <= 0 || own >= 1) {
            return;
        }
        double a = i * 2.399963 + 3.8 * own * own * own;
        double from = 1.3 + 1.7 * s.rnd(i, 224);
        double r = Scene.lerp(from, 0.2, Math.pow(own, 1.7));
        double h = Scene.lerp(0.05, y, Scene.ease(own, 0, 0.92));
        double size = (0.24 + 0.24 * s.rnd(i, 225)) * Scene.ease(own, 0, 0.08) * (1 - Math.pow(own, 5));
        double pull = Math.pow(own, 4) * 3.2;
        double turn = own * 6;
        int rock = i % 4 == 0 ? OBSIDIAN[3] : ClassicKit.tone(ClassicKit.STONE, 0.25 + 0.55 * s.rnd(i, 226));
        Scene in = ClassicKit.in(s, new Spot(Math.cos(a) * r, h, Math.sin(a) * r, -a, 0, 0, 1));
        double calm = 1 - Math.min(1, pull);
        in.box(0, 0, 0, size * (1 - 0.6 * own * own), size * 0.6 * (1 - 0.5 * own * own), size * (1 + pull), 0, turn * calm,
                turn * 0.6 * calm, Colors.mix(rock, 0xFFFFA24A, Math.pow(own, 3) * 0.8), in.solid);
        in.box(0, 0, 0, size * 0.7 * (1 - 0.6 * own * own), size * 0.72 * (1 - 0.5 * own * own), size * 0.8 * (1 + pull), 0,
                turn * calm, turn * 0.6 * calm,
                Colors.mix(Colors.mix(rock, Colors.WHITE, 0.2), 0xFFFFC36B, Math.pow(own, 3) * 0.8), in.solid);
    }

    /** The floor under the hole: dark, with streaks that are drawn to the middle. */
    private static void drain(Scene s, double t) {
        double grown = 2 * Scene.out(t, 0.05, 0.7) * (1 - 0.999 * Scene.ease(t, 3.0, 0.45));
        if (grown < 0.04) {
            return;
        }
        ClassicKit.floor(s.solid, 0.021, grown * 1.2, 0.125, (x, z) -> {
            double d = Math.hypot(x, z);
            double r = d / (grown * ClassicKit.ragged(x, z, 780));
            double turn = Math.atan2(z, x) - 1.5 * Math.log(d + 0.2) - t * 1.4;
            double arm = Math.sin(turn * 5 + 4 * d + t * 6);
            double g = ClassicKit.grain(x, z, 14);
            return r > 1 || r > 0.6 && g < (r - 0.6) * 1.6 ? 0
                    : ClassicKit.tone(VOID, 0.08 + 0.2 * g + (arm > 0.72 ? 0.32 * (1 - r * 0.5) : 0));
        });
    }

    private static void blowUp(Scene s, double t, double y) {
        if (t < 0) {
            return;
        }
        double jet = Scene.out(t, 0, 0.16);
        double left = 1 - Scene.ease(t, 0.12, 0.4);
        if (left > 0) {
            for (int k = 0; k < 3; k++) {
                double w = (0.1 + 0.13 * k) * left;
                double top = y + (4.6 - 0.5 * k) * jet;
                int argb = k == 0 ? Colors.WHITE : k == 1 ? 0xB0E9B4FF : 0x60B45CF0;
                s.box(0, (top + 0.05) / 2, 0, w, top - 0.05, w, t * 3 + k * 0.5, 0, 0, argb, k == 0 ? s.solid : s.glow);
            }
        }
        ClassicKit.flash(s, t, 0, y, 0, 3.2, 0.3, 0xFFF6E0FF);
        ClassicKit.flash(s, t, 0, y, 0, 3.6, 0.62, 0xFFB04AF0);
        ClassicKit.star(s, t, 0, y, 0, 46, 2.7, 0.085, 0.64, 0.5, 0xFFFFFFFF, 0xFFB45CF0, 0xFFFF7AC8, 0xFFFFB45A);
        double own = t / 0.6;
        if (own < 1) {
            double r = Scene.lerp(0.4, 3.9, Scene.out(own, 0, 1));
            double thin = 1 - own;
            Scene tilted = ClassicKit.in(s, new Spot(0, y, 0, 0.5, 0.36, 0.16, 1));
            ClassicKit.arcs(tilted, 40, r * 0.85, 0.1 * thin, 0.07 * thin, 0, 0, tilted.solid, 0xFFFFFFFF, VOID[6]);
            ClassicKit.arcs(tilted, 40, r * 0.85, 0.4 * thin, 0.1 * thin, 0, 0, tilted.glow,
                    Colors.fade(0xFFFF9A6A, 0.6 * thin));
            ClassicKit.arcs(s, 36, r, 0.16 * thin, 0.2 * thin, 0.1, 0, s.solid, VOID[4], VOID[5], VOID[6]);
            s.glow.lathe(36, r, 0.03, r + 0.12, 0.8 * thin, Colors.fade(0xFFB45CF0, 0.7 * thin), 0x00B45CF0);
        }
        ClassicKit.rubble(s, t, 34, y - 0.2, 0.4, 0.4, 4.4, 2.6, 0.13, 0.7, VOID[2], VOID[4], OBSIDIAN[3], 0xFFFFA24A,
                VOID[6]);
    }

    // ---- doomsday

    static void doomsday(Scene s, double t) {
        double blast = t - 3.4;
        double here = 1 - Scene.ease(t, 3.4, 0.35);
        double burnt = 2.9 * Scene.out(t, 0, 0.5) * (1 - 0.999 * Scene.ease(t, 3.85, 0.48));
        if (burnt > 0.04) {
            ClassicKit.floor(s.solid, 0.02, burnt * 1.25, 0.16, (x, z) -> {
                double r = Math.hypot(x, z) / (burnt * ClassicKit.ragged(x, z, 790));
                double g = ClassicKit.grain(x, z, 15);
                double seam = Math.abs(Noise.flat(x * 1.7 + 40, z * 1.7 + 40, 791) - 0.5);
                return r > 1 || r > 0.75 && g < (r - 0.75) * 3 ? 0 : seam < 0.045
                        ? ClassicKit.tone(DOOM, 0.55 + 0.3 * Math.sin(t * 7 + x * 3))
                        : ClassicKit.tone(DOOM, 0.02 + 0.26 * g);
            });
        }
        ClassicKit.bolt(s, t, 0, 0, 11, 0.13, 0.5, 0xFFFF4A3A, 4);
        ClassicKit.bolt(s, t - 1.5, 1.9 - 3.8 * s.rnd(1, 230), 1.6, 11, 0.09, 0.45, 0xFFFF6A50, 5);
        ClassicKit.bolt(s, t - 2.4, -1.8, -0.6 + 1.6 * s.rnd(2, 230), 11, 0.07, 0.4, 0xFF5FC8FF, 6);
        ClassicKit.flash(s, t, 0, 1, 0, 3, 0.35, 0xFFFF6A4A);
        ClassicKit.flash(s, t - 1.5, 0, 2, 0, 3.4, 0.25, 0x80FF6A4A);
        seal(s, t, here);
        for (int k = 0; k < 6; k++) {
            candle(s, t, k, here);
        }
        for (int i = 0; i < 17; i++) {
            soulRain(s, t, i);
        }
        if (blast < 0) {
            skull(s, t);
        }
        ClassicKit.rubble(s, t - 0.02, 30, 0.2, 0.8, 0.5, 3.4, 6.4, 0.15, 1.7, 0xFFE8E0CC, 0xFFCFC4AC, 0xFF2A2226,
                0xFF4A3A30, 0xFF5A1418);
        ClassicKit.motes(s, t, 32, 2.9, 2.6, 0.07, 3.6, 0xFFFF5A3A, 0xFF6FE3E2, 0xFFFFA24A);
        end(s, blast);
    }

    /** Two rings turning against each other with marks between them, and a star that is drawn line by line. */
    private static void seal(Scene s, double t, double here) {
        double open = Scene.out(t, 0.05, 0.5) * here;
        if (open < 0.02) {
            return;
        }
        double beat = 0.7 + 0.3 * Math.sin(t * 6);
        double spin = t * 0.6;
        ClassicKit.arcs(s, 36, 3.1 * open, 0.15 * here, 0.06, 0.06, spin, s.solid, DOOM[4], DOOM[4], DOOM[5]);
        ClassicKit.arcs(s, 30, 2.55 * open, 0.08 * here, 0.05, 0.055, -spin, s.solid, DOOM[5], DOOM[3]);
        s.glow.lathe(40, 3.1 * open, 0.04, 3.2 * open, 0.5, Colors.fade(0xFFFF3A2A, 0.45 * beat * here), 0x00FF3A2A);
        s.glow.lathe(40, 3.25 * open, 0.045, 2.3 * open, 0.046, 0x00FF3A2A, Colors.fade(0xFFFF3A2A, 0.35 * beat * here));
        for (int k = 0; k < 6; k++) {
            double a = Math.TAU * k / 6 - spin;
            double b = a + Math.TAU / 3;
            double drawn = Scene.ease(t, 0.3 + 0.1 * k, 0.32);
            double ax = Math.cos(a) * 2.5 * open;
            double az = Math.sin(a) * 2.5 * open;
            double bx = Scene.lerp(ax, Math.cos(b) * 2.5 * open, drawn);
            double bz = Scene.lerp(az, Math.sin(b) * 2.5 * open, drawn);
            double y = 0.05 + 0.006 * (k % 2);
            if (drawn > 0) {
                s.bar(ax, y, az, bx, y, bz, 0.085 * here, DOOM[5], s.solid);
                s.bar(ax, y + 0.02, az, bx, y + 0.02, bz, 0.2 * here, Colors.fade(0xFFFF3A2A, 0.4 * beat), s.glow);
                if (drawn < 1) {
                    s.light(Atlas.Sprite.SPARK, bx, 0.1, bz, 0.4, t * 9, 0xFFFFB080);
                }
            }
        }
        for (int k = 0; k < 18; k++) {
            // Simple angular marks, no letters.
            double a = Math.TAU * k / 18 + spin * 0.5;
            double size = Scene.pop(t, 0.35 + 0.03 * k, 0.2) * here;
            double r = 2.83 * open;
            int argb = Math.sin(t * 5 - k) > 0.4 ? 0xFFFFB080 : DOOM[5];
            s.box(Math.cos(a) * r, 0.055, Math.sin(a) * r, 0.24 * size, 0.04, 0.045 * size, -a, 0, 0, argb, s.solid);
            s.box(Math.cos(a) * (r + 0.07), 0.055, Math.sin(a) * (r + 0.07), 0.045 * size, 0.04,
                    (0.12 + 0.06 * (k % 3)) * size, -a, 0, 0, argb, s.solid);
            if (k % 2 == 0) {
                s.box(Math.cos(a) * (r - 0.09), 0.055, Math.sin(a) * (r - 0.09), 0.045 * size, 0.04, 0.14 * size, -a, 0, 0,
                        argb, s.solid);
            }
        }
    }

    private static void candle(Scene s, double t, int k, double here) {
        double a = Math.TAU * k / 6 + Math.TAU / 12;
        double grown = Scene.pop(t, 0.45 + 0.09 * k, 0.3) * here;
        double x = Math.cos(a) * 3.1;
        double z = Math.sin(a) * 3.1;
        double h = (0.42 + 0.16 * (k % 3)) * grown;
        if (grown < 0.02) {
            return;
        }
        s.box(x, h / 2, z, 0.2, h, 0.2, -a, 0, 0, 0xFF231A22, s.solid);
        s.box(x, h * 0.3, z, 0.25, 0.08 * grown, 0.25, -a, 0, 0, DOOM[3], s.solid);
        s.box(x, h, z, 0.27, 0.07 * grown, 0.27, -a, 0, 0, 0xFF3A2C38, s.solid);
        ClassicKit.flame(s, x, h + 0.03, z, 0.62 * Scene.pop(t, 0.7 + 0.09 * k, 0.25) * here, t, k + 20, ClassicKit.SOUL);
        s.light(Atlas.Sprite.GLOW, x, h + 0.3, z, 0.7 * grown, 0, 0x902FC4CE);
    }

    /** Soul fire falls out of the sky, splashes on the floor and burns on for a moment. */
    private static void soulRain(Scene s, double t, int i) {
        double land = 0.95 + 0.145 * i;
        double own = t - land;
        double a = i * 2.399963 + 1;
        double r = 1.2 + 2.3 * Math.sqrt(s.rnd(i, 231));
        double x = Math.cos(a) * r;
        double z = Math.sin(a) * r;
        if (own < -0.45 || own > 0.62) {
            return;
        }
        if (own < 0) {
            for (int k = 0; k < 9; k++) {
                double h = -own * 15 + k * 0.2;
                double size = 0.27 * (1 - k * 0.1) * Scene.ease(own, -0.45, 0.1);
                double off = 0.05 * k * Math.sin(t * 20 + k * 1.7);
                s.box(x + off + h * 0.12, h + 0.15, z, size, size * 1.25, size, k + t * 6, 0, 0,
                        ClassicKit.tone(ClassicKit.SOUL, 0.98 - 0.1 * k), s.solid);
            }
            s.light(Atlas.Sprite.GLOW, x - own * 1.8, -own * 15 + 0.2, z, 0.8, 0, 0xB02FC4CE);
            return;
        }
        ClassicKit.flame(s, x, 0.02, z, 0.75 * Scene.pop(own, 0, 0.14) * (1 - Scene.ease(own, 0.25, 0.35)), t, i + 40,
                ClassicKit.SOUL);
        ClassicKit.flash(s, own, x, 0.25, z, 0.8, 0.3, 0xFF4FE0E4);
        for (int k = 0; k < 6 && own < 0.35; k++) {
            double b = Math.TAU * k / 6 + i;
            double small = 0.09 * (1 - own / 0.35);
            s.cube(x + Math.cos(b) * 1.6 * own, 0.05 + 2.2 * own - 9 * own * own * 0.7, z + Math.sin(b) * 1.6 * own, small,
                    b, own * 9, ClassicKit.SOUL[4 + k % 2]);
        }
    }

    /** It pushes up out of the seal, roars at the second lightning and gathers light in its mouth before the end. */
    private static void skull(Scene s, double t) {
        double rise = Scene.ease(t, 0.45, 1.05);
        if (rise <= 0) {
            return;
        }
        double charge = Scene.ease(t, 2.65, 0.7);
        double size = Scene.lerp(1.5, 3.7, rise) * (1 + 0.16 * charge * charge);
        double y = -0.9 + 2.5 * rise + 0.07 * Math.sin(t * 2.6) * rise;
        double shake = 0.035 * (Scene.hold(t, 1.5, 0.1, 2.0, 0.3) + 1.4 * charge) * Math.sin(t * 75);
        double roar = Scene.hold(t, 1.42, 0.14, 2.0, 0.3) + 0.9 * charge;
        double yaw = ClassicKit.facing(s) + 0.35 * Math.sin(t * 1.4) * (1 - charge) + 3 * Math.pow(1 - rise, 2);
        double pitch = 0.16 * roar - 0.1 * Math.sin(t * 1.9) * (1 - charge);
        Spot place = new Spot(shake, y, 0, yaw, pitch, 0.05 * Math.sin(t * 2.1), size);
        ClassicKit.model(s, ClassicModels.SKULL, place);
        double stare = 0.6 + 0.4 * Math.max(roar, Math.sin(t * 9) * 0.4);
        ClassicKit.shine(s, ClassicModels.SKULL, place, (argb, px, py, pz) -> argb == ClassicModels.EYE
                ? Colors.fade(argb, stare) : 0);
        Spot hinge = new Spot(0, 0.085, 0.03, 0, -0.62 * roar - 0.05, 0, 1);
        ClassicKit.model(s, ClassicModels.JAW, p -> {
            hinge.at(p);
            place.at(p);
        });
        double[] mouth = {0, 0.03, -0.16};
        place.at(mouth);
        s.light(Atlas.Sprite.GLOW, mouth[0], mouth[1], mouth[2], 0.9 * roar + 0.8 * charge, 0, 0xD0FF5A3A);
        for (int side = -1; side <= 1; side += 2) {
            double[] eye = {side * 0.1, 0.22, -0.24};
            place.at(eye);
            s.light(Atlas.Sprite.GLOW, eye[0], eye[1], eye[2], 0.5 * stare * rise, 0, 0xFF38D9F2);
        }
        for (int i = 0; i < 8; i++) {
            // Soul fire and black smoke stream up out of the seal and close around its neck.
            double cycle = t * 1.2 + i / 8.0;
            double own = cycle - Math.floor(cycle);
            double a = i * 2.399963 + own * 2.4;
            double r = (0.85 - 0.5 * own) * rise;
            double top = Math.max(0.2, y);
            double big = 0.42 * Math.sin(Math.PI * Math.min(1, own * 0.85 + 0.12)) * rise;
            ClassicKit.puff(s, Math.cos(a + 0.7) * r * 0.8, 0.1 + own * top, Math.sin(a + 0.7) * r * 0.8, big, a, SOOT);
            ClassicKit.flame(s, Math.cos(a) * r, 0.02 + own * top * 0.75, Math.sin(a) * r, big * 1.9, t, i + 60,
                    ClassicKit.SOUL);
        }
        if (charge > 0) {
            for (int i = 0; i < 30; i++) {
                double cycle = t * 2.6 + s.rnd(i, 232);
                double own = cycle - Math.floor(cycle);
                double a = i * 2.399963;
                double up = s.rnd(i, 233) * 2 - 1;
                double r = 2.4 * (1 - own);
                double small = 0.07 * charge * Math.sin(Math.PI * own);
                s.box(mouth[0] + Math.cos(a) * r, mouth[1] + up * r * 0.7, mouth[2] + Math.sin(a) * r, small, small,
                        small * 3, Math.PI / 2 - a, 0, 0, i % 2 == 0 ? 0xFFFF7A5A : 0xFFFFD0B0, s.solid);
            }
        }
    }

    private static void end(Scene s, double t) {
        if (t < 0) {
            return;
        }
        double y = 2.2;
        ClassicKit.flash(s, t, 0, y, 0, 3.6, 0.32, 0xFFFFE8E0);
        ClassicKit.flash(s, t, 0, y, 0, 3.8, 0.8, 0xFFFF3A2A);
        ClassicKit.star(s, t, 0, y, 0, 44, 3.5, 0.1, 0.75, 1, 0xFFFF4A3A, 0xFF5FC8FF, 0xFFFFD0B0);
        for (int i = 0; i < 32; i++) {
            double life = 0.62 + 0.3 * s.rnd(i, 234);
            double own = t / life;
            if (own >= 1) {
                continue;
            }
            double up = 1 - 2 * (i + 0.5) / 32;
            double flat = Math.sqrt(1 - up * up);
            double a = i * 2.399963;
            double r = (0.95 + 0.85 * s.rnd(i, 235)) * Scene.out(own, 0, 0.6);
            double big = 0.74 * (0.6 + 0.7 * s.rnd(i, 236)) * Scene.out(own, 0, 0.12) * (1 - Math.pow(own, 2.4));
            double hot = Math.max(0, 1.05 - own * (1.1 + 0.7 * s.rnd(i, 237)));
            // Red fire that burns down to black smoke.
            int body = Colors.mix(ClassicKit.heat(Math.max(ClassicKit.COOL, hot)), hot > 0.3 ? 0xFFD01820 : SOOT[3],
                    hot > 0.8 ? 0.1 : 0.5);
            double x = Math.cos(a) * flat * r;
            double z = Math.sin(a) * flat * r;
            double h = Math.max(0.3, y + up * r + 0.5 * own);
            ClassicKit.puff(s, x, h, z, big, a + own, Colors.mix(body, Colors.WHITE, 0.2), body,
                    Colors.mix(body, SOOT[0], 0.45));
            if (hot > 0.35) {
                s.box(x, h, z, big * 1.1, big * 0.8, big * 1.05, a + own, 0, 0, Colors.fade(0xFFFF3A1A, hot * 0.5), s.glow);
            }
        }
        ClassicKit.rubble(s, t, 50, 1.6, 0.9, 1.1, 5, 4.2, 0.2, 0.95, ClassicKit.SMOKE[1], ClassicKit.SMOKE[3], 0xFFE8E0CC,
                0xFF2A2226, DOOM[2], DOOM[4]);
        for (int k = 0; k < 2; k++) {
            double own = (t - 0.1 * k) / 0.7;
            if (own > 0 && own < 1) {
                double r = Scene.lerp(0.6, 4, Scene.out(own, 0, 1));
                double thin = 1 - own;
                ClassicKit.arcs(s, 40, r, 0.3 * thin, 0.4 * thin, 0.12, 0, s.solid, DOOM[5], DOOM[2], DOOM[4]);
                s.glow.lathe(40, r, 0.03, r + 0.15, 1.3 * thin, Colors.fade(k == 0 ? 0xFFFF3A2A : 0xFF4FC8FF, 0.8 * thin),
                        k == 0 ? 0x00FF3A2A : 0x004FC8FF);
            }
        }
        ClassicKit.dust(s, t, 24, 0.8, 3.8, 0.5, 0.85, ClassicKit.SMOKE);
    }
}
