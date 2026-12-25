package com.vinixy.vista.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntToDoubleFunction;

/** Capes: one cloth that hangs from a collar, folds and ripples, with a painted picture on it that can move. */
final class Capes {
    /** Size of the picture. A pixel is about 1/70 block. */
    static final int W = 48;
    static final int H = 72;
    /** The pixels next to the middle, where one half ends and its mirror image begins. */
    private static final double MIDDLE = W / 2.0;

    /** The shape of the lower end. */
    private enum Hem { STRAIGHT, SWALLOW, TORN, SCALLOP, POINT, BURNT, WINGED, CONTACTS, TUFTS }

    /** What the roll around the neck is made of. */
    private enum Stuff { ROLL, ROPE, FUR, CHAIN, PLATES, BEADS }

    /** Paints the outside of the cloth, and what glows on it, for one moment. The light starts out empty. */
    private interface Picture {
        void paint(Pix cloth, Pix light, double time);
    }

    /** The collar: its back part, the cord to the front, their colours, and the sign on the clasp. */
    private record Neck(Stuff back, Stuff front, int[] cloth, int[] metal, int[] gem, String... sign) {
    }

    private record Design(Hem hem, int[] trim, int[] lining, Neck neck, boolean moves, Picture picture) {
    }

    private Capes() {
    }

    /** wind is how far the cloth waves by itself, from 0 to 1. */
    static Piece make(Visuals.Cape kind, Dye dye, double wind, Paper paper) {
        return new Cloth(switch (kind) {
            case SUNRISE -> sunrise(dye);
            case GALAXY -> galaxy(dye);
            case FLAME -> flame(dye);
            case OCEAN -> ocean(dye);
            case BLOSSOM -> blossom(dye);
            case AURORA -> aurora(dye);
            case MOON -> moon(dye);
            case DRAGON -> dragon(dye);
            case SKULL -> skull(dye);
            case SWORDS -> swords(dye);
            case HEARTS -> hearts(dye);
            case CIRCUIT -> circuit(dye);
            case STORM -> storm(dye);
            case RUNES -> runes(dye);
            case ROYAL -> royal(dye);
            case CHECKER -> checker(dye);
            case STRIPES, NONE -> stripes(dye);
            default -> throw new IllegalArgumentException(kind + " is not made of cloth");
        }, wind, paper);
    }

    // The cloth itself

    /** Bends the pictures along the joints and hangs folds into them. */
    private static final class Cloth implements Piece {
        /** How many pixels stay flat together. */
        private static final int ACROSS = 2;
        private static final int DOWN = 3;
        private static final int COLUMNS = W / ACROSS;
        private static final int ROWS = H / DOWN;
        private static final double THICK = 0.014;
        /** Behind the jacket layer of a skin, which ends at 0.141. */
        private static final double BACK = 0.147;

        private final Design design;
        private final Pix over = new Pix(W, H);
        private final boolean[] cut = new boolean[W * H];
        private final Sheet outside;
        private final Sheet inside;
        private final Sheet light;
        private final Collar collar;
        private final boolean[] filled = new boolean[COLUMNS * ROWS];
        private final boolean[] lit = new boolean[COLUMNS * ROWS];
        /** Sides of pixels at the border: x and y of both ends, then the pixel. */
        private final int[] border;
        /** For every row of pixels: its middle, the direction to the player's left, and the direction out of the cloth. */
        private final double[][] frame = new double[H + 1][9];
        private final double[] corners = new double[(COLUMNS + 1) * (ROWS + 1) * 3];
        private final int[] shade = new int[COLUMNS * ROWS];
        private final double wind;
        private double wander;
        private double ripple;
        private double wave;
        /** Waves that run down the cloth in the wind. */
        private double gust;

        Cloth(Design design, double wind, Paper paper) {
            this.design = design;
            this.wind = wind;
            for (int i = 0; i < cut.length; i++) {
                cut[i] = gone(design.hem, i % W, i / W);
            }
            int[] edge = edges();
            trim(edge);
            Pix front = new Pix(W, H);
            Pix glow = new Pix(W, H);
            paint(front, glow, 0);
            outside = paper.sheet(front, ACROSS);
            inside = paper.sheet(lining(edge), ACROSS);
            light = design.moves ? paper.sheet(glow, ACROSS) : null;
            border = border();
            for (int i = 0; i < W * H; i++) {
                filled[i / W / DOWN * COLUMNS + i % W / ACROSS] |= !cut[i];
            }
            collar = new Collar(design.neck, paper);
        }

        @Override
        public Pix picture() {
            return outside.art;
        }

        /** How far every pixel is from the sides and the hem, counted up to 4. */
        private int[] edges() {
            int[] out = new int[W * H];
            for (int i = 0; i < out.length; i++) {
                double best = 4;
                for (int j = 0; j < 11 * 11; j++) {
                    int dx = j % 11 - 5;
                    int dy = j / 11 - 5;
                    int x = i % W + dx;
                    int y = i / W + dy;
                    if (y >= 0 && (x < 0 || x >= W || y >= H || cut[y * W + x])) {
                        best = Math.min(best, Math.sqrt(dx * dx + dy * dy) - 0.99);
                    }
                }
                out[i] = cut[i] ? -1 : (int) best;
            }
            return out;
        }

        /** A sewn border: dark seam, bright cord with stitches, dark cord, and its shadow on the cloth. */
        private void trim(int[] edge) {
            int[] r = design.trim;
            for (int i = 0; i < edge.length; i++) {
                int x = i % W;
                int y = i / W;
                boolean stitch = (x + y) % 4 == 0;
                over.c[i] = r == null ? edge[i] == 0 ? 0x90000000 : 0 : switch (edge[i]) {
                    case 0 -> r[stitch ? 1 : 2];
                    case 1 -> r[stitch ? 7 : (x + y) % 4 == 1 ? 6 : 5];
                    case 2 -> r[stitch ? 3 : 1];
                    case 3 -> 0x58080410;
                    default -> 0;
                };
            }
        }

        private Pix lining(int[] edge) {
            Pix p = new Pix(W, H);
            int[] r = design.lining;
            for (int i = 0; i < edge.length; i++) {
                int x = i % W;
                int y = i / W;
                // Small woven diamonds, darker towards the shoulders.
                int d = Math.abs(x % 8 - 4) + Math.abs(y % 8 - 4);
                double tone = 0.3 + 0.35 * y / H + (d == 4 ? 0.14 : d == 0 ? 0.24 : 0) + 0.08 * (Noise.at(i, 77) - 0.5);
                p.c[i] = cut[i] ? 0 : edge[i] == 0 ? r[0] : edge[i] == 1 && design.trim != null ? design.trim[3]
                        : edge[i] == 2 ? r[1] : Pix.tone(r, tone);
            }
            return p;
        }

        private void paint(Pix front, Pix glow, double time) {
            Arrays.fill(glow.c, 0);
            design.picture.paint(front, glow, time);
            for (int i = 0; i < front.c.length; i++) {
                int top = over.c[i];
                front.c[i] = cut[i] ? 0 : Colors.mix(front.c[i], top, (top >>> 24) / 255.0) | 0xFF000000;
                if (cut[i] || top >>> 24 == 255) {
                    glow.c[i] = 0;
                }
            }
        }

        @Override
        public void repaint(double time, Paper paper) {
            if (light == null) {
                return;
            }
            paint(outside.art, light.art, time);
            paper.paint(outside);
            paper.paint(light);
            Arrays.fill(lit, false);
            for (int i = 0; i < W * H; i++) {
                lit[i / W / DOWN * COLUMNS + i % W / ACROSS] |= light.art.c[i] >>> 24 > 2;
            }
        }

        private int[] border() {
            int[] out = new int[W * H];
            int n = 0;
            for (int i = 0; i < W * H; i++) {
                int x = i % W;
                int y = i / W;
                for (int side = 0; side < 4 && !cut[i]; side++) {
                    int dx = side == 0 ? 1 : side == 1 ? -1 : 0;
                    int dy = side == 2 ? 1 : side == 3 ? -1 : 0;
                    if (outside.art.solid(x + dx, y + dy)) {
                        continue;
                    }
                    out = n + 5 > out.length ? Arrays.copyOf(out, n * 2) : out;
                    // Going around the pixel the same way on each side keeps every side facing outwards.
                    out[n++] = x + (side == 0 || side == 2 ? 1 : 0);
                    out[n++] = y + (side == 1 || side == 2 ? 1 : 0);
                    out[n++] = x + (side == 0 || side == 3 ? 1 : 0);
                    out[n++] = y + (side == 0 || side == 2 ? 1 : 0);
                    out[n++] = i;
                }
            }
            return Arrays.copyOf(out, n);
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            hang(pose);
            faces(on.solid(), outside, filled, THICK, false);
            faces(on.solid(), inside, filled, 0, true);
            rims(on.solid());
            collar.draw(on);
            if (light != null) {
                faces(on.shine(), light, lit, THICK + 0.005, false);
            }
        }

        /** Works out where every corner of the cloth is now. */
        private void hang(Motion.Pose pose) {
            wander = pose.time * 0.35;
            wave = pose.beat * 1.7;
            gust = pose.time * 3.1;
            ripple = 0.008 + 0.05 * pose.speed + 0.04 * pose.air;
            int last = pose.cape.length - 1;
            for (int row = 0; row <= H; row++) {
                double s = (double) row / H;
                double at = s * last;
                int i = Math.min(last - 1, (int) at);
                double[] f = frame[row];
                double length = 0;
                for (int k = 0; k < 3; k++) {
                    double b = pose.cape[i][k];
                    double c = pose.cape[i + 1][k];
                    double a = i > 0 ? pose.cape[i - 1][k] : 2 * b - c;
                    double d = i + 2 <= last ? pose.cape[i + 2][k] : 2 * c - b;
                    double t = at - i;
                    // A smooth curve through the joints, and its direction for the moment kept in the last three.
                    f[k] = b + 0.5 * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
                    f[6 + k] = 0.5 * (c - a + t * (2 * (2 * a - 5 * b + 4 * c - d) + 3 * t * (3 * (b - c) + d - a)));
                    length += f[6 + k] * f[6 + k];
                }
                length = Math.max(1e-6, Math.sqrt(length));
                double tx = f[6] / length;
                double ty = f[7] / length;
                double tz = f[8] / length;
                // Across the cloth. At the shoulders it is held level, further down it swings along.
                double free = Math.min(1, s * 1.6);
                tx *= 0.75 * free * free * (3 - 2 * free);
                double rest = Math.max(1e-6, Math.hypot(ty, tz)) / Math.sqrt(1 - Math.min(0.99, tx * tx));
                ty /= rest;
                tz /= rest;
                double flat = Math.sqrt(1 - tx * tx);
                f[3] = flat;
                f[4] = -tx * ty / flat;
                f[5] = -tx * tz / flat;
                f[6] = f[4] * tz - f[5] * ty;
                f[7] = f[5] * tx - f[3] * tz;
                f[8] = f[3] * ty - f[4] * tx;
                // Folds that open towards the player need room, and so does the head when the cape flies up.
                double head = Math.clamp((0.1 - f[1]) / 0.16, 0, 1);
                double wall = BACK + 0.135 * head * head * (3 - 2 * head) * Math.min(1, s * 6);
                f[2] = Math.max(f[2], wall) + Math.max(0, -f[8]) * (depth(s) + ripple);
            }
            double[] p = new double[3];
            for (int i = 0; i < corners.length / 3; i++) {
                place(i % (COLUMNS + 1) * ACROSS, i / (COLUMNS + 1) * DOWN, 0, p);
                System.arraycopy(p, 0, corners, i * 3, 3);
            }
            for (int i = 0; i < shade.length; i++) {
                double x = (i % COLUMNS + 0.5) * ACROSS;
                double y = (i / COLUMNS + 0.5) * DOWN;
                double deep = 0.5 - 0.5 * Math.cos(phase(2 * x / W - 1, y / H));
                // A few steps of shadow in the bottom of the folds.
                double slope = wind * Math.min(1, y / H * 1.5) * Math.max(0, Math.cos(gust(2 * x / W - 1, y / H)));
                int step = (int) Math.round(deep * Math.min(1, 0.25 + y / H) * 4 + slope * 1.6);
                shade[i] = 0xFF000000 | 0x010101 * (255 - step * 19);
            }
        }

        private static double depth(double s) {
            return 0.009 + 0.064 * Math.pow(s, 1.1);
        }

        private double phase(double u, double s) {
            return u * 10.4 + 0.9 * Math.sin(u * 3.3 + 1) + 0.7 * Math.sin(s * 2.6 + wander)
                    + 0.4 * u * s * Math.sin(wander * 0.7 + 2) + 0.5;
        }

        private double gust(double u, double s) {
            return s * 7.6 - gust + 0.8 * u + 0.5 * Math.sin(gust * 0.31 + u * 1.7);
        }

        /** Where a point of the picture is. x and y are pixels, out is how far it stands off the lining. */
        private void place(double x, int y, double out, double[] p) {
            double[] f = frame[y];
            double s = (double) y / H;
            double u = 2 * x / W - 1;
            double phase = phase(u, s);
            double fold = depth(s);
            double run = Math.sin(s * 9.5 - wave + u * 0.9);
            double off = fold * (0.5 + 0.5 * Math.cos(phase)) + ripple * s * (1 + run) * 0.5 + out;
            // Only ever outwards, so that the cloth never waves into the player.
            off += wind * 0.075 * Math.pow(s, 1.2) * (0.5 + 0.5 * Math.sin(gust(u, s)));
            double side = -u * (0.33 + 0.06 * s) + 0.22 * fold * Math.sin(phase) + wind * 0.025 * s * s * Math.sin(gust * 0.62 - s * 2.4);
            for (int k = 0; k < 3; k++) {
                p[k] = f[k] + f[3 + k] * side + f[6 + k] * off;
            }
        }

        private void faces(Brush brush, Sheet sheet, boolean[] which, double out, boolean back) {
            for (int i = 0; i < which.length; i++) {
                if (which[i]) {
                    int x = i % COLUMNS;
                    int y = i / COLUMNS;
                    int tint = sheet == light ? Colors.WHITE : shade[i];
                    corner(brush, sheet, x, y, out, tint);
                    corner(brush, sheet, back ? x + 1 : x, back ? y : y + 1, out, tint);
                    corner(brush, sheet, x + 1, y + 1, out, tint);
                    corner(brush, sheet, back ? x : x + 1, back ? y + 1 : y, out, tint);
                }
            }
        }

        private void corner(Brush brush, Sheet sheet, int column, int row, double out, int tint) {
            int at = (row * (COLUMNS + 1) + column) * 3;
            double[] f = frame[row * DOWN];
            brush.point(sheet, corners[at] + f[6] * out, corners[at + 1] + f[7] * out, corners[at + 2] + f[8] * out,
                    (double) column / COLUMNS, (double) row / ROWS, tint);
        }

        /** The thickness of the cloth at its outline, in the colour of the pixels there. */
        private void rims(Brush brush) {
            double[] p = new double[3];
            for (int i = 0; i < border.length; i += 5) {
                double u = (border[i + 4] % W + 0.5) / W;
                double v = (border[i + 4] / W + 0.5) / H;
                for (int c = 0; c < 4; c++) {
                    int end = c == 1 || c == 2 ? 2 : 0;
                    place(border[i + end], border[i + end + 1], c < 2 ? 0 : THICK, p);
                    brush.point(outside, p[0], p[1], p[2], u, v, 0xFFD8D8D8);
                }
            }
        }
    }

    /** Whether the cloth has already ended at this pixel. */
    private static boolean gone(Hem hem, int x, int y) {
        double a = Math.abs(x + 0.5 - MIDDLE);
        double end = switch (hem) {
            case STRAIGHT -> a > 23 ? 2 : a > 22 ? 1 : 0;
            case SWALLOW -> a > 14 ? (a - 14) * 0.5 : (14 - a) * 1.15;
            case TORN -> {
                double rip = 2.5 * Noise.at(x / 2, 61);
                double[][] rips = {{7, 9, 2.6}, {15, 16, 2.4}, {24.5, 7, 3}, {32, 13, 2.2}, {41, 10, 2.8}};
                for (double[] r : rips) {
                    rip = Math.max(rip, r[1] * (1 - Math.abs(x + 0.5 - r[0]) / r[2]));
                }
                yield Math.hypot(x - 36.5, (y - 58) * 0.6) < 1.6 || Math.hypot(x - 11, (y - 55) * 0.6) < 1.1 ? H : rip;
            }
            case SCALLOP -> 4 - 4 * Math.sqrt(1 - Math.pow((x % 8 - 3.5) / 4.2, 2));
            case POINT -> a * 0.45;
            case BURNT -> 7 * Math.pow(Math.abs(Math.sin(x * 0.21 + 0.7) * Math.cos(x * 0.09 + 2)), 0.7)
                    + 1.5 * Noise.at(x / 2, 62);
            case WINGED -> 9 * Math.pow(Math.sin(Math.PI * ((x + 0.5) % 12) / 12), 0.7);
            case CONTACTS -> x % 6 == 5 || x < 2 || x > 44 ? 6 : 0;
            case TUFTS -> 2.6 * Noise.at(x / 2, 63) + (x % 2 == 0 ? 0.6 : 0);
        };
        return y + 0.5 > H - end;
    }

    // The collar

    /** A roll that lies around the neck, with a clasp in front and a stud where it holds the cloth on each side. */
    private static final class Collar {
        /** Half of the way around the neck: x, y, z and radius in cubes of 1/64 block, from the back to the front. */
        private static final double[][] WAY = {{0, 3.4, 12.6, 3.6}, {14, 3.2, 12.6, 3.5}, {19.5, 1.6, 11, 3.1},
            {20, 0.2, 5, 1.9}, {20, 0.2, -4, 1.9}, {17, 1.8, -10.6, 2.4}, {9, 5.4, -11.2, 2.5}, {0, 8.4, -11.4, 2.5}};
        /** Studs and clasp, in pixels of 1/64 block. */
        private static final int CLASP = 13;
        private static final int STUD = 7;

        private final Neck neck;
        private final Voxels roll;
        private final Sheet clasp;
        private final Sheet stud;

        Collar(Neck neck, Paper paper) {
            this.neck = neck;
            roll = Voxels.of(-26, -6, -16, 26, 14, 20, this::fill);
            clasp = paper.sheet(clasp(), CLASP);
            Pix small = new Pix(STUD, STUD);
            medal(small, STUD / 2.0, neck.metal);
            small.disc(STUD / 2.0, STUD / 2.0, 1.6, neck.gem[3]);
            small.set(2, 2, neck.gem[7]);
            small.set(3, 2, neck.gem[5]);
            small.set(2, 3, neck.gem[5]);
            stud = paper.sheet(small, STUD);
        }

        private static void medal(Pix p, double r, int[] metal) {
            for (int i = 0; i < p.c.length; i++) {
                double x = i % p.w + 0.5 - r;
                double y = i / p.w + 0.5 - r;
                double d = Math.hypot(x, y);
                if (d <= r) {
                    // The ring is lit from the upper left, the plate inside it the other way around.
                    double lit = -(x + y) / r;
                    double tone = d > r - 1 ? 1.5 + lit : d > r - 2.2 ? 4.5 + 2.4 * lit : 2.2 - lit;
                    p.c[i] = metal[Math.clamp((int) tone, 0, 7)];
                }
            }
        }

        private Pix clasp() {
            Pix p = new Pix(CLASP, CLASP);
            medal(p, CLASP / 2.0, neck.metal);
            int left = (CLASP - neck.sign[0].length()) / 2;
            int top = (CLASP - neck.sign.length) / 2;
            p.stamp(left, top, "01234567", neck.gem, neck.sign);
            return p;
        }

        private int fill(double x, double y, double z) {
            double ax = Math.abs(x);
            // Nothing inside the body and the arms.
            if (y > 0 && Math.abs(z) < 9 || ax < 15 && Math.abs(z) < 8 || y > 8 && z > 0 || z > 18) {
                return 0;
            }
            double best = 1e9;
            double along = 0;
            double before = 0;
            double r = 1;
            double[] o = new double[3];
            for (int i = 0; i + 1 < WAY.length; i++) {
                double[] a = WAY[i];
                double[] b = WAY[i + 1];
                double dx = b[0] - a[0];
                double dy = b[1] - a[1];
                double dz = b[2] - a[2];
                double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
                double t = Math.clamp(((ax - a[0]) * dx + (y - a[1]) * dy + (z - a[2]) * dz) / length / length, 0, 1);
                double ox = ax - a[0] - dx * t;
                double oy = y - a[1] - dy * t;
                double oz = z - a[2] - dz * t;
                double d = Math.sqrt(ox * ox + oy * oy + oz * oz);
                double radius = a[3] + (b[3] - a[3]) * t;
                if (d - radius < best) {
                    best = d - radius;
                    along = before + length * t;
                    r = radius;
                    o[0] = ox;
                    o[1] = oy;
                    o[2] = oz;
                }
                before += length;
            }
            boolean back = along < 24;
            return stuff(back ? neck.back : neck.front, back, best, r, along, x, y, z, o);
        }

        private int stuff(Stuff stuff, boolean back, double off, double r, double along, double x, double y, double z,
                          double[] o) {
            // Which way around the roll, measured from the top towards the outside.
            double turn = Math.atan2(back ? o[2] : -o[2], -o[1]);
            double lit = 0.52 - 0.34 * o[1] / r + 0.12 * (back ? o[2] : -o[2]) / r;
            int seed = (int) Math.floor(x) * 31 + (int) Math.floor(y) * 7 + (int) Math.floor(z);
            double grain = 0.12 * (Noise.at(seed, 71) - 0.5);
            switch (stuff) {
                case ROLL -> {
                    double wind = Math.floorMod((int) Math.floor(along - turn * 2.2), 7);
                    if (off > 0) {
                        return 0;
                    }
                    return wind == 0 ? neck.cloth[1] : wind == 1 ? Pix.tone(neck.cloth, lit + 0.2)
                            : Pix.tone(neck.cloth, lit + grain);
                }
                case ROPE -> {
                    double wind = Math.floorMod((int) Math.floor(along - turn * 1.6), 4);
                    return off > (wind == 0 ? -0.8 : -0.1) ? 0 : wind == 0 ? neck.metal[1]
                            : Pix.tone(neck.metal, lit + 0.1 * (wind - 2) + grain);
                }
                case FUR -> {
                    double lock = Noise.at((int) Math.floor(along / 2) * 13 + (int) Math.floor(turn * 1.8), 72);
                    if (off > (back ? 0.9 : 0.4) * (lock * 2 - 1) + 0.2) {
                        return 0;
                    }
                    return Pix.tone(neck.cloth, lit + 0.18 + 0.3 * (lock - 0.5) + grain);
                }
                case CHAIN -> {
                    double step = along % 8;
                    boolean flat = step < 4;
                    double level = Math.hypot(o[0], o[2]);
                    double across = flat ? Math.abs(o[1]) : level;
                    double other = flat ? level : Math.abs(o[1]);
                    double part = flat ? step : step - 4;
                    boolean solid = other < 1.1 && across < 2.3 && (across > 1 || part < 1 || part >= 3.4);
                    return solid || other < 1.1 && across < 1.1 && !flat ? Pix.tone(neck.metal, lit + 0.12 + grain) : 0;
                }
                case PLATES -> {
                    double part = along % 9;
                    if (off > (part < 1 ? -0.9 : 0)) {
                        return 0;
                    }
                    boolean rivet = back && part >= 4 && part < 6 && Math.abs(turn - 1.3) < 0.36;
                    return part < 1 ? neck.metal[0] : rivet ? neck.gem[part < 5 ? 6 : 4]
                            : Pix.tone(neck.metal, lit + (part < 2 ? 0.22 : part > 8 ? -0.18 : 0) + grain * 0.6);
                }
                default -> {
                    double part = along % 5 - 2.5;
                    double bead = Math.sqrt(Math.max(0, 6.25 - part * part)) / 2.5;
                    double d = off + r;
                    return d > Math.min(r, 2.7) * bead ? 0 : Pix.tone(neck.gem, lit + 0.1 - part * 0.06);
                }
            }
        }

        void draw(Piece.Layers on) {
            // Half as big as usual cubes, and a hair away from the body.
            roll.draw(on.solid(), p -> {
                p[0] *= 0.5;
                p[1] = p[1] * 0.5 - 0.001;
                p[2] = p[2] * 0.5 + Math.signum(p[2]) * 0.007;
            });
            clasp.draw(on.solid(), 0.03, Colors.WHITE, (x, y, depth, out) -> {
                out[0] = (x - CLASP / 2.0) / 64;
                out[1] = 0.135 + (y - CLASP / 2.0) / 64;
                out[2] = -0.226 - depth;
            });
            for (int side = -1; side <= 1; side += 2) {
                double middle = side * 0.265;
                stud.draw(on.solid(), 0.026, Colors.WHITE, (x, y, depth, out) -> {
                    out[0] = middle - (x - STUD / 2.0) / 64;
                    out[1] = 0.055 + (y - STUD / 2.0) / 64;
                    out[2] = 0.263 + depth;
                });
            }
        }
    }

    // Brushes for the pictures

    private static int[] opaque(int... rgb) {
        for (int i = 0; i < rgb.length; i++) {
            rgb[i] |= 0xFF000000;
        }
        return rgb;
    }

    /** A tone from a list. Where two tones meet they mix in a checkered row, which looks softer without blurring. */
    private static int band(int[] tones, double t, int x, int y) {
        return Pix.tone(tones, t + ((x + y & 1) == 0 ? 0.2 : -0.2) / tones.length);
    }

    /** A colour with an amount of light, for the glowing layer. */
    private static int glow(int argb, double amount) {
        return (int) (255 * Math.clamp(amount, 0, 1)) << 24 | argb & 0xFFFFFF;
    }

    /** Adds light to a pixel of the glowing layer, but never takes any away. */
    private static void shine(Pix g, int x, int y, int argb, double amount) {
        if (amount * 255 > g.get(x, y) >>> 24) {
            g.set(x, y, glow(argb, amount));
        }
    }

    private static void blend(Pix p, int x, int y, int argb, double amount) {
        if (p.get(x, y) != 0) {
            p.set(x, y, Colors.mix(p.get(x, y), argb | 0xFF000000, amount));
        }
    }

    private static void copy(Pix from, Pix to) {
        System.arraycopy(from.c, 0, to.c, 0, to.c.length);
    }

    /** Left half and its mirror image. The last letter of each row is next to the middle. */
    private static void mirrored(Pix p, int top, String keys, int[] colors, String... rows) {
        for (int j = 0; j < rows.length; j++) {
            String row = rows[j];
            p.stamp(W / 2 - row.length(), top + j, keys, colors, row);
            p.stamp(W / 2, top + j, keys, colors, new StringBuilder(row).reverse().toString());
        }
    }

    /** Land in front of the sky: a lit upper edge and slopes that get darker or lighter with their direction. */
    private static void land(Pix p, IntToDoubleFunction top, int[] tones, int salt) {
        for (int x = 0; x < p.w; x++) {
            double y0 = top.applyAsDouble(x);
            double slope = top.applyAsDouble(x + 1) - top.applyAsDouble(x - 1);
            for (int y = (int) Math.ceil(y0); y < p.h; y++) {
                double k = y - y0;
                double clump = Noise.at(x / 3 + (y / 2) * 61, salt) - 0.5;
                p.set(x, y, k < 1 ? tones[tones.length - 1]
                        : band(tones, 0.72 - k * 0.035 - slope * 0.12 + clump * 0.22, x, y));
            }
        }
    }

    /** A pine with drooping tiers, lit on its left side. */
    private static void pine(Pix p, int x, int base, int height, int[] tones) {
        for (int i = 0; i < height; i++) {
            int y = base - height + i;
            double half = i < 2 ? 0.4 : 0.4 + i * 0.2 + (i % 4) * 0.55;
            for (int dx = (int) -half; dx <= half; dx++) {
                p.set(x + dx, y, tones[dx < -half + 1 && half > 1 ? 2 : dx > half - 1.2 || i % 4 == 0 ? 0 : 1]);
            }
        }
    }

    /** A heap of cloud with a flat base, every bump lit from above. */
    private static void cloud(Pix p, double x, double base, double width, double height, int[] tones, int salt) {
        int bumps = Math.max(3, (int) (width / 4));
        for (int px = (int) x - 4; px < x + width + 4; px++) {
            double top = 0;
            double side = 0;
            for (int i = 0; i < bumps; i++) {
                double t = (i + 0.5) / bumps;
                double r = height * (0.4 + 0.6 * Math.sin(Math.PI * t)) * (0.72 + 0.4 * Noise.at(i, salt));
                double dx = (px + 0.5 - x - t * width) / Math.max(2, r * 0.8);
                double h = Math.abs(dx) < 1 ? r * Math.sqrt(1 - dx * dx) : 0;
                if (h > top) {
                    top = h;
                    side = dx;
                }
            }
            for (int y = (int) Math.round(base - top); y < base; y++) {
                double k = (y + 0.5 - base + top) / height;
                p.set(px, y, y == Math.round(base - top) ? tones[tones.length - 1]
                        : band(tones, 0.95 - k * 0.8 - side * 0.18, px, y));
            }
        }
    }

    /** Little stars at fixed places that twinkle one after the other. */
    private static void stars(Pix c, Pix g, double t, int count, int bottom, int salt, int color) {
        for (int i = 0; i < count; i++) {
            int x = 3 + (int) (Noise.at(i, salt) * (W - 6));
            int y = 7 + (int) (Noise.at(i, salt + 1) * (bottom - 7));
            double size = Noise.at(i, salt + 2);
            double shine = 0.5 + 0.5 * Math.sin(t * (0.8 + size * 2) + i * 2.4);
            blend(c, x, y, color, 0.45 + 0.5 * shine);
            g.set(x, y, glow(color, 0.2 + 0.6 * shine));
            if (size > 0.8) {
                for (int k = 0; k < 4; k++) {
                    int dx = k == 0 ? 1 : k == 1 ? -1 : 0;
                    int dy = k == 2 ? 1 : k == 3 ? -1 : 0;
                    blend(c, x + dx, y + dy, color, 0.15 + 0.45 * shine);
                    g.set(x + dx, y + dy, glow(color, 0.5 * shine * shine));
                    if (shine > 0.8) {
                        blend(c, x + 2 * dx, y + 2 * dy, color, 0.3);
                    }
                }
            }
        }
    }

    /** Distance for things that should look round: the cape hangs a little longer than its picture, and folds narrow it. */
    private static double round(double dx, double dy) {
        return Math.hypot(dx * 0.87, dy);
    }

    private static double pulse(double t, double at, double width) {
        double d = (t - at) / width;
        return Math.exp(-d * d);
    }

    // The pictures

    /** The sun comes up behind mountains and glitters on a lake between dark hills. */
    private static Design sunrise(Dye dye) {
        int[] m = dye.main(0x87408C, 8);
        int[] warm = opaque(0xD8546C, 0xEE7556, 0xF89A4C, 0xFFC263, 0xFFE296);
        int[] sun = opaque(0xEE7A34, 0xFBA046, 0xFFC765, 0xFFE592, 0xFFF8CE);
        int[] puffs = {m[4], Colors.mix(m[5], warm[0], 0.5), warm[1], warm[3], sun[3]};
        int[] far = {m[3], Colors.mix(m[4], warm[0], 0.2), Colors.mix(m[4], warm[0], 0.55), warm[2]};
        int[] middle = {m[1], m[2], m[3], Colors.mix(m[4], warm[1], 0.6)};
        int[] near = {Colors.mix(m[0], 0xFF0C1024, 0.35), m[0], m[1], m[3]};
        int[] trees = {near[0], m[0], m[2]};
        Picture picture = (c, g, t) -> {
            double top = 32.5 - 1.5 * Math.sin(t * 0.3);
            for (int i = 0; i < W * 52; i++) {
                int x = i % W;
                int y = i / W;
                double dx = x + 0.5 - MIDDLE;
                double dy = y + 0.5 - top;
                double d = round(dx, dy);
                double heat = 0.62 * y / 46 + 0.52 * (1 - d / 40);
                boolean ray = Math.floorMod((int) Math.floor((Math.atan2(dy, dx) / Math.TAU + t * 0.01) * 20), 2) == 0;
                if (d > 12.5 && ray) {
                    heat += 0.075;
                    g.set(x, y, glow(warm[3], 0.1 * Math.max(0, 1 - d / 34)));
                }
                c.set(x, y, heat > 0.52 ? band(warm, (heat - 0.52) / 0.5, x, y) : band(m, 0.1 + heat * 1.25, x, y));
                if (d < 10.5) {
                    // Bands of haze cut through its lower half.
                    boolean haze = dy > 1 && dy < 9 && Math.floorMod((int) Math.floor(dy), 3) == 0;
                    c.set(x, y, haze ? sun[0] : band(sun, 0.98 - (dy + 10) / 25 - (d > 9.4 ? 0.12 : 0), x, y));
                    g.set(x, y, glow(warm[1], 0.36));
                } else if (d < 12.5) {
                    c.set(x, y, warm[1]);
                    g.set(x, y, glow(warm[1], 0.25));
                }
            }
            cloud(c, 31 + 3 * Math.sin(t * 0.09), 23, 17, 4.5, puffs, 21);
            cloud(c, -4 + 3 * Math.sin(t * 0.07 + 1), 33, 15, 4, puffs, 22);
            cloud(c, 2 + 4 * Math.sin(t * 0.05 + 2), 14, 14, 3.5, puffs, 23);
            cloud(c, 34 + 3 * Math.sin(t * 0.06), 39, 16, 3, puffs, 24);
            for (int i = 0; i < 3; i++) {
                int bx = 25 + i * 5 + (int) (2 * Math.sin(t * 0.4 + i));
                int by = 15 - i % 2 * 3;
                int flap = (int) (t * 3 + i * 1.7) % 2;
                c.stamp(bx, by - 1, "#", near, flap == 0 ? "#...#" : ".....", flap == 0 ? ".#.#." : "##.##", "..#..");
            }
            land(c, x -> 45 - 9 * Math.max(0, 1 - Math.abs(x - 9) / 9.0) - 7 * Math.max(0, 1 - Math.abs(x - 39) / 11.0)
                    - 2 * Noise.smooth(x / 4.0, 99, 31), far, 32);
            land(c, x -> 46.5 - 4 * Noise.smooth(x / 9.0, 99, 33) + 2.4 * Math.cos((x - 24) / 9.0), middle, 34);
            // The lake mirrors the sky; its lights wander.
            for (int y = 48; y < 58; y++) {
                for (int x = 0; x < W; x++) {
                    double path = Math.abs(x + 0.5 - MIDDLE) / (3.2 + (y - 48) * 0.75);
                    double wave = Noise.at(x / 3 + y * 17 + (int) (t * 3 + y * 0.7) * 131, 35);
                    boolean spark = wave > (y % 2 == 0 ? 0.34 : 0.8) + path * 0.36;
                    c.set(x, y, spark ? sun[path < 0.6 ? 4 : 3] : band(warm, 0.62 - path * 0.16 - (y - 48) * 0.03, x, y));
                    if (spark) {
                        g.set(x, y, glow(warm[1], 0.5));
                    } else if (path > 2.1) {
                        c.set(x, y, band(m, 0.72 - (y - 48) * 0.03, x, y));
                    }
                }
            }
            land(c, x -> 55.5 + 5.5 * Math.sin((x + 7) / 12.5) * (x < 25 ? 1 : 0.7) - (x > 34 ? 3 : 0), near, 36);
            pine(c, 7, 57, 14, trees);
            pine(c, 12, 60, 11, trees);
            pine(c, 38, 58, 16, trees);
            pine(c, 43, 59, 12, trees);
            pine(c, 33, 60, 9, trees);
        };
        return new Design(Hem.STRAIGHT, Pix.ramp(0xE3A63F, 8), Pix.ramp(0xD9713F, 8),
                new Neck(Stuff.ROPE, Stuff.ROPE, m, Pix.ramp(0xE3A63F, 8), Pix.ramp(0xFF8A3C, 8),
                        "...6...", ".6.7.6.", "..777..", "6777776", "..777..", ".6.7.6.", "...6..."), true, picture);
    }

    /** A spiral that turns slowly, a planet with a ring, and stars that twinkle. */
    private static Design galaxy(Dye dye) {
        int[] m = dye.main(0x4A3BA8, 10);
        int[] arms = {m[2], m[4], Colors.mix(m[5], 0xFFC04BD0, 0.45), 0xFFE066C8, 0xFFFF9AC0, 0xFFFFCFB4, 0xFFFFF3DC};
        int[] planet = opaque(0x17394F, 0x1E6E7C, 0x36A79B, 0x7BDDB6, 0xD2F7D0);
        int[] ring = opaque(0x8A5A3A, 0xD79B52, 0xFFDF9A);
        Pix sky = new Pix(W, H);
        for (int i = 0; i < sky.c.length; i++) {
            int x = i % W;
            int y = i / W;
            double gas = Noise.cloud(x * 0.075 + y * 0.03, y * 0.075, 41);
            double pink = Noise.cloud(x * 0.09 + 30, y * 0.06 - x * 0.03 + 9, 42);
            int base = band(m, 0.02 + gas * 0.5, x, y);
            sky.c[i] = pink > 0.6 ? Colors.mix(base, 0xFFB04BC8, 0.35) : pink < 0.36 ? Colors.mix(base, 0xFF2A8FC0, 0.3)
                    : base;
        }
        Picture picture = (c, g, t) -> {
            copy(sky, c);
            stars(c, g, t, 34, H - 4, 43, 0xFFDCE6FF);
            for (int i = 0; i < W * H; i++) {
                int x = i % W;
                int y = i / W;
                double dx = x + 0.5 - MIDDLE;
                double dy = y + 0.5 - 32;
                double ax = (dx * 0.88 + dy * 0.47) / 1.15;
                double ay = (dy * 0.88 - dx * 0.47) / 0.74;
                double r = Math.hypot(ax, ay);
                if (r > 27) {
                    continue;
                }
                double arm = 0.5 + 0.5 * Math.cos(2 * Math.atan2(ay, ax) - 5.2 * Math.log(r / 4 + 0.35) + t * 0.55);
                double dust = Noise.at(x / 2 + y / 2 * 47, 44);
                double v = Math.exp(-r / 19) * (0.08 + 1.1 * Math.pow(arm, 1.7)) + 0.9 * Math.exp(-r * r / 14)
                        + (dust - 0.5) * 0.12;
                if (v > 0.2) {
                    double tone = (v - 0.2) / 0.85;
                    c.set(x, y, band(arms, tone, x, y));
                    g.set(x, y, glow(Pix.tone(arms, tone), 0.06 + 0.34 * tone));
                } else if (v < 0.1 && r < 20) {
                    blend(c, x, y, 0xFF05030F, 0.35);
                }
            }
            // The ring goes behind the planet and in front of it again.
            for (int i = 0; i < 21 * 15; i++) {
                int x = 27 + i % 21;
                int y = 49 + i / 21;
                double dx = x + 0.5 - 37;
                double dy = y + 0.5 - 56.5;
                double d = Math.hypot(dx, dy);
                double tilt = dy + dx * 0.32;
                double band = Math.hypot(dx * 0.95, tilt * 3.1);
                boolean front = tilt > 0;
                if (d < 5.2 && !(front && band > 7 && band < 9.6)) {
                    double lit = 0.62 - (dx * 0.5 + dy * 0.7) / 8 + 0.1 * Math.sin(dy * 1.9 + dx * 0.5);
                    c.set(x, y, d > 4.6 && dx + dy > 0 ? planet[0] : band(planet, lit, x, y));
                    g.set(x, y, 0);
                } else if (band > 7 && band < 9.6) {
                    c.set(x, y, ring[band > 8.8 ? 0 : band > 8 ? 2 : 1]);
                    g.set(x, y, glow(ring[1], 0.15));
                }
            }
            // Now and then something falls through the upper corner.
            double fall = t % 5.5;
            for (int k = 0; k < 9 && fall < 0.9; k++) {
                double at = fall * 42 - k;
                int x = (int) (44 - at);
                int y = (int) (9 + at * 0.55);
                blend(c, x, y, Colors.WHITE, 1 - k / 9.0);
                g.set(x, y, glow(0xFFBFE4FF, 0.9 - k / 10.0));
            }
        };
        return new Design(Hem.SWALLOW, Pix.ramp(0xA9B4DC, 8), dye.main(0x2D2470, 8),
                new Neck(Stuff.PLATES, Stuff.CHAIN, m, Pix.ramp(0xA9B4DC, 8), Pix.ramp(0xC05CE0, 8),
                        "...7...", "...6...", "..565..", "7667667", "..565..", "...6...", "...7..."), true, picture);
    }

    /** Tongues of fire climb over charred cloth whose cracks still glow. */
    private static Design flame(Dye dye) {
        int[] coal = opaque(0x120A0E, 0x1D1014, 0x2A1719, 0x3A201F, 0x4C2B26);
        int[] fire = dye.own() ? opaque(0x7E1414, 0xBF2A14, 0xEE5A1C, 0xFF9428, 0xFFCC4A, 0xFFF3B0)
                : new int[] {dye.main(0, 8)[1], dye.main(0, 8)[2], dye.main(0, 8)[4], dye.main(0, 8)[5], dye.main(0, 8)[6],
                        0xFFFFFBF0};
        Pix charred = new Pix(W, H);
        double[] crack = new double[W * H];
        for (int i = 0; i < crack.length; i++) {
            int x = i % W;
            int y = i / W;
            double first = 99;
            double second = 99;
            int cell = 0;
            // Plates of charcoal: the cracks run where two of them are equally close.
            for (int k = 0; k < 9; k++) {
                int cx = x / 8 + k % 3 - 1;
                int cy = y / 9 + k / 3 - 1;
                double d = Math.hypot(x + 0.5 - (cx + 0.15 + 0.7 * Noise.at(cx + cy * 97, 51)) * 8,
                        y + 0.5 - (cy + 0.15 + 0.7 * Noise.at(cx + cy * 97, 52)) * 9);
                if (d < first) {
                    second = first;
                    first = d;
                    cell = cx + cy * 97;
                } else {
                    second = Math.min(second, d);
                }
            }
            crack[i] = second - first;
            charred.c[i] = band(coal, 0.25 + 0.4 * Noise.at(cell, 53) + (crack[i] < 2.4 && crack[i] > 1.2 ? 0.2 : 0), x, y);
        }
        double[][] layers = {{4, 9, 56, 0.7}, {5, 7, 46, 0.95}, {5, 6.2, 36, 1.25}, {6, 5, 26, 1.6}, {6, 3.6, 17, 2}};
        Picture picture = (c, g, t) -> {
            copy(charred, c);
            for (int i = 0; i < crack.length; i++) {
                double heat = (i / W - 16) / 46.0 + 0.25 * Math.sin(t * 1.7 + i % W * 0.2 + i / W * 0.13);
                if (crack[i] < 1.2 && heat > 0.12) {
                    c.c[i] = Pix.tone(fire, Math.min(0.62, heat * 0.7));
                    g.c[i] = glow(fire[2], Math.min(0.6, heat * 0.6));
                }
            }
            for (int layer = 0; layer < layers.length; layer++) {
                double[] l = layers[layer];
                for (int k = 0; k <= l[0]; k++) {
                    double phase = Noise.at(k + layer * 20, 54) * 9;
                    double height = l[2] * (0.72 + 0.2 * Math.sin(t * 3.1 * l[3] + phase)
                            + 0.12 * Math.sin(t * 5.3 * l[3] + phase * 2)
                            + 0.25 * (Noise.at(k + layer * 20, 55) - 0.5));
                    double cx = (k + 0.25 + 0.5 * Noise.at(k + layer * 20, 56)) * W / (l[0] + 0.5) - 2;
                    tongue(c, g, cx, H, l[1], height, t * 4.5 * Math.sqrt(l[3]) + phase, fire[layer], layer);
                }
            }
            // Licks that broke off, and embers above them.
            for (int i = 0; i < 5; i++) {
                double life = (t * 0.55 + i * 0.2 + Noise.at(i, 57)) % 1;
                double x = 6 + 36 * Noise.at(i + (int) (t * 0.55 + i * 0.2 + Noise.at(i, 57)) * 7, 58);
                tongue(c, g, x + Math.sin(life * 5 + i) * 2, 36 - life * 24, 2.6 * (1 - life), 7 * (1 - life * 0.6),
                        t * 5 + i, fire[life < 0.4 ? 3 : 2], 2);
            }
            for (int i = 0; i < 16; i++) {
                double life = (t * (0.16 + 0.12 * Noise.at(i, 59)) + Noise.at(i, 60)) % 1;
                int x = (int) (3 + 42 * Noise.at(i, 61) + 3 * Math.sin(life * 9 + i));
                int y = (int) (56 - life * 50);
                c.set(x, y, fire[life < 0.35 ? 5 : life < 0.7 ? 3 : 2]);
                g.set(x, y, glow(fire[3], 0.9 * (1 - life)));
            }
        };
        return new Design(Hem.BURNT, null, Pix.ramp(dye.own() ? 0x8E2A1A : dye.color(), 8),
                new Neck(Stuff.PLATES, Stuff.PLATES, coal, Pix.ramp(0x5A4A4E, 8), dye.main(0xFF6A1E, 8),
                        "...5...", "..56...", "..565..", ".56765.", ".67776.", ".56765.", "..555.."), true, picture);
    }

    /** One flame, thickest a quarter of the way up, bending more towards its tip. */
    private static void tongue(Pix c, Pix g, double x, double base, double half, double height, double phase, int color,
            int layer) {
        for (int y = (int) (base - height); y < base && y < H; y++) {
            double k = (base - y - 0.5) / height;
            double bend = Math.sin(phase - k * 3.6) * 2.6 * k;
            double wide = half * Math.pow(1 - k, 0.8) * Math.min(1, 0.72 + k * 1.6);
            for (int px = (int) Math.floor(x + bend - wide); px <= x + bend + wide; px++) {
                if (Math.abs(px + 0.5 - x - bend) <= wide) {
                    c.set(px, y, color);
                    g.set(px, y, glow(color, 0.2 + 0.05 * layer));
                }
            }
        }
    }

    /** Waves roll by while a whale passes underneath, over a garden of coral. */
    private static Design ocean(Dye dye) {
        int[] m = dye.main(0x1F6FAE, 9);
        int[] sky = opaque(0xF6A98A, 0xFBC79E, 0xFFE2B8, 0xFFF3DA);
        int[] foam = opaque(0x9CD6DC, 0xCDEFEA, 0xF6FFFB);
        int[] back = opaque(0x0A1430, 0x24406C, 0x3C6496, 0x5C8CB8, 0x8CBAD6, 0xCFE4EA, 0xFFFFFF);
        int[] coral = opaque(0x7C1F4E, 0xC23A62, 0xF26A6E, 0xFFA98C);
        int[] weed = opaque(0x0D3B40, 0x17635A, 0x2F9470, 0x7CCB86);
        String[] whale = {"....########.........##.##", "..##3444433333###....#3#3#", ".#33444443333332##...#333#",
            "#3444433333333332##..#32#.", "#33#03333333322222#####2#.", "#56553333332222222222222#.",
                    ".#5656552222222111####1#..",
            "..#5656565#111####...##...", "...#######21#.............", ".........##1#.............",
                    "..........##.............."};
        Picture picture = (c, g, t) -> {
            for (int i = 0; i < W * 26; i++) {
                int x = i % W;
                int y = i / W;
                double d = Math.hypot(x + 0.5 - 34, y + 0.5 - 16);
                c.set(x, y, d < 4.5 ? 0xFFFFFBEA : band(sky, 0.15 + y / 26.0 * 0.6 + (d < 8 ? 0.25 : 0), x, y));
            }
            cloud(c, 4 + 2 * Math.sin(t * 0.1), 15, 16, 4, sky, 64);
            int flap = (int) (t * 2.2) % 3;
            c.stamp(20 + (int) (3 * Math.sin(t * 0.3)), 11, "#", back, flap == 0 ? "#...#" : ".....",
                    flap == 1 ? "##.##" : ".#.#.", "..#..");
            c.stamp(26 + (int) (3 * Math.sin(t * 0.3)), 14, "#", back, flap == 1 ? "#...#" : ".....",
                    flap == 2 ? "##.##" : ".#.#.", "..#..");
            swell(c, g, t, 21, 3.4, 15, -2.6, new int[] {m[4], m[5], m[6]}, foam);
            swell(c, g, t, 26, 4.4, 24, 3.4, new int[] {m[3], m[4], m[5]}, foam);
            // Under water: light falls in slanted beams that move with the waves above.
            for (int y = 29; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    double edge = 31.5 + 2.4 * wave(x + t * 5, 48);
                    if (y < edge) {
                        continue;
                    }
                    double depth = (y - 30) / 42.0;
                    double beam = Math.sin((x + y * 0.55) * 0.42 + Math.sin(t * 0.5) * 1.6)
                            + 0.6 * Math.sin((x + y * 0.55) * 0.23 - t * 0.6);
                    double light = beam > 0.75 ? 0.16 * (1 - depth) : 0;
                    c.set(x, y, y < edge + 1 ? foam[2] : y < edge + 2 ? foam[(x + (int) (t * 5)) % 3 == 0 ? 2 : 0]
                            : band(m, 0.66 - depth * 0.62 + light, x, y));
                    if (light > 0.03) {
                        g.set(x, y, glow(m[7], light * 1.4));
                    }
                }
            }
            double swim = (t * 3.2 + 44) % 92;
            int wx = (int) (60 - swim);
            int wy = 42 + (int) Math.round(1.6 * Math.sin(t * 0.8));
            whale(c, whale, wx, wy, t, back);
            for (int i = 0; i < 7; i++) {
                int fx = (int) ((t * 4.5 + 13 + i * 3.4) % 74) - 12;
                int fy = 60 + (i * 5) % 7 - 3 + (int) Math.round(Math.sin(t * 2 + i));
                c.stamp(fx, fy, "abc", coral, "b.cc.", "bbbca", "b.bb.");
            }
            garden(c, t, coral, weed, m);
            for (int i = 0; i < 9; i++) {
                double life = (t * (0.12 + 0.08 * Noise.at(i, 66)) + Noise.at(i, 67)) % 1;
                int x = (int) (4 + 40 * Noise.at(i, 68) + 1.5 * Math.sin(life * 14 + i));
                int y = (int) (68 - life * 34);
                c.set(x, y, foam[2]);
                g.set(x, y, glow(foam[1], 0.4));
                if (i % 3 == 0) {
                    c.set(x + 1, y, foam[0]);
                    c.set(x, y + 1, foam[0]);
                    c.set(x + 1, y + 1, m[4]);
                }
            }
        };
        return new Design(Hem.SCALLOP, Pix.ramp(0xE8E2C8, 8), dye.main(0x14506E, 8),
                new Neck(Stuff.BEADS, Stuff.ROPE, m, Pix.ramp(0xD8B878, 8), Pix.ramp(0xE9DDE6, 8),
                        "...6...", ".6.7.6.", ".67676.", "6767676", "5676765", ".56565.", "...5..."), true, picture);
    }

    /** From 0 to 1 with sharp crests and long hollows, repeating after "length" pixels. */
    private static double wave(double x, double length) {
        double k = Math.abs(Math.sin(Math.PI * x / length * 3));
        return 1 - k;
    }

    private static void swell(Pix c, Pix g, double t, double y0, double height, double length, double speed, int[] tones,
            int[] foam) {
        for (int x = 0; x < W; x++) {
            double k = Math.floorMod((int) (x + t * speed + 4800), (int) length) / length;
            // Leaning crests: a slow rise and a quick fall behind it.
            double rise = k < 0.72 ? Math.pow(k / 0.72, 1.8) : Math.pow((1 - k) / 0.28, 0.8);
            double top = y0 - height * rise;
            for (int y = (int) Math.round(top); y < y0 + 10; y++) {
                double d = y - Math.round(top);
                boolean white = d < 1 || rise > 0.55 && d < 3.2 * rise && (x + y) % 3 != 0;
                c.set(x, y, white ? foam[d < 1 ? 2 : 1] : band(tones, 0.9 - d * 0.13, x, y));
                if (white && d < 1 && rise > 0.6) {
                    g.set(x, y, glow(foam[1], 0.2));
                }
            }
        }
    }

    /** The back half of the whale beats up and down. */
    private static void whale(Pix c, String[] rows, int x0, int y0, double t, int[] tones) {
        for (int j = 0; j < rows.length; j++) {
            for (int i = 0; i < rows[j].length(); i++) {
                char letter = rows[j].charAt(i);
                int x = x0 + i;
                if (letter == '.' || x < 0 || x >= W) {
                    continue;
                }
                double back = Math.max(0, i - 12) / 13.0;
                int y = y0 + j + (int) Math.round(3.2 * back * back * Math.sin(t * 2.4));
                c.set(x, y, letter == '#' ? tones[0] : tones[letter - '0']);
            }
        }
    }

    private static void garden(Pix c, double t, int[] coral, int[] weed, int[] m) {
        land(c, x -> 68 - 2.5 * Noise.smooth(x / 8.0, 99, 69), new int[] {m[0], m[1], m[2]}, 70);
        for (int i = 0; i < 6; i++) {
            int x = new int[] {5, 8, 21, 40, 43, 36}[i];
            int tall = new int[] {17, 11, 8, 15, 19, 9}[i];
            for (int k = 0; k < tall; k++) {
                int sway = (int) Math.round(1.7 * Math.sin(t * 1.3 + i - k * 0.32) * k / tall);
                c.set(x + sway, 69 - k, weed[1 + k * 2 / tall]);
                c.set(x + sway + (k / 2 % 2 == 0 ? 1 : -1), 69 - k, weed[k * 3 / tall + (k % 2 == 0 ? 1 : 0)]);
            }
        }
        for (int[] at : new int[][] {{14, 69, 9}, {30, 69, 7}}) {
            for (int k = 0; k < 5; k++) {
                double angle = Math.toRadians(-150 + k * 30);
                double x = at[0];
                double y = at[1];
                for (int s = 0; s < at[2] - Math.abs(k - 2); s++) {
                    x += Math.cos(angle) * (s < 3 ? 0.9 : 0.4);
                    y += Math.sin(angle) * 0.9 - 0.12;
                    c.set((int) x, (int) y, coral[Math.min(3, s / 2)]);
                    c.set((int) x + 1, (int) y, coral[Math.min(2, s / 3)]);
                }
            }
        }
    }

    /** A branch of cherry blossom in front of a pale moon, losing petals over misty mountains. */
    private static Design blossom(Dye dye) {
        int[] m = dye.main(0x3E6C8C, 9);
        int[] pink = opaque(0x9C3B66, 0xD9648F, 0xF58FB0, 0xFFBBD0, 0xFFE3EA);
        int[] bark = opaque(0x1D1218, 0x38222A, 0x5B3936, 0x8A5E4C, 0xB98C6B);
        int[] disc = {Colors.mix(m[6], 0xFFFFDCC4, 0.6), Colors.mix(m[7], 0xFFFFEBD0, 0.8), 0xFFFFF4DC};
        Pix still = new Pix(W, H);
        for (int i = 0; i < still.c.length; i++) {
            int x = i % W;
            int y = i / W;
            double d = round(x + 0.5 - 20, y + 0.5 - 27);
            still.c[i] = d < 13 ? band(disc, 0.95 - (y - 14) / 36.0 - (d > 12 ? 0.3 : 0), x, y)
                    : band(m, 0.12 + y * 0.0105 + (d < 16 ? 0.1 : 0), x, y);
        }
        int[] far = {Colors.mix(m[4], pink[2], 0.2), Colors.mix(m[5], pink[2], 0.3), Colors.mix(m[6], pink[3], 0.4)};
        land(still, x -> 52 - 13 * Math.max(0, 1 - Math.abs(x - 31) / 17.0) - 2 * Noise.smooth(x / 3.0, 99, 81), far, 82);
        still.stamp(27, 39, "ab", new int[] {disc[1], disc[2]}, "...bb....", "..bbba...", ".bbabba..", "bba.b.ba.");
        int[] near = {m[2], m[3], m[4]};
        land(still, x -> 60 - 9 * Math.max(0, 1 - Math.abs(x - 8) / 16.0) - 3 * Noise.smooth(x / 5.0, 99, 83), near, 84);
        for (int y = 54; y < H; y++) {
            for (int x = 0; x < W; x++) {
                double mist = Noise.cloud(x * 0.05, y * 0.22, 85) * 1.5 - 0.42 + (y - 60) * 0.02;
                if (mist > 0.35) {
                    blend(still, x, y, pink[3], mist > 0.6 ? 0.55 : mist > 0.48 ? 0.4 : 0.2);
                }
            }
        }
        double[][] wood = {{50, 9, 39, 15, 2.6, 2.1}, {39, 15, 29, 17, 2.1, 1.6}, {29, 17, 19, 24, 1.6, 1.2},
                {19, 24, 9, 26, 1.2, 0.7},
            {37, 15, 34, 27, 1.5, 0.9}, {34, 27, 37, 37, 0.9, 0.6}, {26, 19, 23, 11, 1.1, 0.7}, {15, 25, 12, 34, 0.8, 0.6},
            {43, 13, 45, 24, 1.1, 0.7}, {34, 26, 27, 31, 0.8, 0.6}};
        for (double[] w : wood) {
            still.stroke(w[0], w[1] + 0.8, w[2], w[3] + 0.8, w[4] + 0.6, w[5] + 0.5, new int[] {bark[0], bark[0]});
        }
        for (double[] w : wood) {
            still.stroke(w[0], w[1], w[2], w[3], w[4], w[5], bark);
        }
        double[][] flowers = {{8, 25, 3.4}, {14, 21, 4.2}, {20, 26, 3.2}, {12, 35, 3.2}, {24, 11, 4}, {29, 14, 3},
                {31, 21, 3.8},
            {37, 28, 3.6}, {27, 32, 3.2}, {37, 38, 3.8}, {41, 12, 4.4}, {45, 24, 4}, {35, 10, 3.2}, {19, 19, 2.6},
                    {42, 19, 3}, {33, 33, 2.4}};
        for (int i = 0; i < flowers.length; i++) {
            flower(still, flowers[i][0], flowers[i][1], flowers[i][2], i * 0.9, pink);
        }
        for (int i = 0; i < 40; i++) {
            // Fallen petals gather at the hem.
            int x = (int) (Noise.at(i, 86) * W);
            still.stamp(x, 67 + i % 3, "ab", new int[] {pink[1 + i % 2], pink[3]}, i % 2 == 0 ? "bb." : ".bb", "aa.");
        }
        String[][] petal = {{"bb", "ba"}, {".b", "ba"}, {"bbb", ".a."}, {"b.", "ab"}};
        Picture picture = (c, g, t) -> {
            copy(still, c);
            for (int i = 0; i < 15; i++) {
                double life = (t * (0.09 + 0.05 * Noise.at(i, 87)) + Noise.at(i, 88)) % 1;
                double x = 46 * Noise.at(i, 89) + 14 - life * 22 + 3.5 * Math.sin(life * 16 + i);
                double y = 16 + life * 54;
                int turn = Math.floorMod((int) (life * 26 + i), 4);
                c.stamp((int) x, (int) y, "ab", new int[] {pink[2], pink[4]}, petal[turn]);
            }
            for (int i = 0; i < 6; i++) {
                double shine = pulse((t * 0.4 + i * 0.37) % 2.2, 1, 0.25);
                g.set((int) flowers[i * 2][0], (int) flowers[i * 2][1] - 2, glow(pink[4], 0.8 * shine));
            }
        };
        return new Design(Hem.STRAIGHT, Pix.ramp(0xD98CA4, 8), Pix.ramp(0xE48AA8, 8),
                new Neck(Stuff.ROLL, Stuff.ROPE, m, Pix.ramp(0xC8485A, 8), Pix.ramp(0xF58FB0, 8),
                        ".66.66.", "6776776", "6773776", ".63136.", "6773776", "6776776", ".66.66."), true, picture);
    }

    /** Five notched petals around a yellow middle, with a dark outline that lifts it off what is behind. */
    private static void flower(Pix p, double cx, double cy, double r, double turn, int[] pink) {
        for (int y = (int) (cy - r - 1); y <= cy + r + 1; y++) {
            for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++) {
                double dx = x + 0.5 - cx;
                double dy = y + 0.5 - cy;
                double d = Math.hypot(dx, dy);
                double leaf = Math.abs(((Math.atan2(dy, dx) + turn) / Math.TAU * 5 % 1 + 1) % 1 - 0.5) * 2;
                double end = r * (leaf < 0.3 ? 0.9 + leaf * 0.3 : 1.12 - 0.42 * Math.pow(leaf, 2));
                if (d > end + 0.75) {
                    continue;
                }
                int tone = d > end ? 0 : d < 1 ? -1 : d < r * 0.45 ? 2 : leaf > 0.78 ? 1 : dx + dy > r * 0.5 ? 2 : dx
                        + dy < -r * 0.55 ? 4 : 3;
                p.set(x, y, tone < 0 ? 0xFFFFD96B : pink[tone]);
            }
        }
    }

    /** Curtains of northern light wave above snowy mountains and pines. */
    private static Design aurora(Dye dye) {
        int[] m = dye.main(0x1D3C6E, 9);
        int[][] lights = {opaque(0x1C6E7A, 0x22A58F, 0x4CE0A0, 0xC2FFCF), opaque(0x4B3AA0, 0x3C74C8, 0x3FC7CE, 0xB4FFEC),
            opaque(0x6A2F9A, 0xA84BC8, 0xE478D0, 0xFFD0E8)};
        int[] snow = opaque(0x1B2B4E, 0x2F4A78, 0x5F86B4, 0xB4D4EA, 0xF2FBFF);
        int[] trees = opaque(0x07141F, 0x0D2430, 0x1E4A54);
        Picture picture = (c, g, t) -> {
            for (int i = 0; i < W * H; i++) {
                c.c[i] = band(m, 0.02 + i / W * 0.0088, i % W, i / W);
            }
            stars(c, g, t, 30, 40, 91, 0xFFE4F2FF);
            for (int k = 2; k >= 0; k--) {
                double tall = new double[] {30, 21, 15}[k];
                for (int x = 0; x < W; x++) {
                    double foot = new double[] {50, 33, 20}[k] + 5 * Math.sin(x * 0.13 + t * 0.35 + k * 2.1)
                            + 2.2 * Math.sin(x * 0.31 - t * 0.5 + k);
                    // Folds of the curtain: where it runs towards you the light adds up.
                    double fold = 0.62 + 0.38 * Math.sin(x * 0.55 + 2.4 * Math.sin(x * 0.12 + t * 0.4 + k) + t * 0.9);
                    double streak = 0.75 + 0.5 * Noise.smooth(x * 0.7 + t * 1.2 + k * 31, 997, 92);
                    double h = tall * (0.55 + 0.45 * streak);
                    for (int y = (int) (foot - h); y <= foot; y++) {
                        double up = (foot - y) / h;
                        double v = fold * streak * Math.pow(Math.max(0, 1 - up), 0.85) * Math.min(1,
                                (foot - y + 0.6) / 1.5);
                        if (v < 0.12) {
                            continue;
                        }
                        int tone = Pix.tone(lights[up > 0.62 && k == 0 ? 1 : up > 0.7 ? 2 : k],
                                Math.min(0.99, v * 0.95 + ((x + y & 1) == 0 ? 0.06 : -0.06)));
                        blend(c, x, y, tone, Math.min(1, 0.3 + v));
                        shine(g, x, y, tone, Math.min(0.5, 0.06 + v * 0.36));
                    }
                }
            }
            IntToDoubleFunction peaks = x -> 53 - 11 * Math.max(0, 1 - Math.abs(x - 13) / 14.0)
                    - 14 * Math.max(0, 1 - Math.abs(x - 34) / 16.0)
                    - 1.5 * Noise.at(x / 2, 93);
            for (int x = 0; x < W; x++) {
                double y0 = peaks.applyAsDouble(x);
                boolean lit = x < 13 || x > 18 && x < 34;
                for (int y = (int) y0; y < H; y++) {
                    double k = y - y0;
                    boolean white = k < 5 + 4 * Noise.at(x / 2, 94) && y0 < 49;
                    c.set(x, y, white ? snow[lit ? k < 1 ? 4 : 3 : 2] : snow[lit && (x + y) % 5 != 0 ? 1 : 0]);
                    g.set(x, y, white && lit ? glow(lights[0][1], 0.22) : 0);
                }
            }
            land(c, x -> 62 - 2.5 * Math.sin(x * 0.12 + 1), new int[] {snow[1], snow[2], snow[3], snow[4]}, 95);
            for (int i = 0; i < 9; i++) {
                int x = new int[] {4, 9, 14, 20, 28, 33, 38, 42, 45}[i];
                int tall = new int[] {17, 23, 13, 9, 10, 15, 21, 26, 14}[i];
                int foot = 65 + i * 5 % 4;
                pine(c, x, foot, tall, trees);
                for (int k = 3; k < tall; k += 4) {
                    // Snow lies on the left of every tier.
                    c.set(x - 1 - (int) (k * 0.2), foot - tall + k, snow[3]);
                    c.set(x - (int) (k * 0.2), foot - tall + k - 1, snow[4]);
                }
            }
            for (int i = 0; i < W * H; i++) {
                if (i / W > 46 && c.c[i] == trees[0] || c.c[i] == trees[1] || c.c[i] == trees[2]) {
                    g.c[i] = 0;
                }
            }
        };
        return new Design(Hem.STRAIGHT, Pix.ramp(0xA9CFE0, 8), dye.main(0x1F7F86, 8),
                new Neck(Stuff.FUR, Stuff.ROPE, opaque(0x6A7C94, 0x8FA3B8, 0xB3C5D4, 0xD0DEE8, 0xE6F0F6, 0xF6FBFF),
                        Pix.ramp(0xB9C6D8, 8),
                        Pix.ramp(0x37CFA8, 8), "...6...", ".6.6.6.", "..666..", "6667666", "..666..", ".6.6.6.", "...6..."),
                                true, picture);
    }

    /** A huge moon over a castle, with bats and clouds passing in front of it. */
    private static Design moon(Dye dye) {
        int[] m = dye.main(0x3A3F78, 9);
        int[] pale = opaque(0x85798A, 0xA99E9C, 0xCBBFA8, 0xE2D7B6, 0xF3EBCC);
        int[] puffs = {m[1], m[3], m[4], m[6], m[8]};
        int[] stone = opaque(0x07060F, 0x100E1E, 0x1C1A32, 0x34325A);
        int[] windows = opaque(0xC46A1E, 0xFFC45C);
        Pix disc = new Pix(W, H);
        double[][] craters = {{17, 22, 3.4}, {28, 17, 2.4}, {30, 30, 4}, {20, 34, 2.6}, {25, 25, 1.8}, {14, 29, 1.7},
                {33, 22, 1.6}, {25, 39, 1.8}};
        for (int i = 0; i < disc.c.length; i++) {
            int x = i % W;
            int y = i / W;
            double dx = x + 0.5 - MIDDLE;
            double dy = y + 0.5 - 27;
            double d = round(dx, dy);
            if (d > 15.5) {
                continue;
            }
            double tone = 0.92 - (dx + dy) / 46 - (d > 14.3 ? 0.18 : 0) - 0.3 * Math.max(0,
                    Noise.cloud(x * 0.11, y * 0.11, 101) - 0.5);
            for (double[] r : craters) {
                double e = Math.hypot(x + 0.5 - r[0], y + 0.5 - r[1]);
                double side = (x + 0.5 - r[0] + y + 0.5 - r[1]) / r[2];
                tone += e < r[2] ? -0.24 - side * -0.1 : e < r[2] + 1 ? side > 0 ? 0.14 : -0.1 : 0;
            }
            disc.c[i] = band(pale, tone, x, y);
        }
        String[][] bats = {{"#.........#", "##..#.#..##", "###.###.###", ".#########.", "..#######..", "....###....",
                ".....#....."},
            {"...........", "....#.#....", "..#######..", ".#########.", "###.###.###", "#....#....#", "..........."}};
        String[] bat = {"#...#", "##.##", ".###.", "..#.."};
        Picture picture = (c, g, t) -> {
            for (int i = 0; i < W * H; i++) {
                int x = i % W;
                int y = i / W;
                double d = round(x + 0.5 - MIDDLE, y + 0.5 - 27);
                boolean shine = d >= 15.5 && d < 18;
                c.c[i] = disc.c[i] != 0 ? disc.c[i]
                        : band(m, 0.42 - Math.max(0, d - 16) * 0.013 + (shine ? 0.16 : 0), x, y);
                g.c[i] = disc.c[i] != 0 ? glow(disc.c[i], 0.2) : d < 22 ? glow(pale[1], 0.1) : 0;
            }
            stars(c, g, t, 16, 58, 102, 0xFFF4EBD0);
            for (int i = 0; i < W * H; i++) {
                if (disc.c[i] != 0) {
                    c.c[i] = disc.c[i];
                    g.c[i] = glow(disc.c[i], 0.2);
                }
            }
            drift(c, g, 58 - t * 1.5 % 84, 37, 23, 5, puffs, 103);
            drift(c, g, -26 + (t * 0.9 + 40) % 82, 20, 17, 3.5, puffs, 104);
            drift(c, g, 56 - (t * 0.7 + 50) % 82, 47, 27, 6, puffs, 105);
            double fly = t * 5 % 76;
            int bx = (int) (54 - fly);
            int by = 23 + (int) Math.round(4 * Math.sin(fly * 0.12));
            stampDark(c, g, bx, by, stone[1], bats[(int) (t * 6) % 2]);
            for (int i = 0; i < 4; i++) {
                double at = (t * (3.4 + i * 0.5) + i * 21) % 80;
                stampDark(c, g, (int) (at - 12), 16 + i * 7 + (int) Math.round(2.5 * Math.sin(at * 0.2 + i)), stone[1],
                        (int) (t * 7 + i) % 2 == 0 ? bat : new String[] {".....", ".###.", "#####", "#.#.#"});
            }
            castle(c, g, t, stone, windows);
        };
        return new Design(Hem.WINGED, Pix.ramp(0x9A93B4, 8), Pix.ramp(dye.own() ? 0x8E2742 : dye.color(), 8),
                new Neck(Stuff.ROLL, Stuff.CHAIN, m, Pix.ramp(0xAAA6C0, 8), opaque(0x4A3A20, 0x6E5A34, 0x97804E, 0xBFA868,
                        0xDCC98A,
                        0xF0E3B4, 0xFAF4D6, 0xFFFFFF), "..555..", ".566...", "566....", "567....", "566...5", ".566655",
                                "..555.."), true, picture);
    }

    private static void stampDark(Pix c, Pix g, int x, int y, int color, String... rows) {
        c.stamp(x, y, "#", new int[] {color}, rows);
        g.stamp(x, y, "#", new int[] {0}, rows);
    }

    /** A cloud that also covers the light behind it. */
    private static void drift(Pix c, Pix g, double x, double base, double width, double height, int[] tones, int salt) {
        Pix own = new Pix(W, H);
        cloud(own, Math.floor(x), base, width, height, tones, salt);
        for (int i = 0; i < own.c.length; i++) {
            if (own.c[i] != 0) {
                c.c[i] = own.c[i];
                g.c[i] = 0;
            }
        }
    }

    private static void castle(Pix c, Pix g, double t, int[] stone, int[] windows) {
        land(c, x -> 62 - 7 * Math.exp(-Math.pow((x - 27) / 11.0, 2)) - 1.5 * Noise.at(x / 2, 106), stone, 107);
        // Towers: middle, width, top, height of the roof.
        int[][] towers = {{18, 5, 49, 7}, {36, 5, 47, 8}, {23, 6, 45, 9}, {31, 5, 42, 9}, {27, 9, 50, 0}};
        for (int[] w : towers) {
            int left = w[0] - w[1] / 2;
            for (int y = w[2]; y < 64; y++) {
                for (int x = left; x < left + w[1]; x++) {
                    c.set(x, y, stone[x == left ? 3 : x == left + w[1] - 1 ? 0 : (y % 3 == 0 && (x + y / 3) % 2 == 0) ? 2
                            : 1]);
                }
            }
            for (int x = left - 1; x <= left + w[1]; x++) {
                c.set(x, w[2], stone[(x - left) % 2 == 0 ? 3 : 1]);
                c.set(x, w[2] + 1, stone[2]);
            }
            for (int k = 0; k < w[3]; k++) {
                double half = (k + 0.6) * (w[1] / 2.0 + 1.2) / w[3];
                for (int x = (int) Math.round(w[0] - half); x <= w[0] + half; x++) {
                    c.set(x, w[2] - w[3] + k, stone[x < w[0] - half / 3 ? 3 : 1]);
                }
            }
        }
        int[][] panes = {{18, 53}, {23, 49}, {24, 55}, {31, 46}, {31, 52}, {36, 51}, {27, 54}, {28, 59}, {36, 57}};
        for (int i = 0; i < panes.length; i++) {
            boolean on = Noise.at(i + (int) (t * 0.35 + i * 0.3) * 13, 108) > 0.25;
            for (int k = 0; k < 2; k++) {
                c.set(panes[i][0], panes[i][1] + k, on ? windows[1 - k] : stone[0]);
                g.set(panes[i][0], panes[i][1] + k, on ? glow(windows[0], 0.7) : 0);
            }
        }
        for (int i = 0; i < W * H; i++) {
            for (int s : stone) {
                if (c.c[i] == s && i / W > 36) {
                    g.c[i] = 0;
                }
            }
        }
    }

    /** A golden dragon coiled around a glowing pearl. */
    private static Design dragon(Dye dye) {
        int[] m = dye.main(0x9C1F2B, 9);
        int[] gold = opaque(0x4A1F12, 0x86421A, 0xC47A24, 0xE9AE3A, 0xFBD766, 0xFFF3B4);
        int[] belly = opaque(0x8A4A1E, 0xD79A48, 0xF7D88C, 0xFFF4CC);
        int[] mane = dye.own() ? opaque(0x0E3A3C, 0x1B7A6C, 0x3CC79A, 0xB0F5CF)
                : opaque(0x3A1020, 0x8E2433, 0xD8503C, 0xFFB070);
        Pix still = new Pix(W, H);
        for (int i = 0; i < still.c.length; i++) {
            int x = i % W;
            int y = i / W;
            // Woven clouds in the cloth, only a little lighter than it.
            double a = Math.hypot((x + (y / 9 % 2) * 7) % 14 - 7, y % 9 - 9) % 3;
            still.c[i] = Pix.tone(m, 0.3 + (a < 1 ? 0.12 : 0) + 0.06 * (Noise.at(i, 111) - 0.5));
        }
        double[][] way = {{41, 65, 0.6}, {33, 66.5, 1.4}, {22, 65, 2.2}, {11, 60, 2.9}, {9, 51, 3.4}, {17, 45.5, 3.8},
                {28, 46.5, 4},
            {38, 43, 4}, {40, 34, 4}, {32, 28.5, 3.9}, {21, 29.5, 3.8}, {11, 27, 3.5}, {10, 18.5, 3.2}, {18, 14.5, 3},
                    {25, 16.5, 2.8}};
        serpent(still, way, gold, belly, mane);
        String[] claw = {"..#44#..", ".#455#..", "#4554#..", "#344###.", "#3#4#4#.", "w#w#w#w#", "#.#.#.#."};
        int[] tones = {gold[0], gold[1], gold[2], gold[3], gold[4], gold[5], 0xFFFFF8E0};
        still.stamp(22, 49, "#12345w", tones, claw);
        still.stamp(3, 42, "#12345w", tones, claw);
        still.stamp(35, 47, "#12345w", tones, claw);
        String[] head = {"...........#hj#.....#h#.", "............#hj#...#hj#.", "............#hhj#.#hj#..",
                "......######.#hhj#hj#.n.",
            "....##445554##4#hhj##nn.", "...#455455#5544##j#nnmn.", "..#4#5445#ee#5544#nnmmnn", ".#43##44455##55544#nm.mn",
            ".#3344455544455554#nnm..", "..##33#wr##4445444#nnmn.", "..w#w#rrrrw#33444##nmmnn", "...#rrrrr#w#34344#nnm.nn",
            "....w#w#w##334443#mnnm..", "...#44444443343##mmnnn..", "....#333333###m.m.mnm...", ".....######..m..m..nn...",
                    "......m...m....m....n..."};
        int[] face = {gold[0], gold[1], gold[2], gold[3], gold[4], gold[5], 0xFF241018, 0xFFE8D8B8, 0xFFA08058, 0xFFFFF8E0,
                0xFF8E1428, mane[1], mane[2]};
        still.stamp(20, 7, "#12345ehjwrmn", face, head);
        int px = 25;
        int py = 38;
        Picture picture = (c, g, t) -> {
            copy(still, c);
            // Light runs along the golden scales.
            double sweep = t * 16 % 130 - 20;
            for (int i = 0; i < W * H; i++) {
                double d = Math.abs(i % W * 0.7 + i / W - sweep);
                if (d < 5 && (c.c[i] == gold[3] || c.c[i] == gold[4] || c.c[i] == gold[5])) {
                    c.c[i] = d < 2.5 ? gold[5] : gold[4];
                    g.c[i] = glow(gold[4], 0.3 - d * 0.05);
                }
            }
            double beat = 0.5 + 0.5 * Math.sin(t * 2.2);
            int[] pearl = {mane[1], mane[2], mane[3], 0xFFF4FFFA};
            for (int i = 0; i < 17 * 17; i++) {
                int x = px - 8 + i % 17;
                int y = py - 8 + i / 17;
                double dx = x + 0.5 - px;
                double dy = y + 0.5 - py;
                double d = Math.hypot(dx, dy);
                if (d < 4) {
                    double swirl = Math.sin(Math.atan2(dy, dx) * 2 + d * 1.3 - t * 1.6) * 0.16;
                    c.set(x, y, d > 3.3 ? pearl[dx + dy > 0 ? 0 : 1] : band(pearl, 0.6 - (dx + dy) * 0.09 + swirl, x, y));
                    g.set(x, y, glow(pearl[0], 0.3 + 0.4 * beat));
                } else if (d < 8) {
                    if (d < 5) {
                        c.set(x, y, gold[0]);
                    }
                    g.set(x, y, glow(pearl[1], (0.3 + 0.25 * beat) * (1 - (d - 4) / 4)));
                }
            }
            // Eyes that sometimes blink.
            boolean open = t % 4.3 > 0.17;
            int eye = open ? 0xFFFFFFFF : gold[1];
            c.set(30, 13, eye);
            c.set(31, 13, open ? mane[3] : gold[1]);
            for (int k = 0; k < 8 && open; k++) {
                g.set(28 + k, 13, glow(mane[2], (0.95 - Math.abs(k - 2.5) * 0.16) * (0.7 + 0.3 * beat)));
                g.set(29 + k / 2, 12 + k % 2 * 2, glow(mane[2], 0.4));
            }
        };
        return new Design(Hem.POINT, Pix.ramp(0xE0A23A, 8), Pix.ramp(0xC48A34, 8),
                new Neck(Stuff.PLATES, Stuff.ROPE, m, Pix.ramp(0xD99B35, 8), Pix.ramp(dye.own() ? 0x2FBF94 : 0xE05A3C, 8),
                        ".......", "..656..", ".67176.", "6771776", ".67176.", "..656..", "......."), true, picture);
    }

    /** A long scaled body along a smooth path. Later parts lie on top of earlier ones. */
    private static void serpent(Pix p, double[][] way, int[] gold, int[] belly, int[] mane) {
        int fine = 14;
        int n = (way.length - 1) * fine + 1;
        double[][] at = new double[n][];
        double length = 0;
        for (int i = 0; i < n; i++) {
            int k = Math.min(way.length - 2, i / fine);
            double t = (double) (i - k * fine) / fine;
            double[] q = new double[6];
            for (int j = 0; j < 3; j++) {
                double b = way[k][j];
                double c = way[k + 1][j];
                double a = way[Math.max(0, k - 1)][j];
                double d = way[Math.min(way.length - 1, k + 2)][j];
                q[j] = b + 0.5 * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
            }
            if (i > 0) {
                double dx = q[0] - at[i - 1][0];
                double dy = q[1] - at[i - 1][1];
                double step = Math.max(1e-6, Math.hypot(dx, dy));
                length += step;
                q[3] = dx / step;
                q[4] = dy / step;
            }
            q[5] = length;
            at[i] = q;
        }
        at[0][3] = at[1][3];
        at[0][4] = at[1][4];
        int chunk = 6;
        for (int from = 0; from < n; from += chunk) {
            for (int pass = 0; pass < 3; pass++) {
                int first = Math.max(0, pass == 2 ? from - chunk : from);
                for (int i = 0; i < p.c.length; i++) {
                    int x = i % p.w;
                    int y = i / p.w;
                    if (Math.abs(x - at[from][0]) > 16 || Math.abs(y - at[from][1]) > 16) {
                        continue;
                    }
                    double best = 1e9;
                    double[] q = at[first];
                    for (int k = first; k < Math.min(n, from + chunk); k++) {
                        double dx = x + 0.5 - at[k][0];
                        double dy = y + 0.5 - at[k][1];
                        if (dx * dx + dy * dy < best) {
                            best = dx * dx + dy * dy;
                            q = at[k];
                        }
                    }
                    best = Math.sqrt(best);
                    // Negative on the back of the dragon, positive on its belly.
                    double side = (x + 0.5 - q[0]) * q[4] - (y + 0.5 - q[1]) * q[3];
                    double s = side / q[2];
                    if (pass == 0 && side < 0 && q[2] > 1 && best < q[2] + 1 + 2.6 * (1 - q[5] % 4 / 4)) {
                        p.set(x, y, best > q[2] + 2 ? mane[2] : mane[1]);
                    } else if (pass == 1 && best < q[2] + 1) {
                        p.set(x, y, gold[0]);
                    } else if (pass == 2 && best < q[2]) {
                        int row = (int) Math.floor(q[5] / 2);
                        boolean gap = Math.floorMod((int) Math.floor(q[5] + Math.abs(s) * 1.5)
                                + (int) Math.floor(s * 2.5) * 2, 4) == 0;
                        double lit = 0.62 - 0.22 * (y + 0.5 - q[1]) / q[2] - 0.1 * (x + 0.5 - q[0]) / q[2];
                        p.set(x, y, s > 0.42 ? belly[q[5] % 3 < 1 ? 0 : s > 0.8 ? 1 : lit > 0.6 ? 3 : 2]
                                : gap ? gold[1 + (row & 1)] : Pix.tone(gold, 0.17 + lit * 0.83));
                    }
                }
            }
        }
    }

    /** A skull over crossed bones on torn black cloth. Cold fire burns in its eyes. */
    private static Design skull(Dye dye) {
        int[] cloth = opaque(0x0B0A10, 0x121018, 0x1A1822, 0x24212E, 0x302C3B);
        int[] fire = dye.own() ? opaque(0x0E4A4A, 0x14907A, 0x3CE0A8, 0xC8FFE4)
                : new int[] {dye.main(0, 8)[1], dye.main(0, 8)[3], dye.main(0, 8)[5], 0xFFFFFFFF};
        int[] bone = opaque(0x2A2028, 0x57464A, 0x84706A, 0xAE9A88, 0xCFBEA4, 0xE8DCC0, 0xF8F2DC, 0xFFFFF4);
        Pix still = new Pix(W, H);
        for (int i = 0; i < still.c.length; i++) {
            int x = i % W;
            int y = i / W;
            double d = Math.hypot(x + 0.5 - MIDDLE, (y + 0.5 - 30) * 0.8);
            boolean thread = (x + 2 * y) % 7 == 0 || (x * 2 - y + 90) % 9 == 0;
            still.c[i] = band(cloth, 0.62 - d * 0.013 + (thread ? 0.12 : 0) + 0.1 * (Noise.at(i, 121) - 0.5), x, y);
        }
        for (int side = 0; side < 2; side++) {
            double x0 = side == 0 ? 7 : W - 7;
            double x1 = W - x0;
            bone(still, x0, 45, x1, 63, bone);
        }
        String[] half = {"..........#####", ".......###66667", ".....##55667777", "....#4556777777", "...#45567777777",
                "..#445667777766", "..#445667777666",
            ".#3445667776666", ".#3445666776656", ".#3445566666656", ".#3444556666566", ".#3344455555666",
                    ".#3333444444566",
            ".#332######3455", ".#32#000000#345", ".##00000000##35", ".##000000000#24", ".##000000000#24",
                    ".#3#00000000#34",
            "..#3#000000#345", "..##33#00##3455", "...#2344433445#", "....##3344445##", ".....##234445##",
                    "......#2334445#",
            "......#12333445", ".......########", "......#55#66#66", "......#44#55#55", "......#########",
                    "......#34#45#45",
            ".......#22#33#3", ".......#1222333", "........##11222", "..........#####"};
        mirrored(still, 13, "#01234567", new int[] {bone[0], 0xFF060509, bone[1], bone[2], bone[3], bone[4], bone[5],
                bone[6], bone[7]}, half);
        // The right side lies in shadow, and a crack runs down from the crown.
        for (int y = 14; y < 48; y++) {
            for (int x = 28; x < 39; x++) {
                if (still.get(x, y) >>> 24 != 0 && inSkull(half, x, y - 13) && x - 27 > 12 - Math.abs(y - 26) * 0.35) {
                    blend(still, x, y, 0xFF3A2C48, 0.32);
                }
            }
        }
        still.stamp(27, 15, "#o", new int[] {bone[0], bone[2]}, "#...", ".#o.", "o#..", ".#o.", "..#.", "..##", "...#");
        Picture picture = (c, g, t) -> {
            copy(still, c);
            double flicker = 0.75 + 0.15 * Math.sin(t * 7) + 0.1 * Math.sin(t * 11.3);
            for (int side = -1; side <= 1; side += 2) {
                double cx = MIDDLE + side * 7.6;
                for (int y = 12; y < 34; y++) {
                    for (int x = 8; x < 40; x++) {
                        double dx = (x + 0.5 - cx) * side;
                        double dy = y + 0.5 - 30;
                        // A small flame in each socket whose tip leans outwards and licks over the brow.
                        double k = Math.max(0, -dy / 11);
                        double lean = k * k * 5 + Math.sin(t * 6 - k * 4 + side) * 1.4 * k;
                        double wide = 2.9 * Math.pow(Math.max(0, 1 - k), 0.8) * (0.8 + 0.2 * flicker);
                        double d = dy > 0 ? Math.hypot(dx, dy) / 2.6 : k < 1 ? Math.abs(dx - lean) / Math.max(0.3, wide)
                                : 9;
                        if (d < 1 && k < 0.65 + 0.3 * flicker) {
                            int tone = d < 0.4 && k < 0.3 ? 3 : d < 0.72 && k < 0.6 ? 2 : 1;
                            c.set(x, y, fire[tone]);
                            g.set(x, y, glow(fire[2], 0.75 * flicker));
                        } else {
                            double far = Math.hypot(x + 0.5 - cx, y + 0.5 - 29);
                            if (far < 7.5) {
                                g.set(x, y, glow(fire[1], 0.3 * flicker * (1 - far / 7.5)));
                                if (c.get(x, y) == 0xFF060509) {
                                    c.set(x, y, Colors.mix(0xFF060509, fire[0], 0.8 - far * 0.07));
                                }
                            }
                        }
                    }
                }
            }
            // Sparks rise from the eyes.
            for (int i = 0; i < 8; i++) {
                double life = (t * 0.4 + i * 0.125) % 1;
                int x = (int) (MIDDLE + (i % 2 == 0 ? -1 : 1) * (9 + 5 * life + 2 * Math.sin(life * 8 + i)));
                int y = (int) (22 - life * 14);
                c.set(x, y, fire[life < 0.5 ? 2 : 1]);
                g.set(x, y, glow(fire[1], 1 - life));
            }
        };
        return new Design(Hem.TORN, null, Pix.ramp(dye.own() ? 0x5A1C2A : dye.color(), 8),
                new Neck(Stuff.CHAIN, Stuff.CHAIN, cloth, Pix.ramp(0x7A7884, 8), bone,
                        ".45665.", "4566765", "4116115", "4116115", "5661665", ".55555.", ".4.4.4."), true, picture);
    }

    private static boolean inSkull(String[] half, int x, int row) {
        int i = W / 2 + half[row].length() - 1 - x;
        return i >= 0 && i < half[row].length() && half[row].charAt(i) != '.';
    }

    private static void bone(Pix p, double x0, double y0, double x1, double y1, int[] tones) {
        int[] edge = {tones[0], tones[0]};
        double nx = (y1 - y0) / Math.hypot(x1 - x0, y1 - y0);
        double ny = -(x1 - x0) / Math.hypot(x1 - x0, y1 - y0);
        for (int pass = 0; pass < 2; pass++) {
            double wide = pass == 0 ? 1 : 0;
            int[] c = pass == 0 ? edge : tones;
            p.stroke(x0, y0, x1, y1, 1.7 + wide, 1.7 + wide, c);
            for (int end = 0; end < 4; end++) {
                double x = (end < 2 ? x0 : x1) + nx * (end % 2 == 0 ? 1.9 : -1.9);
                double y = (end < 2 ? y0 : y1) + ny * (end % 2 == 0 ? 1.9 : -1.9);
                p.stroke(x, y, x + 0.1, y, 2.2 + wide, 2.2 + wide, c);
            }
        }
    }

    /** Two swords with golden hilts crossed over a quartered shield. Light glides along the blades. */
    private static Design swords(Dye dye) {
        int[] m = dye.main(0x24508E, 9);
        int[] gold = Pix.ramp(0xDFA23A, 8);
        int[] steel = opaque(0x1E2636, 0x4A5870, 0x7488A0, 0xA2B4C4, 0xCDD9E2, 0xEEF5F8, 0xFFFFFF);
        int[] white = opaque(0x8E95A8, 0xB9BFCC, 0xDADFE6, 0xF2F4F6);
        int[] red = opaque(0x4E1020, 0x86182A, 0xB92A36, 0xDE5148, 0xF58C70);
        Pix still = new Pix(W, H);
        for (int i = 0; i < still.c.length; i++) {
            int x = i % W;
            int y = i / W;
            boolean cross = Math.abs((x + 6) % 12 - 5.5) + Math.abs(y % 12 - 5.5) < 1.6;
            still.c[i] = cross ? m[5] : band(m, 0.34 + ((x / 12 + y / 12) % 2 == 0 ? 0.05 : -0.05) - y * 0.0015
                    + 0.05 * (Noise.at(i, 131) - 0.5) + ((x + y) % 3 == 0 ? 0.03 : 0), x, y);
        }
        double[][] shield = {{10, 21}, {17, 22.4}, {24, 19}, {31, 22.4}, {38, 21}, {38.6, 38}, {35.4, 47}, {30, 53},
                {24, 57}, {18, 53}, {12.6, 47}, {9.4, 38}};
        shield(still, shield, 1.02, (x, y) -> gold[0]);
        shield(still, shield, 0.94, (x, y) -> Pix.tone(gold, 0.72 - (x + y - 60) * 0.012 + ((x + y) % 5 == 0 ? 0.16 : 0)));
        shield(still, shield, 0.8, (x, y) -> gold[1]);
        shield(still, shield, 0.74, (x, y) -> {
            boolean light = x < 24 == y < 34;
            double tone = 0.7 - (x - 12) * 0.012 - (y - 22) * 0.008 + 0.1 * (Noise.at(x / 2 + y / 2 * 31, 132) - 0.5);
            return band(light ? red : white, tone, x, y);
        });
        double[][] blades = {{40, 62, 9, 11}, {8, 62, 39, 11}};
        for (double[] b : blades) {
            sword(still, b, steel, gold, red);
        }
        still.stamp(20, 33, "#1234567", new int[] {gold[0], gold[2], gold[3], gold[4], gold[5], red[2], red[3], 0xFFFFE0D0},
                "..####..", ".#3443#.", "#345542#", "#457652#", "#345542#", "#235532#", ".#2222#.", "..####..");
        Picture picture = (c, g, t) -> {
            copy(still, c);
            for (int k = 0; k < 2; k++) {
                double[] b = blades[k];
                double length = Math.hypot(b[2] - b[0], b[3] - b[1]);
                double dx = (b[2] - b[0]) / length;
                double dy = (b[3] - b[1]) / length;
                double at = (t * 34 + k * 50) % 118;
                for (int i = 0; i < W * H; i++) {
                    double along = (i % W + 0.5 - b[0]) * dx + (i / W + 0.5 - b[1]) * dy;
                    double across = -(i % W + 0.5 - b[0]) * dy + (i / W + 0.5 - b[1]) * dx;
                    double d = Math.abs(along - at + across * 0.8);
                    if (along > 15 && Math.abs(across) < 2.3 && d < 4 && still.c[i] != steel[0]) {
                        c.c[i] = Colors.mix(c.c[i], Colors.WHITE, 1 - d / 5);
                        g.c[i] = glow(0xFFBFE0FF, 0.7 - d * 0.16);
                    }
                }
            }
            double wink = pulse(t % 3.4, 1.4, 0.18);
            for (int k = -3; k <= 3; k++) {
                g.set(24 + k, 36, glow(0xFFFFD0A0, wink * (1 - Math.abs(k) / 4.0)));
                g.set(24, 36 + k, glow(0xFFFFD0A0, wink * (1 - Math.abs(k) / 4.0)));
            }
        };
        return new Design(Hem.STRAIGHT, gold, Pix.ramp(0xA8283A, 8),
                new Neck(Stuff.PLATES, Stuff.PLATES, m, Pix.ramp(0x9AA8BA, 8), gold,
                        "7.....7", ".7...7.", "..7.7..", "...7...", "5.7.7.5", ".5...5.", "6.5.5.6"), true, picture);
    }

    /** A shape made bigger or smaller around its middle. */
    private static void shield(Pix p, double[][] corners, double size, Pix.Paint paint) {
        double[][] out = new double[corners.length][];
        for (int i = 0; i < out.length; i++) {
            out[i] = new double[] {24 + (corners[i][0] - 24) * size, 35 + (corners[i][1] - 38) * size};
        }
        p.shape(out, paint);
    }

    /** From the pommel to the tip. */
    private static void sword(Pix p, double[] b, int[] steel, int[] gold, int[] grip) {
        double length = Math.hypot(b[2] - b[0], b[3] - b[1]);
        double dx = (b[2] - b[0]) / length;
        double dy = (b[3] - b[1]) / length;
        boolean left = dx < 0;
        for (int i = 0; i < p.c.length; i++) {
            double x = i % p.w + 0.5 - b[0];
            double y = i / p.w + 0.5 - b[1];
            double along = x * dx + y * dy;
            double across = (-x * dy + y * dx) * (left ? 1 : -1);
            double a = Math.abs(across);
            int color = 0;
            if (Math.hypot(along - 1, across) < 2.6) {
                color = Math.hypot(along - 1, across) > 1.7 ? gold[1] : gold[across + along < 1 ? 6 : 4];
            } else if (along > 1 && along < 10 && a < 2.1) {
                color = a > 1.2 ? grip[0] : grip[Math.floorMod((int) Math.floor(along + across), 3) == 0 ? 1 : 3];
            } else if (along >= 10 && along < 14.4) {
                // The guard bends towards the blade at its ends.
                double middle = 11.6 + a * a * 0.045;
                double d = Math.abs(along - middle);
                color = a < 7.4 && d < 2 ? d > 1.15 || a > 6.5 ? gold[1] : gold[along < middle ? 4 : 6] : 0;
            }
            if (color == 0 && along > 12.6 && along < length) {
                double wide = 2.35 * Math.min(1, (length - along) / 6.5);
                color = a > wide + 1 ? 0 : a > wide ? steel[0] : a < 0.55 && along < length - 13 ? steel[1]
                        : steel[across < 0 ? 5 : a > 1.5 ? 2 : 3];
            }
            if (color != 0) {
                p.c[i] = color;
            }
        }
    }

    /** Rows of hearts beating in turn around one big one, above a lace hem. */
    private static Design hearts(Dye dye) {
        int[] m = dye.main(0xD8407A, 9);
        int[] lace = opaque(0xC890A8, 0xEBC4D2, 0xFFEAF0, 0xFFFFFF);
        int[] red = dye.own() ? opaque(0x6E0F2E, 0xB01A3C, 0xE23350, 0xFF6472, 0xFFA8A4, 0xFFF0EA)
                : opaque(0x544E62, 0x8A849C, 0xB2ACC2, 0xD2CEDC, 0xECEAF2, 0xFFFFFF);
        int[] small = {m[0], m[4], m[5], m[6], m[7], 0xFFFFF0F4};
        int[] pale = {m[1], m[3], m[3], m[4], m[5], m[6]};
        Pix still = new Pix(W, H);
        for (int i = 0; i < still.c.length; i++) {
            int x = i % W;
            int y = i / W;
            boolean check = (x / 4 + y / 4) % 2 == 0;
            still.c[i] = band(m, 0.2 + y * 0.0026 + (check ? 0.07 : 0) + ((x + y) % 2 == 0 && check ? 0.03 : 0), x, y);
        }
        Pix hem = new Pix(W, H);
        int[] thread = {m[2], lace[0], lace[1], lace[2], lace[3]};
        for (int x = 0; x < W; x += 8) {
            hem.stamp(x, 57, "hdlwW", thread, "..llll..", ".lWWWWl.", "lwwhhwwl", "wwhwwhww", "whwWWwhw", "wwhwwhww",
                    "lwwhhwwl",
                    "hhlwwlhh", "whhwwhhw", "wwhwwhww", "llwwwwll", "wwwhhwww", "lwhwwhwl", "ddwwwwdd", ".ddllddd");
        }
        Picture picture = (c, g, t) -> {
            copy(still, c);
            for (int row = 0; row < 7; row++) {
                for (int k = 0; k < 5; k++) {
                    double x = k * 11 + (row % 2 == 0 ? 2 : 7.5);
                    double y = 9 + row * 8.5;
                    if (Math.hypot(x - MIDDLE, y - 36) < 15) {
                        continue;
                    }
                    double beat = beat(t - row * 0.11 - k * 0.05);
                    heart(c, g, x, y, 4 + 0.9 * beat, (row + k) % 2 == 0 ? small : pale,
                            (row + k) % 2 == 0 ? 0.35 * beat : 0);
                }
            }
            double beat = beat(t);
            heart(c, g, MIDDLE, 35, 12.6 + 1.6 * beat, new int[] {m[0], m[0], m[0], m[0], m[0], m[0]}, 0);
            heart(c, g, MIDDLE, 35, 11.3 + 1.6 * beat, red, 0.16 + 0.24 * beat);
            for (int i = 0; i < hem.c.length; i++) {
                if (hem.c[i] != 0) {
                    c.c[i] = hem.c[i];
                    g.c[i] = 0;
                }
            }
        };
        return new Design(Hem.SCALLOP, null, dye.main(0xB83468, 8),
                new Neck(Stuff.ROLL, Stuff.ROLL, lace, Pix.ramp(0xF0B8C4, 8), Pix.ramp(0xE8304E, 8),
                        ".55.55.", "5675555", "5755555", "5555554", ".55554.", "..554..", "...4..."), true, picture);
    }

    /** Two quick beats, then a rest. */
    private static double beat(double t) {
        double k = ((t % 1.15) + 1.15) % 1.15;
        return pulse(k, 0.2, 0.09) + 0.75 * pulse(k, 0.48, 0.11);
    }

    private static void heart(Pix c, Pix g, double cx, double cy, double size, int[] tones, double light) {
        for (int y = (int) (cy - size * 1.3); y <= cy + size * 1.2; y++) {
            for (int x = (int) (cx - size - 1); x <= cx + size + 1; x++) {
                double dx = (x + 0.5 - cx) / size;
                double dy = (cy - y - 0.5) / size;
                double f = dx * dx + Math.pow(1.22 * dy - 0.78 * Math.sqrt(Math.abs(dx)), 2);
                if (f >= 1) {
                    continue;
                }
                double rim = 1 - (size < 7 ? 1.15 : 2.2) / size;
                double spot = Math.hypot(dx + 0.42, dy - 0.46);
                int tone = f > rim * rim ? 0 : spot < 0.13 + 0.4 / size ? 5 : spot < 0.34 ? 4
                        : Math.clamp((int) (2.9 - dx * 1.1 + dy * 1.1 - (f > 0.62 ? 0.5 : 0)
                                + ((x + y & 1) == 0 ? 0.2 : -0.2)), 1, 4);
                c.set(x, y, tones[tone]);
                g.set(x, y, glow(tones[2], tone == 0 ? 0 : light));
            }
        }
    }

    /** A circuit board: pulses run from the chip in the middle to the pads and back. */
    private static Design circuit(Dye dye) {
        int[] m = dye.main(0x17604E, 9);
        int[] gold = Pix.ramp(0xD8A548, 8);
        int[] chip = opaque(0x0B0D12, 0x171B23, 0x262C38, 0x3C4556, 0x667388);
        int light = dye.light(0x4CFFC0);
        int[] pulse = {Colors.mix(m[4], light, 0.5), light, Colors.mix(light, Colors.WHITE, 0.5), Colors.WHITE};
        // Corners of the traces, starting at the chip.
        int[][] traces = {{19, 26, 19, 21, 11, 13, 11, 6}, {22, 26, 22, 13, 18, 9}, {25, 26, 25, 16, 30, 11, 30, 6},
                {28, 26, 28, 20, 38, 10, 42, 10},
            {15, 30, 10, 30, 5, 25, 5, 15}, {15, 33, 9, 33, 5, 37, 5, 46}, {15, 36, 11, 40, 11, 50, 7, 54, 7, 71},
                    {32, 30, 38, 30, 42, 26, 42, 17},
            {32, 33, 40, 33, 43, 36, 43, 47}, {32, 36, 36, 36, 38, 38, 38, 52, 43, 57, 43, 62},
                    {19, 41, 19, 47, 13, 53, 13, 71},
            {22, 41, 22, 52, 19, 55, 19, 71}, {25, 41, 25, 71}, {28, 41, 28, 48, 31, 51, 31, 71},
                    {30, 41, 34, 45, 34, 54, 37, 57, 37, 71}};
        int[][][] steps = new int[traces.length][][];
        Pix still = new Pix(W, H);
        for (int i = 0; i < still.c.length; i++) {
            int x = i % W;
            int y = i / W;
            still.c[i] = Pix.tone(m, 0.22 + (Noise.cloud(x * 0.09, y * 0.09, 141) - 0.5) * 0.3
                    + ((x % 3 == 0 && y % 3 == 0) ? 0.06 : 0));
        }
        for (int k = 0; k < traces.length; k++) {
            steps[k] = walk(traces[k]);
            for (int[] s : steps[k]) {
                still.set(s[0], s[1] + 1, m[0]);
                still.set(s[0] + 1, s[1], still.get(s[0] + 1, s[1]) == m[4] ? m[4] : m[1]);
            }
        }
        for (int[][] step : steps) {
            for (int[] s : step) {
                still.set(s[0], s[1], m[4]);
            }
            int[] end = step[step.length - 1];
            if (end[1] < 66) {
                still.stamp(end[0] - 2, end[1] - 2, "#ab", new int[] {gold[1], gold[4], gold[6]}, ".###.", "#bba#", "#b#a#",
                        "#baa#", ".###.");
            }
        }
        int[] parts = {chip[0], chip[1], chip[2], chip[3], chip[4], gold[3], gold[6], 0xFFB23A34, 0xFFE8604A};
        String keys = "01234gGrR";
        still.stamp(33, 40, keys, parts, "G", "g");
        still.stamp(6, 40, keys, parts, "0000", "0320", "0220", "0110", "0000");
        still.stamp(14, 57, keys, parts, "GrG", "GRG", "GrG", "GrG");
        still.stamp(27, 55, keys, parts, "GrG", "GRG", "GrG", "GrG");
        still.stamp(35, 21, keys, parts, "GG", "33", "42", "31", "GG");
        still.stamp(12, 19, keys, parts, ".000.", "03420", "04310", "03110", ".000.");
        still.stamp(20, 60, keys, parts, "00000", "03330", "02220", "00000");
        for (int k = 0; k < 7; k++) {
            // Legs of the chip on all four sides.
            still.stamp(17 + k * 2, 24, "ab", new int[] {gold[6], gold[3]}, "a", "b");
            still.stamp(17 + k * 2, 42, "ab", new int[] {gold[4], gold[2]}, "a", "b");
            still.stamp(14, 28 + k * 2, "ab", new int[] {gold[6], gold[3]}, "ab");
            still.stamp(32, 28 + k * 2, "ab", new int[] {gold[4], gold[2]}, "ab");
        }
        for (int i = 0; i < 16 * 16; i++) {
            int x = i % 16;
            int y = i / 16;
            int edge = Math.min(Math.min(x, 15 - x), Math.min(y, 15 - y));
            boolean top = x + y < 15;
            still.set(16 + x, 26 + y, edge == 0 ? chip[top ? 4 : 0] : edge == 1 ? chip[top ? 3 : 1] : edge == 4 && x > 3
                    && x < 12 && y > 3 && y < 12
                    ? chip[0] : chip[(x * 3 + y) % 7 == 0 ? 2 : 1]);
        }
        for (int i = 0; i < W * 7; i++) {
            // Contacts along the hem, like the edge of a plug-in card.
            int x = i % W;
            int y = 65 + i / W;
            still.set(x, y, x < 2 || x > 45 || x % 6 == 5 ? m[1] : y == 65 ? gold[7]
                    : gold[x % 6 == 0 ? 6 : x % 6 == 4 ? 2 : 4 - (y > 69 ? 1 : 0)]);
        }
        String[] core = {"...33...", "..3223..", ".321123.", "32100123", "32100123", ".321123.", "..3223..", "...33..."};
        Picture picture = (c, g, t) -> {
            copy(still, c);
            for (int k = 0; k < steps.length; k++) {
                int n = steps[k].length;
                for (int two = 0; two < 2; two++) {
                    double at = (t * (17 + k % 3 * 5) + k * 13 + two * (n / 2.0 + 14)) % (n + 28);
                    for (int s = 0; s < 9; s++) {
                        // Every third trace carries its signals back to the chip.
                        int i = (int) at - s;
                        if (i < 0 || i >= n) {
                            continue;
                        }
                        int[] q = steps[k][k % 3 == 1 ? n - 1 - i : i];
                        if (q[1] < 65) {
                            c.set(q[0], q[1], pulse[s < 1 ? 3 : s < 3 ? 2 : s < 6 ? 1 : 0]);
                            g.set(q[0], q[1], glow(light, 1 - s * 0.1));
                            for (int d = 0; d < 4 && s < 3; d++) {
                                int gx = q[0] + (d == 0 ? 1 : d == 1 ? -1 : 0);
                                int gy = q[1] + (d == 2 ? 1 : d == 3 ? -1 : 0);
                                if (g.get(gx, gy) == 0) {
                                    g.set(gx, gy, glow(light, 0.3 - s * 0.08));
                                }
                            }
                        }
                    }
                }
            }
            double breathe = 0.6 + 0.4 * Math.sin(t * 2.6);
            int[] glowing = {Colors.mix(pulse[1], pulse[3], breathe), pulse[1], pulse[0], m[3]};
            c.stamp(20, 30, "0123", glowing, core);
            for (int i = 0; i < 100; i++) {
                double d = Math.hypot(i % 10 - 4.5, i / 10 - 4.5);
                if (d < 5) {
                    g.set(19 + i % 10, 29 + i / 10, glow(light, (0.3 + 0.35 * breathe) * (1 - d / 5.5)));
                }
            }
            for (int k = 0; k < 4; k++) {
                boolean on = Noise.at((int) (t * 5) + k * 57, 142) > 0.4;
                c.set(18 + k * 4, 39, on ? pulse[2] : m[2]);
                g.set(18 + k * 4, 39, on ? glow(light, 0.8) : 0);
            }
        };
        return new Design(Hem.CONTACTS, null, Pix.ramp(0x2C3440, 8),
                new Neck(Stuff.PLATES, Stuff.PLATES, chip, Pix.ramp(0x5E6B7E, 8), dye.main(0x2ED0A0, 8),
                        ".6.6.6.", "6555556", ".57775.", "6575756", ".57775.", "6555556", ".6.6.6."), true, picture);
    }

    /** Every pixel along straight and diagonal lines between corners. */
    private static int[][] walk(int[] corners) {
        List<int[]> out = new ArrayList<>();
        int x = corners[0];
        int y = corners[1];
        out.add(new int[] {x, y});
        for (int i = 2; i < corners.length; i += 2) {
            while (x != corners[i] || y != corners[i + 1]) {
                x += Integer.signum(corners[i] - x);
                y += Integer.signum(corners[i + 1] - y);
                out.add(new int[] {x, y});
            }
        }
        return out.toArray(new int[0][]);
    }

    /** Piled clouds, rain, and lightning that strikes the sea next to a lighthouse. */
    private static Design storm(Dye dye) {
        int[] m = dye.main(0x46587C, 10);
        int[] flash = opaque(0x5A6CD8, 0x9FC0FF, 0xE6F4FF, 0xFFFFFF);
        int[] lamp = opaque(0xFF9A3C, 0xFFE08A);
        double[][] bolts = {{22, 25, 18, 33, 24, 35, 17, 45, 22, 46, 15, 60},
                {33, 23, 36, 31, 30, 34, 35, 42, 29, 45, 33, 60}, {12, 24, 15, 31, 9, 36, 14, 43, 8, 48, 11, 60}};
        double[][] forks = {{24, 35, 30, 41, 28, 44, 33, 50}, {30, 34, 24, 39, 26, 43, 21, 49},
                {15, 31, 21, 36, 19, 40, 24, 45}};
        Picture picture = (c, g, t) -> {
            int strike = (int) (t / 2.3);
            double since = t - strike * 2.3 - 0.62;
            int which = (int) (Noise.at(strike, 151) * 3);
            // It flickers twice before it fades.
            double power = since < 0 ? 0 : since < 0.1 ? 1 : since < 0.2 ? 0.25 : since < 0.32 ? 0.9
                    : Math.max(0, 0.75 - (since - 0.32) * 2);
            for (int i = 0; i < W * H; i++) {
                int x = i % W;
                int y = i / W;
                double near = 1 - Math.min(1, Math.abs(x - bolts[which][4]) / 26);
                c.c[i] = band(m, 0.12 + y * 0.0062 + power * 0.22 * near, x, y);
            }
            for (int i = 0; i < 26; i++) {
                double life = (t * (1.5 + 0.5 * Noise.at(i, 152)) + Noise.at(i, 153)) % 1;
                double x = 50 * Noise.at(i, 154) + 4 - life * 9;
                double y = 24 + life * 38;
                for (int k = 0; k < 4; k++) {
                    blend(c, (int) (x - k * 0.25), (int) y + k, m[8], 0.35 + 0.1 * k);
                }
            }
            sea(c, g, t, power, bolts[which][10], m, flash);
            if (power > 0.05) {
                bolt(c, g, bolts[which], power, 1.2, flash);
                bolt(c, g, forks[which], power * 0.8, 0.8, flash);
            }
            double up = power * 0.9;
            int[] high = {m[1], Colors.mix(m[2], flash[0], up * 0.4), Colors.mix(m[4], flash[0], up * 0.6),
                    Colors.mix(m[5], flash[1], up * 0.7), Colors.mix(m[7], flash[2], up)};
            int[] low = {m[0], Colors.mix(m[1], flash[0], up * 0.4), Colors.mix(m[2], flash[0], up * 0.6),
                    Colors.mix(m[3], flash[1], up * 0.6), Colors.mix(m[5], flash[2], up)};
            for (int i = 0; i < 4; i++) {
                cloud(c, (i * 17 + t * 0.7) % 68 - 20, 15 + i * 5 % 4, 24, 9, high, 155 + i);
            }
            for (int i = 0; i < 4; i++) {
                cloud(c, (i * 18 + t * 1.3) % 72 - 22, 24 + i * 3 % 4, 25, 9, low, 160 + i);
            }
            for (int i = 0; i < W * 28 && power > 0.1; i++) {
                double d = Math.hypot(i % W - bolts[which][0], i / W - 24);
                g.c[i] = d < 17 ? glow(flash[0], power * 0.5 * (1 - d / 17)) : g.c[i];
            }
            lighthouse(c, g, t, m, lamp);
        };
        return new Design(Hem.TORN, null, dye.main(0x2A3654, 8),
                new Neck(Stuff.FUR, Stuff.CHAIN, dye.main(0x59627A, 8), Pix.ramp(0x9AA6BC, 8), Pix.ramp(0x7FB4FF, 8),
                        "....77.", "...77..", "..77...", ".77777.", "...77..", "..77...", ".7....."), true, picture);
    }

    private static void bolt(Pix c, Pix g, double[] way, double power, double wide, int[] flash) {
        for (int i = 0; i < c.c.length; i++) {
            double best = 99;
            for (int k = 0; k + 3 < way.length; k += 2) {
                double dx = way[k + 2] - way[k];
                double dy = way[k + 3] - way[k + 1];
                double px = i % W + 0.5 - way[k];
                double py = i / W + 0.5 - way[k + 1];
                double t = Math.clamp((px * dx + py * dy) / (dx * dx + dy * dy), 0, 1);
                best = Math.min(best, Math.hypot(px - dx * t, py - dy * t));
            }
            if (best < wide) {
                c.c[i] = best < wide * 0.55 ? flash[3] : flash[2];
                g.c[i] = glow(flash[2], power);
            } else if (best < wide + 1.2) {
                c.c[i] = Colors.mix(c.c[i], flash[1], power * 0.8);
                g.c[i] = glow(flash[1], power * 0.7);
            } else if (best < wide + 4.5) {
                g.c[i] = glow(flash[0], Math.max((g.c[i] >>> 24) / 255.0, power * 0.4 * (1 - (best - wide) / 4.5)));
            }
        }
    }

    private static void sea(Pix c, Pix g, double t, double power, double strike, int[] m, int[] flash) {
        for (int row = 0; row < 4; row++) {
            for (int x = 0; x < W; x++) {
                double k = 0.5 + 0.5 * Math.sin((x + t * (4 + row * 2) * (row % 2 == 0 ? 1 : -1)) * (0.5 - row * 0.07)
                        + row * 2);
                int top = (int) Math.round(58 + row * 3.6 - k * k * (1.6 + row * 0.7));
                for (int y = top; y < H; y++) {
                    double lit = Math.abs(x - strike) < 7 - (y - 58) * 0.25 && (x + y * 3 + (int) (t * 9)) % 4 < 2 ? power
                            : 0;
                    int color = y == top && k > 0.45 ? m[8 - (row == 0 ? 2 : 0)]
                            : Pix.tone(m, 0.36 - (y - top) * 0.05 + row * 0.02);
                    c.set(x, y, Colors.mix(color, flash[1], lit * 0.8));
                    g.set(x, y, lit > 0 ? glow(flash[0], lit * 0.6) : 0);
                }
            }
        }
    }

    private static void lighthouse(Pix c, Pix g, double t, int[] m, int[] lamp) {
        int[] white = opaque(0x5A6076, 0x9BA3B4, 0xDCE2EA);
        int[] red = opaque(0x5A1626, 0x9C2432, 0xD2493E);
        for (int y = 0; y < 14; y++) {
            for (int x = 34; x < W; x++) {
                double top = 60 - 5 * Math.sin((x - 34) / 14.0 * Math.PI) + 2.2 * Noise.at(x / 2, 171);
                if (58 + y - 3 > top) {
                    c.set(x, 55 + y, y > 10 && (x + (int) (t * 4)) % 5 < 2 ? m[7]
                            : m[Noise.at(x / 2 + (55 + y) / 2 * 31, 172) > 0.55 ? 1 : 0]);
                    g.set(x, 55 + y, 0);
                }
            }
        }
        for (int y = 0; y < 17; y++) {
            double half = 1.7 + y * 0.075;
            for (int x = 36; x < 46; x++) {
                double d = x + 0.5 - 41;
                if (Math.abs(d) < half) {
                    int[] tones = y / 4 % 2 == 0 ? red : white;
                    c.set(x, 41 + y, tones[d < -half + 1.1 ? 2 : d > half - 1.3 ? 0 : 1]);
                    g.set(x, 41 + y, 0);
                }
            }
        }
        c.stamp(38, 35, "0123ab", new int[] {red[0], red[1], red[2], m[0], lamp[0], lamp[1]}, "..22..", ".2211.", "221100",
                "3abba3", "3abba3", "333333");
        // The beam turns: it is wide when it points this way.
        double turn = t * 1.1 % Math.TAU;
        double reach = Math.cos(turn);
        g.rect(39, 38, 4, 2, glow(lamp[0], 0.9));
        for (int k = 1; k < 34; k++) {
            int x = (int) (40.5 + (reach > 0 ? -k : k));
            double wide = 0.5 + k * 0.13;
            for (int dy = (int) -wide - 1; dy <= wide + 1 && Math.abs(reach) > 0.15 && k > 2; dy++) {
                double a = Math.abs(reach) * (1 - k / 34.0) * (Math.abs(dy) <= wide ? 0.36 : 0.12);
                int old = g.get(x, 38 + dy);
                if ((x + dy & 1) == 0 || a > 0.12) {
                    g.set(x, 38 + dy, old >>> 24 > a * 255 ? old : glow(lamp[1], a));
                }
            }
        }
    }

    /** Signs carved in stone that light up one after the other. */
    private static Design runes(Dye dye) {
        int[] m = dye.main(0x3A3550, 9);
        int[] stone = opaque(0x15161E, 0x262833, 0x3A3D4A, 0x545866, 0x757A88, 0x9EA4AE);
        int[] bronze = Pix.ramp(0xB47C40, 8);
        int light = dye.light(0x4FD8FF);
        int[] lit = {Colors.mix(stone[1], light, 0.25), Colors.mix(stone[1], light, 0.7), light,
                Colors.mix(light, Colors.WHITE, 0.6)};
        String[][] signs = {
            {"##...##", ".##.##.", "..###..", "#..#..#", "##.#.##", ".#####.", "...#...", "...#...", "...#..."},
            {"...#...", "..###..", ".##.##.", "##...##", "#..#..#", "...#...", ".#####.", "...#...", "...#..."},
            {"#.....#", "##...##", "#.#.#.#", "#..#..#", "#..#..#", "#.###.#", "##...##", "#.....#", "#.....#"},
            {".#####.", "##...##", "#..#..#", "#..#...", "#..####", "#......", "##...##", ".#####.", "...#..."},
            {"#..#..#", "#..#..#", ".#.#.#.", "..###..", "...#...", "..###..", ".#.#.#.", "#..#..#", "#..#..#"}};
        Pix still = new Pix(W, H);
        for (int i = 0; i < still.c.length; i++) {
            int x = i % W;
            int y = i / W;
            double a = Math.abs(x + 0.5 - MIDDLE);
            int braid = Math.floorMod(y, 10);
            // A braid of two cords runs down on both sides of the column.
            double one = 14.6 + 1.9 * Math.sin(braid * Math.PI / 5);
            double two = 14.6 - 1.9 * Math.sin(braid * Math.PI / 5);
            boolean front = braid % 5 < 3 == braid < 5;
            double da = Math.abs(a - one);
            double db = Math.abs(a - two);
            boolean first = front ? da < 1.1 : db >= 1.1 && da < 1.1;
            int cord = first ? bronze[da < 0.6 ? 6 : 4] : db < 1.1 ? bronze[db < 0.6 ? 5 : 3] : da < 2 || db < 2 ? bronze[0]
                    : 0;
            still.c[i] = cord != 0 ? cord : band(m, 0.32 - y * 0.0014 + (a > 18 && (x + y) % 6 == 0 ? 0.1 : 0)
                    + 0.07 * (Noise.at(i, 181) - 0.5), x, y);
        }
        for (int k = 0; k < signs.length; k++) {
            int top = 8 + k * 12;
            for (int i = 0; i < 17 * 12; i++) {
                int x = i % 17;
                int y = i / 17;
                int edge = Math.min(Math.min(x, 16 - x), Math.min(y, 11 - y));
                boolean corner = Math.min(x, 16 - x) + Math.min(y, 11 - y) < 2;
                double tone = 0.42 + 0.16 * (Noise.cloud(x * 0.3 + k * 9, y * 0.3, 182) - 0.5) * 4;
                int color = corner ? bronze[0] : edge == 0 ? stone[0] : edge == 1 ? stone[y <= 1 || x <= 1 ? 5 : 1]
                        : Pix.tone(stone, tone);
                still.set(15 + x, top + y, color);
            }
        }
        String[] mark = {"#.#", ".#.", "#.#", ".#.", ".#."};
        String[] other = {".#.", "#.#", "#.#", ".#.", "###"};
        Picture picture = (c, g, t) -> {
            copy(still, c);
            for (int k = 0; k < signs.length; k++) {
                // The light wanders down the column, and all of them answer at the end.
                double at = t % 5.2;
                double power = Math.max(0.1 + 0.05 * Math.sin(t * 2 + k), Math.max(pulse(at, 0.5 + k * 0.62, 0.42),
                        0.9 * pulse(at, 4.1, 0.4)));
                int top = 9 + k * 12;
                for (int j = 0; j < 9; j++) {
                    for (int i = 0; i < 7; i++) {
                        if (signs[k][j].charAt(i) != '#') {
                            continue;
                        }
                        int x = 20 + i;
                        int y = top + j;
                        c.set(x, y, power > 0.75 ? lit[3] : power > 0.4 ? lit[2] : power > 0.2 ? lit[1] : lit[0]);
                        g.set(x, y, glow(light, power));
                        for (int d = 0; d < 4; d++) {
                            int gx = x + (d == 0 ? 1 : d == 1 ? -1 : 0);
                            int gy = y + (d == 2 ? 1 : d == 3 ? -1 : 0);
                            if (g.get(gx, gy) == 0) {
                                g.set(gx, gy, glow(light, power * 0.38));
                            }
                        }
                    }
                }
                for (int side = 0; side < 2; side++) {
                    int x = side == 0 ? 4 : 41;
                    double small = power * 0.8;
                    c.stamp(x, top + 2 + side * 2, "#", new int[] {small > 0.4 ? lit[2] : small > 0.16 ? lit[1] : m[4]},
                            k % 2 == 0 ? mark : other);
                    if (small > 0.16) {
                        g.stamp(x, top + 2 + side * 2, "#", new int[] {glow(light, small * 0.8)},
                                k % 2 == 0 ? mark : other);
                    }
                }
            }
        };
        return new Design(Hem.POINT, bronze, dye.main(0x2A5C74, 8),
                new Neck(Stuff.ROLL, Stuff.ROPE, m, bronze, dye.main(0x3CB4E0, 8),
                        "7.....7", ".7.7.7.", "..777..", "...7...", "..777..", ".7.7.7.", "7..7..7"), true, picture);
    }

    /** Velvet with golden embroidery, a crown, and a hem of ermine. */
    private static Design royal(Dye dye) {
        int[] m = dye.main(0x6A1B8C, 10);
        int[] gold = Pix.ramp(0xE2A636, 8);
        int[] fur = opaque(0xA79CB0, 0xCFC8D2, 0xEAE6EA, 0xFAF8F8, 0xFFFFFF);
        int[] gems = opaque(0x6E0F22, 0xD2283C, 0xFF8A80, 0x123C8C, 0x3C82E8, 0xB4DCFF);
        Pix p = new Pix(W, H);
        for (int i = 0; i < p.c.length; i++) {
            int x = i % W;
            int y = i / W;
            // Pointed ovals set like bricks, each with a leaf inside, woven into the velvet.
            double v = Math.cos(Math.TAU * (x + 0.5 - MIDDLE) / 16) + Math.cos(Math.TAU * (y - 4) / 22);
            double line = Math.abs(v);
            p.c[i] = Pix.tone(m, 0.3 + (line < 0.16 ? 0.2 : line < 0.3 ? -0.06 : line > 1.55 ? 0.16 : line > 1.35 ? -0.05
                    : 0)
                    + 0.05 * (Noise.at(i, 191) - 0.5) + (x + y & 1) * 0.02);
        }
        vines(p, gold);
        int[] tones = {gold[0], gold[2], gold[4], gold[5], gold[6], gold[7], gems[1], gems[2], gems[4], gems[5]};
        mirrored(p, 15, "#23456rRbB", tones, "..........#", ".........#r", ".........#R", "........#56", "#........#5",
                "6#......#46", "5#...#..#45",
                "45#.#5#.#45", "#455#45#456", "#3455455556", "#3445555555", "#2344444445", "###########", "#4555555556",
                        "#3rR4bB4rR4", "#3344444444",
                ".##########");
        mirrored(p, 34, "#23456rRbB", tones, ".........#", "........#6", "........#5", ".......#56", "..###..#56",
                ".#665#.#45", "#654#5##45",
                "#54#.#5#45", "#44#..#545", ".##..#4545", "....####44", "...#5R6665", "...#3r4445", "....######",
                        ".....#4#45", "....#4#.45",
                "...#4#.#44", "...##..#34", "........#3", ".........#");
        for (int x = 0; x < W; x++) {
            double top = 57.5 + 1.8 * Noise.at(x / 2, 192) + (x % 2 == 0 ? 0.8 : 0);
            for (int y = (int) top; y < H; y++) {
                double lock = Noise.at(x / 2 * 7 + (y + x % 2) / 3 * 53, 193);
                double k = (y - top) / 14;
                p.set(x, y, y < top + 1 ? m[0] : band(fur, 1.02 - k * 0.5 + (lock - 0.5) * 0.4, x, y));
            }
        }
        for (int row = 0; row < 2; row++) {
            for (int x = row == 0 ? 5 : 11; x < W; x += 12) {
                p.stamp(x, 60 + row * 5, "#a", opaque(0x17121C, 0x4A4250), ".#.", ".#.", "###", "#a#", "#.#");
            }
        }
        Picture picture = (c, g, t) -> {
            copy(p, c);
            int[][] sparks = {{23, 16}, {15, 29}, {33, 29}, {23, 38}, {24, 20}};
            for (int k = 0; k < sparks.length; k++) {
                double shine = pulse((t * 0.8 + k * 0.83) % 4.1, 0.6, 0.16);
                for (int d = -2; d <= 2; d++) {
                    g.set(sparks[k][0] + d, sparks[k][1], glow(gold[7], shine * (1 - Math.abs(d) * 0.3)));
                    g.set(sparks[k][0], sparks[k][1] + d, glow(gold[7], shine * (1 - Math.abs(d) * 0.3)));
                }
            }
        };
        return new Design(Hem.TUFTS, null, Pix.ramp(0xC89030, 8),
                new Neck(Stuff.FUR, Stuff.CHAIN, fur, gold, Pix.ramp(0xD8283C, 8),
                        "...6...", "..565..", ".56765.", "5677654", ".56654.", "..544..", "...4..."), true, picture);
    }

    /** Stems winding down both sides with a leaf in every bend. */
    private static void vines(Pix p, int[] gold) {
        Pix left = new Pix(13, 60);
        for (int pass = 0; pass < 2; pass++) {
            int[] tones = pass == 0 ? new int[] {gold[0], gold[0]} : new int[] {gold[3], gold[5], gold[6]};
            double wide = pass == 0 ? 0.9 : 0;
            for (int y = 9; y < 56; y += 3) {
                left.stroke(6 - 1.8 * Math.sin(y * 0.42), y, 6 - 1.8 * Math.sin((y + 3) * 0.42), y + 3, 0.55 + wide,
                        0.55 + wide, tones);
            }
            for (int k = 0; k < 6; k++) {
                double y = 13.5 + k * 7.5;
                double x = 6 - 1.8 * Math.sin(y * 0.42);
                double out = k % 2 == 0 ? 1 : -1;
                left.stroke(x, y, x + out * 1.8, y - 2.2, 0.9 + wide, 1.3 + wide, tones);
                left.stroke(x + out * 1.8, y - 2.2, x + out * 2.4, y - 4.4, 1.2 + wide, 0.4 + wide, tones);
            }
        }
        for (int i = 0; i < left.c.length; i++) {
            if (left.c[i] != 0) {
                p.set(i % left.w, i / left.w, left.c[i]);
                p.set(W - 1 - i % left.w, i / left.w, left.c[i]);
            }
        }
    }

    /** Racing colours: a flag that dissolves into the cloth, two stripes and a winner's badge. */
    private static Design checker(Dye dye) {
        int[] m = dye.main(0xC8202E, 9);
        int[] white = opaque(0x9AA0AC, 0xC6CBD4, 0xE6E9EE, 0xFFFFFF);
        int[] black = opaque(0x0B0C10, 0x15171D, 0x20232B, 0x323743);
        int[] gold = Pix.ramp(0xE6AE3C, 8);
        Pix p = new Pix(W, H);
        for (int i = 0; i < p.c.length; i++) {
            int x = i % W;
            int y = i / W;
            double a = Math.abs(x + 0.5 - MIDDLE);
            double weave = 0.05 * (Noise.at(i, 201) - 0.5) + ((x + y) % 4 == 0 ? 0.03 : 0);
            int color = band(m, 0.5 - y * 0.0025 + weave, x, y);
            if (a > 3 && a < 8) {
                color = band(white, 0.72 - (a - 3) * 0.06 + weave, x, y);
            } else if (a > 8 && a < 9 || a > 2 && a <= 3) {
                color = m[1];
            }
            // The flag waves: its squares lean and are lit in slanted bands. Towards the top the squares get lost.
            double lift = 2.2 * Math.sin(x * 0.2 + 0.6);
            int column = Math.floorDiv(x, 6);
            int row = (int) Math.floor((y + lift - 6) / 6);
            double high = (y + lift - 34) / 6;
            boolean dark = Math.floorMod(column + row, 2) == 0;
            boolean there = high > 3 || high > 0 && Noise.at(column + row * 19, 202) < 0.3 + high * 0.25;
            if (there) {
                double lit = 0.62 + 0.28 * Math.sin(x * 0.2 + 1.9) + weave;
                boolean edge = Math.floorMod(x, 6) == 0 || Math.floorMod((int) Math.floor(y + lift - 6), 6) == 0;
                color = band(dark ? black : white, lit + (edge ? 0.14 : 0), x, y);
            }
            p.c[i] = color;
        }
        // The badge: a laurel around a shield with a star.
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 9; k++) {
                double angle = Math.toRadians(78 - k * 19);
                for (int out = 0; out < 2; out++) {
                    double r = 11.4 + (out == 0 ? 1.8 : -1.2);
                    double x = MIDDLE + side * Math.cos(angle) * r;
                    double y = 25 + Math.sin(angle) * r;
                    double tx = x + side * (Math.sin(angle) * 2.8 + Math.cos(angle) * (out == 0 ? 1.6 : -1));
                    double ty = y - Math.cos(angle) * 2.8 + Math.sin(angle) * (out == 0 ? 1.6 : -1);
                    p.stroke(x, y, tx, ty, 1.9, 1.2, new int[] {gold[0], gold[0]});
                    p.stroke(x, y, tx, ty, 1, 0.5, new int[] {gold[3], gold[5], gold[6]});
                }
            }
        }
        p.disc(MIDDLE, 25, 9.4, black[0]);
        p.disc(MIDDLE, 25, 8.5, gold[5]);
        p.disc(MIDDLE + 0.5, 25.5, 7.9, gold[3]);
        p.disc(MIDDLE, 25, 7.2, black[1]);
        p.disc(MIDDLE - 0.4, 24.4, 6, black[2]);
        mirrored(p, 19, "#2345", new int[] {black[0], gold[3], gold[5], gold[6], gold[7]}, "......#", ".....#5", ".....#5",
                "#####55", "#555554", ".#44444", "..#4444", "..#4443", ".#44333", ".#43###", ".##....");
        Picture picture = (c, g, t) -> copy(p, c);
        return new Design(Hem.STRAIGHT, Pix.ramp(0xB9C0CC, 8), Pix.ramp(0x2A2D36, 8),
                new Neck(Stuff.ROLL, Stuff.PLATES, new int[] {black[0], black[1], black[2], black[3], m[4], m[6]},
                        Pix.ramp(0xB9C0CC, 8), Pix.ramp(0xD82A34, 8),
                        "7777...", "7171777", "7717177", "7171717", "7777171", "7..7777", "7......"), false, picture);
    }

    /** Broad slanted bands, gold cords between them. */
    private static Design stripes(Dye dye) {
        int[] m = dye.main(0x1F8A8C, 9);
        int[] cream = opaque(0xB48E62, 0xD4B585, 0xEAD4AA, 0xF8EBCB, 0xFFF9E6);
        int[] gold = Pix.ramp(0xDDA33C, 8);
        Pix p = new Pix(W, H);
        for (int i = 0; i < p.c.length; i++) {
            int x = i % W;
            int y = i / W;
            int k = Math.floorMod(x + y, 36);
            double weave = 0.06 * (Noise.at(i, 211) - 0.5) + ((x - y & 3) == 0 ? 0.05 : 0);
            double sheen = 0.1 * Math.sin((x - y) * 0.16);
            int color;
            if (k < 12) {
                color = band(m, 0.52 + sheen + weave - Math.abs(k - 5.5) * 0.008, x, y);
                int d = Math.floorMod(x - y, 12) - 6;
                // Small diamonds with a light heart along the coloured band.
                color = Math.abs(d) + Math.abs(k - 5.5) < 3.2 ? m[Math.abs(d) + Math.abs(k - 5.5) < 1.6 ? 8 : 6] : color;
            } else if (k < 15) {
                color = gold[k == 12 ? 6 : k == 13 ? (x - y & 3) < 2 ? 5 : 3 : 1];
            } else if (k < 24) {
                color = band(cream, 0.66 + sheen + weave, x, y);
                color = (k == 17 || k == 21) && (x - y & 3) < 2 ? m[4] : color;
            } else if (k < 27) {
                color = gold[k == 24 ? 6 : k == 25 ? (x - y & 3) < 2 ? 5 : 3 : 1];
            } else {
                color = band(m, 0.2 + sheen * 0.6 + weave, x, y);
                color = k == 31 && (x - y & 7) < 5 ? gold[4] : color;
            }
            p.c[i] = color;
        }
        Picture picture = (c, g, t) -> copy(p, c);
        return new Design(Hem.SWALLOW, gold, Pix.ramp(0xD8B27A, 8),
                new Neck(Stuff.ROLL, Stuff.ROLL, new int[] {m[0], m[1], m[3], m[4], m[5], m[6]}, gold,
                        dye.main(0x2AA6A0, 8),
                        "...7...", "..676..", ".67.76.", "67.5.76", ".67.76.", "..676..", "...7..."), false, picture);
    }
}
