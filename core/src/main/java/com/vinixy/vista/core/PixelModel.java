package com.vinixy.vista.core;

import java.util.Arrays;

/** Cubes with their hidden sides left out. Equal neighbours share one side, which keeps crowds of a model cheap. */
final class PixelModel {
    /** Cells this opaque take one of the seven tones they are drawn with: the lowest bits say which. */
    private static final int DYED = 0xFD;

    /** Where a model goes: stretched, turned by roll, pitch and yaw, then moved. */
    static final class Place {
        private final double[] m;

        private Place(double[] m) {
            this.m = m;
        }

        /** size is the length of one cell in blocks. Angles work as in Scene.box. */
        static Place at(double x, double y, double z, double yaw, double pitch, double roll, double size) {
            double cy = Math.cos(yaw);
            double sy = Math.sin(yaw);
            double cp = Math.cos(pitch);
            double sp = Math.sin(pitch);
            double cr = Math.cos(roll);
            double sr = Math.sin(roll);
            return new Place(new double[] {
                (cr * cy + sr * sp * sy) * size, (cr * sp * sy - sr * cy) * size, cp * sy * size, x,
                sr * cp * size, cr * cp * size, -sp * size, y,
                (sr * sp * cy - cr * sy) * size, (sr * sy + cr * sp * cy) * size, cp * cy * size, z});
        }

        Place stretched(double sx, double sy, double sz) {
            double[] s = {sx, sy, sz, 1};
            double[] out = new double[12];
            for (int i = 0; i < 12; i++) {
                out[i] = m[i] * s[i % 4];
            }
            return new Place(out);
        }

        /** The place of a part whose own place is given in the cells of this one, like a jaw in a skull. */
        Place with(Place part) {
            double[] out = new double[12];
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 4; col++) {
                    double sum = col == 3 ? m[row * 4 + 3] : 0;
                    for (int k = 0; k < 3; k++) {
                        sum += m[row * 4 + k] * part.m[k * 4 + col];
                    }
                    out[row * 4 + col] = sum;
                }
            }
            return new Place(out);
        }

        double x(double a, double b, double c) {
            return m[0] * a + m[1] * b + m[2] * c + m[3];
        }

        double y(double a, double b, double c) {
            return m[4] * a + m[5] * b + m[6] * c + m[7];
        }

        double z(double a, double b, double c) {
            return m[8] * a + m[9] * b + m[10] * c + m[11];
        }

        /** Whether left and right are swapped, which would turn the sides inside out. */
        boolean mirrored() {
            return m[0] * (m[5] * m[10] - m[6] * m[9]) - m[1] * (m[4] * m[10] - m[6] * m[8])
                    + m[2] * (m[4] * m[9] - m[5] * m[8]) < 0;
        }
    }

    interface Fill {
        int at(int x, int y, int z);
    }

    /** Recolours a side by the cell coordinates of its middle; 0 hides it. */
    interface Light {
        int at(int argb, double x, double y, double z);
    }

    private float[] corners = new float[1200];
    private int[] colors = new int[100];
    private int count;

    /** The pivot, in cells, becomes the origin. */
    static PixelModel of(int w, int h, int d, double px, double py, double pz, Fill fill) {
        return of(w, h, d, px, py, pz, true, fill);
    }

    /** Joins cubes only along a row, for models that light up or vanish row by row. */
    static PixelModel rows(int w, int h, int d, double px, double py, double pz, Fill fill) {
        return of(w, h, d, px, py, pz, false, fill);
    }

    private static PixelModel of(int w, int h, int d, double px, double py, double pz, boolean join, Fill fill) {
        PixelModel out = new PixelModel();
        int[] size = {w, h, d};
        int[] c = new int[3];
        int[][][] grid = new int[w][h][d];
        for (c[0] = 0; c[0] < w; c[0]++) {
            for (c[1] = 0; c[1] < h; c[1]++) {
                for (c[2] = 0; c[2] < d; c[2]++) {
                    grid[c[0]][c[1]][c[2]] = fill.at(c[0], c[1], c[2]);
                }
            }
        }
        for (int side = 0; side < 6; side++) {
            int axis = side / 2;
            int run = axis == 0 ? 2 : 0;
            int other = 3 - axis - run;
            int[] mask = new int[size[run] * size[other]];
            for (c[axis] = 0; c[axis] < size[axis]; c[axis]++) {
                for (int i = 0; i < mask.length; i++) {
                    c[run] = i % size[run];
                    c[other] = i / size[run];
                    mask[i] = open(grid, size, c, axis, side % 2);
                }
                for (int i = 0; i < mask.length; i++) {
                    if (mask[i] != 0) {
                        int from = i % size[run];
                        int low = i / size[run];
                        int[] span = grow(mask, size[run], from, low, join);
                        double[] a = new double[3];
                        a[axis] = c[axis] + 1 - side % 2;
                        a[run] = from;
                        a[other] = low;
                        out.side(axis, run, other, a, span, axis == 2 == (side % 2 == 1), new double[] {px, py, pz},
                                mask[i]);
                        clear(mask, size[run], from, low, span);
                    }
                }
            }
        }
        return out;
    }

    /** A picture as a thin card with a front and a back. The pivot counts from the lower left corner. */
    static PixelModel card(Pix p, double px, double py) {
        PixelModel all = of(p.w, p.h, 1, px, py, 0.5, (x, y, z) -> p.get(x, p.h - 1 - y));
        PixelModel out = new PixelModel();
        for (int i = 0; i < all.count; i++) {
            float[] side = Arrays.copyOfRange(all.corners, i * 12, i * 12 + 12);
            if (side[2] == side[5] && side[2] == side[8]) {
                for (int k = 2; k < 12; k += 3) {
                    side[k] *= 0.2f;
                }
                out.add(side, all.colors[i]);
            }
        }
        return out;
    }

    private static int open(int[][][] grid, int[] size, int[] c, int axis, int back) {
        int argb = grid[c[0]][c[1]][c[2]];
        int next = c[axis] + 1 - back * 2;
        if (argb == 0 || next < 0 || next >= size[axis]) {
            return argb;
        }
        return grid[axis == 0 ? next : c[0]][axis == 1 ? next : c[1]][axis == 2 ? next : c[2]] == 0 ? argb : 0;
    }

    /** How far the same colour reaches from a cell: along the row first, then over whole rows above it. */
    private static int[] grow(int[] mask, int wide, int from, int low, boolean join) {
        int argb = mask[low * wide + from];
        int w = 1;
        while (from + w < wide && mask[low * wide + from + w] == argb) {
            w++;
        }
        int h = 1;
        while (join && (low + h) * wide < mask.length) {
            for (int i = 0; i < w; i++) {
                if (mask[(low + h) * wide + from + i] != argb) {
                    return new int[] {w, h};
                }
            }
            h++;
        }
        return new int[] {w, h};
    }

    private static void clear(int[] mask, int wide, int from, int low, int[] span) {
        for (int i = 0; i < span[0] * span[1]; i++) {
            mask[(low + i / span[0]) * wide + from + i % span[0]] = 0;
        }
    }

    private void side(int axis, int run, int other, double[] a, int[] span, boolean turned, double[] pivot, int argb) {
        float[] p = new float[12];
        for (int i = 0; i < 4; i++) {
            int k = turned ? 3 - i : i;
            p[i * 3 + axis] = (float) (a[axis] - pivot[axis]);
            p[i * 3 + run] = (float) (a[run] + (k == 1 || k == 2 ? span[0] : 0) - pivot[run]);
            p[i * 3 + other] = (float) (a[other] + (k >= 2 ? span[1] : 0) - pivot[other]);
        }
        add(p, argb);
    }

    private void add(float[] p, int argb) {
        if (count == colors.length) {
            colors = Arrays.copyOf(colors, count * 2);
            corners = Arrays.copyOf(corners, count * 24);
        }
        System.arraycopy(p, 0, corners, count * 12, 12);
        colors[count++] = argb;
    }

    /**
     * The same model without the sides that look to -z. The surface behind them has the same colours and nothing is
     * culled, so a thin model seen from the back still looks whole.
     */
    PixelModel open() {
        PixelModel out = new PixelModel();
        for (int i = 0; i < count; i++) {
            float[] p = Arrays.copyOfRange(corners, i * 12, i * 12 + 12);
            boolean flat = p[2] == p[5] && p[2] == p[8];
            if (!flat || (p[3] - p[0]) * (p[7] - p[1]) > (p[4] - p[1]) * (p[6] - p[0])) {
                out.add(p, colors[i]);
            }
        }
        return out;
    }

    int sides() {
        return count;
    }

    /** A colour that stands for a tone, from 0 to 1, of whatever colours the model is drawn with. */
    static int dye(double tone) {
        return DYED << 24 | Math.clamp((int) Math.floor(tone * 7), 0, 6);
    }

    int color(int side, int[] dye) {
        int argb = colors[side];
        return argb >>> 24 == DYED && dye != null ? dye[argb & 7] : argb | 0xFF000000;
    }

    /** The middle of a side along one axis, in cells. */
    double middle(int side, int axis) {
        return (corners[side * 12 + axis] + corners[side * 12 + 6 + axis]) / 2;
    }

    void draw(Brush brush, Place at) {
        draw(brush, at, null, null);
    }

    void draw(Brush brush, Place at, int[] dye) {
        draw(brush, at, dye, null);
    }

    /** dye holds seven tones for the cells that have no colour of their own. */
    void draw(Brush brush, Place at, int[] dye, Light light) {
        boolean mirrored = at.mirrored();
        for (int i = 0; i < count; i++) {
            int argb = colors[i];
            if (argb >>> 24 == DYED && dye != null) {
                argb = dye[argb & 7];
            }
            if (light != null) {
                argb = light.at(argb, middle(i, 0), middle(i, 1), middle(i, 2));
            }
            if (argb >>> 24 < 3) {
                continue;
            }
            for (int c = 0; c < 4; c++) {
                int k = i * 12 + (mirrored ? 3 - c : c) * 3;
                float a = corners[k];
                float b = corners[k + 1];
                float d = corners[k + 2];
                brush.point(brush.plain, at.x(a, b, d), at.y(a, b, d), at.z(a, b, d), 0.5, 0.5, argb);
            }
        }
    }
}
