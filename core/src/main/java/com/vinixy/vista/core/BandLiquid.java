package com.vinixy.vista.core;

import com.vinixy.vista.core.Headgear.Place;

/** Blue chrome that flows around the head and drips. */
final class BandLiquid implements Piece {
    private static final double U = Voxels.UNIT;
    /** The way around the head in units: four flat sides, each with a round corner after it. */
    private static final double FLAT = 16;
    /** The upper edge is straight, only the lower one flows. */
    private static final double TOP = -13.35;
    private static final double BEND = 3;
    private static final double SIDE = FLAT + BEND;
    /** Where the middle of the back is, from 0 to 1 once around from the right end of the forehead. */
    private static final double BACK = 0.605;
    private static final int STRAIGHT = 12;
    private static final int CORNER = 4;
    private static final int COLUMNS = 4 * (STRAIGHT + CORNER);
    private static final int ROWS = 11;
    /** The picture of what the metal sees, and how often it goes around the head. */
    private static final int W = 256;
    private static final int H = 400;
    private static final int TURNS = 3;
    /** Where the lower edge runs down: place around the head, how far, and seconds between two drops or 0 for none. */
    private static final double[][] RUNS = {{0.3026, 1.0, 6.4}, {0.4254, 1.4, 7.9}, {0.5351, 1.1, 9.1}, {0.6754, 0.7, 0}, {0.7851, 1.3, 7.1},
        {0.9079, 1.0, 8.3}};
    /** The colours on the band from the sky down to the ground, each with the height at which it is reached. */
    private static final double[] HEIGHTS = {0, 0.08, 0.17, 0.21, 0.28, 0.36, 0.43, 0.475, 0.492, 0.506, 0.535, 0.60, 0.69, 0.79, 0.88, 1};
    private static final int[] SKY = {0xFF081C58, 0xFF1148BC, 0xFF4B9BF8, 0xFF8CCBFF, 0xFF2C74E0, 0xFF2468DA, 0xFF62AEFF, 0xFFD8F2FF, 0xFFFFFFFF, 0xFF02050F,
        0xFF030818, 0xFF0A2A7C, 0xFF1244B4, 0xFF2468DC, 0xFF4B9BF8, 0xFF0A2268};
    /** The part of a drop's time in which it still hangs. */
    private static final double HANGS = 0.6;
    private static final double[][] BEAD = {{0, 0}, {0.43, -0.9}, {0.89, -0.45}, {0.995, 0.1}, {0.76, 0.65}, {0, 1}};

    /** For every row of the band: its height, how round it is and how much of the lower edge's way it goes along. */
    private static final double[][] ACROSS = new double[ROWS][];

    static {
        for (int j = 1; j < ROWS; j++) {
            double f = ((j - 1) / (ROWS - 2.0) - 0.5) * Math.PI;
            double y = Math.sin(f);
            ACROSS[j] = new double[] {y, Math.pow(Math.max(0, Math.cos(f)), 0.9), smooth(-0.6, 1, y)};
        }
    }

    private final Region room;
    private final Region hot;
    /** The band has a calmer picture of its own with soft steps. */
    private final Region sky;
    private final Region skyHot;
    /** Which rows of the pictures have light in them. */
    private final boolean[] lit = new boolean[H];
    private final boolean[] skyLit = new boolean[H];
    private final Place tied = new Place(0, -11.6 * U, 0).pitch(-0.07);
    private final Net band = new Net(COLUMNS, ROWS, true, false);
    private final Net knot = new Net(9, 20, false, true);
    private final Net[] tails = {new Net(22, 8, false, true), new Net(22, 8, false, true)};
    private final Net drop = new Net(6, 6, false, true);
    private final double[] fill = new double[RUNS.length];
    private final double[] p = new double[3];
    private double clock;
    /** Time for all that flows, which is faster in a run. */
    private double t;
    private double view;
    private double downY;
    private double downZ;

    private BandLiquid(Dye dye, Paper paper) {
        int[] tones = {0xFF02050F, 0xFF06112F, 0xFF0A2470, 0xFF1148BC, 0xFF3A8CF8, 0xFFA6DCFF, 0xFFF6FCFF};
        if (!dye.own()) {
            for (int i = 0; i < tones.length; i++) {
                tones[i] = dye.over(tones[i]);
            }
        }
        // Twice next to each other, as a quad may lie across the end.
        Pix art = new Pix(W * 2, H);
        Pix light = new Pix(W * 2, H);
        for (int i = 0; i < art.c.length; i++) {
            int k = world(Math.TAU * (i % W + 0.5) / W, (i / (W * 2) + 0.5) / H);
            art.c[i] = tones[k];
            light.c[i] = k < 5 ? 0xFF000000 : tones[k];
            lit[i / (W * 2)] |= k >= 5;
        }
        room = paper.sheet(art, W);
        hot = paper.sheet(light, W);
        art = new Pix(W, H);
        light = new Pix(W, H);
        for (int i = 0; i < art.c.length; i++) {
            int argb = sky(Math.TAU * (i % (W / 2) + 0.5) / (W / 2), (i / W + 0.5) / H);
            double much = smooth(0.25, 0.8, Colors.light(argb));
            art.c[i] = dye.own() ? argb : dye.over(argb);
            light.c[i] = Colors.mix(0xFF000000, art.c[i], much);
            skyLit[i / W] |= much > 0.2;
        }
        sky = paper.sheet(art, W);
        skyHot = paper.sheet(light, W);
    }

    static Piece make(Dye dye, Paper paper) {
        return new BandLiquid(dye, paper);
    }

    /** A bright sky above a hard dark line, and a ground that throws some light back. The result is a tone. */
    private static int world(double u, double v) {
        double line = 0.6 + 0.03 * Math.sin(u * 2 + 0.6) + 0.02 * Math.sin(u * 5 + 2);
        // Where the sky is brightest wanders, so that the white runs thin and swells again.
        double sun = Math.pow(0.5 + 0.5 * Math.sin(u + 0.4 * Math.sin(u * 2)), 2);
        double wave = 0.02 * Math.sin(u * 3 + 1) + 0.015 * Math.sin(u * 4 - 1);
        if (v < line) {
            double s = line - v;
            // A second, thinner light lies along the upper side of every wave.
            double top = Math.abs(v - 0.27 - wave) - 0.045 * sun;
            return s < 0.012 + 0.03 * sun ? 6 : s < 0.035 + 0.06 * sun ? 5 : top < 0 ? 6 : top < 0.02 ? 5 : top < 0.05 ? 4
                    : s < 0.07 + 0.06 * sun + wave ? 4 : s < 0.2 + 2 * wave ? 3 : v > 0.27 ? 2 : v > 0.13 ? 3 : 2;
        }
        double g = (v - line) / (1 - line);
        return g < 0.2 + wave ? 0 : g < 0.32 + wave ? 1 : g < 0.46 + 2 * wave ? 2 : g < 0.62 + 2 * wave ? 3 : g < 0.69 ? 4 : g < 0.74 ? 5
                : g < 0.86 ? 3 : 2;
    }

    /** The same world in soft steps and with a level horizon, for the long lines on the band. */
    private static int sky(double u, double v) {
        double y = v + 0.012 * Math.sin(u) + 0.006 * Math.sin(u * 2 + 1);
        int i = 1;
        while (i < HEIGHTS.length - 1 && y > HEIGHTS[i]) {
            i++;
        }
        int color = Colors.mix(SKY[i - 1], SKY[i], (y - HEIGHTS[i - 1]) / (HEIGHTS[i] - HEIGHTS[i - 1]));
        // The sky is darker in one direction, so that the light travels around the head.
        return y < 0.5 ? Colors.mix(color, 0xFF1148BC, 0.4 - 0.4 * Math.sin(u + 0.5)) : color;
    }

    private static double smooth(double from, double to, double x) {
        double k = Math.clamp((x - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** From 0 to 1 again and again, once in so many seconds. Drops fall no faster when the player runs. */
    private double turn(double seconds, double from) {
        double k = clock / seconds + from;
        return k - Math.floor(k);
    }

    /** How full the place is that a drop comes from. It springs back when the drop lets go. */
    private static double filled(double k, double seconds) {
        double free = (k - HANGS) * seconds;
        return 0.3 + 0.7 * (free < 0 ? smooth(0, HANGS, k) : Math.exp(-5 * free) * Math.cos(9 * free));
    }

    private static double column(int i) {
        int k = i % (STRAIGHT + CORNER);
        double s = k <= STRAIGHT ? k * FLAT / STRAIGHT : FLAT + (k - STRAIGHT) * BEND / CORNER;
        return (i / (STRAIGHT + CORNER) * SIDE + s) / (4 * SIDE);
    }

    /** Puts a point of the ring into p: a is once around, out is how far it stands out, y is down. */
    private void ring(double a, double out, double y) {
        double way = (a - Math.floor(a)) * 4 * SIDE;
        int side = Math.min(3, (int) (way / SIDE));
        double s = way - side * SIDE;
        double turn = Math.clamp((s - FLAT) / BEND, 0, 1) * Math.PI / 2;
        // The corners of a hat layer reach further out than its sides.
        double corner = Math.sin(turn * 2);
        double r = 1.1 + 0.4 * corner * corner + out;
        double x = Math.min(s, FLAT) - 8 + r * Math.sin(turn);
        double z = -8 - r * Math.cos(turn);
        for (int i = 0; i < side; i++) {
            double k = x;
            x = -z;
            z = k;
        }
        p[0] = x * U;
        p[1] = (y + 11.6) * U;
        p[2] = z * U;
        tied.at(p);
    }

    /** How far the lower edge has run down at a place, in units. */
    private double run(double a) {
        double low = 0;
        for (int i = 0; i < RUNS.length; i++) {
            double d = Math.abs(a - RUNS[i][0]);
            d = Math.min(d, 1 - d) * 4 * SIDE / 2.1;
            low += d > 3 ? 0 : RUNS[i][1] * fill[i] * Math.exp(-d * d);
        }
        return low;
    }

    /** Broad slow waves, of which the forehead shows one or two. From 0 to 1. */
    private double swell(double a) {
        double r = Math.TAU * a;
        return 0.5 + 0.38 * Math.sin(5 * r - 0.75 * t + 0.6 * Math.sin(r + 0.3 * t)) + 0.12 * Math.sin(3 * r + 0.5 * t);
    }

    private static double lowerEdge(double swell) {
        return -9.35 + 0.5 * swell;
    }

    private void band() {
        for (int i = 0; i < RUNS.length; i++) {
            double each = RUNS[i][2];
            fill[i] = each > 0 ? filled(turn(each, i * 0.37), each) : 0.65 + 0.35 * Math.sin(0.9 * t + i * 2.3);
        }
        for (int i = 0; i <= COLUMNS; i++) {
            double a = column(i);
            double swell = swell(a);
            double high = 0.55 + 0.65 * swell + 0.4 * LivingBands.near(a, BACK, 0.09);
            double half = (lowerEdge(swell) - TOP) / 2;
            double middle = TOP + half;
            double low = run(a);
            // Moves the crest up and down, and the horizon with it.
            double lean = 0.29 * Math.sin(4 * Math.TAU * a - 0.6 * t + 0.7 * Math.sin(Math.TAU * a - 0.25 * t));
            for (int j = 1; j < ROWS; j++) {
                double[] row = ACROSS[j];
                ring(a, row[1] * (high + lean * row[0] + 0.3 * row[2] * low), middle + row[0] * half + row[2] * low);
                band.put(i, j, p);
            }
            // Both rims end at the skin, so that no gap shows from above.
            ring(a, -1.1, middle - half + 0.15);
            band.put(i, 0, p);
            ring(a, -1.1, middle + half - 0.15);
            band.put(i, ROWS, p);
            for (int j = 0; j <= ROWS; j++) {
                band.u[i * (ROWS + 1) + j] = TURNS * a - 0.05 * t + view;
            }
        }
        band.face();
        band.mirror(0, 1, 0, 0.49);
    }

    /** Where cloth would be tied the metal turns around itself. */
    private void knot() {
        for (int i = 0; i <= 9; i++) {
            double far = i / 9.0;
            for (int j = 0; j <= 20; j++) {
                double r = -Math.TAU * j / 20;
                double arm = Math.sin(2 * r + 3.6 * far - 1.1 * t);
                double lift = Math.sqrt(Math.max(0, 1 - far * far)) * (1.9 + 0.65 * arm * smooth(0.1, 0.7, far));
                double wide = 2.6 + 0.15 * Math.sin(3 * r + 0.8 * t);
                p[0] = Math.cos(r) * far * wide * U;
                p[1] = (-11.3 + Math.sin(r) * far * wide) * U;
                p[2] = (9.6 + lift) * U;
                knot.put(i, j, p);
                knot.u[i * 21 + j] = 0.25 * arm - 0.05 * t + view;
            }
        }
        knot.face();
        knot.mirror(0, 1, 0, 0.49);
    }

    /** The ends run out of the knot, thin on their way and thick again at the tip. Leaves the tip in p. */
    private void tail(Motion.Pose pose, Net net, int hand, double full) {
        double length = ((hand > 0 ? 17.5 : 13.5) + 1.2 * full) * U;
        double wave = pose.time * 2.6 + pose.run * 9 + (hand > 0 ? 0 : 1.9);
        // The same wind that moves cloth ends, but metal is heavier.
        double wind = 0.32 + 0.7 * pose.speed * pose.speed + 0.6 * pose.swayZ + 0.9 * pose.fall;
        double angle = Math.clamp(wind - pose.nod, 0.3, 2.3);
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double high = 0.012 + 0.034 * pose.speed + 0.02 * pose.air;
        for (int i = 0; i <= 22; i++) {
            // Closer together at the tip, which is round.
            double k = 1 - Math.pow(1 - i / 22.0, 1.5);
            double off = high * k * Math.sin(wave - k * 4.5);
            double twist = (0.15 + 0.35 * pose.speed) * k * Math.sin(wave * 0.7 - k * 2.6);
            double cx = hand * (0.02 + 0.10 * k) + pose.swayX * 1.1 * k + high * 0.5 * k * Math.sin(wave * 0.8 - k * 3);
            double cy = -10.6 * U + k * length * cos - off * sin + pose.swayY * 0.5 * k;
            double cz = 9.9 * U + k * length * sin + off * cos;
            double tip = Math.max(0, (k - 0.95) / 0.05);
            double wide = smooth(-0.12, 0.12, k) * (1.85 - 1.45 * Math.pow(k, 0.75) + (0.2 + 0.25 * full) * smooth(0.8, 0.94, k)
                    + 0.22 * (1 - 0.6 * k) * Math.sin(k * 13 - 2.1 * t + hand)) * Math.sqrt(Math.max(0, 1 - tip * tip)) * U;
            double flat = wide * (0.55 + 0.4 * k);
            for (int j = 0; j <= 8; j++) {
                double f = Math.TAU * j / 8;
                double x = Math.cos(f) * wide;
                double z = -Math.sin(f) * flat;
                double turned = x * Math.sin(twist) + z * Math.cos(twist);
                p[0] = cx + x * Math.cos(twist) - z * Math.sin(twist);
                p[1] = cy - turned * sin;
                p[2] = cz + turned * cos;
                net.put(i, j, p);
                net.u[i * 9 + j] = 1.1 * k - 0.16 * t + view + (hand > 0 ? 0 : 0.4);
            }
        }
        net.face();
        net.mirror(1, 0, 0, 0.49);
    }

    /** A drop below the place in p. It swells, draws a neck, lets go, falls and is gone at the shoulders. */
    private void drip(Layers on, double k, double seconds, double size, double room, double back) {
        double free = (k - HANGS) * seconds;
        double end = Math.sqrt(room / 85);
        // Nobody sees it on its way back up.
        double fell = free < 0 ? 0 : Math.min(85 * free * free, room) * (1 - smooth(end + 0.05, end + 0.9, free));
        double r = size * (free < 0 ? smooth(0.05, HANGS * 0.8, k) : 1 - smooth(end * 0.8, end, free));
        double hang = -0.2 * size + 1.9 * size * Math.pow(smooth(HANGS * 0.6, HANGS, k), 2);
        double at = hang * (1 - smooth(end + 0.05, end + 0.9, free)) + fell;
        double neck = free < 0 ? 0.24 * r : 0;
        double top = Math.min(at - r, free < 0 ? -0.4 : at - r * (1.9 - 0.9 * smooth(0, 0.18, free)));
        double x = p[0];
        double y = p[1];
        double z = p[2] + back * fell * U;
        for (int i = 0; i <= 6; i++) {
            double[] b = BEAD[Math.max(0, i - 1)];
            double way = i == 0 ? top : i == 1 ? (top + at - 0.9 * r) / 2 : at + b[1] * r;
            double wide = i == 0 ? neck * 1.5 : i == 1 ? free < 0 ? neck : 0.3 * r : Math.max(neck * (i < 4 ? 1 : 0), b[0] * r);
            for (int j = 0; j <= 6; j++) {
                double f = Math.TAU * j / 6;
                p[0] = x + Math.cos(f) * wide * U;
                p[1] = y + (way * downY + Math.sin(f) * wide * downZ) * U;
                p[2] = z + (way * downZ - Math.sin(f) * wide * downY) * U;
                drop.put(i, j, p);
                drop.u[i * 7 + j] = 0.25 + 0.05 * i;
            }
        }
        drop.face();
        drop.mirror(0.35, 0.87, 0.35, 0.19);
        show(drop, on);
    }

    @Override
    public void draw(Motion.Pose pose, Layers on) {
        clock = pose.time;
        t = pose.time + pose.run;
        // What metal shows slides over it when the viewer walks around it.
        double x = on.soft().beside(1, 0);
        double z = on.soft().beside(0, 1);
        double both = on.soft().beside(Math.sqrt(0.5), Math.sqrt(0.5));
        view = Math.atan2(2 * both * both - 1, x * x - z * z) / Math.TAU;
        downY = Math.cos(pose.nod);
        downZ = -Math.sin(pose.nod);
        band();
        band.draw(on.solid(), sky, Colors.WHITE, 0.55F, null);
        band.draw(on.shine(), skyHot, 0x60FFFFFF, 0, skyLit);
        knot();
        show(knot, on);
        for (int i = 0; i < 2; i++) {
            double each = i == 0 ? 5.3 : 6.7;
            double k = turn(each, i * 0.45);
            tail(pose, tails[i], i == 0 ? 1 : -1, filled(k, each));
            show(tails[i], on);
            tails[i].middle(22, p);
            drip(on, k, each, 0.85, 11, 0.7 * pose.speed);
        }
        for (int i = 0; i < RUNS.length; i++) {
            double[] run = RUNS[i];
            if (run[2] > 0) {
                ring(run[0], 0.45, lowerEdge(swell(run[0])) + run[1] * fill[i]);
                drip(on, turn(run[2], i * 0.37), run[2], 0.85, 8, 0.7 * pose.speed);
            }
        }
    }

    private void show(Net net, Layers on) {
        net.draw(on.solid(), room, Colors.WHITE, 0.55F, null);
        net.draw(on.shine(), hot, 0x60FFFFFF, 0, lit);
    }

    /** A net of points that forms a skin. It may close to a ring along or across. */
    private static final class Net {
        /** The colour of what blue metal reflects. */
        private static final int METAL = 0x9CC8FF;
        private final int along;
        private final int across;
        private final boolean ring;
        private final boolean tube;
        private final double[] at;
        private final double[] n;
        /** The place in the picture. u may be any number, as the picture has no end that way. */
        final double[] u;
        private final double[] v;

        Net(int along, int across, boolean ring, boolean tube) {
            this.along = along;
            this.across = across;
            this.ring = ring;
            this.tube = tube;
            int count = (along + 1) * (across + 1);
            at = new double[count * 3];
            n = new double[count * 3];
            u = new double[count];
            v = new double[count];
        }

        void put(int i, int j, double[] p) {
            System.arraycopy(p, 0, at, (i * (across + 1) + j) * 3, 3);
        }

        void middle(int i, double[] p) {
            System.arraycopy(at, i * (across + 1) * 3, p, 0, 3);
        }

        private int spot(int i, int j) {
            int a = ring ? (i + along) % along : Math.clamp(i, 0, along);
            int b = tube ? (j + across) % across : Math.clamp(j, 0, across);
            return (a * (across + 1) + b) * 3;
        }

        /** Finds out where the skin faces from the points around each point. */
        void face() {
            for (int i = 0; i <= along; i++) {
                for (int j = 0; j <= across; j++) {
                    int a = spot(i + 1, j);
                    int b = spot(i - 1, j);
                    int c = spot(i, j + 1);
                    int d = spot(i, j - 1);
                    double ax = at[a] - at[b];
                    double ay = at[a + 1] - at[b + 1];
                    double az = at[a + 2] - at[b + 2];
                    double bx = at[c] - at[d];
                    double by = at[c + 1] - at[d + 1];
                    double bz = at[c + 2] - at[d + 2];
                    double x = by * az - bz * ay;
                    double y = bz * ax - bx * az;
                    double z = bx * ay - by * ax;
                    double l = Math.sqrt(x * x + y * y + z * z);
                    int k = (i * (across + 1) + j) * 3;
                    n[k] = l < 1e-9 ? 0 : x / l;
                    n[k + 1] = l < 1e-9 ? 1 : y / l;
                    n[k + 2] = l < 1e-9 ? 0 : z / l;
                }
            }
            if (tube) {
                tip(0, 1);
                tip(along, along - 1);
            }
        }

        /** At a tip all points around are in one place. It faces the way that the next ring does all in all. */
        private void tip(int i, int next) {
            if (Math.hypot(at[spot(i, 0)] - at[spot(i, across / 2)], at[spot(i, 0) + 1] - at[spot(i, across / 2) + 1]) > 1e-6) {
                return;
            }
            double x = 0;
            double y = 0;
            double z = 0;
            for (int j = 0; j < across; j++) {
                int k = spot(next, j);
                x += n[k];
                y += n[k + 1];
                z += n[k + 2];
            }
            double l = Math.sqrt(x * x + y * y + z * z);
            for (int j = 0; j <= across && l > 1e-6; j++) {
                int k = (i * (across + 1) + j) * 3;
                n[k] = x / l;
                n[k + 1] = y / l;
                n[k + 2] = z / l;
            }
        }

        /** Looks up what each point shows: the sky where it faces against this direction, the ground along it. */
        void mirror(double x, double y, double z, double much) {
            for (int i = 0; i < v.length; i++) {
                v[i] = 0.5 + much * Math.asin(Math.clamp(n[i * 3] * x + n[i * 3 + 1] * y + n[i * 3 + 2] * z, -1, 1)) * 2 / Math.PI;
            }
        }

        /** only tells which rows of the picture are worth drawing, or is null for all. */
        void draw(Brush brush, Region art, int argb, float polish, boolean[] only) {
            int next = across + 1;
            for (int i = 0; i < along; i++) {
                for (int j = 0; j < across; j++) {
                    int k = i * next + j;
                    if (only != null && !any(only, k, next)) {
                        continue;
                    }
                    double from = Math.floor(Math.min(Math.min(u[k], u[k + 1]), Math.min(u[k + next], u[k + next + 1])));
                    corner(brush, art, argb, polish, k, from);
                    corner(brush, art, argb, polish, k + 1, from);
                    corner(brush, art, argb, polish, k + next + 1, from);
                    corner(brush, art, argb, polish, k + next, from);
                }
            }
        }

        private boolean any(boolean[] rows, int k, int next) {
            double low = Math.min(Math.min(v[k], v[k + 1]), Math.min(v[k + next], v[k + next + 1]));
            double high = Math.max(Math.max(v[k], v[k + 1]), Math.max(v[k + next], v[k + next + 1]));
            for (int y = (int) (low * rows.length); y <= high * rows.length && y < rows.length; y++) {
                if (rows[y]) {
                    return true;
                }
            }
            return false;
        }

        private void corner(Brush brush, Region art, int argb, float polish, int k, double from) {
            if (polish > 0) {
                brush.polished(polish, METAL);
            }
            brush.smooth(at[k * 3], at[k * 3 + 1], at[k * 3 + 2], art.u((u[k] - from) / 2), art.v(v[k]), argb,
                    n[k * 3], n[k * 3 + 1], n[k * 3 + 2]);
        }
    }
}
