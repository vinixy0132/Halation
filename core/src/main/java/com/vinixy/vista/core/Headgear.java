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
            case HALO -> halo(dye, paper);
            case CROWN -> crown(dye, paper);
            case BRIM_HAT -> strawHat(dye, paper);
            case WITCH_HAT -> witchHat(dye, paper);
            case HORNS -> horns(dye, paper);
            case FOX_EARS -> foxEars(dye, paper);
            case SHARD_CROWN -> shardCrown(dye, paper);
            case FLOWER_CROWN -> flowerCrown(dye, paper);
            case BUNNY_EARS -> bunnyEars(dye, paper);
            case SANTA_HAT -> santaHat(dye, paper);
            case HEADPHONES -> headphones(dye, paper);
            case KITSUNE_MASK -> foxMask(dye, paper);
            case TOP_HAT -> feltHat("tophat", 0.02, 0.075, dye, paper);
            case FEDORA -> feltHat("fedora", 0.005, -0.06, dye, paper);
            case RONIN_HAT -> roninHat(dye, paper);
            case SUN_HEADBAND -> headband("hachimaki", dye, paper);
            case IRON_HEADBAND -> headband("hachigane", dye, paper);
            case SAMURAI_HELMET -> samurai(dye, paper);
            case COWBOY_HAT -> cowboyHat(dye, paper);
            case PIRATE_HAT -> pirateHat(dye, paper);
            case ECLIPSE_HALO -> Regalia.eclipse(dye, paper);
            case ONI_MASK -> Regalia.oni(dye, paper);
            case AZURE_DRAGON -> BandDragon.make(dye, paper);
            case KOI_HEADBAND -> BandKoi.make(dye, paper);
            case STORM_HEADBAND -> BandStorm.make(dye, paper);
            case BLUE_STEEL -> BandSteel.make(dye, paper);
            case LIQUID_BLUE -> BandLiquid.make(dye, paper);
            case NIGHT_BLOSSOM -> BandBlossom.make(dye, paper);
            case FOXFIRE -> BandFoxfire.make(dye, paper);
            case KINTSUGI -> BandKintsugi.make(dye, paper);
            case MOON_TIDE -> BandMoon.make(dye, paper);
            case INK_STROKE -> BandInk.make(dye, paper);
            case BLACK_HEADBAND -> BandPlain.make("black", dye, paper);
            case WHITE_HEADBAND -> BandPlain.make("white", dye, paper);
            case BLACK_PAISLEY -> BandPlain.make("paisley", dye, paper);
            case PIXEL_VISOR -> Blocky.visor(dye, paper);
            case CAT_HEADSET -> Blocky.headset(dye, paper);
            case RIFT_HORNS -> Blocky.horns(dye, paper);
            case BANDANA -> bandana(dye, paper);
            case THIN_HALO -> thinHalo(dye, paper);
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

    /** Sunlight that wanders over polished things now and then: how bright it is at a place from 0 to 1. */
    static int sun(double place, double time, double every) {
        double t = (time / every % 1) * 3 - 1;
        double d = 1 - Math.abs(place - t) / 0.16;
        return d <= 0 ? 0 : Colors.fade(WARM, 0.75 * d * d * (3 - 2 * d));
    }

    private static double grain(double x, double y, double z, int salt) {
        return Noise.at((int) Math.floor(x) * 73 + (int) Math.floor(y) * 179 + (int) Math.floor(z) * 283, salt);
    }

    // ------------------------------------------------------------------------------------------------ halo

    private static Piece halo(Dye dye, Paper paper) {
        Sculpt gold = Sculpt.of("halo", dye, paper);
        int light = dye.light(0xFFFFD98A);
        double radius = 9.1 * U;
        return (pose, on) -> {
            double t = pose.time;
            double high = -0.785 + 0.012 * Math.sin(t * 1.5) + pose.swayY * 0.22;
            // It leans to the front, so its face can be seen both from the front and from behind.
            Place ring = new Place(pose.swayX * 0.35, high, 0.05 + pose.swayZ * 0.35)
                    .pitch(0.56 + 0.03 * Math.sin(t * 0.9) - pose.swayZ * 0.8)
                    .roll(0.03 * Math.cos(t * 0.7) + pose.swayX * 0.6);
            Place turning = new Place(0, 0, 0).yaw(t * 0.42);
            gold.draw(on.solid(), p -> {
                turning.at(p);
                ring.at(p);
            });
            gold.gleam(on.shine(), (argb, x, y, z) -> sun(0.5 + x * 1.1 + z * 0.4, t, 3.4));
            gold.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb,
                    0.35 + 0.65 * Math.pow(0.5 + 0.5 * Math.sin(t * 2.2 - Math.atan2(z, x)), 2)));
            for (int i = 0; i < 6; i++) {
                double[] at = {Math.cos(Math.TAU * i / 6) * radius, 0, Math.sin(Math.TAU * i / 6) * radius};
                turning.at(at);
                ring.at(at);
                double glint = Math.pow(Math.max(0, Math.sin(t * 2.2 - i * Math.TAU / 6)), 6);
                on.soft().billboard(Sprite.GLOW, at[0], at[1], at[2], 0.09, 0, Colors.fade(light, 0.28 + 0.3 * glint));
                on.soft().billboard(Sprite.SPARK, at[0], at[1], at[2], 0.13 * glint, 0, Colors.fade(Colors.WHITE, 0.8));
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

    /** One plain ring of light. */
    private static Piece thinHalo(Dye dye, Paper paper) {
        Sculpt ring = Sculpt.of("thin-halo", dye, paper);
        return (pose, on) -> {
            Place at = new Place(pose.swayX * 0.3, -0.7 + 0.01 * Math.sin(pose.time * 1.4) + pose.swayY * 0.2, pose.swayZ * 0.3)
                    .pitch(0.42 - pose.swayZ * 0.6).roll(pose.swayX * 0.5);
            ring.draw(on.solid(), at);
            ring.glow(on.shine(), (argb, x, y, z) -> argb);
        };
    }

    /** A cloth over nose and mouth. Its two ends hang from the knot behind the head and give way to the wind. */
    private static Piece bandana(Dye dye, Paper paper) {
        Sculpt cloth = Sculpt.of("bandana", dye, paper);
        return (pose, on) -> cloth.draw(on.solid(), p -> {
            if (p[2] > 9.9 * U) {
                double loose = Math.clamp((p[1] + 0.07) / 0.25, 0, 1);
                loose *= loose;
                p[0] += loose * (0.012 * Math.sin(pose.time * 1.7) + 0.02 * pose.speed * Math.sin(pose.time * 9) + pose.swayX * 0.5);
                p[1] -= loose * 0.13 * pose.speed;
                p[2] += loose * (0.2 * pose.speed + 0.02 * Math.sin(pose.time * 1.3) + 0.02);
            }
        });
    }

    // ------------------------------------------------------------------------------------------------ crown

    private static Piece crown(Dye dye, Paper paper) {
        Sculpt crown = Sculpt.of("crown", dye, paper);
        return (pose, on) -> {
            double t = pose.time;
            crown.draw(on.solid(), p -> {
                double open = 1 + Math.max(0, -14 * U - p[1]) * 0.16;
                p[0] *= LOOSE * open;
                p[2] *= LOOSE * open;
                p[1] -= 0.004;
            });
            crown.gleam(on.shine(), (argb, x, y, z) -> sun(0.7 + (x - z) * 0.55 + y * 0.35, t, 4.2));
            for (int i = 0; i < 12; i++) {
                double side = Math.PI / 2 * (i / 3);
                double q = (i % 3 - 1) * 6;
                double glint = Math.pow(Math.max(0, Math.sin(t * 1.9 - i * Math.TAU / 12 * 5)), 10);
                double[] at = {-0.02, -0.02, -0.05};
                new Place(Math.sin(side) * 11.6 * U * LOOSE + Math.cos(side) * q * U,
                        -17 * U - 0.004, -Math.cos(side) * 11.6 * U * LOOSE + Math.sin(side) * q * U).yaw(side).at(at);
                on.soft().billboard(Sprite.SPARK, at[0], at[1], at[2], 0.16 * glint, 0.2, Colors.fade(Colors.WHITE, glint));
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
        Sculpt brim = Sculpt.of("straw-brim", dye, paper);
        Sculpt top = Sculpt.of("straw-top", dye, paper);
        Sculpt[] ends = {Sculpt.of("ribbon-end", dye, paper), Sculpt.of("ribbon-end", dye, paper)};
        return (pose, on) -> {
            brim.draw(on.solid(), brim(pose, 0.03, 0.02));
            top.draw(on.solid(), Headgear::seat);
            streamers(pose, on, ends, 17 * U, -16.6 * U, 0.41);
        };
    }

    private static void seat(double[] p) {
        p[0] *= LOOSE;
        p[1] -= 0.004;
        p[2] *= LOOSE;
    }

    /** Two ends of cloth that hang down behind the head from one place and stream out in the wind. */
    static void streamers(Motion.Pose pose, Piece.Layers on, Sculpt[] ends, double length, double y, double z) {
        for (int i = -1; i <= 1; i += 2) {
            int hand = i;
            double wave = pose.time * 2.6 + pose.run * 9 + (i > 0 ? 0 : 1.9);
            // Even at a sprint their weight keeps them below the height of the knot. Only a fall lifts them above it.
            double wind = 0.34 + 0.78 * pose.speed * pose.speed + 0.6 * pose.swayZ + 0.9 * pose.fall;
            // They hang from a head that nods, but never into it.
            double angle = Math.clamp(wind - pose.nod, 0.3, 2.3);
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            double high = 0.012 + 0.034 * pose.speed + 0.02 * pose.air;
            ends[i > 0 ? 0 : 1].draw(on.solid(), p -> {
                double t = p[1] / length;
                double twist = (0.1 + 0.35 * pose.speed) * t * Math.sin(wave * 0.7 - t * 2.6);
                double wide = p[0] * Math.cos(twist) - p[2] * Math.sin(twist);
                double off = p[0] * Math.sin(twist) + p[2] * Math.cos(twist) + high * t * Math.sin(wave - t * 4.5);
                double down = p[1];
                p[0] = hand * (0.05 + 0.09 * t) + wide + pose.swayX * 1.1 * t + high * 0.5 * t * Math.sin(wave * 0.8 - t * 3);
                p[1] = y + down * cos - off * sin + pose.swayY * 0.5 * t;
                p[2] = z + down * sin + off * cos;
            });
        }
    }

    /** A stiff hat moves as one: it sits a little to the side and lifts in a fall. */
    private static Voxels.Bend stiff(Motion.Pose pose, double nod, double side) {
        double lift = Math.max(0, -pose.swayY) * 0.2;
        Place place = new Place(0, -14 * U - 0.004 - lift, 0)
                .pitch(nod - Math.clamp(pose.swayZ, 0, 0.25) * 0.35).roll(side + pose.swayX * 0.25);
        return p -> {
            p[0] *= LOOSE;
            p[1] += 14 * U;
            p[2] *= LOOSE;
            place.at(p);
        };
    }

    private static Piece feltHat(String name, double nod, double side, Dye dye, Paper paper) {
        Sculpt brim = Sculpt.of(name + "-brim", dye, paper);
        Sculpt top = Sculpt.of(name + "-top", dye, paper);
        Sculpt card = name.equals("tophat") ? Sculpt.of("tophat-card", dye, paper) : null;
        return (pose, on) -> {
            Voxels.Bend worn = stiff(pose, nod, side);
            brim.draw(on.solid(), worn);
            top.draw(on.solid(), worn);
            if (card != null) {
                card.draw(on.solid(), worn);
            }
            top.gleam(on.shine(), (argb, x, y, z) -> Colors.fade(sun(0.5 + x + (y + 0.6) * 0.5, pose.time, 6.5), 0.3));
        };
    }

    private static Piece roninHat(Dye dye, Paper paper) {
        Sculpt hat = Sculpt.of("ronin-hat", dye, paper);
        return (pose, on) -> hat.draw(on.solid(), stiff(pose, -0.01 + 0.006 * Math.sin(pose.time * 1.2), 0.02));
    }

    private static Piece headband(String name, Dye dye, Paper paper) {
        Sculpt band = Sculpt.of(name, dye, paper);
        Sculpt[] ends = {Sculpt.of(name + "-end", dye, paper), Sculpt.of(name + "-end", dye, paper)};
        return (pose, on) -> {
            band.draw(on.solid(), null);
            if (name.equals("hachigane")) {
                // Only the plate is smooth enough to catch the sun.
                band.gleam(on.shine(), (argb, x, y, z) -> z > -0.315 ? 0 : sun(0.5 + x * 2 + y, pose.time, 4.4));
            }
            streamers(pose, on, ends, 26 * U, -13.2 * U, 0.345);
        };
    }

    private static Piece samurai(Dye dye, Paper paper) {
        Sculpt bowl = Sculpt.of("kabuto-bowl", dye, paper);
        Sculpt neck = Sculpt.of("kabuto-neck", dye, paper);
        Sculpt crest = Sculpt.of("kabuto-crest", dye, paper);
        return (pose, on) -> {
            double t = pose.time;
            bowl.draw(on.solid(), null);
            // The plates hang on cords: they open a little to the outside when the player drops or runs.
            neck.draw(on.solid(), p -> {
                double low = Math.max(0, p[1] + 13 * U) / 0.4;
                double out = 1 + low * (0.05 * pose.speed * (0.6 + 0.4 * Math.sin(pose.beat * 2)) + 0.35 * Math.max(0, -pose.swayY));
                p[0] = p[0] * out + pose.swayX * 0.25 * low;
                p[2] = p[2] * out;
            });
            crest.draw(on.solid(), null);
            crest.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.55 + 0.45 * Math.sin(t * 1.7)));
            crest.gleam(on.shine(), (argb, x, y, z) -> sun(0.5 + x * 0.9 + (y + 0.7) * 0.4, t, 3.8));
        };
    }

    private static Piece cowboyHat(Dye dye, Paper paper) {
        Sculpt brim = Sculpt.of("cowboy-brim", dye, paper);
        Sculpt top = Sculpt.of("cowboy-top", dye, paper);
        return (pose, on) -> {
            brim.draw(on.solid(), brim(pose, 0, 0.004));
            top.draw(on.solid(), Headgear::seat);
        };
    }

    private static Piece pirateHat(Dye dye, Paper paper) {
        Sculpt hat = Sculpt.of("pirate-hat", dye, paper);
        Sculpt plume = Sculpt.of("pirate-plume", dye, paper);
        return (pose, on) -> {
            hat.draw(on.solid(), Headgear::seat);
            Place root = new Place(10.4 * U * LOOSE, -19 * U, 2 * U);
            plume.draw(on.solid(), p -> {
                double far = Math.hypot(p[1], p[2]) / 0.7;
                double wave = 0.02 * Math.sin(pose.time * 2 + pose.run * 6 - far * 3);
                p[0] += (pose.swayX * 0.8 + wave) * far * far;
                p[1] += (pose.swayY * 0.5 + wave) * far * far;
                p[2] += Math.max(-0.1, pose.swayZ) * 0.6 * far * far;
                root.at(p);
            });
        };
    }

    private static Piece witchHat(Dye dye, Paper paper) {
        int thread = 0xFFF1DDB4;
        double high = 32;
        Sculpt brim = Sculpt.of("witch-brim", dye, paper);
        Sculpt cone = Sculpt.of("witch-cone", dye, paper);
        Sculpt star = Sculpt.of("witch-star", dye, paper);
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

    private static Piece santaHat(Dye dye, Paper paper) {
        double high = 36;
        Sculpt band = Sculpt.of("santa-band", dye, paper);
        Sculpt cone = Sculpt.of("santa-cone", dye, paper);
        Sculpt pom = Sculpt.of("santa-pom", dye, paper);
        Sculpt holly = Sculpt.of("holly", dye, paper);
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

    private static Piece horns(Dye dye, Paper paper) {
        int hot = dye.light(0xFFFF6A1E);
        int white = Colors.mix(hot, 0xFFFFF0B8, 0.65);
        double[] highs = {28, 14};
        Sculpt[] horns = {Sculpt.of("horn-big", dye, paper), Sculpt.of("horn-small", dye, paper)};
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
                horns[kind].draw(on.solid(), bend);
                double late = i * 0.9;
                // Heat climbs through the cracks from the head to the tip.
                horns[kind].glow(on.shine(), (argb, x, y, z) -> {
                    double wave = 0.5 + 0.5 * Math.sin(t * 2.3 + y * 9 + late);
                    return Colors.fade(argb, 0.2 + 0.8 * wave * wave);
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
                double much = Math.sin(Math.PI * life);
                double x = at[0] + side * 0.04 + 0.05 * Math.sin(life * 5 + i);
                double y = at[1] - life * 0.35;
                double z = at[2] + pose.swayZ * life + 0.03;
                on.soft().billboard(Sprite.GLOW, x, y, z, 0.07 * much, 0, Colors.fade(hot, 0.7 * much));
                on.soft().billboard(Sprite.GLOW, x, y, z, 0.026 * much, 0, Colors.fade(white, much));
            }
        };
    }

    private static Piece foxEars(Dye dye, Paper paper) {
        Sculpt[] ears = {Sculpt.of("fox-ear", dye, paper), Sculpt.of("fox-ear", dye, paper)};
        Sculpt bell = Sculpt.of("bell", dye, paper);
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
                ears[i > 0 ? 0 : 1].draw(on.solid(), p -> {
                    double high = Math.max(0, -p[1]) / 0.44;
                    p[2] += high * high * (pose.swayZ * 0.18 + 0.03);
                    p[0] = p[0] * s + high * high * (0.02 * s + pose.swayX * 0.2 + s * twitch * 0.05);
                    place.at(p);
                });
                if (i > 0) {
                    double[] at = {3.9 * U, -6 * U, -0.02};
                    place.at(at);
                    double swing = 0.2 * Math.sin(t * 2.2) + pose.swayX * 2 + twitch * 0.5;
                    Place bells = new Place(at[0], at[1], at[2]).yaw(0.4).roll(-swing).pitch(pose.swayZ).size(0.75);
                    // It hangs from its ring.
                    bell.draw(on.solid(), p -> {
                        p[1] += 3.9 * U;
                        bells.at(p);
                    });
                    bell.gleam(on.shine(), (argb, x, y, z) -> sun(0.5 + x * 3 + y * 2, t, 3.7));
                }
            }
        };
    }

    private static Piece bunnyEars(Dye dye, Paper paper) {
        double high = 21;
        Sculpt ear = Sculpt.of("bunny-ear", dye, paper);
        Sculpt band = Sculpt.of("bunny-band", dye, paper);
        Sculpt tie = Sculpt.of("bunny-bow", dye, paper);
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

    private static Piece shardCrown(Dye dye, Paper paper) {
        int light = dye.light(0xFF9FE4FF);
        Sculpt[] shards = {Sculpt.of("shard-big", dye, paper), Sculpt.of("shard-middle", dye, paper),
            Sculpt.of("shard-small", dye, paper)};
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
                });
                shards[kind].glow(on.shine(), (argb, x, py, z) -> Colors.fade(argb, 0.55 + 0.35 * Math.sin(t * 1.4 + a)));
                shards[kind].gleam(on.shine(), (argb, x, py, z) -> {
                    double d = 1 - Math.abs(-py * 2.2 + x * 1.5 - pass) / 0.3;
                    return d <= 0 ? 0 : Colors.fade(Colors.WHITE, d * 0.8);
                });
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
                on.soft().billboard(Sprite.GLOW, Math.sin(a) * r + pose.swayX * life, -0.72 + life * 0.34,
                        Math.cos(a) * r + pose.swayZ * life,
                        0.03, 0, Colors.fade(Colors.mix(light, Colors.WHITE, 0.4), Math.sin(Math.PI * life)));
            }
        };
    }

    private static Piece flowerCrown(Dye dye, Paper paper) {
        int[] red = dye.main(0xD8405E, 7);
        Sculpt twigs = Sculpt.of("twigs", dye, paper);
        Sculpt blade = Sculpt.of("leaf", dye, paper);
        Sculpt[] kinds = {Sculpt.of("rose", dye, paper), Sculpt.of("daisy", dye, paper), Sculpt.of("blossom", dye, paper),
            Sculpt.of("sunflower", dye, paper), Sculpt.of("bluebells", dye, paper)};
        // Which flower goes where, by steps around the head; the big roses sit off to one side of the forehead.
        int[] row = {4, 1, 0, 2, 4, 3, 2, 0, 4, 1, 2, 4, 0, 3};
        double[] big = {0.85, 0.95, 1.05, 0.9, 0.85, 0.85, 0.85, 0.95, 0.85, 0.9, 0.85, 0.8, 0.95, 0.85};
        int[] petal = {red[4], red[5], 0xFFF6B9D2, 0xFFF3EEF6};
        Pix art = new Pix(24, 24);
        for (int y = 0; y < art.h; y++) {
            for (int x = 0; x < art.w; x++) {
                double u = (x + 0.5) / 12 - 1;
                double v = (y + 0.5) / 24;
                double wide = 0.85 * Math.pow(Math.sin(Math.PI * Math.clamp(v * 0.86 + 0.08, 0, 1)), 0.8) * (1.15 - 0.55 * v);
                double notch = v < 0.18 ? 0.2 * (1 - v / 0.18) : 0;
                if (Math.abs(u) < wide && Math.abs(u) >= notch) {
                    double vein = 0.06 * Math.cos(u * 22) * v;
                    art.set(x, y, Colors.mix(0xFF000000, Colors.WHITE, 1 - 0.3 * v * v - 0.1 * Math.exp(-Math.abs(u) * 14) + vein - 0.06));
                }
            }
        }
        Sheet fallen = paper.sheet(art, 12);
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
                double x = Math.sin(a) * r + 0.06 * Math.sin(life * 9 + i) + pose.swayX * life;
                double z = -Math.cos(a) * r + 0.05 * Math.cos(life * 7 + i) + pose.swayZ * life * 1.5;
                Place loose = new Place(x, -0.47 + life * 0.5, z).yaw(life * 7 + i).pitch(0.8 + 0.7 * Math.sin(life * 11 + i))
                        .roll(i * 1.3).size(size);
                fallen.draw(on.solid(), 0, petal[Math.floorMod(round, 4)], (px, py, depth, out) -> {
                    double u = px / 12 - 1;
                    double v = py / 12 - 1;
                    out[0] = u;
                    out[1] = v;
                    // Curved like a little boat.
                    out[2] = 0.35 * v * v + 0.3 * Math.abs(u) - 0.2 + depth;
                    loose.at(out);
                });
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ headphones and mask

    private static Piece headphones(Dye dye, Paper paper) {
        int light = dye.light(0xFF4DF0E0);
        int hot = dye.own() ? 0xFFFF5CC8 : Colors.mix(light, Colors.WHITE, 0.6);
        // The left cup looks to +x. The other one is the same turned over.
        Sculpt cup = Sculpt.of("phones-cup", dye, paper);
        Sculpt band = Sculpt.of("phones-band", dye, paper);
        Sculpt note = Sculpt.of("note", dye, paper);
        return (pose, on) -> {
            double t = pose.time;
            double nod = 0.006 * Math.abs(Math.sin(t * Math.PI * 2));
            Voxels.Bend seat = p -> p[1] -= 0.004 + (p[1] < -0.5 ? nod : 0);
            band.draw(on.solid(), seat);
            band.gleam(on.shine(), (argb, x, y, z) -> sun(0.5 + x * 0.9 + z * 0.8, t, 4.6));
            // A row of small lamps in the slot on top; light runs from the middle to both sides.
            for (int i = -14; i <= 14; i++) {
                double run = 0.5 + 0.5 * Math.cos(Math.abs(i) * 0.52 - t * 7);
                int tint = Colors.fade(Colors.mix(light, hot, run), 0.3 + 0.7 * run);
                for (int c = 0; c < 4; c++) {
                    double x = (i + (c == 1 || c == 2 ? 0.36 : -0.36)) * 0.63;
                    double far = Math.pow(Math.pow(13.34, 4.6) - Math.pow(Math.abs(x), 4.6), 1 / 4.6);
                    on.shine().point(Outfit.WHITE, x * U, (-8 - far / 1.08) * U - 0.004 - nod, (c >= 2 ? 0.5 : -0.5) * U, 0.5, 0.5, tint);
                }
            }
            for (int i = -1; i <= 1; i += 2) {
                Place side = new Place(i > 0 ? 0.006 : -0.006, 0, 0).yaw(i > 0 ? 0 : Math.PI);
                cup.draw(on.solid(), side);
                equalizer(on.shine(), new Place(i > 0 ? 0.01 : -0.01, 0, 0).yaw(i > 0 ? 0 : Math.PI), t, light, hot);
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

    /** Rounded bars behind the glass of a cup, which grow up and down from the middle: light inside, hot at their ends. */
    private static void equalizer(Brush shine, Place place, double t, int light, int hot) {
        double[] p = new double[3];
        for (int i = -5; i <= 5; i++) {
            double z = i * 0.74;
            double most = Math.sqrt(4.1 * 4.1 - z * z);
            double level = 0.35 + (most - 0.35) * loud(t, i + 5);
            for (int step = 0; step < 7; step++) {
                // From step to step a little further out, with the ends rounded off.
                double from = step / 7.0 * level;
                double to = (step + 1) / 7.0 * level;
                double a = 0.27;
                double b = step == 6 ? 0.1 : 0.27;
                for (int side = -1; side <= 1; side += 2) {
                    for (int c = 0; c < 4; c++) {
                        double out = c < 2 ? from : to;
                        double wide = c < 2 ? a : b;
                        p[0] = 13.27 * U;
                        p[1] = (-7.5 + side * out) * U;
                        p[2] = (z + (c == 1 || c == 2 ? wide : -wide)) * U;
                        place.at(p);
                        shine.point(Outfit.WHITE, p[0], p[1], p[2], 0.5, 0.5, Colors.mix(light, hot, out / 3.9));
                    }
                }
            }
        }
    }

    /** How loud one column of the equaliser is, stepping like music would. */
    private static double loud(double time, int column) {
        double step = time * 7;
        int now = (int) Math.floor(step);
        double a = Noise.at(now * 13 + column, 501);
        double b = Noise.at((now + 1) * 13 + column, 501);
        double shape = 1 - 0.06 * Math.abs(column - 5);
        double kick = Math.pow(1 - time * 2 % 1, 2);
        return shape * Math.clamp(0.7 * (a + (b - a) * (step - now)) + 0.35 * kick, 0, 1);
    }

    private static Piece foxMask(Dye dye, Paper paper) {
        Sculpt mask = Sculpt.of("mask", dye, paper);
        Sculpt cord = Sculpt.of("cord", dye, paper);
        Sculpt bow = Sculpt.of("knot", dye, paper);
        Sculpt tassel = Sculpt.of("tassel", dye, paper);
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
            mask.gleam(on.shine(), (argb, x, y, z) -> Colors.fade(sun(0.2 + x + y * 0.7, pose.time, 5.2), 0.5));
            double[] beside = {7.5 * U, 1.5 * U, 0.5 * U};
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
    private static void hang(Piece.Layers on, Sculpt tassel, Motion.Pose pose, double x0, double y0, double z0, double size,
            double late) {
        // Beside the head it stays outside, behind the head it stays behind.
        boolean behind = z0 > 0.2;
        tassel.draw(on.solid(), p -> {
            double t = p[1] / (20 * U);
            double side = 0.05 * Math.sin(pose.time * 1.6 - t * 1.5 + late) + pose.swayX * 1.5;
            double back = 0.02 + 0.04 * Math.sin(pose.time * 1.3 - t * 1.5 + late) + Math.max(-0.02, pose.swayZ) * 1.4;
            p[0] = x0 + p[0] * size + (behind ? side * t * 0.6 : Math.min(0, side * t * 0.4));
            p[1] = y0 + p[1] * size * Math.cos(Math.min(1.1, Math.abs(back) * t)) + pose.swayY * 0.45 * t;
            p[2] = z0 + p[2] * size + back * t * 0.8;
        });
    }
}
