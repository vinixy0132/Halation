package sculpt;

import static sculpt.Craft.*;
import static sculpt.Shapes.*;

import java.util.ArrayList;
import java.util.List;
import sculpt.Shapes.Shape;

/** Wings of leather, ice, scales and metal, and the swords. */
final class Bones {
    private static final Arm DRAGON = new Arm(0.27, 0.34, 0.03, 0.44, 1.25);
    private static final Arm MECHA = new Arm(0.28, 0.3, 0.1, 0.5, 1.35);

    private Bones() {
    }

    static void all(List<Model> out) {
        out.add(membrane());
        out.add(dragonArm());
        out.add(finger());
        out.add(thumb());
        for (int i = 0; i < 4; i++) {
            out.add(ice(i));
        }
        out.add(iceCore());
        out.add(butterfly(true));
        out.add(butterfly(false));
        out.add(thorax());
        out.add(plate(0));
        out.add(plate(1));
        out.add(frame());
        out.add(pack());
        out.add(nozzle());
        out.add(katana());
        out.add(strap());
    }

    // ---- leather ----

    static final double[] FINGERS = {0.44, 0.63, 0.82, 1};
    static final double[] LENGTHS = {31, 36, 41, 45};

    /** How far the skin reaches at f: it is stretched between the fingers and hangs in between. */
    private static double reach(double f) {
        if (f < FINGERS[0]) {
            double t = f / FINGERS[0];
            return 25 + (LENGTHS[0] - 25) * t - 5 * Math.sin(Math.PI * t);
        }
        for (int i = 1; i < FINGERS.length; i++) {
            if (f <= FINGERS[i]) {
                double t = (f - FINGERS[i - 1]) / (FINGERS[i] - FINGERS[i - 1]);
                return LENGTHS[i - 1] + (LENGTHS[i] - LENGTHS[i - 1]) * t - 6.4 * Math.pow(Math.sin(Math.PI * t), 0.8);
            }
        }
        return LENGTHS[3];
    }

    private static double between(double f) {
        double before = 0;
        for (double next : FINGERS) {
            if (f <= next) {
                return Math.sin(Math.PI * (f - before) / (next - before));
            }
            before = next;
        }
        return 0;
    }

    /** Where a point belongs on the wing: f along the arm, the distance along the fingers there. */
    private static double[] find(Arm arm, double x, double y) {
        double best = 0;
        double along = 0;
        double least = 1e9;
        for (int i = 0; i < 49; i++) {
            double f = i <= 32 ? i / 32.0 : best;
            if (i > 32) {
                f = clamp(f + (i % 2 == 0 ? 1 : -1) / 64.0 / (1 << (i - 33) / 2), 0, 1);
            }
            double[] r = arm.root(f);
            double dx = x - r[0];
            double dy = y - r[1];
            double a = dx * r[2] + dy * r[3];
            double miss = Math.abs(dy * r[2] - dx * r[3]) + Math.max(0, -a) * 0.9;
            if (miss < least) {
                least = miss;
                best = f;
                along = a;
            }
        }
        return new double[] {best, along};
    }

    private static Model membrane() {
        List<double[]> way = new ArrayList<>();
        for (int i = 0; i <= 30; i++) {
            double[] r = DRAGON.root(i / 30.0);
            way.add(new double[] {r[0], r[1]});
        }
        for (int i = 150; i >= 0; i--) {
            double f = i / 150.0;
            double[] r = DRAGON.root(f);
            double open = between(f);
            // A worn edge with small tears.
            double d = reach(f) - 1.6 * noise(f * 44, 0, 0, 301) * open - (noise(f * 23, 1, 0, 302) > 0.74 ? 2.6 * open : 0);
            way.add(new double[] {r[0] + r[2] * d, r[1] + r[3] * d});
        }
        double[][] shape = way.toArray(new double[0][]);
        double[][] holes = {{0.55, 0.7, 1.5}, {0.735, 0.55, 0.95}, {0.24, 0.68, 1.15}, {0.565, 0.6, 0.6}, {0.9, 0.72, 0.75}};
        double[][] at = new double[holes.length][];
        for (int i = 0; i < holes.length; i++) {
            double[] r = DRAGON.root(holes[i][0]);
            double d = reach(holes[i][0]) * holes[i][1];
            at[i] = new double[] {r[0] + r[2] * d, r[1] + r[3] * d, holes[i][2]};
        }
        java.util.function.DoubleBinaryOperator plan = (x, y) -> {
            double d = outline(x, y, shape);
            for (double[] h : at) {
                double a = Math.atan2(y - h[1], x - h[0]);
                double r = h[2] * (0.8 + 0.4 * noise(Math.cos(a) * 1.6, Math.sin(a) * 1.6, h[2] * 9, 303));
                d = Math.max(d, r - Math.hypot((x - h[0]) * 1.15, (y - h[1]) * 0.85));
            }
            return d;
        };
        Shape bump = (x, y, z) -> {
            double[] p = find(DRAGON, x, y);
            return 0.5 * veins(p[0], p[1], x, y) + 0.22 * smooth(-0.2, 0.9, Math.sin(p[0] * 64 + 0.9 * Math.sin(p[1] * 0.16)))
                    + 0.16 * cells(x * 0.9, y * 0.9, 0, 304)[0] - 0.2;
        };
        return new Model("dragon-membrane", -4, -42, -1.6, 66, 32, 1.6)
                .add((x, y, z) -> slab(plan.applyAsDouble(x, y), z, 0.4, 0.3), bump, s -> {
                    double[] p = find(DRAGON, s.x, s.y);
                    double f = p[0];
                    double t = clamp(p[1] / reach(f), 0, 1);
                    double open = between(f);
                    double edge = plan.applyAsDouble(s.x, s.y);
                    double thin = open * smooth(0.05, 0.6, t);
                    double mottled = cloud(s.x * 0.14, s.y * 0.14, 0, 305);
                    s.color(0x7A1220).over(0xD8422E, 0.72 * thin).over(0xFF8A4A, 0.42 * thin * smooth(0.4, 0.75, mottled)).over(0x4A0716, 0.6 * smooth(0.6, 0.3, mottled));
                    s.over(0x3A0612, 0.62 * smooth(0.25, 0.7, veins(f, p[1], s.x, s.y)));
                    s.over(0x2E0510, 0.7 * smooth(5, 0, p[1])).over(0x38060F, 0.75 * smooth(-1.1, -0.15, edge));
                    double[] c = cells(s.x * 0.9, s.y * 0.9, 0, 304);
                    s.light(0.9 + 0.2 * smooth(0.02, 0.2, c[1] - c[0]));
                    s.gloss(0.28);
                    s.shade = 0.6;
                    s.dye();
                })
                .step(0.42).quads(950).longest(5).sharp(4.6);
    }

    /** Veins that leave the fingers and branch towards the edge, 0 to 1. */
    private static double veins(double f, double r, double x, double y) {
        double open = between(f);
        double wx = x + 2.2 * (noise(x * 0.3, y * 0.3, 0, 306) - 0.5) * 2;
        double wy = y + 2.2 * (noise(x * 0.3, y * 0.3, 5, 306) - 0.5) * 2;
        double best = 0;
        double[] c = cells(wx * 0.17, wy * 0.13, 0, 307);
        best = Math.max(best, smooth(0.075, 0.012, c[1] - c[0]));
        double[] d = cells(wx * 0.42, wy * 0.36, 0, 308);
        best = Math.max(best, 0.55 * smooth(0.08, 0.012, d[1] - d[0]));
        return best * smooth(1, 6, r) * smooth(0.02, 0.3, open);
    }

    /** Scales in rows: how high the surface is raised (0 to 1), and a number for the scale. u and v count scales. */
    static double[] scales(double u, double v, int salt) {
        double best = -1;
        double id = 0;
        for (int k = 0; k <= 1; k++) {
            int row = (int) Math.floor(v) - k;
            double off = (row & 1) * 0.5;
            int col = (int) Math.floor(u + off);
            double a = u + off - col - 0.5;
            double b = v - row;
            // Each scale is a rounded tongue that covers the root of the next one.
            double in = 1 - Math.hypot(a / 0.52, Math.max(0, b - 0.55) / 0.72);
            if (in > 0) {
                double high = Math.min(1, in * 3.2) * (0.45 + 0.42 * b);
                if (high > best) {
                    best = high;
                    id = random(col, row, 0, salt);
                }
            }
        }
        return new double[] {Math.max(0, best), id};
    }

    private static void hide(Spot s, double[] c, double u) {
        s.color(0x5A1420).over(0x9A2A30, 0.8 * smooth(0.45, 0.9, c[0])).over(0x2A0A12, 0.85 * smooth(0.35, 0.05, c[0]));
        s.light(0.85 + 0.3 * c[1]).over(0xE07A4A, 0.28 * smooth(0.75, 1, c[0]) * c[1]);
        s.gloss(0.45);
        s.dye();
    }

    private static void horn(Spot s, double t) {
        s.color(0x4A3226).over(0xE8D6AE, smooth(0, 0.45, t)).over(0xFFF6DE, 0.6 * smooth(0.6, 1, t));
        s.light(0.86 + 0.26 * noise(s.x * 2.4, s.y * 2.4, s.z * 2.4, 310));
        s.gloss(0.6);
    }

    private static Model dragonArm() {
        double[][] j = DRAGON.joints;
        double[][] bone = DRAGON.chain(0, 0.52, -0.4, 0, 3, 1.7, 22);
        // The last piece carries the fingers.
        Shape form = (x, y, z) -> {
            double[] a = along(x, y, z, bone);
            double t = a[1];
            double muscle = 1.25 * Math.pow(Math.sin(Math.PI * clamp(t / 0.46, 0, 1)), 1.4) + 1.05 * Math.pow(Math.sin(Math.PI * clamp((t - 0.46) / 0.42, 0, 1)), 1.5);
            double d = a[0] - muscle * 0.8;
            d = join(d, ball(x - j[1][0], y - j[1][1], z, 2.7), 1.6);
            return join(d, ball(x - j[2][0], y - j[2][1] - 0.4, z, 3.1), 1.8);
        };
        Model m = new Model("dragon-arm", -4, -24, -5.5, 26, 6, 5.5);
        m.add(form, (x, y, z) -> {
            double[] a = along(x, y, z, bone);
            double[] c = bone[(int) Math.round(a[1] * (bone.length - 1))];
            double round = Math.atan2(z, -(y - c[1]) + 0.001) * 2.6;
            return 0.62 * scales(round, a[1] * 19, 309)[0] - 0.3;
        }, s -> {
            double[] a = along(s.x, s.y, s.z, bone);
            double[] c = bone[(int) Math.round(a[1] * (bone.length - 1))];
            hide(s, scales(Math.atan2(s.z, -(s.y - c[1]) + 0.001) * 2.6, a[1] * 19, 309), a[1]);
        });
        // Spikes along the front edge.
        for (int i = 0; i < 8; i++) {
            double t = 0.05 + i * 0.062;
            double[] r = DRAGON.root(t);
            double high = 2.2 + 1.5 * Math.sin(Math.PI * (i + 1) / 8.5);
            double[] p = {r[0] - r[2] * 2.6, r[1] - r[3] * 2.6, 0};
            double[] q = {r[0] - r[2] * (3.2 + high) - 0.9, r[1] - r[3] * (3.2 + high) + 0.2, 0};
            m.add((x, y, z) -> rod(x, y, z, p, q, 0.85, 0.08), s -> horn(s, clamp((Math.hypot(s.x - p[0], s.y - p[1]) - 0.4) / high, 0, 1)));
        }
        return m.step(0.3).quads(950).longest(3.5).sharp(5.6);
    }

    /** A finger bone hanging down from the origin, 40 long, with knuckles and a claw. */
    private static Model finger() {
        double[][] claw = curve(new double[][] {{0, 38.2, 0, 1}, {-0.2, 40.8, 0, 0.85}, {-1.4, 43.2, 0, 0.5}, {-3.2, 45, 0, 0.12}}, 10);
        java.util.function.DoubleUnaryOperator knuckle = t -> Math.exp(-Math.pow(t / 0.05, 2)) + 0.85 * Math.exp(-Math.pow((t - 0.36) / 0.035, 2))
                + 0.65 * Math.exp(-Math.pow((t - 0.7) / 0.03, 2)) + 0.45 * Math.exp(-Math.pow((t - 0.965) / 0.022, 2));
        Shape bone = (x, y, z) -> {
            double t = clamp(y / 39, 0, 1);
            double r = 1.25 - 0.62 * t + 0.75 * knuckle.applyAsDouble(t);
            return (length(x, Math.max(0, Math.max(-y, y - 39)), z * 0.92) - r) * 0.8;
        };
        return new Model("dragon-finger", -4.5, -2.4, -2.6, 2.6, 46, 2.6)
                .add(bone, (x, y, z) -> 0.34 * scales(Math.atan2(z, x) * 1.27, y * 0.62, 311)[0] - 0.17, s -> hide(s, scales(Math.atan2(s.z, s.x) * 1.27, s.y * 0.62, 311), 0))
                .add((x, y, z) -> along(x, y, z, claw)[0], (x, y, z) -> 0.06 * Math.sin(Math.atan2(z, x) * 9), s -> horn(s, 0.15 + along(s.x, s.y, s.z, claw)[1]))
                .step(0.27).quads(330).longest(4.5).sharp(5.5);
    }

    private static Model thumb() {
        double[][] claw = curve(new double[][] {{0, 0, 0, 1.5}, {0.4, 3, 0, 1.3}, {0, 6.4, 0, 0.85}, {-1.8, 9.4, 0, 0.4}, {-3.6, 11, 0, 0.05}}, 16);
        return new Model("dragon-thumb", -5, -2, -2, 3, 12, 2)
                .add((x, y, z) -> along(x, y, z, claw)[0], (x, y, z) -> {
                    double t = along(x, y, z, claw)[1];
                    return t < 0.3 ? 0.4 * scales(Math.atan2(z, x) * 1.27, y * 0.8, 312)[0] - 0.1 : 0.07 * Math.sin(Math.atan2(z, x) * 11 + t * 3);
                }, s -> {
                    double t = along(s.x, s.y, s.z, claw)[1];
                    if (t < 0.3) {
                        hide(s, scales(Math.atan2(s.z, s.x) * 1.27, s.y * 0.8, 312), 0);
                    } else {
                        horn(s, 0.1 + (t - 0.3) * 1.3);
                    }
                })
                .step(0.25).quads(170).longest(3).sharp(6);
    }

    // ---- ice ----

    /** A crystal hanging down from the origin: a long prism with cut ends. */
    private static Model ice(int kind) {
        double[] sizes = {38, 33, 27, 15};
        double[] wides = {5.2, 5.6, 4.8, 3.9};
        double high = sizes[kind];
        double wide = wides[kind];
        double thick = kind == 3 ? 1.5 : 2;
        List<double[]> planes = new ArrayList<>();
        // Sides, not quite even, like something that grew.
        double[] turns = {0.18, 0.95, 1.9, 2.8, 3.45, 4.3, 5.25, 5.95};
        for (int i = 0; i < turns.length; i++) {
            double a = turns[i] + 0.24 * (random(i, kind, 0, 320) - 0.5);
            double nx = Math.cos(a) / wide;
            double nz = Math.sin(a) / thick;
            double l = Math.hypot(nx, nz);
            planes.add(new double[] {nx / l, -0.012 + 0.03 * random(i, kind, 1, 320), nz / l, (0.86 + 0.16 * random(i, kind, 2, 320)) / l});
        }
        // The tip is a slanted roof, the root a small one.
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.3 + 0.4 * random(i, kind, 3, 320);
            double nx = Math.cos(a) * 0.86;
            double nz = Math.sin(a) * 0.4;
            double ny = 0.36 + 0.14 * random(i, kind, 4, 320);
            double l = length(nx, ny, nz);
            planes.add(new double[] {nx / l, ny / l, nz / l, (ny * (high - 0.4 - 2.4 * random(i, kind, 5, 320)) + nx * (kind % 2 == 0 ? 0.9 : -0.6)) / l});
            double low = 0.55 + 0.2 * random(i, kind, 6, 320);
            l = length(nx, low, nz);
            planes.add(new double[] {nx / l, -low / l, nz / l, (low * 0.6 * random(i, kind, 7, 320) + 0.4) / l});
        }
        Shape form = (x, y, z) -> {
            double d = -99;
            for (double[] p : planes) {
                d = Math.max(d, p[0] * x + p[1] * y + p[2] * z - p[3]);
            }
            return d;
        };
        // Distance to the closest edge between two faces.
        java.util.function.ToDoubleFunction<Spot> edge = s -> {
            double first = -99;
            double second = -99;
            for (double[] p : planes) {
                double d = p[0] * s.x + p[1] * s.y + p[2] * s.z - p[3];
                if (d > first) {
                    second = first;
                    first = d;
                } else if (d > second) {
                    second = d;
                }
            }
            return first - second;
        };
        return new Model("ice-" + (char) ('a' + kind), -wide - 1.2, -2, -thick - 1, wide + 1.2, high + 1, thick + 1)
                .add(form, s -> {
                    double t = clamp(s.y / high, 0, 1);
                    int face = 0;
                    double most = -99;
                    for (int i = 0; i < planes.size(); i++) {
                        double[] p = planes.get(i);
                        double d = p[0] * s.x + p[1] * s.y + p[2] * s.z - p[3];
                        if (d > most) {
                            most = d;
                            face = i;
                        }
                    }
                    double tone = random(face, kind, 8, 320);
                    s.color(0x2E7FD6).over(0x123C92, 0.75 * smooth(0.55, 0, t)).over(0x7FD6FA, 0.75 * smooth(0.35, 1, t));
                    s.over(tone > 0.5 ? 0xB8EEFF : 0x1B56B8, 0.5 * Math.abs(tone - 0.5) * 2);
                    // Cracks and veils of small bubbles deep inside: they shift with the direction of the face.
                    double ix = s.x - s.nx * 1.4;
                    double iy = s.y * 0.45 - s.ny;
                    double iz = s.z - s.nz * 1.4 + face;
                    double[] c = cells(ix * 0.2, iy * 0.2, iz * 0.2, 321 + kind);
                    double crack = smooth(0.04, 0, c[1] - c[0]) * smooth(0.35, 0.65, noise(ix * 0.3, iy * 0.3, iz * 0.3, 328));
                    double veil = smooth(0.52, 0.8, cloud(ix * 0.5, iy * 0.9, iz * 0.5, 325 + kind));
                    s.over(0xE8FBFF, 0.55 * veil).over(0xFFFFFF, 0.6 * crack).over(0x0E3C90, 0.35 * smooth(0.25, 0.08, c[1] - c[0]) * (1 - crack));
                    double[] bubble = cells(ix * 1.3, iy * 1.3, iz * 1.3, 326);
                    s.over(0xFFFFFF, 0.75 * smooth(0.13, 0.05, bubble[0]) * (bubble[2] > 0.6 ? 1 : 0));
                    double e = edge.applyAsDouble(s);
                    double line = smooth(0.42, 0.05, e);
                    s.over(0xF6FEFF, 0.85 * line);
                    // Rime where it grew from.
                    double rime = smooth(0.2, 0.02, t + 0.1 * (noise(s.x * 1.4, s.y * 1.4, s.z * 1.4, 327) - 0.5));
                    s.over(0xF2FBFF, 0.8 * rime);
                    s.gloss(0.95);
                    s.shade = 0.4;
                    s.glow(0x8FDCFF, 0.05 + 0.25 * line + 0.2 * crack + 0.1 * veil + 0.12 * t);
                    s.dye();
                })
                .step(0.3).quads(kind == 3 ? 60 : 80).longest(9).sharp(kind == 3 ? 5 : 5).crease(12).glows();
    }

    /** A large cut stone in silver leaves where the crystals gather. */
    private static Model iceCore() {
        Model m = new Model("ice-core", -6, -8, -4, 6, 8, 4);
        m.add((x, y, z) -> cut(x, y * 0.66, -Math.abs(z) + 0.6, 3, 2.6, 8), s -> {
            gem(s, 0x0E4BB8, 0x9CEBFF, 0, 0, 0);
            s.over(0xFFFFFF, 0.5 * smooth(1.6, 0, Math.hypot(s.x + 0.8, s.y + 1.4)));
            s.glow(0x9CE6FF, 0.2);
            s.dye();
        });
        m.add((x, y, z) -> {
            double d = squarish(x, y * 0.66, 2.2) - 3.45;
            return slab(Math.abs(d) - 0.45, Math.abs(z) - 0.4, 0.9, 0.35);
        }, (x, y, z) -> 0.24 * smooth(0.22, 0.06, Math.abs(squarish(x, y * 0.66, 2.2) - 3.45)) * (0.7 + 0.3 * Math.sin(Math.atan2(y * 0.66, x) * 24)), s -> silver(s, 0xD6E8F4));
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + Math.PI / 6;
            m.add((x, y, z) -> {
                double[] p = Shapes.turn(x, y * 0.7, a);
                return petal(p[0], p[1], Math.abs(z) - 0.9, 3, 5.4, 0.8, -0.3, 0.4);
            }, (x, y, z) -> {
                double[] p = Shapes.turn(x, y * 0.7, a);
                return -0.14 * smooth(0.14, 0.03, Math.abs(p[1]));
            }, s -> silver(s, 0xD6E8F4));
        }
        return m.step(0.24).quads(420).sharp(6.5).glows();
    }

    // ---- butterfly ----

    private static final double[][] FORE = {{0, 3}, {7, 14}, {17, 26}, {29, 34}, {38, 35}, {42, 29}, {40, 21}, {36, 13},
        {31, 6}, {22, 0}, {10, -3}, {0, -2}};
    private static final double[][] HIND = {{0, 2}, {12, 3}, {24, 1}, {32, -5}, {34, -13}, {31, -20}, {27, -24},
        {27, -31}, {29, -37}, {26, -41}, {22, -37}, {21, -29}, {15, -29}, {7, -25}, {2, -15}};

    private static double[][] rounded(double[][] p) {
        double[][] out = new double[p.length * 2][];
        for (int i = 0; i < p.length; i++) {
            double[] a = p[i];
            double[] b = p[(i + 1) % p.length];
            out[i * 2] = new double[] {mix(a[0], b[0], 0.25), mix(a[1], b[1], 0.25)};
            out[i * 2 + 1] = new double[] {mix(a[0], b[0], 0.75), mix(a[1], b[1], 0.75)};
        }
        return out;
    }

    /** Lies in the plane z = 0 with the root at the origin, x to the outside, y down. */
    private static Model butterfly(boolean fore) {
        double[][] shape = rounded(rounded(rounded(fore ? FORE : HIND)));
        double[] veins = fore ? new double[] {-9, 6, 17, 27, 36, 45, 55} : new double[] {-79, -67, -56, -45, -34, -22, -9};
        // The veins leave a middle cell, as on a real wing.
        double root = fore ? 17 : 13;
        record Place(double rim, double r, double angle, int cell, double line, double off, double half) {
        }
        java.util.function.BiFunction<Double, Double, Place> place = (x, up) -> {
            double rim = -outline(x, up, shape);
            double r = Math.hypot(x, up);
            double bent = Math.toDegrees(Math.atan2(up, x + 1)) + (fore ? -0.012 : 0.01) * r * r * 0.6;
            int cell = 0;
            double line = 99;
            for (int k = 0; k < veins.length; k++) {
                double a = veins[k] + 1.6 * Math.sin(r * 0.17 + k);
                cell += bent > a ? 1 : 0;
                line = Math.min(line, Math.abs(bent - a) * Math.PI / 180 * r);
            }
            boolean inside = cell > 0 && cell < veins.length;
            double middle = inside ? (veins[cell] + veins[cell - 1]) / 2 : cell == 0 ? veins[0] - 8 : veins[veins.length - 1] + 8;
            double half = inside ? (veins[cell] - veins[cell - 1]) / 2 * Math.PI / 180 * r : 3;
            return new Place(rim, r, bent, cell, r > root ? line : 99, Math.abs(bent - middle) * Math.PI / 180 * r, half);
        };
        // One pearl in the margin and one eye below it for every cell.
        double[][] spots = new double[veins.length + 1][];
        for (int i = 1; i < veins.length; i++) {
            double middle = (veins[i] + veins[i - 1]) / 2;
            double r = root;
            double x = 0;
            double up = 0;
            for (; r < 60; r += 0.1) {
                double a = Math.toRadians(middle - (fore ? -0.0072 : 0.006) * r * r);
                x = r * Math.cos(a) - 1;
                up = r * Math.sin(a);
                if (outline(x, up, shape) > -2.1) {
                    break;
                }
            }
            double back = Math.max(root + 3, r - (fore ? 7.4 : 7));
            double a = Math.toRadians(middle - (fore ? -0.0072 : 0.006) * back * back);
            spots[i] = new double[] {x, up, back * Math.cos(a) - 1, back * Math.sin(a), r - root};
        }
        Shape form = (x, y, z) -> slab(outline(x, -y, shape), z - 0.25 * Math.sin(x * 0.35) * smooth(4, 14, Math.hypot(x, y)), 0.36, 0.28);
        Shape bump = (x, y, z) -> {
            Place p = place.apply(x, -y);
            double cell = p.r < root + 0.8 ? smooth(0.5, 0.1, Math.abs(p.r - root)) : 0;
            double fine = noise(p.angle * 3, p.r * 1.1, 0, 330);
            return 0.3 * Math.max(cell, smooth(0.5, 0.1, p.line)) + 0.09 * fine - 0.1;
        };
        return new Model(fore ? "butterfly-fore" : "butterfly-hind", -1, fore ? -37 : -5, -1.4, 43.5, fore ? 5 : 43, 1.4)
                .add(form, bump, s -> {
                    Place p = place.apply(s.x, -s.y);
                    double t = p.r / (fore ? 44 : 36);
                    double wide = 1.2 + 2.7 * smooth(13, 27, p.r);
                    double in = p.half <= 0 ? 1 : clamp(p.off / Math.max(0.5, p.half), 0, 1);
                    // The light part of every cell ends in a round bow.
                    double bow = wide + 1.6 * in * in * smooth(15, 26, p.r);
                    double lines = noise(p.angle * 3, p.r * 1.1, 0, 330);
                    double shimmer = noise(p.angle * 0.5, p.r * 0.25, 1, 331);
                    s.color(0x18B6F0).over(0x0E54D8, 0.75 * smooth(0.5, 0.1, t)).over(0x4FF0F4, 0.65 * smooth(0.25, 0.5, t) * smooth(0.8, 0.5, t))
                            .over(0x8A4CF2, 0.85 * smooth(0.55, 0.82, t)).over(0xE66CE8, 0.45 * smooth(0.75, 0.98, t));
                    s.over(0xFFFFFF, 0.24 * smooth(0.55, 0.9, lines)).over(0x0A2C90, 0.3 * smooth(0.45, 0.15, lines));
                    s.over(0xA8FFFF, 0.3 * smooth(0.5, 0.85, shimmer)).over(0x0C1E74, 0.7 * smooth(7, 0, p.r));
                    double ink = Math.max(smooth(bow + 0.7, bow - 0.5, p.rim), smooth(0.62, 0.3, p.line * (1.2 - 0.35 * t)));
                    if (p.r < root + 0.6) {
                        ink = Math.max(ink, smooth(0.6, 0.3, Math.abs(p.r - root + 0.6 * Math.cos(p.off * 0.6))));
                    }
                    double light = 0.34 * (1 - ink) * smooth(0.12, 0.5, t);
                    // Powder at the border of the dark margin.
                    double powder = smooth(bow + 1.8, bow, p.rim) * smooth(0.5, 0.8, noise(s.x * 5, s.y * 5, 0, 332));
                    ink = Math.max(ink, 0.8 * powder);
                    s.over(0x0A0718, ink).over(0x3A2A78, 0.4 * ink * smooth(0.55, 0.9, lines));
                    s.gloss(0.35);
                    double glow = light;
                    int tone = t > 0.62 ? 0xB070FF : 0x48D8FF;
                    if (p.cell > 0 && p.cell < veins.length) {
                        double[] q = spots[p.cell];
                        double pearl = smooth(0.95, 0.7, Math.hypot(s.x - q[0], -s.y - q[1]));
                        s.over(0xFFF4DC, pearl);
                        glow = Math.max(glow, 0.4 * pearl);
                        if (pearl > 0.5) {
                            tone = 0xFFEEC8;
                        }
                        double drop = Math.hypot(s.x - q[2], -s.y - q[3]);
                        double eye = fore ? 1.15 : 1.75;
                        if (drop < eye + 0.6 && q[4] > 9) {
                            s.over(0x0A0718, smooth(eye + 0.6, eye + 0.2, drop));
                            double ring = smooth(eye + 0.12, eye - 0.1, drop);
                            s.over(0xFFB02E, ring).over(0xFFE9A0, ring * smooth(eye * 0.8, eye * 0.4, drop));
                            if (!fore) {
                                s.over(0x7A1E6A, smooth(eye * 0.62, eye * 0.5, drop)).over(0xFFFFFF, smooth(0.4, 0.22, Math.hypot(s.x - q[2] + 0.3, -s.y - q[3] - 0.35)));
                            }
                            glow *= 1 - smooth(eye + 0.6, eye + 0.2, drop);
                            if (ring > 0.3) {
                                glow = 0.3 * ring;
                                tone = 0xFFB040;
                            }
                        }
                    }
                    s.glow(tone, glow);
                    s.shade = 0.6;
                    if (tone != 0xFFEEC8 && tone != 0xFFB040) {
                        s.dye();
                    }
                })
                .step(0.42).quads(560).longest(5).sharp(4.8).glows();
    }

    private static Model thorax() {
        Shape body = (x, y, z) -> join(egg(x, y - 5.2, z - 3.6, 2.7, 4.2, 3), egg(x, y - 11.5, z - 3.2, 1.7, 5, 2), 1.4);
        return new Model("butterfly-body", -5, -1, -1, 5, 18, 8)
                .add(body, (x, y, z) -> 0.75 * fur(x, y, z, 0.15 * Math.signum(x), 0.95, 0.25, 1.9, 333) - 0.35, s -> {
                    coat(s, fur(s.x, s.y, s.z, 0.15 * Math.signum(s.x), 0.95, 0.25, 1.9, 333), 0x120C2A, 0x3A2E72, 0x9A86E8);
                    double band = smooth(0.35, 0.8, Math.sin(s.y * 1.9 + 0.4)) * smooth(7.5, 9, s.y);
                    s.over(0xFFC24A, 0.75 * band).over(0x7FE6FF, 0.35 * smooth(4.5, 2, s.y) * smooth(5, 6.4, s.z));
                    s.dye();
                })
                .step(0.28).quads(420).sharp(6);
    }

    // ---- metal ----

    private static final int SHELL = 0xDCE4EE;
    private static final int STEEL = 0x5C6878;

    /** Painted armour: smooth lacquer that is chipped at the edges. */
    private static void armour(Spot s, int salt) {
        s.color(SHELL).light(0.97 + 0.06 * cloud(s.x * 0.5, s.y * 0.5, s.z * 0.5, 340 + salt));
        s.metal = 0.28;
        s.gloss = 0.75;
        s.wear = 0.35;
        double scratch = noise(s.x * 0.5 + s.y * 2.4, s.y * 0.35 - s.x * 1.6, s.z, 341 + salt);
        s.over(0xA8B2C2, 0.35 * smooth(0.8, 0.9, scratch));
        s.dye();
    }

    private static void steel(Spot s) {
        silver(s, STEEL);
        s.light(0.9 + 0.2 * noise(s.x * 0.8, s.y * 6, s.z * 0.8, 342));
    }

    /** An armour plate hanging down from the origin; kind 0 is 36 long and 1 is 26. */
    private static Model plate(int kind) {
        double high = kind == 0 ? 36 : 26;
        double[][] shape = {{-3.4, 3}, {-3.4, 5}, {-5.6, 7.2}, {-5.6, high - 9}, {-3.8, high - 5.5}, {4.6, high}, {5.6, high - 1.4}, {5.6, 8.6},
            {4.2, 7.2}, {4.2, 3}};
        double third = high * 0.36;
        double groove = 2.7;
        double slots = kind == 0 ? 11 : 8.4;
        double mark = kind == 0 ? 8.3 : 6.4;
        Shape form = (x, y, z) -> {
            double d = outline(x, y, shape);
            // Thick in the middle, with a cut face along both sides.
            double thick = 0.45 + 0.75 * clamp(-d / 1.5, 0, 1);
            double cutOut = box2(x + 5.4, y - high * 0.62, 1.2, 2.2);
            return Math.max(Math.max(d, -cutOut), Math.abs(z) - thick) * 0.85;
        };
        Shape bump = (x, y, z) -> {
            double b = 0;
            double seam = Math.min(Math.abs(y - third), Math.abs(y - third - 9.5) + (x > groove - 0.8 ? 9 : 0));
            seam = Math.min(seam, Math.abs(x + 2.6) + (y < third + mark + 1.2 || y > high - 8 ? 9 : 0));
            b -= 0.42 * smooth(0.24, 0.1, seam);
            b -= 0.75 * smooth(0.55, 0.3, box2(x - groove, y - high * 0.53, 0.2, high * 0.5 - 7.5));
            for (double y0 : kind == 0 ? new double[] {third - 1.5, third + 11, high - 9} : new double[] {third - 1.5}) {
                for (double x0 : new double[] {-4.4, 0.7}) {
                    double d = Math.hypot(x - x0, y - y0);
                    b += 0.22 * smooth(0.55, 0.36, d) - 0.2 * smooth(0.2, 0.1, Math.abs(d - 0.72)) - 0.24 * smooth(0.14, 0.06, Math.abs(x - x0 + (y - y0) * 0.4)) * (d < 0.42 ? 1 : 0);
                }
            }
            // Cooling slots near the end.
            double k = (y - high + slots) / 1.05;
            if (k > 0 && k < 4 && x > -4 && x < 1.4) {
                b -= 0.55 * smooth(0.32, 0.18, Math.abs(k - Math.floor(k) - 0.5)) * smooth(0, 0.3, Math.min(x + 4, 1.4 - x));
            }
            return b;
        };
        return new Model("plate-" + (char) ('a' + kind), -7, -2, -2, 7, high + 1, 2)
                .add(form, bump, s -> {
                    armour(s, kind);
                    double slot = box2(s.x - groove, s.y - high * 0.53, 0.2, high * 0.5 - 7.5);
                    if (s.y > third + 1.2 && s.y < third + mark && s.x > -4.6 && s.x < groove - 1.3) {
                        boolean stripe = Math.floorMod((int) Math.floor((s.x + s.y) / 1.5), 2) == 0;
                        s.dye = false;
                        s.color(stripe ? 0xFF9A2A : 0x272C38).light(0.95 + 0.1 * noise(s.x, s.y, 0, 343));
                        double worn = cloud(s.x * 0.9, s.y * 0.9, 0, 344);
                        if (worn > 0.66) {
                            armour(s, kind);
                        }
                    }
                    double k = (s.y - high + slots) / 1.05;
                    if (k > 0 && k < 4 && s.x > -4 && s.x < 1.4 && Math.abs(k - Math.floor(k) - 0.5) < 0.26) {
                        s.dye = false;
                        s.color(0x161B26);
                    }
                    if (slot < 0.42) {
                        s.dye = false;
                        s.color(0x10202E).over(0x9CF2FF, smooth(0.25, 0, slot));
                        s.gloss(0.9);
                        s.glow(0x54E4FF, smooth(0.4, 0.05, slot));
                    }
                    if (outline(s.x, s.y, shape) > -0.28 && s.y > high - 8) {
                        s.dye = false;
                        s.color(0x9CF2FF).glow(0x54E4FF, 0.9);
                    }
                })
                .add((x, y, z) -> {
                    double d = Math.max(Math.abs(x) - 1.5, Math.abs(y - 2.2) - 3.6);
                    return slab(d, z, 0.75, 0.4);
                }, (x, y, z) -> 0.2 * Math.sin(y * 5.4), Bones::steel)
                .step(0.3).quads(190).longest(6).sharp(5.2).crease(34).glows();
    }

    private static Model frame() {
        double[][] j = MECHA.joints;
        Model m = new Model("mecha-frame", -5, -23, -5, 30, 7, 5);
        double[] wide = {2.9, 2.4, 1.7};
        for (int i = 0; i < 3; i++) {
            double[] a = j[i];
            double[] b = j[i + 1];
            double long2 = Math.hypot(b[0] - a[0], b[1] - a[1]);
            double turn = Math.atan2(b[1] - a[1], b[0] - a[0]);
            double w = wide[i];
            int id = i;
            // An armoured shell around a steel bar, with a piston below it.
            m.add((x, y, z) -> {
                double[] p = Shapes.turn(x - a[0], y - a[1], turn);
                double t = clamp(p[0] / long2, 0, 1);
                double h = w * (0.8 + 0.35 * Math.sin(Math.PI * t));
                double d = box(p[0] - long2 / 2, p[1] + 0.5, z, long2 / 2 - 1.5, h, 2.7 - 0.35 * id, 0.4);
                return Math.max(d, (Math.abs(p[1] + 0.5) + Math.abs(z) - h - 1.5 + 0.35 * id) * 0.7);
            }, (x, y, z) -> {
                double[] p = Shapes.turn(x - a[0], y - a[1], turn);
                double t = p[0] / long2;
                double seam = Math.min(Math.abs(t - 0.36), Math.abs(t - 0.7)) * long2;
                double b2 = -0.4 * smooth(0.24, 0.1, seam) - 0.35 * smooth(0.2, 0.08, Math.abs(p[1] + 0.5)) * (t > 0.36 && t < 0.7 ? 1 : 0);
                double r = Math.hypot(p[0] - long2 * 0.25, p[1] + 0.5);
                return b2 + 0.2 * smooth(0.5, 0.32, r) - 0.2 * smooth(0.2, 0.1, Math.abs(r - 0.7));
            }, s -> {
                armour(s, 10 + id);
                double[] p = Shapes.turn(s.x - a[0], s.y - a[1], turn);
                if (p[0] / long2 > 0.78 && id < 2) {
                    s.dye = false;
                    s.color(0xFF8A2A);
                }
            });
            if (i < 2) {
                m.add((x, y, z) -> {
                    double[] p = Shapes.turn(x - a[0], y - a[1], turn);
                    double r = Math.hypot(p[1] - w - 0.8, z);
                    double d = Math.max(r - (p[0] < long2 * 0.55 ? 0.95 : 0.5), Math.abs(p[0] - long2 / 2) - long2 * 0.42);
                    return d;
                }, s -> {
                    double[] p = Shapes.turn(s.x - a[0], s.y - a[1], turn);
                    silver(s, p[0] < long2 * 0.55 ? 0x48525F : 0xE4ECF4);
                });
            }
        }
        for (int i = 0; i < 4; i++) {
            double[] c = j[i];
            double r0 = i == 3 ? 1.9 : 3.3 - 0.3 * i;
            m.add((x, y, z) -> {
                double r = Math.hypot(x - c[0], y - c[1]);
                double d = Math.max(r - r0, Math.abs(z) - 3.5 + 0.3 * smooth(r0 - 0.8, r0, r) * 2);
                double teeth = Math.max(r - r0 - 0.5 * smooth(-0.2, 0.3, Math.sin(Math.atan2(y - c[1], x - c[0]) * 12)), Math.abs(z) - 1.3);
                return Math.min(d, teeth) * 0.85;
            }, (x, y, z) -> {
                double r = Math.hypot(x - c[0], y - c[1]) / r0;
                double a = Math.atan2(y - c[1], x - c[0]);
                return -0.4 * smooth(0.09, 0.03, Math.abs(r - 0.62)) - 0.4 * smooth(0.14, 0.07, Math.hypot(r - 0.8, fold(a, 6) * 0.8)) + 0.2 * smooth(0.45, 0.4, r);
            }, s -> {
                double r = Math.hypot(s.x - c[0], s.y - c[1]) / r0;
                steel(s);
                if (Math.abs(s.nz) > 0.6 && r < 0.4) {
                    s.color(0xFF9A3A).over(0xFFF0C0, smooth(0.32, 0, r));
                    s.metal = 0.1;
                    s.glow(0xFF9A3A, 0.5 * smooth(0.42, 0.3, r));
                }
            });
        }
        return m.step(0.32).quads(850).longest(4.5).sharp(5.4).crease(36).glows();
    }

    private static Model pack() {
        Shape form = (x, y, z) -> {
            double side = Math.abs(x);
            double plan = Math.max(Math.max(side - 5.6, Math.max(1.2 - y, y - 14.6)), Math.max((side - y * 0.8 - 3.4) * 0.78, (side + (y - 11) * 0.75 - 5.6) * 0.8));
            double deep = z - 8.6 + 0.12 * side * side * 0.6;
            return Math.max(plan, Math.max(deep, 3 - z)) * 0.9;
        };
        Shape bump = (x, y, z) -> {
            double side = Math.abs(x);
            double seam = Math.min(Math.abs(side - 3.7) + (y < 3.4 ? 9 : 0), Math.abs(y - 10.8));
            double b = -0.45 * smooth(0.26, 0.1, seam);
            for (double y0 : new double[] {4.2, 9.9, 12}) {
                b += 0.2 * smooth(0.42, 0.28, Math.hypot(side - 4.7, y - y0));
            }
            double k = (y - 11.3) / 0.75;
            if (k > 0 && k < 3 && side < 2.6 && z > 5) {
                b -= 0.6 * smooth(0.34, 0.18, Math.abs(k - Math.floor(k) - 0.5));
            }
            return b;
        };
        Model m = new Model("mecha-pack", -7, 0, 2, 7, 16, 11);
        m.add(form, bump, s -> {
            armour(s, 20);
            double k = (s.y - 11.3) / 0.75;
            if (Math.abs(s.x) < 3.7 && s.y > 10.8 && s.z > 5) {
                steel(s);
                s.dye = false;
                if (k > 0 && k < 3 && Math.abs(s.x) < 2.6 && Math.abs(k - Math.floor(k) - 0.5) < 0.26) {
                    s.color(0x3A0E08);
                    s.metal = 0;
                    s.glow(0xFF6A20, 0.75);
                }
            }
        });
        // The reactor: rings of steel around a light.
        m.add((x, y, z) -> {
            double r = Math.hypot(x, y - 6);
            double ring = Math.max(Math.abs(r - 2.75) - 0.5, Math.abs(z - 8.4) - 1);
            double inner = Math.max(Math.abs(r - 1.7) - 0.24, Math.abs(z - 8.4) - 0.75);
            return Math.min(ring, inner);
        }, (x, y, z) -> -0.3 * smooth(0.12, 0.05, Math.abs(fold(Math.atan2(y - 6, x), 8))), Bones::steel);
        m.add((x, y, z) -> {
            double r = Math.hypot(x, y - 6);
            return Math.max(r - 2.5, Math.abs(z - 8.2) - 0.45);
        }, s -> {
            double r = Math.hypot(s.x, s.y - 6);
            double a = Math.atan2(s.y - 6, s.x);
            s.color(0x7FEFFF).over(0xFFFFFF, smooth(1.3, 0.2, r)).over(0x0E4C74, 0.8 * smooth(0.09, 0.04, Math.abs(fold(a, 3))) * smooth(0.9, 1.2, r));
            s.glow(0x7FEFFF, 1 - 0.8 * smooth(0.09, 0.04, Math.abs(fold(a, 3))) * smooth(0.9, 1.2, r));
        });
        return m.step(0.28).quads(620).sharp(6).crease(34).glows();
    }

    private static Model nozzle() {
        double[][] line = curve(new double[][] {{1.5, 0}, {1.9, 1.2}, {1.5, 2.4}, {2.1, 4}, {2.9, 5.8}, {3.2, 7}}, 24);
        Shape form = (x, y, z) -> {
            double r = Math.hypot(x, z);
            double t = clamp(y / 7, 0, 1) * 24;
            int i = Math.min(23, (int) t);
            double wide = mix(line[i][0], line[i + 1][0], t - i);
            double wall = y > 3 ? Math.abs(r - wide + 0.28) - 0.32 : r - wide;
            double bowl = Math.max(r - wide, Math.abs(y - 3) - 0.4);
            return Math.max(Math.min(wall, bowl), Math.max(-y, y - 7)) * 0.75;
        };
        return new Model("mecha-nozzle", -4, -1, -4, 4, 8, 4)
                .add(form, (x, y, z) -> 0.2 * smooth(-0.2, 0.4, Math.sin(y * 4.2)) * (y < 3 ? 1 : 0) - 0.22 * smooth(0.09, 0.03, Math.abs(fold(Math.atan2(z, x), 14))) * (y > 3 ? 1 : 0), s -> {
                    steel(s);
                    // Heat has coloured the end.
                    double t = smooth(4, 7, s.y);
                    s.over(0xB07A3A, 0.55 * smooth(0, 0.4, t) * smooth(0.8, 0.4, t)).over(0x4A5AC0, 0.6 * smooth(0.45, 0.8, t));
                    if (Math.hypot(s.x, s.z) < 2.6 && s.y > 3 && s.nx * s.x + s.nz * s.z < 0.1) {
                        s.metal = 0;
                        s.color(0x9CF2FF);
                        s.glow(0x54E4FF, 0.9 * smooth(7, 3.6, s.y));
                    }
                })
                .step(0.25).quads(330).sharp(5.6).glows();
    }

    // ---- swords ----

    /** How far the sword bows to the side at a height. */
    private static double bow(double y) {
        return 0.0035 * (y - 6) * (y - 6);
    }

    private static Model katana() {
        Model m = new Model("katana", -4.6, -16, -4.6, 7, 35, 4.6);
        // The grip: ray skin under a crossed band.
        java.util.function.ToDoubleFunction<double[]> wrap = p -> {
            double a = Math.atan2(p[2] * 1.3, p[0]);
            double u = a / Math.PI * 2;
            double v = p[1] / 2.3;
            double one = Math.abs((v + u * 0.5) - Math.round(v + u * 0.5));
            double two = Math.abs((v - u * 0.5) - Math.round(v - u * 0.5));
            return Math.min(one, two);
        };
        m.add((x, y, z) -> {
            double s = x - bow(y);
            return Math.max(length(s / 1.62, z / 1.12, 0) - 1, 0) == 0 ? Math.max((Math.hypot(s / 1.62, z / 1.12) - 1) * 1.1, Math.abs(y + 7.6) - 6)
                    : Math.max((Math.hypot(s / 1.62, z / 1.12) - 1) * 1.1, Math.abs(y + 7.6) - 6);
        }, (x, y, z) -> {
            double w = wrap.applyAsDouble(new double[] {x - bow(y), y, z});
            double c = cells(x * 2.6, y * 2.6, z * 2.6, 350)[0];
            return w < 0.29 ? 0.42 + 0.08 * Math.sin((y + x) * 9) - 0.25 * smooth(0.18, 0.29, w) : 0.14 * smooth(0.5, 0.1, c);
        }, s -> {
            double w = wrap.applyAsDouble(new double[] {s.x - bow(s.y), s.y, s.z});
            if (w < 0.29) {
                s.color(0x2B2A3C).over(0x5A5876, 0.55 * smooth(0.2, 0.05, w)).light(0.9 + 0.2 * noise(s.x * 7, s.y * 7, s.z * 7, 351));
                s.gloss(0.3);
            } else {
                double c = cells(s.x * 2.6, s.y * 2.6, s.z * 2.6, 350)[0];
                s.color(0xEFE8D6).over(0x9C8E74, 0.6 * smooth(0.25, 0.5, c));
                if (Math.abs(Math.abs(s.z) - 1.1) < 0.35 && Math.hypot(s.x - bow(s.y), (s.y + 7.6 - 2.3 * Math.round((s.y + 7.6) / 9.2) * 4) * 0.8) < 0.5) {
                    Craft.gold(s);
                }
            }
        });
        // Cap, collar and the fittings of the sheath.
        double[][] rings = {{-14.2, 1.1, 1.95, 1.45}, {-1.5, 0.7, 1.95, 1.45}, {0.95, 0.75, 2.25, 1.65}, {8.6, 0.35, 2.3, 1.7}, {11.4, 0.35, 2.3, 1.7}, {31.8, 1.7, 2.2, 1.6}};
        m.add((x, y, z) -> {
            double d = 99;
            for (double[] r : rings) {
                double q = (Math.hypot((x - bow(y)) / r[2], z / r[3]) - 1) * r[3];
                double end = Math.abs(y - r[0]) - r[1];
                d = Math.min(d, Math.hypot(Math.max(0, q + 0.3), Math.max(0, end + 0.3)) + Math.min(0, Math.max(q + 0.3, end + 0.3)) - 0.3);
            }
            return d;
        }, (x, y, z) -> {
            double a = Math.atan2(z * 1.3, x - bow(y));
            if (y > 29 || y < -12) {
                return 0.22 * smooth(0.22, 0.06, vine(a * 1.9, (y > 0 ? y - 31.8 : y + 14.2) / 1.2)) - 0.08;
            }
            return 0.07 * Math.sin(a * 24);
        }, Craft::gold);
        // The guard is pierced by two waves and has a raised rim.
        m.add((x, y, z) -> {
            double s = x - bow(y);
            double r = squarish(s, z, 2.6);
            double a = Math.atan2(z, s);
            double lobes = 3.9 + 0.22 * Math.cos(a * 4);
            double d = slab(r - lobes, y + 0.35, 0.42 + 0.22 * smooth(lobes - 0.9, lobes - 0.5, r), 0.2);
            double open = Math.abs(r - 2.85) - 0.34 + 0.5 * smooth(0.55, 0.85, Math.abs(fold(a, 4)));
            return Math.max(d, -Math.max(open, Math.abs(y + 0.35) - 2));
        }, (x, y, z) -> 0.1 * Math.sin(Math.atan2(z, x - bow(y)) * 28), Craft::gold);
        // The lacquered sheath with golden flowers.
        double[][] flowers = {{14.4, 0.35, 1.15}, {17.6, -0.7, 0.8}, {19.8, 0.8, 1.05}, {23.4, -0.35, 1.25}, {26, 0.95, 0.75}, {28.3, -0.5, 0.95}};
        Shape sheath = (x, y, z) -> Math.max((Math.hypot((x - bow(y)) / 1.95, z / 1.35) - 1) * 1.35, Math.max(0.5 - y, y - 32.6));
        java.util.function.ToDoubleFunction<Spot> flower = s -> {
            double best = 9;
            double u = s.x - bow(s.y);
            for (double[] f : flowers) {
                double side = Math.signum(s.z);
                double dx = u - f[1] * side;
                double dy = s.y - f[0] - (side < 0 ? 1.4 : 0);
                double r = Math.hypot(dx, dy) / f[2];
                double a = fold(Math.atan2(dy, dx) + f[0], 5);
                double petal = r - (0.72 + 0.3 * Math.cos(a * 1.6 * Math.PI / (Math.PI / 5) * 0.32));
                petal = Math.max(petal, 0.06 - Math.abs(Math.abs(a) - Math.PI / 5) * r);
                best = Math.min(best, r < 0.2 ? r - 0.14 : petal * f[2]);
            }
            // A branch winds between them.
            double branch = Math.abs(u - 0.8 * Math.sin(s.y * 0.75) * Math.signum(s.z)) - 0.1;
            return s.y > 13 && s.y < 29.5 ? Math.min(best, best < 0.25 ? 9 : branch) : best;
        };
        m.add(sheath, s -> {
            s.color(0x9E1526).over(0xE8404A, 0.4 * smooth(0.3, 1, noise(s.x * 0.9, s.y * 0.35, s.z * 0.9, 352))).over(0x3E0610, 0.35 * smooth(0.55, 0.9, cloud(s.x, s.y * 0.3, s.z, 353)));
            s.gloss(1);
            s.dye();
            // Gold dust in the lacquer.
            double[] c = cells(s.x * 2.4, s.y * 2.4, s.z * 2.4, 354);
            double dust = smooth(0.14, 0.07, c[0]) * (c[2] > 0.72 ? 1 : 0) * smooth(32, 14, s.y);
            double f = flower.applyAsDouble(s);
            if (f < 0.03 || dust > 0.4) {
                s.dye = false;
                Craft.gold(s);
                s.light(f < 0.03 ? 1 + 0.3 * smooth(0, -0.4, f) : 1);
            } else if (f < 0.13) {
                s.over(0x2A040A, 0.6);
            }
        });
        // The cord that ties the sheath.
        m.add((x, y, z) -> {
            double s = x - bow(y);
            double q = (Math.hypot(s / 2.45, z / 1.85) - 1) * 1.85;
            double band = Math.max(q, Math.abs(y - 10) - 1);
            double loop = Math.hypot(Math.hypot(s, y - 10.2) - 1.05, z - 2.3) - 0.34;
            return Math.min(Math.max(band, -q - 0.7), loop);
        }, (x, y, z) -> 0.16 * Math.sin((y * 2 + Math.atan2(z, x - bow(y)) * 1.5) * 3.1), s -> {
            s.color(0x34324A).over(0x7C78A0, 0.5 * noise(s.x * 6, s.y * 6, s.z * 6, 355));
        });
        return m.step(0.26).quads(1150).longest(8).sharp(6.4);
    }

    private static Model strap() {
        double back = 4.3;
        Shape bands = (x, y, z) -> {
            double a = (x - (y - 12)) * 0.7071;
            double b = (x + (y - 12)) * 0.7071;
            double one = slab(Math.max(Math.abs(a) - 1.35, Math.abs(b) - 12), z - back, 0.4, 0.2);
            double two = slab(Math.max(Math.abs(b) - 1.35, Math.abs(a) - 12), z - back - 0.55, 0.4, 0.2);
            return Math.max(Math.min(one, two), Math.max(Math.abs(x) - 8.1, Math.abs(y - 12) - 10));
        };
        return new Model("katana-strap", -9, 1, 3, 9, 23, 8)
                .add(bands, (x, y, z) -> {
                    double a = (x - (y - 12)) * 0.7071;
                    double b = (x + (y - 12)) * 0.7071;
                    double u = Math.abs(a) < Math.abs(b) ? a : b;
                    double v = Math.abs(a) < Math.abs(b) ? b : a;
                    double stitch = Math.max(Math.abs(Math.abs(u) - 0.98) - 0.07, Math.abs(v * 1.2 - Math.floor(v * 1.2) - 0.5) - 0.3);
                    return 0.12 * noise(x * 3, y * 3, 0, 356) + 0.22 * smooth(0.08, 0, stitch) - 0.1 * smooth(0.2, 0.05, Math.abs(Math.abs(u) - 0.98));
                }, s -> {
                    double a = (s.x - (s.y - 12)) * 0.7071;
                    double b = (s.x + (s.y - 12)) * 0.7071;
                    double u = Math.abs(a) < Math.abs(b) ? a : b;
                    double v = Math.abs(a) < Math.abs(b) ? b : a;
                    double stitch = Math.max(Math.abs(Math.abs(u) - 0.98) - 0.07, Math.abs(v * 1.2 - Math.floor(v * 1.2) - 0.5) - 0.3);
                    s.color(0x3A3038).over(0x1C161C, 0.6 * noise(s.x * 2, s.y * 2, 0, 356)).over(0x7A6A70, 0.3 * smooth(-1.35, -1.25, -Math.abs(u)));
                    s.gloss(0.45);
                    if (stitch < 0.03) {
                        s.color(0xD8B26A);
                    }
                })
                .add((x, y, z) -> {
                    double r = Math.hypot(x, y - 12);
                    double d = slab(r - 3.3, z - back - 1.2, 0.8, 0.35);
                    return Math.max(d, -Math.max(r - 1.15, back + 1.3 - z));
                }, (x, y, z) -> {
                    double r = Math.hypot(x, y - 12);
                    double a = Math.atan2(y - 12, x);
                    double petal = Math.abs(r - 2 - 0.55 * Math.cos(a * 8));
                    return 0.3 * smooth(0.3, 0.05, Math.abs(r - 2.95)) + 0.2 * smooth(0.2, 0.05, petal) + 0.2 * smooth(0.25, 0.05, Math.abs(r - 1.3));
                }, Craft::gold)
                .add((x, y, z) -> egg(x, y - 12, z - back - 1.4, 1.05, 1.05, 0.8), s -> {
                    s.color(0xB0182C).over(0xFF8A80, 0.6 * smooth(0.7, 0, Math.hypot(s.x + 0.3, s.y - 11.6))).gloss(1);
                    s.dye();
                })
                .step(0.25).quads(520).sharp(6.2);
    }
}
