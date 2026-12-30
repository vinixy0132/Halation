package com.vinixy.vista.core;

import com.vinixy.vista.core.Motes.Speck;

/** Jump marks that are signs in the chosen colour: rings, steps, a star, a seal and turning tiles. */
final class JumpMarks {
    private static final double GOLDEN = 2.399963;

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

    private JumpMarks() {
    }

    private static Speck rune(String... rows) {
        return new Speck(0, rows);
    }

    /** One hard ring races outwards with a low curtain of light on it, and breaks into arcs that burn up. */
    static void ring(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        double p = Math.clamp(t / 0.9, 0, 1);
        double r = Scene.lerp(0.2, 1.36, Scene.out(t, -0.02, 0.68));
        double thick = 0.36 * Math.pow(1 - p, 0.8) + 0.05;
        double left = 1 - Scene.ease(t, 0.36, 0.58);
        double turn = s.rnd(0, 300) * Math.TAU;
        if (left > 0) {
            JumpFloor g = new JumpFloor();
            g.fill(r, (x, z) -> {
                double far = Math.sqrt(x * x + z * z);
                double deep = (r - far) / thick;
                if (deep < 0 || deep > 1) {
                    return -1;
                }
                double part = (Math.atan2(z, x) + turn) / Math.TAU * 7;
                double off = Math.abs(part - Math.floor(part) - 0.5) * 2;
                // The arcs are pointed: their inner side gives way first.
                if (off > left * 1.12 - 0.3 * deep * (1 - left) - 0.05) {
                    return -1;
                }
                return deep < 0.17 ? 5 : deep < 0.32 ? 4 : deep < 0.6 ? 3 : deep < 0.84 ? 2 : 1;
            });
            g.draw(s, 0.02, 0.05 * left, c[1], 0b111000, c);
        }
        JumpFloor.curtain(s.glow, r - 0.03, 0.5 * (1 - Scene.ease(t, 0, 0.5)), 0.1, Colors.fade(s.color, 0.75 * (1 - p)));
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.016, 0, 1.3, 0, Colors.fade(s.color, 0.5 * (1 - Scene.ease(t, 0, 0.35))));
        for (int i = 0; i < 9; i++) {
            // Chips that the ring kicks up when it passes them.
            double angle = Math.TAU * (i + 0.7 * s.rnd(i, 301)) / 9;
            double own = t - s.rnd(i, 302, 0.03, 0.16);
            double life = s.rnd(i, 303, 0.42, 0.6);
            if (own < 0 || own > life) {
                continue;
            }
            double up = s.rnd(i, 304, 1.6, 2.8);
            double far = 0.55 + 1.3 * Scene.out(own, 0, life) * s.rnd(i, 305, 0.4, 0.75);
            double size = s.rnd(i, 306, 0.05, 0.085) * (1 - Scene.ease(own, life * 0.55, life * 0.45));
            HitEffects.hot(s, Math.cos(angle) * far, Math.max(size / 2 + 0.01, 0.06 + up * own - 5.5 * own * own),
                    Math.sin(angle) * far, size, angle + own * 7, own * 8, c[3 + i % 3]);
        }
    }

    /** One hoop spreads on the floor, the other is tossed up, tumbles like a coin and drops back into it. */
    static void doubleRing(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        double land = 0.66;
        double end = Scene.ease(t, 0.7, 0.32);
        double turn = 2.4 * Scene.out(t, 0, 0.9);
        double thick = 0.085 * Scene.out(t, -0.02, 0.1) * (1 - end);
        double wide = Scene.lerp(0.2, 1.14, Scene.pop(t, 0, 0.4)) + 0.14 * Scene.out(t, land, 0.3);
        hoop(s, wide, 0.045, thick * 1.15, turn, 0, 0, c[1], c[2], c[0], c[4]);
        double fly = Math.clamp(t / land, 0, 1);
        double high = 3.3 * fly * (1 - fly);
        double lean = 0.5 * Math.sin(Math.PI * fly) + 0.16 * Math.exp(-(t - land) * 9) * (t > land ? 1 : 0);
        double small = Scene.lerp(0.15, 0.76, Scene.pop(t, 0, 0.3)) + 0.2 * Scene.out(t, land, 0.24);
        hoop(s, small, 0.05 + high + small * Math.sin(lean) * 0.35 * Math.min(1, high * 3), thick, -turn * 1.4, lean,
                s.rnd(0, 310) * Math.TAU + t * 9, c[2], c[3], c[1], c[5]);
        double clash = t - land;
        if (clash > 0 && clash < 0.3) {
            JumpFloor.curtain(s.glow, 0.98 + 0.3 * Scene.out(clash, 0, 0.3), 0.3 * (1 - clash / 0.3), 0.08,
                    Colors.fade(s.color, 0.8 * (1 - clash / 0.3)));
        }
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.016, 0, 1.4, 0, Colors.fade(s.color, 0.45 * (1 - Scene.ease(t, 0, 0.6))));
        for (int i = 0; i < 8; i++) {
            // Sparks where the two meet.
            double own = clash / s.rnd(i, 311, 0.2, 0.34);
            if (own > 0 && own < 1) {
                double angle = Math.TAU * (i + s.rnd(i, 312)) / 8;
                double far = 1 + 0.35 * Scene.out(own, 0, 1);
                HitEffects.hot(s, Math.cos(angle) * far, 0.05 + 1.5 * own * (1 - own) * s.rnd(i, 313, 0.5, 1),
                        Math.sin(angle) * far, 0.055 * (1 - own * own), angle, own * 5, c[4 + i % 2]);
            }
        }
    }

    /** A square rod bent to a circle. lean tips it towards the angle way. Every fourth piece is lighter, so it is seen to turn. */
    private static void hoop(Scene s, double r, double y, double thick, double turn, double lean, double way, int body,
            int lit, int shade, int mark) {
        if (thick < 0.003 || r < 0.02) {
            return;
        }
        int sides = 32;
        double h = thick / 2;
        double cl = Math.cos(lean);
        double sl = Math.sin(lean);
        double cw = Math.cos(way);
        double sw = Math.sin(way);
        double[][] p = new double[2][12];
        for (int i = 0; i <= sides; i++) {
            double a = turn + Math.TAU * i / sides;
            double[] q = p[i % 2];
            for (int k = 0; k < 4; k++) {
                double far = r + (k == 0 || k == 3 ? -h : h) * 1.3;
                double up = k < 2 ? -h : h;
                double x = Math.cos(a) * far;
                double z = Math.sin(a) * far;
                // Tipped over around the level axis across the way.
                double along = x * cw + z * sw;
                double beside = z * cw - x * sw;
                double tipped = along * cl - up * sl;
                q[k * 3] = tipped * cw - beside * sw;
                q[k * 3 + 1] = Math.max(0.012 + (k < 2 ? 0 : thick * 0.8), y + up * cl + along * sl);
                q[k * 3 + 2] = tipped * sw + beside * cw;
            }
            if (i == 0) {
                continue;
            }
            double[] o = p[(i + 1) % 2];
            boolean bright = i % 8 < 2;
            for (int k = 0; k < 4; k++) {
                int n = (k + 1) % 4 * 3;
                int m = k * 3;
                int color = k == 2 ? bright ? mark : lit : k == 0 ? shade : bright ? lit : k == 1 ? body : shade;
                JumpFloor.quad(s.solid, o[m], o[m + 1], o[m + 2], q[m], q[m + 1], q[m + 2], q[n], q[n + 1], q[n + 2], o[n],
                        o[n + 1], o[n + 2], color);
            }
            JumpFloor.quad(s.glow, o[9], o[10] + 0.005, o[11], q[9], q[10] + 0.005, q[11], q[6], q[7] + 0.005, q[8], o[6],
                    o[7] + 0.005, o[8], Colors.fade(bright ? mark : lit, 0.25));
        }
    }

    /** Square steps rise from the middle outwards like a small stage, and sink again in the same order. */
    static void square(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        double turn = Math.floor(s.rnd(0, 320) * 4) * Math.PI / 8 + 0.35 * (1 - Scene.out(t, 0, 0.35));
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.016, 0, 1.6, 0, Colors.fade(s.color, 0.5 * (1 - Scene.ease(t, 0.1, 0.6))));
        for (int k = 0; k < 5; k++) {
            double start = 0.045 * k;
            double rise = Scene.pop(t, start, 0.2);
            double sink = Scene.ease(t, 0.36 + 0.09 * k, 0.24);
            if (rise <= 0 || sink >= 1) {
                continue;
            }
            double in = k * 0.22;
            double out = in + 0.22 * Math.min(1, rise);
            double tall = (0.36 - 0.068 * k) * rise * (1 - sink) + 0.004;
            double shine = Math.max(Math.exp(-Math.max(0, t - start - 0.1) * 11), Scene.hold(t, 0.32 + 0.09 * k, 0.06,
                    0.42 + 0.09 * k, 0.12));
            int top = Colors.mix(k % 2 == 0 ? c[3] : c[2], c[5], 0.75 * shine);
            int edge = Colors.mix(k % 2 == 0 ? c[4] : c[3], c[5], shine);
            for (int side = 0; side < 4; side++) {
                // Seen from the middle: along the way out, and across it.
                double ax = side == 0 ? cos : side == 1 ? -sin : side == 2 ? -cos : sin;
                double az = side == 0 ? sin : side == 1 ? cos : side == 2 ? -sin : -cos;
                double lip = Math.max(in, out - 0.05);
                slab(s.solid, ax, az, in, lip, tall, top);
                slab(s.solid, ax, az, lip, out, tall, edge);
                slab(s.glow, ax, az, lip, out, tall + 0.004, Colors.fade(s.color, 0.35 + 0.5 * shine));
                // The wall below the edge, darker on the two sides away from the light.
                JumpFloor.quad(s.solid, ax * out + az * out, 0.01, az * out - ax * out, ax * out + az * out, tall,
                        az * out - ax * out, ax * out - az * out, tall, az * out + ax * out, ax * out - az * out, 0.01,
                        az * out + ax * out, side < 2 ? c[1] : Colors.mix(c[1], c[2], 0.6));
                if (k > 0) {
                    // When the inner steps are down, the outer ones are seen from inside too.
                    JumpFloor.quad(s.solid, ax * in + az * in, 0.01, az * in - ax * in, ax * in + az * in, tall,
                            az * in - ax * in, ax * in - az * in, tall, az * in + ax * in, ax * in - az * in, 0.01,
                            az * in + ax * in, side < 2 ? Colors.mix(c[1], c[2], 0.6) : c[1]);
                }
            }
        }
        double fly = Math.clamp((t - 0.2) / 0.5, 0, 1);
        for (int i = 0; i < 4 && fly > 0 && fly < 1; i++) {
            // A block jumps off each corner of the last step.
            double sx = (i & 1) == 0 ? 1 : -1;
            double sz = i < 2 ? 1 : -1;
            double far = 1.05 + 0.2 * fly;
            double size = 0.13 * Scene.pop(fly, 0, 0.2) * (1 - Scene.ease(fly, 0.65, 0.35));
            HitEffects.hot(s, (sx * cos - sz * sin) * far, size / 2 + 0.05 + 2 * fly * (1 - fly), (sx * sin + sz * cos) * far,
                    size, -turn + fly * 3.2, fly * Math.PI, c[4]);
        }
    }

    /** One side of a level square frame. */
    private static void slab(Brush b, double ax, double az, double in, double out, double y, int argb) {
        JumpFloor.quad(b, ax * in + az * in, y, az * in - ax * in, ax * out + az * out, y, az * out - ax * out,
                ax * out - az * out, y, az * out + ax * out, ax * in - az * in, y, az * in + ax * in, argb);
    }

    /** A cut star spins open and its five arms shoot off along the floor. */
    static void star(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        int[] bright = Motes.bright(s.color);
        double split = 0.34;
        double turn = s.rnd(0, 330) * Math.TAU + 2.2 * Scene.out(t, 0, split + 0.1);
        double size = 1.12 * Scene.pop(t, 0, 0.26);
        double away = 0.62 * Scene.out(t, split, 0.5);
        double gone = Scene.ease(t, split + 0.08, 0.5);
        double length = size * (1 - gone);
        double waist = 0.46 * length * (1 - 0.45 * Scene.ease(t, split, 0.3));
        double flash = Math.exp(-Math.max(0, t - 0.05) * 14) + 0.8 * Scene.hold(t, split - 0.06, 0.06, split, 0.14);
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.016, 0, 1.5, 0, Colors.fade(s.color, 0.5 * (1 - Scene.ease(t, 0.1, 0.5))));
        if (gone < 1 && length > 0.04) {
            double wideAt = waist * Math.cos(Math.PI / 5);
            double wide = waist * Math.sin(Math.PI / 5);
            double[] cos = new double[5];
            double[] sin = new double[5];
            for (int i = 0; i < 5; i++) {
                cos[i] = Math.cos(turn + i * Math.TAU / 5);
                sin[i] = Math.sin(turn + i * Math.TAU / 5);
            }
            JumpFloor g = new JumpFloor();
            g.fill(Math.min(1.45, away + length + JumpFloor.PIXEL), (x, z) -> {
                // Belongs to the arm it lies furthest along.
                int arm = 0;
                for (int i = 1; i < 5; i++) {
                    arm = x * cos[i] + z * sin[i] > x * cos[arm] + z * sin[arm] ? i : arm;
                }
                double along = x * cos[arm] + z * sin[arm] - away;
                double across = z * cos[arm] - x * sin[arm];
                double room = along < 0 ? -1 : along < wideAt ? along * wide / wideAt
                        : wide * (length - along) / (length - wideAt);
                if (Math.abs(across) > room + 0.012) {
                    return -1;
                }
                // Each arm is cut like a stone: a lit side, a side in the shade and a bright heart.
                boolean core = along + Math.abs(across) < length * 0.26 && away == 0;
                boolean ridge = Math.abs(across) < 0.035 && along < length * 0.72;
                return core ? 5 : ridge ? flash > 0.4 ? 5 : 4 : across < 0 ? 3 : 2;
            });
            g.rim(1);
            g.draw(s, 0.02, 0.07 * (1 - gone), c[0], 0b111000, c);
        }
        for (int i = 0; i < 5; i++) {
            double angle = turn + (i + 0.5) * Math.TAU / 5;
            double own = Math.clamp((t - split) / s.rnd(i, 331, 0.5, 0.64), 0, 1);
            if (own <= 0 || own >= 1) {
                continue;
            }
            double far = 0.3 + 0.75 * Scene.out(own, 0, 1);
            double high = 0.14 + 2.9 * own * (1 - own) * s.rnd(i, 332, 0.7, 1.05);
            double pixel = 0.036 * Scene.pop(own, 0, 0.25) * (1 - Scene.ease(own, 0.62, 0.38));
            Motes.SMALL_STAR.draw(s.solid, Math.cos(angle) * far, high, Math.sin(angle) * far, pixel, own * 5 + i, 0,
                    own * 2, bright);
            s.light(Atlas.Sprite.GLOW, Math.cos(angle) * far, high, Math.sin(angle) * far, pixel * 7, 0,
                    Colors.fade(s.color, 0.4));
        }
    }

    /** A seal is drawn from both sides at once. Its signs light up in turn, throw up a beam and rise with it. */
    static void runes(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        double gone = Scene.ease(t, 0.68, 0.34);
        double turn = 0.35 * t + 0.9 * Scene.out(t, 0, 0.6) + 1.2 * gone * gone;
        double line = 0.034 * (1 - gone);
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.014, 0, 1.8, 0, Colors.fade(s.color, 0.45 * Scene.hold(t, 0, 0.2, 0.5, 0.4)));
        circle(s, t, 1.24, 1, turn, 44, line * 1.5, c[3]);
        circle(s, t - 0.04, 0.9, -1, turn, 36, line * 1.1, c[2]);
        circle(s, t - 0.08, 0.36, 1, turn, 20, line, c[3]);
        for (int i = 0; i < 24; i++) {
            // Small marks around it, like on a dial.
            double shown = Scene.out(t, 0.12 + 0.006 * i, 0.12);
            double a = turn + Math.TAU * i / 24;
            double from = 1.29;
            double to = from + (i % 3 == 0 ? 0.12 : 0.06) * shown;
            JumpFloor.line(s.solid, Math.cos(a) * from, Math.sin(a) * from, line * 0.9, Math.cos(a) * to, Math.sin(a) * to,
                    line * 0.9, 0.03, c[i % 3 == 0 ? 4 : 2]);
        }
        double inner = -turn * 1.5;
        for (int i = 0; i < 8; i++) {
            // One line that visits all eight corners.
            double drawn = Scene.out(t, 0.1 + 0.018 * i, 0.16);
            double a = inner + Math.TAU * 3 * i / 8;
            double b = a + Math.TAU * 3 / 8;
            double x0 = Math.cos(a) * 0.88;
            double z0 = Math.sin(a) * 0.88;
            double x1 = Scene.lerp(x0, Math.cos(b) * 0.88, drawn);
            double z1 = Scene.lerp(z0, Math.sin(b) * 0.88, drawn);
            JumpFloor.line(s.solid, x0, z0, line, x1, z1, line, 0.022 + 0.0008 * i, c[i % 2 == 0 ? 2 : 3]);
            JumpFloor.line(s.glow, x0, z0, line * 2.6, x1, z1, line * 2.6, 0.032, Colors.fade(s.color, 0.22));
        }
        for (int i = 0; i < 8; i++) {
            double lit = t - 0.12 - 0.04 * i;
            if (lit < 0) {
                continue;
            }
            double angle = turn + Math.TAU * i / 8;
            double x = Math.cos(angle) * 1.07;
            double z = Math.sin(angle) * 1.07;
            double up = Scene.ease(t, 0.5 + 0.025 * i, 0.42);
            double y = 0.04 + 0.75 * up * up;
            double size = 0.05 * Scene.pop(lit, 0, 0.14) * (1 - Scene.ease(t, 0.76 + 0.025 * i, 0.12));
            // White when it lights up, then the chosen colour. It stands up while it rises.
            int color = Colors.mix(c[5], c[4], lit / 0.3);
            double yaw = Math.atan2(-Math.cos(angle), -Math.sin(angle));
            double pitch = -Math.PI / 2 * (1 - 0.85 * up);
            RUNES[i].draw(s.solid, x, y, z, size, yaw, pitch, 0, 0, color);
            RUNES[i].draw(s.glow, x, y + 0.01, z, size * 1.15, yaw, pitch, 0, 0, Colors.fade(s.color, 0.6));
            double beam = Math.exp(-lit * 7) * (1 - gone);
            double tall = 0.75 * Scene.out(lit, 0, 0.12);
            int foot = Colors.fade(s.color, 0.85 * beam);
            for (int k = 0; k < 2 && beam > 0.03; k++) {
                double wx = (k == 0 ? -Math.sin(angle) : Math.cos(angle)) * 0.11;
                double wz = (k == 0 ? Math.cos(angle) : Math.sin(angle)) * 0.11;
                Brush b = s.glow;
                b.point(b.plain, x - wx, 0.03, z - wz, 0.5, 0.5, foot);
                b.point(b.plain, x + wx, 0.03, z + wz, 0.5, 0.5, foot);
                b.point(b.plain, x + wx, tall, z + wz, 0.5, 0.5, foot & 0xFFFFFF);
                b.point(b.plain, x - wx, tall, z - wz, 0.5, 0.5, foot & 0xFFFFFF);
            }
        }
    }

    /** A circle that is drawn from two sides until it closes. */
    private static void circle(Scene s, double t, double r, int way, double turn, int parts, double wide, int argb) {
        double drawn = Math.PI * Scene.out(t, 0, 0.26);
        if (drawn <= 0) {
            return;
        }
        for (int half = 0; half < 2; half++) {
            double from = way * (turn + Math.PI * half);
            JumpFloor.arc(s.solid, r, wide, from, from + way * drawn, parts / 2, 0.028, argb);
            JumpFloor.arc(s.glow, r, wide * 2.6, from, from + way * drawn, parts / 2, 0.034, Colors.fade(s.color, 0.24));
        }
    }

    /** The floor turns over tile by tile in a wave and shows a bright square of light and dark rows before it is gone. */
    static void pixels(Scene s, double t) {
        int[] c = Motes.painted(s.color);
        double cell = 0.21;
        for (int gz = -6; gz <= 6; gz++) {
            for (int gx = -6; gx <= 6; gx++) {
                int far = Math.abs(gx) + Math.abs(gz);
                int id = (gz + 6) * 13 + gx + 6;
                // A square on its tip, with some teeth missing in the last row.
                if (far > 6 || far == 6 && s.rnd(id, 340) < 0.35) {
                    continue;
                }
                double start = 0.04 * far + 0.02 * s.rnd(id, 341);
                double flip = Math.clamp((t - start) / 0.26, 0, 1);
                double gone = Scene.ease(t, start + 0.4 + 0.18 * s.rnd(id, 342), 0.12);
                if (flip <= 0 || gone >= 1) {
                    continue;
                }
                double angle = Math.PI * Scene.ease(flip, 0, 1);
                double half = cell / 2 * (0.5 + 0.47 * Scene.out(flip, 0, 0.5)) * (1 - gone);
                double hop = Math.sin(angle);
                double y = 0.03 + hop * (cell / 2 + 0.2 - 0.015 * far);
                boolean over = flip > 0.5;
                int tone = far % 3 == 0 ? 4 : far % 3 == 1 ? 3 : 2;
                int face = over ? Colors.mix(c[tone], c[5], 0.8 * Math.exp(-(flip - 0.5) * 9)) : c[1];
                // Along one of the four directions, so the squares stay on their grid.
                boolean sideways = Math.abs(gx) > Math.abs(gz);
                double way = sideways ? Math.signum(gx) : gz < 0 ? -1 : 1;
                tile(s, gx * cell, y, gz * cell, half, angle, sideways, way, face, over ? c[1] : c[0], flip < 1);
                if (over && gone == 0 && tone == 4) {
                    s.glow.ground(s.glow.plain, gx * cell, y + 0.02, gz * cell, half, 0, Colors.fade(s.color, 0.4));
                }
            }
        }
        for (int i = 0; i < 9; i++) {
            double angle = i * GOLDEN + s.rnd(0, 343) * 6;
            double far = s.rnd(i, 344, 0.25, 1.1);
            double own = Math.clamp((t - 0.08 - far * 0.3) / 0.46, 0, 1);
            double size = Math.ceil(3 * (1 - own)) / 3 * 0.085;
            if (own > 0 && own < 1) {
                HitEffects.hot(s, Math.cos(angle) * far, 0.08 + 2.4 * own * (1 - own) * s.rnd(i, 345, 0.6, 1.1),
                        Math.sin(angle) * far, size, 0, 0, c[3 + i % 3]);
            }
        }
    }

    /** A flat tile that turns around its middle. Its rim is only drawn while it is in the air. */
    private static void tile(Scene s, double x, double y, double z, double half, double angle, boolean sideways, double way,
            int face, int rim, boolean thick) {
        double run = Math.cos(angle) * half;
        double lift = Math.sin(angle) * half * way;
        double[][] p = new double[4][];
        for (int i = 0; i < 4; i++) {
            double along = i == 0 || i == 3 ? -1 : 1;
            double across = i < 2 ? -half : half;
            p[i] = sideways ? new double[] {x + along * run, y + along * lift, z + across}
                    : new double[] {x + across, y + along * lift, z + along * run};
        }
        JumpFloor.quad(s.solid, p[0][0], p[0][1], p[0][2], p[1][0], p[1][1], p[1][2], p[2][0], p[2][1], p[2][2], p[3][0],
                p[3][1], p[3][2], face);
        if (thick) {
            for (int i = 0; i < 4; i++) {
                double[] a = p[i];
                double[] b = p[(i + 1) % 4];
                JumpFloor.quad(s.solid, a[0], a[1], a[2], b[0], b[1], b[2], b[0], b[1] - 0.03, b[2], a[0], a[1] - 0.03, a[2],
                        rim);
            }
        }
    }
}
