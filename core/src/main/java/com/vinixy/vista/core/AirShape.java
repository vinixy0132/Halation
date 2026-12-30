package com.vinixy.vista.core;

/**
 * A leaf or a petal as a thin sheet that is folded along its middle and bent along its length. The two halves take the
 * light on their own, which is what shows that it turns over.
 */
final class AirShape {
    /** Colours a ramp needs, from dark to light. */
    static final int TONES = 7;

    private AirShape() {
    }

    /** Which way something lies: the direction to its right, to its tip and out of its upper side, three numbers each. */
    static final class Pose {
        final double[] m = new double[9];

        /** Turned around the vertical axis, then its tip lifted, then rolled around its own length. Flat with pitch 0. */
        Pose turn(double yaw, double pitch, double roll) {
            double cy = Math.cos(yaw);
            double sy = Math.sin(yaw);
            double cp = Math.cos(pitch);
            double sp = Math.sin(pitch);
            double cr = Math.cos(roll);
            double sr = Math.sin(roll);
            set(-sy * cr - cy * sp * sr, cp * sr, cy * cr - sy * sp * sr, cy * cp, sp, sy * cp);
            return this;
        }

        /** Lies on another pose, pointing away from the middle at an angle and lifted like the side of a cup. */
        Pose on(Pose p, double angle, double lift) {
            double c = Math.cos(angle);
            double n = Math.sin(angle);
            double cl = Math.cos(lift);
            double sl = Math.sin(lift);
            double[] a = p.m;
            set(a[0] * c - a[3] * n, a[1] * c - a[4] * n, a[2] * c - a[5] * n,
                    (a[0] * n + a[3] * c) * cl + a[6] * sl, (a[1] * n + a[4] * c) * cl + a[7] * sl,
                    (a[2] * n + a[5] * c) * cl + a[8] * sl);
            return this;
        }

        private void set(double rx, double ry, double rz, double tx, double ty, double tz) {
            m[0] = rx;
            m[1] = ry;
            m[2] = rz;
            m[3] = tx;
            m[4] = ty;
            m[5] = tz;
            m[6] = ry * tz - rz * ty;
            m[7] = rz * tx - rx * tz;
            m[8] = rx * ty - ry * tx;
        }
    }

    /** Where the viewer looks and which way is right and up for them, read from what their brush does with a sprite. */
    static final class View {
        final double[] right = new double[3];
        final double[] up = new double[3];
        final double[] ahead = new double[3];
        private int corner;

        View(Brush brush) {
            double[][] p = new double[4][];
            brush.through((x, y, z, u, v, argb) -> p[corner++ & 3] = new double[] {x, y, z})
                    .billboard(Atlas.Sprite.SOLID, 0, 0, 0, 1, 0, Colors.WHITE);
            for (int k = 0; k < 3; k++) {
                right[k] = (p[1][k] - p[0][k]) / 2;
                up[k] = (p[3][k] - p[0][k]) / 2;
            }
            ahead[0] = up[1] * right[2] - up[2] * right[1];
            ahead[1] = up[2] * right[0] - up[0] * right[2];
            ahead[2] = up[0] * right[1] - up[1] * right[0];
        }
    }

    /** How light falls on the two halves of one sheet. One of these serves all sheets of a frame in turn. */
    static final class Shades {
        private final double[] shift = new double[2];
        private final boolean[] under = new boolean[2];
        private int[] ramp;

        /** Light falls from above. The lower side lets some of it through and is paler. */
        Shades light(int[] ramp, Pose pose, double fold, View view) {
            this.ramp = ramp;
            double[] m = pose.m;
            for (int zone = 0; zone < 2; zone++) {
                double lean = (1 - 2 * zone) * fold;
                double nx = m[6] + m[0] * lean;
                double ny = m[7] + m[1] * lean;
                double nz = m[8] + m[2] * lean;
                under[zone] = nx * view.ahead[0] + ny * view.ahead[1] + nz * view.ahead[2] > 0;
                shift[zone] = (under[zone] ? -1.5 : 1.5) * ny / Math.sqrt(1 + lean * lean) - 0.1;
            }
            return this;
        }

        int color(int zone, int tone) {
            double at = Math.clamp(tone + shift[zone], 0, TONES - 1);
            int low = Math.min(TONES - 2, (int) at);
            int argb = Colors.mix(ramp[low], ramp[low + 1], at - low);
            return under[zone] ? Colors.mix(argb, ramp[TONES - 1], 0.16) : argb;
        }
    }

    /**
     * rows is how many straight parts the bend has; a single one is enough for whatever is small or far away. size is half
     * the length, wide the half width compared to it. The tones are those at the tip and at the stem.
     */
    static void sheet(Brush brush, Region sprite, double x, double y, double z, double size, double wide, int rows, Pose pose,
            double fold, double curl, int tip, int stem, Shades shades) {
        double[] m = pose.m;
        for (int side = -1; side <= 1; side += 2) {
            int zone = side < 0 ? 0 : 1;
            int high = shades.color(zone, tip);
            int low = shades.color(zone, stem);
            double out = side * wide * size;
            for (int j = 0; j < rows; j++) {
                double a = (double) j / rows;
                double b = (j + 1.0) / rows;
                int ca = Colors.mix(high, low, a);
                int cb = Colors.mix(high, low, b);
                double ha = curl * Math.pow(1 - 2 * a, 2) * size;
                double hb = curl * Math.pow(1 - 2 * b, 2) * size;
                double up = fold * wide * size;
                corner(brush, sprite, m, x, y, z, 0, (1 - 2 * a) * size, ha, 0.5, a, ca);
                corner(brush, sprite, m, x, y, z, 0, (1 - 2 * b) * size, hb, 0.5, b, cb);
                corner(brush, sprite, m, x, y, z, out, (1 - 2 * b) * size, hb + up, 0.5 + 0.5 * side, b, cb);
                corner(brush, sprite, m, x, y, z, out, (1 - 2 * a) * size, ha + up, 0.5 + 0.5 * side, a, ca);
            }
        }
    }

    /** A whole sprite that lies flat in a pose. */
    static void card(Brush brush, Region sprite, double x, double y, double z, double size, Pose pose, int argb) {
        corner(brush, sprite, pose.m, x, y, z, -size, size, 0, 0, 0, argb);
        corner(brush, sprite, pose.m, x, y, z, -size, -size, 0, 0, 1, argb);
        corner(brush, sprite, pose.m, x, y, z, size, -size, 0, 1, 1, argb);
        corner(brush, sprite, pose.m, x, y, z, size, size, 0, 1, 0, argb);
    }

    private static void corner(Brush brush, Region sprite, double[] m, double x, double y, double z, double u, double v, double h,
            double s, double t, int argb) {
        brush.point(sprite, x + m[0] * u + m[3] * v + m[6] * h, y + m[1] * u + m[4] * v + m[7] * h,
                z + m[2] * u + m[5] * v + m[8] * h, s, t, argb);
    }
}
