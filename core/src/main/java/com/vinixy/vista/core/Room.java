package com.vinixy.vista.core;

import java.util.Arrays;

/**
 * Fits an effect into the place where it plays: it follows steps in the floor, and under a low ceiling it gets smaller.
 * Effects are painted for level ground under the open sky; this bends what comes out of their brushes.
 */
final class Room {
    /** Most effects are about this tall, in blocks, and none gets smaller than this part of its size. */
    private static final double TALL = 3.4;
    private static final double LEAST = 0.6;
    /** Steps in the game are half a block wide, so the floor is looked up in squares of that size. */
    private static final int REACH = 11;
    private static final int GRID = REACH * 2 + 1;
    /** Things this low lie on the floor. Above that they follow it less and less. */
    private static final double LOW = 0.2;
    private static final double HIGH = 1.3;

    final double scale;
    private final double ceiling;
    private final double partX;
    private final double partZ;
    private final double[] steps;
    /** How much of the floor's shape is followed, from 0 to 1. */
    double amount = 1;

    /** falls is for effects that come out of the sky: they may break through the ceiling. */
    Room(Ground ground, double x, double y, double z, double reach, boolean fits, boolean falls) {
        double free = fits ? ground.room(x, y, z) : Double.POSITIVE_INFINITY;
        scale = Math.clamp(free / TALL, LEAST, 1);
        ceiling = falls ? Double.POSITIVE_INFINITY : free - 0.04;
        double cellX = Math.floor(x * 2);
        double cellZ = Math.floor(z * 2);
        partX = x * 2 - cellX;
        partZ = z * 2 - cellZ;
        double[] found = new double[GRID * GRID];
        boolean level = true;
        for (int i = 0; i < found.length; i++) {
            int dx = i % GRID - REACH;
            int dz = i / GRID - REACH;
            if (Math.max(Math.abs(dx), Math.abs(dz)) > reach * 2 + 1) {
                found[i] = 0;
                continue;
            }
            double top = ground.top((cellX + dx + 0.5) / 2, y, (cellZ + dz + 0.5) / 2);
            found[i] = Math.abs(top - y) < 0.01 ? 0 : top - y;
            level &= found[i] == 0;
        }
        steps = level ? null : found;
    }

    /** The same brush, whose shapes then fit in here. */
    Brush fit(Brush brush) {
        boolean open = ceiling == Double.POSITIVE_INFINITY || ceiling > 14;
        return steps == null && open && scale == 1 ? brush : brush.through(new Bender(brush));
    }

    /** Not a real number where nothing can lie: NaN in a wall, minus infinity over an edge. */
    private double step(double x, double z) {
        int i = (int) Math.floor(x * 2 + partX) + REACH;
        int k = (int) Math.floor(z * 2 + partZ) + REACH;
        return i < 0 || k < 0 || i >= GRID || k >= GRID ? 0 : steps[k * GRID + i];
    }

    /** Runs up and down the steps on a short slope, so that things which cross an edge do not break. */
    private double slope(double x, double z) {
        double a = x * 2 + partX;
        double b = z * 2 + partZ;
        a -= Math.floor(a);
        b -= Math.floor(b);
        double here = step(x, z);
        if (a > 0.16 && a < 0.84 && b > 0.16 && b < 0.84) {
            return drop(here, 0);
        }
        double sum = 0;
        for (int i = 0; i < 4; i++) {
            double one = step(x + ((i & 1) == 0 ? -0.08 : 0.08), z + ((i & 2) == 0 ? -0.08 : 0.08));
            sum += drop(one, drop(here, 0));
        }
        return sum / 4;
    }

    /** Over an edge things go down as far as the floor is looked for. */
    private static double drop(double step, double inWall) {
        return Double.isNaN(step) ? inWall : Math.max(step, -Ground.BELOW);
    }

    double height(double x, double y, double z) {
        double out = y;
        if (steps != null && y < HIGH) {
            out += slope(x, z) * amount * Math.clamp((HIGH - y) / (HIGH - LOW), 0, 1);
        }
        return under(out);
    }

    /** Presses whatever is too tall together below the ceiling. */
    private double under(double y) {
        double knee = ceiling * 0.7;
        if (y <= knee || ceiling == Double.POSITIVE_INFINITY) {
            return y;
        }
        double left = ceiling - knee;
        return knee + left * (1 - Math.exp((knee - y) / left));
    }

    /** Collects the four corners of each piece, because low ones have to be cut where the floor has an edge. */
    private final class Bender implements Brush.Sink {
        private static final int NUMBERS = 5;
        private final Brush to;
        private final double[] c = new double[4 * NUMBERS];
        private final int[] tint = new int[4];
        private int corner;
        /** The piece while it is cut, with room for the corners that cutting adds. */
        private double[][] piece = new double[12][];
        private int[] colors = new int[12];
        private double[][] cut = new double[12][];
        private int[] cutColors = new int[12];
        private int count;

        Bender(Brush to) {
            this.to = to;
        }

        @Override
        public void vertex(double x, double y, double z, float u, float v, int argb) {
            int i = corner * NUMBERS;
            c[i] = x * scale;
            c[i + 1] = y * scale;
            c[i + 2] = z * scale;
            c[i + 3] = u;
            c[i + 4] = v;
            tint[corner] = argb;
            if (++corner == 4) {
                corner = 0;
                quad();
            }
        }

        private void quad() {
            double[] low = {1e9, 1e9, 1e9};
            double[] high = {-1e9, -1e9, -1e9};
            for (int i = 0; i < 4; i++) {
                for (int k = 0; k < 3; k++) {
                    low[k] = Math.min(low[k], c[i * NUMBERS + k]);
                    high[k] = Math.max(high[k], c[i * NUMBERS + k]);
                }
            }
            if (steps != null && high[1] < LOW && low[1] > -0.05) {
                if (Math.max(high[0] - low[0], high[2] - low[2]) > 0.2) {
                    lay(low, high);
                    return;
                }
                if (!Double.isFinite(step((low[0] + high[0]) / 2, (low[2] + high[2]) / 2))) {
                    return;
                }
            }
            for (int i = 0; i < 4; i++) {
                int k = i * NUMBERS;
                to.raw(c[k], height(c[k], c[k + 1], c[k + 2]), c[k + 2], (float) c[k + 3], (float) c[k + 4], tint[i]);
            }
        }

        /** Something low is cut into the squares of the floor, and each part lies on its own square. */
        private void lay(double[] low, double[] high) {
            int fromX = (int) Math.floor(low[0] * 2 + partX);
            int toX = (int) Math.ceil(high[0] * 2 + partX) - 1;
            int fromZ = (int) Math.floor(low[2] * 2 + partZ);
            int toZ = (int) Math.ceil(high[2] * 2 + partZ) - 1;
            for (int cz = fromZ; cz <= toZ; cz++) {
                int run = fromX;
                while (run <= toX) {
                    double own = step((run + 0.5 - partX) / 2, (cz + 0.5 - partZ) / 2);
                    int end = run + 1;
                    // Squares of the same height next to each other stay in one piece.
                    while (end <= toX && Double.compare(own, step((end + 0.5 - partX) / 2, (cz + 0.5 - partZ) / 2)) == 0) {
                        end++;
                    }
                    if (Double.isFinite(own)) {
                        part((run - partX) / 2, (end - partX) / 2, (cz - partZ) / 2, (cz + 1 - partZ) / 2, own * amount);
                    }
                    run = end;
                }
            }
        }

        private void part(double x0, double x1, double z0, double z1, double lift) {
            count = 4;
            for (int i = 0; i < 4; i++) {
                piece[i] = Arrays.copyOfRange(c, i * NUMBERS, (i + 1) * NUMBERS);
                colors[i] = tint[i];
            }
            clip(0, x0, 1);
            clip(0, x1, -1);
            clip(2, z0, 1);
            clip(2, z1, -1);
            for (int i = 1; i + 1 < count; i += 2) {
                send(0, lift);
                send(i, lift);
                send(i + 1, lift);
                send(Math.min(i + 2, count - 1), lift);
            }
        }

        private void send(int i, double lift) {
            double[] p = piece[i];
            to.raw(p[0], under(p[1] + lift), p[2], (float) p[3], (float) p[4], colors[i]);
        }

        /** Keeps the side of an edge that lies in the direction of way. */
        private void clip(int axis, double edge, int way) {
            int n = 0;
            for (int i = 0; i < count; i++) {
                int next = (i + 1) % count;
                double[] a = piece[i];
                double[] b = piece[next];
                double da = (a[axis] - edge) * way;
                double db = (b[axis] - edge) * way;
                if (da >= 0) {
                    cut[n] = a;
                    cutColors[n++] = colors[i];
                }
                if (da > 0 && db < 0 || da < 0 && db > 0) {
                    double t = da / (da - db);
                    double[] p = new double[NUMBERS];
                    for (int k = 0; k < NUMBERS; k++) {
                        p[k] = a[k] + (b[k] - a[k]) * t;
                    }
                    cut[n] = p;
                    cutColors[n++] = blend(colors[i], colors[next], t);
                }
            }
            double[][] swap = piece;
            piece = cut;
            cut = swap;
            int[] swapColors = colors;
            colors = cutColors;
            cutColors = swapColors;
            count = n;
        }
    }

    /** All four parts of a colour, also how see-through it is. */
    private static int blend(int a, int b, double t) {
        if (a == b) {
            return a;
        }
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            double one = (a >>> shift & 0xFF) + ((b >>> shift & 0xFF) - (a >>> shift & 0xFF)) * t;
            out |= (int) Math.round(one) << shift;
        }
        return out;
    }
}
