package com.vinixy.vista.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Surfaces of one knife. y runs from the handle to the tip, the edge is on the side of negative x and the flat sides look
 * along z. Every corner has a place, a direction it faces, a place in the knife's picture and how much of the light in
 * the surroundings it throws back.
 */
public final class KnifeMesh {
    /**
     * Numbers for each corner: x y z, nx ny nz, u v, shade, mirror, and the way straight up from the surface, which is the
     * same for all surfaces that meet there.
     */
    public static final int STRIDE = 13;

    /** What a surface is made of, and the rows of the picture in which it is painted. */
    enum Stuff {
        BLADE(0, 128, 0.62), EDGE(104, 16, 1), METAL(0, 40, 0.8), GRIP(40, 64, 0.16), ACCENT(120, 8, 0.9);

        final int row;
        final int rows;
        final double mirror;

        Stuff(int row, int rows, double mirror) {
            this.row = row;
            this.rows = rows;
            this.mirror = mirror;
        }
    }

    /** A cut through a bar at a place from 0 to 1 along it: points around it, always the same number. */
    interface Ring {
        double[][] at(double s);
    }

    /** Where on the picture of the blade a point belongs: x and y as if the blade was straight. */
    interface Unrolled {
        double[] at(double s, int k, double[] point);
    }

    /** Set while a round bar is built: its surfaces look bent instead of flat. */
    private boolean soft;
    private final List<List<float[]>> parts = new ArrayList<>();
    private float[][] ready;

    KnifeMesh(int joints) {
        for (int i = 0; i < joints; i++) {
            parts.add(new ArrayList<>());
        }
    }

    /** All corners of a part, four for each surface. */
    public float[] part(int joint) {
        return ready[joint];
    }

    KnifeMesh done() {
        ready = new float[parts.size()][];
        for (int j = 0; j < ready.length; j++) {
            List<float[]> all = parts.get(j);
            ready[j] = new float[all.size() * STRIDE];
            for (int i = 0; i < all.size(); i++) {
                System.arraycopy(all.get(i), 0, ready[j], i * STRIDE, STRIDE);
            }
        }
        return this;
    }

    /**
     * A bar through rings at the given places. Sides are smooth along the bar and sharp around it. stuff has one entry for
     * each side, or a single one for all.
     */
    void bar(int joint, double[] places, Ring shape, Unrolled unrolled, double shade, boolean caps, Stuff... stuff) {
        int n = places.length;
        double[][][] ring = new double[n][][];
        for (int i = 0; i < n; i++) {
            ring[i] = shape.at(places[i]);
        }
        int m = ring[0].length;
        double[][][] face = new double[n - 1][m][];
        double out = 0;
        for (int i = 0; i < n - 1; i++) {
            double[] middle = middle(ring[i]);
            for (int k = 0; k < m; k++) {
                double[] a = ring[i][k];
                double[] b = ring[i][(k + 1) % m];
                double[] c = ring[i + 1][(k + 1) % m];
                double[] d = ring[i + 1][k];
                double[] f = cross(minus(c, a), minus(d, b));
                face[i][k] = f;
                out += dot(f, minus(a, middle)) + dot(f, minus(b, middle));
            }
        }
        double sign = out < 0 ? -1 : 1;
        double[] around = new double[m + 1];
        for (int k = 0; k < m; k++) {
            around[k + 1] = around[k] + length(minus(ring[n / 2][(k + 1) % m], ring[n / 2][k]));
        }
        for (int i = 0; i < n - 1; i++) {
            for (int k = 0; k < m; k++) {
                if (length(face[i][k]) < 1e-9) {
                    continue;
                }
                Stuff s = stuff[stuff.length == 1 ? 0 : k];
                double[] own = unit(face[i][k], sign);
                double[] start = i == 0 ? own : blended(own, unit(face[i - 1][k], sign));
                double[] end = i == n - 2 ? own : blended(own, unit(face[i + 1][k], sign));
                int next = (k + 1) % m;
                float[][] corner = {
                    corner(s, unrolled, places[i], k, k, ring[i][k], start, around, shade),
                    corner(s, unrolled, places[i], next, k + 1, ring[i][next], start, around, shade),
                    corner(s, unrolled, places[i + 1], next, k + 1, ring[i + 1][next], end, around, shade),
                    corner(s, unrolled, places[i + 1], k, k, ring[i + 1][k], end, around, shade)};
                lift(corner[0], face, i, k, sign);
                lift(corner[1], face, i, next, sign);
                lift(corner[2], face, i + 1, next, sign);
                lift(corner[3], face, i + 1, k, sign);
                for (int c = 0; soft && c < 4; c++) {
                    System.arraycopy(corner[c], 10, corner[c], 3, 3);
                }
                add(joint, corner, sign);
            }
        }
        if (caps) {
            cap(joint, ring[0], minus(middle(ring[0]), middle(ring[1])), stuff[0], shade);
            cap(joint, ring[n - 1], minus(middle(ring[n - 1]), middle(ring[n - 2])), stuff[0], shade);
        }
    }

    /** A bar without flat sides, such as a wooden handle. */
    void round(int joint, double[] places, Ring shape, Stuff stuff, boolean caps) {
        soft = true;
        bar(joint, places, shape, null, 1, caps, stuff);
        soft = false;
    }

    private void cap(int joint, double[][] ring, double[] direction, Stuff s, double shade) {
        double[] middle = middle(ring);
        double[] normal = unit(direction, 1);
        double[] none = new double[ring.length + 1];
        for (int k = 0; k < ring.length; k++) {
            double[] a = ring[k];
            double[] b = ring[(k + 1) % ring.length];
            double[] f = cross(minus(a, middle), minus(b, middle));
            if (length(f) < 1e-9) {
                continue;
            }
            float[][] corner = {corner(s, null, 0.5, 0, 0, middle, normal, none, shade),
                corner(s, null, 0.5, 0, 0, a, normal, none, shade), corner(s, null, 0.5, 0, 0, b, normal, none, shade),
                corner(s, null, 0.5, 0, 0, middle, normal, none, shade)};
            add(joint, corner, dot(f, normal));
        }
    }

    private void add(int joint, float[][] corner, double sign) {
        for (int k = 0; k < 4; k++) {
            parts.get(joint).add(corner[sign < 0 ? 3 - k : k]);
        }
    }

    private static float[] corner(Stuff s, Unrolled unrolled, double place, int k, int step, double[] p, double[] n,
                                  double[] around, double shade) {
        double u;
        double v;
        if (s == Stuff.BLADE) {
            double[] flat = unrolled == null ? p : unrolled.at(place, k, p);
            u = Math.clamp(FinishKnife.column(flat[0]), 0.1, 63.9);
            v = Math.clamp(FinishKnife.row(flat[1]), 0.1, 127.9);
        } else {
            double all = around[around.length - 1];
            u = 64.5 + 63 * Math.clamp(place, 0, 1);
            v = s.row + 0.2 + (s.rows - 0.4) * (all == 0 ? 0.4 : around[step] / all);
        }
        return new float[] {(float) p[0], (float) p[1], (float) p[2], (float) n[0], (float) n[1], (float) n[2],
            (float) (u / FinishKnife.SIZE), (float) (v / FinishKnife.SIZE), (float) shade, (float) s.mirror, (float) n[0],
            (float) n[1], (float) n[2]};
    }

    /** The middle between all surfaces around the corner k of ring i. */
    private static void lift(float[] corner, double[][][] face, int i, int k, double sign) {
        double[] sum = new double[3];
        int m = face[0].length;
        for (int a = Math.max(0, i - 1); a <= Math.min(face.length - 1, i); a++) {
            for (int b : new int[] {k, (k + m - 1) % m}) {
                if (length(face[a][b]) > 1e-9) {
                    double[] n = unit(face[a][b], sign);
                    sum = new double[] {sum[0] + n[0], sum[1] + n[1], sum[2] + n[2]};
                }
            }
        }
        double[] up = unit(sum, 1);
        for (int j = 0; j < 3; j++) {
            corner[10 + j] = (float) up[j];
        }
    }

    /** Neighbours that nearly face the same way look round, others keep a crease between them. */
    private static double[] blended(double[] own, double[] other) {
        return dot(own, other) < 0.72 ? own : unit(new double[] {own[0] + other[0], own[1] + other[1], own[2] + other[2]}, 1);
    }

    private static double[] middle(double[][] ring) {
        double[] m = new double[3];
        for (double[] p : ring) {
            for (int i = 0; i < 3; i++) {
                m[i] += p[i] / ring.length;
            }
        }
        return m;
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double length(double[] a) {
        return Math.sqrt(dot(a, a));
    }

    private static double[] unit(double[] a, double sign) {
        double l = length(a);
        return l < 1e-9 ? new double[] {0, 0, 1} : new double[] {a[0] / l * sign, a[1] / l * sign, a[2] / l * sign};
    }
}
