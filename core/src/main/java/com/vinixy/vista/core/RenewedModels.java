package com.vinixy.vista.core;

import static com.vinixy.vista.core.PixelModel.dye;

import com.vinixy.vista.core.PixelModel.Place;

/** The pixel models and painted maps behind the renewed kill effects. All are built once; y points up, the front is +z. */
final class RenewedModels {
    private RenewedModels() {
    }

    // ---- pieces with fewer sides than a whole box

    static final int BESIDE = 4 | 8;
    static final int TOP = 16;

    /** Some sides of a box in a place: 1 is -z, 2 is +z, 4 is -x, 8 is +x, 16 is the top and 32 the bottom. */
    static void box(Scene s, Place at, double w, double h, double d, int sides, int argb) {
        double x = w / 2;
        double y = h / 2;
        double z = d / 2;
        for (int side = 0; side < 6; side++) {
            if ((sides & 1 << side) == 0) {
                continue;
            }
            double sign = side % 2 == 0 ^ side >= 4 ? -1 : 1;
            for (int c = 0; c < 4; c++) {
                double a = c == 1 || c == 2 ? 1 : -1;
                double b = c >= 2 ? 1 : -1;
                double px = side / 2 == 1 ? sign * x : a * x;
                double py = side / 2 == 2 ? sign * y : side / 2 == 1 ? a * y : b * y;
                double pz = side / 2 == 0 ? sign * z : b * z;
                s.solid.point(s.solid.plain, at.x(px, py, pz), at.y(px, py, pz), at.z(px, py, pz), 0.5, 0.5, argb);
            }
        }
    }

    /**
     * Four corners around a place on a tube that runs along dx, dy, dz. Two of these make one part, and as the parts
     * share them there are no gaps in the bends and no ends to paint.
     */
    static void around(double[] at, double dx, double dy, double dz, double thick, double[] out) {
        double flat = Math.max(1e-6, Math.hypot(dx, dz));
        double far = Math.hypot(flat, dy);
        double half = thick / 2;
        double sx = dz / flat * half;
        double sz = -dx / flat * half;
        double ux = -dx * dy / (flat * far) * half;
        double uy = flat / far * half;
        double uz = -dz * dy / (flat * far) * half;
        for (int c = 0; c < 4; c++) {
            int a = c == 1 || c == 2 ? 1 : -1;
            int b = c >= 2 ? 1 : -1;
            out[c * 3] = at[0] + a * sx + b * ux;
            out[c * 3 + 1] = at[1] + b * uy;
            out[c * 3 + 2] = at[2] + a * sz + b * uz;
        }
    }

    static void tube(Scene s, double[] from, double[] to, int argb) {
        for (int c = 0; c < 4; c++) {
            wall(s, from, to, c, argb);
        }
    }

    /** One side between two sets of four corners. */
    static void wall(Scene s, double[] low, double[] high, int c, int argb) {
        int i = c * 3;
        int k = (c + 1) % 4 * 3;
        Brush b = s.solid;
        b.point(b.plain, low[i], low[i + 1], low[i + 2], 0.5, 0.5, argb);
        b.point(b.plain, low[k], low[k + 1], low[k + 2], 0.5, 0.5, argb);
        b.point(b.plain, high[k], high[k + 1], high[k + 2], 0.5, 0.5, argb);
        b.point(b.plain, high[i], high[i + 1], high[i + 2], 0.5, 0.5, argb);
    }

    /** A strip between two points that turns its wide side to the player. For trails this thin a box is wasted. */
    static void strip(Scene s, double[] a, double[] b, double wide, double narrow, int argb) {
        double dx = b[0] - a[0];
        double dy = b[1] - a[1];
        double dz = b[2] - a[2];
        double ex = s.viewer[0] - a[0];
        double ey = s.viewer[1] + 1.6 - a[1];
        double ez = s.viewer[2] - a[2];
        double nx = dy * ez - dz * ey;
        double ny = dz * ex - dx * ez;
        double nz = dx * ey - dy * ex;
        double n = Math.sqrt(nx * nx + ny * ny + nz * nz) * 2;
        if (n < 1e-9) {
            return;
        }
        double p = wide / n;
        double q = narrow / n;
        Brush brush = s.solid;
        brush.point(brush.plain, a[0] - nx * p, a[1] - ny * p, a[2] - nz * p, 0.5, 0.5, argb);
        brush.point(brush.plain, a[0] + nx * p, a[1] + ny * p, a[2] + nz * p, 0.5, 0.5, argb);
        brush.point(brush.plain, b[0] + nx * q, b[1] + ny * q, b[2] + nz * q, 0.5, 0.5, argb);
        brush.point(brush.plain, b[0] - nx * q, b[1] - ny * q, b[2] - nz * q, 0.5, 0.5, argb);
    }

    // ---- blood

    /** A drop as round as cubes allow, wet: a hard light on its shoulder and a soft one coming back from below. */
    static final PixelModel DROP = PixelModel.of(11, 11, 11, 5.5, 5.5, 5.5, (x, y, z) -> {
        double dx = (x - 5) / 5.4;
        double dy = (y - 5) / 5.4;
        double dz = (z - 5) / 5.4;
        if (dx * dx + dy * dy + dz * dz > 1) {
            return 0;
        }
        double lit = -0.45 * dx + 0.7 * dy + 0.55 * dz;
        return dye(lit > 0.86 ? 0.99 : lit > 0.72 ? 0.8 : lit > 0.3 ? 0.62 : lit > -0.25 ? 0.46 : lit > -0.62 ? 0.3 : 0.48);
    });

    // ---- pixelate

    /** One pixel of a picture, big enough to see how it is shaded. */
    static final PixelModel PIXEL = PixelModel.of(8, 8, 8, 4, 4, 4, (x, y, z) -> {
        boolean low = x == 7 && z == 7 || y == 0;
        boolean high = y == 7 || x == 0 && z == 7;
        boolean shine = z == 7 && (x == 2 && (y == 5 || y == 4) || x == 3 && y == 5);
        return dye(shine ? 0.99 : low ? 0.2 : high ? 0.85 : 0.6);
    });

    /**
     * The body in ever larger cubes. Each step holds, for every cube, its place, the mean of its plain colours, the mean
     * tone of its dyed ones and how much of it is dyed.
     */
    static final class Mosaic {
        final int size;
        final int count;
        final byte[] x;
        final byte[] y;
        final byte[] z;
        final int[] plain;
        final float[] tone;
        final float[] dyed;

        private Mosaic(int size) {
            this.size = size;
            int w = 16 / size;
            int h = 32 / size;
            int d = Math.max(1, 8 / size);
            double[][] sum = new double[w * h * d][6];
            for (int i = 0; i < KillModels.Figure.COUNT; i++) {
                int at = (KillModels.Figure.Z[i] / size * h + KillModels.Figure.Y[i] / size) * w
                        + KillModels.Figure.X[i] / size;
                int argb = KillModels.Figure.COLOR[i];
                double[] own = sum[at];
                own[0]++;
                if (argb >>> 24 == 0xFF) {
                    own[1]++;
                    own[2] += argb >> 16 & 255;
                    own[3] += argb >> 8 & 255;
                    own[4] += argb & 255;
                } else {
                    own[5] += argb & 7;
                }
            }
            int n = 0;
            for (double[] own : sum) {
                n += own[0] > 0 ? 1 : 0;
            }
            count = n;
            x = new byte[n];
            y = new byte[n];
            z = new byte[n];
            plain = new int[n];
            tone = new float[n];
            dyed = new float[n];
            int k = 0;
            for (int i = 0; i < sum.length; i++) {
                double[] own = sum[i];
                if (own[0] == 0) {
                    continue;
                }
                x[k] = (byte) (i % w);
                y[k] = (byte) (i / w % h);
                z[k] = (byte) (i / (w * h));
                double p = Math.max(1, own[1]);
                plain[k] = 0xFF000000 | (int) (own[2] / p) << 16 | (int) (own[3] / p) << 8 | (int) (own[4] / p);
                double left = own[0] - own[1];
                dyed[k] = (float) (left / own[0]);
                tone[k++] = (float) (left == 0 ? 0 : own[5] / left);
            }
        }

        int color(int i, int[] tones) {
            return Colors.mix(plain[i], tones[Math.clamp(Math.round(tone[i]), 0, 6)], dyed[i]);
        }
    }

    static final Mosaic[] MOSAICS = {new Mosaic(2), new Mosaic(4), new Mosaic(8)};

    // ---- galaxy

    static final int TURNS = 224;
    static final int RINGS = 40;
    /** What the disc shows, unwound: angle along, distance from the middle across. 0 is empty space. */
    static final byte[] SPIRAL = spiral();
    /** Dust, the dim disc, the arms from violet to young blue stars, nebulae, the warm middle. */
    static final int[] SPACE = {0, 0xFF1C0E33, 0xFF33205C, 0xFF50349A, 0xFF7B55D9, 0xFFA98BFF, 0xFF7FB4FF, 0xFFD6ECFF,
        0xFFFF6FB4, 0xFFFFB07C, 0xFFFFD79A, 0xFFFFF3D2};
    static final PixelModel BULGE = PixelModel.of(13, 7, 13, 6.5, 3.5, 6.5, (x, y, z) -> {
        double flat = Math.hypot(x - 6, z - 6);
        double r = Math.hypot(flat / 6.4, (y - 3) / 3.4);
        return r > 1 ? 0 : flat > 5.2 ? 0xFFFFC884 : flat > 3.7 ? 0xFFFFE6AE : 0xFFFFFBEA;
    });
    /** A star with four long and four short points. */
    static final PixelModel NOVA = PixelModel.card(nova(), 22.5, 22.5);

    private static byte[] spiral() {
        byte[] out = new byte[TURNS * RINGS];
        for (int i = 0; i < out.length; i++) {
            double p = (i % TURNS + 0.5) / TURNS * Math.TAU;
            double r = (i / TURNS + 0.5) / RINGS;
            double cloud = Noise.smooth((i % TURNS + 0.5) / TURNS * 28 + r * 5, 28, 840) * 0.55
                    + Noise.smooth((i % TURNS + 0.5) / TURNS * 64 - r * 9, 64, 841) * 0.45 - 0.5;
            // Two strong arms and two faint ones between them.
            double arm = Math.pow(0.5 + 0.5 * Math.cos(2 * p + cloud * 0.9), 2.6)
                    + 0.3 * Math.pow(0.5 + 0.5 * Math.cos(4 * p + 1.9 + cloud), 3);
            double lane = Math.pow(0.5 + 0.5 * Math.cos(2 * p + 1.15 + cloud * 1.3), 9);
            double edge = 1 - Math.pow(r, 3.2);
            double light = arm * (1.05 - 0.45 * r) + 0.42 * Math.exp(-r * 4.2) + cloud * 0.34;
            double fine = Noise.at(i, 842);
            int tone;
            if (r < 0.2 + 0.03 * cloud) {
                tone = r < 0.13 ? 11 : 10;
            } else if (r < 0.3 + 0.06 * cloud) {
                tone = lane > 0.5 ? 2 : 9;
            } else if (lane > 0.42 && r < 0.86) {
                tone = 1;
            } else if (light * edge < 0.12 + 0.16 * fine) {
                tone = r < 0.62 + 0.24 * fine ? 2 : 0;
            } else if (arm > 0.62 && cloud > 0.13 && r > 0.38 && fine > 0.35) {
                tone = 8;
            } else {
                double bright = light * edge + 0.16 * (fine - 0.5);
                tone = bright > 0.78 ? 7 : bright > 0.6 ? r > 0.55 ? 6 : 5 : bright > 0.42 ? r > 0.72 ? 6 : 5
                        : bright > 0.27 ? 4 : 3;
            }
            out[i] = (byte) tone;
        }
        return out;
    }

    private static Pix nova() {
        Pix p = new Pix(45, 45);
        int[] tones = {0xFFFFFFFF, 0xFFFFFBE0, 0xFFFFE89A, 0xFFFFB06A, 0xFFF56BA6, 0xFF9A4CE8};
        for (int i = 0; i < 45 * 45; i++) {
            double x = Math.abs(i % 45 - 22);
            double y = Math.abs(i / 45 - 22);
            double a = (x + y) * 0.7071;
            double b = Math.abs(x - y) * 0.7071;
            double main = Math.pow(x / 22.8, 0.55) + Math.pow(y / 22.8, 0.55);
            double small = Math.pow(a / 13, 0.62) + Math.pow(b / 13, 0.62);
            double d = Math.min(main, small);
            if (d < 1) {
                p.set(i % 45, i / 45, tones[Math.clamp((int) (Math.pow(d, 1.7) * 7), 0, 5)]);
            }
        }
        return p;
    }

    // ---- confetti

    static final int[] PAPER = {0xFFFF4D6A, 0xFFFFC93C, 0xFF3DDC84, 0xFF38B6FF, 0xFFFF7AC8, 0xFF9B6BFF};
    /** The arms of the paper star, each with its bands of fringe in another order. The pivot is the foot. */
    static final PixelModel[] ARMS = new PixelModel[5];
    static final PixelModel BALL;

    static {
        for (int i = 0; i < ARMS.length; i++) {
            int first = i;
            ARMS[i] = PixelModel.of(11, 15, 11, 5.5, 0, 5.5, (x, y, z) -> {
                double r = Math.hypot(x - 5, z - 5);
                double wide = y > 12 ? 0.9 : 5.3 - y * 0.36;
                return r > wide ? 0 : y > 12 ? 0xFFFFE27A : fringe(first + y / 2, (int) Math.round(Math.atan2(z - 5, x - 5) * 2.4), y);
            });
        }
        BALL = PixelModel.of(13, 13, 13, 6.5, 6.5, 6.5, (x, y, z) -> {
            double r = Math.sqrt((x - 6) * (x - 6) + (y - 6) * (y - 6) + (z - 6) * (z - 6));
            double flat = Math.hypot(x - 6, y - 6);
            return r > 6.4 ? 0 : fringe((int) (flat / 1.6) + 1, (int) Math.round(Math.atan2(y - 6, x - 6) * 2.6), (int) flat);
        });
    }

    /** The jagged shape that stands where a blow lands. */
    static final PixelModel SMACK = PixelModel.card(smack(), 15.5, 15.5);

    private static Pix smack() {
        Pix p = new Pix(31, 31);
        int[] tones = {0xFFFFFFFF, 0xFFFFF6B0, 0xFFFFC93C, 0xFFF2602C};
        for (int i = 0; i < 31 * 31; i++) {
            double x = i % 31 - 15;
            double y = i / 31 - 15;
            double turn = (Math.atan2(y, x) / Math.TAU + 1) * 9 % 1;
            double reach = 7.5 + 7.5 * Math.abs(turn * 2 - 1);
            double d = Math.hypot(x, y) / reach;
            if (d < 1) {
                p.set(i % 31, i / 31, tones[Math.min(3, (int) (d * d * 4.4))]);
            }
        }
        return p;
    }

    /** Strips of paper cut into tufts: the lower half of a band is darker, and the tufts end unevenly. */
    private static int fringe(int band, int tuft, int along) {
        int argb = PAPER[Math.floorMod(band, PAPER.length)];
        boolean shade = along % 2 == 0 && Math.floorMod(tuft, 3) != 0;
        return shade ? Colors.mix(argb, 0xFF3A1450, 0.34) : along % 2 == 1 && Math.floorMod(tuft, 5) == 0
                ? Colors.mix(argb, Colors.WHITE, 0.35) : argb;
    }

    // ---- roses

    static final int[] ROSE = Pix.ramp(0xD21E3C, 9);
    static final int[] CANE = Pix.ramp(0x3E6B34, 7);
    /** Petals from the heart of the bloom to its rim. The pivot is the foot; the outside is +z. */
    static final PixelModel[] PETALS = {petal(7, 9, 0.02), petal(9, 10, 0.08), petal(11, 11, 0), petal(13, 12, 0.06),
        petal(14, 12, -0.04)};
    static final PixelModel LEAF = KillModels.LEAF.open();
    static final PixelModel FALLEN = KillModels.PETAL.open();
    /** A small rose that is only half open: five petals lie around it and their lips wind into the middle. */
    static final PixelModel ROSELET = PixelModel.of(7, 7, 7, 3.5, 0, 3.5, (x, y, z) -> {
        double r = Math.hypot(x - 3, z - 3);
        if (r > (y == 0 ? 1.5 : y == 1 ? 2.4 : y == 6 ? 2.3 : 3.3)) {
            return 0;
        }
        if (y == 0) {
            return CANE[3];
        }
        double turn = (Math.atan2(z - 3, x - 3) / Math.TAU + 1) * 5 % 5;
        if (y >= 5) {
            return ROSE[r < 0.5 ? 1 : ((int) (turn / 2.5 + r * 1.1)) % 2 == 0 ? 7 : 3];
        }
        double fold = turn % 1;
        return ROSE[fold < 0.2 ? 2 : y == 4 ? 7 : y < 3 ? 4 : 5];
    });

    /** A petal is a shallow bowl whose lip rolls outwards. */
    private static PixelModel petal(int w, int h, double light) {
        int[][] depth = new int[w][h];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                double v = (y + 0.5) / h;
                double u = (x + 0.5 - w / 2.0) / (w / 2.0);
                double wide = Math.pow(Math.sin(Math.PI * (0.1 + 0.62 * v)), 0.8) - (y == h - 1 ? 0.22 : 0);
                double notch = y == h - 1 && Math.abs(u) < 0.14 ? 1 : 0;
                double bowl = 2.6 * Math.sin(Math.PI * Math.min(1, v * 1.05)) - 1.8 * u * u + Math.max(0, v - 0.8) * 9;
                depth[x][y] = Math.abs(u) > wide || notch > 0 ? -1 : Math.clamp((int) Math.round(bowl + 1), 0, 5);
            }
        }
        return PixelModel.of(w, h, 6, w / 2.0, 0, 1, (x, y, z) -> {
            int at = depth[x][y];
            if (at < 0) {
                return 0;
            }
            // Steps between neighbours are filled, so that the bowl has no holes.
            int low = at;
            for (int[] d : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                int nx = x + d[0];
                int ny = y + d[1];
                if (nx >= 0 && ny >= 0 && nx < w && ny < h && depth[nx][ny] >= 0) {
                    low = Math.min(low, depth[nx][ny] + 1);
                }
            }
            if (z > at || z < Math.min(low, at)) {
                return 0;
            }
            double v = (double) y / (h - 1);
            boolean edge = y == h - 1 || x == 0 || x == w - 1 || depth[x - 1][y] < 0 || depth[x + 1][y] < 0;
            double tone = 0.2 + light + 0.46 * Math.floor(v * 5) / 5;
            return Pix.tone(ROSE, edge && v > 0.45 ? tone + 0.24 : tone);
        }).open();
    }

    // ---- butterflies

    static final int WING_PIECES = 11;
    private static final int WING_W = 37;
    private static final int WING_H = 46;
    /** The right wing in pieces that fit together. The pivot is its root; PIECE_X and PIECE_Y are their middles. */
    static final PixelModel[] WING = new PixelModel[WING_PIECES];
    static final double[] PIECE_X = new double[WING_PIECES];
    static final double[] PIECE_Y = new double[WING_PIECES];
    private static final double ROOT = 22;
    static final PixelModel INSECT = PixelModel.of(4, 25, 4, 2, 13, 2, (x, y, z) -> {
        double r = Math.hypot(x - 1.5, z - 1.5);
        double wide = y > 20 ? 2.2 : y == 20 ? 0.8 : y > 13 ? 2.2 : y > 3 ? 1.6 : 0.8;
        if (r > wide) {
            return 0;
        }
        return y > 20 ? y == 22 && z == 3 && x != 1 && x != 2 ? 0xFFBFE8FF : 0xFF2B2342 : y > 13 ? 0xFF3A3158 + y % 2 * 0x141218
                : y % 3 == 0 ? 0xFF7C6FA8 : 0xFF2B2342;
    });
    /** The shell it comes out of, one half: jade with a belt of gold dots. The other half is its mirror image. */
    static final PixelModel SHELL = PixelModel.of(6, 27, 12, 0, 0, 6, (x, y, z) -> {
        double v = (y + 0.5) / 27;
        double wide = 5.9 * Math.pow(Math.sin(Math.PI * Math.min(1, 0.08 + v * 0.93)), 0.62) * (0.72 + 0.36 * v);
        double r = Math.hypot(x + 0.5, z - 5.5);
        if (r > wide || r < wide - 1.7) {
            return 0;
        }
        double a = Math.atan2(z - 5.5, x + 0.5);
        if (y == 18 && Math.floorMod((int) Math.round(a * 4), 2) == 0 || y == 24 && z % 3 == 0) {
            return 0xFFFFD35A;
        }
        double seam = x == 0 ? -0.2 : 0;
        return Pix.tone(KillModels.JADE, 0.5 + 0.18 * Math.cos(a - 0.8) + (y < 17 && y % 4 == 0 ? -0.16 : 0) + seam + 0.12 * v);
    });

    static {
        Pix wing = wing();
        // Where the wing breaks: every pixel belongs to the nearest of these points.
        double[][] seeds = {{8, 28}, {17, 33}, {27, 39}, {32, 34}, {24, 28}, {14, 24}, {7, 16}, {15, 17}, {23, 15}, {13, 9},
            {21, 7}};
        for (int k = 0; k < WING_PIECES; k++) {
            Pix part = new Pix(WING_W, WING_H);
            double sx = 0;
            double sy = 0;
            int n = 0;
            for (int i = 0; i < wing.c.length; i++) {
                int x = i % WING_W;
                int y = WING_H - 1 - i / WING_W;
                int best = 0;
                double least = 1e9;
                for (int j = 0; j < seeds.length; j++) {
                    double d = Math.hypot(x - seeds[j][0], y - seeds[j][1]) + 2.5 * Noise.flat(x / 2.5 + j * 9, y / 2.5, 860);
                    if (d < least) {
                        least = d;
                        best = j;
                    }
                }
                if (best == k && wing.c[i] != 0) {
                    part.c[i] = wing.c[i];
                    sx += x;
                    sy += y;
                    n++;
                }
            }
            WING[k] = PixelModel.card(part, 0, ROOT);
            PIECE_X[k] = sx / n;
            PIECE_Y[k] = sy / n - ROOT;
        }
    }

    /** Closed curve through some points, so that a wing needs only a few. */
    private static double[][] curve(double[][] p) {
        double[][] out = new double[p.length * 6][];
        for (int i = 0; i < out.length; i++) {
            int k = i / 6;
            double t = i % 6 / 6.0;
            double[] a = p[(k + p.length - 1) % p.length];
            double[] b = p[k];
            double[] c = p[(k + 1) % p.length];
            double[] d = p[(k + 2) % p.length];
            out[i] = new double[2];
            for (int n = 0; n < 2; n++) {
                out[i][n] = 0.5 * (2 * b[n] + (c[n] - a[n]) * t + (2 * a[n] - 5 * b[n] + 4 * c[n] - d[n]) * t * t
                        + (3 * b[n] - a[n] - 3 * c[n] + d[n]) * t * t * t);
            }
        }
        return out;
    }

    /** Both parts of the right wing: blue that lights up towards the middle, dark veins and a dark rim with pale spots. */
    private static Pix wing() {
        double[][] fore = curve(new double[][] {{0, 22}, {4, 28}, {12, 36}, {22, 42}, {31, 44}, {35.5, 42}, {35, 36},
            {31, 29}, {25, 23}, {14, 20.5}, {4, 20}});
        double[][] hind = curve(new double[][] {{0, 21}, {10, 21.5}, {22, 21}, {28, 17}, {28.5, 11}, {25, 6}, {21.5, 5},
            {20.5, 1}, {18.5, 0.5}, {17, 5}, {12, 5}, {6, 9}, {2, 15}});
        Pix p = new Pix(WING_W, WING_H);
        paint(p, hind, 10, 7, false);
        paint(p, fore, 9, 8, true);
        return p;
    }

    private static void paint(Pix p, double[][] shape, int veins, double dots, boolean front) {
        int[] blue = {0xFF16205E, 0xFF1E3A9C, 0xFF2560D8, 0xFF2F8CF6, 0xFF58BDFF, 0xFFA5E6FF};
        int[] rim = {0xFF0E0B22, 0xFF1B1738};
        double[] along = new double[shape.length + 1];
        for (int i = 0; i < shape.length; i++) {
            double[] n = shape[(i + 1) % shape.length];
            along[i + 1] = along[i] + Math.hypot(n[0] - shape[i][0], n[1] - shape[i][1]);
        }
        for (int i = 0; i < p.c.length; i++) {
            double x = i % p.w + 0.5;
            double y = p.h - i / p.w - 0.5;
            if (!Pix.inside(shape, x, y)) {
                continue;
            }
            double edge = 1e9;
            double where = 0;
            for (int k = 0; k < shape.length; k++) {
                double d = Math.hypot(x - shape[k][0], y - shape[k][1]);
                if (d < edge) {
                    edge = d;
                    where = along[k];
                }
            }
            double fromRoot = Math.hypot(x, y - ROOT);
            double angle = Math.atan2(y - ROOT, x + 3);
            // The side towards the head and the root itself have only a thin rim.
            double thick = Math.clamp((fromRoot - 8) * 0.26, 0.9, front ? 5.6 : 4.8);
            double vein = Math.abs((angle * veins / 1.6 % 1 + 1) % 1 - 0.5) * 1.6 / veins * fromRoot;
            int argb;
            if (edge < thick) {
                double beat = (where / dots % 1 + 1) % 1;
                boolean dot = thick > 3.4 && edge > 1.5 && edge < 3.2 && beat > 0.3 && beat < 0.62;
                argb = dot ? front ? 0xFFF4F0FF : 0xFFFFB24A : rim[edge < 1.1 ? 0 : 1];
            } else {
                double lit = 0.14 + fromRoot / 30 + 0.16 * Math.sin(fromRoot * 0.33 + 0.6) - (edge - thick < 1.2 ? 0.26 : 0)
                        + (front ? 0 : 0.06);
                argb = vein < 0.52 && fromRoot > 5 ? blue[Math.clamp((int) (lit * 6) - 2, 0, 5)]
                        : blue[Math.clamp((int) (lit * 6), 0, 5)];
            }
            p.c[i] = argb;
        }
    }

    // ---- bats

    static final int SWARM = 190;
    /** Where each bat of the swarm flies while together they are one great bat: across and up from its middle, in blocks. */
    static final double[] SWARM_X = new double[SWARM];
    static final double[] SWARM_Y = new double[SWARM];

    static {
        double[][] wing = {{0.18, 0.34}, {0.55, 0.62}, {0.98, 1.12}, {1.5, 0.98}, {1.98, 0.42}, {1.9, -0.16}, {1.62, 0.12},
            {1.4, -0.42}, {1.12, -0.06}, {0.86, -0.56}, {0.6, -0.16}, {0.2, -0.42}};
        double[][] trunk = {{0, -0.86}, {0.2, -0.62}, {0.3, -0.1}, {0.24, 0.34}, {0.3, 0.52}, {0.34, 0.72}, {0.38, 1.18},
            {0.18, 0.94}, {0, 0.92}};
        int n = 0;
        for (int i = 0; n < SWARM; i++) {
            boolean body = n % 19 < 6;
            double x = (body ? 0.4 : 2) * fraction(i * 0.7548776662);
            double y = -0.9 + 2.1 * fraction(i * 0.5698402910);
            if (Pix.inside(body ? trunk : wing, x, y)) {
                SWARM_X[n] = n % 2 == 0 ? x : -x;
                SWARM_Y[n++] = y;
            }
        }
    }

    private static double fraction(double value) {
        return value - Math.floor(value);
    }
}
