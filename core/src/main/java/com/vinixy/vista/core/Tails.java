package com.vinixy.vista.core;

/** Tails that swing behind the player: models from a file, bent along the joints. */
final class Tails {
    private static final double UNIT = Voxels.UNIT;

    private Tails() {
    }

    static Piece make(Visuals.Tail kind, Dye dye, Paper paper) {
        return switch (kind) {
            case CAT -> cat(dye, paper);
            case DRAGON -> dragon(dye, paper);
            case KITSUNE -> new Kitsune(dye, paper);
            default -> fox(dye, paper);
        };
    }

    // How a tail is bent

    /**
     * The line a tail follows. Every kind of tail has its own way to hang when nothing happens; the joints then add how
     * far they have swung away from their own rest.
     */
    private static final class Spine implements Voxels.Bend {
        private static final int JOINTS = 10;
        /** Length in cubes, how thick it is there, and how long it really gets in blocks. */
        private final int steps;
        private final double thick;
        private final double length;
        /** Lifts the near half and curls the end, in radians. */
        double lift;
        double curl;
        /** Turns the whole tail around the line of sight, so that several can form a fan, also when they trail behind. */
        double lean;
        /** How much further down the near half hangs while a cape covers it, in radians. */
        double duck;
        /** How much of the joints' swinging it takes on. */
        double loose = 1;
        /** How far it winds to both sides, and where in that movement it is. */
        double wag;
        double beat;
        /** For each cube along the tail: the middle, the direction to the player's left, and the upper side. */
        private final double[][] at;
        private final double[] home = new double[JOINTS * 3];
        private final double[] rest = new double[JOINTS * 3];
        private final double[] goal = new double[JOINTS * 3];
        private final double[] held = new double[JOINTS * 3];
        private double last = -1;

        /** down and left say where each part between two joints points at rest, in degrees from straight back. */
        Spine(int steps, double thick, double length, double[] down, double[] left) {
            this.steps = steps;
            this.thick = thick;
            this.length = length;
            at = new double[steps + 1][9];
            for (int i = 0; i < JOINTS; i++) {
                double a = Math.toRadians(down[i]);
                double b = Math.toRadians(left[i]);
                home[i * 3] = Math.cos(a) * Math.sin(b);
                home[i * 3 + 1] = Math.sin(a);
                home[i * 3 + 2] = Math.cos(a) * Math.cos(b);
            }
            directions(new Motion().pose(1, 0).tail, rest);
        }

        private static void directions(double[][] joints, double[] out) {
            for (int i = 0; i < out.length; i++) {
                out[i] = (joints[i / 3 + 1][i % 3] - joints[i / 3][i % 3]) * JOINTS;
            }
        }

        /** lag is how many seconds this tail takes to follow the joints. */
        void follow(Motion.Pose pose, double lag) {
            directions(pose.tail, goal);
            double passed = pose.time - last;
            boolean fresh = last < 0 || passed < 0 || passed > 0.5 || lag <= 0;
            double part = fresh ? 1 : 1 - Math.exp(-passed / lag);
            last = pose.time;
            for (int i = 0; i < goal.length; i++) {
                held[i] += (home[i] + (goal[i] - rest[i]) * loose - held[i]) * part;
            }
            // When running, tail and cape both stream back and there is room again.
            double tucked = pose.caped ? duck * (1 - 0.8 * pose.speed) : 0;
            double x = pose.tail[0][0];
            double y = pose.tail[0][1];
            double z = pose.tail[0][2];
            for (int i = 0; i <= steps; i++) {
                double u = (double) i / steps;
                double j = Math.clamp(u * JOINTS - 0.5, 0, JOINTS - 1);
                int k = Math.min(JOINTS - 2, (int) j);
                double dx = held[k * 3] + (held[k * 3 + 3] - held[k * 3]) * (j - k);
                double dy = held[k * 3 + 1] + (held[k * 3 + 4] - held[k * 3 + 1]) * (j - k);
                double dz = held[k * 3 + 2] + (held[k * 3 + 5] - held[k * 3 + 2]) * (j - k);
                double up = lift * (1 - u) - tucked * Math.clamp((0.75 - u) * 2.5, 0, 1) + curl * Math.max(0, u - 0.55) * 2.2;
                double c = Math.cos(up);
                double n = Math.sin(up);
                double ey = dy * c - dz * n;
                double ez = dz * c + dy * n;
                double side = lean * Math.min(1, u * 2.5);
                double ex = dx * Math.cos(side) - ey * Math.sin(side) + 0.42 * side * Math.max(0, ez)
                        + wag * Math.sin(beat - u * 3.4) * Math.min(1, 0.25 + u);
                ey = ey * Math.cos(side) + dx * Math.sin(side);
                double size = Math.max(1e-6, Math.sqrt(ex * ex + ey * ey + ez * ez));
                double[] f = at[i];
                f[0] = x;
                f[1] = y;
                // Never closer to the back and the legs than the tail is thick, except where it grows out.
                f[2] = Math.max(z, 0.13 + thick * UNIT * Math.min(1, u * 5) - 0.02);
                x += ex / size * length / steps;
                y += ey / size * length / steps;
                z = f[2] + ez / size * length / steps;
            }
            for (int i = 0; i <= steps; i++) {
                double[] a = at[Math.max(0, i - 1)];
                double[] b = at[Math.min(steps, i + 1)];
                double[] f = at[i];
                double tx = b[0] - a[0];
                double ty = b[1] - a[1];
                double tz = b[2] - a[2];
                double size = Math.max(1e-9, Math.sqrt(tx * tx + ty * ty + tz * tz));
                tx /= size;
                ty /= size;
                tz /= size;
                double flat = Math.sqrt(Math.max(0.02, 1 - tx * tx));
                f[3] = flat;
                f[4] = -tx * ty / flat;
                f[5] = -tx * tz / flat;
                f[6] = f[4] * tz - f[5] * ty;
                f[7] = f[5] * tx - f[3] * tz;
                f[8] = f[3] * ty - f[4] * tx;
            }
        }

        /** Tells a cape where this tail is. radius is in cubes, from the root to the end. */
        void carry(Motion.Pose pose, double[] radius) {
            double[][] out = new double[steps / 2 + 1][];
            for (int i = 0; i < out.length; i++) {
                double[] f = at[i * 2];
                double u = 2.0 * i / steps * (radius.length - 1);
                int k = Math.min(radius.length - 2, (int) u);
                double r = radius[k] + (radius[k + 1] - radius[k]) * (u - k);
                out[i] = new double[] {f[0], f[1], f[2], r * UNIT};
            }
            pose.bulk = out;
        }

        /** x is to the side, y to the upper side, z along the tail. */
        @Override
        public void at(double[] p) {
            double place = p[2] / UNIT;
            int k = Math.clamp((int) Math.floor(place), 0, steps - 1);
            double part = place - k;
            double turn = Math.clamp(part, 0, 1);
            double[] f = at[k];
            double[] g = at[k + 1];
            double a = p[0];
            double b = p[1];
            for (int i = 0; i < 3; i++) {
                p[i] = f[i] + (g[i] - f[i]) * part + (f[i + 3] + (g[i + 3] - f[i + 3]) * turn) * a
                        + (f[i + 6] + (g[i + 6] - f[i + 6]) * turn) * b;
            }
        }

        /** The models lie with their upper side at -y, so they are turned half around. */
        void wrap(double[] p) {
            p[0] = -p[0];
            p[1] = -p[1];
            at(p);
        }

        double[] at(int step) {
            return at[step];
        }
    }

    // One tail

    /** Thick and bushy, darker along its upper side, with a white end. */
    private static Piece fox(Dye dye, Paper paper) {
        int steps = 40;
        Sculpt fur = Sculpt.of("tail-fox", dye, paper);
        Spine spine = new Spine(steps, 4.4, 1.5, new double[] {30, 42, 44, 34, 14, -12, -36, -56, -70, -78},
                new double[] {0, 14, 32, 50, 62, 64, 54, 34, 10, -14});
        spine.duck = 0.75;
        double[] bulk = {3, 4, 5, 6.2, 7, 7, 6.4, 5, 3.4, 1.5};
        return (pose, on) -> {
            spine.lift = 0.08 * Math.sin(pose.time * 1.1);
            spine.curl = 0.2 * Math.sin(pose.time * 0.8);
            spine.wag = 0.36 - 0.1 * pose.speed;
            spine.beat = pose.time * 1.5 + pose.beat * 0.6;
            spine.follow(pose, 0.05);
            spine.carry(pose, bulk);
            fur.draw(on.solid(), spine::wrap);
        };
    }

    /** Slim with dark rings. The end curls and uncurls; a ribbon with a bell sits below it. */
    private static Piece cat(Dye dye, Paper paper) {
        int steps = 42;
        int knot = 29;
        Sculpt fur = Sculpt.of("tail-cat", dye, paper);
        Sculpt bow = Sculpt.of("tail-bow", dye, paper);
        Sculpt bell = Sculpt.of("bell", dye, paper);
        Spine spine = new Spine(steps, 1.6, 1.45, new double[] {26, 44, 54, 50, 34, 6, -32, -72, -108, -140},
                new double[] {0, 10, 24, 40, 54, 62, 66, 68, 70, 72});
        spine.duck = 0.75;
        double[] bulk = {3, 3, 3, 3, 3, 3, 4, 4, 3, 2};
        return (pose, on) -> {
            double calm = 1 - 0.55 * pose.speed;
            spine.lift = 0.1 * Math.sin(pose.time * 0.9);
            // Beneath a cape it may not curl up so far that it reaches the hem again from behind.
            spine.curl = pose.caped ? 0.2 * Math.sin(pose.time * 1.3) * calm - 0.35 : 0.6 * Math.sin(pose.time * 1.3) * calm;
            spine.wag = 0.45 * calm;
            spine.beat = pose.time * 1.15 + pose.beat * 0.4;
            spine.follow(pose, 0.04);
            spine.carry(pose, bulk);
            fur.draw(on.solid(), spine::wrap);
            bow.draw(on.solid(), p -> {
                p[0] *= 0.86;
                p[1] *= 0.86;
                p[2] = p[2] * 0.86 + knot * UNIT;
                spine.wrap(p);
            });
            // The bell hangs down from the ribbon and swings after the tail.
            double[] f = spine.at(knot);
            double swing = 0.35 * Math.sin(pose.time * 1.15 + 1.2) + 0.25 * Math.sin(pose.beat * 3);
            bell.draw(on.solid(), p -> {
                // It hangs from its ring.
                p[0] *= 0.9;
                p[1] = p[1] * 0.9 + 3.6 * UNIT;
                p[2] *= 0.9;
                double x = p[0] + p[1] * swing;
                p[0] = f[0] - f[6] * 0.075 + x;
                p[1] = f[1] - f[7] * 0.075 + p[1] - 0.02;
                p[2] = f[2] - f[8] * 0.075 + p[2];
            });
            bell.gleam(on.shine(), (argb, x, y, z) -> Headgear.sun(0.5 + x * 3 + y * 2, pose.time, 3.7));
        };
    }

    /** Rows of scales, plates over its belly, a crest of spines, and an arrowhead at the end. */
    private static Piece dragon(Dye dye, Paper paper) {
        int steps = 50;
        Sculpt tail = Sculpt.of("tail-dragon", dye, paper);
        Spine spine = new Spine(steps, 4, 1.6, new double[] {42, 54, 54, 46, 28, 2, -28, -52, -68, -72},
                new double[] {0, 8, 24, 42, 55, 58, 53, 38, 10, -30});
        spine.duck = 0.6;
        double[] bulk = {9, 8.6, 8, 7.2, 6.4, 5.6, 4.8, 4, 4, 3};
        return (pose, on) -> {
            spine.lift = 0.05 * Math.sin(pose.time * 0.9);
            spine.curl = 0.15 * Math.sin(pose.time * 1.1 + 1);
            spine.wag = 0.36 - 0.12 * pose.speed;
            spine.beat = pose.time * 0.95 + pose.beat * 0.5;
            spine.follow(pose, 0.07);
            spine.carry(pose, bulk);
            tail.draw(on.solid(), spine::wrap);
            // The hem of the blade still glows from a fire and flares up in the wind.
            double wind = 0.25 * pose.speed;
            tail.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                    Math.min(1, 0.6 + wind + 0.3 * Math.sin(x * 9 - pose.time * 1.7) * Math.sin(z * 7 + pose.time))));
            // Now and then light runs over the scales.
            tail.gleam(on.shine(), (argb, x, y, z) -> Headgear.sun(0.5 - z * 1.1 + x * 2, pose.time, 5.3));
        };
    }

    // Many tails

    /** Several fox tails spread like a fan. Each follows at its own pace, with a small blue fire above its tip. */
    private static final class Kitsune implements Piece {
        private static final int TAILS = 5;
        private static final int STEPS = 34;
        private static final int WIDE = 24;
        private static final int HIGH = 40;

        private final Sculpt fur;
        private final Spine[] spines = new Spine[TAILS];
        private final Sheet[] fire = new Sheet[2];
        private final int[] tones;
        private final int light;

        Kitsune(Dye dye, Paper paper) {
            light = dye.light(0x5CB8FF);
            fur = Sculpt.of("tail-kitsune", dye, paper);
            for (int i = 0; i < TAILS; i++) {
                spines[i] = new Spine(STEPS, 2.6, 1.42 - 0.07 * Math.abs(i - TAILS / 2),
                        new double[] {14, 4, -14, -34, -50, -62, -70, -74, -72, -66}, new double[10]);
            }
            tones = new int[] {Colors.mix(0xFF101A70, light, 0.3), Colors.mix(0xFF1A2EA8, light, 0.6), light,
                Colors.mix(light, Colors.WHITE, 0.45), Colors.mix(light, Colors.WHITE, 0.8), Colors.WHITE};
            for (int i = 0; i < fire.length; i++) {
                Pix full = new Pix(WIDE, HIGH);
                full.rect(0, 0, WIDE, HIGH, Colors.WHITE);
                fire[i] = paper.sheet(full, WIDE / 2);
            }
            repaint(0, paper);
        }

        /** A drop of fire: round below, with a point that whips about and parts that tear off. */
        @Override
        public void repaint(double time, Paper paper) {
            for (int k = 0; k < fire.length; k++) {
                Pix art = fire[k].art;
                for (int y = 0; y < HIGH; y++) {
                    double t = 1 - (y + 0.5) / HIGH;
                    double middle = WIDE / 2.0 + 5 * t * t * Math.sin(time * 6 - t * 5 + k * 2.4);
                    double wide = t < 0.28 ? Math.sqrt(Math.max(0, 1 - Math.pow((0.28 - t) / 0.27, 2))) : Math.pow((1 - t) / 0.72, 0.8);
                    for (int x = 0; x < WIDE; x++) {
                        double lick = Noise.flat(x * 0.24 + k * 20, y * 0.13 + time * 5, 238);
                        double in = 1 - Math.abs(x + 0.5 - middle) / Math.max(0.1, 9.5 * wide) - 0.95 * lick * t;
                        double much = Math.clamp(in / 0.3, 0, 1);
                        art.c[y * WIDE + x] = in < 0.03 ? 0
                                : Colors.fade(Pix.tone(tones, 1.25 * in + 0.3 * (0.5 - t)), 0.95 * much * much * (3 - 2 * much));
                    }
                }
                paper.paint(fire[k]);
            }
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            for (int i = 0; i < TAILS; i++) {
                double place = i - TAILS / 2;
                double own = pose.time * (0.95 + 0.07 * i) + i * 1.9;
                Spine s = spines[i];
                s.lift = 0.06 * Math.sin(own * 1.1) - 0.15 * pose.speed;
                s.lean = place * (0.6 + 0.02 * Math.sin(pose.time * 0.8)) * (1 - 0.25 * pose.speed);
                s.curl = 0.15 * Math.sin(own);
                s.wag = 0.12;
                s.loose = 0.62;
                s.beat = own * 1.2 + pose.beat * 0.4;
                // The middle tail leads, the outer ones trail behind it.
                s.follow(pose, 0.04 + 0.05 * Math.abs(place) + 0.02 * (i % 2));
                fur.draw(on.solid(), s::wrap);
                fur.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.6 + 0.4 * Math.sin(own * 3 - z * 7)));
                double[] tip = s.at(STEPS);
                double bob = 0.012 * Math.sin(pose.time * 2.3 + i);
                fire(on, fire[i % fire.length], tip[0], tip[1] - 0.12 + bob, tip[2] + 0.02, own, i % 4 > 1);
                for (int k = 0; k < 2; k++) {
                    double life = (own * 0.6 + k * 0.5) % 1;
                    on.soft().billboard(Atlas.Sprite.GLOW, tip[0] + 0.05 * Math.sin(life * 7 + i + k * 3), tip[1] - 0.2 - 0.22 * life,
                            tip[2] + 0.02 + 0.03 * Math.cos(life * 6 + i), 0.035 * (1 - life), 0, Colors.fade(tones[4], 1 - life));
                }
            }
        }

        /** Two pictures standing crosswise, and light around them. */
        private void fire(Layers on, Sheet picture, double x, double y, double z, double turn, boolean flip) {
            for (int k = 0; k < 2; k++) {
                double c = Math.cos(turn * 0.4 + k * Math.PI / 2);
                double n = Math.sin(turn * 0.4 + k * Math.PI / 2);
                picture.draw(on.shine(), 0, Colors.WHITE, (px, py, depth, out) -> {
                    double wide = (px - WIDE / 2.0) / 140 * (flip ? -1 : 1);
                    out[0] = x + wide * c + depth * n;
                    out[1] = y + (py - 28) / 140;
                    out[2] = z + wide * n - depth * c;
                });
            }
            on.soft().orb(x, y, z, 0.17, Colors.fade(light, 0.32));
        }
    }
}
