package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Headgear.Place;

/** The pieces of Halation Plus. Their models are in art/blender/plus.py. */
final class Regalia {
    private static final double U = Voxels.UNIT;
    private static final int VIOLET = 0xFFA06BFF;
    private static final int GOLD = 0xFFFFC866;

    private Regalia() {
    }

    private static double smooth(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static void spark(Brush soft, double[] p, double size, int color, double much) {
        soft.billboard(Sprite.GLOW, p[0], p[1], p[2], size, 0, Colors.fade(color, Math.clamp(much, 0, 1)));
    }

    // ------------------------------------------------------------------------------------------------ eclipse

    /** A black sun behind the head. A crown of rays turns around it, and light breaks out at its rim now and then. */
    static Piece eclipse(Dye dye, Paper paper) {
        Sculpt sun = Sculpt.of("eclipse-sun", dye, paper);
        Sculpt rays = Sculpt.of("eclipse-rays", dye, paper);
        int light = dye.light(VIOLET);
        double rim = 9.6 * U;
        return (pose, on) -> {
            double t = pose.time;
            double breath = 0.5 + 0.5 * Math.sin(t * 1.3);
            // It stays upright behind the shoulders when the head looks up or down.
            double nod = Math.clamp(pose.nod, -1.2, 1.2);
            Place all = new Place(pose.swayX * 0.4, -0.27, 0).pitch(-nod * 0.75);
            Place place = new Place(0, -0.12 + 0.012 * Math.sin(t * 1.1) + pose.swayY * 0.2, 0.37 + pose.swayZ * 0.4)
                    .pitch(-0.1 + 0.02 * Math.sin(t * 0.8) - pose.swayZ * 0.5).roll(pose.swayX * 0.7).size(1.22);
            Voxels.Bend at = p -> {
                place.at(p);
                all.at(p);
            };
            Place back = new Place(0, 0, 0.012).roll(-t * 0.11);
            sun.draw(on.solid(), p -> {
                back.at(p);
                at.at(p);
            });
            sun.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                    0.6 + 0.25 * breath + 0.15 * Math.sin(Math.atan2(y + 0.36, x) * 3 - t * 2)));
            sun.gleam(on.shine(), (argb, x, y, z) -> Headgear.sun(0.5 + x * 0.9 - (y + 0.36) * 0.5, t, 4.6));
            Place turning = new Place(0, 0, 0).roll(t * 0.2);
            rays.draw(on.solid(), p -> {
                // The tips of the rays bend a little, like flames in slow motion.
                double r = Math.hypot(p[0], p[1]);
                double out = Math.max(0, r - 11.5 * U) / (7 * U);
                double a = Math.atan2(p[1], p[0]);
                p[2] += out * out * 0.03 * Math.sin(a * 4 + t * 1.7);
                double longer = 1 + 0.035 * out * Math.sin(a * 8 - t * 2.1);
                p[0] *= longer;
                p[1] *= longer;
                turning.at(p);
                at.at(p);
            });
            rays.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                    0.4 + 0.6 * Math.pow(0.5 + 0.5 * Math.sin(Math.hypot(x, y + 0.36) * 16 - t * 3.2), 2)));
            rays.gleam(on.shine(), (argb, x, y, z) -> Headgear.sun(0.5 + x * 0.75 - (y + 0.36) * 0.45, t, 4.6));
            double[] c = {0, 0, 0.03};
            at.at(c);
            spark(on.soft(), c, 1, light, 0.24 + 0.1 * breath);
            // The corona flickers around the rim.
            for (int i = 0; i < 12; i++) {
                double a = Math.TAU * i / 12 + t * 0.15;
                double[] p = {Math.cos(a) * rim, Math.sin(a) * rim, 0.01};
                at.at(p);
                spark(on.soft(), p, 0.2 + 0.05 * Math.sin(t * 2.3 + i * 1.9), light, 0.2 + 0.1 * Math.sin(t * 3.1 + i * 2.7));
            }
            // Like the last moment of a real eclipse: one bright point on the ring.
            double burst = Math.pow(Headgear.flick(t, 7, 2.4, 0), 2);
            double a = -2.2 + (int) (t / 7) * 2.4;
            double[] p = {Math.cos(a) * rim, Math.sin(a) * rim, -0.03};
            at.at(p);
            spark(on.soft(), p, 0.34 * burst, light, burst);
            on.soft().billboard(Sprite.SPARK, p[0], p[1], p[2], 0.42 * burst, t * 0.2, Colors.fade(Colors.WHITE, burst));
            for (int i = 0; i < 9; i++) {
                double life = (t * 0.24 + i * 0.382) % 1;
                double b = i * 2.4 + t * 0.2;
                double r = rim + 0.32 * life;
                double[] q = {Math.cos(b) * r, Math.sin(b) * r, 0.02 + 0.1 * life};
                at.at(q);
                double much = Math.sin(Math.PI * life);
                on.soft().billboard(Sprite.SPARK, q[0], q[1], q[2], 0.055 * much, i, Colors.fade(i % 2 == 0 ? GOLD : light, much));
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ oni

    /** Its eyes burn, and embers rise from them. When it runs they trail behind. */
    static Piece oni(Dye dye, Paper paper) {
        Sculpt mask = Sculpt.of("oni", dye, paper);
        Sculpt cord = Sculpt.of("oni-cord", dye, paper);
        int light = dye.light(VIOLET);
        return (pose, on) -> {
            double t = pose.time;
            cord.draw(on.solid(), p -> {
                p[0] *= 1.03;
                p[2] *= 1.03;
            });
            // In front of the outer layer of the skin, which ends at nine cubes.
            mask.draw(on.solid(), p -> {
                p[0] *= 1.04;
                p[2] = p[2] * 1.03 - 0.6 * U;
            });
            double flare = 0.75 + 0.15 * Math.sin(t * 5.1) + 0.1 * Math.sin(t * 8.7 + 1);
            mask.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, y < -0.37 ? 0.5 + 0.5 * Math.sin(t * 1.8) : flare));
            mask.gleam(on.shine(), (argb, x, y, z) -> Colors.fade(Headgear.sun(0.45 + x * 0.8 + (y + 0.4) * 0.5, t, 5.4), 0.8));
            double run = pose.speed;
            for (int side = -1; side <= 1; side += 2) {
                double[] eye = {side * 4.1 * U, -9.2 * U, -12.6 * U};
                spark(on.soft(), eye, 0.11, light, 0.42 * flare);
                for (int i = 0; i < 9; i++) {
                    double life = (t * 0.75 + i * 0.382 + side * 0.17) % 1;
                    double much = Math.min(1, life * 6) * (1 - life) * (1 - life);
                    double wave = Math.sin(life * 7 - t * 3 + i);
                    double[] p = {side * (5.7 + 4.2 * life + 0.5 * wave) * U - pose.swayX * life,
                        (-9.9 - (6 - 3 * run) * life + 0.4 * wave) * U - pose.swayY * life,
                        (-12 + (3 + 13 * run) * life) * U + pose.swayZ * life * 2};
                    spark(on.soft(), p, 0.075 * (0.35 + much), light, 0.75 * much);
                    spark(on.soft(), p, 0.024 * (0.3 + much), Colors.WHITE, much);
                }
            }
            // A slow breath of smoke between the teeth.
            double breath = t % 5.2;
            for (int i = 0; i < 8; i++) {
                double life = (breath - i * 0.07) / 1.7;
                if (life > 0 && life < 1) {
                    double a = i * 2.4;
                    double[] p = {(Math.sin(a) * (1.6 + 2.5 * life)) * U, (-3 - 2.5 * life * life + Math.cos(a) * life) * U,
                        (-13 - 6 * life) * U + pose.swayZ * life};
                    spark(on.soft(), p, 0.05 + 0.08 * life, light, 0.2 * Math.sin(Math.PI * life));
                }
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ blades

    /** Twelve blades that fly behind the back in the shape of wings. Nothing holds them but the light in the middle. */
    static Piece blades(Dye dye, Paper paper) {
        return new Blades(dye, paper);
    }

    private static final class Blades implements Piece {
        private static final int COUNT = 6;
        /** Where they point, from straight up to down, at rest and in the air, in degrees. */
        private static final double[] REST = {31, 50, 68, 86, 106, 130};
        private static final double[] FLY = {38, 54, 70, 86, 104, 126};
        private static final double[] SIZE = {1.02, 1.14, 1.1, 0.94, 0.72, 0.5};
        private static final double[] GAP = {0.34, 0.32, 0.3, 0.29, 0.28, 0.27};
        private final Sculpt blade;
        private final Sculpt core;
        private final int light;

        Blades(Dye dye, Paper paper) {
            blade = Sculpt.of("plus-blade", dye, paper);
            core = Sculpt.of("plus-core", dye, paper);
            light = dye.light(VIOLET);
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            double t = pose.time;
            double pulse = Math.pow(0.5 + 0.5 * Math.sin(t * 1.8), 3);
            Place hub = new Place(0, 0.24, 0.26 + 0.01 * Math.sin(t * 1.4)).roll(-t * 0.35).size(0.62 + 0.02 * pulse);
            core.draw(on.solid(), hub);
            core.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.65 + 0.35 * pulse));
            core.gleam(on.shine(), (argb, x, y, z) -> Headgear.sun(0.5 + x * 2 + (y - 0.24) * 1.5, t, 3.8));
            double[] c = {0, 0.24, 0.33};
            spark(on.soft(), c, 0.34 + 0.08 * pulse, light, 0.4 + 0.25 * pulse);
            for (int i = 0; i < COUNT; i++) {
                blade(pose, on, i, -1);
                blade(pose, on, i, 1);
            }
        }

        private void blade(Motion.Pose pose, Layers on, int i, int side) {
            double t = pose.time;
            double open = Math.clamp(pose.open[Math.min(3, i * 4 / COUNT)], -0.1, 1.2);
            double run = pose.speed * (1 - 0.7 * Math.clamp(open, 0, 1));
            double wave = Math.sin(t * 1.5 - i * 0.75);
            double beat = 9 * Math.sin(pose.beat - i * 0.4) * Math.clamp(open, 0, 1) * (1 - 0.6 * pose.fall);
            double degrees = REST[i] + (FLY[i] - REST[i]) * open + 2.4 * wave + 14 * pose.crouch * (1 - i / 7.0)
                    + run * (16 - 3 * i) + beat - 14 * pose.fall;
            double angle = Math.toRadians(degrees) + pose.swayX * 0.35 * side;
            // Every few seconds they turn once around themselves, one after the other.
            double since = (t - i * 0.13) % 9;
            double spin = Math.TAU * smooth(0, 1.1, since < 0 ? since + 9 : since) + 0.13 * Math.sin(t * 1.1 + i * 1.3) + 0.3;
            double gap = GAP[i] + 0.028 * Math.sin(t * 1.9 - i * 0.9) + 0.05 * Math.clamp(open, 0, 1.2) + 0.05 * Headgear.flick(t
                    - i * 0.13 + 9, 9, 1.1, 0);
            double size = SIZE[i];
            double sweep = Math.toRadians(20 + 34 * run + 8 * pose.crouch - 6 * open) + 0.03 * wave;
            double ca = Math.cos(angle);
            double sa = Math.sin(angle);
            double cs = Math.cos(sweep);
            double ss = Math.sin(sweep);
            double cr = Math.cos(spin);
            double sr = Math.sin(spin);
            double depth = 0.27 + 0.014 * (i % 2) + 0.012 * i;
            double lift = 0.24 - 0.05 * pose.swayY;
            Voxels.Bend at = p -> {
                double x = (p[0] * cr - p[2] * sr) * size;
                double z = (p[0] * sr + p[2] * cr) * size;
                double y = p[1] * size + gap;
                double out = y * sa + x * ca;
                p[0] = side * out * cs - side * z * ss;
                p[1] = lift - y * ca + x * sa;
                p[2] = depth + Math.abs(out) * ss + z * cs;
            };
            // The outer edge looks up on the upper blades. Both sides are mirror images.
            blade.mirrored(side < 0).draw(on.solid(), p -> {
                p[0] = -p[0];
                p[2] = -p[2];
                at.at(p);
            });
            blade.glow(on.shine(), (argb, x, y, z) -> {
                double far = Math.hypot(x, y - 0.24);
                double flow = Math.max(0, Math.sin(far * 6.5 - t * 4.2 + i * 0.5));
                return Colors.fade(Colors.WHITE, 0.45 + 0.55 * flow * flow);
            });
            double[] root = {0, -0.02, 0};
            at.at(root);
            spark(on.soft(), root, 0.12, light, 0.35 + 0.15 * wave);
            double[] tip = {-0.12, 39.5 * U, 0};
            at.at(tip);
            double wink = Math.pow(Headgear.flick(t, 5.2, 0.7, i * 0.21 + (side > 0 ? 0.4 : 0)), 2);
            on.soft().billboard(Sprite.SPARK, tip[0], tip[1], tip[2], 0.26 * wink, 0.4, Colors.fade(Colors.WHITE, wink));
            double fast = Math.max(pose.speed, pose.air);
            for (int k = 0; k < 2; k++) {
                double life = (t * 0.7 + i * 0.29 + k * 0.5 + (side > 0 ? 0.25 : 0)) % 1;
                double[] p = {tip[0], tip[1] + life * (0.16 - 0.3 * pose.swayY), tip[2] + life * (0.05 + 0.25 * fast)};
                double much = Math.sin(Math.PI * life) * (0.35 + 0.65 * fast);
                spark(on.soft(), p, 0.05 * much, light, much);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ koi

    /** One light and one dark koi that swim around the player and never catch each other. */
    static Piece koi(Dye dye, Paper paper) {
        Sculpt[] fish = {Sculpt.of("koi-light", dye, paper), Sculpt.of("koi-dark", dye, paper)};
        int light = dye.light(VIOLET);
        Swim swim = new Swim();
        return (pose, on) -> {
            for (int i = 0; i < 2; i++) {
                swim.set(pose, i);
                double t = pose.time;
                double stroke = t * 5.2 + pose.run * 5 + i * 2;
                fish[i].draw(on.solid(), p -> {
                    // Fins that stand out to the sides beat slowly.
                    double wide = Math.max(0, Math.abs(p[0]) - 2.2 * U);
                    p[2] += wide * 0.55 * Math.sin(stroke * 0.5 + p[1] * 8);
                    swim.at(p);
                });
                fish[i].glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.55 + 0.3 * Math.sin(y * 9 + x * 5 - t * 2.4)));
                fish[i].gleam(on.shine(), (argb, x, y, z) -> Colors.fade(Headgear.sun(0.5 + x * 0.6 - y * 0.3, t, 3.7), 0.6));
                int own = i == 0 ? dye.light(GOLD) : light;
                double[] middle = {0, 11 * U, 0};
                swim.at(middle);
                spark(on.soft(), middle, 0.3, own, 0.17);
                // Behind the tail the water still shines for a moment.
                for (int k = 0; k < 14; k++) {
                    double far = (k + (t * 3 + i * 0.5) % 1) / 14;
                    double drift = 0.03 * Math.sin(k * 2.4 + t * 1.3);
                    double[] p = {drift, (25 + 44 * far) * U, 0.03 * Math.cos(k * 1.7 + t)};
                    swim.at(p);
                    double much = (1 - far) * smooth(0, 0.12, far);
                    spark(on.soft(), p, 0.055 * (0.4 + 0.6 * much), own, 0.55 * much);
                    if (k % 3 == 0) {
                        on.soft().billboard(Sprite.SPARK, p[0], p[1], p[2], 0.05 * much, k, Colors.fade(Colors.WHITE, much));
                    }
                }
            }
        };
    }

    /** The way of a fish: a tilted circle around the player. The body follows it like a train its rails. */
    private static final class Swim {
        private static final int JOINTS = 40;
        /** The part of the way that the joints cover, in blocks. */
        private static final double LONG = 1.8;
        private static final double SIZE = 0.8;
        private final double[][] point = new double[JOINTS][3];
        private final double[][] side = new double[JOINTS][3];
        private final double[][] down = new double[JOINTS][3];

        void set(Motion.Pose pose, int which) {
            double t = pose.time;
            double turn = -(t * 0.62 + pose.run * 0.35) + which * Math.PI;
            double radius = 0.9 + 0.05 * Math.sin(t * 0.7 + which * 2);
            double stroke = t * 5.2 + pose.run * 5 + which * 2;
            for (int i = 0; i < JOINTS; i++) {
                double far = LONG * i / (JOINTS - 1);
                double a = turn + far / radius;
                double k = Math.min(1, far / (30 * U * SIZE));
                // The head stays calm and the tail swings.
                double wag = 0.055 * (0.12 + k * k) * Math.sin(stroke - far * 9);
                double r = radius + wag;
                double late = 0.4 + 0.6 * k;
                double[] p = point[i];
                p[0] = Math.cos(a) * r + pose.swayX * 0.7 * late;
                // High behind the head and low in front, so they never swim past the eyes.
                p[1] = 0.26 - 0.4 * Math.sin(a + 0.25 * Math.sin(t * 0.3)) + 0.03 * Math.sin(t * 1.3 - far * 3)
                        + pose.swayY * 0.5 * late;
                p[2] = Math.sin(a) * r + 0.03 + pose.swayZ * 0.8 * late;
            }
            for (int i = 0; i < JOINTS; i++) {
                double[] a = point[Math.max(0, i - 1)];
                double[] b = point[Math.min(JOINTS - 1, i + 1)];
                double x = b[0] - a[0];
                double y = b[1] - a[1];
                double z = b[2] - a[2];
                double l = Math.sqrt(x * x + y * y + z * z);
                x /= l;
                y /= l;
                z /= l;
                // Its belly looks down as far as the way allows, and it leans into the curve.
                double[] r = side[i];
                double flat = Math.hypot(x, z);
                r[0] = -z / flat;
                r[1] = 0;
                r[2] = x / flat;
                double[] d = down[i];
                d[0] = r[1] * z - r[2] * y;
                d[1] = r[2] * x - r[0] * z;
                d[2] = r[0] * y - r[1] * x;
                double c = Math.cos(0.3);
                double s = Math.sin(0.3);
                for (int k = 0; k < 3; k++) {
                    double q = r[k];
                    r[k] = q * c + d[k] * s;
                    d[k] = d[k] * c - q * s;
                }
            }
        }

        void at(double[] p) {
            double at = Math.clamp(p[1] * SIZE / LONG, 0, 1) * (JOINTS - 1);
            int i = Math.min(JOINTS - 2, (int) at);
            double f = at - i;
            double x = p[0] * SIZE;
            double z = p[2] * SIZE;
            for (int k = 0; k < 3; k++) {
                p[k] = point[i][k] + (point[i + 1][k] - point[i][k]) * f + (side[i][k] + (side[i + 1][k] - side[i][k]) * f) * x
                        + (down[i][k] + (down[i + 1][k] - down[i][k]) * f) * z;
            }
        }
    }
}
