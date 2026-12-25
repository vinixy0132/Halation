package sculpt;

import static sculpt.Craft.*;
import static sculpt.Shapes.*;

import java.util.List;
import sculpt.Shapes.Shape;

/** Halo, crown and hats. The head reaches from -8 to 8 to the sides and from -16 to 0 in height; -z is the front. */
final class Hats {
    private Hats() {
    }

    static void all(List<Model> out) {
        out.add(halo());
        out.add(crown());
        out.add(strawBrim());
        out.add(strawTop());
        out.add(ribbonEnd());
        out.add(witchBrim());
        out.add(witchCone());
        out.add(witchStar());
        out.add(santaBand());
        out.add(santaCone());
        out.add(santaPom());
        out.add(holly());
    }

    // Halo: lies flat, y is its axis.

    private static Model halo() {
        double big = 9.1;
        Shape band = (x, y, z) -> {
            double r = Math.hypot(x, z) - big;
            double plate = box2(r, y, 1.05, 0.3) - 0.1;
            double rims = Math.min(Math.hypot(r - 1.2, y), Math.hypot(r + 1.2, y)) - 0.42;
            return join(plate, rims, 0.2);
        };
        Shape engraving = (x, y, z) -> {
            double r = Math.hypot(x, z) - big;
            double a = Math.atan2(z, x);
            if (Math.abs(r) > 0.95) {
                return rope(Math.atan2(y, Math.abs(r) - 1.2), a * 60, 0.16);
            }
            return 0.2 * smooth(0.17, 0.05, vine(a / Math.TAU * 72, r * 1.35)) - 0.06;
        };
        Shape rays = (x, y, z) -> {
            double p = Math.hypot(x, z);
            double a = Math.atan2(z, x);
            double long6 = fold(a, 6);
            double long12 = fold(a + Math.PI / 12, 12);
            double t = (p - big - 1) / 7.2;
            double main = p * Math.sin(long6);
            double blade = Math.max(slant(main, y, 1.1 * (1 - t), 0.62 * (1 - t * 0.8)), big + 0.8 - p);
            t = (p - big - 1) / 4;
            double wave = p * Math.sin(long12) + 0.28 * Math.sin((p - big) * 1.7) * Math.signum(long12 + 1);
            double flame = Math.max(slant(wave, y, 0.8 * (1 - t), 0.45 * (1 - t * 0.8)), big + 0.8 - p);
            double small = fold(a + Math.PI / 24, 24);
            t = (p - big - 1) / 1.7;
            double tooth = Math.max(slant(p * Math.sin(small), y, 0.45 * (1 - t), 0.35 * (1 - t * 0.6)), big + 0.8 - p);
            return Math.min(Math.max(blade, p - big - 7.7), Math.min(Math.max(flame, p - big - 4.6), Math.max(tooth, p - big - 2.3)));
        };
        Shape beads = (x, y, z) -> {
            double a = fold(Math.atan2(z, x), 36);
            double p = Math.hypot(x, z);
            return length(p * Math.cos(a) - big + 1.95, y, p * Math.sin(a)) - 0.4;
        };
        Shape stones = (x, y, z) -> {
            double a = fold(Math.atan2(z, x), 6);
            double p = Math.hypot(x, z);
            double u = p * Math.cos(a) - big;
            double w = p * Math.sin(a);
            return Math.max(cut(u * 0.82, w, -Math.abs(y), 1.25, 1.35, 8), -y - 9);
        };
        Shape bed = (x, y, z) -> {
            double a = fold(Math.atan2(z, x), 6);
            double p = Math.hypot(x, z);
            double u = (p * Math.cos(a) - big) * 0.82;
            double w = p * Math.sin(a);
            double q = Math.hypot(u, w);
            double cup = box2(q - 1.45, y, 0.18, 0.5) - 0.12;
            double claw = length(q * Math.cos(fold(Math.atan2(w, u) + Math.PI / 4, 4)) - 1.3,
                    q * Math.sin(fold(Math.atan2(w, u) + Math.PI / 4, 4)), Math.abs(y) - 0.62) - 0.3;
            return join(cup, claw, 0.2);
        };
        return new Model("halo", -19, -2, -19, 19, 2, 19)
                .add(band, engraving, s -> {
                    gold(s);
                    s.dye();
                    double r = Math.hypot(s.x, s.z) - big;
                    if (Math.abs(r) < 0.95) {
                        s.over(0x5A2A08, 0.55 * smooth(0.06, 0.17, vine(Math.atan2(s.z, s.x) / Math.TAU * 72, r * 1.35)));
                    }
                })
                .add(rays, s -> {
                    gold(s);
                    s.dye().over(0xFFF3C4, 0.45 * smooth(big + 2, big + 8, Math.hypot(s.x, s.z)));
                })
                .add(beads, s -> {
                    gold(s);
                    s.dye().over(0xFFF0C0, 0.3);
                })
                .add(bed, s -> {
                    gold(s);
                    s.dye();
                })
                .add(stones, s -> {
                    gem(s, 0x0B7A9A, 0x5BF0F2, 0, 0, 0);
                    s.glow(0x46E4F0, 0.45);
                })
                .step(0.2).quads(2600).sharp(9).longest(5).crease(35).glows();
    }

    /** A blade with a ridge: its section is a rhombus. */
    private static double slant(double u, double v, double wide, double high) {
        if (wide <= 0.02) {
            return Math.hypot(u, v) + 0.02;
        }
        high = Math.max(0.05, high);
        return (Math.abs(u) * high + Math.abs(v) * wide - wide * high) / Math.hypot(wide, high);
    }

    // Crown. up counts from the lower edge.

    private static final double[][] CURL = curve(new double[][] {{1.1, 8.3, 0, 0.7}, {2.4, 9.6, 0, 0.95}, {3.6, 9.9, 0, 0.95}, {4.2, 9.0, 0, 0.8},
        {3.8, 8.1, 0, 0.62}}, 16);

    private static double lily(double q, double up) {
        double t = clamp((up - 7) / 7.6, 0, 1);
        double petal = (q - 1.75 * Math.pow(Math.sin(Math.PI * Math.pow(t, 0.72)), 0.9) - 0.05) * 0.85;
        petal = Math.max(petal, Math.max(6 - up, up - 14.6));
        double side = along(q, up, 0, CURL)[0];
        double bar = box2(q, up - 7.6, 2.1, 0.42) - 0.2;
        double foot = Math.max(q - 3.1 + (up - 5) * 0.55, Math.max(4.6 - up, up - 7.8));
        return Math.min(join(Math.min(petal, side), foot, 0.4), bar);
    }

    private static Model crown() {
        Shape wall = (x, y, z) -> {
            double up = -14 - y;
            double r = squarish(x, z, 6);
            double band = box2(r - 10.7, up - 3, 0.42, 2.8) - 0.12;
            double low = Math.hypot(r - 10.9, up - 0.55) - 0.62;
            double high = Math.hypot(r - 10.9, up - 5.6) - 0.58;
            double q = Math.min(Math.abs(x), Math.abs(z));
            double plan = lily(q, up);
            double c = 9.35 - q;
            // Corner points: a slim leaf that carries a pearl; small teeth between.
            double t = clamp((up - 5) / 6.4, 0, 1);
            double leaf = Math.max((c - 2.3 * Math.pow(1 - t, 0.75) + 0.0) * 0.8, Math.max(4.6 - up, up - 11.2));
            double tooth = Math.max((Math.abs(q - 5.55) - 0.95 * (1 - clamp((up - 5) / 3.2, 0, 1))) * 0.9, Math.max(4.6 - up, up - 8.2));
            plan = Math.min(plan, Math.min(leaf, tooth));
            double ornament = slab(plan, r - 10.7, 0.5 + 0.35 * smooth(0, 1.6, -plan), 0.3);
            return join(join(band, ornament, 0.35), Math.min(low, high), 0.25);
        };
        Shape work = (x, y, z) -> {
            double up = -14 - y;
            double r = squarish(x, z, 6);
            double q = Math.abs(x) > Math.abs(z) ? z * Math.signum(x) : -x * Math.signum(z);
            if (up < 1.2 || up > 5 && up < 6.2) {
                return rope(Math.atan2(up - (up < 3 ? 0.55 : 5.6), r - 10.9), q * 3.4, 0.2);
            }
            if (up < 5) {
                return 0.22 * smooth(0.2, 0.06, vine(q * 0.55 + 20, (up - 3.05) * 0.62)) - 0.08;
            }
            double a = Math.abs(q);
            double plan = lily(a, up);
            // Veins on the lily and a bevel along every edge.
            double vein = 0.12 * smooth(0.16, 0.04, Math.abs(a)) * smooth(8, 9, up) + 0.1 * Math.cos(a * 7 - up * 1.5) * smooth(-0.35, -0.7, plan);
            double c = 9.35 - a;
            double t = clamp((up - 5) / 6.4, 0, 1);
            double leaf = c - 2.3 * Math.pow(1 - t, 0.75);
            if (c < 2.6 && up > 6.2) {
                vein = 0.2 * smooth(0.14, 0.04, Math.abs(Math.hypot(c, up - 7.6) - 0.75)) + 0.2 * smooth(0.3, 0.15, Math.hypot(c, up - 7.6))
                        + 0.14 * smooth(0.12, 0.03, Math.abs(c)) * smooth(8.4, 8.6, up);
                plan = leaf;
            }
            return vein - 0.14 * smooth(0.12, 0, Math.abs(plan + 0.42));
        };
        Shape cloth = (x, y, z) -> {
            double up = -14 - y;
            double r = squarish(x, z, 5);
            double a = Math.atan2(z, x);
            double puff = 0.55 * Math.sqrt(Math.abs(Math.cos(a * 4)));
            double top = up - 5.2 - 4.4 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.min(1, r / 10.2), 2.4))) - puff * Math.min(1, r / 4);
            return Math.max(top * 0.7, Math.max(r - 10.2, 0.4 - up));
        };
        Shape button = (x, y, z) -> egg(x, y + 24, z, 1.3, 0.8, 1.3);
        Shape pearls = (x, y, z) -> length(Math.abs(x) - 9.25, y + 26.3, Math.abs(z) - 9.25) - 1.35;
        Shape seats = (x, y, z) -> {
            double q = Math.min(Math.abs(x), Math.abs(z));
            double out = Math.max(Math.abs(x), Math.abs(z)) - 11;
            double up = -14 - y - 3.05;
            double mid = Math.hypot(Math.hypot(q * 0.86, up) - 1.98, out - 0.35) - 0.36;
            double side = Math.hypot(Math.hypot(q - 6, up) - 1.32, out - 0.3) - 0.3;
            double tip = length(q, -14 - y - 7.6, out - 0.75) - 0.75;
            return Math.min(mid, Math.min(side, tip));
        };
        Shape big = (x, y, z) -> {
            double q = Math.min(Math.abs(x), Math.abs(z));
            return cut(q * 0.86, -14 - y - 3.05, 11.05 - Math.max(Math.abs(x), Math.abs(z)), 1.85, 1.7, 8);
        };
        Shape small = (x, y, z) -> {
            double q = Math.min(Math.abs(x), Math.abs(z));
            return cut(q - 6, -14 - y - 3.05, 11.05 - Math.max(Math.abs(x), Math.abs(z)), 1.22, 1.2, 6);
        };
        return new Model("crown", -13, -30, -13, 13, -13, 13)
                .add(wall, work, s -> {
                    gold(s);
                    s.dye();
                    double up = -14 - s.y;
                    if (up > 1.2 && up < 5) {
                        double q = Math.abs(s.x) > Math.abs(s.z) ? s.z * Math.signum(s.x) : -s.x * Math.signum(s.z);
                        s.over(0x5A2A08, 0.6 * smooth(0.08, 0.2, vine(q * 0.55 + 20, (up - 3.05) * 0.62)));
                    }
                })
                .add(cloth, (x, y, z) -> 0.05 * noise(x * 5, y * 5, z * 5, 31), s -> {
                    double a = Math.atan2(s.z, s.x);
                    double seam = Math.abs(Math.cos(a * 4));
                    s.color(0x9C1238).over(0x3E0418, 0.75 * smooth(0.5, 0.05, seam)).over(0xE04468, 0.35 * smooth(0.4, 1, -s.ny * seam));
                    s.light(0.9 + 0.2 * noise(s.x * 6, s.y * 6, s.z * 6, 32));
                })
                .add(button, s -> {
                    gold(s);
                    s.dye();
                })
                .add(pearls, s -> s.color(0xF1E9F4).over(0xE7B8D2, 0.3 * smooth(0.2, 0.9, s.ny)).over(0xBFD8F4, 0.35 * smooth(-0.2, 0.6, s.nx * s.nz)).gloss(1))
                .add(seats, s -> {
                    gold(s);
                    s.dye().over(0xFFF0C0, 0.2);
                })
                .add(big, s -> gem(s, 0x7A0418, 0xFF4A62, 0, 0, 0))
                .add(small, s -> gem(s, 0x0A2A9A, 0x58A8FF, 0, 0, 0))
                .step(0.28).quads(3400).sharp(5.6).longest(5).crease(56);
    }

    // Straw hat

    /** Straw plaited in rings: height of the plait at a place across the rows and along them. */
    private static double plait(double row, double along) {
        double n = Math.floor(row);
        double v = row - n - 0.5;
        double u = along + (Math.floorMod((int) n, 2) == 0 ? 0 : 0.5);
        double k = u - Math.floor(u) - 0.5;
        // Every row is a braid of slanted straws.
        double lean = k + v * 0.7;
        lean -= Math.round(lean);
        return Math.sqrt(Math.max(0, 1 - 3.4 * v * v)) * (0.55 + 0.45 * Math.cos(lean * Math.TAU))
                + 0.14 * Math.cos((lean * 5 + 0.3) * Math.TAU) * Math.cos(lean * Math.PI);
    }

    private static void straw(Spot s, double row, double along) {
        double n = Math.floor(row);
        double u = along + (Math.floorMod((int) n, 2) == 0 ? 0 : 0.5) + (row - n - 0.5) * 0.7;
        double one = random((int) n, (int) Math.floor(u + 0.5), 3, 41);
        double fibre = noise(row * 9, along * 5, 0, 42);
        s.color(0xD9A646).over(0xF6DC8E, 0.75 * one * one).over(0x9A6420, 0.4 * smooth(0.72, 1, 1 - one));
        s.light(0.86 + 0.26 * fibre).over(0x6A3E12, 0.55 * smooth(0.35, 0, plait(row, along)));
        s.gloss = 0.12;
        s.wear = 0.12;
    }

    private static Model strawBrim() {
        Shape disc = (x, y, z) -> {
            double r = Math.hypot(x, z);
            double a = Math.atan2(z, x);
            double edge = 17 + 0.28 * Math.sin(a * 5) + 0.2 * Math.sin(a * 11 + 1);
            return Math.max(box2(r - 8, y + 14.5, edge - 8 - 0.3, 0.22) - 0.3, 8.2 - squarish(x, z, 8));
        };
        // A few straws have come loose at the edge.
        double[][] loose = new double[22][];
        for (int i = 0; i < loose.length; i++) {
            double a = i * Math.TAU / loose.length + random(i, 0, 0, 43) * 0.25;
            double b = a + 0.1 * (random(i, 1, 0, 43) - 0.2);
            double r = 17.6 + 1.6 * random(i, 2, 0, 43);
            loose[i] = new double[] {Math.cos(a) * 16, -14.5, Math.sin(a) * 16, Math.cos(b) * r, -14.7 + random(i, 3, 0, 43) * 0.7, Math.sin(b) * r};
        }
        Shape ends = (x, y, z) -> {
            double d = 1e9;
            for (double[] e : loose) {
                d = Math.min(d, rod(x, y, z, new double[] {e[0], e[1], e[2]}, new double[] {e[3], e[4], e[5]}, 0.34, 0.2));
            }
            return d;
        };
        return new Model("straw-brim", -20, -17, -20, 20, -12, 20)
                .add(disc, (x, y, z) -> {
                    double r = Math.hypot(x, z);
                    double a = Math.atan2(z, x);
                    double row = r / 0.95;
                    return 0.24 * plait(row, a * Math.round(Math.floor(row) * 0.95 * 0.72 * Math.TAU / 2) / Math.PI) - 0.1;
                }, s -> {
                    double r = Math.hypot(s.x, s.z);
                    double row = r / 0.95;
                    straw(s, row, Math.atan2(s.z, s.x) * Math.round(Math.floor(row) * 0.95 * 0.72 * Math.TAU / 2) / Math.PI);
                    if (r > 16.3) {
                        s.over(0xA86E28, 0.35);
                    }
                })
                .add(ends, s -> s.color(0xE4B95C).light(0.85 + 0.3 * noise(s.x, s.y, s.z, 44)))
                .step(0.3).quads(1500).longest(3.2).sharp(7);
    }

    /** The upper part of the straw hat: its distance and the length along its outline, for the rows of straw. */
    private static double dome(double x, double y, double z) {
        double up = -14 - y;
        double r = squarish(x, z, up < 4 ? 7 : Math.max(2.6, 7 - (up - 4) * 0.62));
        double wide = 10.2 - Math.max(0, up - 6) * 0.05;
        double cap = Math.hypot(Math.max(0, r - wide + 4.2), Math.max(0, up - 7.4)) - 4.2;
        double dent = 0.9 * smooth(6.5, 2, r);
        return Math.max(cap + dent * smooth(9, 11, up), -up) * 0.95;
    }

    private static Model strawTop() {
        Shape band = (x, y, z) -> {
            double up = -14 - y;
            double r = squarish(x, z, 7);
            double fold = 0.12 * Math.sin(Math.atan2(z, x) * 9 + up * 0.8);
            return box2(r - 9.9 - fold, up - 3.1, 0.95, 1.75) - 0.3;
        };
        Shape folds = (x, y, z) -> {
            double up = -14 - y;
            double a = Math.atan2(z, x);
            return 0.16 * Math.sin(up * 3.1 + 1.6 * Math.sin(a * 3 + 1) + 0.7 * Math.sin(a * 7)) + 0.03 * weave(a * 60, up * 6);
        };
        double[] f = {-5.5, -18.8, -11.4};
        Shape seeds = (x, y, z) -> {
            double[] p = flowerPlace(x, y, z, f);
            return egg(p[0], p[1], p[2] + 0.4, 1.75, 1.75, 0.95);
        };
        Shape petals = (x, y, z) -> {
            double[] p = flowerPlace(x, y, z, f);
            double d = 1e9;
            for (int k = 0; k < 2; k++) {
                double a = Math.atan2(p[1], p[0]) + k * Math.PI / 13;
                double b = fold(a, 13);
                double r = Math.hypot(p[0], p[1]);
                double u = r * Math.cos(b);
                double v = r * Math.sin(b);
                double t = clamp((u - 1) / 3.6, 0, 1);
                double wide = 0.86 * Math.pow(Math.sin(Math.PI * Math.pow(t * 0.94 + 0.06, 0.75)), 0.8);
                double plan = Math.max((Math.abs(v) - wide) * 0.9, Math.max(1 - u, u - 4.6));
                d = Math.min(d, slab(plan, p[2] + 0.1 - k * 0.5 + 0.35 * t * t * (k == 0 ? 1 : -0.4) + 0.12 * v * v, 0.24, 0.16));
            }
            return d;
        };
        Shape knot = (x, y, z) -> {
            double a = Math.abs(x);
            double up = -17 - y;
            double zz = z - 11.6;
            double loop = slab(outline(a, up, BOW), zz + 0.15 * (a - 2.5), 0.85 * smooth(5.6, 3.2, a) + 0.25, 0.25);
            return Math.min(loop, egg(x, up, zz - 0.3, 1.25, 1.5, 1.1));
        };
        return new Model("straw-top", -13, -29, -14, 13, -13, 14)
                .add(Hats::dome, (x, y, z) -> {
                    double[] p = domePlace(x, y, z);
                    return 0.24 * plait(p[0], p[1]) - 0.1;
                }, s -> {
                    double[] p = domePlace(s.x, s.y, s.z);
                    straw(s, p[0], p[1]);
                })
                .add(band, folds, s -> {
                    double up = -14 - s.y;
                    s.color(0xC4303A).over(0xF07070, 0.35 * smooth(0.1, 0.8, -s.ny)).over(0x6A0C1C, 0.5 * smooth(0.1, 0.8, s.ny));
                    if (Math.abs(up - 3.1) > 1.6) {
                        s.over(0xF6D27A, 0.75);
                    }
                    s.dye().gloss(0.25);
                })
                .add(knot, (x, y, z) -> 0.12 * Math.sin((Math.abs(x) * 0.6 + Math.abs(y + 17)) * 5) * smooth(4.8, 1.5, Math.abs(x)), s -> {
                    s.color(0xC4303A).over(0x6A0C1C, 0.55 * smooth(3, 1.2, Math.abs(s.x)) * smooth(0.6, 1.2, Math.abs(s.x)));
                    s.dye().gloss(0.3);
                })
                .add(petals, (x, y, z) -> {
                    double[] p = flowerPlace(x, y, z, f);
                    return 0.05 * Math.sin(Math.atan2(p[1], p[0]) * 26 * 4);
                }, s -> {
                    double[] p = flowerPlace(s.x, s.y, s.z, f);
                    double r = Math.hypot(p[0], p[1]);
                    s.color(0xFFC21E).over(0xD9680A, 0.8 * smooth(3, 1.4, r)).over(0xFFEB84, 0.6 * smooth(3, 4.6, r));
                })
                .add(seeds, (x, y, z) -> 0.16 * seed(flowerPlace(x, y, z, f))[0], s -> {
                    double[] p = flowerPlace(s.x, s.y, s.z, f);
                    double[] q = seed(p);
                    double r = Math.hypot(p[0], p[1]);
                    s.color(0x4A2410).over(0xB0702A, 0.75 * smooth(0.75, 1.5, r) * q[0]).over(0x1C0C06, 0.7 * smooth(0.5, 0.1, q[0]));
                })
                .step(0.3).quads(2600).longest(5).sharp(7);
    }

    private static double[] domePlace(double x, double y, double z) {
        double up = -14 - y;
        double r = Math.hypot(x, z);
        double corner = up < 7.4 ? up : 7.4 + Math.max(0, up - 7.4) + Math.max(0, 9.6 - squarish(x, z, 3));
        double row = corner / 0.95;
        double n = Math.floor(row);
        double around = up < 8.5 ? 46 : Math.max(5, Math.round(r / 9.6 * 46));
        return new double[] {row, Math.atan2(z, x) / Math.TAU * around + n * 0.0};
    }

    private static double[] flowerPlace(double x, double y, double z, double[] at) {
        double[] p = turn(x - at[0], z - at[2], 0.2);
        double[] q = turn(y - at[1], p[1], -0.15);
        return new double[] {p[0], q[0], q[1]};
    }

    /** The seeds in the middle of a sunflower lie in spirals. */
    private static double[] seed(double[] p) {
        double best = 9;
        for (int i = 0; i < 90; i++) {
            double r = 0.185 * Math.sqrt(i + 0.4);
            double a = i * 2.39996;
            best = Math.min(best, Math.hypot(p[0] - Math.cos(a) * r, p[1] - Math.sin(a) * r));
        }
        return new double[] {smooth(0.17, 0.05, best)};
    }

    private static final double[][] BOW = curve(new double[][] {{0.4, -0.5}, {2.4, -1.9}, {4.6, -2.3}, {5.5, -1.2}, {5.2, 0.4}, {5.4, 1.7}, {4.2, 2.4},
        {2.2, 1.6}, {0.4, 0.5}}, 40);

    private static Model ribbonEnd() {
        return new Model("ribbon-end", -4, -1, -1.5, 4, 18, 1.5)
                .add((x, y, z) -> {
                    double wide = 1.7 + 0.09 * y;
                    double plan = Math.max((Math.abs(x) - wide) * 0.98, Math.max(-y, (y - 16.5 + 1.1 * (wide - Math.abs(x))) * 0.7));
                    return slab(plan, z - 0.25 * Math.sin(x * 1.6 + y * 0.12), 0.24, 0.14);
                }, (x, y, z) -> 0.05 * Math.sin(x * 5 + y * 0.2), s -> {
                    double wide = 1.7 + 0.09 * s.y;
                    s.color(0xC4303A).over(0x6A0C1C, 0.4 * smooth(4, 0, s.y)).over(0xF07070, 0.3 * Math.max(0, Math.sin(s.x * 1.6 + s.y * 0.12 + 1)));
                    if (Math.abs(s.x) > wide - 0.42) {
                        s.over(0xF6D27A, 0.8);
                    }
                    s.dye().gloss(0.2);
                }).step(0.22).quads(110).longest(3).sharp(7);
    }

    // Witch hat

    private static void velvet(Spot s, int deep, int middle, int light) {
        double nap = noise(s.x * 7, s.y * 7, s.z * 7, 51);
        s.color(middle).over(deep, 0.5 * smooth(0.1, 0.9, s.ny)).over(light, 0.35 * smooth(0.0, 0.8, -s.ny)).light(0.88 + 0.22 * nap);
        s.wear = 0.12;
    }

    private static double brimEdge(double a) {
        return 17.2 + 0.7 * Math.sin(a * 3 + 1) + 0.35 * Math.sin(a * 5);
    }

    private static Model witchBrim() {
        Shape disc = (x, y, z) -> {
            double r = Math.hypot(x, z);
            double a = Math.atan2(z, x);
            double e = brimEdge(a);
            double plate = Math.max(box2(r - 8, y + 14.5, e - 8 - 0.3, 0.2) - 0.3, 8.2 - squarish(x, z, 8));
            return join(plate, Math.hypot(r - e, y + 14.5) - 0.6, 0.3);
        };
        return new Model("witch-brim", -20, -17, -20, 20, -12, 20)
                .add(disc, (x, y, z) -> {
                    double r = Math.hypot(x, z);
                    double a = Math.atan2(z, x);
                    double e = brimEdge(a);
                    if (r > e - 0.75) {
                        return rope(Math.atan2(y + 14.5, r - e), a * 42, 0.22);
                    }
                    double fold = 0.22 * Math.sin(a * 13 + r * 0.35 + Math.sin(a * 4)) * smooth(9, 12, r) * smooth(e - 1, e - 4, r);
                    return fold + 0.2 * smooth(0.2, 0.08, pattern(r, a, e)) + 0.03 * weave(x * 4, z * 4);
                }, s -> {
                    double r = Math.hypot(s.x, s.z);
                    double a = Math.atan2(s.z, s.x);
                    double e = brimEdge(a);
                    if (r > e - 0.75) {
                        gold(s);
                        return;
                    }
                    velvet(s, 0x2A1458, 0x5A34A4, 0x8E63DA);
                    s.dye();
                    if (pattern(r, a, e) < 0.17) {
                        s.metal(0xF2C04A, 0.6);
                        s.dye = false;
                    }
                }).step(0.3).quads(1500).longest(3.2).sharp(7);
    }

    /** Golden thread on the brim: moons and stars in turn between two thin lines. */
    private static double pattern(double r, double a, double e) {
        double lines = Math.min(Math.abs(r - e + 1.5), Math.abs(r - e + 5.2)) + 0.06;
        int n = 14;
        double part = fold(a, n);
        int which = Math.floorMod((int) Math.round(a / (Math.TAU / n)), 2);
        double u = part * (e - 3.4);
        double v = r - e + 3.4;
        double shape = which == 0 ? star(u, v, 5, 1.35, 0.6) : Math.max(Math.hypot(u, v) - 1.15, 0.95 - Math.hypot(u - 0.6, v - 0.2));
        double dots = Math.hypot(fold(a + Math.PI / n, n) * (e - 3.4), v) - 0.18;
        return Math.min(lines, Math.max(0, Math.min(shape, dots)));
    }

    private static double witchWide(double up, double a) {
        double t = clamp((up - 5) / 27, 0, 1);
        double fold = Math.sin(up * 0.95 + Math.sin(a) * 1.3 + 0.5 * Math.sin(a * 2 + 1));
        return (up < 5 ? 10.1 : 0.7 + 9.4 * Math.pow(1 - t, 1.55)) + 0.75 * fold * smooth(6, 10, up) * (1 - t * 0.75);
    }

    private static Model witchCone() {
        double high = 32;
        Shape cone = (x, y, z) -> {
            double up = -y;
            double a = Math.atan2(z, x);
            double r = squarish(x, z, up < 5 ? 7 : Math.max(2.1, 7 - (up - 5) * 0.8));
            double tip = length(x, y + high - 0.4, z) - 0.95;
            return Math.min(Math.max((r - witchWide(up, a)) * 0.8, Math.max(-up, up - high)), tip);
        };
        Shape belt = (x, y, z) -> {
            double up = -y;
            double r = squarish(x, z, 7);
            return box2(r - 10.1, up - 3.1, 0.75, 1.85) - 0.25;
        };
        Shape buckle = (x, y, z) -> {
            double up = -y - 3.1;
            double frame = Math.max(box2(x, up, 3, 2.35) - 0.5, -(box2(x, up, 1.75, 1.15) - 0.3));
            double pin = rod(x, up, z, new double[] {-2.2, 0, -11.9}, new double[] {1.4, 0, -12.1}, 0.42, 0.3);
            return Math.min(slab(frame, z + 11.4, 0.6, 0.3), pin);
        };
        return new Model("witch-cone", -13, -34, -13, 13, 1, 13)
                .add(cone, (x, y, z) -> {
                    double up = -y;
                    double a = Math.atan2(z, x);
                    double fine = 0.12 * Math.sin(up * 2.3 + 2 * Math.sin(a * 2 + 2) + a) * smooth(6, 9, up);
                    double[] p = patch(a, up);
                    double sewn = p[0] < 0 ? 0.28 : 0;
                    double thread = p[1] < 0.2 ? 0.2 : 0;
                    double sky = heaven(a, up, witchWide(up, a)) < 0.12 && p[0] > 0.6 ? 0.16 : 0;
                    return fine + sewn + thread + sky + 0.03 * weave(a * witchWide(up, a) * 4, up * 4);
                }, s -> {
                    double up = -s.y;
                    double a = Math.atan2(s.z, s.x);
                    velvet(s, 0x2A1458, 0x5A34A4, 0x8E63DA);
                    s.dye();
                    double[] p = patch(a, up);
                    if (p[0] < 0) {
                        s.dye = false;
                        boolean check = Math.floorMod((int) Math.floor(p[2] * 1.1 + 20) + (int) Math.floor(p[3] * 1.1 + 20), 2) == 0;
                        s.color(p[4] == 0 ? check ? 0x3FA177 : 0x2B7A5A : check ? 0xD0678F : 0xA8426C);
                        s.light(0.9 + 0.2 * weave(p[2] * 5, p[3] * 5));
                    }
                    if (p[1] < 0.2) {
                        s.dye = false;
                        s.color(0xF7E3B4);
                    } else if (p[0] > 0.6 && heaven(a, up, witchWide(up, a)) < 0.12) {
                        s.dye = false;
                        s.metal(0xF2C04A, 0.6);
                    }
                })
                .add(belt, (x, y, z) -> {
                    double up = -y - 3.1;
                    double a = Math.atan2(z, x);
                    double stitch = Math.abs(Math.abs(up) - 1.5) < 0.16 && Math.sin(a * 70) > -0.3 ? 0.14 : 0;
                    return stitch + 0.08 * (cells(x * 1.6, y * 1.6, z * 1.6, 52)[1] - cells(x * 1.6, y * 1.6, z * 1.6, 52)[0]);
                }, s -> {
                    double up = -s.y - 3.1;
                    s.color(0x3E2430).over(0x7A4C4C, 0.4 * smooth(1.2, 2.1, Math.abs(up)));
                    if (Math.abs(Math.abs(up) - 1.5) < 0.16 && Math.sin(Math.atan2(s.z, s.x) * 70) > -0.3) {
                        s.color(0xE8C48A);
                    }
                    s.gloss = 0.35;
                    s.wear = 0.4;
                })
                .add(buckle, (x, y, z) -> 0.1 * Math.sin(Math.atan2(-y - 3.1, x) * 24), Craft::gold)
                .step(0.3).quads(2400).longest(2.6).sharp(7);
    }

    /** Two patches sewn on: distance to the outline, distance to a stitch, the place on it and which one. */
    private static double[] patch(double a, double up) {
        double[] best = {9, 9, 0, 0, 0};
        double[][] all = {{-2.35, 10.2, 2.7, 2.5, 0.2}, {0.45, 13.5, 2.2, 2, -0.25}, {-0.75, 21, 1.5, 1.5, 0.3}};
        for (int i = 0; i < all.length; i++) {
            double[] q = all[i];
            double wide = witchWide(q[1], q[0]);
            double[] p = turn(Math.IEEEremainder(a - q[0], Math.TAU) * wide, up - q[1], q[4]);
            double d = box2(p[0], p[1], q[2] - 0.3, q[3] - 0.3) - 0.3;
            if (d < best[0]) {
                // Stitches cross the edge at right angles.
                boolean flat = Math.abs(p[0]) / q[2] > Math.abs(p[1]) / q[3];
                double run = flat ? p[1] : p[0];
                double near = Math.abs(run * 1.15 - Math.round(run * 1.15)) / 1.15;
                best = new double[] {d, Math.max(near * 1.3, Math.abs(d) - 0.35), p[0], p[1], i % 2};
            }
        }
        return best;
    }

    /** Small golden stars and one moon scattered over the hat. */
    private static double heaven(double a, double up, double wide) {
        double[][] all = {{-1.55, 15, 1.7, 0}, {2.9, 9, 1.2, 1}, {1.5, 9.5, 1.5, 1}, {2.2, 16, 1.1, 1}, {-0.4, 8.6, 1.1, 1}, {-2.7, 17, 0.9, 1}, {0.9, 19.5, 0.9, 1},
            {-1.7, 8.3, 0.7, 1}, {1.6, 22, 0.8, 1}, {-1.1, 10.8, 0.6, 1}};
        double d = 9;
        for (double[] q : all) {
            double u = Math.IEEEremainder(a - q[0], Math.TAU) * wide;
            double v = q[1] - up;
            d = Math.min(d, q[3] == 1 ? star(u, v, 5, q[2], q[2] * 0.42) : Math.max(Math.hypot(u, v) - q[2], q[2] * 0.82 - Math.hypot(u - q[2] * 0.5, v + 0.2)));
        }
        return Math.max(0, d);
    }

    private static Model witchStar() {
        Shape body = (x, y, z) -> {
            double d = star(x, y, 5, 4.9, 2.15);
            // Rises to the middle in ten flat faces.
            return Math.max(d * 0.75 + Math.abs(z) * 1.05, Math.abs(z) - 1.4) * 0.72;
        };
        return new Model("witch-star", -6, -7, -3, 6, 6, 3)
                .add(body, s -> {
                    s.metal(0xF7BE3C, 0.85).over(0xFFF2B0, 0.4 * smooth(0, 1.2, Math.abs(s.z)));
                    s.glow(0xFFC95A, 0.12);
                })
                .add((x, y, z) -> Math.hypot(Math.hypot(x, y + 5.4) - 0.7, z) - 0.26, Craft::gold)
                .add((x, y, z) -> cut(x, y, -Math.abs(z), 0.95, 1.9, 6), s -> gem(s, 0x5A1C9A, 0xD48CFF, 0, 0, 0))
                .step(0.18).quads(260).sharp(10).crease(25);
    }

    // Santa hat

    private static void whiteFur(Spot s, double hair) {
        s.color(0xEFF3FC).over(0xB4C4E6, 0.7 * smooth(0.55, 0.2, hair)).over(0xFFFFFF, 0.7 * smooth(0.45, 0.7, hair));
        s.shade = 0.6;
    }

    private static Model santaBand() {
        Shape roll = (x, y, z) -> {
            double up = -14 - y;
            double r = squarish(x, z, 6);
            double lump = 0.5 * noise(x * 0.55, y * 0.55, z * 0.55, 61) + 0.28 * noise(x * 1.3, y * 1.3, z * 1.3, 62);
            return (Math.hypot(Math.max(0, Math.abs(r - 10.2) - 0.35), Math.max(0, Math.abs(up - 2.4) - 1.1)) - 1.35 - lump) * 0.8;
        };
        Shape hair = (x, y, z) -> {
            double a = Math.atan2(z, x);
            double s = 0.75 * (noise(x * 0.4, y * 0.4, z * 0.4, 70) * 2 - 1);
            double c = Math.sqrt(1 - s * s);
            return 0.55 * fur(x, y, z, -Math.sin(a) * s, c, Math.cos(a) * s, 1.45, 63) - 0.27;
        };
        return new Model("santa-band", -14, -20, -14, 14, -12, 14).add(roll, hair, s -> whiteFur(s, (hair.at(s.x, s.y, s.z) + 0.27) / 0.55))
                .step(0.33).quads(1700).longest(4).sharp(6.5);
    }

    private static double santaWide(double up, double a) {
        double t = clamp((up - 4) / 32, 0, 1);
        double fold = Math.sin(up * 0.8 + Math.sin(a + 1) * 1.6);
        return (up < 4 ? 10.2 : 1.6 + 8.7 * Math.pow(1 - t, 1.4)) + 0.6 * fold * smooth(11, 15, up) * (1 - t * 0.7);
    }

    private static Model santaCone() {
        double high = 36;
        Shape cone = (x, y, z) -> {
            double up = -y;
            double r = squarish(x, z, up < 4 ? 6 : Math.max(2.05, 6 - (up - 4) * 0.75));
            return Math.max((r - santaWide(up, Math.atan2(z, x))) * 0.82, Math.max(-up, up - high));
        };
        return new Model("santa-cone", -13, -38, -13, 13, 1, 13)
                .add(cone, (x, y, z) -> {
                    double up = -y;
                    double a = Math.atan2(z, x);
                    double deep = 0.14 * Math.sin(up * 1.9 + 2.2 * Math.sin(a * 2) + a) * smooth(11, 14, up);
                    return deep + (snow(a, up) < 0.14 ? 0.2 : 0) + 0.05 * noise(x * 6, y * 6, z * 6, 64);
                }, s -> {
                    double up = -s.y;
                    double a = Math.atan2(s.z, s.x);
                    velvet(s, 0x5E0414, 0xC3142A, 0xF25664);
                    s.dye();
                    if (snow(a, up) < 0.14) {
                        s.dye = false;
                        s.color(up > 6 && up < 11.7 && Math.min(Math.abs(up - 6.2), Math.abs(up - 11.4)) < 0.3 ? 0xF2C04A : 0xF8FAFF);
                    }
                }).step(0.33).quads(2000).longest(2.8).sharp(7);
    }

    /** A row of embroidered snow stars between two golden lines. */
    private static double snow(double a, double up) {
        double lines = Math.min(Math.abs(up - 6.2), Math.abs(up - 11.4));
        double wide = 9.2;
        double u = fold(a, 14) * wide;
        double v = up - 8.8;
        double r = Math.hypot(u, v);
        double b = fold(Math.atan2(u, v), 6);
        double x = r * Math.cos(b);
        double y = Math.abs(r * Math.sin(b));
        double arm = Math.max(y, x - 1.75);
        double twig = 9;
        for (double at : new double[] {0.65, 1.15}) {
            double k = x - at - y * 0.6;
            twig = Math.min(twig, Math.max(Math.abs(k) * 0.85, y - (1.5 - at) * 0.75));
        }
        double dots = Math.hypot(fold(a + Math.PI / 14, 14) * wide, Math.abs(v) - 1.3) - 0.12;
        return Math.min(lines, Math.max(0, Math.min(Math.min(arm, twig), dots)));
    }

    private static Model santaPom() {
        Shape ball = (x, y, z) -> (length(x, y, z) - 3.3 - 0.9 * noise(x * 0.8, y * 0.8, z * 0.8, 65) - 0.35 * noise(x * 2, y * 2, z * 2, 66)) * 0.75;
        Shape hair = (x, y, z) -> {
            double l = Math.max(0.1, length(x, y, z));
            double n = (1 - Math.abs(2 * noise(x / l * 8, y / l * 8, z / l * 8, 67) - 1)) * 0.65 + 0.35 * noise(x / l * 15, y / l * 15, z / l * 15, 68);
            return 0.6 * n - 0.25;
        };
        return new Model("santa-pom", -6, -6, -6, 6, 6, 6).add(ball, hair, s -> whiteFur(s, (hair.at(s.x, s.y, s.z) + 0.25) / 0.6))
                .step(0.3).quads(420).sharp(7);
    }

    private static Model holly() {
        Shape leaves = (x, y, z) -> {
            double a = Math.abs(x);
            double[] p = turn(a - 0.6, y + 0.2, -0.32);
            double t = clamp(p[0] / 7.4, 0, 1);
            double thorn = Math.abs(Math.sin(t * Math.PI * 3.5));
            double wide = 2.9 * Math.pow(Math.sin(Math.PI * Math.pow(t, 0.8)), 0.7) * (0.62 + 0.38 * thorn);
            double plan = Math.max((Math.abs(p[1]) - wide) * 0.7, Math.max(-p[0], p[0] - 7.4));
            return slab(plan, z - 0.1 + 0.16 * Math.abs(p[1]) - 0.3 * thorn * Math.abs(p[1]) / 3 + 0.05 * p[0], 0.32, 0.2);
        };
        double[][] berries = {{0, -1.5, -1}, {1.35, 0.75, -1.05}, {-1.35, 0.75, -1.05}};
        return new Model("holly", -9, -5, -3.5, 9, 5, 2)
                .add(leaves, (x, y, z) -> {
                    double[] p = turn(Math.abs(x) - 0.6, y + 0.2, -0.32);
                    double b = Math.abs(p[1]);
                    double vein = (p[0] - b * 0.9) * 0.95;
                    return 0.22 * smooth(0.2, 0.05, b) + 0.12 * smooth(0.14, 0.03, Math.abs(vein - Math.round(vein)));
                }, s -> {
                    double[] p = turn(Math.abs(s.x) - 0.6, s.y + 0.2, -0.32);
                    double b = Math.abs(p[1]);
                    s.color(0x1F7A3C).over(0x0C3E22, 0.45 * smooth(0.6, 2.4, b)).over(0x8ED67E, 0.8 * smooth(0.24, 0.05, b)).over(0x4FAE58, 0.4 * noise(s.x, s.y, s.z, 69));
                    s.gloss = 0.7;
                    s.wear = 0.5;
                })
                .add((x, y, z) -> {
                    double d = 9;
                    for (double[] b : berries) {
                        d = Math.min(d, length(x - b[0], y - b[1], z - b[2]) - 1.42);
                    }
                    return d;
                }, s -> {
                    s.color(0xD21230).over(0x7A0418, 0.5 * smooth(0, 0.9, s.ny)).gloss(1);
                    for (double[] b : berries) {
                        s.over(0x3A0A0A, smooth(0.32, 0.2, Math.hypot(s.x - b[0] - 0.2, s.y - b[1] - 0.35)) * (s.nz < 0 ? 1 : 0));
                    }
                }).step(0.2).quads(420).sharp(8);
    }
}
