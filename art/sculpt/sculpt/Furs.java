package sculpt;

import static sculpt.Craft.*;
import static sculpt.Shapes.*;

import java.util.List;
import sculpt.Shapes.Shape;

/** Tails. They lie straight here: z runs along them, y points to their lower side. The game bends them. */
final class Furs {
    private Furs() {
    }

    static void all(List<Model> out) {
        out.add(fox());
        out.add(cat());
        out.add(ribbon());
        out.add(kitsune());
        out.add(dragon());
    }

    private static double profile(double[] r, double t) {
        double u = clamp(t, 0, 1) * (r.length - 1);
        int k = Math.min(r.length - 2, (int) u);
        double f = u - k;
        // Smooth through all the given values.
        double a = r[Math.max(0, k - 1)];
        double b = r[k];
        double c = r[k + 1];
        double d = r[Math.min(r.length - 1, k + 2)];
        return Math.max(0.05, 0.5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f * f * f));
    }

    /** Pointed locks in rings, each a little apart from the skin at its end: how high, how far along the lock, its number. */
    private static double[] locks(double around, double z, int count, double ring, int salt) {
        double turn = (around / Math.TAU + 0.5) * count;
        double best = 0;
        double at = 0;
        double id = 0;
        for (int i = 0; i < 6; i++) {
            int column = (int) Math.floor(turn) + i % 3 - 1;
            int c = Math.floorMod(column, count);
            double start = z / ring + (c & 1) * 0.5 + 0.3 * random(c, 0, 0, salt);
            int row = (int) Math.floor(start) - i / 3;
            double size = 0.85 + 0.35 * random(c, row, 1, salt);
            double f = (start - row) / (1.6 * size);
            double lean = 0.3 * (random(c, row, 2, salt) - 0.5) * f;
            double narrow = f < 0.4 ? 0.95 : 0.95 * Math.pow(Math.max(0, (1 - f) / 0.6), 0.7) + 0.02;
            double across = Math.abs(turn - column - 0.5 - lean) / narrow;
            if (f > 1 || across > 1) {
                continue;
            }
            double high = (0.2 + f) * size * (1 - 0.8 * across * across);
            if (high > best) {
                best = high;
                at = f;
                id = random(c, row, 3, salt);
            }
        }
        return new double[] {best, at, id};
    }

    private interface Tone {
        void at(Spot s, double t, double[] lock, double hair);
    }

    private static Model furry(String name, double length, double[] radius, double stand, int count, double ring, double widest, double fine, Tone tone) {
        Shape form = (x, y, z) -> {
            double t = z / length;
            double r = profile(radius, t);
            double d = Math.hypot(x, y);
            double[] l = d > r + stand * 2 ? new double[3] : locks(Math.atan2(y, x), z, count, ring, 401);
            return Math.max((d - r - stand * l[0] * Math.min(1, r / 2.4)) * 0.62, Math.max(-z - 0.5, z - length - 0.2));
        };
        return new Model(name, -widest, -widest, -1, widest, widest, length + 0.8)
                .add(form, (x, y, z) -> 0.5 * fur(x, y, z, 0, 0, 1, fine, 402) - 0.25, s -> {
                    double hair = fur(s.x, s.y, s.z, 0, 0, 1, fine, 402);
                    tone.at(s, s.z / length, locks(Math.atan2(s.y, s.x), s.z, count, ring, 401), hair);
                });
    }

    private static Model fox() {
        return furry("tail-fox", 40, new double[] {1.7, 2.3, 3.3, 4.4, 5.1, 5.2, 4.6, 3.5, 2.1, 0.3}, 1.7, 9, 7.5, 9, 1.9, (s, t, lock, hair) -> {
            coat(s, hair, 0x9A3A0A, 0xE4752A, 0xFFB868);
            s.light(0.8 + 0.3 * lock[1]).over(0xFFD9A0, 0.18 * lock[2]);
            // Dark along the back, pale below.
            double up = -s.y / Math.max(1, Math.hypot(s.x, s.y));
            s.over(0x5A1E0E, 0.55 * smooth(0.45, 0.95, up + 0.25 * (lock[2] - 0.5)) * smooth(1, 0.5, t));
            s.over(0xFFE6C4, 0.55 * smooth(0.35, 0.95, -up + 0.2 * (lock[2] - 0.5)));
            s.dye();
            double tip = smooth(0.66, 0.71, t + 0.09 * (lock[2] - 0.5) - 0.07 * lock[1] + 0.03 * hair);
            if (tip > 0) {
                s.over(hair > 0.62 ? 0xFFFFFF : hair < 0.42 ? 0xD8C8C0 : 0xF8F0E8, tip);
                s.dye = tip < 0.5;
            }
        }).step(0.42).quads(1500).longest(3).sharp(5.4);
    }

    private static Model cat() {
        return furry("tail-cat", 42, new double[] {2, 2.05, 1.9, 1.8, 1.75, 1.75, 1.8, 1.85, 1.75, 0.8}, 0.62, 7, 4.6, 4, 2.4, (s, t, lock, hair) -> {
            coat(s, hair, 0x7A5E4C, 0xBFA48C, 0xF0DCC4);
            s.light(0.86 + 0.24 * lock[1]);
            double z = s.z + 1.6 * (lock[2] - 0.5) + 1.2 * hair;
            double band = Math.max(smooth(0.05, 0.3, Math.sin(z * Math.TAU / 7)), smooth(36, 37.5, z));
            s.over(hair > 0.6 ? 0x7A5440 : 0x3E261E, 0.92 * band);
            s.dye();
        }).step(0.34).quads(950).longest(2.6).sharp(6);
    }

    /** A bow around the cat's tail, in the middle of its own space; the loops lie on the upper side. */
    private static Model ribbon() {
        Shape form = (x, y, z) -> {
            double band = Math.max(Math.abs(Math.hypot(x, y) - 2.75) - 0.3, Math.abs(z) - 0.95);
            double a = Math.abs(x);
            // Loops are flat pillows with a hollow, and get wider to their ends.
            double t = clamp((a - 0.4) / 4.8, 0, 1);
            double wide = 0.7 + 1.9 * Math.sin(Math.PI * Math.min(1, 0.12 + t * 0.62));
            double out = Math.max(Math.hypot((z) / wide, (y + 3.4 + 0.5 * t) / (0.5 + 0.55 * Math.sin(Math.PI * t))) - 1, 0) * 0.5
                    + Math.min(0, (Math.hypot(z / wide, (y + 3.4 + 0.5 * t) / (0.5 + 0.55 * Math.sin(Math.PI * t))) - 1) * 0.5);
            double loops = Math.max(out, Math.max(0.2 - a, a - 5.4));
            double knot = egg(x, y + 3.5, z, 1.05, 0.95, 1.25);
            // Two ends hang to the sides.
            double u = a * 0.72 + (y + 3.2) * 0.7;
            double v = a * 0.7 - (y + 3.2) * 0.72 - 0.4;
            double ends = Math.max(slab(Math.max(Math.abs(z + 0.5 * Math.sin(u)) - 0.85 - u * 0.09, Math.max(-u, u - 4.6 + Math.abs(z) * 0.8)), v - 0.15 * Math.sin(u * 1.8), 0.24, 0.18), 0.1 - a);
            return Math.min(Math.min(band, loops), Math.min(knot, ends));
        };
        return new Model("tail-bow", -6.2, -5.6, -3.4, 6.2, 3.6, 3.4)
                .add(form, (x, y, z) -> 0.05 * weave(x * 5, z * 5) + 0.2 * Math.cos(z * 3.2) * smooth(3, 0.6, Math.abs(x)) * (y < -2.6 ? 1 : 0), s -> {
                    s.color(0xD8304A).over(0xFF7A84, 0.35 * smooth(0, 1, -s.ny)).over(0x7A0C22, 0.4 * smooth(0.5, 0, Math.abs(Math.abs(s.z) - 0.0)) * smooth(4, 1, Math.abs(s.x)));
                    s.gloss(0.45);
                    if (Math.hypot(s.x, s.y) < 3.2 && Math.abs(Math.abs(s.z) - 0.72) < 0.12) {
                        s.color(0xFFD27A);
                    }
                })
                .step(0.22).quads(420).sharp(7);
    }

    private static Model kitsune() {
        return furry("tail-kitsune", 34, new double[] {1, 1.15, 1.5, 2, 2.75, 3.2, 3.1, 2.2, 0.3}, 1.35, 8, 6.4, 6.4, 2.1, (s, t, lock, hair) -> {
            coat(s, hair, 0xBBAEC4, 0xF1EBF2, 0xFFFFFF);
            s.light(0.88 + 0.2 * lock[1]);
            s.dye();
            // Red marks below the coloured end, pointed like the locks.
            double z = s.z - 2.6 * lock[1] + 1.4 * (lock[2] - 0.5);
            double mark = smooth(1.15, 0.75, Math.abs(z - 16.4 - 1.2 * Math.cos(Math.atan2(s.y, s.x) * 4)));
            if (mark > 0) {
                s.over(hair > 0.6 ? 0xF05A5E : 0xB0202E, mark);
                s.dye = mark < 0.5;
            }
            double tip = smooth(0.62, 0.86, t + 0.1 * (lock[2] - 0.5) - 0.05 * lock[1]);
            s.over(hair > 0.62 ? 0xC4ECFF : 0x58B4FF, 0.85 * tip * (0.55 + 0.45 * lock[1]));
            s.glow(0x58B4FF, 0.42 * tip * smooth(0.3, 0.8, hair));
            if (tip > 0.4) {
                s.dye();
            }
        }).step(0.36).quads(620).longest(3.4).sharp(5).glows();
    }

    // Scales

    private static Model dragon() {
        double body = 41;
        double[] radius = {4.8, 4.6, 4.1, 3.5, 3, 2.6, 2.2, 1.8, 1.3};
        double[][] head = {{0, 39.5}, {1.4, 40.5}, {3.2, 41.2}, {7.4, 40.2}, {6.2, 43.6}, {4, 47}, {1.8, 50}, {0, 53}, {-1.8, 50}, {-4, 47}, {-6.2, 43.6}, {-7.4, 40.2}, {-3.2, 41.2}, {-1.4, 40.5}};
        Model m = new Model("tail-dragon", -8.5, -10.5, -1, 8.5, 6.5, 54);
        Shape trunk = (x, y, z) -> {
            double r = profile(radius, z / body);
            return Math.max((Math.hypot(x, y * 1.05) - r) * 0.92, Math.max(-z - 0.5, z - body - 3));
        };
        m.add(trunk, (x, y, z) -> {
            double a = Math.atan2(x, y);
            if (Math.abs(a) < 0.95) {
                double k = z / 2.6 - Math.floor(z / 2.6);
                return 0.5 * Math.pow(k, 0.7) - 0.25;
            }
            return 0.75 * Bones.scales((a / Math.TAU + 0.5) * 12, z / 2.5, 411)[0] - 0.35;
        }, s -> {
            double a = Math.atan2(s.x, s.y);
            if (Math.abs(a) < 0.95) {
                double k = s.z / 2.6 - Math.floor(s.z / 2.6);
                s.color(0xE0AE68).over(0xFFE4AC, 0.6 * smooth(0.5, 1, k)).over(0x7A4A26, 0.75 * smooth(0.18, 0, k)).over(0x9A5A34, 0.35 * smooth(0.6, 0.95, Math.abs(a)));
                s.gloss(0.4);
                return;
            }
            double[] c = Bones.scales((a / Math.TAU + 0.5) * 12, s.z / 2.5, 411);
            s.color(0x7E2436).over(0xC24A50, 0.75 * smooth(0.5, 0.95, c[0])).over(0x2E0A16, 0.85 * smooth(0.35, 0.05, c[0]));
            s.light(0.85 + 0.3 * c[1]).over(0xFFA06A, 0.3 * smooth(0.8, 1, c[0]) * c[1]);
            double up = -s.y / Math.max(1, Math.hypot(s.x, s.y));
            s.over(0x3A0C1C, 0.4 * smooth(0.5, 1, up));
            s.gloss(0.55);
            s.dye();
        });
        // A crest of curved spines that gets smaller towards the end.
        for (int i = 0; i < 9; i++) {
            double z = 2.2 + i * 4.3;
            double r = profile(radius, z / body);
            double high = 4.4 - 0.33 * i;
            double[][] way = curve(new double[][] {{0, -r + 1, z, 1.35 - 0.08 * i}, {0, -r - high * 0.55, z + 1, 0.8 - 0.05 * i}, {0, -r - high, z + 3, 0.06}}, 8);
            m.add((x, y, q) -> along(x * 1.7, y, q, way)[0] * 0.8, (x, y, q) -> 0.09 * Math.sin((y + q * 0.4) * 5), s -> {
                double t = along(s.x * 1.7, s.y, s.z, way)[1];
                s.color(0x5A3A34).over(0xE8CC9C, smooth(0.15, 0.7, t)).over(0xFFF8E0, 0.6 * smooth(0.7, 1, t));
                s.light(0.88 + 0.22 * noise(s.x * 2, s.y * 2.5, s.z * 2.5, 412)).gloss(0.6);
            });
        }
        // The arrowhead: flat with a sharp rim and a ridge in the middle.
        m.add((x, y, z) -> {
            double d = outline(x, z, head);
            double thick = 0.3 + 1.5 * smooth(0, -3.2, d) + 0.45 * smooth(0.8, 0.1, Math.abs(x));
            return Math.max(d, Math.abs(y) - thick) * 0.7;
        }, (x, y, z) -> 0.35 * Bones.scales(x * 0.62, z * 0.6, 413)[0] * smooth(-0.5, -1.4, outline(x, z, head)) - 0.1, s -> {
            double d = outline(s.x, s.z, head);
            double[] c = Bones.scales(s.x * 0.62, s.z * 0.6, 413);
            s.color(0x7E2436).over(0xC24A50, 0.7 * smooth(0.5, 0.95, c[0])).over(0x2E0A16, 0.75 * smooth(0.3, 0.05, c[0]));
            s.gloss(0.55).dye();
            double rim = smooth(-1.15, -0.8, d);
            if (rim > 0) {
                s.dye = rim < 0.5;
                s.over(0xE8CC9C, rim).over(0xFFF8E0, 0.6 * smooth(-0.5, 0, d));
            }
        });
        return m.step(0.36).quads(1600).longest(3.4).sharp(5.2);
    }
}
