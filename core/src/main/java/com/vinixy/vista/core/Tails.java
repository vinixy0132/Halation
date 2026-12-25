package com.vinixy.vista.core;

/** Tails that swing behind the player: small cubes bent along the joints, with fur in pointed locks or with scales. */
final class Tails {
    private static final double UNIT = Voxels.UNIT;

    private Tails() {
    }

    static Piece make(Visuals.Tail kind, Dye dye, Paper paper) {
        return switch (kind) {
            case CAT -> cat(dye);
            case DRAGON -> dragon(dye);
            case KITSUNE -> new Kitsune(dye, paper);
            default -> fox(dye);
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
            double[] f = at[Math.clamp((int) Math.round(p[2] / UNIT), 0, steps)];
            double a = p[0];
            double b = p[1];
            p[0] = f[0] + f[3] * a + f[6] * b;
            p[1] = f[1] + f[4] * a + f[7] * b;
            p[2] = f[2] + f[5] * a + f[8] * b;
        }

        double[] at(int step) {
            return at[step];
        }
    }

    // Fur

    /** A colour for a cube of fur. lock goes from 0 at the root of its tuft to 1 at the tip, seed differs per tuft. */
    private interface Coat {
        int at(double along, double up, double lock, int seed);
    }

    /**
     * Fur in rings of pointed locks. Every lock starts close to the skin, stands off further towards its end and
     * hides the roots of the next ring, like tiles on a roof.
     */
    private static Voxels fur(int steps, double[] radius, double stand, int locks, double ring, Coat coat) {
        int r = 9;
        return Voxels.of(-r, -r, 0, r, r, steps, (x, y, z) -> {
            double d = Math.hypot(x, y);
            double u = z / steps * (radius.length - 1);
            int k = Math.min(radius.length - 2, (int) u);
            double skin = radius[k] + (radius[k + 1] - radius[k]) * (u - k);
            if (d > skin + stand * 1.4) {
                return 0;
            }
            double turn = (Math.atan2(y, x) / Math.TAU + 0.5) * locks;
            double best = skin * 0.94;
            double shown = 0;
            double rim = 0;
            int seed = 0;
            // The locks next to each other start half a ring apart, and each may reach over its neighbours.
            for (int i = 0; i < 6; i++) {
                int column = (int) Math.floor(turn) + i % 3 - 1;
                double start = z / ring + (column & 1) * 0.5;
                int row = (int) Math.floor(start) - i / 3;
                int lock = Math.floorMod(column, locks) + row * 31;
                double size = 0.85 + 0.35 * Noise.at(lock, 231);
                double f = (start - row) / (1.5 * size);
                double narrow = f < 0.55 ? 0.95 : 0.95 * Math.sqrt(Math.max(0, (1 - f) / 0.45)) + 0.02;
                double across = Math.abs(turn - column - 0.5) / narrow;
                if (f > 1 || across > 1) {
                    continue;
                }
                double reach = skin + stand * (0.2 + f) * size * (1 - 0.45 * across * across) * Math.min(1, skin / 2.5);
                if (reach > best) {
                    best = reach;
                    shown = f;
                    rim = across;
                    seed = lock;
                }
            }
            return d > best ? 0 : coat.at(z, y / Math.max(1, best), shown - (rim > 0.72 ? 0.3 : 0), seed);
        });
    }

    private static int tone(int[] ramp, double up, double lock, int seed, double along) {
        double streak = 0.07 * (Noise.at(seed * 7 + (int) (along * 0.5), 232) - 0.5);
        return Pix.tone(ramp, 0.3 + 0.46 * lock + 0.12 * up + 0.12 * (Noise.at(seed, 233) - 0.5) + streak);
    }

    /** Thick and bushy, darker along its upper side, with a white end that begins in long teeth. */
    private static Piece fox(Dye dye) {
        int[] main = dye.main(0xE0702A, 9);
        int[] white = {0xFFB79C98, 0xFFD6C2B8, 0xFFEBDCCD, 0xFFF8EFE2, 0xFFFFFBF2, 0xFFFFFFFF};
        int[] dark = {main[1], main[1], main[2], main[3], main[4], main[4]};
        int steps = 40;
        Voxels fur = fur(steps, new double[] {1.6, 2.2, 3.2, 4.3, 5, 5, 4.5, 3.4, 2, 0.2}, 2.1, 8, 7,
                (along, up, lock, seed) -> {
            double edge = 26 + 3 * (Noise.at(seed, 234) - 0.5) + 2.5 * lock;
            if (along > edge) {
                return tone(white, up, lock + 0.05, seed, along);
            }
            boolean back = up > 0.62 + 0.3 * Noise.at(seed, 235);
            return tone(back ? dark : main, up, up < -0.55 ? lock + 0.35 : lock, seed, along);
        });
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
            fur.draw(on.solid(), spine);
        };
    }

    /** Slim with dark rings. The end curls and uncurls; a ribbon with a bell sits below it. */
    private static Piece cat(Dye dye) {
        int[] main = dye.main(0xB59C86, 9);
        int[] ring = dye.own() ? Pix.ramp(0x54392F, 7) : new int[] {main[0], main[0], main[1], main[2], main[2], main[3]};
        int[] ribbon = Pix.ramp(0xC92F45, 7);
        int[] gold = Pix.ramp(0xE8B03E, 7);
        int steps = 42;
        double[] radius = {2, 2, 1.8, 1.7, 1.6, 1.6, 1.6, 1.7, 1.7, 0.9};
        Voxels fur = fur(steps, radius, 0.9, 5, 4, (along, up, lock, seed) -> {
            boolean band = along > 36 || (along + 1.2 * Noise.at(seed, 236)) % 7 < 2.8;
            return tone(band ? ring : main, up, band ? lock : lock + 0.1, seed, along);
        });
        int knot = 29;
        Voxels bow = Voxels.of(-7, -4, knot - 2, 7, 6, knot + 3, (x, y, z) -> {
            if (Math.abs(z - knot) < 1 && Math.hypot(x, y) < 3.1) {
                return Pix.tone(ribbon, 0.5 + 0.09 * y + (z < knot ? 0.12 : -0.1));
            }
            // Two loops lie on the upper side.
            double loop = Math.hypot((Math.abs(x) - 3) / 2.6, (z - knot) / (0.7 + Math.abs(x) * 0.35));
            return y > 1.6 && y < 3.2 && loop < 1 ? Pix.tone(ribbon, loop < 0.5 ? 0.2 : 0.72 - 0.05 * (z - knot)) : 0;
        });
        Voxels bell = Voxels.of(-3, 0, -3, 3, 6, 3, (x, y, z) -> {
            double d = Math.sqrt(x * x + (y - 3) * (y - 3) + z * z);
            boolean slit = y > 3 && y < 4 && d > 2 || y > 4 && Math.abs(x) < 1 && z > 0;
            return d > 2.75 ? 0 : slit ? gold[1] : Pix.tone(gold, 0.72 - 0.12 * (y - 3) - 0.05 * x);
        });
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
            fur.draw(on.solid(), spine);
            bow.draw(on.solid(), spine);
            // The bell hangs down from the ribbon and swings after the tail.
            double[] f = spine.at(knot);
            double swing = 0.35 * Math.sin(pose.time * 1.15 + 1.2) + 0.25 * Math.sin(pose.beat * 3);
            bell.draw(on.solid(), p -> {
                double x = p[0] + p[1] * swing;
                p[0] = f[0] - f[6] * 0.075 + x;
                p[1] = f[1] - f[7] * 0.075 + p[1] - 0.02;
                p[2] = f[2] - f[8] * 0.075 + p[2];
            });
        };
    }

    // Scales

    /** Rows of scales, plates over its belly, a crest of spines, and an arrowhead at the end. */
    private static Piece dragon(Dye dye) {
        int[] main = dye.main(0x7E2436, 9);
        int[] belly = Pix.ramp(0xD8A45E, 7);
        int[] horn = {0xFF3A2A2E, 0xFF6A4E46, 0xFFA07C62, 0xFFD0AE86, 0xFFF0DCB4, 0xFFFFF6DC};
        int steps = 50;
        int body = 41;
        double[] radius = {4.8, 4.6, 4.1, 3.5, 3, 2.6, 2.2, 1.8, 1.5};
        Voxels tail = Voxels.of(-9, -7, 0, 9, 11, steps, (x, y, z) -> {
            double u = Math.min(0.999, z / body) * (radius.length - 1);
            double r = radius[(int) u] + (radius[(int) u + 1 == radius.length ? (int) u : (int) u + 1]
                    - radius[(int) u]) * (u - (int) u);
            double d = Math.hypot(x, y * 1.05);
            if (z >= body - 1) {
                // The arrowhead: flat, widest at its barbs, with a raised middle.
                double k = (z - body + 1) / (steps - body + 1);
                double wide = k < 0.32 ? 2 + k * 14 : 7.2 * (1 - k) / 0.68 * 0.93;
                boolean barb = k < 0.32 && Math.abs(x) > 2 && Math.abs(x) < 2 + k * 15 && k > 0.12;
                double deep = Math.abs(x) < 1 ? 1.8 * (1 - k * 0.6) : 1;
                if (Math.abs(y) < deep && (Math.abs(x) < wide && (k >= 0.2 || Math.abs(x) < 2) || barb)) {
                    boolean rim = Math.abs(x) > wide - 1.3;
                    return rim ? Pix.tone(horn, 0.45 + 0.4 * k + 0.08 * y) : Math.abs(x) < 1 ? main[y > 0 ? 7 : 5]
                            : main[(int) (3 + (z + Math.abs(x)) % 3)];
                }
                return z > body + 1 || d > r ? 0 : main[2];
            }
            // Spines every five cubes, leaning towards the end and getting smaller.
            double k = z % 5 / 5;
            double tall = r + (4.6 - z * 0.075) * (k < 0.75 ? 0.25 + k : (1 - k) * 4);
            if (Math.abs(x) < 1 && y > 0 && y < tall && z > 1) {
                return y > r ? Pix.tone(horn, 0.18 + 0.72 * (y - r) / Math.max(1, tall - r) + (k < 0.4 ? -0.1 : 0.08))
                        : main[1];
            }
            if (y < -r * 0.35 && Math.abs(x) < r * 0.8) {
                double part = z % 3;
                return d > r + 0.4 ? 0 : Pix.tone(belly, part < 1 ? 0.2 : 0.62 + 0.1 * part + y * 0.03
                        - Math.abs(x) * 0.05);
            }
            // Scales in columns that start half a scale apart, each lighter and further out towards its rounded end.
            double turn = (Math.atan2(x, y) / Math.TAU + 0.5) * 10;
            double tone = 0;
            double best = r - 0.4;
            for (int i = 0; i < 4; i++) {
                int column = (int) Math.floor(turn) + (i % 2 == 0 ? 0 : turn - Math.floor(turn) < 0.5 ? -1 : 1);
                double start = z / 5.2 + (column & 1) * 0.5;
                int row = (int) Math.floor(start) - i / 2;
                double f = (start - row) / 1.25;
                double across = Math.abs(turn - column - 0.5) / 0.85;
                double end = 1 - across * across * 0.55;
                double reach = r - 0.2 + 1.1 * f;
                if (f > end || across > 1 || reach <= best) {
                    continue;
                }
                best = reach;
                double rim = end - f;
                tone = (rim < 0.16 ? 0.86 : rim < 0.34 ? 0.62 : 0.24 + 0.4 * f)
                        + 0.1 * (Noise.at(Math.floorMod(column, 10) * 17 + row, 237) - 0.5);
            }
            return d > best ? 0 : Pix.tone(main, tone + 0.02 * y);
        });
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
            tail.draw(on.solid(), spine);
        };
    }

    // Many tails

    /** Several fox tails spread like a fan. Each follows at its own pace, with a small blue fire above its tip. */
    private static final class Kitsune implements Piece {
        private static final int TAILS = 5;
        private static final int STEPS = 34;
        /** Pictures of the fire that take turns. */
        private static final int FRAMES = 4;

        private final Voxels fur;
        private final Spine[] spines = new Spine[TAILS];
        private final Sheet[] fire = new Sheet[FRAMES];
        private final int light;

        Kitsune(Dye dye, Paper paper) {
            int[] main = dye.main(0xEDE4E6, 9);
            light = dye.light(0x5CB8FF);
            int[] tip = {Colors.mix(0xFF807A98, light, 0.5), Colors.mix(0xFFB4B0C6, light, 0.45),
                Colors.mix(0xFFD6D6E6, light, 0.4), Colors.mix(0xFFF0F2FA, light, 0.26),
                        Colors.mix(Colors.WHITE, light, 0.12),
                Colors.WHITE};
            int[] red = Pix.ramp(0xC2323E, 7);
            fur = fur(STEPS, new double[] {1, 1.1, 1.4, 1.9, 2.7, 3.1, 3, 2.1, 0.2}, 1.6, 7, 6.4,
                    (along, up, lock, seed) -> {
                double edge = 25 + 3 * (Noise.at(seed, 238) - 0.5) + 2 * lock;
                // Red marks run around it below the coloured end, pointed like the locks.
                boolean mark = Math.abs(along - 19 - 2.5 * lock) < 1.1;
                return along > edge ? tone(tip, up, lock + 0.15, seed, along)
                        : tone(mark ? red : main, up, lock + 0.18, seed, along);
            });
            for (int i = 0; i < TAILS; i++) {
                spines[i] = new Spine(STEPS, 2.6, 1.42 - 0.07 * Math.abs(i - TAILS / 2),
                        new double[] {14, 4, -14, -34, -50, -62, -70, -74, -72, -66}, new double[10]);
            }
            int[] flame = {Colors.mix(0xFF1A2470, light, 0.35), light, Colors.mix(light, Colors.WHITE, 0.55), Colors.WHITE};
            for (int i = 0; i < FRAMES; i++) {
                fire[i] = paper.sheet(flame(i, flame), 11);
            }
        }

        /** A drop of fire with a flickering point and a spark that has left it. */
        private static Pix flame(int frame, int[] tones) {
            Pix p = new Pix(11, 15);
            double phase = frame * Math.TAU / FRAMES;
            for (int y = 0; y < p.h; y++) {
                for (int x = 0; x < p.w; x++) {
                    double k = (12.5 - y) / 11.5;
                    double bend = 1.7 * k * k * Math.sin(phase + k * 2.5);
                    double wide = y > 10 ? Math.sqrt(Math.max(0, 14.5 - (y - 10.5) * (y - 10.5) * 1.1))
                            : 3.9 * Math.pow(Math.max(0, 1 - k), 0.72) * 1.25;
                    double d = Math.abs(x + 0.5 - 5.5 - bend) / Math.max(0.1, wide);
                    if (d < 1 && k < 0.88 + 0.12 * Math.sin(phase)) {
                        double heat = 1 - d * 0.75 - Math.max(0, k) * 0.7;
                        p.set(x, y, tones[Math.clamp((int) (heat * 4.6), 0, 3)]);
                    }
                }
            }
            p.set(5 + (int) Math.round(2 * Math.sin(phase + 1)), frame == 3 ? 0 : 2 - frame, tones[1]);
            return p;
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
                fur.draw(on.solid(), s);
                double[] tip = s.at(STEPS);
                double bob = 0.012 * Math.sin(pose.time * 2.3 + i);
                fire(on, fire[Math.floorMod((int) (pose.time * 9) + i, FRAMES)], tip[0], tip[1] - 0.1 + bob, tip[2] + 0.02,
                        own);
            }
        }

        /** Two pictures standing crosswise, and light around them. */
        private void fire(Layers on, Sheet picture, double x, double y, double z, double turn) {
            for (int k = 0; k < 2; k++) {
                double c = Math.cos(turn * 0.4 + k * Math.PI / 2);
                double n = Math.sin(turn * 0.4 + k * Math.PI / 2);
                Sheet.Bend bend = (px, py, depth, out) -> {
                    out[0] = x + (px - 5.5) / 64 * c + depth * n;
                    out[1] = y + (py - 10.5) / 64;
                    out[2] = z + (px - 5.5) / 64 * n - depth * c;
                };
                picture.draw(on.solid(), 0, Colors.WHITE, bend);
                picture.draw(on.shine(), 0, 0x58FFFFFF, bend);
            }
            on.soft().orb(x, y, z, 0.16, Colors.fade(light, 0.3));
        }
    }
}
