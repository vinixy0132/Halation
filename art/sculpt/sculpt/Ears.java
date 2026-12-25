package sculpt;

import static sculpt.Craft.*;
import static sculpt.Shapes.*;

import java.util.List;
import sculpt.Shapes.Shape;

/** Horns, ears, ice, flowers, headphones and the fox mask. */
final class Ears {
    private Ears() {
    }

    static void all(List<Model> out) {
        out.add(horn("horn-big", 28, 3.4));
        out.add(horn("horn-small", 14, 2.2));
        out.add(foxEar());
        out.add(bell());
        out.add(bunnyEar());
        out.add(bunnyBand());
        out.add(bunnyBow());
        out.add(crystal("shard-big", 9, 2.5, 3));
        out.add(crystal("shard-middle", 6, 1.9, 2));
        out.add(crystal("shard-small", 3, 1.15, 0));
        out.add(twigs());
        out.add(leaf());
        out.add(rose());
        out.add(daisy());
        out.add(blossom());
        out.add(sunflower());
        out.add(bluebells());
        out.add(cup());
        out.add(phoneBand());
        out.add(note());
        out.add(mask());
        out.add(cord());
        out.add(tassel());
        out.add(knot());
    }

    // Horns stand upright here; the game bends them.

    private static Model horn(String name, double high, double wide) {
        double from = high * 0.17;
        Shape body = (x, y, z) -> {
            double up = -y;
            double t = clamp(up / high, 0, 1);
            double a = Math.atan2(z, x);
            double r = squarish(x, z, 2.5);
            double pitch = Math.max(1.5, 3.2 * (1 - t));
            double turn = up / pitch + a / Math.TAU;
            double ridge = Math.pow(Math.abs(Math.sin(turn * Math.PI)), 0.6);
            double limit = 0.25 + wide * Math.pow(1 - t, 0.75) + 0.42 * (ridge - 0.5) * smooth(0.95, 0.7, t) * wide / 3.4;
            return Math.max((r - limit) * 0.75, Math.max(-up - 0.8, up - high + 0.2));
        };
        Shape collar = (x, y, z) -> {
            double up = -y - from - 1.2;
            double r = squarish(x, z, 2.5) - (wide * 0.92 + 0.3);
            double ring = box2(r, up, 0.35, 1.15) - 0.12;
            double rims = Math.hypot(r - 0.15, Math.abs(up) - 1.25) - 0.42;
            return join(ring, rims, 0.2);
        };
        Shape cracks = (x, y, z) -> {
            double[] c = cells(x * 0.62, y * 0.4, z * 0.62, 71);
            return c[1] - c[0] + 0.1 * noise(x * 2, y * 2, z * 2, 72) - 0.05;
        };
        return new Model(name, -6, -high - 1, -6, 6, 2, 6)
                .add(body, (x, y, z) -> {
                    double k = cracks.at(x, y, z);
                    double grain = 0.07 * noise(x * 3, y * 0.6, z * 3, 73);
                    return grain - 0.34 * smooth(0.13, 0.02, k) * smooth(high * 0.93, high * 0.8, -y);
                }, s -> {
                    double t = clamp(-s.y / high, 0, 1);
                    double up = -s.y;
                    double pitch = Math.max(1.5, 3.2 * (1 - t));
                    double ridge = Math.abs(Math.sin((up / pitch + Math.atan2(s.z, s.x) / Math.TAU) * Math.PI));
                    s.color(0x38262F).over(0x8E6A74, smooth(0.35, 1, t) * 0.8).over(0x140A10, 0.6 * smooth(0.45, 0.1, ridge));
                    s.over(0xC7A7A4, 0.25 * smooth(0.55, 0.9, noise(s.x * 4, s.y * 0.7, s.z * 4, 74)) * ridge);
                    s.dye().gloss(0.3);
                    s.wear = 0.35;
                    double k = smooth(0.14, 0.04, cracks.at(s.x, s.y, s.z)) * smooth(high * 0.93, high * 0.8, up);
                    if (k > 0) {
                        double hot = smooth(0.08, 0.01, cracks.at(s.x, s.y, s.z));
                        s.over(0xFF5A14, k);
                        s.glow(hot > 0.5 ? 0xFFD060 : 0xFF6A1E, k);
                        s.dye = s.dye && k < 0.4;
                    }
                })
                .add(collar, (x, y, z) -> {
                    double up = -y - from - 1.2;
                    double a = Math.atan2(z, x);
                    return Math.abs(up) > 0.85 ? rope(up * 2, a * 18, 0.16) : 0.2 * smooth(0.22, 0.08, vine(a / Math.TAU * 16, up * 1.1)) - 0.08;
                }, s -> {
                    gold(s);
                    double up = -s.y - from - 1.2;
                    if (Math.abs(up) < 0.8) {
                        s.over(0x5A2A08, 0.6 * smooth(0.08, 0.22, vine(Math.atan2(s.z, s.x) / Math.TAU * 16, up * 1.1)));
                    }
                })
                .step(high > 20 ? 0.25 : 0.2).quads(high > 20 ? 900 : 480).longest(2.2).sharp(7).glows();
    }

    // Ears look to the front, -z.

    private static Model foxEar() {
        double high = 16;
        Shape form = (x, y, z) -> {
            double up = -y;
            double t = clamp(up / high, 0, 1);
            double wide = 5.7 * (1 - Math.pow(t, 1.45)) * (0.9 + 0.1 * smooth(0, 0.2, t)) + 0.35;
            double deep = 2.9 * (1 - t * 0.82);
            double q = Math.hypot(Math.abs(x) / wide, (z - 0.3) / deep);
            double out = Math.max((q - 1) * Math.min(wide, deep) * 0.8, Math.max(-up - 1.2, up - high));
            // Hollowed out from the front.
            double iw = wide - 1.35;
            double in = iw < 0.3 ? 9 : (Math.hypot(x / iw, (z + deep * 0.95) / (deep * 1.15)) - 1) * Math.min(iw, deep) * 0.8;
            return both(out, -Math.max(in, Math.max(1 - up, up - high * 0.8)), 0.5);
        };
        double[][][] tufts = new double[16][][];
        for (int i = 0; i < tufts.length; i++) {
            double side = i % 2 == 0 ? 1 : -1;
            double k = i / 2 / 7.0;
            double up = 1 + 6.8 * k;
            double wide = 5.7 * (1 - Math.pow(up / high, 1.45)) - 1.1;
            double l = 4.4 - 1.6 * k + random(i, 0, 0, 75);
            tufts[i] = curve(new double[][] {{side * wide, -up + 0.8, -0.9 + 0.3 * k, 0.6}, {side * (wide - 0.3 * l), -up - 0.5 * l, -1.5, 0.42},
                {side * Math.max(0.1, wide - 0.85 * l), -up - 0.95 * l, -1.2 + 0.5 * random(i, 1, 0, 75), 0.06}}, 8);
        }
        Shape hair = (x, y, z) -> {
            double d = 1e9;
            for (double[][] t : tufts) {
                d = Math.min(d, along(x, y, z, t)[0]);
            }
            return d;
        };
        Shape coat = (x, y, z) -> 0.3 * fur(x, y, z, 0.12 * Math.signum(x), -0.98, 0, 2.6, 76) - 0.15;
        return new Model("fox-ear", -8, -18, -5, 8, 2.5, 5)
                .add(form, coat, s -> {
                    double up = -s.y;
                    double t = up / high;
                    double wide = 5.7 * (1 - Math.pow(clamp(t, 0, 1), 1.45)) + 0.35;
                    double h = (coat.at(s.x, s.y, s.z) + 0.15) / 0.3;
                    coat(s, h, 0x9A3E0C, 0xE8812C, 0xFFC070);
                    s.dye();
                    boolean inside = s.nz < -0.1 && Math.abs(s.x) < wide - 1 && up > 1 && up < high * 0.8 && s.z > -2.9 * (1 - t * 0.82) * 0.75;
                    if (inside) {
                        s.dye = false;
                        s.color(0xD98A90).over(0x8E4454, 0.65 * smooth(2.6, 0, Math.abs(s.x)) + 0.1).over(0xF2BDB8, 0.3 * h).light(1);
                        s.shade = 0.9;
                    }
                    double tip = smooth(0.62, 0.74, t + 0.09 * (h - 0.5) + 0.05 * Math.sin(s.x * 3));
                    if (tip > 0) {
                        s.over(h > 0.7 ? 0x6A4A56 : 0x2C1A24, tip);
                        s.dye = s.dye && tip < 0.5;
                    }
                })
                .add(hair, (x, y, z) -> 0.25 * fur(x, y, z, 0.5 * Math.signum(x), -0.86, 0, 3.2, 77) - 0.12, s -> {
                    double h = fur(s.x, s.y, s.z, 0.5 * Math.signum(s.x), -0.86, 0, 3.2, 77);
                    coat(s, h, 0xC9A184, 0xF6E6CC, 0xFFFBF0);
                })
                .step(0.25).quads(1500).longest(2.6).sharp(7);
    }

    private static Model bell() {
        Shape ball = (x, y, z) -> {
            double d = length(x, y, z) - 2.7;
            double slot = Math.max(box2(x, z, 0.24, 2) , 0.7 - y);
            double holes = Math.hypot(Math.abs(z) - 1.75, x) - 0.42;
            return Math.max(d, -Math.min(slot, Math.max(holes, 0.3 - y)));
        };
        return new Model("bell", -3.6, -5, -3.6, 3.6, 3.6, 3.6)
                .add(ball, (x, y, z) -> 0.12 * smooth(0.2, 0.08, Math.abs(Math.abs(y + 0.2) - 0.35)), s -> {
                    gold(s);
                    if (length(s.x, s.y, s.z) < 2.5) {
                        s.color(0x2A1206);
                        s.metal = 0;
                        s.gloss = 0;
                    }
                })
                .add((x, y, z) -> Math.hypot(Math.hypot(x, y + 3.2) - 0.75, z) - 0.28, Craft::gold)
                .step(0.17).quads(420).sharp(9);
    }

    private static Model bunnyEar() {
        double high = 21;
        Shape form = (x, y, z) -> {
            double up = -y;
            double t = clamp(up / high, 0, 1);
            double wide = 1.9 + 2.3 * Math.pow(Math.sin(Math.PI * Math.pow(t, 0.85)), 0.8) + 1.6 * smooth(2.5, 0, up);
            wide *= Math.sqrt(1 - Math.pow(Math.max(0, (t - 0.86) / 0.145), 2) * 0.98);
            double deep = Math.min(wide, 1.75 + 0.9 * smooth(2.5, 0, up));
            double out = Math.max((Math.hypot(x / wide, z / deep) - 1) * deep * 0.85, Math.max(-up - 1, up - high));
            double iw = wide - 1.05;
            double in = iw < 0.3 ? 9 : (Math.hypot(x / iw, (z + 1.9) / 1.75) - 1) * Math.min(iw, 1.7) * 0.8;
            return both(out, -Math.max(in, Math.max(1.6 - up, up - high * 0.9)), 0.4);
        };
        Shape coat = (x, y, z) -> 0.24 * fur(x, y, z, 0, -1, 0, 2.9, 81) - 0.12;
        return new Model("bunny-ear", -6, -22, -4, 6, 2, 4)
                .add(form, coat, s -> {
                    double up = -s.y;
                    double t = up / high;
                    double h = (coat.at(s.x, s.y, s.z) + 0.12) / 0.24;
                    coat(s, h, 0xD0C0C2, 0xF4ECE8, 0xFFFFFF);
                    s.dye();
                    s.over(0x9A8890, 0.55 * smooth(0.8, 0.95, t + 0.06 * h));
                    double wide = 1.9 + 2.3 * Math.pow(Math.sin(Math.PI * Math.pow(clamp(t, 0, 1), 0.85)), 0.8);
                    double depth = s.z + 1.5;
                    if (s.nz < -0.2 && Math.abs(s.x) < wide - 0.75 && depth > 0.12 && up > 1.6 && t < 0.9) {
                        s.dye = false;
                        double[] c = cells(s.x * 0.8, s.y * 0.35, 0, 82);
                        s.color(0xF2A9B8).over(0xC65F7E, 0.55 * smooth(1.8, 0, Math.abs(s.x))).over(0xD4688A, 0.35 * smooth(0.08, 0.02, c[1] - c[0]))
                                .over(0xFFD9DE, 0.25 * h);
                        s.shade = 0.9;
                    }
                }).step(0.25).quads(1000).longest(2.2).sharp(7);
    }

    private static Model bunnyBand() {
        Shape arc = (x, y, z) -> Math.max(box2(squarish(x, y + 8, 6) - 9.75, z, 0.25, 0.95) - 0.25, y + 9);
        return new Model("bunny-band", -12, -20, -2, 12, -8, 2)
                .add(arc, (x, y, z) -> 0.06 * Math.sin(z * 7) + 0.1 * smooth(0.18, 0.08, Math.abs(Math.abs(z) - 0.85)), s -> {
                    s.color(0x4C6EDC).over(0xF2C45A, Math.abs(Math.abs(s.z) - 0.85) < 0.16 ? 0.85 : 0).gloss(0.4);
                    double a = Math.atan2(s.y + 8, s.x) * 9;
                    if (Math.hypot(a - Math.round(a / 1.6) * 1.6, s.z) < 0.27) {
                        s.color(0xF7F4FF);
                    }
                }).step(0.25).quads(380).longest(4).sharp(7);
    }

    private static final double[][] LOOP = curve(new double[][] {{0.6, -0.6}, {2.6, -2.5}, {5.2, -3.4}, {6.6, -2.4}, {6.4, -0.4}, {6.7, 1.6}, {5.4, 3},
        {2.8, 2.1}, {0.6, 0.6}}, 48);
    private static final double[][] STRIP = curve(new double[][] {{0.2, 0.4}, {2.2, 2.2}, {3.4, 5.4}, {5.6, 5.8}, {4.4, 2.4}, {1.8, -0.2}}, 30);

    private static Model bunnyBow() {
        Shape loops = (x, y, z) -> {
            double a = Math.abs(x);
            double plan = outline(a, y, LOOP);
            double puff = 0.35 + 1.05 * smooth(0, 2, -plan) * smooth(0.6, 3.4, a);
            return slab(plan, z - 0.1 - 0.3 * Math.sin(a * 0.6), puff, 0.3) * 0.85;
        };
        Shape ends = (x, y, z) -> slab(outline(Math.abs(x), y - 0.4, STRIP), z - 0.7 - 0.25 * Math.sin(Math.abs(x) * 1.6), 0.3, 0.2);
        Shape middle = (x, y, z) -> egg(x, y, z + 0.35, 1.35, 1.75, 1.35);
        Shape creases = (x, y, z) -> {
            double a = Math.abs(x);
            return 0.2 * Math.sin(Math.atan2(y, a + 0.2) * 9) * smooth(5.4, 1.6, a);
        };
        Model.Paint satin = s -> {
            double a = Math.abs(s.x);
            s.color(0x4C6EDC).over(0x24358E, 0.55 * smooth(3, 1.2, a)).over(0xA9C0FF, 0.4 * smooth(0.2, 0.9, -s.ny));
            double rim = Math.max(outline(a, s.y, LOOP), -9);
            if (a > 1.4 && rim > -0.62 && rim < 0.3) {
                s.color(0xF2C45A);
            } else {
                double[] p = turn(s.x, s.y, 0.6);
                double u = p[0] / 1.5 - Math.floor(p[0] / 1.5) - 0.5;
                double v = p[1] / 1.5 - Math.floor(p[1] / 1.5) - 0.5;
                if (a > 1.8 && Math.hypot(u, v) < 0.2) {
                    s.color(0xF7F4FF);
                }
            }
            s.gloss(0.45);
        };
        return new Model("bunny-bow", -8, -5, -3, 8, 8, 3)
                .add(loops, creases, satin).add(ends, satin)
                .add(middle, (x, y, z) -> 0.16 * Math.sin(x * 4.5 + 0.4 * y), s -> s.color(0x3E5CCB).over(0xA9C0FF, 0.35 * smooth(0, 0.9, -s.ny)).gloss(0.5))
                .step(0.24).quads(620).sharp(7.5);
    }

    // Ice

    private static double prism(double x, double y, double z, double h, double wide, double turn) {
        double up = -y / h;
        double a = Math.atan2(z, x) + turn;
        double p = Math.hypot(x, z);
        double d = -9;
        for (int i = 0; i < 6; i++) {
            double c = p * Math.cos(a - i * Math.PI / 3);
            // No crystal grows evenly: each side and each face of the point has its own size.
            double side = wide * (0.86 + 0.18 * random(i, (int) (h * 10), 0, 91));
            double top = 0.25 + 0.16 * random(i, (int) (h * 10), 1, 91);
            double low = 0.35 + 0.2 * random(i, (int) (h * 10), 2, 91);
            d = Math.max(d, Math.max(c - side, Math.max((c / side + (up - top) / (1 - top) - 1) * side * 0.93, (c / side + (-up - low) / (1 - low) - 1) * side * 0.9)));
        }
        return d;
    }

    private static Model crystal(String name, double h, double wide, int more) {
        Shape main = (x, y, z) -> {
            double d = prism(x, y, z, h, wide, 0.3);
            for (int i = 0; i < more; i++) {
                double a = 0.7 + i * Math.TAU / more;
                double k = 0.42 + 0.13 * i;
                double[] p = turn(x * Math.cos(a) + z * Math.sin(a), y - h * 0.42, 0.42);
                d = Math.min(d, prism(p[0] - wide * 0.72, p[1] + h * k * 0.5, z * Math.cos(a) - x * Math.sin(a), h * k, wide * 0.48, 0.3 + i));
            }
            return d;
        };
        return new Model(name, -wide * 2.6, -h - 0.5, -wide * 2.6, wide * 2.6, h + 0.5, wide * 2.6)
                .add(main, s -> {
                    double t = clamp(-s.y / h * 0.5 + 0.5, 0, 1);
                    double face = random((int) Math.round(s.nx * 6), (int) Math.round(s.ny * 6), (int) Math.round(s.nz * 6), 92);
                    s.color(0x1E6FC4).over(0x58C4F4, smooth(0.1, 0.7, t)).over(0xD8F8FF, 0.8 * smooth(0.6, 1, t)).over(face > 0.5 ? 0xE8FCFF : 0x155AA8, 0.32 * Math.abs(face - 0.5) * 2);
                    // Fine cracks and veils deep in the ice.
                    double veil = cloud(s.x * 0.9 + 3 * noise(s.x, s.y, s.z, 93), s.y * 0.5, s.z * 0.9, 94);
                    double[] c = cells(s.x * 0.8, s.y * 0.35, s.z * 0.8, 95);
                    s.over(0xF4FEFF, 0.5 * smooth(0.55, 0.75, veil)).over(0xFFFFFF, 0.55 * smooth(0.05, 0.01, c[1] - c[0]));
                    s.dye().gloss(0.9);
                    s.wear = 1;
                    s.shade = 0.6;
                    s.glow(0x7FD8FF, 0.16 + 0.25 * smooth(0.5, 0.8, veil));
                }).step(h > 5 ? 0.2 : 0.14).quads(h > 8 ? 260 : h > 5 ? 160 : 50).sharp(h > 5 ? 8 : 9).crease(16).glows();
    }

    // Flowers look to the front, -z, around the middle (0, 0).

    private static Model twigs() {
        Shape wood = (x, y, z) -> {
            double r = squarish(x, z, 5);
            double a = Math.atan2(z, x);
            double d = 1e9;
            for (int i = 0; i < 3; i++) {
                double turn = a * 7 + i * Math.TAU / 3;
                d = Math.min(d, Math.hypot(r - 10.6 - 0.95 * Math.cos(turn), y + 15.6 - Math.sin(turn)) - 0.72 - 0.12 * Math.sin(a * 23 + i));
            }
            return d * 0.8;
        };
        Shape buds = (x, y, z) -> {
            double a = Math.atan2(z, x);
            double b = fold(a, 34);
            int n = Math.floorMod((int) Math.round(a / Math.TAU * 34), 34);
            double r = squarish(x, z, 5);
            double up = random(n, 0, 0, 96) * 2.4 - 0.6;
            return length(b * 11, y + 16.4 + up, r - 12) - 0.42 - 0.25 * random(n, 1, 0, 96);
        };
        return new Model("twigs", -15, -20, -15, 15, -12, 15)
                .add(wood, (x, y, z) -> 0.16 * fur(x, y, z, -z / 11, 0.2, x / 11, 2.2, 97), s -> {
                    double h = fur(s.x, s.y, s.z, -s.z / 11, 0.2, s.x / 11, 2.2, 97);
                    s.color(0x8A5E3A).over(0x3E2412, 0.7 * smooth(0.55, 0.3, h)).over(0xC79A66, 0.5 * smooth(0.62, 0.85, h));
                })
                .add(buds, s -> s.color(0x7DBB4E).over(0xF6B8CC, 0.8 * smooth(0.5, 0.6, noise(s.x * 0.8, s.z * 0.8, 0, 98))).over(0xFFFFFF, 0.25 * smooth(0, 1, -s.ny)))
                .step(0.33).quads(1150).longest(5).sharp(5.5);
    }

    private static Model leaf() {
        Shape blade = (x, y, z) -> {
            double t = clamp(-y / 8.4, 0, 1);
            double saw = 0.16 * Math.abs(Math.sin(t * 26));
            double wide = 2.6 * Math.pow(Math.sin(Math.PI * Math.pow(t * 0.97 + 0.03, 0.78)), 0.85) - saw;
            return slab(Math.max((Math.abs(x) - wide) * 0.85, Math.max(y, -y - 8.4)), z - 0.35 + 0.22 * Math.abs(x) - 0.9 * t * t, 0.24, 0.15);
        };
        return new Model("leaf", -4, -9.5, -2, 4, 1, 3)
                .add(blade, (x, y, z) -> {
                    double k = (y + Math.abs(x) * 0.8) / 1.05;
                    return 0.2 * smooth(0.22, 0.06, Math.abs(x)) + 0.12 * smooth(0.16, 0.04, Math.abs(k - Math.round(k)));
                }, s -> {
                    double k = (s.y + Math.abs(s.x) * 0.8) / 1.05;
                    double vein = Math.max(smooth(0.2, 0.05, Math.abs(s.x)), 0.7 * smooth(0.14, 0.04, Math.abs(k - Math.round(k))));
                    s.color(0x3F9A3C).over(0x1C5E2A, 0.5 * smooth(0.5, 0, -s.y / 8)).over(0x9ADB6A, 0.35 * smooth(0.5, 1, -s.y / 8.4) + 0.2 * noise(s.x, s.y, 0, 99))
                            .over(0xC6F09A, 0.75 * vein).gloss(0.3);
                }).step(0.18).quads(70).sharp(7);
    }

    private static Model rose() {
        int[] count = {3, 3, 4, 5, 6};
        Shape petals = (x, y, z) -> {
            double p = Math.hypot(x, y);
            double a = Math.atan2(y, x);
            double h = -z;
            double d = length(x, y, z + 1.4) - 0.8;
            for (int k = 0; k < 5; k++) {
                double top = 3.5 - 0.48 * k;
                double b = fold(a + k * 0.9, count[k]);
                double part = Math.PI / count[k];
                double q = b / part;
                double t = clamp((h + 0.4) / (top + 0.4), 0, 1);
                double r = (0.55 + 0.82 * k) * (0.5 + 0.5 * Math.pow(t, 0.8)) * (1 + 0.16 * q) + 0.42 * smooth(0.75, 1, t) * k / 3;
                double edge = top - 0.55 * Math.pow(Math.abs(q), 3) - h + 0.12 * Math.sin(a * 9 + k);
                d = Math.min(d, Math.max(Math.hypot(Math.max(0, Math.abs(p - r) - 0.12), Math.max(0, -edge)) - 0.2, -h - 0.5) * 0.8);
            }
            return d;
        };
        return new Model("rose", -5.5, -5.5, -4.6, 5.5, 5.5, 1)
                .add(petals, s -> {
                    double p = Math.hypot(s.x, s.y);
                    s.color(0xD42A4C).over(0x5E0420, 0.85 * smooth(1.9, 0, -s.z)).over(0xFF8FA2, 0.55 * smooth(0.3, 1, -s.nz) * smooth(1.2, 3.4, -s.z + p * 0.2))
                            .over(0x7A0A2A, 0.4 * smooth(1.6, 0.3, p));
                    s.dye().gloss(0.12);
                    s.wear = 0.5;
                }).step(0.18).quads(800).sharp(7);
    }

    private static Model daisy() {
        Shape petals = (x, y, z) -> {
            double d = 1e9;
            double r = Math.hypot(x, y);
            for (int k = 0; k < 2; k++) {
                double b = fold(Math.atan2(y, x) + k * Math.PI / 12, 12);
                d = Math.min(d, petal(r * Math.cos(b), r * Math.sin(b), z + 0.6 - k * 0.45, 0.9, 4.7 - k * 0.3, 0.72, -0.5 + k * 0.7, 0.2));
            }
            return d;
        };
        return new Model("daisy", -5.5, -5.5, -2.6, 5.5, 5.5, 1)
                .add(petals, (x, y, z) -> 0.07 * Math.sin(Math.atan2(y, x) * 72), s -> {
                    double r = Math.hypot(s.x, s.y);
                    s.shade = 0.7;
                    s.color(0xFFFFFF).over(0xC9BEE6, 0.5 * smooth(2.4, 1, r)).over(0xEDE8FA, 0.4 * (0.5 + 0.5 * Math.sin(Math.atan2(s.y, s.x) * 72)));
                })
                .add((x, y, z) -> egg(x, y, z + 0.75, 1.5, 1.5, 0.95), (x, y, z) -> 0.24 * dots(x, y, 0.2), s -> {
                    double k = dots(s.x, s.y, 0.2);
                    s.color(0xF5B21A).over(0xA85A08, 0.7 * smooth(0.5, 0.1, k)).over(0xFFE680, 0.6 * smooth(0.6, 1, k));
                }).step(0.18).quads(200).sharp(6.5);
    }

    /** Small knobs in the spirals of a flower's heart. */
    private static double dots(double x, double y, double gap) {
        double best = 9;
        for (int i = 0; i < 70; i++) {
            double r = gap * Math.sqrt(i + 0.4);
            double a = i * 2.39996;
            best = Math.min(best, Math.hypot(x - Math.cos(a) * r, y - Math.sin(a) * r));
        }
        return smooth(gap * 0.92, gap * 0.25, best);
    }

    private static Model blossom() {
        Shape petals = (x, y, z) -> {
            double r = Math.hypot(x, y);
            double b = fold(Math.atan2(y, x) + Math.PI / 2, 5);
            double u = r * Math.cos(b);
            double v = Math.abs(r * Math.sin(b));
            double t = clamp((u - 0.4) / 4.1, 0, 1);
            double half = 2.15 * Math.pow(Math.sin(Math.PI * Math.pow(t * 0.9 + 0.04, 0.95)), 0.7);
            double plan = Math.max((v - half) * 0.85, Math.max(0.4 - u, (u - 4.6 + Math.max(0, 0.75 - v * 1.6)) * 0.8));
            return slab(plan, z + 0.55 + 0.75 * t * t - 0.13 * v * v + 0.18 * b, 0.22, 0.16);
        };
        Shape threads = (x, y, z) -> {
            double d = length(x, y, z + 0.9) - 0.62;
            for (int i = 0; i < 9; i++) {
                double a = i * Math.TAU / 9 + 0.2;
                double r = i % 2 == 0 ? 1.75 : 1.25;
                double[] tip = {Math.cos(a) * r, Math.sin(a) * r, -2};
                d = Math.min(d, Math.min(rod(x, y, z, new double[] {0, 0, -0.8}, tip, 0.12, 0.1), length(x - tip[0], y - tip[1], z - tip[2]) - 0.27));
            }
            return d;
        };
        return new Model("blossom", -5.5, -5.5, -2.8, 5.5, 5.5, 1)
                .add(petals, (x, y, z) -> 0.06 * Math.sin(Math.atan2(y, x) * 70), s -> {
                    double r = Math.hypot(s.x, s.y);
                    s.color(0xFBC6DA).over(0xD6457E, 0.85 * smooth(2.4, 0.6, r)).over(0xFFF0F6, 0.6 * smooth(2.8, 4.6, r))
                            .over(0xE98AB0, 0.25 * smooth(0.6, 1, Math.sin(Math.atan2(s.y, s.x) * 35)));
                })
                .add(threads, s -> s.color(0xF7E08A).over(0xD9892A, 0.8 * smooth(1.55, 1.8, -s.z)))
                .step(0.17).quads(220).sharp(6.5);
    }

    private static Model sunflower() {
        Shape petals = (x, y, z) -> {
            double d = 1e9;
            double r = Math.hypot(x, y);
            for (int k = 0; k < 2; k++) {
                double b = fold(Math.atan2(y, x) + k * Math.PI / 13, 13);
                d = Math.min(d, petal(r * Math.cos(b), r * Math.sin(b), z + 0.7 - k * 0.5, 1.5, 4.9 - k * 0.2, 0.72, -0.6 + k * 1.1, 0.2));
            }
            return d;
        };
        return new Model("sunflower", -5.5, -5.5, -2.6, 5.5, 5.5, 1.4)
                .add(petals, (x, y, z) -> 0.07 * Math.sin(Math.atan2(y, x) * 78), s -> {
                    double r = Math.hypot(s.x, s.y);
                    s.color(0xFFC21E).over(0xC9540A, 0.85 * smooth(3.2, 1.7, r)).over(0xFFEE8C, 0.6 * smooth(3.4, 4.9, r));
                })
                .add((x, y, z) -> egg(x, y, z + 0.6, 2.1, 2.1, 0.95), (x, y, z) -> 0.24 * dots(x, y, 0.25), s -> {
                    double k = dots(s.x, s.y, 0.25);
                    double r = Math.hypot(s.x, s.y);
                    s.color(0x6A3414).over(0x1E0C06, 0.8 * smooth(0.5, 0.1, k)).over(0xE09A34, 0.8 * smooth(0.6, 1, k) * smooth(0.9, 1.7, r)).over(0x7A8A2A, 0.5 * smooth(0.8, 0.2, r) * k);
                }).step(0.18).quads(220).sharp(6.5);
    }

    private static Model bluebells() {
        double[][] at = {{-2.4, -2.2, -0.4, 0.2}, {2, -1.7, 0, 0.9}, {-0.9, 1.6, -0.6, 1.5}, {2.7, 2.2, 0.1, 0.5}, {-3, 2.1, 0.3, 2}};
        Shape petals = (x, y, z) -> {
            double d = 1e9;
            for (double[] f : at) {
                double px = x - f[0];
                double py = y - f[1];
                double r = Math.hypot(px, py);
                double b = fold(Math.atan2(py, px) + f[3], 5);
                double u = r * Math.cos(b);
                double v = r * Math.sin(b);
                d = Math.min(d, slab(Math.hypot(u - 1.05, v) - 0.72, z + 0.6 - f[2] + 0.2 * r - 0.25, 0.2, 0.14));
            }
            return d;
        };
        Shape hearts = (x, y, z) -> {
            double d = 1e9;
            for (double[] f : at) {
                d = Math.min(d, Math.hypot(Math.hypot(x - f[0], y - f[1]) - 0.3, z + 0.78 - f[2]) - 0.2);
            }
            return d;
        };
        Shape stems = (x, y, z) -> {
            double d = 1e9;
            for (double[] f : at) {
                d = Math.min(d, rod(x, y, z, new double[] {f[0], f[1], f[2] - 0.4}, new double[] {f[0] * 0.2, f[1] * 0.2, 1}, 0.2, 0.25));
            }
            return d;
        };
        return new Model("bluebells", -5.5, -5.5, -2.6, 5.5, 5.5, 1.6)
                .add(petals, s -> {
                    double near = 9;
                    for (double[] f : at) {
                        near = Math.min(near, Math.hypot(s.x - f[0], s.y - f[1]));
                    }
                    s.color(0x5E8CF6).over(0xFFFFFF, 0.8 * smooth(0.8, 0.4, near)).over(0xB7CCFF, 0.5 * smooth(1.2, 1.8, near));
                })
                .add(hearts, s -> s.color(0xF8D23A)).add(stems, s -> s.color(0x4F9A45))
                .step(0.17).quads(220).sharp(6.5);
    }

    // Headphones. The cup is the left one and looks to +x.

    private static Model cup() {
        double my = -7.5;
        Shape cushion = (x, y, z) -> {
            double r = Math.hypot(y - my, z);
            return Math.max(Math.hypot(r - 4.3, (x - 10) * 0.95) - 1.55, 8.8 - x);
        };
        Shape plate = (x, y, z) -> Math.max(Math.hypot(y - my, z) - 3.4, Math.abs(x - 10.2) - 0.3);
        Shape shell = (x, y, z) -> {
            double r = Math.hypot(y - my, z);
            double d = box2(r - 2.75, x - 12.1, 3, 0.55) - 1;
            return both(d, -Math.max(r - 4.8, 12.9 - x), 0.25);
        };
        Shape rim = (x, y, z) -> Math.hypot(Math.hypot(y - my, z) - 5.2, x - 13.2) - 0.52;
        Shape seam = (x, y, z) -> Math.hypot(Math.hypot(y - my, z) - 6.1, x - 11.1) - 0.4;
        Shape glass = (x, y, z) -> Math.max(Math.hypot(y - my, z) - 4.85, Math.abs(x - 12.95) - 0.25);
        return new Model("phones-cup", 8, -16, -8, 16, 1, 8)
                .add(cushion, (x, y, z) -> {
                    double a = Math.atan2(y - my, z);
                    double crease = 0.12 * Math.abs(Math.sin(a * 14 + 2 * Math.sin(a * 5))) * smooth(9.4, 8.9, x);
                    return 0.05 * noise(x * 5, y * 5, z * 5, 101) - crease;
                }, s -> s.color(0x2A2C3A).over(0x585D78, 0.35 * noise(s.x * 5, s.y * 5, s.z * 5, 101)).gloss(0.25))
                .add(plate, s -> {
                    double u = s.y * 2.4 - Math.floor(s.y * 2.4) - 0.5;
                    double v = s.z * 2.4 - Math.floor(s.z * 2.4) - 0.5;
                    s.color(0x3A3D50).over(0x07070C, smooth(0.36, 0.26, Math.hypot(u, v)));
                })
                .add(shell, (x, y, z) -> {
                    double a = Math.atan2(y - my, z);
                    double groove = Math.abs(x - 12.2) < 0.12 ? -0.16 : 0;
                    double vents = Math.abs(Math.sin(a * 2)) > 0.86 && Math.abs(x - 12.8) < 0.32 && Math.sin(a * 40) > 0.2 ? -0.22 : 0;
                    return groove + vents;
                }, s -> {
                    s.color(0x7A58FF).over(0xC0AEFF, 0.3 * smooth(0.2, 1, -s.ny)).over(0x2C1A7A, 0.4 * smooth(0.2, 1, s.ny));
                    s.dye();
                    s.metal = 0.25;
                    s.gloss(0.8);
                    s.wear = 0.5;
                })
                .add(rim, s -> silver(s, 0xD4DAEC)).add(seam, s -> silver(s, 0x9AA2BC))
                .add(glass, s -> {
                    s.color(0x0B0C16).over(0x28305A, 0.5 * smooth(-4, 4, my - s.y)).gloss(0.3);
                    double r = Math.hypot(s.y - my, s.z);
                    s.over(0x3A4270, 0.5 * smooth(0.12, 0.04, Math.abs(r - 4.35)));
                })
                .step(0.25).quads(1100).sharp(7).crease(42);
    }

    private static double arch(double x, double y) {
        return squarish(x, (y + 8) * 1.08, 4.6);
    }

    private static Model phoneBand() {
        Shape top = (x, y, z) -> Math.max(box2(arch(x, y) - 12.45, z, 0.4, 1.55) - 0.45, y + 13);
        Shape pad = (x, y, z) -> {
            double puff = 0.25 * Math.abs(Math.cos(x * 0.8));
            return Math.max(box2(arch(x, y) - 11.1, z, 0.35, 1.9) - 0.4 - puff, Math.max(y + 14.5, Math.abs(x) - 9.6)) * 0.9;
        };
        Shape slide = (x, y, z) -> box(Math.abs(x) - 12.3, y + 13, z, 0.5, 2.9, 1.1, 0.3);
        Shape fork = (x, y, z) -> {
            double a = Math.abs(x);
            double r = Math.hypot(y + 7.5, z);
            return Math.max(box2(r - 7.4, a - 12.3, 0.25, 0.55) - 0.2, y + 7);
        };
        return new Model("phones-band", -15, -23, -9, 15, -6, 9)
                .add(top, (x, y, z) -> Math.abs(z) < 0.75 && Math.abs(x) < 9.4 && arch(x, y) > 12.6 ? -0.22 : 0, s -> {
                    boolean slot = Math.abs(s.z) < 0.75 && Math.abs(s.x) < 9.4 && arch(s.x, s.y) > 12.6;
                    s.color(0x7A58FF).over(0xC0AEFF, 0.35 * smooth(0.2, 1, -s.ny));
                    s.dye();
                    s.metal = 0.25;
                    s.gloss(0.8);
                    s.wear = 0.5;
                    if (slot) {
                        s.color(0x0E0F1A);
                        s.dye = false;
                        s.metal = 0;
                    }
                })
                .add(pad, (x, y, z) -> {
                    double seam = Math.abs(Math.cos(x * 0.8));
                    double stitch = Math.abs(Math.abs(z) - 1.75) < 0.14 && Math.sin(x * 9) > -0.2 ? 0.12 : 0;
                    return 0.05 * noise(x * 5, y * 5, z * 5, 102) - 0.2 * smooth(0.16, 0.03, seam) + stitch;
                }, s -> {
                    s.color(0x2A2C3A).over(0x585D78, 0.35 * noise(s.x * 5, s.y * 5, s.z * 5, 102)).gloss(0.2);
                    if (Math.abs(Math.abs(s.z) - 1.75) < 0.14 && Math.sin(s.x * 9) > -0.2) {
                        s.color(0xB9A8FF);
                    }
                })
                .add(slide, (x, y, z) -> Math.abs(z) < 0.7 && Math.sin(y * 6) > 0.5 && y > -14.8 ? -0.12 : 0, s -> silver(s, 0xC2CAE0))
                .add(fork, s -> silver(s, 0xAAB2CC))
                .step(0.28).quads(1300).sharp(6.5).crease(42);
    }

    private static Model note() {
        double[][] flag = curve(new double[][] {{0.75, -3.8, 0, 0.42}, {1.9, -2.6, 0, 0.62}, {2.9, -1.2, 0, 0.5}, {2.3, 0.8, 0, 0.14}}, 14);
        return new Model("note", -4, -5, -2, 4.5, 5, 2)
                .add((x, y, z) -> {
                    double[] p = turn(x + 0.9, y - 2.6, -0.35);
                    double head = egg(p[0], p[1], z, 1.75, 1.25, 0.95);
                    double stem = rod(x, y, z, new double[] {0.65, 2.4, 0}, new double[] {0.65, -3.9, 0}, 0.33, 0.33);
                    return join(Math.min(head, stem), along(x, y, z * 0.8, flag)[0], 0.3);
                }, s -> s.color(0xFF4FC0).over(0xFFC0EE, 0.6 * smooth(0, 1, -s.ny)).over(0x8A1C8E, 0.5 * smooth(0, 1, s.ny)).gloss(0.9))
                .step(0.18).quads(220).sharp(8);
    }

    // The fox mask: x to both sides, y from the ears (0) to the chin (21), its face to -z.

    private static double face(double x, double y, double z) {
        double a = Math.abs(x);
        double skull = egg(x, y - 9.4, z - 1.6, 8.4, 8.2, 5.4);
        double cheeks = egg(a - 4.6, y - 11.8, z - 0.9, 3.9, 4.2, 3.7);
        double snout = rod(x, y, z, new double[] {0, 11, -0.6}, new double[] {0, 16.9, -4.3}, 3.5, 2.05);
        double chin = egg(x, y - 18.6, z + 2.2, 2.3, 1.9, 2.3);
        double brow = rod(a, y, z, new double[] {1.2, 8.4, -3.2}, new double[] {5.6, 5.8, -1.7}, 1.0, 0.8);
        double d = join(join(join(skull, cheeks, 1.8), snout, 2.4), Math.min(chin, brow), 1.2);
        double[] p = turn(a - 5.2, y - 4.6, 0.22);
        double t = clamp(-p[1] / 6.4, 0, 1);
        double wide = 2.9 * (1 - Math.pow(t, 1.3)) + 0.25;
        double ear = Math.max((Math.hypot(p[0] / wide, (z - 0.4 - 0.8 * t) / (1.5 - 1.2 * t)) - 1) * Math.min(wide, 1.5 - 1.2 * t) * 0.8, Math.max(p[1] - 1.2, -p[1] - 6.4));
        double hollow = Math.max((Math.hypot(p[0] / Math.max(0.2, wide - 0.8), (z + 1.4 - 1.3 * t) / 1.5) - 1) * 1.1, -p[1] - 5.4);
        return join(d, both(ear, -hollow, 0.4), 1.2);
    }

    /** Distance on the face to a tapered brush stroke. */
    private static double stroke(double a, double y, double[][] way) {
        return along(a, y, 0, way)[0];
    }

    private static double[][] line(double... v) {
        double[][] p = new double[v.length / 3][];
        for (int i = 0; i < p.length; i++) {
            p[i] = new double[] {v[i * 3], v[i * 3 + 1], 0, v[i * 3 + 2]};
        }
        return curve(p, 14);
    }

    private static final double[][] EYE = line(1.7, 11.2, 0.12, 3, 10.2, 0.5, 4.7, 9.4, 0.62, 6.3, 8.2, 0.1);
    private static final double[][] LID = line(1.2, 11.9, 0.1, 2.6, 9.6, 0.4, 4.8, 8.2, 0.6, 7.4, 6.4, 0.08);
    private static final double[][] LOW = line(2, 12, 0.08, 3.6, 11.4, 0.3, 5.4, 10.4, 0.34, 6.8, 9.3, 0.06);
    private static final double[][] BROW = line(1.1, 7.4, 0.1, 1.9, 5.8, 0.62, 3, 4.8, 0.6, 4, 4.6, 0.08);
    private static final double[][][] WHISKERS = {line(7.6, 12, 0.08, 6, 12.7, 0.5, 4.2, 12.9, 0.08), line(7.2, 13.8, 0.08, 5.6, 14.3, 0.48, 3.8, 14.2, 0.08),
        line(6.3, 15.5, 0.08, 4.9, 15.8, 0.42, 3.4, 15.4, 0.08)};
    private static final double[][] MOUTH = line(0, 17.9, 0.16, 1.3, 18.3, 0.2, 2.5, 17.2, 0.14, 3, 16, 0.05);
    private static final double[][] FLAME = line(0, 1.6, 0.05, 0, 3.4, 0.62, 0, 5, 0.85, 0, 6.6, 0.1);

    private static Model mask() {
        Shape shell = (x, y, z) -> {
            double d = face(x, y, z);
            return both(Math.max(d, z - 2.4), -Math.max(d + 1.1, -1.8 - z), 0.3);
        };
        Shape carved = (x, y, z) -> {
            if (z > 1.5) {
                return 0;
            }
            double a = Math.abs(x);
            return -0.5 * smooth(0.1, -0.15, stroke(a, y, EYE)) - 0.16 * smooth(0.12, 0, stroke(a, y, MOUTH));
        };
        double[][] pearl = {{0, 7.9}, {0, 9}, {0, 9.8}};
        return new Model("mask", -10, -3, -8, 10, 22, 6)
                .add(shell, carved, s -> {
                    double a = Math.abs(s.x);
                    s.color(0xF6F0EC).over(0xCFC2D6, 0.35 * smooth(0.1, 0.9, s.ny)).over(0xE6A8A4, 0.22 * smooth(3, 0, Math.hypot(a - 5.6, s.y - 12.6)));
                    s.gloss(0.85);
                    s.wear = 0.15;
                    double wood = cloud(s.x * 0.4, s.y * 2.5, s.z * 0.4, 111);
                    if (s.z > -2.2 && face(s.x, s.y, s.z) < -0.4) {
                        s.color(0x6E4A30).over(0x3A2214, wood);
                        s.gloss(0.1);
                        return;
                    }
                    double red = Math.min(stroke(a, s.y, LID), Math.min(stroke(a, s.y, LOW), stroke(a, s.y, BROW)));
                    for (double[][] w : WHISKERS) {
                        red = Math.min(red, stroke(a, s.y, w));
                    }
                    red = Math.min(red, stroke(a, s.y, MOUTH));
                    double[] p = turn(a - 5.2, s.y - 4.6, 0.22);
                    double t = clamp(-p[1] / 6.4, 0, 1);
                    red = Math.min(red, Math.max(Math.abs(p[0]) - 2 * (1 - Math.pow(t, 1.3)) + 0.35, Math.max(p[1] + 0.4, -p[1] - 5.6)));
                    red += 0.12 * (noise(s.x * 5, s.y * 5, 0, 112) - 0.5);
                    if (red < 0.06) {
                        s.color(0xC8202E).over(0x7A0A1A, 0.45 * noise(s.x * 1.6, s.y * 5, 0, 113)).over(0x5E0614, smooth(-0.12, 0.05, red) * 0.4);
                        s.dye();
                    }
                    double flame = stroke(a, s.y, FLAME);
                    if (flame < 0.32) {
                        s.dye = false;
                        s.metal(0xF2B63A, 0.7);
                        if (flame < -0.12) {
                            s.color(0xC8202E);
                            s.metal = 0;
                            s.dye();
                        }
                    }
                    for (double[] q : pearl) {
                        if (Math.hypot(a - q[0], s.y - q[1]) < 0.28) {
                            s.metal(0xF2B63A, 0.7);
                        }
                    }
                    if (stroke(a, s.y, EYE) < 0.03) {
                        s.dye = false;
                        s.color(0x120A10).gloss(0.2);
                    }
                    if (Math.hypot(a / 1.35, (s.y - 16.1) / 0.85) < 1 && s.z < -5.2) {
                        s.dye = false;
                        s.color(0x1E1218).gloss(0.9);
                    }
                })
                .step(0.3).quads(1500).sharp(7.5);
    }

    private static Model cord() {
        double[][] mask = {{-8.5, 1}, {-5, -8.5}};
        Shape ring = (x, y, z) -> {
            double r = squarish(x, z, 8);
            double low = -14.6 + (z + 9) * 0.22;
            double d = Math.hypot(r - 9.65, y - low) - 0.62;
            double gap = Math.min(Math.max(x - mask[0][0], z - mask[0][1]), Math.max(x - mask[1][0], z - mask[1][1]));
            return Math.max(d, -gap);
        };
        return new Model("cord", -12, -20, -12, 12, -6, 12)
                .add(ring, (x, y, z) -> {
                    double r = squarish(x, z, 8);
                    double low = -14.6 + (z + 9) * 0.22;
                    return rope(Math.atan2(y - low, r - 9.65), (Math.abs(x) > Math.abs(z) ? z : x) * 3.2, 0.3);
                }, s -> {
                    s.color(0xC8202E).over(0xFF7A70, 0.35 * smooth(0, 1, -s.ny)).over(0x6A0A18, 0.35 * smooth(0, 1, s.ny));
                    s.light(0.88 + 0.24 * noise(s.x * 8, s.y * 8, s.z * 8, 114));
                    s.dye();
                }).step(0.25).quads(520).longest(5).sharp(7);
    }

    private static Model tassel() {
        Shape string = (x, y, z) -> rod(x, y, z, new double[] {0, 0, 0}, new double[] {0, 8.5, 0}, 0.42, 0.42);
        Shape cap = (x, y, z) -> {
            double ball = length(x, y - 8.6, z) - 1.15;
            double cup = Math.max(Math.hypot(x, z) - 1.1 - 0.35 * smooth(9.4, 11, y), Math.abs(y - 10.3) - 0.95);
            return Math.min(ball, Math.min(cup, ring(x, y - 11.2, z, 1.5, 0.3)));
        };
        Shape fringe = (x, y, z) -> {
            double t = clamp((y - 11) / 9, 0, 1);
            double a = Math.atan2(z, x);
            double r = 1.4 + 0.85 * Math.sin(Math.PI * Math.min(1, t * 0.7 + 0.15)) + 0.35 * t;
            return Math.max(Math.hypot(x, z) - r - 0.12 * Math.sin(a * 9 + y * 0.3), Math.max(11 - y, y - 19.4 - 0.5 * Math.sin(a * 5))) * 0.85;
        };
        return new Model("tassel", -3.4, -1, -3.4, 3.4, 21, 3.4)
                .add(string, (x, y, z) -> rope(Math.atan2(z, x), y * 3, 0.2), s -> s.color(0xC8202E).over(0x6A0A18, 0.4 * noise(s.x * 6, s.y * 6, s.z * 6, 115)).dye())
                .add(cap, (x, y, z) -> 0.12 * Math.sin(Math.atan2(z, x) * 14), Craft::gold)
                .add(fringe, (x, y, z) -> 0.3 * fur(x, y, z, 0, 1, 0, 3.4, 116), s -> {
                    double h = fur(s.x, s.y, s.z, 0, 1, 0, 3.4, 116);
                    coat(s, h, 0x6A0614, 0xCE2434, 0xFF7E74);
                    s.dye();
                }).step(0.22).quads(480).longest(2.4).sharp(7);
    }

    private static Model knot() {
        double[][] loop = curve(new double[][] {{0.6, 0, 0, 0.55}, {3, -2.2, 0, 0.6}, {5.8, -2.4, 0.3, 0.6}, {6.8, 0.2, 0.4, 0.6}, {5.2, 1.9, 0.2, 0.6},
            {2.6, 1.3, 0, 0.6}, {0.6, 0.3, 0, 0.55}}, 40);
        return new Model("knot", -8.5, -5, -3, 8.5, 5, 3)
                .add((x, y, z) -> along(Math.abs(x), y, z, loop)[0], (x, y, z) -> {
                    double at = along(Math.abs(x), y, z, loop)[1];
                    double[] c = loop[Math.min(loop.length - 1, (int) (at * (loop.length - 1)))];
                    return rope(Math.atan2(z - c[2], Math.hypot(Math.abs(x), y) - Math.hypot(c[0], c[1])), at * 46, 0.28);
                }, s -> s.color(0xC8202E).over(0xFF7A70, 0.3 * smooth(0, 1, -s.ny)).light(0.88 + 0.24 * noise(s.x * 8, s.y * 8, s.z * 8, 117)).dye())
                .add((x, y, z) -> egg(x, y, z + 0.4, 1.5, 1.7, 1.3), (x, y, z) -> {
                    double a = Math.atan2(y, x);
                    double r = Math.hypot(x, y);
                    return 0.16 * smooth(0.2, 0.06, Math.abs(r - 0.95)) + 0.16 * smooth(0.25, 0.1, Math.abs(r - 0.42 - 0.1 * Math.cos(a * 5)));
                }, Craft::gold)
                .step(0.22).quads(560).sharp(7);
    }
}
