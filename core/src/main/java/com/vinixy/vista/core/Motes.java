package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Floating ambience around the camera and the aura around the player. */
public final class Motes {
    private static final double BOX = 24;
    private static final int AMBIENT_COUNT = 230;

    private Motes() {
    }

    /**
     * Each speck's place depends only on its number and the time, wrapped into a box around the camera. Nothing is
     * stored or simulated, so the cost stays the same however long you play.
     */
    public static void ambience(Visuals.Ambience style, long millis, double camX, double camY, double camZ, int color,
                                Brush brush) {
        if (style == Visuals.Ambience.NONE) {
            return;
        }
        double t = millis / 1000.0;
        int hot = Colors.mix(color, Colors.WHITE, 0.6);
        int[] petal = painted(color);
        int[] pale = painted(Colors.mix(color, Colors.WHITE, 0.5));
        int[][] leaves = {petal, painted(Colors.mix(color, 0xFFD9482E, 0.6)), painted(Colors.mix(color, 0xFFFFD35E, 0.55))};
        for (int i = 0; i < AMBIENT_COUNT; i++) {
            double r1 = Noise.at(i, 1);
            double r2 = Noise.at(i, 2);
            double r3 = Noise.at(i, 3);
            double phase = r1 * Math.TAU;
            double sway = Math.sin(t * (0.4 + r2 * 0.5) + phase) + (matte(style) ? t * 0.35 : 0);
            double vertical = switch (style) {
                case NONE -> 0;
                case FIREFLIES -> 0.6 * Math.sin(t * 0.5 + phase * 2);
                case EMBERS -> t * (0.5 + r2 * 0.5);
                case STARDUST -> -t * (0.25 + r3 * 0.35);
                case PETALS -> -t * (0.45 + r3 * 0.35);
                case SNOW -> -t * (0.8 + r3 * 0.6);
                case LEAVES -> -t * (0.55 + r3 * 0.45);
            };
            double x = wrap(r1 * BOX + sway * 0.9 - camX);
            double y = wrap(r2 * BOX + vertical - camY);
            double z = wrap(r3 * BOX + Math.cos(t * 0.35 + phase) * 0.9 - camZ);
            double distance = Math.sqrt(x * x + y * y + z * z);
            // Fades out at the edge of the box, where specks jump sides, and right in front of the eyes.
            double fade = Math.clamp((BOX / 2 - distance) / 3, 0, 1) * Math.clamp((distance - 1) / 1.5, 0, 1);
            double blink = Math.pow(0.5 + 0.5 * Math.sin(t * (1 + r3 * 1.5) + phase * 3), 2);
            // Matter shrinks instead of fading, so its pixels stay crisp to the end.
            double near = Math.sqrt(fade);
            switch (style) {
                case NONE -> {
                }
                case FIREFLIES -> {
                    brush.billboard(Sprite.GLOW, x, y, z, 0.24, 0, Colors.fade(color, 0.6 * fade * blink));
                    brush.billboard(Sprite.GLOW, x, y, z, 0.05 * Math.sqrt(fade * blink), 0, Colors.fade(Colors.WHITE, fade));
                }
                case EMBERS -> {
                    double flicker = 0.7 + 0.3 * Math.sin(t * 9 + phase * 5);
                    brush.billboard(Sprite.GLOW, x, y, z, 0.13 + 0.05 * r3, 0, Colors.fade(color, fade * 0.6 * flicker));
                    // A crumb with a hotter heart that leaves a short streak.
                    double size = (0.018 + 0.02 * r2) * near;
                    brush.streak(Sprite.GLOW, x, y - size, z, size * 1.6, size * 3.2, Colors.fade(color, fade * flicker));
                    brush.billboard(Sprite.GLOW, x, y, z, size * 1.5, 0, Colors.fade(Colors.mix(hot, Colors.WHITE, 0.5), fade * flicker));
                }
                case STARDUST -> {
                    double shine = fade * (0.25 + 0.75 * blink);
                    brush.billboard(Sprite.SPARK, x, y, z, 0.12 + 0.12 * r2, 0, Colors.fade(hot, shine * 0.7));
                    brush.billboard(Sprite.GLOW, x, y, z, (0.03 + 0.02 * r2) * Math.sqrt(shine), 0, Colors.WHITE);
                }
                case PETALS -> leaf(brush, Sprite.PETAL, x, y, z, (0.075 + 0.035 * r2) * near, t * (0.5 + r2) + phase,
                        t * (0.9 + r3) + phase * 3, phase, 0.8 + 0.3 * Math.sin(t + phase), i % 3 == 0 ? pale[3] : petal[3],
                        i % 3 == 0 ? pale[4] : petal[4]);
                case LEAVES -> {
                    int[] leaf = leaves[i % leaves.length];
                    leaf(brush, Sprite.LEAF, x, y, z, (0.09 + 0.04 * r2) * near, t * (0.6 + r2) + phase, t * (0.8 + r3) + phase * 3,
                            phase, 0.5 + 0.4 * Math.sin(t * 1.3 + phase), leaf[2], leaf[3]);
                }
                case SNOW -> {
                    if (i % 3 == 0) {
                        brush.card(Sprite.SNOW, x, y, z, (0.075 + 0.045 * r2) * near, phase + t * (r3 - 0.5),
                                0.5 * Math.sin(t + phase), 0xFFF2FAFF);
                    } else {
                        brush.billboard(Sprite.DISC, x, y, z, (0.018 + 0.024 * r2) * near, 0, i % 3 == 1 ? FROST[2] : FROST[3]);
                    }
                }
            }
        }
    }

    /** Things made of matter cover what is behind them; the rest is light and adds to it. */
    public static boolean matte(Visuals.Ambience style) {
        return style == Visuals.Ambience.PETALS || style == Visuals.Ambience.SNOW || style == Visuals.Ambience.LEAVES;
    }

    public static boolean matte(Visuals.Aura style) {
        return style == Visuals.Aura.PETALS;
    }

    /** Drawn around the player's feet position. */
    public static void aura(Visuals.Aura style, long millis, double x, double y, double z, int color, Brush brush) {
        double t = millis / 1000.0;
        int hot = Colors.mix(color, Colors.WHITE, 0.6);
        switch (style) {
            case NONE -> {
            }
            case ORBIT -> {
                double[][] way = new double[34][4];
                for (int comet = 0; comet < 3; comet++) {
                    double[] head = {0, 0, 0};
                    for (int i = 0; i < way.length; i++) {
                        double at = t * 2.4 - i * 0.05 + comet * Math.TAU / 3;
                        way[i][0] = x + Math.cos(at) * 0.78;
                        way[i][1] = y + 1 + 0.6 * Math.sin(at * 0.7 + comet * 2);
                        way[i][2] = z + Math.sin(at) * 0.78;
                        way[i][3] = 1 - (double) i / (way.length - 1);
                    }
                    System.arraycopy(way[0], 0, head, 0, 3);
                    ribbon(brush, way, 0.16, x, z, Colors.fade(color, 0.5));
                    ribbon(brush, way, 0.05, x, z, Colors.fade(hot, 0.9));
                    // Dust that breaks away from the tail and glitters.
                    for (int i = 0; i < 14; i++) {
                        double life = (t * 0.9 + Noise.at(i + comet * 20, 4)) % 1;
                        double[] from = way[2 + (int) (life * 26)];
                        double loose = 0.03 + 0.16 * life;
                        double wink = 0.5 + 0.5 * Math.sin(t * 11 + i * 2.1);
                        brush.billboard(i % 3 == 0 ? Sprite.SPARK : Sprite.GLOW, from[0] + loose * Math.sin(i * 2.4 + comet),
                                from[1] + loose * Math.cos(i * 4.1) - 0.1 * life, from[2] + loose * Math.sin(i * 5.3),
                                (i % 3 == 0 ? 0.07 : 0.03) * (1 - life * 0.6), i, Colors.fade(hot, (1 - life) * (0.4 + 0.6 * wink)));
                    }
                    brush.billboard(Sprite.GLOW, head[0], head[1], head[2], 0.3, 0, Colors.fade(color, 0.7));
                    brush.billboard(Sprite.GLOW, head[0], head[1], head[2], 0.11, 0, Colors.WHITE);
                    brush.billboard(Sprite.SPARK, head[0], head[1], head[2], 0.24, t * 1.5 + comet, hot);
                }
            }
            case RISING -> {
                brush.ground(Sprite.GLOW, x, y + 0.03, z, 1.2, 0, Colors.fade(color, 0.5));
                for (int k = 0; k < 2; k++) {
                    double life = (t * 0.5 + k * 0.5) % 1;
                    brush.ground(Sprite.RING, x, y + 0.035, z, 1.15 * (1 - 0.6 * life), 0,
                            Colors.fade(color, 0.7 * Math.sin(Math.PI * life)));
                }
                for (int i = 0; i < 46; i++) {
                    double life = (t * (0.3 + Noise.at(i, 4) * 0.3) + Noise.at(i, 5)) % 1;
                    double angle = Noise.at(i, 6) * Math.TAU + life * 1.8;
                    double radius = 0.45 + Noise.at(i, 7) * 0.4;
                    double shine = Math.sin(life * Math.PI);
                    double cx = x + Math.cos(angle) * radius;
                    double cz = z + Math.sin(angle) * radius;
                    double cy = y + life * 2.2;
                    double size = (0.02 + 0.02 * Noise.at(i, 8)) * (1 - life * 0.4);
                    // Each one pulls a line of light behind it.
                    brush.streak(Sprite.GLOW, cx, cy - size * 5, cz, size * 1.1, size * 7, Colors.fade(color, 0.8 * shine));
                    brush.billboard(Sprite.GLOW, cx, cy, cz, size * 4, 0, Colors.fade(color, 0.6 * shine));
                    brush.billboard(Sprite.GLOW, cx, cy, cz, size * 1.5, 0, Colors.fade(Colors.WHITE, shine));
                    if (i % 4 == 0) {
                        double wink = 0.6 + 0.4 * Math.sin(t * 8 + i);
                        brush.billboard(Sprite.SPARK, cx, cy, cz, size * 5 * wink, angle, Colors.fade(hot, shine * wink));
                    }
                }
            }
            case SIGIL -> {
                brush.ground(Sprite.GLOW, x, y + 0.02, z, 1.7, 0, Colors.fade(color, 0.4));
                brush.ground(Sprite.SIGIL, x, y + 0.03, z, 1.35, t * 0.35, color);
                double pulse = t * 0.5 % 1;
                brush.ground(Sprite.RING, x, y + 0.035, z, 0.4 + 1.3 * pulse, 0, Colors.fade(hot, 0.6 * (1 - pulse)));
                veil(brush, x, y + 0.03, z, 1.25, 0.75, t, color);
                // A smaller ring floats above it and turns the other way.
                double lift = 0.2 + 0.05 * Math.sin(t * 1.4);
                brush.ground(Sprite.DOUBLE_RING, x, y + lift, z, 0.95, -t * 0.6, Colors.fade(hot, 0.45));
                for (int i = 0; i < 28; i++) {
                    double life = (t * 0.45 + Noise.at(i, 10)) % 1;
                    double angle = i * 2.399963 + t * 0.35;
                    double cx = x + Math.cos(angle) * 1.25;
                    double cz = z + Math.sin(angle) * 1.25;
                    double shine = Math.min(1, life * 6) * (1 - life);
                    brush.streak(Sprite.GLOW, cx, y + life * 1.1, cz, 0.03, 0.12, Colors.fade(color, shine));
                    brush.billboard(i % 4 == 0 ? Sprite.SPARK : Sprite.GLOW, cx, y + 0.08 + life * 1.1, cz, i % 4 == 0 ? 0.1 : 0.045, i,
                            Colors.fade(hot, shine));
                }
            }
            case PETALS -> {
                int[] petal = painted(color);
                int[] pale = painted(Colors.mix(color, Colors.WHITE, 0.5));
                for (int i = 0; i < 46; i++) {
                    double life = (t * 0.16 + Noise.at(i, 11)) % 1;
                    double angle = i * 2.4 + life * 9;
                    double radius = 0.55 + 0.5 * Noise.at(i, 12) + 0.25 * life;
                    double size = Math.min(1, Math.sin(life * Math.PI) * 3);
                    double cx = x + Math.cos(angle) * radius;
                    double cz = z + Math.sin(angle) * radius;
                    double cy = y + 0.05 + life * 2.3;
                    if (i % 6 == 0) {
                        blossom(brush, cx, cy, cz, 0.095 * size, Math.PI / 2 - angle, 0.5 * Math.sin(t * 2 + i), t + i, petal);
                    } else {
                        leaf(brush, Sprite.PETAL, cx, cy, cz, (0.06 + 0.025 * Noise.at(i, 13)) * size, angle * 2, t * 2 + i, i,
                                0.8 + 0.3 * Math.sin(t * 1.7 + i), i % 3 == 0 ? pale[3] : petal[3], i % 3 == 0 ? pale[4] : petal[4]);
                    }
                }
            }
            case FLAMES -> {
                brush.ground(Sprite.GLOW, x, y + 0.03, z, 1.5, 0, Colors.fade(color, 0.6));
                brush.ground(Sprite.RING, x, y + 0.035, z, 1.0 + 0.03 * Math.sin(t * 3), 0, Colors.fade(color, 0.5));
                for (int i = 0; i < 20; i++) {
                    double angle = Math.TAU * (i + 0.6 * Noise.at(i, 14)) / 20;
                    double radius = 0.56 + 0.34 * Noise.at(i, 15);
                    double life = (t * (0.6 + 0.4 * Noise.at(i, 16)) + Noise.at(i, 17)) % 1;
                    double tall = (0.65 + 0.6 * Noise.at(i, 18)) * Math.pow(Math.sin(life * Math.PI), 0.6);
                    double shine = Math.min(1, Math.sin(life * Math.PI) * 1.6);
                    double cx = x + Math.cos(angle) * radius;
                    double cz = z + Math.sin(angle) * radius;
                    // Turned along the circle, so the flames stand around the player like a crown. Light adds up, so the
                    // outer flame is faint and only the heart gets close to white.
                    flame(brush, cx, y + 0.02 + 0.12 * life, cz, 0.24 * tall, 0.82 * tall, angle + Math.PI / 2, t * 7 + i * 1.7,
                            Colors.fade(color, 0.5 * shine));
                    flame(brush, cx, y + 0.02 + 0.12 * life, cz, 0.13 * tall, 0.55 * tall, angle + Math.PI / 2, t * 7 + i * 1.7 + 0.4,
                            Colors.fade(hot, 0.7 * shine));
                }
                for (int i = 0; i < 26; i++) {
                    double life = (t * 0.55 + Noise.at(i, 19)) % 1;
                    double angle = Noise.at(i, 20) * Math.TAU + life * 2;
                    double r = 0.78 + 0.05 * Math.sin(life * 9 + i);
                    double cx = x + Math.cos(angle) * r;
                    double cz = z + Math.sin(angle) * r;
                    double cy = y + 0.2 + life * 1.9;
                    brush.streak(Sprite.GLOW, cx, cy, cz, 0.05 * (1 - life), 0.1 * (1 - life), Colors.fade(color, 1 - life));
                    brush.billboard(Sprite.GLOW, cx, cy, cz, 0.034 * (1 - life), 0, Colors.fade(Colors.WHITE, 1 - life));
                }
            }
        }
    }

    /** A soft band along points that hold a place and how wide it is there, seen from every side. */
    private static void ribbon(Brush brush, double[][] way, double wide, double x, double z, int color) {
        for (int i = 0; i + 1 < way.length; i++) {
            double[] a = way[i];
            double[] b = way[i + 1];
            int ca = Colors.fade(color, a[3] * a[3]);
            int cb = Colors.fade(color, b[3] * b[3]);
            double wa = wide * (0.25 + 0.75 * a[3]);
            double wb = wide * (0.25 + 0.75 * b[3]);
            brush.point(Sprite.GLOW, a[0], a[1] - wa, a[2], 0.5, 0, ca);
            brush.point(Sprite.GLOW, a[0], a[1] + wa, a[2], 0.5, 1, ca);
            brush.point(Sprite.GLOW, b[0], b[1] + wb, b[2], 0.5, 1, cb);
            brush.point(Sprite.GLOW, b[0], b[1] - wb, b[2], 0.5, 0, cb);
            // The second one lies flat and points away from the middle.
            double ka = wa / Math.max(0.01, Math.hypot(a[0] - x, a[2] - z));
            double kb = wb / Math.max(0.01, Math.hypot(b[0] - x, b[2] - z));
            brush.point(Sprite.GLOW, a[0] - (a[0] - x) * ka, a[1], a[2] - (a[2] - z) * ka, 0.5, 0, ca);
            brush.point(Sprite.GLOW, a[0] + (a[0] - x) * ka, a[1], a[2] + (a[2] - z) * ka, 0.5, 1, ca);
            brush.point(Sprite.GLOW, b[0] + (b[0] - x) * kb, b[1], b[2] + (b[2] - z) * kb, 0.5, 1, cb);
            brush.point(Sprite.GLOW, b[0] - (b[0] - x) * kb, b[1], b[2] - (b[2] - z) * kb, 0.5, 0, cb);
        }
    }

    /** A flame whose tip whips about. */
    private static void flame(Brush brush, double x, double y, double z, double wide, double high, double yaw, double beat,
            int argb) {
        if (argb >>> 24 < 3 || high < 0.01) {
            return;
        }
        int rows = 6;
        double dx = Math.cos(yaw);
        double dz = Math.sin(yaw);
        double[] at = new double[rows + 1];
        for (int i = 0; i <= rows; i++) {
            double h = (double) i / rows;
            at[i] = wide * (0.55 * h * Math.sin(beat - h * 4.5) + 0.2 * h * Math.sin(beat * 1.7 - h * 8));
        }
        for (int i = 0; i < rows; i++) {
            double a = (double) i / rows;
            double b = (double) (i + 1) / rows;
            brush.point(Sprite.FLAME, x + dx * (at[i] - wide), y + a * high, z + dz * (at[i] - wide), 0, 1 - a, argb);
            brush.point(Sprite.FLAME, x + dx * (at[i] + wide), y + a * high, z + dz * (at[i] + wide), 1, 1 - a, argb);
            brush.point(Sprite.FLAME, x + dx * (at[i + 1] + wide), y + b * high, z + dz * (at[i + 1] + wide), 1, 1 - b, argb);
            brush.point(Sprite.FLAME, x + dx * (at[i + 1] - wide), y + b * high, z + dz * (at[i + 1] - wide), 0, 1 - b, argb);
        }
    }

    /**
     * A petal or a leaf that is bent along its length and folded along its middle. Turned by roll in its own plane, then
     * pitch, then yaw.
     */
    private static void leaf(Brush brush, Sprite s, double x, double y, double z, double size, double yaw,
            double pitch, double roll, double curl, int stem, int tip) {
        if (size < 0.004) {
            return;
        }
        double cy = Math.cos(yaw);
        double sy = Math.sin(yaw);
        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);
        double cr = Math.cos(roll) * size;
        double sr = Math.sin(roll) * size;
        double[][] p = new double[12][3];
        int rows = 3;
        for (int j = 0; j <= rows; j++) {
            for (int i = 0; i < 3; i++) {
                double u = i - 1;
                double v = 2.0 * j / rows - 1;
                double deep = curl * (0.45 * v * v - 0.2) + 0.32 * Math.abs(u);
                double ax = u * cr - v * sr;
                double ay = -(u * sr + v * cr);
                double az = deep * size;
                double by = ay * cp - az * sp;
                double bz = ay * sp + az * cp;
                double[] o = p[j * 3 + i];
                o[0] = x + ax * cy + bz * sy;
                o[1] = y + by;
                o[2] = z - ax * sy + bz * cy;
            }
        }
        for (int j = 0; j < rows; j++) {
            int low = Colors.mix(tip, stem, (double) (j + 1) / rows);
            int high = Colors.mix(tip, stem, (double) j / rows);
            for (int i = 0; i < 2; i++) {
                corner(brush, s, p[j * 3 + i], i / 2.0, (double) j / rows, high);
                corner(brush, s, p[j * 3 + 3 + i], i / 2.0, (j + 1.0) / rows, low);
                corner(brush, s, p[j * 3 + 4 + i], (i + 1) / 2.0, (j + 1.0) / rows, low);
                corner(brush, s, p[j * 3 + 1 + i], (i + 1) / 2.0, (double) j / rows, high);
            }
        }
    }

    private static void corner(Brush brush, Sprite s, double[] p, double u, double v, int argb) {
        brush.point(s, p[0], p[1], p[2], u, v, argb);
    }

    /** Five petals around a yellow heart, like a cup. */
    private static void blossom(Brush brush, double x, double y, double z, double size, double yaw, double pitch, double roll,
            int[] petal) {
        if (size < 0.006) {
            return;
        }
        double cy = Math.cos(yaw);
        double sy = Math.sin(yaw);
        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);
        double[][] p = new double[4][3];
        for (int i = 0; i < 6; i++) {
            boolean heart = i == 5;
            double a = roll + i * Math.TAU / 5;
            for (int k = 0; k < 4; k++) {
                double u = k == 0 || k == 1 ? -1 : 1;
                double v = k == 0 || k == 3 ? 1 : 0;
                double wide = (heart ? 0.24 : 0.52 * (0.4 + 0.6 * v)) * u;
                double out = heart ? 0.48 * v - 0.24 : 0.06 + 0.94 * v;
                double ax = (Math.sin(a) * out + Math.cos(a) * wide) * size;
                double ay = (Math.cos(a) * out - Math.sin(a) * wide) * size;
                // Both sides of the heart are out in the open.
                double az = (heart ? 0.05 : 0.34 * v * v) * size;
                double by = ay * cp - az * sp;
                double bz = ay * sp + az * cp;
                p[k][0] = x + ax * cy + bz * sy;
                p[k][1] = y + by;
                p[k][2] = z - ax * sy + bz * cy;
            }
            for (int k = 0; k < 4; k++) {
                double u = k == 0 || k == 1 ? 0 : 1;
                double v = k == 0 || k == 3 ? 0 : 1;
                corner(brush, heart ? Sprite.DISC : Sprite.PETAL, p[k], u, v, heart ? 0xFFFFD35E : v > 0 ? petal[2] : petal[4]);
            }
        }
    }

    /** A soft curtain of light standing on the edge of the sigil. */
    private static void veil(Brush brush, double x, double y, double z, double r, double height, double t, int color) {
        int sides = 48;
        for (int i = 0; i < sides; i++) {
            double a = Math.TAU * i / sides;
            double b = Math.TAU * (i + 1) / sides;
            int ca = Colors.fade(color, sheer(brush, a) * (0.1 + 0.3 * Noise.smooth(i / 3.0 + t * 1.5, 16, 9)));
            int cb = Colors.fade(color, sheer(brush, b) * (0.1 + 0.3 * Noise.smooth((i + 1) / 3.0 + t * 1.5, 16, 9)));
            brush.point(Sprite.SOLID, x + Math.cos(a) * r, y, z + Math.sin(a) * r, 0.5, 0.5, ca);
            brush.point(Sprite.SOLID, x + Math.cos(b) * r, y, z + Math.sin(b) * r, 0.5, 0.5, cb);
            brush.point(Sprite.SOLID, x + Math.cos(b) * r, y + height, z + Math.sin(b) * r, 0.5, 0.5, cb & 0xFFFFFF);
            brush.point(Sprite.SOLID, x + Math.cos(a) * r, y + height, z + Math.sin(a) * r, 0.5, 0.5, ca & 0xFFFFFF);
        }
    }

    /** Light has no edge, so the veil is gone where it would be seen from the side. */
    private static double sheer(Brush brush, double angle) {
        double beside = brush.beside(Math.cos(angle), Math.sin(angle));
        return Math.pow(1 - beside * beside, 0.75);
    }

    private static double wrap(double value) {
        return value - Math.floor(value / BOX + 0.5) * BOX;
    }

    // ---- little pictures that several effects share. 0 is the outline or the darkest colour.

    static final int[] ROSE = {0xFF7A1238, 0xFFC4244E, 0xFFF23C64, 0xFFFF6C88, 0xFFFFA8B8, 0xFFFFFFFF};
    static final int[] FIRE = {0xFF6E1410, 0xFFC4300E, 0xFFF26A12, 0xFFFFA824, 0xFFFFE066, 0xFFFFFBD8};
    static final int[] FROST = {0xFF5E8FC0, 0xFF93BEE2, 0xFFC4E2F4, 0xFFF2FAFF, 0xFFFFFFFF};
    static final int[] BLOSSOM = {0xFFB04A78, 0xFFE0749E, 0xFFF79CBC, 0xFFFFC2D6, 0xFFFFE6EE, 0xFFFFD35E};
    static final int[] PALE = {0xFFE0749E, 0xFFF79CBC, 0xFFFFC2D6, 0xFFFFE6EE, 0xFFFFFFFF, 0xFFFFE08A};
    /** For the snowflake picture. */
    static final int[] ICE = {0xFF93BEE2, 0xFFC4E2F4, 0xFFF2FAFF, 0xFFFFFFFF};

    static final Speck STAR = Speck.outlined(2.4, 2,
            "....4....",
            "...444...",
            "...443...",
            "544433332",
            ".5443332.",
            "..43332..",
            "..33222..",
            ".332.221.",
            ".32...11.");
    static final Speck GLINT = new Speck(0, "..2..", "..1..", "21012", "..1..", "..2..");
    static final Speck HEART = Speck.outlined(2.4, 1,
            ".33.32.",
            "3543322",
            "3433322",
            "3333221",
            ".33221.",
            "..221..",
            "...1...");
    static final Speck PETAL = new Speck(0, ".3.4.", "33444", "23344", "22334", ".123.", "..1..");
    static final Speck FLOWER = new Speck(0,
            "...33.33...",
            "...33333...",
            "33.13331.44",
            "33311311444",
            ".331555134.",
            "..1155511..",
            ".231555132.",
            "2221131122.",
            "222.121.222",
            ".22.222.22.",
            "....222....");
    /** Simple ones with fewer quads, for things that are drawn in large numbers. */
    static final Speck SMALL_STAR = new Speck(2, 1, "...4...", "..443..", "4443332", ".44332.", ".43.32.", ".3...2.");
    static final Speck SMALL_HEART = new Speck(2.4, 1, ".44.33.", "4543332", "4433332", ".33322.", "..322..", "...2...");
    static final Speck SMALL_PETAL = new Speck(0, "33..", "3332", "3322", ".222", "...1");
    static final Speck LEAF = new Speck(0, "..4..", ".342.", "33422", ".342.", "33422", ".342.", "..1..", ".1...");
    static final Speck[] FLAMES = {
        new Speck(0,
                "....0..",
                "...1...",
                "0..11..",
                "..12..0",
                ".1221..",
                ".1232.1",
                "12332.1",
                "1234321",
                "1345431",
                ".24542."),
        new Speck(0,
                "..0....",
                "...1...",
                "...21..",
                ".1.21.0",
                "0.1221.",
                "1.2321.",
                "1.23321",
                "1234321",
                "1345431",
                ".24542."),
        new Speck(0,
                ".......",
                "...0..0",
                "..11...",
                ".0.21..",
                "..1221.",
                "11.232.",
                ".233321",
                "1234321",
                "1345431",
                ".24542.")};
    static final Speck FLAKE = new Speck(0,
            "...3.3...",
            "....3....",
            "..2.3.2..",
            "3..232..3",
            ".3333333.",
            "3..232..3",
            "..2.3.2..",
            "....3....",
            "...3.3...");

    /** From dark to light with an outline first and white last, for Speck pictures in a chosen colour. */
    static int[] painted(int color) {
        int[] r = Pix.ramp(color & 0xFFFFFF, 6);
        return new int[] {Colors.mix(r[0], r[1], 0.75), Colors.mix(r[1], r[2], 0.45), Colors.mix(r[2], color, 0.6),
                Colors.mix(color, Colors.WHITE, 0.14), Colors.mix(color, Colors.WHITE, 0.55), Colors.WHITE};
    }

    /** One step lighter, for things that shine by themselves. */
    static int[] bright(int color) {
        int[] c = painted(color);
        return new int[] {c[1], c[2], c[3], c[4], c[5], c[5]};
    }

    /**
     * A small pixel picture, flat or with thickness, that is drawn cube by cube. Each digit is the number of a colour in
     * the palette it is drawn with; anything else is empty. Neighbouring pixels of one colour share a quad.
     */
    static final class Speck {
        /** Flat pictures use this place in the plain spot, which tells whoever lights them that they are thin as paper. */
        static final double THIN = 0.25;
        private final List<float[]> quads = new ArrayList<>();
        private final double spot;
        final int width;
        final int height;

        /** deep is the thickness in pixels; 0 makes a flat picture seen from both sides. */
        Speck(double deep, String... rows) {
            this(deep, -1, rows);
        }

        /** side is the colour of all sides, or -1 when each side pixel takes the colour of its front. */
        private Speck(double deep, int side, String... rows) {
            height = rows.length;
            width = rows[0].length();
            spot = deep > 0 ? 0.5 : THIN;
            boolean[][] done = new boolean[height][width];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int tone = tone(rows, x, y);
                    if (tone < 0 || done[y][x]) {
                        continue;
                    }
                    int right = x + 1;
                    while (tone(rows, right, y) == tone && !done[y][right]) {
                        right++;
                    }
                    int low = y + 1;
                    while (same(rows, done, x, right, low, tone)) {
                        low++;
                    }
                    for (int j = y; j < low; j++) {
                        Arrays.fill(done[j], x, right, true);
                    }
                    face(tone, x, y, right, low, deep / 2);
                    if (deep > 0) {
                        face(tone, right, y, x, low, -deep / 2);
                    }
                }
            }
            if (deep > 0) {
                for (int y = 0; y < height; y++) {
                    edges(rows, y, 0, 1, 0, width, 0, -1, deep / 2, side);
                    edges(rows, y, 0, 1, 0, width, 0, 1, deep / 2, side);
                }
                for (int x = 0; x < width; x++) {
                    edges(rows, 0, x, 0, 1, height, -1, 0, deep / 2, side);
                    edges(rows, 0, x, 0, 1, height, 1, 0, deep / 2, side);
                }
            }
        }

        /** With a line of colour 0 around the picture, which keeps it readable in front of anything. */
        static Speck outlined(double deep, int side, String... rows) {
            String[] out = new String[rows.length + 2];
            for (int y = 0; y < out.length; y++) {
                StringBuilder line = new StringBuilder();
                for (int x = 0; x < rows[0].length() + 2; x++) {
                    int tone = tone(rows, x - 1, y - 1);
                    boolean near = tone(rows, x - 2, y - 1) >= 0 || tone(rows, x, y - 1) >= 0
                            || tone(rows, x - 1, y - 2) >= 0 || tone(rows, x - 1, y) >= 0;
                    line.append(tone >= 0 ? (char) ('0' + tone) : near ? '0' : '.');
                }
                out[y] = line.toString();
            }
            return new Speck(deep, side, out);
        }

        private static int tone(String[] rows, int x, int y) {
            if (y < 0 || y >= rows.length || x < 0 || x >= rows[y].length()) {
                return -1;
            }
            char c = rows[y].charAt(x);
            return c >= '0' && c <= '9' ? c - '0' : -1;
        }

        private static boolean same(String[] rows, boolean[][] done, int x, int right, int y, int tone) {
            for (int i = x; i < right; i++) {
                if (tone(rows, i, y) != tone || done[y][i]) {
                    return false;
                }
            }
            return true;
        }

        private void face(int tone, double x0, double y0, double x1, double y1, double z) {
            quad(tone, x0, y0, z, x0, y1, z, x1, y1, z, x1, y0, z);
        }

        /** The sides of one row or column that look towards (nx, ny). */
        private void edges(String[] rows, int y, int x, int dx, int dy, int count, int nx, int ny, double z, int side) {
            for (int i = 0; i < count; i++) {
                int from = i;
                int tone = open(rows, x + dx * i, y + dy * i, nx, ny);
                while (tone >= 0 && i + 1 < count && open(rows, x + dx * (i + 1), y + dy * (i + 1), nx, ny) == tone) {
                    i++;
                }
                if (tone < 0) {
                    continue;
                }
                boolean far = nx + ny > 0;
                double ax = x + dx * from + (dy != 0 && far ? 1 : 0);
                double ay = y + dy * from + (dx != 0 && far ? 1 : 0);
                double bx = ax + dx * (i + 1 - from);
                double by = ay + dy * (i + 1 - from);
                // Turned around for the opposite side, so that every quad faces outwards.
                double front = far == (dx != 0) ? z : -z;
                quad(side < 0 ? tone : side, ax, ay, front, ax, ay, -front, bx, by, -front, bx, by, front);
            }
        }

        private static int open(String[] rows, int x, int y, int nx, int ny) {
            return tone(rows, x + nx, y + ny) >= 0 ? -1 : tone(rows, x, y);
        }

        private void quad(int tone, double... p) {
            float[] q = new float[13];
            for (int i = 0; i < 12; i += 3) {
                q[i] = (float) (p[i] - width / 2.0);
                q[i + 1] = (float) (height / 2.0 - p[i + 1]);
                q[i + 2] = (float) p[i + 2];
            }
            q[12] = tone;
            quads.add(q);
        }


        /** pixel is the size of one pixel. Turned like Scene.box: by roll in its own plane, then pitch, then yaw. */
        void draw(Brush brush, double x, double y, double z, double pixel, double yaw, double pitch, double roll,
                int... palette) {
            if (pixel <= 0) {
                return;
            }
            double cy = Math.cos(yaw);
            double sy = Math.sin(yaw);
            double cp = Math.cos(pitch);
            double sp = Math.sin(pitch);
            double cr = Math.cos(roll) * pixel;
            double sr = Math.sin(roll) * pixel;
            for (float[] q : quads) {
                int argb = palette[(int) q[12]];
                if (argb >>> 24 < 3) {
                    continue;
                }
                for (int i = 0; i < 12; i += 3) {
                    double ax = q[i] * cr - q[i + 1] * sr;
                    double ay = q[i] * sr + q[i + 1] * cr;
                    double az = q[i + 2] * pixel;
                    double by = ay * cp - az * sp;
                    double bz = ay * sp + az * cp;
                    brush.point(brush.plain, x + ax * cy + bz * sy, y + by, z - ax * sy + bz * cy, spot, 0.5, argb);
                }
            }
        }
    }
}
