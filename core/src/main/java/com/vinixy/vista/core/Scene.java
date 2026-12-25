package com.vinixy.vista.core;

/**
 * Where an effect is drawn. The place on the floor is 0, 0, 0 with y pointing up; one unit is a block. Every effect is
 * a plain function of the seconds since it began, so nothing has to be stored or simulated.
 */
final class Scene {
    /** Things made of matter: they cover what is behind them and are lit by the world. */
    final Brush solid;
    /** Light: adds to what is behind it. Uses the soft sprites of the atlas. */
    final Brush glow;
    /** Half the width and the full height of whoever this is about. */
    final double width;
    final double height;
    /** Where the local player stands, seen from here. */
    final double[] viewer;
    /** The colour picked for effects. */
    final int color;
    private final int seed;

    Scene(Brush solid, Brush glow, double width, double height, double[] viewer, int color, long seed) {
        this.solid = solid;
        this.glow = glow;
        this.width = width;
        this.height = height;
        this.viewer = viewer;
        this.color = color;
        this.seed = (int) (seed % 100_003);
    }

    /** A number from 0 to 1 that stays the same for a whole run of the effect. */
    double rnd(int index, int salt) {
        return Noise.at(index * 7 + seed, 500 + salt);
    }

    double rnd(int index, int salt, double from, double to) {
        return from + (to - from) * rnd(index, salt);
    }

    // ---- timing: t is always the seconds since the start

    /** 0 before start, then rising to 1 within length seconds, quickly at first. */
    static double out(double t, double start, double length) {
        double p = Math.clamp((t - start) / length, 0, 1);
        return 1 - Math.pow(1 - p, 3);
    }

    /** Like out, but starts gently too. */
    static double ease(double t, double start, double length) {
        double p = Math.clamp((t - start) / length, 0, 1);
        return p * p * (3 - 2 * p);
    }

    /** Grows a little past 1 and settles, for things that pop up. */
    static double pop(double t, double start, double length) {
        double p = Math.clamp((t - start) / length, 0, 1);
        double q = p - 1;
        return p == 0 ? 0 : 1 + 2.7 * q * q * q + 1.7 * q * q;
    }

    /** Up within in seconds, held until end, gone out seconds later. */
    static double hold(double t, double start, double in, double end, double out) {
        return ease(t, start, in) * (1 - ease(t, end, out));
    }

    static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    // ---- matter

    void cube(double x, double y, double z, double size, int argb) {
        box(x, y, z, size, size, size, 0, 0, 0, argb, solid);
    }

    void cube(double x, double y, double z, double size, double yaw, double pitch, int argb) {
        box(x, y, z, size, size, size, yaw, pitch, 0, argb, solid);
    }

    /** A box around its middle, turned by roll, then pitch, then yaw. Use glow as the brush for one made of light. */
    void box(double x, double y, double z, double w, double h, double d, double yaw, double pitch, double roll, int argb,
             Brush brush) {
        if (argb >>> 24 < 3 || w <= 0 || h <= 0 || d <= 0) {
            return;
        }
        double cy = Math.cos(yaw);
        double sy = Math.sin(yaw);
        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);
        double cr = Math.cos(roll);
        double sr = Math.sin(roll);
        double[] p = new double[24];
        for (int i = 0; i < 8; i++) {
            double px = (i & 1) == 0 ? -w / 2 : w / 2;
            double py = (i & 2) == 0 ? -h / 2 : h / 2;
            double pz = (i & 4) == 0 ? -d / 2 : d / 2;
            double ax = px * cr - py * sr;
            double ay = px * sr + py * cr;
            double by = ay * cp - pz * sp;
            double bz = ay * sp + pz * cp;
            p[i * 3] = x + ax * cy + bz * sy;
            p[i * 3 + 1] = y + by;
            p[i * 3 + 2] = z - ax * sy + bz * cy;
        }
        for (int[] f : FACES) {
            for (int c = 0; c < 4; c++) {
                int i = f[c] * 3;
                brush.point(brush.plain, p[i], p[i + 1], p[i + 2], 0.5, 0.5, argb);
            }
        }
    }

    private static final int[][] FACES = {{0, 2, 3, 1}, {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 3, 7, 5}, {2, 6, 7, 3}, {0, 1, 5, 4}};

    /** A square beam between two points. */
    void bar(double x0, double y0, double z0, double x1, double y1, double z1, double thick, int argb, Brush brush) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        double flat = Math.hypot(dx, dz);
        double length = Math.hypot(flat, dy);
        box((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2, thick, thick, length, Math.atan2(dx, dz), -Math.atan2(dy, flat), 0,
                argb, brush);
    }

    /** Cubes thrown out of a point. They fall, bounce once, lie still and shrink away at the end of their life. */
    void burst(double t, int count, double x, double y, double z, double speed, double up, double size, double life,
               Brush brush, int... colors) {
        if (t < 0 || t > life) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double angle = i * 2.399963 + rnd(i, 1);
            double fast = speed * (0.35 + 0.65 * rnd(i, 2));
            double rise = up * (0.35 + 0.65 * rnd(i, 3));
            double s = size * (0.6 + 0.8 * rnd(i, 4));
            double floor = s / 2;
            double py = y + rise * t - 9 * t * t;
            double land = (rise + Math.sqrt(rise * rise + 36 * Math.max(0, y - floor))) / 18;
            double slide = Math.min(t, land + 0.12);
            if (t > land) {
                double hop = t - land;
                py = floor + Math.max(0, hop * 1.4 - 9 * hop * hop);
            }
            double left = Math.min(1, (life - t) / (life * 0.3));
            box(x + Math.cos(angle) * fast * slide, Math.max(floor, py), z + Math.sin(angle) * fast * slide, s * left, s * left,
                    s * left, angle + slide * 7, slide * 6 * (rnd(i, 5) - 0.5), 0, colors[i % colors.length], brush);
        }
    }

    /** A ring of cubes that runs outwards over the floor, each hopping up as it passes. */
    void wave(double t, int count, double from, double to, double size, double life, Brush brush, int... colors) {
        if (t < 0 || t > life) {
            return;
        }
        double p = out(t, 0, life);
        for (int i = 0; i < count; i++) {
            double angle = Math.TAU * (i + 0.6 * rnd(i, 6)) / count;
            double r = lerp(from, to, p) * (0.9 + 0.2 * rnd(i, 7));
            double s = size * (0.7 + 0.6 * rnd(i, 8)) * (1 - Math.pow(t / life, 3));
            box(Math.cos(angle) * r, s / 2 + Math.sin(Math.PI * t / life) * size * 1.4 * rnd(i, 9), Math.sin(angle) * r, s, s, s,
                    angle + t * 3, 0, 0, colors[i % colors.length], brush);
        }
    }

    /** Puffs that swell while they rise and spread. */
    void smoke(double t, int count, double x, double y, double z, double spread, double rise, double size, double life,
               int... colors) {
        if (t < 0 || t > life) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double own = Math.clamp(t / life * 1.25 - 0.25 * rnd(i, 10), 0, 1);
            double angle = i * 2.399963;
            double r = spread * Math.sqrt(rnd(i, 11)) * (0.4 + 0.6 * out(own, 0, 1));
            double s = size * (0.6 + 0.6 * rnd(i, 12)) * Math.sin(Math.PI * Math.pow(own, 0.55));
            box(x + Math.cos(angle) * r, y + rise * own * (0.5 + rnd(i, 13)), z + Math.sin(angle) * r, s, s, s, angle + own, own * 0.7,
                    0, colors[i % colors.length], solid);
        }
    }

    /** Flat blots on the floor. */
    void stain(double t, int count, double radius, double size, double life, int... colors) {
        for (int i = 0; i < count; i++) {
            double angle = i * 2.399963 + rnd(0, 14) * 6;
            double r = i == 0 ? 0 : radius * Math.sqrt(rnd(i, 15));
            double s = size * (0.6 + 0.6 * rnd(i, 16)) * hold(t, r * 0.08, 0.25, life - 0.5, 0.5);
            box(Math.cos(angle) * r, 0.012 + i * 0.002, Math.sin(angle) * r, s, 0.02, s * (0.7 + 0.5 * rnd(i, 17)), angle, 0, 0,
                    colors[i % colors.length], solid);
        }
    }

    /** Jagged lines growing outwards on the floor. */
    void cracks(double t, int count, double length, double thick, double life, int argb, Brush brush) {
        for (int i = 0; i < count; i++) {
            double angle = Math.TAU * (i + rnd(i, 18) * 0.5) / count;
            double x = 0;
            double z = 0;
            for (int part = 0; part < 4; part++) {
                double grown = out(t, part * 0.07, 0.1);
                double a = angle + (rnd(i * 5 + part, 19) - 0.5) * 1.3;
                double l = length / 4 * (0.7 + 0.6 * rnd(i * 5 + part, 20)) * grown;
                double nx = x + Math.cos(a) * l;
                double nz = z + Math.sin(a) * l;
                if (grown > 0) {
                    bar(x, 0.02, z, nx, 0.02, nz, thick * (1 - part * 0.2) * (1 - ease(t, life - 0.4, 0.4)), argb, brush);
                }
                x = nx;
                z = nz;
            }
        }
    }

    /** Lightning from the sky to the floor. It flickers into a new shape several times a second. */
    void bolt(double t, double x, double z, double tall, double thick, double life, int argb) {
        if (t < 0 || t > life) {
            return;
        }
        int shape = (int) (t * 18);
        double strength = 1 - t / life;
        double px = x;
        double pz = z;
        double py = 0;
        int parts = (int) Math.ceil(tall / 0.8);
        for (int i = 1; i <= parts; i++) {
            double nx = x + (rnd(i * 13 + shape * 97, 21) - 0.5) * 0.24 * i;
            double nz = z + (rnd(i * 13 + shape * 97, 22) - 0.5) * 0.24 * i;
            double ny = tall * i / parts;
            bar(px, py, pz, nx, ny, nz, thick, Colors.fade(Colors.mix(argb, Colors.WHITE, 0.7), strength), glow);
            bar(px, py, pz, nx, ny, nz, thick * 3, Colors.fade(argb, 0.35 * strength), glow);
            if (i > 2 && rnd(i + shape * 31, 23) > 0.6) {
                double a = rnd(i + shape * 31, 24) * Math.TAU;
                bar(nx, ny, nz, nx + Math.cos(a) * 0.8, ny - 0.5, nz + Math.sin(a) * 0.8, thick * 0.6, Colors.fade(argb, 0.7 * strength), glow);
            }
            px = nx;
            py = ny;
            pz = nz;
        }
    }

    // ---- light

    /** A soft flash that appears at once and fades. */
    void flash(double t, double x, double y, double z, double size, double life, int argb) {
        if (t >= 0 && t < life) {
            glow.billboard(Atlas.Sprite.GLOW, x, y, z, size * (0.7 + 0.5 * out(t, 0, life)), 0, Colors.fade(argb, Math.pow(1 - t / life, 1.5)));
        }
    }

    /** A thin circle of light growing on the floor. */
    void ring(double t, double y, double from, double to, double life, int argb) {
        if (t >= 0 && t < life) {
            glow.ground(Atlas.Sprite.RING, 0, y, 0, lerp(from, to, out(t, 0, life)) / 0.78, 0, Colors.fade(argb, 1 - t / life));
        }
    }

    void light(Region sprite, double x, double y, double z, double size, double turn, int argb) {
        glow.billboard(sprite, x, y, z, size, turn, argb);
    }
}
