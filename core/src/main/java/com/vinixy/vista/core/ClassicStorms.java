package com.vinixy.vista.core;

import com.vinixy.vista.core.ClassicKit.Spot;

/** The rebuilt kill effects made of weather: a cloud that rains red and a tornado. */
final class ClassicStorms {
    private static final int[] CLOUD = {0xFF10080F, 0xFF1C0C17, 0xFF2B121F, 0xFF3D1828, 0xFF521D2D, 0xFF692534, 0xFF82303E};
    private static final int[] DIRT = Pix.ramp(0x8A6A4C, 7);
    private static final int[] WIND = {0xFF7E8894, 0xFF98A3AE, 0xFFB2BDC7, 0xFFCCD5DC, 0xFFE2E8ED, 0xFFF5F8FA};
    private static final int[] LEAF = Pix.ramp(0x4F9A3E, 7);
    /** When the tornado lets go of everything. */
    private static final double RELEASE = 2.95;

    private ClassicStorms() {
    }

    // ---- blood rain

    static void bloodRain(Scene s, double t) {
        double beat = 0;
        for (double at = 0.1; at < 2.5; at += 0.7) {
            // Each heartbeat is a strong stroke and a weak one.
            double own = t - at;
            beat += own < 0 ? 0 : Math.exp(-9 * own) + (own < 0.2 ? 0 : 0.55 * Math.exp(-9 * (own - 0.2)));
            double ring = own / 0.65;
            if (ring > 0 && ring < 1 && at > 0.5) {
                double r = 1.9 * Scene.out(ring, 0, 1);
                ClassicKit.arcs(s, 26, r, 0.09 * (1 - ring), 0.05, 0.05, 0, s.solid, ClassicBlasts.BLOOD[5],
                        ClassicBlasts.BLOOD[4]);
            }
        }
        double gather = Scene.out(t, 0, 0.5);
        double leave = Scene.ease(t, 2.95, 0.5);
        for (int i = 0; i < 38; i++) {
            double a = i * 2.399963 + 0.18 * t;
            double r = 1.8 * Math.sqrt((i + 0.4) / 38) * (1 + 1.1 * (1 - gather) + 0.35 * leave);
            double roll = Math.sin(t * 1.7 + i * 1.9);
            double size = (0.85 - 0.3 * r / 1.8) * (0.7 + 0.55 * s.rnd(i, 250)) * Scene.pop(t, 0.01 * i,
                    0.4) * (1 - leave) * (1 + 0.06 * roll + 0.07 * Math.min(1, beat));
            double y = 3.25 + 0.4 * (s.rnd(i, 251) - 0.3) + 0.3 * (1 - r / 1.9) + 0.05 * roll;
            int[] c = CLOUD;
            double hot = 0.3 * Math.min(1, beat) * (0.4 + s.rnd(i, 252));
            ClassicKit.puff(s, Math.cos(a) * r, y, Math.sin(a) * r, size, a * 0.5 + 0.1 * roll,
                    ClassicKit.tone(c, 0.62 + 0.3 * s.rnd(i, 249)), ClassicKit.tone(c, 0.3 + 0.25 * s.rnd(i, 249)),
                    Colors.mix(ClassicKit.tone(c, 0.12), ClassicBlasts.BLOOD[4], hot));
        }
        s.light(Atlas.Sprite.GLOW, 0, 3, 0, 2.4, 0,
                Colors.fade(0xFFFF2A2A, (0.16 + 0.42 * Math.min(1, beat)) * gather * (1 - leave)));
        s.glow.ground(Atlas.Sprite.GLOW, 0, 0.05, 0, 2.6, 0,
                Colors.fade(0xFFFF2A2A, 0.28 * Math.min(1, beat) * (1 - leave)));
        for (int i = 0; i < 96; i++) {
            drop(s, t, i);
        }
        ClassicBlasts.pool(s, t - 0.75, 1.95, 2.8);
    }

    /** Each drop falls again and again in new places, with a small crown where it hits. */
    private static void drop(Scene s, double t, int i) {
        double cycle = (t - 0.35) / 0.72 + s.rnd(i, 253);
        int run = (int) Math.floor(cycle);
        double own = (cycle - run) * 0.72;
        double born = t - own;
        if (run < 1 || born > 2.72 || t < 0.35) {
            return;
        }
        int key = i + run * 100;
        double a = s.rnd(key, 254) * Math.TAU;
        double r = 1.75 * Math.sqrt(s.rnd(key, 255));
        double x = Math.cos(a) * r;
        double z = Math.sin(a) * r;
        double top = 3.0;
        double hit = 0.44;
        int argb = ClassicKit.tone(ClassicBlasts.BLOOD, 0.45 + 0.4 * s.rnd(key, 256));
        if (own < hit) {
            // It swells under the cloud first, then falls faster and faster.
            double hang = Math.min(1, own / 0.09);
            double fall = Math.max(0, own - 0.09) / (hit - 0.09);
            double y = top * (1 - fall * fall * 0.75 - fall * 0.25);
            double length = Math.min(0.1 + 0.62 * fall, y);
            double thick = 0.05 + 0.025 * s.rnd(key, 257);
            s.box(x, y + length / 2 - 0.02, z, thick * 0.7 * hang, length, thick * 0.7 * hang, a, 0, 0, argb, s.solid);
            s.box(x, y, z, thick * 1.5 * hang, thick * 1.8 * hang, thick * 1.5 * hang, a, 0, 0,
                    Colors.mix(argb, 0xFFFF9A86, 0.35), s.solid);
            return;
        }
        double splash = (own - hit) / 0.28;
        if (splash > 1) {
            return;
        }
        double thin = 1 - splash;
        for (int k = 0; k < 4; k++) {
            double b = Math.TAU * k / 4 + a;
            double out = 0.05 + 0.2 * splash;
            double small = 0.055 * thin;
            s.cube(x + Math.cos(b) * out, 0.05 + 0.75 * splash * thin, z + Math.sin(b) * out, small, b, 0, argb);
        }
    }

    // ---- tornado

    static void tornado(Scene s, double t) {
        double loose = t - RELEASE;
        tracks(s, t);
        for (int level = 0; level < 19; level++) {
            funnel(s, t, level);
        }
        for (int i = 0; i < 22; i++) {
            // Dust is torn off the floor and wound up around the foot.
            double cycle = t * 0.95 + i / 22.0;
            double own = cycle - Math.floor(cycle);
            double born = t - own / 0.95;
            if (born < -0.02 || born > RELEASE - 0.48) {
                continue;
            }
            double a = i * 2.399963 + own * 5 + t * 2;
            double r = Scene.lerp(1.7, 0.55, Scene.ease(own, 0, 0.75)) + 0.3 * own * own;
            double size = 0.44 * Math.sin(Math.PI * Math.pow(own, 0.7)) * (0.7 + 0.5 * s.rnd(i, 260));
            ClassicKit.puff(s, Math.cos(a) * r, 0.12 + 1.15 * own * own, Math.sin(a) * r, size, -a, DIRT);
        }
        for (int k = 0; k < 13; k++) {
            junk(s, t, k);
        }
        for (int i = 0; i < 40; i++) {
            crumb(s, t, i);
        }
        ClassicKit.dust(s, t, 18, 0.4, 2.4, 0.4, 0.8, DIRT);
        ClassicKit.dust(s, loose, 18, 0.5, 3.7, 0.46, 0.5, WIND);
        double own = loose / 0.5;
        if (own > 0 && own < 1) {
            double r = Scene.lerp(0.4, 3.8, Scene.out(own, 0, 1));
            s.glow.lathe(34, r, 0.03, r + 0.2, 1.1 * (1 - own), Colors.fade(0xFFDCE8F0, 0.6 * (1 - own)), 0x00DCE8F0);
        }
    }

    /** How far the funnel has bent away from the middle at this height. */
    private static double swayX(double t, double h) {
        return 0.12 * h * Math.sin(t * 2.3 - h * 0.75) * Math.min(1, t);
    }

    private static double swayZ(double t, double h) {
        return 0.12 * h * Math.cos(t * 1.9 - h * 0.7) * Math.min(1, t);
    }

    private static double radius(double h) {
        return 0.2 + 0.21 * h + 0.045 * h * h;
    }

    /** One storey of the funnel: broken bands outside, a brighter and faster one inside. */
    private static void funnel(Scene s, double t, int level) {
        double h = 0.1 + level * 0.22;
        double grown = Scene.out(t, 0.035 * level, 0.4);
        double end = Scene.ease(t, RELEASE - 0.12 + 0.012 * level, 0.42);
        if (grown <= 0 || end >= 1) {
            return;
        }
        double pulse = 1 + 0.09 * Math.sin(t * 9 - level * 0.8);
        double r = radius(h) * grown * pulse * (1 + 0.9 * end);
        double cx = swayX(t, h);
        double cz = swayZ(t, h);
        int count = 8 + level / 2;
        double spin = -t * (9.5 - 1.1 * h) + level * 0.55;
        double length = Math.TAU * r / count;
        double brown = Math.max(0, 0.75 - h * 0.6);
        for (int k = 0; k < count; k++) {
            double thick = s.rnd(level * 40 + k, 261);
            if (thick < 0.2) {
                continue;
            }
            double a = Math.TAU * k / count + spin;
            double tall = (0.13 + 0.17 * thick) * (1 - end);
            double tilt = 0.18 + 0.1 * Math.sin(k * 2.1 + level);
            int argb = Colors.mix(ClassicKit.tone(WIND, 0.12 + 0.75 * s.rnd(level * 40 + k, 262)),
                    ClassicKit.tone(DIRT, 0.35 + 0.5 * thick), brown);
            s.box(cx + Math.cos(a) * r, h + 0.05 * Math.sin(a * 2 + level), cz + Math.sin(a) * r, 0.07 * (1 - end), tall,
                    length * (0.75 + 0.5 * thick), -a, tilt, 0.25, argb, s.solid);
        }
        int inner = 5 + level / 4;
        for (int k = 0; k < inner; k++) {
            double a = Math.TAU * k / inner + spin * 1.45;
            double in = r * 0.66;
            s.box(cx + Math.cos(a) * in, h, cz + Math.sin(a) * in, 0.05 * (1 - end), 0.2 * (1 - end),
                    Math.TAU * in / inner * 0.7, -a, 0.2, 0.2, Colors.mix(WIND[5], DIRT[5], brown), s.solid);
        }
        if (level % 2 == 0) {
            double a = spin * 0.8;
            for (int k = 0; k < 7; k++) {
                // Streaks of light air race around the outside.
                double b = a + k * 0.14;
                s.box(cx + Math.cos(b) * r * 1.16, h, cz + Math.sin(b) * r * 1.16, 0.03, 0.035, r * 0.17, -b, 0.1, 0,
                        Colors.fade(0xFFFFFFFF, 0.11 * k * (1 - end)), s.glow);
            }
        }
    }

    /** Things from around the place, caught in the wind one after the other and thrown out at the end. */
    private static void junk(Scene s, double t, int k) {
        double start = 0.12 + 0.09 * k;
        double own = t - start;
        double loose = Math.max(0, t - RELEASE - 0.012 * k);
        double gone = Scene.ease(t, 3.32, 0.24);
        if (own <= 0 || gone >= 1) {
            return;
        }
        double climb = Scene.ease(own, 0, 1.1);
        double h = 0.15 + (0.45 + 0.27 * k) * climb + 0.2 * Math.sin(t * 2.2 + k) * climb;
        double r = Scene.lerp(1.7, radius(h) + 0.42, Scene.ease(own, 0, 0.7));
        double at = Math.min(t, RELEASE + 0.012 * k);
        double a = k * 2.399963 - at * (4.6 - 0.45 * h);
        // Let go, it flies on along its circle.
        double x = swayX(at, h) + Math.cos(a) * r + (Math.sin(a) + 0.4 * Math.cos(a)) * loose * 3.2;
        double z = swayZ(at, h) + Math.sin(a) * r + (-Math.cos(a) + 0.4 * Math.sin(a)) * loose * 3.2;
        double y = Math.max(0.14, h + 1.3 * loose - 7 * loose * loose);
        double size = Scene.ease(own, 0, 0.2) * (1 - gone);
        double turn = t * (3 + s.rnd(k, 263) * 3) + k;
        Spot place = new Spot(x, y, z, turn, turn * 0.7, turn * 0.4, 1.2 * size);
        Scene in = ClassicKit.in(s, place);
        switch (k % 6) {
            case 0 -> ClassicKit.model(s, ClassicModels.HAY, place);
            case 1 -> ClassicKit.puff(in, 0, 0, 0, 0.32, 0, LEAF);
            case 2 -> ClassicKit.model(s, ClassicModels.CRATE, place);
            case 3 -> {
                in.box(0, 0, 0, 0.09, 0.62, 0.05, 0, 0, 0, DIRT[3], in.solid);
                in.box(0.12, 0.02, 0, 0.09, 0.56, 0.05, 0, 0, 0, DIRT[4], in.solid);
                in.box(-0.12, -0.02, 0, 0.09, 0.56, 0.05, 0, 0, 0, DIRT[2], in.solid);
                in.box(0, 0.16, 0.035, 0.34, 0.07, 0.04, 0, 0, 0, DIRT[5], in.solid);
                in.box(0, -0.16, 0.035, 0.34, 0.07, 0.04, 0, 0, 0, DIRT[5], in.solid);
            }
            case 4 -> {
                in.box(0, 0, 0, 0.26, 0.2, 0.24, 0, 0, 0, ClassicKit.STONE[3], in.solid);
                in.box(0.05, 0.05, 0.02, 0.2, 0.18, 0.18, 0, 0, 0, ClassicKit.STONE[4], in.solid);
                in.box(-0.08, -0.04, -0.03, 0.16, 0.16, 0.22, 0, 0, 0, ClassicKit.STONE[2], in.solid);
            }
            default -> ClassicKit.model(s, ClassicModels.FEATHER, place);
        }
    }

    private static void crumb(Scene s, double t, int i) {
        double own = t - 1.2 * s.rnd(i, 264);
        double loose = Math.max(0, t - RELEASE);
        double gone = Scene.ease(t, 3.2 + 0.1 * s.rnd(i, 265), 0.24);
        if (own <= 0 || gone >= 1) {
            return;
        }
        double cycle = own * (0.4 + 0.3 * s.rnd(i, 266));
        double up = cycle - Math.floor(cycle);
        double h = 4 * up;
        double r = radius(h) * (1.15 + 0.5 * s.rnd(i, 267)) + loose * 2.6;
        double a = i * 2.399963 - t * (6.5 - 0.9 * h);
        double size = 0.075 * (0.6 + 0.8 * s.rnd(i, 268)) * Math.min(1, Math.min(up * 8, (1 - up) * 8)) * (1 - gone);
        int argb = i % 3 == 0 ? LEAF[3 + i % 2] : i % 3 == 1 ? DIRT[2 + i % 4] : ClassicKit.STONE[2 + i % 3];
        s.box(swayX(t, h) + Math.cos(a) * r, h + 0.05, swayZ(t, h) + Math.sin(a) * r, size, size * 0.5, size * 1.4, -a,
                t * 8 + i, 0, argb, s.solid);
    }

    /** Ploughed ground with grooves that follow the wind. */
    private static void tracks(Scene s, double t) {
        double grown = 1.65 * Scene.out(t, 0, 0.6) * (1 - 0.999 * Scene.ease(t, 3.05, 0.48));
        if (grown < 0.04) {
            return;
        }
        ClassicKit.floor(s.solid, 0.021, grown * 1.25, 0.125, (x, z) -> {
            double d = Math.hypot(x, z);
            double r = d / (grown * ClassicKit.ragged(x, z, 795));
            double g = ClassicKit.grain(x, z, 16);
            double groove = Math.sin(Math.atan2(z, x) * 3 + d * 9 + t * 5);
            return r > 1 || r > 0.7 && g < (r - 0.7) * 2.4 ? 0
                    : ClassicKit.tone(DIRT, 0.2 + 0.28 * g + (groove > 0.5 ? 0.16 : 0) + 0.12 * r);
        });
    }
}
