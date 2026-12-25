package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Motes.Speck;
import java.util.List;

/** Paints what stays behind a moving player for a moment. */
final class TrailEffects {
    static final double SECONDS = 1.1;

    /** The player is drawn one tick behind the newest step, so the trail has to wait that long too. */
    private static final double WAIT = 0.05 / SECONDS;
    /** How many pieces a ribbon has from one step to the next. */
    private static final int FINE = 2;
    private static final int[] BANDS = {0xFFF2445A, 0xFFFF8A34, 0xFFFFD23E, 0xFF5FD65A, 0xFF3FB8F5, 0xFF4C6CF0, 0xFFA457EE};

    /** A place the player was. age goes from 0 (now) to 1 (about to vanish); id never changes for the same place. */
    record Step(double x, double y, double z, double age, int id) {
    }

    private TrailEffects() {
    }

    /** Steps are relative to the camera, oldest first. */
    static void draw(Visuals.Trail style, List<Step> steps, double seconds, int color, Brush solid, Brush glow) {
        switch (style) {
            case NONE -> {
            }
            case GLOW -> ribbon(steps, seconds, color, solid, glow);
            case RAINBOW -> rainbow(steps, seconds, solid, glow);
            default -> {
                int[] c = Motes.painted(color);
                int[] bright = Motes.bright(color);
                for (int i = 0; i < steps.size(); i++) {
                    Step s = steps.get(i);
                    double age = (s.age - WAIT) / (1 - WAIT);
                    if (age <= 0 || age >= 1) {
                        continue;
                    }
                    Step a = i + 1 < steps.size() ? s : steps.get(Math.max(0, i - 1));
                    Step b = i + 1 < steps.size() ? steps.get(i + 1) : s;
                    double way = Math.atan2(b.x - a.x, b.z - a.z);
                    switch (style) {
                        case FLAMES -> flame(s, age, way, seconds, solid, glow);
                        case PETALS -> petals(s, age, solid);
                        case STARS -> star(s, age, seconds, bright, color, solid, glow);
                        case PIXELS -> pixels(s, age, c, color, solid, glow);
                        case HEARTS -> heart(s, age, seconds, solid, glow);
                        default -> snow(s, age, solid);
                    }
                }
            }
        }
    }

    // ---- shared pieces

    private static double rnd(Step s, int salt) {
        return Noise.at(s.id, 600 + salt);
    }

    private static double rnd(Step s, int salt, double from, double to) {
        return from + (to - from) * rnd(s, salt);
    }

    /** Comes up quickly behind the player and shrinks away at the end. */
    private static double size(double age, double grow, double shrink) {
        return Scene.pop(age, 0, grow) * (1 - Scene.ease(age, 1 - shrink, shrink));
    }

    private static void dot(Brush solid, Brush glow, double x, double y, double z, double size, int argb) {
        solid.billboard(solid.plain, x, y, z, size, 0, argb);
        glow.billboard(Sprite.GLOW, x, y, z, size * 4, 0, Colors.fade(argb, 0.3));
    }

    /** The way as a smooth line of x, y, z and age. It ends exactly where the player is drawn between two ticks. */
    private static double[][] path(List<Step> steps) {
        int last = steps.size() - 1;
        double[][] out = new double[last * FINE + 1][];
        int count = 0;
        for (int i = 0; i <= last; i++) {
            Step b = steps.get(i);
            Step c = steps.get(Math.min(last, i + 1));
            Step a = steps.get(Math.max(0, i - 1));
            Step d = steps.get(Math.min(last, i + 2));
            for (int k = 0; k < (i == last ? 1 : FINE); k++) {
                double t = (double) k / FINE;
                double age = Scene.lerp(b.age, c.age, t) - WAIT;
                if (age < 0) {
                    double[] before = count == 0 ? null : out[count - 1];
                    if (before != null && before[3] > 0) {
                        double cut = before[3] / (before[3] - age);
                        out[count++] = new double[] {Scene.lerp(before[0], curve(a.x, b.x, c.x, d.x, t), cut),
                            Scene.lerp(before[1], curve(a.y, b.y, c.y, d.y, t), cut),
                            Scene.lerp(before[2], curve(a.z, b.z, c.z, d.z, t), cut), 0};
                    }
                    return java.util.Arrays.copyOf(out, count);
                }
                out[count++] = new double[] {curve(a.x, b.x, c.x, d.x, t), curve(a.y, b.y, c.y, d.y, t),
                        curve(a.z, b.z, c.z, d.z, t), age / (1 - WAIT)};
            }
        }
        return java.util.Arrays.copyOf(out, count);
    }

    /** A curve through b and c. */
    private static double curve(double a, double b, double c, double d, double t) {
        return b + 0.5 * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
    }

    /** The level direction across the way at a point, as x and z. */
    private static double[] across(double[][] path, int i) {
        double[] a = path[Math.max(0, i - 1)];
        double[] b = path[Math.min(path.length - 1, i + 1)];
        double x = b[0] - a[0];
        double z = b[2] - a[2];
        double length = Math.max(1e-6, Math.hypot(x, z));
        return new double[] {-z / length, x / length};
    }

    /** One piece of a band. Both ends are given as the point on the way, the direction across, and places along it. */
    private static void band(Brush brush, double[] a, double[] an, double a0, double ay0, double a1, double ay1, int ca,
            double[] b, double[] bn, double b0, double by0, double b1, double by1, int cb) {
        brush.point(brush.plain, a[0] + an[0] * a0, a[1] + ay0, a[2] + an[1] * a0, 0.5, 0.5, ca);
        brush.point(brush.plain, a[0] + an[0] * a1, a[1] + ay1, a[2] + an[1] * a1, 0.5, 0.5, ca);
        brush.point(brush.plain, b[0] + bn[0] * b1, b[1] + by1, b[2] + bn[1] * b1, 0.5, 0.5, cb);
        brush.point(brush.plain, b[0] + bn[0] * b0, b[1] + by0, b[2] + bn[1] * b0, 0.5, 0.5, cb);
    }

    // ---- the styles

    /**
     * Light in hard-edged bands: a pale veil between two bright seams with a hot line in its middle. One stands behind
     * the player, as tall as he is, and one lies on the floor. Both thin out towards the end.
     */
    private static void ribbon(List<Step> steps, double seconds, int color, Brush solid, Brush glow) {
        double[][] path = path(steps);
        int hot = Colors.mix(color, Colors.WHITE, 0.7);
        double[] seams = {-1, -0.9, -0.12, 0.12, 0.9, 1};
        double[] light = {0.8, 0.2, 0.75, 0.2, 0.8};
        for (int i = 0; i + 1 < path.length; i++) {
            double[] a = path[i];
            double[] b = path[i + 1];
            double[] an = across(path, i);
            double[] bn = across(path, i + 1);
            double wa = Math.pow(Math.max(0, 1 - a[3]), 1.6);
            double wb = Math.pow(Math.max(0, 1 - b[3]), 1.6);
            int cell = steps.get(i / FINE).id * FINE + i % FINE;
            // It swings like a cloth that is held at the player's back.
            double sa = 0.2 * Math.sin(a[3] * 9 - seconds * 5) * Math.min(1, a[3] * 4);
            double sb = 0.2 * Math.sin(b[3] * 9 - seconds * 5) * Math.min(1, b[3] * 4);
            double ya = 0.95 + 0.1 * Math.sin(a[3] * 7 - seconds * 4) * a[3];
            double yb = 0.95 + 0.1 * Math.sin(b[3] * 7 - seconds * 4) * b[3];
            for (int k = 0; k < 5; k++) {
                // Some squares of the veil are brighter than the rest.
                double grain = k == 1 || k == 3 ? 0.5 + 1.2 * Noise.at(cell * 5 + k, 610) : 1;
                int c = k == 2 ? hot : color;
                int ca = Colors.fade(c, light[k] * grain * Math.min(1, wa * 3));
                int cb = Colors.fade(c, light[k] * grain * Math.min(1, wb * 3));
                band(glow, a, an, sa, ya + seams[k] * 0.72 * wa, sa, ya + seams[k + 1] * 0.72 * wa, ca, b, bn, sb,
                        yb + seams[k] * 0.72 * wb, sb, yb + seams[k + 1] * 0.72 * wb, cb);
                band(glow, a, an, seams[k] * 0.34 * wa, 0.05, seams[k + 1] * 0.34 * wa, 0.05, ca, b, bn,
                        seams[k] * 0.34 * wb, 0.05, seams[k + 1] * 0.34 * wb, 0.05, cb);
            }
        }
        for (Step s : steps) {
            double age = s.age - WAIT;
            if (age > 0) {
                double shine = size(Math.min(1, age * rnd(s, 1, 1.1, 1.9)), 0.15, 0.7);
                dot(solid, glow, s.x + rnd(s, 2, -0.35, 0.35), s.y + rnd(s, 3, 0.1, 1.5) + 0.3 * age,
                        s.z + rnd(s, 4, -0.35, 0.35), 0.022 * shine, hot);
            }
        }
    }

    /** Tongues of fire on the floor and embers above them. */
    private static void flame(Step s, double age, double way, double seconds, Brush solid, Brush glow) {
        double x = s.x + rnd(s, 5, -0.2, 0.2);
        double z = s.z + rnd(s, 6, -0.2, 0.2);
        if (s.id % 3 == 0) {
            double tall = rnd(s, 7, 0.8, 1.25) * Scene.pop(age, 0, 0.12) * Math.pow(1 - age, 0.8);
            Speck frame = Motes.FLAMES[Math.floorMod((int) (seconds * 13) + s.id, 3)];
            double size = 0.07 * tall;
            for (int k = 0; k < 2; k++) {
                frame.draw(solid, x, s.y + 0.01 + frame.height * size / 2, z, size, way + (k + 0.5) * Math.PI / 2, 0, 0,
                        Motes.FIRE);
            }
            glow.billboard(Sprite.GLOW, x, s.y + size * 4, z, size * 9, 0, Colors.fade(Motes.FIRE[2], 0.4));
        } else {
            glow.ground(Sprite.GLOW, x, s.y + 0.03, z, 0.6, 0, Colors.fade(Motes.FIRE[2], 0.5 * (1 - age)));
        }
        for (int k = 0; k < 2; k++) {
            double own = Math.min(1, age * rnd(s, 8 + k, 1.1, 1.8));
            double sway = 0.07 * Math.sin(seconds * 6 + s.id * 2.1 + k);
            dot(solid, glow, s.x + rnd(s, 10 + k, -0.32, 0.32) + sway, s.y + 0.15 + rnd(s, 12 + k, 0.7, 1.5) * own,
                    s.z + rnd(s, 14 + k, -0.32, 0.32) + sway, 0.026 * Math.sqrt(1 - own), Motes.FIRE[4 - (int) (own * 2.9)]);
        }
    }

    /** Petals let go at different heights and swing down to the floor. */
    private static void petals(Step s, double age, Brush solid) {
        double t = age * SECONDS;
        for (int k = 0; k < 2; k++) {
            int salt = 20 + k * 8;
            double high = rnd(s, salt, 0.25, 1.45);
            double phase = rnd(s, salt + 1) * Math.TAU;
            double swing = Math.sin(t * 5 + phase);
            double y = Math.max(0.03, high - 0.35 * t - 0.45 * t * t);
            double size = rnd(s, salt + 2, 0.032, 0.048) * size(age, 0.14, 0.25);
            boolean flat = y <= 0.031;
            Motes.SMALL_PETAL.draw(solid, s.x + rnd(s, salt + 3, -0.42, 0.42) + 0.09 * swing, s.y + y,
                    s.z + rnd(s, salt + 4, -0.42, 0.42) + 0.09 * Math.cos(t * 5 + phase), size, phase + 0.8 * swing,
                    flat ? -Math.PI / 2 : -0.9 + 0.8 * swing, phase + t * 2, s.id % 3 == 0 ? Motes.PALE : Motes.BLOSSOM);
        }
        if (s.id % 5 == 0) {
            Motes.FLOWER.draw(solid, s.x, s.y + 0.05 + 0.5 * Math.pow(1 - age, 2), s.z, 0.026 * size(age, 0.14, 0.25), t * 2,
                    -1.1, t * 3, Motes.BLOSSOM);
        }
    }

    /** Stars hop up, turn and go out with a twinkle. */
    private static void star(Step s, double age, double seconds, int[] c, int color, Brush solid, Brush glow) {
        if (s.id % 3 == 0) {
            double x = s.x + rnd(s, 40, -0.34, 0.34);
            double y = s.y + rnd(s, 41, 0.25, 1.35) + 0.3 * Math.sin(Math.PI * Math.min(1, age * 1.4)) - 0.35 * age * age;
            double z = s.z + rnd(s, 42, -0.34, 0.34);
            double size = rnd(s, 43, 0.034, 0.052) * size(age, 0.16, 0.35);
            Motes.SMALL_STAR.draw(solid, x, y, z, size, seconds * 2.6 + s.id * 1.9, 0, (rnd(s, 44) - 0.5) * 2 * age, c);
            glow.billboard(Sprite.GLOW, x, y, z, size * 10, 0, Colors.fade(color, 0.4));
        }
        for (int k = 0; k < 3; k++) {
            double twinkle = 0.55 + 0.45 * Math.sin(seconds * 11 + s.id * 1.7 + k * 2);
            dot(solid, glow, s.x + rnd(s, 45 + k, -0.45, 0.45), s.y + rnd(s, 48 + k, 0.05, 1.6) - 0.25 * age,
                    s.z + rnd(s, 51 + k, -0.45, 0.45), 0.022 * twinkle * size(age, 0.1, 0.8), c[2 + k]);
        }
    }

    /** Cubes fall out of the player and shrink. */
    private static void pixels(Step s, double age, int[] c, int color, Brush solid, Brush glow) {
        for (int k = 0; k < 3; k++) {
            int salt = 60 + k * 6;
            double size = rnd(s, salt, 0.06, 0.17) * Scene.pop(age, 0, 0.1) * (1 - Scene.ease(age, 0.15, 0.85));
            // The places are on a grid of eighths, so the cubes line up like a picture that falls apart.
            double x = s.x + Math.round(rnd(s, salt + 1, -3, 3)) / 8.0;
            double y = s.y + Math.max(size / 2 + 0.005, Math.round(rnd(s, salt + 2, 0.6, 12.4)) / 8.0
                    - rnd(s, salt + 3, 0.1, 0.8) * age * age);
            double z = s.z + Math.round(rnd(s, salt + 4, -3, 3)) / 8.0;
            int tone = 1 + (int) (4.99 * rnd(s, salt + 5));
            cube(solid, x, y, z, size, c[tone]);
            if (tone > 2) {
                glow.billboard(Sprite.GLOW, x, y, z, size * 1.7, 0, Colors.fade(color, 0.4));
            }
        }
    }

    private static void cube(Brush b, double x, double y, double z, double size, int argb) {
        double h = size / 2;
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int corner = 0; corner < 4; corner++) {
                    double p = corner == 0 || corner == 3 ? -h : h;
                    double q = (corner < 2 ? -h : h) * side;
                    double n = side * h;
                    b.point(b.plain, x + (axis == 0 ? n : axis == 1 ? q : p), y + (axis == 1 ? n : axis == 2 ? q : p),
                            z + (axis == 2 ? n : axis == 0 ? q : p), 0.5, 0.5, argb);
                }
            }
        }
    }

    /** Hearts drift up and beat. */
    private static void heart(Step s, double age, double seconds, Brush solid, Brush glow) {
        double x = s.x + rnd(s, 80, -0.32, 0.32) + 0.06 * Math.sin(age * 8 + s.id);
        double z = s.z + rnd(s, 81, -0.32, 0.32);
        if (s.id % 3 == 0) {
            double y = s.y + rnd(s, 82, 0.2, 1.1) + 0.55 * age;
            double beat = 1 + 0.13 * Math.max(0, Math.sin(seconds * 9 + s.id));
            double size = rnd(s, 83, 0.03, 0.046) * size(age, 0.16, 0.3) * beat;
            Motes.SMALL_HEART.draw(solid, x, y, z, size, seconds * 2.2 + s.id * 1.9, 0, 0.2 * Math.sin(age * 8 + s.id),
                    Motes.ROSE);
            glow.billboard(Sprite.GLOW, x, y, z, size * 9, 0, Colors.fade(Motes.ROSE[2], 0.35));
        } else {
            for (int k = 0; k < 2; k++) {
                dot(solid, glow, x + rnd(s, 84 + k, -0.2, 0.2), s.y + rnd(s, 86 + k, 0.1, 1.2) + 0.7 * age,
                        z + rnd(s, 88 + k, -0.2, 0.2), 0.022 * size(age, 0.1, 0.7), Motes.ROSE[3 + k]);
            }
        }
    }

    /** Flakes and small lumps sink and leave a thin cover on the floor. */
    private static void snow(Step s, double age, Brush solid) {
        double t = age * SECONDS;
        if (s.id % 2 == 0) {
            double y = Math.max(0.15, rnd(s, 90, 0.5, 1.6) - 0.55 * t);
            double size = rnd(s, 91, 0.02, 0.03) * size(age, 0.14, 0.3);
            Motes.FLAKE.draw(solid, s.x + rnd(s, 92, -0.4, 0.4) + 0.08 * Math.sin(t * 4 + s.id), s.y + y,
                    s.z + rnd(s, 93, -0.4, 0.4), size, s.id + 2 * t, 0.2, (rnd(s, 94) - 0.5) * 4 * t, Motes.ICE);
        }
        for (int k = 0; k < 4; k++) {
            int salt = 95 + k * 4;
            double y = Math.max(0.03, rnd(s, salt, 0.2, 1.7) - 0.75 * t);
            solid.billboard(solid.plain, s.x + rnd(s, salt + 1, -0.45, 0.45) + 0.06 * Math.sin(t * 5 + k + s.id), s.y + y,
                    s.z + rnd(s, salt + 2, -0.45, 0.45), rnd(s, salt + 3, 0.014, 0.03) * size(age, 0.1, 0.5), 0,
                    Motes.FROST[2 + k % 3]);
        }
        double cover = size(age, 0.2, 0.5);
        for (int k = 0; k < 2; k++) {
            double half = rnd(s, 111 + k, 0.07, 0.13) * cover;
            double x = s.x + rnd(s, 113 + k, -0.25, 0.25);
            double z = s.z + rnd(s, 115 + k, -0.25, 0.25);
            // Each step has its own height, so neighbours never fight for the same place.
            double y = s.y + 0.012 + 0.0015 * Math.floorMod(s.id * 2 + k, 12);
            solid.point(solid.plain, x - half, y, z - half, 0.5, 0.5, Motes.FROST[2 + k]);
            solid.point(solid.plain, x - half, y, z + half, 0.5, 0.5, Motes.FROST[2 + k]);
            solid.point(solid.plain, x + half, y, z + half, 0.5, 0.5, Motes.FROST[2 + k]);
            solid.point(solid.plain, x + half, y, z - half, 0.5, 0.5, Motes.FROST[2 + k]);
        }
    }

    /** Seven bands side by side, arched like the real thing, with lighter squares running through them. */
    private static void rainbow(List<Step> steps, double seconds, Brush solid, Brush glow) {
        double[][] path = path(steps);
        int bands = BANDS.length;
        double[] at = new double[bands + 1];
        double[] high = new double[bands + 1];
        for (int k = 0; k <= bands; k++) {
            double angle = Math.PI * (0.1 + 0.8 * k / bands);
            at[k] = -Math.cos(angle) * 0.44;
            high[k] = Math.sin(angle) * 0.34;
        }
        for (int i = 0; i + 1 < path.length; i++) {
            double[] a = path[i];
            double[] b = path[i + 1];
            double[] an = across(path, i);
            double[] bn = across(path, i + 1);
            double wa = Math.pow(Math.max(0, 1 - a[3]), 0.6);
            double wb = Math.pow(Math.max(0, 1 - b[3]), 0.6);
            double ya = 0.42 + 0.07 * Math.sin(a[3] * 14 - seconds * 6) * Math.min(1, a[3] * 5) + 0.1 * a[3];
            double yb = 0.42 + 0.07 * Math.sin(b[3] * 14 - seconds * 6) * Math.min(1, b[3] * 5) + 0.1 * b[3];
            // Counted from the oldest step, whose number never changes for a place.
            int cell = steps.get(i / FINE).id * FINE + i % FINE;
            for (int k = 0; k < bands; k++) {
                int c = BANDS[k];
                double grain = Noise.at(cell * 7 + k, 620);
                c = grain > 0.8 ? Colors.mix(c, Colors.WHITE, 0.4) : grain < 0.16 ? Colors.mix(c, 0xFF2A1450, 0.2) : c;
                band(solid, a, an, at[k] * wa, ya + high[k] * wa, at[k + 1] * wa, ya + high[k + 1] * wa, c, b, bn,
                        at[k] * wb, yb + high[k] * wb, at[k + 1] * wb, yb + high[k + 1] * wb, c);
            }
        }
        for (Step s : steps) {
            double age = s.age - WAIT;
            if (age > 0) {
                double shine = size(Math.min(1, age * rnd(s, 120, 1, 1.8)), 0.12, 0.6);
                dot(solid, glow, s.x + rnd(s, 121, -0.5, 0.5), s.y + rnd(s, 122, 0.3, 1.2) + 0.3 * age,
                        s.z + rnd(s, 123, -0.5, 0.5), 0.024 * shine,
                        Colors.mix(BANDS[Math.floorMod(s.id, bands)], Colors.WHITE, 0.6));
            }
        }
    }
}
