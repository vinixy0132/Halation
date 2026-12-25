package sculpt;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.zip.Deflater;
import java.util.zip.GZIPOutputStream;

/** Turns a Model into a light mesh whose picture holds all the fine detail, and writes it for the game. */
final class Baker {
    private record Quad(int[] v, int[] n, boolean half, int w, int h, int[] at) {
    }

    private final Model m;

    private Baker(Model m) {
        this.m = m;
    }

    static String bake(Model m, Path folder) throws IOException {
        long start = System.nanoTime();
        Baker b = new Baker(m);
        b.boxes();
        Mesh mesh = b.surface();
        int before = mesh.count();
        mesh.simplify(m.quads * 2, m.longest);
        List<Quad> quads = b.quads(mesh);
        int[] size = pack(quads);
        int[][] art = b.paint(mesh, quads, size);
        byte[] raw = b.write(mesh, quads, size, art);
        Files.createDirectories(folder);
        Files.write(folder.resolve(m.name + ".gz"), raw);
        return String.format("%-18s %7d -> %5d quads, picture %d x %d, %d kB, %.1f s", m.name, before, quads.size(), size[0],
                size[1], raw.length / 1024, (System.nanoTime() - start) / 1e9);
    }

    /** Finds out where each part is, so that far ones can be skipped. */
    private void boxes() {
        double s = Math.max(0.6, m.step);
        IntStream.range(0, m.parts.size()).parallel().forEach(i -> {
            Model.Part p = m.parts.get(i);
            double[] box = {1e9, 1e9, 1e9, -1e9, -1e9, -1e9};
            for (double x = m.low[0]; x <= m.high[0]; x += s) {
                for (double y = m.low[1]; y <= m.high[1]; y += s) {
                    for (double z = m.low[2]; z <= m.high[2]; z += s) {
                        if (p.form.at(x, y, z) < s * 1.2) {
                            box[0] = Math.min(box[0], x - s);
                            box[1] = Math.min(box[1], y - s);
                            box[2] = Math.min(box[2], z - s);
                            box[3] = Math.max(box[3], x + s);
                            box[4] = Math.max(box[4], y + s);
                            box[5] = Math.max(box[5], z + s);
                        }
                    }
                }
            }
            p.box = box;
        });
    }

    private void slope(double x, double y, double z, double e, boolean fine, double[] out) {
        out[0] = m.at(x + e, y, z, fine, null) - m.at(x - e, y, z, fine, null);
        out[1] = m.at(x, y + e, z, fine, null) - m.at(x, y - e, z, fine, null);
        out[2] = m.at(x, y, z + e, fine, null) - m.at(x, y, z - e, fine, null);
        double l = Shapes.length(out[0], out[1], out[2]);
        out[3] = l / (2 * e);
        for (int k = 0; k < 3; k++) {
            out[k] /= Math.max(1e-12, l);
        }
    }

    /** Moves a point onto the surface. */
    private void settle(double[] p, boolean fine, int times, double most) {
        double[] g = new double[4];
        for (int i = 0; i < times; i++) {
            double d = m.at(p[0], p[1], p[2], fine, null);
            slope(p[0], p[1], p[2], 0.04, fine, g);
            if (g[3] < 0.05) {
                return;
            }
            double go = Shapes.clamp(d / Math.max(0.5, g[3]), -most, most);
            for (int k = 0; k < 3; k++) {
                p[k] -= g[k] * go;
            }
        }
    }

    private Mesh surface() {
        double s = m.step;
        int nx = (int) Math.ceil((m.high[0] - m.low[0]) / s) + 2;
        int ny = (int) Math.ceil((m.high[1] - m.low[1]) / s) + 2;
        int nz = (int) Math.ceil((m.high[2] - m.low[2]) / s) + 2;
        float[] d = new float[nx * ny * nz];
        IntStream.range(0, nz).parallel().forEach(k -> {
            for (int j = 0; j < ny; j++) {
                for (int i = 0; i < nx; i++) {
                    boolean rim = i == 0 || j == 0 || k == 0 || i == nx - 1 || j == ny - 1 || k == nz - 1;
                    double v = m.at(m.low[0] + (i - 0.5) * s, m.low[1] + (j - 0.5) * s, m.low[2] + (k - 0.5) * s, false, null);
                    d[(k * ny + j) * nx + i] = (float) (rim ? Math.max(v, 0.01) : v == 0 ? 1e-6 : v);
                }
            }
        });
        Mesh out = new Mesh();
        int[] id = new int[d.length];
        Arrays.fill(id, -1);
        int[] step = {1, nx, nx * ny};
        List<double[]> points = new ArrayList<>();
        for (int k = 0; k + 1 < nz; k++) {
            for (int j = 0; j + 1 < ny; j++) {
                for (int i = 0; i + 1 < nx; i++) {
                    int at = (k * ny + j) * nx + i;
                    double[] sum = new double[3];
                    int n = 0;
                    for (int axis = 0; axis < 3; axis++) {
                        int u = (axis + 1) % 3;
                        int v = (axis + 2) % 3;
                        for (int c = 0; c < 4; c++) {
                            int a = at + (c & 1) * step[u] + (c >> 1) * step[v];
                            float da = d[a];
                            float db = d[a + step[axis]];
                            if (da < 0 != db < 0) {
                                sum[axis] += da / (da - db);
                                sum[u] += c & 1;
                                sum[v] += c >> 1;
                                n++;
                            }
                        }
                    }
                    if (n > 0) {
                        id[at] = points.size();
                        points.add(new double[] {m.low[0] + (i - 0.5 + sum[0] / n) * s, m.low[1] + (j - 0.5 + sum[1] / n) * s,
                            m.low[2] + (k - 0.5 + sum[2] / n) * s});
                    }
                }
            }
        }
        points.parallelStream().forEach(p -> settle(p, false, 3, s * 0.5));
        points.forEach(out::point);
        for (int k = 1; k + 1 < nz; k++) {
            for (int j = 1; j + 1 < ny; j++) {
                for (int i = 1; i + 1 < nx; i++) {
                    int at = (k * ny + j) * nx + i;
                    for (int axis = 0; axis < 3; axis++) {
                        float da = d[at];
                        float db = d[at + step[axis]];
                        if (da < 0 == db < 0) {
                            continue;
                        }
                        int u = step[(axis + 1) % 3];
                        int v = step[(axis + 2) % 3];
                        int a = id[at - u - v];
                        int b = id[at - v];
                        int c = id[at];
                        int e = id[at - u];
                        if (da < 0) {
                            out.triangle(a, b, c);
                            out.triangle(a, c, e);
                        } else {
                            out.triangle(a, c, b);
                            out.triangle(a, e, c);
                        }
                    }
                }
            }
        }
        return out;
    }

    // From triangles to quads with a place in the picture

    private List<Quad> quads(Mesh mesh) {
        int[][] tris = mesh.triangles();
        double[][] n = new double[tris.length][];
        Map<Long, int[]> edges = new HashMap<>();
        for (int i = 0; i < tris.length; i++) {
            n[i] = mesh.normal(tris[i]);
            for (int k = 0; k < 3; k++) {
                int a = tris[i][k];
                int b = tris[i][(k + 1) % 3];
                edges.computeIfAbsent((long) Math.min(a, b) << 32 | Math.max(a, b), x -> new int[] {-1, -1});
                int[] e = edges.get((long) Math.min(a, b) << 32 | Math.max(a, b));
                e[e[0] < 0 ? 0 : 1] = i;
            }
        }
        // Around each point, triangles that meet softly share a normal.
        int[][] group = new int[tris.length][3];
        int groups = 0;
        for (int[] g : group) {
            Arrays.fill(g, -1);
        }
        double limit = Math.cos(Math.toRadians(m.crease));
        for (int i = 0; i < tris.length; i++) {
            for (int k = 0; k < 3; k++) {
                if (group[i][k] >= 0) {
                    continue;
                }
                int v = tris[i][k];
                int id = groups++;
                List<Integer> open = new ArrayList<>(List.of(i));
                group[i][k] = id;
                while (!open.isEmpty()) {
                    int t = open.removeLast();
                    for (int c = 0; c < 3; c++) {
                        int a = tris[t][c];
                        int b = tris[t][(c + 1) % 3];
                        if (a != v && b != v) {
                            continue;
                        }
                        int[] e = edges.get((long) Math.min(a, b) << 32 | Math.max(a, b));
                        int other = e[0] == t ? e[1] : e[0];
                        if (other < 0 || dot(n[t], n[other]) < limit) {
                            continue;
                        }
                        int corner = tris[other][0] == v ? 0 : tris[other][1] == v ? 1 : 2;
                        if (group[other][corner] < 0) {
                            group[other][corner] = id;
                            open.add(other);
                        }
                    }
                }
            }
        }
        record Pair(double score, int a, int b, int from, int to) {
        }

        List<Pair> pairs = new ArrayList<>();
        for (Map.Entry<Long, int[]> e : edges.entrySet()) {
            int a = e.getValue()[0];
            int b = e.getValue()[1];
            int p = (int) (e.getKey() >> 32);
            int q = (int) (long) e.getKey();
            // Both have to agree on which way the surface faces along the edge they share.
            if (b < 0 || dot(n[a], n[b]) < 0.2 || group[a][at(tris[a], p)] != group[b][at(tris[b], p)]
                    || group[a][at(tris[a], q)] != group[b][at(tris[b], q)]) {
                continue;
            }
            // The best pairs share the longest edge of both and lie flat.
            double score = mesh.far(p, q) / Math.max(longest(mesh, tris[a]), longest(mesh, tris[b])) + dot(n[a], n[b]);
            pairs.add(new Pair(score, a, b, p, q));
        }
        pairs.sort((x, y) -> x.score != y.score ? Double.compare(y.score, x.score) : x.a != y.a ? x.a - y.a : x.b - y.b);
        boolean[] used = new boolean[tris.length];
        List<Quad> out = new ArrayList<>();
        // Triangles with few partners left choose first, so that hardly any stays alone.
        List<List<Pair>> mine = new ArrayList<>();
        for (int i = 0; i < tris.length; i++) {
            mine.add(new ArrayList<>());
        }
        for (Pair p : pairs) {
            mine.get(p.a).add(p);
            mine.get(p.b).add(p);
        }
        List<java.util.ArrayDeque<Integer>> turn = List.of(new java.util.ArrayDeque<>(), new java.util.ArrayDeque<>(), new java.util.ArrayDeque<>());
        for (int i = 0; i < tris.length; i++) {
            if (!mine.get(i).isEmpty()) {
                turn.get(mine.get(i).size() - 1).add(i);
            }
        }
        List<Pair> chosen = new ArrayList<>();
        while (true) {
            Integer next = !turn.get(0).isEmpty() ? turn.get(0).poll() : !turn.get(1).isEmpty() ? turn.get(1).poll() : turn.get(2).poll();
            if (next == null) {
                break;
            }
            if (used[next]) {
                continue;
            }
            Pair best = null;
            for (Pair p : mine.get(next)) {
                if (!used[p.a] && !used[p.b] && (best == null || p.score > best.score)) {
                    best = p;
                }
            }
            if (best == null) {
                continue;
            }
            chosen.add(best);
            used[best.a] = used[best.b] = true;
            for (int t : new int[] {best.a, best.b}) {
                for (Pair p : mine.get(t)) {
                    int other = p.a == t ? p.b : p.a;
                    int left = 0;
                    for (Pair o : mine.get(other)) {
                        left += used[o.a == other ? o.b : o.a] ? 0 : 1;
                    }
                    if (!used[other] && left > 0) {
                        turn.get(left - 1).add(other);
                    }
                }
            }
        }
        for (Pair p : chosen) {
            // Corners 0 and 2 lie on the shared edge, 1 belongs to the first triangle and 3 to the second.
            int k = 0;
            while (tris[p.a][k] == p.from || tris[p.a][k] == p.to) {
                k++;
            }
            int j = 0;
            while (tris[p.b][j] == p.from || tris[p.b][j] == p.to) {
                j++;
            }
            int[] a = tris[p.a];
            int[] ga = group[p.a];
            out.add(quad(mesh, new int[] {a[(k + 2) % 3], a[k], a[(k + 1) % 3], tris[p.b][j]},
                    new int[] {ga[(k + 2) % 3], ga[k], ga[(k + 1) % 3], group[p.b][j]}, false));
        }
        for (int i = 0; i < tris.length; i++) {
            if (!used[i]) {
                int[] t = tris[i];
                int[] g = group[i];
                out.add(quad(mesh, new int[] {t[0], t[1], t[2], t[2]}, new int[] {g[0], g[1], g[2], g[2]}, true));
            }
        }
        normals = groups;
        return out;
    }

    private static int at(int[] t, int v) {
        return t[0] == v ? 0 : t[1] == v ? 1 : 2;
    }

    private int normals;

    private Quad quad(Mesh mesh, int[] v, int[] g, boolean half) {
        double w = mesh.far(v[0], v[1]);
        double h = mesh.far(v[1], v[2]);
        if (!half) {
            w = Math.max(w, mesh.far(v[3], v[2]));
            h = Math.max(h, mesh.far(v[0], v[3]));
        }
        return new Quad(v, g, half, Math.clamp((int) Math.ceil(w * m.sharp), 1, 250), Math.clamp((int) Math.ceil(h * m.sharp), 1, 250), new int[2]);
    }

    private static double longest(Mesh mesh, int[] t) {
        return Math.max(mesh.far(t[0], t[1]), Math.max(mesh.far(t[1], t[2]), mesh.far(t[2], t[0])));
    }

    static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static int[] pack(List<Quad> quads) {
        long area = 0;
        int widest = 0;
        for (Quad q : quads) {
            area += (long) q.w * q.h;
            widest = Math.max(widest, q.w);
        }
        int width = Math.max(widest, (int) Math.ceil(Math.sqrt(area * 1.06)));
        List<Quad> order = new ArrayList<>(quads);
        order.sort((a, b) -> a.h != b.h ? b.h - a.h : b.w - a.w);
        // A skyline: every quad goes where it ends up highest.
        int[] line = new int[width];
        int height = 0;
        for (Quad q : order) {
            int best = 0;
            int least = Integer.MAX_VALUE;
            for (int x = 0; x + q.w <= width; x++) {
                int y = 0;
                for (int i = 0; i < q.w && y < least; i++) {
                    y = Math.max(y, line[x + i]);
                }
                if (y < least) {
                    least = y;
                    best = x;
                }
            }
            q.at[0] = best;
            q.at[1] = least;
            Arrays.fill(line, best, best + q.w, least + q.h);
            height = Math.max(height, least + q.h);
        }
        return new int[] {width, height};
    }

    // The picture

    private int[][] paint(Mesh mesh, List<Quad> quads, int[] size) {
        int[] art = new int[size[0] * size[1]];
        int[] glow = m.glows ? new int[art.length] : null;
        quads.parallelStream().forEach(q -> {
            double[][] p = new double[4][];
            for (int i = 0; i < 4; i++) {
                p[i] = mesh.at(q.v[i]);
            }
            double[] sum = new double[6];
            for (int j = 0; j < q.h; j++) {
                for (int i = 0; i < q.w; i++) {
                    if (q.half && (i + 0.5) / q.w < (j - 1.5) / q.h) {
                        continue;
                    }
                    Arrays.fill(sum, 0);
                    int dyed = 0;
                    double[] free = {-1};
                    for (int s = 0; s < 4; s += DRAFT ? 4 : 1) {
                        double u = (i + 0.25 + (s & 1) * 0.5) / q.w;
                        double v = (j + 0.25 + (s >> 1) * 0.5) / q.h;
                        if (q.half) {
                            v = Math.min(u, v);
                        }
                        double[] a = new double[3];
                        for (int k = 0; k < 3; k++) {
                            a[k] = u >= v ? p[0][k] + u * (p[1][k] - p[0][k]) + v * (p[2][k] - p[1][k])
                                    : p[0][k] + v * (p[3][k] - p[0][k]) + u * (p[2][k] - p[3][k]);
                        }
                        dyed += color(a, sum, free) ? 1 : 0;
                    }
                    for (int k = 0; DRAFT && k < 6; k++) {
                        sum[k] *= 4;
                    }
                    dyed *= DRAFT ? 4 : 1;
                    int at = (q.at[1] + j) * size[0] + q.at[0] + i;
                    art[at] = (dyed >= 2 ? 254 : 255) << 24 | pack(sum, 0);
                    if (glow != null) {
                        glow[at] = 0xFF000000 | pack(sum, 3);
                    }
                }
            }
        });
        return new int[][] {art, glow};
    }

    private static int pack(double[] sum, int from) {
        int out = 0;
        for (int k = 0; k < 3; k++) {
            out = out << 8 | (int) Math.round(Shapes.clamp(sum[from + k] / 4, 0, 1) * 85) * 3;
        }
        return out;
    }

    /** Quick and rough, to look at a shape while working on it. */
    private static final boolean DRAFT = Boolean.getBoolean("draft");
    private static final double[][] RAYS = rays(DRAFT ? 6 : 14);

    /** Directions spread evenly over a half ball around the z axis. */
    private static double[][] rays(int n) {
        double[][] out = new double[n][];
        for (int i = 0; i < n; i++) {
            double z = Math.sqrt((i + 0.5) / n);
            double r = Math.sqrt(1 - z * z);
            double a = i * 2.399963;
            out[i] = new double[] {Math.cos(a) * r, Math.sin(a) * r, z};
        }
        return out;
    }

    /** How open the place is to its surroundings: 1 is free, 0 deep in a crack. */
    private double open(double[] p, double[] n) {
        double[] t = Math.abs(n[1]) < 0.9 ? new double[] {-n[2], 0, n[0]} : new double[] {0, n[2], -n[1]};
        double l = Shapes.length(t[0], t[1], t[2]);
        double tx = t[0] / l;
        double ty = t[1] / l;
        double tz = t[2] / l;
        double bx = n[1] * tz - n[2] * ty;
        double by = n[2] * tx - n[0] * tz;
        double bz = n[0] * ty - n[1] * tx;
        double sum = 0;
        for (double[] r : RAYS) {
            double dx = tx * r[0] + bx * r[1] + n[0] * r[2];
            double dy = ty * r[0] + by * r[1] + n[1] * r[2];
            double dz = tz * r[0] + bz * r[1] + n[2] * r[2];
            double go = 0.22;
            double free = 1;
            for (int i = 0; i < 7 && go < 6; i++) {
                double d = m.at(p[0] + dx * go, p[1] + dy * go, p[2] + dz * go, go < 1.2, null);
                free = Math.min(free, 0.5 + 2.2 * d / go);
                if (free <= 0) {
                    // Far things only darken a little.
                    free = Shapes.clamp(go / 7, 0, 1);
                    break;
                }
                go += Math.max(0.12, Math.abs(d) * 0.9);
            }
            sum += Shapes.clamp(free, 0, 1);
        }
        return 0.2 + 0.8 * sum / RAYS.length;
    }

    /** free keeps how open the place is, which is worked out once for each pixel. */
    private boolean color(double[] p, double[] sum, double[] free) {
        settle(p, false, 4, 0.8);
        settle(p, true, 3, 0.4);
        int[] which = {0};
        m.at(p[0], p[1], p[2], true, which);
        double[] n = new double[4];
        slope(p[0], p[1], p[2], 0.07, true, n);
        Spot s = new Spot();
        s.clear();
        s.x = p[0];
        s.y = p[1];
        s.z = p[2];
        s.nx = n[0];
        s.ny = n[1];
        s.nz = n[2];
        m.parts.get(which[0]).paint.at(s);
        if (free[0] < 0) {
            free[0] = open(p, n);
        }
        double open = Shapes.mix(1, free[0], s.shade);
        // Rounder than flat means an edge, which catches light and wears off first.
        double e = 0.22;
        double bend = 0;
        for (int k = 0; k < 3; k++) {
            double[] o = new double[3];
            o[k] = 1;
            double c = n[k];
            for (int j = 0; j < 3; j++) {
                o[j] = (o[j] - n[j] * c) * e;
            }
            bend += m.at(p[0] + o[0], p[1] + o[1], p[2] + o[2], true, null) + m.at(p[0] - o[0], p[1] - o[1], p[2] - o[2], true, null);
        }
        double edge = Shapes.clamp(bend / e * 0.9 - 0.1, 0, 1);
        double up = -n[1];
        double light = Shapes.mix(1, (0.86 + 0.2 * up) * Math.pow(open, 0.85) * 1.12, s.shade * m.contrast);
        double[] c = {s.r, s.g, s.b};
        double level = Math.max(1e-4, Math.max(c[0], Math.max(c[1], c[2])));
        // The viewer usually looks at it from the side, from wherever this place faces.
        double flat = Math.max(1e-6, Math.hypot(n[0], n[2]));
        double vx = n[0] / flat;
        double vz = n[2] / flat;
        double nv = n[0] * vx + n[2] * vz;
        double ry = 2 * nv * n[1];
        double side = Math.atan2(n[2], n[0]);
        double sky = -ry;
        double mirror = 0.34 + 0.36 * Shapes.smooth(-0.9, -0.1, sky) - 0.34 * Shapes.smooth(-0.08, 0.06, sky) * (1 - Shapes.smooth(0.12, 0.5, sky))
                + 0.42 * Shapes.smooth(0.2, 0.62, sky) - 0.2 * Shapes.smooth(0.75, 1, sky) + 0.07 * Math.sin(side * 3 + 1) + 0.05 * Math.sin(side * 7);
        double glint = 0;
        for (int i = 0; i < 3; i++) {
            double a = i * Math.TAU / 3 - 2.1;
            double h = n[0] * Math.cos(a) * 0.62 + n[2] * Math.sin(a) * 0.62 + up * 0.78;
            glint += Math.pow(Math.max(0, h), 42);
        }
        for (int k = 0; k < 3; k++) {
            // Shadows get richer, not just darker.
            double pure = c[k] / level;
            double plain = c[k] * light * Math.pow(pure, Math.max(0, 1 - light) * 0.9);
            double tone = Shapes.clamp(mirror * (0.45 + 0.55 * open), 0, 1);
            double shine = tone < 0.5 ? c[k] * tone * 2 * Math.pow(pure, (0.5 - tone) * 1.6) : c[k] + (1 - c[k]) * (tone - 0.5) * (0.5 + 0.7 * pure);
            double v = Shapes.mix(plain, shine, s.metal);
            v += (1 - v) * Shapes.clamp(s.wear * edge * 0.6 * open + s.gloss * glint * open, 0, 1) * (0.55 + 0.45 * pure);
            sum[k] += Shapes.mix(v, k == 0 ? s.gr : k == 1 ? s.gg : s.gb, s.glow * 0.85);
        }
        sum[3] += s.gr * s.glow;
        sum[4] += s.gg * s.glow;
        sum[5] += s.gb * s.glow;
        return s.dye;
    }

    // The file

    private static int part(int c, int k) {
        int g = (c >> 8 & 255) / 3;
        return k == 0 ? g : k == 1 ? (c >> 16 & 255) / 3 - g : k == 2 ? (c & 255) / 3 - g : c >>> 24 == 254 ? 1 : 0;
    }

    /** What a pixel most likely is, seen from the ones before it. */
    private static int guess(int left, int up, int both, int i, int j) {
        return i == 0 ? up : j == 0 ? left : Math.max(Math.min(left, up), Math.min(Math.max(left, up), left + up - both));
    }

    private byte[] write(Mesh mesh, List<Quad> quads, int[] size, int[][] art) throws IOException {
        Map<Integer, Integer> number = new HashMap<>();
        List<double[]> points = new ArrayList<>();
        for (Quad q : quads) {
            for (int v : q.v) {
                if (number.putIfAbsent(v, points.size()) == null) {
                    points.add(mesh.at(v));
                }
            }
        }
        if (points.size() > 0xFFFF || normals > 0xFFFF) {
            throw new IOException(m.name + " has too many points");
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream zip = new GZIPOutputStream(bytes) {
            {
                def.setLevel(Deflater.BEST_COMPRESSION);
            }
        }; DataOutputStream out = new DataOutputStream(zip)) {
            out.writeShort(size[0]);
            out.writeShort(size[1]);
            out.writeShort(points.size());
            out.writeShort(normals);
            out.writeShort(quads.size());
            out.writeByte(art[1] == null ? 0 : 1);
            for (int k = 0; k < 3; k++) {
                for (double[] p : points) {
                    out.writeShort((int) Math.round(Math.clamp(p[k], -68, 68) * 480));
                }
            }
            for (Quad q : quads) {
                for (int i = 0; i < 4; i++) {
                    out.writeShort(number.get(q.v[i]));
                }
                for (int i = 0; i < 4; i++) {
                    out.writeShort(q.n[i]);
                }
                out.writeShort(q.at[0]);
                out.writeShort(q.at[1]);
                out.writeByte(q.w);
                out.writeByte(q.h);
            }
            // Quad by quad, in thirds of a step: green, then how red and blue differ from it, then what takes a colour.
            for (int[] a : art) {
                for (int k = 0; a != null && k < (a == art[0] ? 4 : 3); k++) {
                    for (Quad q : quads) {
                        for (int j = 0; j < q.h; j++) {
                            for (int i = 0; i < q.w; i++) {
                                int at = (q.at[1] + j) * size[0] + q.at[0] + i;
                                int v = part(a[at], k);
                                int left = i > 0 ? part(a[at - 1], k) : 0;
                                int up = j > 0 ? part(a[at - size[0]], k) : 0;
                                int both = i > 0 && j > 0 ? part(a[at - size[0] - 1], k) : 0;
                                out.writeByte(v - guess(left, up, both, i, j));
                            }
                        }
                    }
                }
            }
        }
        return bytes.toByteArray();
    }
}
