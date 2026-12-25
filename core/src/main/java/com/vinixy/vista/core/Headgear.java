package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;

/**
 * Things worn on the head. Sizes in the shapes are cubes of 1/32 block: the head reaches from -8 to 8 to the sides and
 * from -16 to 0 in height, and the outer layer of many skins ends one cube further out.
 */
final class Headgear {
    private static final double U = Voxels.UNIT;
    /** Keeps hats just off the outer layer of the skin. */
    private static final double LOOSE = 1.025;
    private static final int WARM = 0xFFFFE9B0;

    private Headgear() {
    }

    static Piece make(Visuals.HeadCosmetic kind, Dye dye, Paper paper) {
        return switch (kind) {
            case HALO -> halo(dye);
            case CROWN -> crown(dye);
            case BRIM_HAT -> strawHat(dye, paper);
            case WITCH_HAT -> witchHat(dye);
            case HORNS -> horns(dye);
            case FOX_EARS -> foxEars(dye);
            case SHARD_CROWN -> shardCrown(dye);
            case FLOWER_CROWN -> flowerCrown(dye);
            case BUNNY_EARS -> bunnyEars(dye);
            case SANTA_HAT -> santaHat(dye);
            case HEADPHONES -> headphones(dye);
            case KITSUNE_MASK -> foxMask(dye, paper);
            case NONE -> (pose, on) -> {
            };
        };
    }

    /** A place and direction for something small. The turns added last are the first to happen to a point. */
    static final class Place implements Voxels.Bend {
        private final double[] m = {1, 0, 0, 0, 1, 0, 0, 0, 1};
        private final double x;
        private final double y;
        private final double z;

        Place(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        /** Around the vertical axis: a quarter turn brings the front (-z) to the left (+x). */
        Place yaw(double angle) {
            return turn(2, 0, -angle);
        }

        /** Nods: positive angles lean the top to the front. */
        Place pitch(double angle) {
            return turn(1, 2, angle);
        }

        /** Positive angles lean the top to the left (+x). */
        Place roll(double angle) {
            return turn(0, 1, angle);
        }

        private Place turn(int a, int b, double angle) {
            double c = Math.cos(angle);
            double s = Math.sin(angle);
            for (int row = 0; row < 9; row += 3) {
                double p = m[row + a];
                double q = m[row + b];
                m[row + a] = p * c + q * s;
                m[row + b] = q * c - p * s;
            }
            return this;
        }

        Place size(double sx, double sy, double sz) {
            for (int row = 0; row < 9; row += 3) {
                m[row] *= sx;
                m[row + 1] *= sy;
                m[row + 2] *= sz;
            }
            return this;
        }

        Place size(double all) {
            return size(all, all, all);
        }

        @Override
        public void at(double[] p) {
            double a = p[0];
            double b = p[1];
            double c = p[2];
            p[0] = x + m[0] * a + m[1] * b + m[2] * c;
            p[1] = y + m[3] * a + m[4] * b + m[5] * c;
            p[2] = z + m[6] * a + m[7] * b + m[8] * c;
        }
    }

    /** A curve that straight models are wrapped around, like an ear around its bone. */
    static final class Spine {
        final double[][] joint;
        private final double[][] side;
        private final double[][] front;

        Spine(int joints) {
            joint = new double[joints][3];
            side = new double[joints][3];
            front = new double[joints][3];
        }

        /** Call after moving the joints. */
        Spine aim() {
            double[] s = {1, 0, 0};
            for (int i = 0; i < joint.length; i++) {
                double[] a = joint[Math.max(0, i - 1)];
                double[] b = joint[Math.min(joint.length - 1, i + 1)];
                double[] t = {b[0] - a[0], b[1] - a[1], b[2] - a[2]};
                unit(t);
                // The sideways direction is handed on from joint to joint, so the model never twists.
                double along = s[0] * t[0] + s[1] * t[1] + s[2] * t[2];
                for (int k = 0; k < 3; k++) {
                    s[k] -= t[k] * along;
                }
                unit(s);
                System.arraycopy(s, 0, side[i], 0, 3);
                front[i][0] = t[1] * s[2] - t[2] * s[1];
                front[i][1] = t[2] * s[0] - t[0] * s[2];
                front[i][2] = t[0] * s[1] - t[1] * s[0];
            }
            return this;
        }

        /** The point at a part of the length (0 to 1, further is fine) and beside the curve. */
        void put(double t, double right, double back, double[] out) {
            double at = t * (joint.length - 1);
            int i = Math.clamp((int) Math.floor(at), 0, joint.length - 2);
            double f = at - i;
            double g = Math.clamp(f, 0, 1);
            for (int k = 0; k < 3; k++) {
                out[k] = joint[i][k] + (joint[i + 1][k] - joint[i][k]) * f
                        + (side[i][k] + (side[i + 1][k] - side[i][k]) * g) * right
                        + (front[i][k] + (front[i + 1][k] - front[i][k]) * g) * back;
            }
        }

        /** Wraps a model that stands upright on y = from, both in blocks, and is as high as given. */
        Voxels.Bend wrap(double from, double high) {
            return p -> put((from - p[1]) / high, p[0], p[2], p);
        }

        private static void unit(double[] v) {
            double length = Math.max(1e-9, Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]));
            for (int k = 0; k < 3; k++) {
                v[k] /= length;
            }
        }
    }

    /** How far soft things have moved from where they rest, at a part of their length. */
    private static double lean(Motion.Pose pose, double t, int axis) {
        double[][] f = pose.flop;
        double at = Math.clamp(t, 0, 1) * (f.length - 1);
        int i = Math.min((int) at, f.length - 2);
        double value = settled(f, i, axis) + (settled(f, i + 1, axis) - settled(f, i, axis)) * (at - i);
        return value - (axis == 1 ? -0.5 - 0.62 * at / (f.length - 1) : axis == 2 ? 0.02 : 0);
    }

    /** Evens out the small zigzag a chain has when it stands on end. */
    private static double settled(double[][] f, int i, int k) {
        double[] a = f[Math.max(0, i - 2)];
        double[] b = f[Math.max(0, i - 1)];
        double[] c = f[Math.min(f.length - 1, i + 1)];
        double[] d = f[Math.min(f.length - 1, i + 2)];
        if (i == 0) {
            return f[0][k];
        }
        if (i == f.length - 1) {
            return f[i][k] / 2 + b[k] - a[k] / 2;
        }
        return (a[k] + 4 * b[k] + 6 * f[i][k] + 4 * c[k] + d[k]) / 16;
    }

    /** Distance from the middle for shapes between a circle (n = 2) and a square (large n). */
    private static double round(double x, double z, double n) {
        return Math.pow(Math.pow(Math.abs(x), n) + Math.pow(Math.abs(z), n), 1 / n);
    }

    /** A short bump from 0 to 1 and back that comes again every few seconds. */
    static double flick(double time, double every, double length, double offset) {
        double t = (time + offset) % every;
        return t < length ? Math.sin(Math.PI * t / length) : 0;
    }

    /** A band of light that wanders over polished things. */
    private static int polish(int argb, double place, double time, double every) {
        double t = (time / every % 1) * 2.4 - 0.7;
        double d = Math.abs(place - t);
        return d < 0.05 ? Colors.mix(argb, WARM, d < 0.025 ? 0.7 : 0.3) : argb;
    }

    private static double grain(double x, double y, double z, int salt) {
        return Noise.at((int) Math.floor(x) * 73 + (int) Math.floor(y) * 179 + (int) Math.floor(z) * 283, salt);
    }

    // ------------------------------------------------------------------------------------------------ halo

    private static Piece halo(Dye dye) {
        int[] gold = dye.main(0xE6A32A, 8);
        int[] gem = Pix.ramp(0x35C9DE, 6);
        int light = dye.light(0xFFFFD98A);
        double fine = 0.68;
        double radius = 0.283;
        // One of six pieces, laid out straight: x along the ring, z away from its middle.
        Voxels arc = Voxels.of(-7, -1, -4, 8, 1, 9, (x, y, z) -> {
            double a = Math.abs(x - 0.5);
            boolean band = Math.abs(z) < 2 && a < 6 - Math.max(0, Math.abs(z) - 1);
            boolean leaf = z > 2 && a < 2.7 - Math.abs(z - 3.2) * 0.5;
            boolean spike = z > 2 && a > 3.9 && a < 5 && z < 4.2;
            boolean bead = z < -2 && z > -3 && (a < 1 || a > 2.9 && a < 4);
            if (!band && !leaf && !spike && !bead) {
                return 0;
            }
            double tone = 0.5 - 0.09 * y;
            if (band) {
                boolean edge = Math.abs(z) > 1 || a > 5;
                tone += edge ? z > 0 ? 0.22 : 0.06 : a < 1 ? 0.4 : (int) a % 2 == 0 ? -0.36 : -0.2;
            } else {
                tone += leaf ? a < 0.6 ? 0.3 : a > 1.7 - Math.abs(z - 3.2) * 0.5 ? -0.12 : 0.04 : 0.12;
            }
            return Voxels.grain(gold, tone, x, y, z, 0.05);
        });
        Voxels stone = Voxels.of(-2, -2, -2, 2, 2, 2, (x, y, z) -> Math.abs(x) + Math.abs(y) + Math.abs(z) > 3.1 ? 0
                : Pix.tone(gem, 0.55 - 0.16 * y - 0.12 * x + 0.1 * z));
        Voxels ray = Voxels.of(-2, -2, 0, 2, 2, 11, (x, y, z) -> Math.max(Math.abs(x), Math.abs(y)) > 1.7 - z * 0.13
                ? 0 : Pix.tone(gold, 0.42 + z * 0.045 - (y > 0 ? 0.14 : 0) + (z < 1 ? 0.3 : 0)));
        return (pose, on) -> {
            double t = pose.time;
            double high = -0.785 + 0.012 * Math.sin(t * 1.5) + pose.swayY * 0.22;
            // It leans to the front, so its face can be seen both from the front and from behind.
            Place ring = new Place(pose.swayX * 0.35, high, 0.05 + pose.swayZ * 0.35)
                    .pitch(0.56 + 0.03 * Math.sin(t * 0.9) - pose.swayZ * 0.8)
                    .roll(0.03 * Math.cos(t * 0.7) + pose.swayX * 0.6);
            for (int i = 0; i < 6; i++) {
                double turn = t * 0.42 + Math.TAU * i / 6;
                double lift = 0.008 * Math.sin(t * 2.1 + i * Math.TAU / 3);
                int part = i;
                arc.draw(on.solid(), p -> {
                    double a = turn + (p[0] - U / 2) * fine / radius;
                    double r = radius + p[2] * fine;
                    p[0] = Math.sin(a) * r;
                    p[1] = p[1] * fine + lift;
                    p[2] = -Math.cos(a) * r;
                    ring.at(p);
                }, (argb, x, y, z) -> polish(argb, (part + 0.5 + x / 14 / U) / 6 + y * 0.6, t, 3.4));
                double between = turn + Math.PI / 6;
                Place spot = new Place(Math.sin(between) * radius, lift * -1.5, -Math.cos(between) * radius)
                        .yaw(between).size(fine);
                double glint = Math.pow(Math.max(0, Math.sin(t * 2.2 - i * Math.TAU / 6)), 6);
                stone.draw(on.solid(), p -> {
                    spot.at(p);
                    ring.at(p);
                }, (argb, x, y, z) -> Colors.mix(argb, Colors.WHITE, glint * 0.5));
                Place out = new Place(Math.sin(between) * (radius + 0.04), lift * -1.5, -Math.cos(between) * (radius + 0.04))
                        .yaw(between + Math.PI).size(fine * 0.9);
                ray.draw(on.solid(), p -> {
                    out.at(p);
                    ring.at(p);
                });
                double[] at = {0, 0, 0};
                spot.at(at);
                ring.at(at);
                on.soft().billboard(Sprite.GLOW, at[0], at[1], at[2], 0.09, 0, Colors.fade(light, 0.28 + 0.3 * glint));
                on.soft().billboard(Sprite.SPARK, at[0], at[1], at[2], 0.13 * glint, 0, Colors.fade(Colors.WHITE, 0.8));
            }
            // A thin ring of light dashes turns the other way inside the gold.
            for (int i = 0; i < 24; i++) {
                double a = -t * 0.6 + Math.TAU * i / 24;
                double wide = i % 3 == 0 ? 0.6 : 0.3;
                double from = i % 3 == 0 ? 0.18 : 0.198;
                int tint = Colors.fade(light, 0.5 + 0.35 * Math.sin(t * 3 + i * 0.8));
                double[] p = new double[3];
                for (int c = 0; c < 4; c++) {
                    double angle = a + (c == 1 || c == 2 ? 1 : -1) * wide * Math.PI / 24;
                    double r = c >= 2 ? 0.219 : from;
                    p[0] = Math.sin(angle) * r;
                    p[1] = 0;
                    p[2] = -Math.cos(angle) * r;
                    ring.at(p);
                    on.shine().point(Outfit.WHITE, p[0], p[1], p[2], 0.5, 0.5, tint);
                }
            }
            for (int i = 0; i < 7; i++) {
                double life = (t * 0.32 + i * 0.391) % 1;
                double a = i * 2.4 + t * 0.5;
                double r = 0.28 + 0.07 * Math.sin(i * 1.7 + t);
                on.soft().billboard(Sprite.SPARK, Math.sin(a) * r, high + 0.05 - life * 0.3, Math.cos(a) * r,
                        0.045, 0.6 * i, Colors.fade(light, Math.sin(Math.PI * life)));
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ crown

    private static Piece crown(Dye dye) {
        int[] gold = dye.main(0xE4A022, 9);
        int[] velvet = Pix.ramp(0x8E1639, 7);
        int[] pearl = Pix.ramp(0xE9E2F2, 5);
        Voxels metal = Voxels.of(-13, -28, -13, 13, -14, 13, (x, y, z) -> {
            double up = -14 - y;
            double r = round(x, z, 6);
            double q = Math.min(Math.abs(x), Math.abs(z));
            boolean rim = up < 1 || up > 5 && up < 6;
            double wall = rim ? 11.6 : 10.7;
            if (r < 9.4) {
                // Cushioned cloth between the spikes.
                double dome = 3.2 + 3.4 * Math.sqrt(Math.max(0, 1 - r * r / 90)) + 0.5 * Math.cos(Math.atan2(z, x) * 8);
                double fold = Math.cos(Math.atan2(z, x) * 8);
                return up < 1 || up > dome ? 0 : Voxels.grain(velvet, 0.52 + 0.22 * fold - 0.03 * r + (r < 1.5 ? 0.3 : 0),
                        x, y, z, 0.1);
            }
            if (r > wall) {
                return 0;
            }
            // In the middle of each side a lily, spikes at the corners, small teeth between them.
            double lily = up < 7 ? 2.6 : up < 8 ? 1.5 : up < 10 ? 3.6 : up < 11 ? 2.6 : up < 12 ? 1.5 : up < 13 ? 0.6 : -1;
            double corner = up < 11 ? (11 - up) * 0.55 : -1;
            double tooth = up < 8 ? 1.4 - (up - 6) * 0.5 : -1;
            if (up > 6 && q > lily && 9.6 - q > corner && Math.abs(q - 5.4) > tooth) {
                return 0;
            }
            double tone = 0.5;
            if (rim) {
                tone += up < 1 ? 0.06 : 0.24;
            } else if (up < 5) {
                int along = (int) Math.floor(q + 0.5);
                int row = (int) up;
                boolean cut = (along + row) % 4 == 0 || Math.floorMod(along - row, 4) == 0;
                tone += cut ? -0.34 : 0.02;
            } else if (q < lily) {
                // A light rib in the middle and dark edges give the lily its shape.
                boolean cut = q > lily - 1.1 && up < 12;
                tone += q < 1 ? up > 8 && up < 10 ? 0.42 : 0.22 : cut ? -0.2 : 0;
            } else {
                tone += 0.05 * (up - 7);
            }
            return Voxels.grain(gold, tone, x, y, z, 0.09);
        });
        Voxels ball = Voxels.of(-2, -2, -2, 2, 2, 2, (x, y, z) -> x * x + y * y + z * z > 3.4 ? 0
                : Pix.tone(pearl, 0.62 - 0.2 * y - 0.12 * x));
        int[][] stones = {Pix.ramp(0xD8203A, 6), Pix.ramp(0x2F7BE8, 6)};
        Voxels[] gems = new Voxels[2];
        for (int i = 0; i < 2; i++) {
            int[] ramp = stones[i];
            double half = i == 0 ? 2 : 1;
            gems[i] = Voxels.of(-3, -3, -2, 3, 3, 0, (x, y, z) -> {
                double d = Math.abs(x) + Math.abs(y);
                boolean stone = d < half + 1.1 + z * 0.55 && Math.max(Math.abs(x), Math.abs(y)) < half;
                // A setting of gold under each stone.
                boolean bed = z > -1 && d < half + 2.2 && Math.max(Math.abs(x), Math.abs(y)) < half + 1;
                return stone ? Pix.tone(ramp, 0.5 - 0.17 * y - 0.14 * x - 0.1 * z)
                        : bed ? Pix.tone(gold, 0.8 - 0.1 * y) : 0;
            });
        }
        return (pose, on) -> {
            double t = pose.time;
            Voxels.Bend seat = p -> {
                double open = 1 + Math.max(0, -14 * U - p[1]) * 0.16;
                p[0] *= LOOSE * open;
                p[2] *= LOOSE * open;
                p[1] -= 0.004;
            };
            metal.draw(on.solid(), seat, (argb, x, y, z) -> polish(argb, 0.5 + (x - z) * 0.55 + y * 0.35 + 0.2, t, 4.2));
            for (int i = 0; i < 12; i++) {
                double side = Math.PI / 2 * (i / 3);
                double q = (i % 3 - 1) * 6;
                double glint = Math.pow(Math.max(0, Math.sin(t * 1.9 - i * Math.TAU / 12 * 5)), 10);
                Place spot = new Place(Math.sin(side) * 10.9 * U * LOOSE + Math.cos(side) * q * U,
                        -17 * U - 0.004, -Math.cos(side) * 10.9 * U * LOOSE + Math.sin(side) * q * U).yaw(side);
                gems[i % 3 == 1 ? 0 : 1].draw(on.solid(), spot,
                        (argb, x, y, z) -> z < -U ? Colors.mix(argb, Colors.WHITE,
                        glint * (0.3 + 0.6 * grain(x / U, y / U, 0, 431))) : argb);
                double[] at = {-0.02, -0.02, -0.07};
                spot.at(at);
                on.soft().billboard(Sprite.SPARK, at[0], at[1], at[2], 0.16 * glint, 0.2, Colors.fade(Colors.WHITE, glint));
            }
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 2 * i + Math.PI / 4;
                double r = 0.44;
                ball.draw(on.solid(), new Place(Math.sin(a) * r, -26 * U, -Math.cos(a) * r).yaw(a).size(0.8));
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ hats with a brim

    /** The brim gives way to the air: its edge lifts when falling and flutters a little when running. */
    private static Voxels.Bend brim(Motion.Pose pose, double droop, double wave) {
        return p -> {
            double x = p[0] * LOOSE;
            double z = p[2] * LOOSE;
            double out = Math.max(0, Math.hypot(x, z) - 0.3) / 0.25;
            double a = Math.atan2(z, x);
            p[0] = x;
            double hang = droop + wave * Math.cos(a * 2) + pose.swayY * (pose.swayY > 0 ? 0.16 : 0.3)
                    - pose.swayZ * 0.16 * z / 0.5 + 0.012 * pose.speed * Math.sin(pose.time * 11 + a * 3);
            // Over the face it hardly hangs down, so the eyes stay free.
            double face = Math.clamp(-z / 0.4, 0, 1);
            p[1] += -0.004 + out * out * (hang > 0 ? hang * (1 - 0.8 * face) : hang);
            p[2] = z;
        };
    }

    private static Piece strawHat(Dye dye, Paper paper) {
        int[] straw = Pix.ramp(0xDDB056, 8);
        int[] ribbon = dye.main(0xC23A3F, 7);
        Voxels brim = Voxels.of(-20, -15, -20, 20, -14, 20, (x, y, z) -> {
            double r = Math.hypot(x, z);
            double a = Math.atan2(z, x);
            int ring = (int) r;
            double edge = 16.6 + (Noise.at((int) Math.floor(a * 14), 440) > 0.82 ? 1.6 : 0)
                    - (grain(x, 0, z, 441) > 0.8 ? 1 : 0);
            return r > edge || round(x, z, 8) < 8 ? 0 : weave(straw, x, y, z, a, ring, r > 16 ? -0.16 : 0.02);
        });
        Voxels top = Voxels.of(-12, -26, -12, 12, -14, 12, (x, y, z) -> {
            double up = -14 - y;
            double r = round(x, z, up < 5 ? 7 : 7 - (up - 5) * 0.75);
            double wide = up < 5 ? 10.3 : 10.4 - Math.pow((up - 5) / 6, 2) * 2.2;
            if (r > wide + (up > 1 && up < 5 ? 0.9 : 0) || up > 11 || up > 10 && r < 5.5) {
                return 0;
            }
            if (up > 1 && up < 5 && r > 9.8) {
                double tone = 0.56 + (up > 4 ? 0.2 : up < 2 ? -0.2 : 0) + 0.14 * Math.sin(Math.atan2(z, x) * 7 + up * 0.9);
                return Voxels.grain(ribbon, tone, x, y, z, 0.06);
            }
            double a = Math.atan2(z, x);
            return weave(straw, x, y, z, a, up > 9 ? (int) r : (int) up + 20, up < 6 ? -0.12 : 0);
        });
        Sheet end = paper.sheet(ribbonEnd(ribbon), 2);
        Voxels knot = Voxels.of(-5, -3, -2, 5, 3, 1, (x, y, z) -> {
            double a = Math.abs(x);
            boolean loop = a > 1 && Math.abs(y) < 0.8 + a * 0.45 && a < 4.9;
            boolean middle = a < 1.5 && Math.abs(y) < 1.6;
            return !loop && !middle ? 0 : Pix.tone(ribbon,
                    0.62 - 0.1 * y - (loop && Math.abs(y) < 0.6 ? 0.3 : 0) - (a > 1 && a < 2 ? 0.2 : 0));
        });
        Voxels bloom = flower(2);
        return (pose, on) -> {
            brim.draw(on.solid(), brim(pose, 0.03, 0.02));
            Voxels.Bend seat = p -> {
                p[0] *= LOOSE;
                p[1] -= 0.004;
                p[2] *= LOOSE;
            };
            top.draw(on.solid(), seat);
            bloom.draw(on.solid(), new Place(-0.17, -18.4 * U, -0.375).yaw(-0.12).pitch(-0.12).roll(0.2));
            Place back = new Place(0, -17 * U, 0.375).yaw(Math.PI);
            knot.draw(on.solid(), back);
            for (int i = -1; i <= 1; i += 2) {
                int hand = i;
                double late = i > 0 ? 0 : 1.1;
                end.draw(on.solid(), 0.02, Colors.WHITE, (x, y, depth, out) -> {
                    double t = y / end.art.h;
                    double w = (x - end.art.w / 2.0) * U;
                    double wind = 0.35 * pose.speed + Math.abs(pose.swayZ) * 1.3 + pose.fall * 0.6;
                    double flutter = (0.012 + 0.03 * pose.speed + 0.02 * pose.air)
                            * Math.sin(pose.time * (3 + 7 * pose.speed) - t * 4.5 + late);
                    double angle = 0.42 + Math.min(1.2, wind) * (0.4 + 0.8 * t);
                    double length = y * U;
                    out[0] = hand * (0.05 + 0.09 * t) + w + pose.swayX * 1.1 * t + flutter * 0.6 * t;
                    out[1] = -16.6 * U + length * Math.cos(angle) + pose.swayY * 0.5 * t + depth * Math.sin(angle);
                    out[2] = 0.41 + length * Math.sin(angle) + flutter * t * 1.4 + depth * Math.cos(angle);
                });
            }
        };
    }

    /** Straw woven in rings: over and under in turn. */
    private static int weave(int[] straw, double x, double y, double z, double angle, int ring, double light) {
        int step = (int) Math.floor((angle + Math.PI) * 9.55 + (ring % 2 == 0 ? 0.5 : 0));
        double tone = 0.56 + light + (step % 2 == 0 ? 0.14 : -0.09) + (ring % 4 == 0 ? -0.07 : 0);
        return Voxels.grain(straw, tone, x, y, z, 0.1);
    }

    private static Pix ribbonEnd(int[] ramp) {
        Pix p = new Pix(7, 17);
        for (int y = 0; y < p.h; y++) {
            for (int x = 0; x < p.w; x++) {
                if (y > p.h - 4 + Math.abs(x - 3)) {
                    continue;
                }
                double tone = 0.6 + (x == 0 ? 0.14 : x == 6 ? -0.24 : 0) - (x == 2 || x == 4 ? 0.07 : 0)
                        + (y % 6 < 2 ? -0.1 : 0) - (y < 3 ? 0.16 : 0);
                p.set(x, y, Pix.tone(ramp, tone));
            }
        }
        p.rim(0.3);
        return p;
    }

    private static Piece witchHat(Dye dye) {
        int[] cloth = dye.main(0x5A3A9A, 9);
        int[] leather = Pix.ramp(0x3A2430, 6);
        int[] brass = Pix.ramp(0xE8AA35, 7);
        int[] patch = Pix.ramp(0x3E8F6B, 6);
        int[] second = Pix.ramp(0xC05C86, 6);
        int thread = 0xFFF1DDB4;
        double high = 32;
        Voxels brim = Voxels.of(-20, -15, -20, 20, -14, 20, (x, y, z) -> {
            double r = Math.hypot(x, z);
            double a = Math.atan2(z, x);
            double edge = 16.8 + 0.9 * Math.sin(a * 3 + 1) + 0.5 * Math.sin(a * 5);
            if (r > edge || round(x, z, 8) < 8) {
                return 0;
            }
            // Folds in the cloth, a bright hem and stitches just inside it.
            double tone = 0.5 + 0.1 * Math.sin(a * 9 + r * 0.4) - (r < 12 ? 0.16 : 0);
            if (r > edge - 1.1) {
                return Voxels.grain(brass, 0.55 + 0.2 * Math.sin(a * 5), x, y, z, 0.2);
            }
            if (r > edge - 3.2 && r < edge - 2.1 && (int) Math.floor((a + 4) * 11) % 2 == 0) {
                return Colors.mix(thread, cloth[5], 0.35);
            }
            return Voxels.grain(cloth, tone, x, y, z, 0.14);
        });
        Voxels cone = Voxels.of(-12, (int) -high, -12, 12, 0, 12, (x, y, z) -> {
            double up = -y;
            double t = up / high;
            double a = Math.atan2(z, x);
            double r = round(x, z, up < 4 ? 7 : up < 8 ? 4 : 2.4);
            double wide = up < 3.5 ? 10.2 : 0.8 + 9.4 * Math.pow(1 - (up - 3.5) / (high - 3.5), 1.65)
                    + 0.6 * Math.sin(up * 1.15 + Math.sin(a) * 1.3) * (1 - t);
            boolean band = up > 1 && up < 5;
            if (r > wide + (band ? 0.95 : 0)) {
                return 0;
            }
            if (band && z < -9 && Math.abs(x) < 3.6) {
                boolean frame = Math.abs(x) > 2 || up < 2 || up > 4;
                return Pix.tone(brass, (frame ? 0.72 : 0.12) + 0.05 * (up - 3) - 0.04 * x);
            }
            if (band) {
                return Voxels.grain(leather, 0.5 + (up > 4 ? 0.2 : up < 2 ? -0.2 : 0), x, y, z, 0.12);
            }
            double seen = r - wide > -1.6 ? 1 : 0;
            double across = (a + 2.35) * 6;
            if (seen > 0 && up > 6 && up < 12 && Math.abs(across) < 3.1) {
                return sewn(patch, thread, across, up - 9, 3.1, x, y, z);
            }
            double other = (a - 0.45) * 6;
            if (seen > 0 && up > 9 && up < 14 && Math.abs(other) < 2.6) {
                return sewn(second, thread, other, up - 11.5, 2.6, x, y, z);
            }
            double fold = Math.sin(up * 1.15 + Math.sin(a) * 1.3);
            return Voxels.grain(cloth, 0.52 + 0.2 * fold - (up < 7 ? 0.1 : 0) + 0.06 * Math.sin(a * 6), x, y, z, 0.12);
        });
        Voxels star = star(brass);
        // Straight up at first, then the tip folds over to the left and back.
        double[][] rest = {{0, 0, 0}, {0, 0.105, 0}, {0, 0.21, 0}, {-0.01, 0.315, 0.005}, {0, 0.415, 0.02},
                {0.04, 0.505, 0.045},
            {0.115, 0.575, 0.08}, {0.215, 0.595, 0.11}, {0.305, 0.555, 0.135}, {0.36, 0.47, 0.15}};
        Spine spine = new Spine(rest.length);
        return (pose, on) -> {
            brim.draw(on.solid(), brim(pose, 0.03, 0.025));
            for (int i = 0; i < rest.length; i++) {
                double t = i / (rest.length - 1.0);
                double free = Math.max(0, t - 0.3) / 0.7;
                double swing = 0.02 * Math.sin(pose.time * 1.3 - t * 2) * free;
                spine.joint[i][0] = rest[i][0] + (lean(pose, t, 0) * 0.5 + swing) * free;
                spine.joint[i][1] = -14 * U - 0.004 - rest[i][1] + (lean(pose, t, 1) * 0.4 + pose.swayY * 0.3) * free;
                spine.joint[i][2] = rest[i][2] + (lean(pose, t, 2) * 0.6 + swing) * free;
            }
            spine.aim();
            cone.draw(on.solid(), p -> spine.put(-p[1] / high / U, p[0] * LOOSE, p[2] * LOOSE, p));
            double[] tip = new double[3];
            spine.put(1, 0, 0, tip);
            // A thread and a star that swings below the tip.
            double ax = 0.28 * Math.sin(pose.time * 1.9) + pose.swayX * 2.4;
            double az = 0.16 * Math.sin(pose.time * 1.5 + 1) + pose.swayZ * 1.7;
            double long1 = 0.13;
            double sx = tip[0] + Math.sin(ax) * long1;
            double sy = tip[1] + Math.cos(ax) * Math.cos(az) * long1;
            double sz = tip[2] + Math.sin(az) * long1;
            // It never swings into the hat.
            double room = 0.17 + 0.3 * Math.clamp((sy + 0.9) / 0.35, 0, 1);
            double push = Math.max(1, room / Math.max(0.01, Math.hypot(sx, sz)));
            sx *= push;
            sz *= push;
            thread(on.solid(), tip, new double[] {sx, sy, sz}, thread);
            star.draw(on.solid(), new Place(sx, sy + 0.07,
                    sz).yaw(Math.sin(pose.time * 0.9) * 0.9).roll(-ax * 0.5).size(0.9));
            on.soft().billboard(Sprite.GLOW, sx, sy + 0.07, sz, 0.15, 0,
                    Colors.fade(0xFFFFC860, 0.45 + 0.12 * Math.sin(pose.time * 3)));
            double wink = flick(pose.time, 2.6, 0.5, 0);
            on.soft().billboard(Sprite.SPARK, sx - 0.02, sy + 0.05, sz - 0.03, 0.16 * wink, 0.3, WARM);
        };
    }

    /** A patch with stitches around it. */
    private static int sewn(int[] ramp, int thread, double a, double b, double half, double x, double y, double z) {
        boolean edge = Math.abs(a) > half - 1 || Math.abs(b) > half - 1;
        if (edge && ((int) Math.floor(a + 20) + (int) Math.floor(b + 20)) % 2 == 0) {
            return thread;
        }
        return Voxels.grain(ramp, edge ? 0.3 : 0.6 + ((int) Math.floor(a + 20) % 2 == 0 ? 0.1 : -0.06), x, y, z, 0.1);
    }

    private static Voxels star(int[] ramp) {
        return Voxels.of(-5, -5, -1, 5, 5, 1, (x, y, z) -> {
            double a = Math.atan2(x, -y);
            double fold = Math.abs(a - Math.round(a / (Math.TAU / 5)) * Math.TAU / 5);
            double edge = 5.1 - fold * 5.2;
            return Math.hypot(x, y) > edge ? 0 : Pix.tone(ramp,
                    0.62 - 0.07 * y - 0.06 * x + (Math.hypot(x, y) < 1.3 ? 0.25 : 0));
        });
    }

    /** A thin line of cloth between two points. */
    static void thread(Brush brush, double[] a, double[] b, int argb) {
        double w = 0.007;
        for (int side = 0; side < 2; side++) {
            double dx = side == 0 ? w : 0;
            double dz = side == 0 ? 0 : w;
            brush.point(Outfit.WHITE, a[0] - dx, a[1], a[2] - dz, 0.5, 0.5, argb);
            brush.point(Outfit.WHITE, a[0] + dx, a[1], a[2] + dz, 0.5, 0.5, argb);
            brush.point(Outfit.WHITE, b[0] + dx, b[1], b[2] + dz, 0.5, 0.5, argb);
            brush.point(Outfit.WHITE, b[0] - dx, b[1], b[2] - dz, 0.5, 0.5, argb);
        }
    }

    private static Piece santaHat(Dye dye) {
        int[] cloth = dye.main(0xC41E30, 8);
        int[] fur = Pix.ramp(0xDCE4F2, 7);
        int[] leaf = Pix.ramp(0x2E8B4A, 6);
        int[] berry = Pix.ramp(0xE0283C, 5);
        double high = 36;
        Voxels band = Voxels.of(-14, -20, -14, 14, -14, 14, (x, y, z) -> {
            double up = -14 - y;
            double r = round(x, z, 6);
            double fluff = 10.9 + 0.9 * Math.sin(Math.PI * Math.clamp(up / 5, 0, 1))
                    + (grain(x, y, z, 451) > 0.62 ? 0.9 : 0);
            return r > fluff || r < 8.5 || up > 4.4 + grain(x, 0, z, 452) ? 0
                    : Voxels.grain(fur, 0.42 + 0.09 * up + (r > 11.6 ? 0.1 : -0.1), x, y, z, 0.45);
        });
        Voxels cone = Voxels.of(-11, (int) -high, -11, 11, 0, 11, (x, y, z) -> {
            double up = -y;
            double t = up / high;
            double a = Math.atan2(z, x);
            double r = round(x, z, up < 5 ? 6 : up < 9 ? 3.4 : 2.2);
            double wide = up < 4.5 ? 10.4 : 1.7 + 8.8 * Math.pow(1 - (up - 4.5) / (high - 4.5), 1.5)
                    + 0.5 * Math.sin(up * 0.95 + Math.sin(a + 1) * 1.6) * (1 - t);
            if (r > wide) {
                return 0;
            }
            // A knitted row of white and gold above the fur.
            int column = (int) Math.floor((a + Math.PI) * 6.37);
            if (up > 7 && up < 10) {
                int row = (int) up - 7;
                if (Math.floorMod(column, 4) == (row == 1 ? 1 : 0) || row == 1 && Math.floorMod(column, 4) == 3) {
                    return fur[5];
                }
            }
            double fold = Math.sin(up * 0.95 + Math.sin(a + 1) * 1.6);
            return Voxels.grain(cloth, 0.52 + 0.2 * fold + 0.07 * Math.sin(a * 5 + up * 0.3), x, y, z, 0.1);
        });
        Voxels pom = Voxels.of(-5, -5, -5, 5, 5, 5, (x, y, z) -> {
            double r = Math.sqrt(x * x + y * y + z * z);
            return r > 3.4 + 1.1 * grain(x, y, z, 455) ? 0
                    : Voxels.grain(fur, 0.54 - 0.09 * y - 0.05 * x + (r > 3.6 ? 0.1 : 0), x, y, z, 0.4);
        });
        Voxels holly = Voxels.of(-8, -4, -2, 8, 4, 1, (x, y, z) -> {
            double a = Math.abs(x);
            double b = y + 0.18 * a;
            boolean dot = Math.hypot(Math.abs(a - 1.2) - 0.1, y - (a < 0.6 ? -1.4 : 0.6)) < 1.25;
            if (dot && z < 0) {
                return Pix.tone(berry, 0.6 - 0.25 * (y - (a < 0.6 ? -1.4 : 0.6)) - 0.1 * x);
            }
            double wide = 2.7 * Math.sin(Math.PI * Math.clamp((a - 0.6) / 7.2, 0, 1)) + ((int) a % 2 == 0 ? 0.55 : -0.35);
            return z < -1 || a < 0.8 || Math.abs(b) > wide ? 0
                    : Pix.tone(leaf, Math.abs(b) < 0.55 ? 0.86 : 0.52 - 0.1 * b + (Math.abs(b) > wide - 0.9 ? -0.18 : 0));
        });
        // Up, over to the left and down beside the head.
        double[][] rest = {{0, 0, 0}, {0, 0.12, 0}, {0, 0.24, 0}, {0.015, 0.355, 0.01}, {0.075, 0.455, 0.025},
                {0.175, 0.5, 0.04},
            {0.285, 0.475, 0.055}, {0.375, 0.395, 0.07}, {0.435, 0.29, 0.085}, {0.47, 0.175, 0.1}};
        Spine spine = new Spine(rest.length);
        return (pose, on) -> {
            Voxels.Bend seat = p -> {
                p[0] *= LOOSE;
                p[1] -= 0.004;
                p[2] *= LOOSE;
            };
            band.draw(on.solid(), seat);
            for (int i = 0; i < rest.length; i++) {
                double t = i / (rest.length - 1.0);
                double free = Math.max(0, t - 0.25) / 0.75;
                double late = 0.022 * Math.sin(pose.time * 1.7 - t * 2.4) * free;
                spine.joint[i][0] = Math.max(rest[i][0] * 0.9, rest[i][0] + (lean(pose, t, 0) * 0.45 + late) * free);
                spine.joint[i][1] = -14 * U - 0.004 - rest[i][1] + (lean(pose, t, 1) * 0.45 + pose.swayY * 0.5) * free;
                spine.joint[i][2] = rest[i][2] + (lean(pose, t, 2) * 0.75 + late * 0.8) * free;
            }
            spine.aim();
            cone.draw(on.solid(), p -> spine.put(-p[1] / high / U, p[0] * LOOSE, p[2] * LOOSE, p));
            double[] tip = new double[3];
            spine.put(1.06, 0, 0, tip);
            pom.draw(on.solid(), new Place(tip[0], tip[1], tip[2]).roll(pose.swayX * 2).pitch(pose.swayZ * 2));
            holly.draw(on.solid(), new Place(-0.17, -16.6 * U, -0.4).yaw(-0.12).roll(0.12).size(0.9));
            for (int i = 0; i < 3; i++) {
                double life = (pose.time * 0.45 + i / 3.0) % 1;
                double a = i * 2.1 + Math.floor(pose.time * 0.45 + i / 3.0) * 1.3;
                on.soft().billboard(Sprite.SPARK, tip[0] + Math.cos(a) * 0.12, tip[1] - 0.04 + life * 0.16,
                        tip[2] + Math.sin(a) * 0.12,
                        0.05, a, Colors.fade(0xFFEAF6FF, Math.sin(Math.PI * life)));
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ horns and ears

    private static Piece horns(Dye dye) {
        int[] bone = dye.main(0x4A3442, 9);
        int[] metal = Pix.ramp(0xD99A2B, 7);
        int hot = dye.light(0xFFFF6A1E);
        int white = Colors.mix(hot, 0xFFFFF0B8, 0.65);
        double[] highs = {28, 14};
        double[] wides = {3.3, 2.1};
        Voxels[] body = new Voxels[2];
        Voxels[] crack = new Voxels[2];
        for (int i = 0; i < 2; i++) {
            double high = highs[i];
            double wide = wides[i];
            body[i] = Voxels.of(-6, (int) -high, -6, 6, 1, 6,
                    (x, y, z) -> horn(x, y, z, high, wide, bone, metal, hot, false));
            crack[i] = Voxels.of(-6, (int) -high, -6, 6, 1, 6,
                    (x, y, z) -> horn(x, y, z, high, wide, bone, metal, white, true));
        }
        double[][] big = {{0.2, -0.43, -0.09}, {0.3, -0.495, -0.09}, {0.39, -0.57, -0.07}, {0.45, -0.67, -0.035},
            {0.47, -0.785, 0.005}, {0.445, -0.895, 0.02}, {0.39, -0.985, -0.01}, {0.32, -1.045, -0.07}};
        double[][] small = {{0.14, -0.47, 0.13}, {0.2, -0.56, 0.17}, {0.25, -0.65, 0.23}, {0.27, -0.735, 0.31},
                {0.26, -0.79, 0.4}};
        Spine[] spines = new Spine[4];
        for (int i = 0; i < 4; i++) {
            double[][] from = i < 2 ? big : small;
            spines[i] = new Spine(from.length);
            for (int j = 0; j < from.length; j++) {
                spines[i].joint[j] = new double[] {(i % 2 == 0 ? 1 : -1) * from[j][0], from[j][1], from[j][2]};
            }
            spines[i].aim();
        }
        return (pose, on) -> {
            double t = pose.time;
            for (int i = 0; i < 4; i++) {
                int kind = i / 2;
                Voxels.Bend bend = spines[i].wrap(0, highs[kind] * U);
                body[kind].draw(on.solid(), bend);
                double late = i * 0.9;
                // Heat climbs through the cracks from the head to the tip.
                crack[kind].draw(on.shine(), bend, (argb, x, y, z) -> {
                    double wave = 0.5 + 0.5 * Math.sin(t * 2.3 + y * 9 + late);
                    return Colors.fade(argb, 0.25 + 0.75 * wave * wave);
                });
                double[] at = new double[3];
                for (int j = 0; j < 3 - kind; j++) {
                    double along = 0.3 + 0.24 * j;
                    spines[i].put(along, 0, 0, at);
                    double wave = 0.5 + 0.5 * Math.sin(t * 2.3 - along * highs[kind] * U * 9 + late);
                    on.soft().billboard(Sprite.GLOW, at[0], at[1], at[2], 0.17 - 0.02 * j, 0,
                            Colors.fade(hot, 0.1 + 0.2 * wave));
                }
            }
            for (int i = 0; i < 6; i++) {
                double life = (t * 0.4 + i * 0.37) % 1;
                double side = i % 2 == 0 ? 1 : -1;
                double[] at = new double[3];
                spines[i % 2].put(0.35 + 0.5 * Noise.at(i, 461), 0, 0, at);
                double s = 0.016 * (1 - life * 0.6);
                on.shine().billboard(Outfit.WHITE, at[0] + side * 0.04 + 0.05 * Math.sin(life * 5 + i), at[1] - life * 0.35,
                        at[2] + pose.swayZ * life + 0.03, s, 0.4 * i,
                        Colors.fade(Colors.mix(white, hot, life), Math.sin(Math.PI * life)));
            }
        };
    }

    private static int horn(double x, double y, double z, double high, double wide, int[] bone, int[] metal, int hot,
            boolean cracks) {
        double up = -y;
        double t = up / high;
        double r = round(x, z, 2.6);
        double a = Math.atan2(z, x);
        boolean collar = t > 0.17 && up < high * 0.17 + 2.4;
        double pitch = Math.max(1.6, 3.4 * (1 - t));
        double ridge = t < 0.72 ? Math.abs(up % pitch / pitch - 0.4) : 0.3;
        double limit = 0.55 + wide * Math.pow(1 - t, 0.72) + (t < 0.72 ? 0.55 * (0.5 - ridge) : 0) + (collar ? 0.95 : 0);
        if (r > limit) {
            return 0;
        }
        double run = Math.sin(a + up * 0.3 + 0.7 * Math.sin(up * 0.8));
        double branch = Math.sin(a * 2 - up * 0.55 + 2);
        boolean open = !collar && t > 0.05 && t < 0.9 && r > limit - 1.5
                && (Math.abs(run) < 0.26 || Math.abs(branch) < 0.2 && run > 0.4);
        if (cracks) {
            return open ? hot : 0;
        }
        if (open) {
            return Colors.mix(hot, 0xFF2A0A12, 0.35);
        }
        if (collar) {
            return Voxels.grain(metal, (up < high * 0.17 + 1.2 ? 0.5 : 0.78) - ((int) Math.floor(a * 4) % 2 == 0 ? 0.2 : 0),
                    x, y, z, 0.08);
        }
        return Voxels.grain(bone, 0.34 + 0.42 * t + (ridge < 0.17 ? 0.16 : ridge > 0.42 ? -0.2 : 0) - 0.03 * z, x, y, z,
                0.12);
    }

    private static Piece foxEars(Dye dye) {
        int[] fur = dye.main(0xDE7A2C, 9);
        int[] dark = Pix.ramp(0x3B2530, 6);
        int[] cream = Pix.ramp(0xF1DFC4, 7);
        int[] skin = Pix.ramp(0xC97480, 6);
        int[] brass = Pix.ramp(0xE8AA35, 7);
        Voxels ear = Voxels.of(-7, -17, -4, 7, 2, 4, (x, y, z) -> {
            double up = -y;
            double t = Math.max(0, up / 16);
            double wide = 5.5 * (1 - Math.pow(Math.min(1, t), 1.35)) + 0.55 - Math.max(0, 2 - up) * 0.8;
            double a = Math.abs(x);
            double deep = Math.max(0.9, 2.7 * (1 - t * 0.9));
            if (a > wide || up > 16 || Math.abs(z) > deep) {
                return 0;
            }
            boolean inner = a < wide - 1.6 && up > 1 && up < 12;
            if (inner && z < -0.4) {
                // Pale hairs grow over the inside of the ear, from its edges towards the middle.
                double hair = 2.2 + 1.7 * a + 2.2 * Noise.at((int) Math.floor(x) + 9, 472);
                if (up < hair && a > 0.9) {
                    return z < -1.4 ? 0 : Voxels.grain(cream,
                            0.8 - 0.05 * up + ((int) Math.floor(x + 20) % 2 == 0 ? 0 : -0.24), x, y, z, 0.1);
                }
                return z < -0.9 ? 0 : Voxels.grain(skin, 0.68 - 0.026 * up + (a < 1 ? -0.16 : 0), x, y, z, 0.1);
            }
            if (up > 11 + (int) Math.floor(x + 20) % 2 * 1.3) {
                return Voxels.grain(dark, 0.4 + 0.05 * (up - 11), x, y, z, 0.18);
            }
            double strand = (int) Math.floor(x + z + 40) % 3 == 0 ? -0.1 : 0.04;
            return Voxels.grain(fur, 0.42 + 0.022 * up + strand + (z < -1.4 ? 0.12 : 0) - (up < 1 ? 0.12 : 0), x, y, z,
                    0.16);
        });
        Voxels ring = Voxels.of(-3, -3, -1, 3, 3, 1, (x, y, z) -> z > 0 || Math.abs(Math.hypot(x, y) - 2) > 0.75 ? 0
                : Pix.tone(brass, 0.6 - 0.13 * y - 0.1 * x));
        Voxels bell = Voxels.of(-3, -3, -3, 3, 3, 3, (x, y, z) -> {
            double r = Math.sqrt(x * x + y * y + z * z);
            return r > 2.7 ? 0 : y > 0.6 && Math.abs(x) < 0.8 || y > 1 && y < 1.9 && Math.abs(x) < 1.7 && z < 0 ? dark[1]
                    : Pix.tone(brass, 0.6 - 0.13 * y - 0.08 * x);
        });
        return (pose, on) -> {
            for (int i = -1; i <= 1; i += 2) {
                int s = i;
                double t = pose.time;
                // Two quick flicks, first one ear and later the other.
                double twitch = flick(t, 5.3, 0.16, i > 0 ? 0 : 2.9) + 0.7 * flick(t, 5.3, 0.14, i > 0 ? -0.2 : 2.7);
                double alert = 0.05 * Math.sin(t * 0.8 + i);
                double back = Math.min(0.55, pose.speed * 0.2 + Math.max(0, pose.swayZ) * 1.1) + pose.air * 0.12;
                Place place = new Place(i * 0.165, -0.49, 0.015).yaw(i * (0.2 + alert - 0.5 * twitch))
                        .roll(i * (0.16 + 0.18 * twitch + pose.fall * 0.08) + pose.swayX * 0.5).pitch(-back);
                ear.draw(on.solid(), p -> {
                    double high = Math.max(0, -p[1]) / 0.44;
                    p[2] += high * high * (pose.swayZ * 0.18 + 0.03);
                    p[0] = p[0] * s + high * high * (0.02 * s + pose.swayX * 0.2 + s * twitch * 0.05);
                    place.at(p);
                });
                if (i > 0) {
                    double[] at = {4.3 * U, -6.5 * U, -0.03};
                    place.at(at);
                    double swing = 0.2 * Math.sin(t * 2.2) + pose.swayX * 2 + twitch * 0.5;
                    ring.draw(on.solid(), new Place(at[0], at[1], at[2]).yaw(0.5).size(0.7));
                    bell.draw(on.solid(), new Place(at[0] + swing * 0.05, at[1] + 0.085,
                            at[2] + pose.swayZ * 0.1).yaw(0.4).roll(-swing).size(0.7));
                }
            }
        };
    }

    private static Piece bunnyEars(Dye dye) {
        int[] fur = dye.main(0xE9DDD8, 8);
        int[] skin = Pix.ramp(0xE58FA3, 6);
        int[] bow = Pix.ramp(0x5B7BE0, 6);
        double high = 21;
        Voxels ear = Voxels.of(-6, (int) -high, -3, 6, 1, 3, (x, y, z) -> {
            double up = -y;
            double t = Math.clamp(up / high, 0, 1);
            double a = Math.abs(x);
            double wide = 1.9 + 2.1 * Math.pow(Math.sin(Math.PI * Math.pow(t, 0.85)), 0.8) - (t > 0.95 ? 1.1 : 0)
                    + (up < 2 ? 1.5 : 0);
            double fuzz = grain(x, y, z, 481) > 0.8 ? 0.7 : 0;
            if (a > wide + fuzz || Math.abs(z) > (up < 2 ? 2.6 : 1.6) + (t > 0.9 ? -0.7 : 0)) {
                return 0;
            }
            if (z < 0 && a < wide - 1.1 && t > 0.1 && t < 0.88) {
                return z < -1 ? 0 : Voxels.grain(skin, 0.7 - 0.2 * t - (a > wide - 2.1 ? 0.2 : 0), x, y, z, 0.1);
            }
            // Tufts in rows give the fur a direction.
            double tuft = ((int) Math.floor(x + 20) * 2 + (int) Math.floor(up)) % 5 == 0 ? -0.04 : 0.08;
            return Voxels.grain(fur, 0.5 + (t > 0.84 ? -0.22 : 0) + (z < -1 ? 0.12 : 0) - (z > 1 && a < 0.6 ? 0.14 : 0)
                    + tuft
                    - (up < 2 ? 0.1 : 0), x, y, z, 0.13);
        });
        Voxels band = Voxels.of(-11, -20, -2, 11, -9, 2, (x, y, z) -> {
            double r = round(x, y + 8, 6);
            return Math.abs(z) > 1 || r < 9.1 || r > 10.2 ? 0
                    : Pix.tone(bow, 0.5 + (z < 0 ? 0.1 : -0.1) + ((int) Math.floor(x + 40) % 3 == 0 ? 0.12 : 0));
        });
        Voxels tie = Voxels.of(-7, -4, -2, 7, 4, 2, (x, y, z) -> {
            double a = Math.abs(x);
            boolean knot = a < 1.5 && Math.abs(y) < 1.6 && z < 1;
            boolean loop = a > 1 && a < 6.4 && Math.abs(y) < 0.7 + a * 0.48 - (a > 5.4 ? 1 : 0) && Math.abs(z) < 1.1;
            return knot ? Pix.tone(bow, 0.82 - 0.1 * y) : !loop ? 0
                    : Pix.tone(bow, 0.56 - 0.07 * y - (Math.abs(y) < 0.8 && a < 4 ? 0.28 : 0) + (a > 5.2 ? 0.15 : 0));
        });
        Spine spine = new Spine(8);
        return (pose, on) -> {
            band.draw(on.solid(), p -> p[1] = (p[1] + 8 * U) * LOOSE - 8 * U - 0.006);
            for (int i = -1; i <= 1; i += 2) {
                double t = pose.time;
                double twitch = flick(t, 4.6, 0.2, i > 0 ? 1.4 : 3.5);
                // The right ear always hangs over a little, the left one stands until something moves it.
                double fold = i < 0 ? 1 : 0.12 + 0.08 * Math.sin(t * 0.7);
                double angle = i * 0.13;
                double x = i * 0.135;
                double y = -0.52;
                double z = 0.01;
                double link = high * U / 7;
                for (int j = 0; j < 8; j++) {
                    double k = j / 7.0;
                    double give = i < 0 ? 0.95 : 0.75;
                    spine.joint[j][0] = x + (lean(pose, k, 0) * give + i * twitch * 0.07 * k) * k;
                    spine.joint[j][1] = y + Math.max(-0.05, lean(pose, k, 1)) * give * k;
                    spine.joint[j][2] = z + lean(pose, k, 2) * give * k + 0.012 * Math.sin(t * 1.9 - k * 2 + i) * k;
                    double bend = fold * Math.max(0, k - 0.42) * 3.6;
                    x += Math.sin(angle + i * bend * 0.45) * link;
                    y -= Math.cos(bend) * Math.cos(angle) * link;
                    z -= Math.sin(bend) * link * 0.75;
                }
                spine.aim();
                ear.draw(on.solid(), spine.wrap(0, high * U));
            }
            tie.draw(on.solid(), new Place(-0.135, -0.565, -0.1).yaw(-0.1).roll(-0.16).size(0.85));
        };
    }

    // ------------------------------------------------------------------------------------------------ ice and flowers

    /** A crystal standing upright around the middle, sizes in cubes. */
    static Voxels crystal(int[] ramp, double high, double wide) {
        int h = (int) Math.ceil(high / 2);
        return Voxels.of(-4, -h, -4, 4, h, 4, (x, y, z) -> {
            // Six cut sides, a long point above and a short one below.
            double up = -y / h;
            double limit = wide * (up > 0.25 ? (1 - up) / 0.75 : up < -0.4 ? (1 + up) / 0.6 : 1);
            double a = Math.atan2(z, x) + 0.3;
            double side = Math.PI / 3;
            double fold = a - Math.floor(a / side) * side - side / 2;
            double r = Math.hypot(x, z) * Math.cos(fold);
            if (r > limit + 0.25) {
                return 0;
            }
            int face = Math.floorMod((int) Math.floor(a / side), 6);
            double tone = new double[] {0.35, 0.55, 0.78, 0.62, 0.9, 0.48}[face] + (up > 0.25 ? 0.14 : up < -0.4 ? -0.2 : 0)
                    + (Math.abs(fold) > 0.38 ? 0.14 : 0) + (Math.abs(up - 0.25) < 0.12 ? 0.1 : 0);
            return Voxels.grain(ramp, tone, x, y, z, 0.1);
        });
    }

    private static Piece shardCrown(Dye dye) {
        int[] ice = dye.main(0x58B8EC, 9);
        int light = dye.light(0xFF9FE4FF);
        Voxels[] shards = {crystal(ice, 18, 2.5), crystal(ice, 12, 1.9), crystal(ice, 6, 1.1)};
        return (pose, on) -> {
            double t = pose.time;
            Place all = new Place(pose.swayX * 0.4, -0.68 + pose.swayY * 0.25, pose.swayZ * 0.4)
                    .pitch(-pose.swayZ * 0.6).roll(pose.swayX * 0.5);
            for (int i = 0; i < 20; i++) {
                int kind = i < 5 ? 0 : i < 10 ? 1 : 2;
                double a = i < 10 ? (i * 2 + (i < 5 ? 0 : 1)) * Math.PI / 5 % Math.TAU + t * 0.5
                        : i * Math.TAU / 10 - t * 0.8;
                double r = kind == 0 ? 0.385 : kind == 1 ? 0.37 : 0.44;
                double bob = 0.022 * Math.sin(t * 1.8 + i * 2.4);
                double y = (kind == 0 ? -0.07 : kind == 1 ? 0.03 : 0.12) + bob;
                Place at = new Place(Math.sin(a) * r, y, -Math.cos(a) * r).yaw(a).pitch(kind == 2 ? 0.9
                        : 0.3 + 0.06 * Math.sin(t + i))
                        .yaw(kind == 2 ? t * 1.5 + i : 0.25 * Math.sin(t * 0.7 + i)).size(kind == 2 ? 0.85 : 1);
                double pass = (t * 0.55 + i * 0.13) % 1 * 2.6 - 0.8;
                shards[kind].draw(on.solid(), p -> {
                    at.at(p);
                    all.at(p);
                }, (argb, x, py, z) -> Math.abs(-py * 2.2 + x * 1.5 - pass) < 0.09 ? Colors.mix(argb, Colors.WHITE, 0.7)
                        : argb);
                if (kind < 2) {
                    double[] p = {0, -0.05, 0};
                    at.at(p);
                    all.at(p);
                    on.soft().billboard(Sprite.GLOW, p[0], p[1], p[2], kind == 0 ? 0.24 : 0.17, 0, Colors.fade(light, 0.2));
                    double glint = flick(t, 3.4, 0.45, i * 0.71);
                    double[] tip = {0, kind == 0 ? -0.25 : -0.16, 0};
                    at.at(tip);
                    all.at(tip);
                    on.soft().billboard(Sprite.SPARK, tip[0], tip[1], tip[2], 0.17 * glint, 0.4 * i, Colors.WHITE);
                }
            }
            for (int i = 0; i < 8; i++) {
                double life = (t * 0.28 + i * 0.618) % 1;
                double a = i * 2.4 + life * 1.5;
                double r = 0.36 + 0.06 * Math.sin(i * 3.1);
                on.shine().billboard(Outfit.WHITE, Math.sin(a) * r + pose.swayX * life, -0.72 + life * 0.34,
                        Math.cos(a) * r + pose.swayZ * life,
                        0.009, life * 4 + i, Colors.fade(Colors.mix(light, Colors.WHITE, 0.4), Math.sin(Math.PI * life)));
            }
        };
    }

    /** Flowers seen from the front. d dark, m middle and l light petals, a and b the heart. */
    private static final String[][] FLOWERS = {
        {"...l.l...", ".lllmlll.", ".llmdmll.", "llmaaamll", ".mdabadm.", "llmaaamll", ".llmdmll.", ".lllmlll.",
                "...l.l..."},
        {"...lll...", "..llmll..", "ll.lml.ll", "lllldllll", "lmmdadmml", ".lldadll.", ".lll.lll.", ".lml.lml.",
        "..l...l.."},
        {"...l.l...", ".l.lml.l.", "..lmdml..", "llmbabmll", ".mdabadm.", "llmbabmll", "..lmdml..", ".l.lml.l.",
        "...l.l..."},
        {".l.......", "lal...l..", ".m...lal.", "......m..", "...l.....", "..lal..l.", ".l.m..lal", "lal....m.",
        ".m......."}};
    private static final int[][] PETALS = {{0xF1ECF4, 0xF0B429}, {0xF2A3C4, 0xC2416C}, {0xF2B62F, 0x6B3F22},
            {0x7C9BF5, 0xF4DC7A}};

    /** A flower that looks to the front (-z): daisy, blossom, sunflower or small blue ones. */
    private static Voxels flower(int kind) {
        int[] petal = Pix.ramp(PETALS[kind][0], 7);
        int[] heart = Pix.ramp(PETALS[kind][1], 5);
        return Voxels.of(-4, -4, -2, 5, 5, 0, (x, y, z) -> {
            char c = FLOWERS[kind][(int) y + (y < 0 ? 3 : 4)].charAt((int) Math.floor(x) + 4);
            boolean raised = c == 'a' || c == 'b' || kind == 3 && y < 0;
            if (c == '.' || !raised && z < -1) {
                return 0;
            }
            return switch (c) {
                case 'l' -> Pix.tone(petal, 0.72 - 0.035 * y);
                case 'm' -> Pix.tone(petal, 0.46 - 0.02 * y);
                case 'd' -> Pix.tone(petal, 0.24);
                default -> Pix.tone(heart, (c == 'a' ? 0.75 : 0.4) - 0.04 * y);
            };
        });
    }

    /** A rose whose petals wind outwards from a dark middle. */
    private static Voxels rose(int[] ramp) {
        return Voxels.of(-5, -5, -3, 5, 5, 0, (x, y, z) -> {
            double r = Math.hypot(x, y);
            double turn = Math.atan2(y, x);
            double limit = 4.3 + 0.4 * Math.sin(turn * 5) - Math.max(0, -z - 0.6) * 1.2;
            return r > limit ? 0 : Pix.tone(ramp, 0.5 + 0.28 * Math.sin(r * 2.5 - turn + 0.6) - 0.05 * y
                    - (r < 1 ? 0.2 : 0));
        });
    }

    private static Piece flowerCrown(Dye dye) {
        int[] wood = Pix.ramp(0x7A5233, 7);
        int[] leaf = Pix.ramp(0x4F9A45, 7);
        int[] red = dye.main(0xD8405E, 7);
        Voxels twigs = Voxels.of(-14, -19, -14, 14, -13, 14, (x, y, z) -> {
            double r = round(x, z, 5);
            double a = Math.atan2(z, x);
            // Three twigs wound around each other.
            for (int i = 0; i < 3; i++) {
                double turn = a * 7 + i * Math.TAU / 3;
                double dr = r - 10.6 - 0.95 * Math.cos(turn);
                double dy = y + 15.6 - 1.0 * Math.sin(turn);
                if (Math.hypot(dr, dy) < 0.85) {
                    return Voxels.grain(wood, 0.36 + i * 0.15 - 0.14 * dy, x, y, z, 0.25);
                }
            }
            boolean shoot = r > 11 && r < 12.8 && y < -16 && y > -18.6 && Noise.at((int) Math.floor(a * 9), 491) > 0.74;
            return shoot ? Voxels.grain(leaf, 0.7, x, y, z, 0.3) : 0;
        });
        Voxels blade = Voxels.of(-3, -8, 0, 3, 0, 1, (x, y, z) -> {
            double t = -y / 8;
            double wide = 2.5 * Math.pow(Math.sin(Math.PI * Math.clamp(t * 0.92 + 0.05, 0, 1)), 0.8);
            return Math.abs(x) > wide ? 0 : Pix.tone(leaf, x > -1 && x < 0 ? 0.78
                    : 0.46 - 0.1 * x + ((int) Math.floor(y + Math.abs(x) + 40) % 2 == 0 ? 0.08 : -0.12));
        });
        Voxels[] kinds = {rose(red), flower(0), flower(1), flower(2), flower(3)};
        // Which flower goes where, by steps around the head; the big roses sit off to one side of the forehead.
        int[] row = {4, 1, 0, 2, 4, 3, 2, 0, 4, 1, 2, 4, 0, 3};
        double[] big = {0.85, 0.95, 1.05, 0.9, 0.85, 0.85, 0.85, 0.95, 0.85, 0.9, 0.85, 0.8, 0.95, 0.85};
        int[] petal = {red[4], red[5], 0xFFF6B9D2, 0xFFF3EEF6};
        return (pose, on) -> {
            double t = pose.time;
            twigs.draw(on.solid(), p -> p[1] += 0.004 * Math.sin(p[0] * 9) - 1.2 * U);
            for (int i = 0; i < row.length; i++) {
                double a = (i - 0.5) * Math.TAU / row.length;
                double r = 12.2 * U / round(Math.sin(a), Math.cos(a), 5);
                double nod = 0.05 * Math.sin(t * 1.6 + i * 1.9) + pose.swayY * 0.8;
                // Around the corners of the head the flowers look outwards at a slant, so they follow its square shape.
                double look = a - 0.25 * Math.sin(4 * a);
                double y = -18.5 * U + (i % 2 == 0 ? 0.012 : -0.014);
                kinds[row[i]].draw(on.solid(), new Place(Math.sin(a) * r, y, -Math.cos(a) * r).yaw(look).pitch(-0.22 + nod)
                        .roll(i * 1.7).size(big[i]));
                double b = a + Math.PI / row.length;
                double rb = 11.4 * U / round(Math.sin(b), Math.cos(b), 5);
                // The leaves lie along the ring, some up and some down.
                double lie = i % 4 == 3 ? 2.1 : 1.0 + 0.2 * Math.sin(i * 2.3);
                blade.draw(on.solid(), new Place(Math.sin(b) * rb, -17.8 * U, -Math.cos(b) * rb)
                        .yaw(b - 0.25 * Math.sin(4 * b))
                        .pitch(-0.1 + nod * 0.6).roll((i % 2 == 0 ? 1 : -1) * lie).size(0.95));
            }
            for (int i = 0; i < 4; i++) {
                double cycle = t / 4.4 + i * 0.27;
                double life = cycle % 1;
                int round = (int) cycle * 4 + i;
                double a = 0.9 + (Math.TAU - 1.8) * Noise.at(round, 495);
                double r = 0.42 + 0.1 * life;
                double size = 0.028 * Math.min(1, Math.min(life * 8, (1 - life) * 5));
                on.solid().card(Outfit.WHITE, Math.sin(a) * r + 0.06 * Math.sin(life * 9 + i) + pose.swayX * life,
                        -0.47 + life * 0.5,
                        -Math.cos(a) * r + 0.05 * Math.cos(life * 7 + i) + pose.swayZ * life * 1.5, size, life * 7 + i,
                        0.8 + 0.7 * Math.sin(life * 11 + i), petal[Math.floorMod(round, 4)]);
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ headphones and mask

    private static Piece headphones(Dye dye) {
        int[] shell = dye.main(0x7C5CFF, 8);
        int[] dark = Pix.ramp(0x2A2C3C, 7);
        int[] steel = Pix.ramp(0xAEB6CC, 7);
        int light = dye.light(0xFF4DF0E0);
        int hot = dye.own() ? 0xFFFF5CC8 : Colors.mix(light, Colors.WHITE, 0.6);
        // The left cup, whose outside looks to +x. The other one is the same turned over.
        Voxels cup = Voxels.of(9, -16, -8, 16, 1, 8, (x, y, z) -> {
            double r = Math.hypot(y + 7.5, z);
            if (x < 11) {
                return r > 5.6 || r < 2.5 && x < 10 ? 0 : Voxels.grain(dark, 0.55 - 0.05 * (y + 7.5) - (x > 10 ? 0.2 : 0),
                        x, y, z, 0.12);
            }
            if (x < 14 && r < 6.9 - Math.max(0, x - 12.9)) {
                boolean slot = x < 12;
                double a = Math.atan2(y + 7.5, z);
                return slot ? Pix.tone(steel, 0.5 - 0.05 * (y + 7.5))
                        : x < 13 ? Voxels.grain(shell, 0.55 - 0.05 * (y + 7.5)
                        + ((int) Math.floor(a * 3.2 + 20) % 5 == 0 ? -0.25 : 0), x, y, z, 0.06)
                        : r > 4.9 ? Voxels.grain(shell, 0.74 - 0.05 * (y + 7.5), x, y, z, 0.06) : dark[0];
            }
            return x < 15 && r > 4.9 && r < 5.9 ? Pix.tone(steel, 0.62 - 0.07 * (y + 7.5)) : 0;
        });
        Voxels lamps = Voxels.of(9, -16, -8, 16, 1, 8, (x, y, z) -> x > 13 && x < 14 && Math.hypot(y + 7.5, z) < 4.9 ? light
                : 0);
        Voxels band = Voxels.of(-15, -23, -3, 15, -12, 3, (x, y, z) -> {
            double r = round(x, (y + 8) * 1.08, 4.6);
            double a = Math.abs(x);
            if (y > -14.5 && a > 11 && a < 13.4 && Math.abs(z) < 1.6) {
                return Pix.tone(steel, 0.62 + ((int) Math.floor(y + 40) % 2 == 0 ? 0.14 : -0.12));
            }
            if (y > -13 || r < 10.4 || r > 13.2 || Math.abs(z) > (r > 11.6 ? 2.1 : 2.6)) {
                return 0;
            }
            if (r < 11.6) {
                return Voxels.grain(dark, 0.55 + ((int) Math.floor(x + 60) % 3 == 0 ? -0.25 : 0.05), x, y, z, 0.1);
            }
            return Math.abs(z) < 0.99 && a < 9 ? dark[1] : Voxels.grain(shell, 0.62 + (z < 0 ? 0.12 : -0.05), x, y, z, 0.06);
        });
        Voxels strip = Voxels.of(-9, -23, -1, 9, -18, 1, (x, y, z) -> {
            double r = round(x, (y + 8) * 1.08, 4.6);
            return r > 12.1 && r < 13.4 && (int) Math.floor(x + 60) % 3 != 0 ? light : 0;
        });
        Voxels note = Voxels.of(-3, -4, -1, 3, 4, 0, (x, y, z) -> {
            boolean head = Math.hypot(x + 1, (y - 2.5) * 1.3) < 1.7;
            boolean stem = x > 0 && x < 1 && y < 3 && y > -4;
            boolean flag = x > 0 && x < 3 && y < -1 + x * 0.6 && y > -4 + x * 0.6;
            return head || stem || flag ? hot : 0;
        });
        return (pose, on) -> {
            double t = pose.time;
            double nod = 0.006 * Math.abs(Math.sin(t * Math.PI * 2));
            Voxels.Bend seat = p -> p[1] -= 0.004 + (p[1] < -0.5 ? nod : 0);
            band.draw(on.solid(), seat);
            strip.draw(on.shine(), p -> p[1] -= 0.008 + nod, (argb, x, y, z) -> {
                double run = 0.5 + 0.5 * Math.cos(Math.abs(x) * 26 - t * 7);
                return Colors.fade(Colors.mix(light, hot, run), 0.35 + 0.65 * run);
            });
            for (int i = -1; i <= 1; i += 2) {
                Place side = new Place(i > 0 ? 0.006 : -0.006, 0, 0).yaw(i > 0 ? 0 : Math.PI);
                cup.draw(on.solid(), side);
                Place glass = new Place(i > 0 ? 0.016 : -0.016, 0, 0).yaw(i > 0 ? 0 : Math.PI);
                lamps.draw(on.shine(), glass, (argb, x, y, z) -> {
                    // Bars that grow up and down from the middle, green-blue inside and pink at their ends.
                    int column = (int) Math.floor(z / U + 5.01);
                    double level = 0.6 + 4.2 * loud(t, column);
                    double out = Math.floor(Math.abs(y / U + 7.5));
                    return out < level ? Colors.fade(Colors.mix(light, hot, out / 3.6), column % 2 == 0 ? 0.95 : 0.65)
                            : Colors.fade(light, 0.07);
                });
                double beat = t * 2 % 1;
                on.soft().card(Sprite.RING, i * 0.485, -7.5 * U, 0, 0.17 + 0.16 * beat, Math.PI / 2, 0,
                        Colors.fade(light, 0.5 * (1 - beat) * (1 - beat)));
                double life = (t * 0.36 + (i > 0 ? 0 : 0.5)) % 1;
                note.draw(on.solid(), new Place(i * (0.5 + 0.12 * life), -0.4 - 0.45 * life, 0.05 + pose.swayZ * life)
                        .yaw(0.5 * Math.sin(t * 2)).roll(0.3 * Math.sin(t * 3 + i))
                        .size(0.75 * Math.min(1, Math.min(life * 7, (1 - life) * 4))));
            }
        };
    }

    /** How loud one column of the equaliser is, stepping like music would. */
    private static double loud(double time, int column) {
        double step = time * 7;
        int now = (int) Math.floor(step);
        double a = Noise.at(now * 13 + column, 501);
        double b = Noise.at((now + 1) * 13 + column, 501);
        double shape = 1 - 0.09 * Math.abs(column - 4);
        double kick = Math.pow(1 - time * 2 % 1, 2);
        return shape * Math.clamp(0.7 * (a + (b - a) * (step - now)) + 0.35 * kick, 0, 1);
    }

    /** Half of the mask from its middle outwards. w porcelain, r markings, g gold, k nose, o the eye, which lies deep. */
    private static final String[] MASK = {
        "......ww.",
        ".....wrrw",
        ".....wrrw",
        "....wrrrw",
        "gwwwwrrrw",
        "gwwwwwrrw",
        "rgwwwwwww",
        "rrwwrrrww",
        "rwwrrwwrr",
        "wwwwoooow",
        "wwwooorrw",
        "wwwwrrwww",
        "wwwwwwwww",
        "wwwwwrrrr",
        "wwwwwwww.",
        "wwwwwrrr.",
        "kkwwwww..",
        "kwwrwww..",
        "wrrwww...",
        "wwwww....",
        "www......"};

    private static Piece foxMask(Dye dye, Paper paper) {
        int[] white = Pix.ramp(0xE9E3EA, 8);
        int[] red = dye.main(0xC62A38, 7);
        int[] gold = Pix.ramp(0xE0A233, 6);
        Voxels mask = Voxels.of(-9, 0, -7, 9, 21, 4, (x, y, z) -> {
            int column = (int) Math.floor(Math.abs(x));
            char c = MASK[(int) y].charAt(Math.min(8, column));
            if (c == '.') {
                return 0;
            }
            // How far each spot stands out: a round face, a long snout, ears that lean back.
            double snout = 4.4 * Math.exp(-Math.pow(x / 2.6, 2) - Math.pow((y - 17) / 3.6, 2));
            double face = 1.6 - 0.042 * x * x - (y < 5 ? (5 - y) * 0.25 : 0) + (c == 'r' ? 0 : 0.01);
            double front = Math.round(face + snout);
            if (-z > front - (c == 'o' ? 1.4 : 0) || -z < front - 2.4) {
                return 0;
            }
            double slope = face + snout - (1.6 - 0.042 * (Math.abs(x) + 1) * (Math.abs(x) + 1) + snout * 0.72);
            double tone = 0.7 - 0.012 * (y - 8) - 0.1 * slope - (column >= 7 ? 0.1 : 0) + (y > 17 ? -0.08 : 0);
            return switch (c) {
                case 'r' -> Pix.tone(red, 0.56 + 0.012 * (10 - y));
                case 'g' -> Pix.tone(gold, 0.75);
                case 'k', 'o' -> 0xFF24161F;
                default -> Voxels.grain(white, tone, x, y, z, 0.05);
            };
        });
        Voxels cord = Voxels.of(-12, -20, -12, 12, -6, 12, (x, y, z) -> {
            double r = round(x, z, 8);
            double line = -14.6 + (z + 9) * 0.22;
            return r < 9 || r > 10.1 || Math.abs(y - line) > 0.75 || x < -8.5 && z < 1 || x < -5 && z < -8.5 ? 0
                    : Pix.tone(red, ((int) Math.floor(x + z + y + 60) % 3 == 0 ? 0.35 : 0.68));
        });
        Sheet tassel = paper.sheet(tassel(red, gold), 2);
        Voxels bow = Voxels.of(-8, -5, -2, 8, 6, 1, (x, y, z) -> {
            // Two loops and a round knot, tied from the same cord.
            double a = Math.abs(x);
            double loop = Math.hypot((a - 4) * 0.62, y + 0.2 * a - 0.6);
            boolean knot = a < 1.6 && Math.abs(y) < 1.6;
            return knot ? Pix.tone(gold, 0.72 - 0.16 * y) : loop > 1.4 && loop < 2.5 && Math.abs(z + 0.5) < 1
                    ? Pix.tone(red, ((int) Math.floor(a + y + 40) % 3 == 0 ? 0.32 : 0.64) - 0.03 * y) : 0;
        });
        return (pose, on) -> {
            cord.draw(on.solid(), p -> {
                p[0] *= LOOSE;
                p[2] *= LOOSE;
            });
            // Pushed up to the side of the head, looking to the right and a little up.
            Place place = new Place(-0.372, -0.41, -0.145).yaw(-1.06).pitch(-0.3).roll(-0.2
                    + 0.01 * Math.sin(pose.time * 1.4)).size(0.86);
            mask.draw(on.solid(), p -> {
                p[1] -= 10.5 * U;
                place.at(p);
            });
            double[] beside = {6.5 * U, -1.5 * U, 0.5 * U};
            place.at(beside);
            hang(on, tassel, pose, beside[0] - 0.02, beside[1], beside[2] + 0.02, 0.8, 0);
            // From behind you see where the cord is tied.
            double low = -10.4 * U;
            bow.draw(on.solid(), new Place(0, low, 0.345).yaw(Math.PI)
                    .roll(0.03 * Math.sin(pose.time * 1.7) + pose.swayX * 0.6).size(1.2));
            hang(on, tassel, pose, -0.045, low + 0.03, 0.355, 0.78, 1.1);
            hang(on, tassel, pose, 0.05, low + 0.03, 0.375, 0.64, 2.3);
        };
    }

    /** A tassel that hangs from a point and swings. */
    private static void hang(Piece.Layers on, Sheet tassel, Motion.Pose pose, double x0, double y0, double z0, double size,
            double late) {
        tassel.draw(on.solid(), 0.03, Colors.WHITE, (x, y, depth, out) -> {
            double t = y / tassel.art.h;
            double side = 0.05 * Math.sin(pose.time * 1.6 - t * 1.5 + late) + pose.swayX * 1.5;
            double back = 0.02 + 0.04 * Math.sin(pose.time * 1.3 - t * 1.5 + late) + Math.max(-0.02, pose.swayZ) * 1.4;
            double w = (x - tassel.art.w / 2.0) * U * size;
            // Beside the head it is seen from the side, behind the head from the back.
            boolean behind = z0 > 0.2;
            out[0] = x0 + (behind ? w + side * t * 0.6 : Math.min(0, side * t * 0.4) - depth);
            out[1] = y0 + y * U * size * Math.cos(Math.min(1.1, Math.abs(back) * t)) + pose.swayY * 0.45 * t;
            out[2] = z0 + back * t * 0.8 + (behind ? depth : w);
        });
    }

    private static Pix tassel(int[] red, int[] gold) {
        Pix p = new Pix(7, 20);
        for (int y = 0; y < 9; y++) {
            p.set(3, y, Pix.tone(red, y % 2 == 0 ? 0.75 : 0.45));
        }
        p.stamp(1, 8, "abc", new int[] {gold[5], gold[3], gold[1]}, ".aab.", "abbbc", ".bcc.");
        for (int y = 11; y < 20; y++) {
            for (int x = 0; x < 7; x++) {
                if (x > 0 && x < 6 || y > 13 && (x + y) % 5 != 0) {
                    p.set(x, y, Pix.tone(red, 0.62 - (x % 2 == 0 ? 0.26 : 0) - (y < 13 ? 0.12 : 0) + (x == 1 ? 0.14 : 0)
                            - 0.02 * (y - 11)));
                }
            }
        }
        return p;
    }
}
