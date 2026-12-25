package sculpt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/** Triangles that can be made fewer without losing the shape. */
final class Mesh {
    private final List<double[]> points = new ArrayList<>();
    private final List<int[]> tris = new ArrayList<>();
    private List<List<Integer>> around;
    private double[][] error;
    private int[] version;
    private int alive;

    void point(double[] p) {
        points.add(p);
    }

    void triangle(int a, int b, int c) {
        tris.add(new int[] {a, b, c});
        alive++;
    }

    int count() {
        return alive;
    }

    double[] at(int i) {
        return points.get(i);
    }

    double far(int a, int b) {
        double[] p = points.get(a);
        double[] q = points.get(b);
        return Shapes.length(p[0] - q[0], p[1] - q[1], p[2] - q[2]);
    }

    int[][] triangles() {
        return tris.stream().filter(t -> t != null).toArray(int[][]::new);
    }

    double[] normal(int[] t) {
        double[] n = cross(points.get(t[0]), points.get(t[1]), points.get(t[2]));
        double l = Math.max(1e-12, Shapes.length(n[0], n[1], n[2]));
        return new double[] {n[0] / l, n[1] / l, n[2] / l};
    }

    private static double[] cross(double[] a, double[] b, double[] c) {
        double ux = b[0] - a[0];
        double uy = b[1] - a[1];
        double uz = b[2] - a[2];
        double vx = c[0] - a[0];
        double vy = c[1] - a[1];
        double vz = c[2] - a[2];
        return new double[] {uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx};
    }

    private record Move(double cost, int a, int b, int va, int vb, double[] to) {
    }

    /** Joins the points whose loss is noticed least, over and over. */
    void simplify(int goal, double longest) {
        around = new ArrayList<>();
        error = new double[points.size()][10];
        version = new int[points.size()];
        for (int i = 0; i < points.size(); i++) {
            around.add(new ArrayList<>());
        }
        for (int i = 0; i < tris.size(); i++) {
            int[] t = tris.get(i);
            double[] n = cross(points.get(t[0]), points.get(t[1]), points.get(t[2]));
            double l = Shapes.length(n[0], n[1], n[2]);
            for (int v : t) {
                around.get(v).add(i);
            }
            if (l < 1e-12) {
                continue;
            }
            double[] p = points.get(t[0]);
            double x = n[0] / l;
            double y = n[1] / l;
            double z = n[2] / l;
            double d = -(x * p[0] + y * p[1] + z * p[2]);
            double[] q = {x * x, x * y, x * z, x * d, y * y, y * z, y * d, z * z, z * d, d * d};
            for (int v : t) {
                for (int k = 0; k < 10; k++) {
                    error[v][k] += q[k] * l;
                }
            }
        }
        PriorityQueue<Move> open = new PriorityQueue<>((a, b) -> Double.compare(a.cost, b.cost));
        for (int[] t : tris) {
            for (int k = 0; k < 3; k++) {
                if (t[k] < t[(k + 1) % 3]) {
                    offer(open, t[k], t[(k + 1) % 3]);
                }
            }
        }
        int before = Integer.MAX_VALUE;
        while (alive > goal) {
            if (open.isEmpty()) {
                // What could not be joined at first may fit by now.
                if (alive > before * 0.99) {
                    break;
                }
                before = alive;
                for (int[] t : tris) {
                    for (int k = 0; t != null && k < 3; k++) {
                        if (t[k] < t[(k + 1) % 3]) {
                            offer(open, t[k], t[(k + 1) % 3]);
                        }
                    }
                }
                continue;
            }
            Move m = open.poll();
            if (version[m.a] != m.va || version[m.b] != m.vb || around.get(m.a) == null || around.get(m.b) == null) {
                continue;
            }
            int[] near = neighbours(m.a);
            int[] other = neighbours(m.b);
            int shared = 0;
            boolean bad = false;
            for (int v : near) {
                shared += Arrays.binarySearch(other, v) >= 0 ? 1 : 0;
                bad |= v != m.b && far(m.to, v) > longest;
            }
            for (int v : other) {
                bad |= v != m.a && far(m.to, v) > longest;
            }
            // Later on tiny holes may close, which thin things are full of.
            if (bad || shared < 2 || shared > (before == Integer.MAX_VALUE ? 2 : 4) || flips(m.a, m.b, m.to) || flips(m.b, m.a, m.to)) {
                continue;
            }
            points.set(m.a, m.to);
            for (int k = 0; k < 10; k++) {
                error[m.a][k] += error[m.b][k];
            }
            for (int i : around.get(m.b)) {
                int[] t = tris.get(i);
                if (t == null) {
                    continue;
                }
                if (t[0] == m.a || t[1] == m.a || t[2] == m.a) {
                    tris.set(i, null);
                    alive--;
                } else {
                    for (int k = 0; k < 3; k++) {
                        t[k] = t[k] == m.b ? m.a : t[k];
                    }
                    around.get(m.a).add(i);
                }
            }
            around.set(m.b, null);
            around.get(m.a).removeIf(i -> tris.get(i) == null);
            version[m.a]++;
            for (int v : neighbours(m.a)) {
                offer(open, m.a, v);
            }
        }
    }

    private double far(double[] p, int v) {
        double[] q = points.get(v);
        return Shapes.length(p[0] - q[0], p[1] - q[1], p[2] - q[2]);
    }

    private int[] neighbours(int v) {
        return around.get(v).stream().map(tris::get).filter(t -> t != null).flatMapToInt(Arrays::stream).filter(o -> o != v)
                .distinct().sorted().toArray();
    }

    /** Whether a triangle would turn over or become a needle. */
    private boolean flips(int a, int b, double[] to) {
        for (int i : around.get(a)) {
            int[] t = tris.get(i);
            if (t == null || t[0] == b || t[1] == b || t[2] == b) {
                continue;
            }
            double[] p = points.get(t[0]);
            double[] q = points.get(t[1]);
            double[] r = points.get(t[2]);
            double[] before = cross(p, q, r);
            p = t[0] == a ? to : p;
            q = t[1] == a ? to : q;
            r = t[2] == a ? to : r;
            double[] after = cross(p, q, r);
            double la = Shapes.length(before[0], before[1], before[2]);
            double lb = Shapes.length(after[0], after[1], after[2]);
            double edge = Math.max(dist(p, q), Math.max(dist(q, r), dist(r, p)));
            if (lb < 0.04 * edge * edge || Baker.dot(before, after) < 0.35 * la * lb) {
                return true;
            }
        }
        return false;
    }

    private static double dist(double[] a, double[] b) {
        return Shapes.length(a[0] - b[0], a[1] - b[1], a[2] - b[2]);
    }

    private void offer(PriorityQueue<Move> open, int a, int b) {
        double[] q = new double[10];
        for (int k = 0; k < 10; k++) {
            q[k] = error[a][k] + error[b][k];
        }
        double[] p = points.get(a);
        double[] r = points.get(b);
        double length = dist(p, r);
        double[] best = null;
        double least = 1e18;
        double[] mid = {(p[0] + r[0]) / 2, (p[1] + r[1]) / 2, (p[2] + r[2]) / 2};
        double[] ideal = solve(q);
        for (double[] c : new double[][] {ideal, mid, p, r}) {
            if (c == null || dist(c, mid) > length) {
                continue;
            }
            double e = cost(q, c);
            if (e < least - 1e-9) {
                least = e;
                best = c;
            }
        }
        if (best != null) {
            open.add(new Move(Math.max(0, least) + 1e-5 * length * length * length, a, b, version[a], version[b], best.clone()));
        }
    }

    private static double cost(double[] q, double[] p) {
        double x = p[0];
        double y = p[1];
        double z = p[2];
        return q[0] * x * x + 2 * q[1] * x * y + 2 * q[2] * x * z + 2 * q[3] * x + q[4] * y * y + 2 * q[5] * y * z + 2 * q[6] * y
                + q[7] * z * z + 2 * q[8] * z + q[9];
    }

    private static double[] solve(double[] q) {
        double a = q[0];
        double b = q[1];
        double c = q[2];
        double d = q[4];
        double e = q[5];
        double f = q[7];
        double det = a * (d * f - e * e) - b * (b * f - e * c) + c * (b * e - d * c);
        double size = a + d + f;
        if (Math.abs(det) < 1e-4 * size * size * size) {
            return null;
        }
        double x = -q[3];
        double y = -q[6];
        double z = -q[8];
        return new double[] {(x * (d * f - e * e) - b * (y * f - e * z) + c * (y * e - d * z)) / det,
            (a * (y * f - e * z) - x * (b * f - e * c) + c * (b * z - y * c)) / det,
            (a * (d * z - y * e) - b * (b * z - y * c) + x * (b * e - d * c)) / det};
    }
}
