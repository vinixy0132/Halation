package sculpt;

import static sculpt.Craft.*;
import static sculpt.Shapes.*;

import java.util.List;
import sculpt.Shapes.Shape;

/** Everything on the wings that is made of feathers: angel, phoenix and void. */
final class Plumes {
    private static final Arm ANGEL = new Arm(0.24, 0.28, 0.16, 0.6, 1.9);
    private static final Arm PHOENIX = new Arm(0.25, 0.3, 0.17, 0.6, 1.8);
    private static final Arm VOID = new Arm(0.25, 0.3, 0.18, 0.56, 1.7);

    private Plumes() {
    }

    static void all(List<Model> out) {
        for (int i = 0; i < 4; i++) {
            out.add(angel(i));
        }
        out.add(angelCoverts());
        out.add(angelGold());
        out.add(down());
        for (int i = 0; i < 3; i++) {
            out.add(phoenix(i));
        }
        out.add(phoenixCoverts());
        for (int i = 0; i < 3; i++) {
            out.add(dark(i));
        }
        out.add(darkCoverts());
        out.add(splinter());
    }

    // ---- one long feather ----

    /** A long feather hanging down from the origin, its leading edge at +x. */
    private abstract static class Long {
        final double length;
        final double lead;
        final double trail;
        final int seed;
        /** How steeply the barbs run to the tip. */
        double steep = 1.25;

        Long(double length, double lead, double trail, int seed) {
            this.length = length;
            this.lead = lead;
            this.trail = trail;
            this.seed = seed;
        }

        /** The middle line: x at the height y. */
        double shaft(double y) {
            double t = y / length;
            return -0.9 * t * t;
        }

        double barb(double u, double y) {
            return y - Math.abs(u) * steep;
        }

        /** The half width at t from 0 to 1. */
        abstract double half(boolean lead, double t);

        /** Splits between the barbs, more than 0 outside. */
        double split(double u, double y) {
            return -9;
        }

        double plan(double x, double y) {
            double u = x - shaft(y);
            double t = clamp(y / length, 0, 1);
            double w = half(u > 0, t);
            double d = Math.max((Math.abs(u) - w) * 0.8, Math.max(-y, y - length));
            return Math.max(d, split(u, y));
        }

        double form(double x, double y, double z) {
            double u = x - shaft(y);
            double d = plan(x, y);
            // Both vanes hang down a little from the shaft.
            double lift = 0.055 * u * u + 0.05 * Math.abs(u);
            double vane = slab(d, z - lift, 0.3, 0.25);
            double t = clamp(y / length, 0, 1);
            double r = 0.62 - 0.42 * t;
            double quill = Math.max(Math.hypot(u, z * 0.8) - r, Math.max(-y - 2, y - length + 1.5));
            return join(vane, quill, 0.3);
        }

        double grain(double x, double y) {
            double u = x - shaft(y);
            double b = barb(u, y);
            double fine = 1 - Math.abs(2 * noise(b * 1.7, u > 0 ? 3 : 9, seed, 201) - 1);
            double finer = 1 - Math.abs(2 * noise(b * 4.2, u > 0 ? 3 : 9, u * 0.5 + seed, 202) - 1);
            return 0.6 * fine + 0.4 * finer;
        }

        double bump(double x, double y, double z) {
            double u = x - shaft(y);
            return Math.abs(u) < 0.62 - 0.42 * clamp(y / length, 0, 1) ? 0.06 : 0.17 * grain(x, y) - 0.1;
        }
    }

    private static final double[][] SPLITS = {{0.42, 0.63, 0.83}, {0.52, 0.74, 0.9}, {0.36, 0.7, 2}, {0.55, 0.8, 2}};

    private static Model angel(int kind) {
        boolean hand = kind < 2;
        Long f = new Long(hand ? 36 : 29, hand ? 1.9 : 3, hand ? 4.4 : 4.6, kind) {
            @Override
            double half(boolean front, double t) {
                double grow = smooth(-0.02, 0.2, t) * 0.85 + 0.15;
                double end = Math.sqrt(Math.max(0, 1 - Math.pow(t, hand ? 5 : 9)));
                double cut = hand ? 1 - 0.3 * smooth(0.45, 0.75, t) : 1;
                return (front ? lead * cut : trail * (hand ? 1 - 0.22 * smooth(0.5, 0.9, t) : 1)) * grow * end;
            }

            @Override
            double split(double u, double y) {
                double b = barb(u, y) / length;
                double best = -9;
                for (int i = 0; i < 3; i++) {
                    double at = SPLITS[kind][i] + (u > 0 ? 0.11 : 0);
                    double deep = Math.abs(u) / (u > 0 ? lead : trail);
                    double wide = 0.62 * smooth(u > 0 ? 0.55 : 0.4, 1.1, deep);
                    best = Math.max(best, (wide - Math.abs(b - at) * length) * 0.6);
                }
                return best;
            }
        };
        return new Model("feather-" + (char) ('a' + kind), -6, -2, -1.6, 5, f.length + 0.5, 3)
                .add(f::form, f::bump, s -> {
                    double u = s.x - f.shaft(s.y);
                    double t = s.y / f.length;
                    double g = f.grain(s.x, s.y);
                    double b = f.barb(u, s.y) / f.length;
                    double soft = cloud(b * 9, u > 0 ? 1 : 5, kind, 203);
                    s.color(0xFFFAF0).over(0xD9C8AE, 0.5 * smooth(0.55, 0.2, g)).over(0xE9D9C4, 0.45 * smooth(0.45, 0.7, soft));
                    s.over(0xB79F83, 0.75 * smooth(0.24, 0, t));
                    // Gold is dusted over the ends and follows the barbs.
                    double gold = smooth(0.56, 0.94, b + 0.16 * (soft - 0.5) + 0.05 * g);
                    s.over(0xF2C46A, 0.8 * gold).over(0xC98324, 0.55 * smooth(0.75, 1.05, b) * smooth(0.7, 0.3, g));
                    s.over(0xA88A66, 0.4 * smooth(-0.55, -0.1, f.plan(s.x, s.y)));
                    if (Math.abs(u) < 0.66 - 0.42 * t) {
                        s.color(0xFFF6E2).over(0xE0B470, smooth(0.3, 1, t)).over(0x9C8468, 0.5 * smooth(0.12, 0, t));
                        s.gloss(0.5);
                    }
                    s.gloss = Math.max(s.gloss, 0.16);
                    s.shade = 0.75;
                    s.dye();
                })
                .step(0.28).quads(80).longest(11).sharp(5.6);
    }

    private static Model down() {
        double[][] way = curve(new double[][] {{0, -5, 0, 0.3}, {0.3, 0, 0.5, 0.25}, {-0.4, 5, -0.2, 0.15}}, 10);
        Shape form = (x, y, z) -> {
            double t = clamp((y + 4.4) / 9.6, 0, 1);
            double half = 2.4 * Math.pow(Math.sin(Math.PI * Math.pow(t, 0.75)), 0.8);
            double plan = Math.max((Math.abs(x) - half + 0.5 * noise((y - Math.abs(x)) * 1.8, x > 0 ? 1 : 4, 0, 204)) * 0.8, Math.abs(y - 0.3) - 5);
            return Math.min(slab(plan, z - 0.5 * Math.cos(y * 0.35) + 0.1 * x * x, 0.26, 0.2), along(x, y, z, way)[0]);
        };
        return new Model("feather-down", -3.4, -6, -2, 3.4, 6, 2)
                .add(form, (x, y, z) -> 0.16 * noise((y - Math.abs(x)) * 3.4, x > 0 ? 1 : 4, 0, 205), s -> s.color(0xFFFAF0)
                        .over(0xD9C8AE, 0.6 * noise((s.y - Math.abs(s.x)) * 3.4, s.x > 0 ? 1 : 4, 0, 205)).over(0xF2C46A, 0.7 * smooth(0, 5, s.y)).dye())
                .step(0.25).quads(90).longest(3).sharp(6);
    }

    // ---- rows of short feathers over the arm ----

    /** How a row of short feathers is shaped and painted. */
    private interface Row {
        /** Paints a feather: u from -1 to 1 across, v from 0 to 1 along, the row from 0 (the longest), and a number for the feather. */
        void paint(Spot s, double u, double v, int row, int id, double edge);
    }

    private static void rows(Model m, Arm arm, int rows, int base, double long0, double half0, double point, double ragged, Row look) {
        for (int row = 0; row < rows; row++) {
            int count = base + 2 * row;
            double from = 3.2 - 2.35 * row;
            double level = 1.5 + 0.62 * row;
            for (int i = 0; i < count; i++) {
                double f = (i + 0.4 + row * 0.2) / count;
                int id = row * 40 + i;
                double[] r = arm.root(Math.min(1, f + 0.012 * (random(id, 0, 0, 210) - 0.5)));
                double turn = 0.14 * (random(id, 1, 0, 210) - 0.5);
                double[] q = {r[0], r[1], r[2] * Math.cos(turn) - r[3] * Math.sin(turn), r[3] * Math.cos(turn) + r[2] * Math.sin(turn)};
                double length = (long0 - 3 * row) * (0.8 + 0.34 * f) * (0.93 + 0.14 * random(id, 2, 0, 210));
                double half = half0 - 0.42 * row;
                Arm.Local shape = (u, v, z) -> {
                    double t = clamp(v / length, 0, 1);
                    double wide = half * (0.55 + 0.45 * smooth(0, 0.4, t)) * Math.sqrt(Math.max(0, 1 - Math.pow(t, point)));
                    double notch = ragged <= 0 ? 0 : ragged * noise((v - Math.abs(u) * 1.2) * 1.4, u > 0 ? 1 : 5, id, 211);
                    double plan = Math.max((Math.abs(u) - wide + notch) * 0.82, Math.max(-v, v - length));
                    double high = level + 0.26 * u + 0.055 * v - 0.09 * u * u + 0.25 * smooth(0.6, 1, t);
                    // The inside is filled except near the tips, where the longer feathers come out.
                    return Math.min(slab(plan, Math.abs(z) - high, 0.36, 0.3), Math.max(Math.max(plan + 0.3, Math.abs(z) - high), v - length * 0.72));
                };
                m.add(Arm.hung(q, from, shape), Arm.hung(q, from, (u, v, z) -> {
                    double b = v - Math.abs(u) * 1.2;
                    return Math.abs(u) < 0.24 ? 0.1 : 0.14 * (1 - Math.abs(2 * noise(b * 1.7, u > 0 ? 1 : 5, id, 212) - 1)) - 0.07;
                }), s -> {
                    double[] at = Arm.local(q, from, s.x, s.y);
                    double t = clamp(at[1] / length, 0, 1);
                    double wide = half * (0.55 + 0.45 * smooth(0, 0.4, t)) * Math.sqrt(Math.max(0, 1 - Math.pow(t, point)));
                    look.paint(s, at[0] / half, t, (int) Math.round((level - 1.5) / 0.62), id, Math.max(Math.abs(at[0]) - wide, (t - 1) * length));
                });
            }
        }
    }

    /** How light a barb is, from 0 to 1. */
    private static double barb(double u, double v, int id) {
        return 1 - Math.abs(2 * noise((v * 11 - Math.abs(u) * 3) * 1.7, u > 0 ? 1 : 5, id, 213) - 1);
    }

    private static Model angelCoverts() {
        Model m = new Model("feather-coverts", -4, -22, -5, 37, 14, 5);
        rows(m, ANGEL, 3, 10, 11.6, 2.5, 7, 0.35, (s, u, v, row, id, edge) -> {
            double b = barb(u, v, id);
            s.color(0xFFFBF2).over(0xD6C4AA, 0.5 * smooth(0.5, 0.15, b)).over(0xB79F83, 0.5 * smooth(0.35, 0, v));
            s.over(0xF4CE80, (row == 0 ? 0.55 : 0.3) * smooth(0.62, 1, v - 0.1 * Math.abs(u)));
            s.over(0xC0A078, 0.4 * smooth(-0.4, -0.05, edge));
            s.shade = 0.75;
            if (Math.abs(u) < 0.09) {
                s.color(0xFFF3DC);
            }
            s.gloss(0.14);
            s.dye();
        });
        // Soft down along the front edge.
        double[][] edge = ANGEL.chain(0, 0.97, -1.3, 0, 2.7, 1.1, 26);
        m.add((x, y, z) -> along(x, y, z * 0.92, edge)[0], (x, y, z) -> 0.34 * fur(x, y, z, 0.35, 0.93, 0, 1.5, 214) - 0.17, s -> {
            coat(s, fur(s.x, s.y, s.z, 0.35, 0.93, 0, 1.5, 214), 0xE2D3BC, 0xFDF6EA, 0xFFFFFF);
            s.dye();
        });
        return m.step(0.36).quads(1150).longest(5).sharp(4.6);
    }

    private static Model angelGold() {
        double[] w = ANGEL.root(0.62);
        double[][] band = ANGEL.chain(0.12, 0.97, -3.5, 0, 0.95, 0.55, 26);
        double[][] thin = ANGEL.chain(0.16, 0.9, -1.3, 0, 0.36, 0.3, 26);
        Model m = new Model("feather-gold", 0, -20, -6, 30, 8, 6);
        m.add((x, y, z) -> {
            double d = along(x, y, z, band)[0];
            return Math.min(d, along(x, y, Math.abs(z) - 3.35, thin)[0]);
        }, (x, y, z) -> {
            double[] a = along(x, y, z, band);
            if (a[0] > 0.6) {
                return 0.1 * Math.sin(x * 9 + y * 5);
            }
            // A twisted torc with a smooth end.
            double[] c = band[(int) Math.round(a[1] * (band.length - 1))];
            return smooth(0, 0.05, a[1]) * rope(Math.atan2(z, y - c[1]) * 1.5, a[1] * 62, 0.3);
        }, Craft::gold);
        // Vine work between the two bands.
        m.add((x, y, z) -> {
            double[] a = along(x, y, 0, band);
            double u = a[1] * 13;
            double v = (a[0] + 0.75 - 1.35) / 1.05;
            double[] ends = band[Math.min(band.length - 1, (int) Math.round(a[1] * (band.length - 1)))];
            boolean under = (y - ends[1]) * 1 + (x - ends[0]) * 0.3 > 0 && a[1] > 0.02 && a[1] < 0.9;
            double d = under ? (vine(u, v) - 0.17) * 1.05 : 9;
            return slab(Math.min(d, 2), Math.abs(z) - 3.15 + 0.3 * v, 0.34, 0.25) * 0.8;
        }, Craft::gold);
        for (int k = -2; k <= 2; k++) {
            double turn = k * 0.4;
            double[] q = {w[0], w[1], w[2] * Math.cos(turn) - w[3] * Math.sin(turn), w[3] * Math.cos(turn) + w[2] * Math.sin(turn)};
            double high = 11 - Math.abs(k) * 2;
            m.add(Arm.hung(q, -2, (u, v, z) -> petal(v, u, Math.abs(z) - 3.7, 0, high, 1.05, -0.5, 0.42)),
                    Arm.hung(q, -2, (u, v, z) -> 0.16 * smooth(0.3, 0.08, Math.abs(u)) - 0.12 * smooth(0.12, 0.04, Math.abs(Math.abs(u) - 0.62))),
                    Craft::gold);
        }
        Shape setting = Arm.hung(w, -2.2, (u, v, z) -> {
            double d = squarish(u, v * 0.72, 1.45) - 2.1;
            return slab(d, Math.abs(z) - 3.1, 0.95, 0.4);
        });
        m.add(setting, Arm.hung(w, -2.2, (u, v, z) -> {
            double d = squarish(u, v * 0.72, 1.45) - 2.1;
            double a = Math.atan2(v, u);
            return 0.22 * smooth(0.42, 0.1, Math.abs(d + 0.35)) * (0.6 + 0.4 * Math.sin(a * 26));
        }), Craft::gold);
        m.add(Arm.hung(w, -2.2, (u, v, z) -> cut(u, v * 0.72, -Math.abs(z) + 3.7, 1.5, 1.4, 8)), s -> {
            double[] at = Arm.local(w, -2.2, s.x, s.y);
            gem(s, 0x0A4FA8, 0x58D4FF, w[0], w[1], 0);
            s.over(0xFFFFFF, 0.5 * smooth(0.5, 0, Math.hypot(at[0] + 0.5, at[1] + 0.8)));
        });
        return m.step(0.27).quads(700).longest(4.5).sharp(6).crease(52);
    }

    // ---- fire ----

    /** Colours of fire, from 0 (dark and red) to 1 (white hot). */
    private static void fire(Spot s, double heat) {
        double h = clamp(heat, 0, 1);
        s.color(0x4A0A14).over(0x9C1420, smooth(0.05, 0.28, h)).over(0xE23C16, smooth(0.25, 0.48, h)).over(0xFF8A1E, smooth(0.45, 0.68, h))
                .over(0xFFCB4A, smooth(0.65, 0.86, h)).over(0xFFF6CC, smooth(0.85, 1, h));
    }

    private static void burn(Spot s, double heat, double shine) {
        fire(s, heat);
        double r = s.r;
        double g = s.g;
        double b = s.b;
        s.glow = clamp(shine, 0, 1);
        s.gr = r;
        s.gg = g;
        s.gb = b;
    }

    private static Model phoenix(int kind) {
        Long f = new Long(kind == 2 ? 27 : 37, 2.9, 4.6, 20 + kind) {
            @Override
            double shaft(double y) {
                double t = y / length;
                return (kind == 1 ? 1.1 : -0.7) * Math.sin(t * 5.2 + kind) * t;
            }

            @Override
            double half(boolean front, double t) {
                double grow = 0.2 + 0.8 * smooth(-0.02, 0.24, t);
                return (front ? lead : trail) * grow * Math.pow(Math.max(0, 1 - Math.pow(t, 2.3)), 0.85);
            }

            /** Tongues that lick out along the barbs. */
            @Override
            double split(double u, double y) {
                double b = (barb(u, y) + (u > 0 ? 2.1 : 0) + kind + 2.6 * noise(y * 0.16, u > 0 ? 1 : 4, kind, 223)) / 5.4;
                double k = b - Math.floor(b);
                double deep = Math.abs(u) / Math.max(0.6, half(u > 0, clamp(y / length, 0, 1)));
                double gap = 0.56 * Math.pow(smooth(0.18, 1.1, deep), 0.8);
                double d = (gap - Math.min(k, 1 - k)) * 5.4 * 0.62;
                return y < length * 0.14 ? -9 : d;
            }
        };
        return new Model("flame-" + (char) ('a' + kind), -7, -2, -1.6, 6, f.length + 0.5, 3)
                .add(f::form, f::bump, s -> {
                    double u = s.x - f.shaft(s.y);
                    double t = s.y / f.length;
                    double g = f.grain(s.x, s.y);
                    double b = f.barb(u, s.y) / f.length;
                    double waves = cloud(b * 8, u * 0.5, 40 + kind, 221);
                    double edge = smooth(-1.3, 0, f.plan(s.x, s.y));
                    double heat = 0.12 + 0.62 * b + 0.42 * (waves - 0.45) + 0.2 * (g - 0.5) + 0.16 * edge * smooth(0.2, 0.6, t);
                    double core = smooth(1.3, 0, Math.abs(u));
                    heat += 0.36 * core * smooth(1.05, 0.2, t);
                    burn(s, heat, 0.1 + 0.45 * smooth(0.35, 0.85, heat));
                    s.shade = 0.5;
                    s.gloss = 0.1;
                    s.dye();
                })
                .step(0.28).quads(130).longest(11).sharp(5).glows();
    }

    private static Model phoenixCoverts() {
        Model m = new Model("flame-coverts", -4, -23, -5, 39, 15, 5);
        rows(m, PHOENIX, 3, 9, 12.6, 2.7, 2.6, 0.7, (s, u, v, row, id, edge) -> {
            double b = barb(u, v, id);
            double heat = 0.16 + 0.55 * v + 0.2 * (b - 0.5) + 0.3 * smooth(0.22, 0, Math.abs(u)) - 0.1 * row + 0.22 * smooth(-0.55, 0, edge) * v;
            burn(s, heat, 0.42 * smooth(0.45, 0.9, heat));
            s.gloss(0.15);
            s.dye();
        });
        // Black glass with embers glowing through its cracks.
        double[][] bone = PHOENIX.chain(0, 0.99, -1.6, 0, 2.5, 0.9, 26);
        m.add((x, y, z) -> along(x, y, z * 0.9, bone)[0], (x, y, z) -> {
            double[] c = cells(x * 0.62, y * 0.62, z * 0.62, 222);
            return -0.42 * smooth(0.16, 0.02, c[1] - c[0]) + 0.12 * c[2];
        }, s -> {
            double[] c = cells(s.x * 0.62, s.y * 0.62, s.z * 0.62, 222);
            double crack = smooth(0.17, 0.04, c[1] - c[0]);
            s.metal(0x3A1416, 0.3);
            s.light(0.7 + 0.5 * c[2]);
            s.gloss(0.9);
            if (crack > 0.05) {
                s.metal *= 1 - crack;
                s.over(0xF25A14, crack).over(0xFFC040, smooth(0.5, 1, crack));
                s.glow(0xFF8A20, crack * 0.75);
                s.dye();
            }
        });
        return m.step(0.36).quads(1050).longest(5).sharp(4.4).glows();
    }

    // ---- night ----

    /** A piece of sky with clouds of gas and stars. */
    private static void sky(Spot s, double x, double y, int salt) {
        double wx = x + 3 * cloud(x * 0.12, y * 0.12, 3, 231 + salt);
        double gas = cloud(wx * 0.2, y * 0.13, 0, 232 + salt);
        double veil = cloud(wx * 0.34 + 7, y * 0.2, 5, 233 + salt);
        s.color(0x0B0720).over(0x3A1A86, 0.95 * smooth(0.42, 0.66, gas)).over(0x8E3CF2, 0.75 * smooth(0.55, 0.78, gas))
                .over(0x2C6CF0, 0.7 * smooth(0.52, 0.75, veil)).over(0xF27BE8, 0.6 * smooth(0.66, 0.84, gas + 0.1 * veil));
        double glow = 0.4 * smooth(0.5, 0.8, gas) + 0.2 * smooth(0.55, 0.78, veil);
        double[] c = cells(x * 0.62, y * 0.62, 0, 234 + salt);
        double star = smooth(0.09 + 0.07 * c[2], 0.02, c[0]) * (c[2] > 0.35 ? 1 : 0.3);
        double[] d = cells(x * 1.9, y * 1.9, 0, 236 + salt);
        star = Math.max(star, 0.7 * smooth(0.12, 0.04, d[0]) * (d[2] > 0.55 ? 1 : 0));
        s.glow = clamp(glow, 0, 1);
        s.gr = s.r;
        s.gg = s.g;
        s.gb = s.b;
        if (star > 0.02) {
            int tone = c[2] > 0.8 ? 0xFFD9F6 : c[2] > 0.6 ? 0xBFD8FF : 0xFFFFFF;
            s.over(tone, star);
            s.glow(tone, Math.max(star, s.glow));
        }
        s.shade = 0.45;
        s.gloss = 0.35;
    }

    private static Model dark(int kind) {
        Long f = new Long(kind == 2 ? 28 : 39, 3.4, 7, 30 + kind) {
            @Override
            double shaft(double y) {
                double t = y / length;
                return 1.6 - 3 * t * t;
            }

            @Override
            double half(boolean front, double t) {
                double grow = 0.2 + 0.8 * smooth(-0.02, 0.22, t);
                return (front ? lead * (1 - 0.3 * t) : trail) * grow * Math.pow(Math.max(0, 1 - Math.pow(t, 2.1)), 0.8);
            }

            /** The trailing side is torn, the front is whole. */
            @Override
            double split(double u, double y) {
                if (u > 0) {
                    return -9;
                }
                double b = (barb(u, y) + kind * 1.7) / 4.3;
                int id = (int) Math.floor(b + 0.5);
                double k = Math.abs(b + 0.5 - id - 0.5);
                double w = half(false, clamp(y / length, 0, 1));
                double deep = -u / Math.max(0.6, w);
                double start = 0.3 + 0.6 * random(id, kind, 0, 238);
                double gap = 0.42 * smooth(start, 1.1, deep);
                // Some barbs are shorter than others.
                double torn = random(id, kind, 1, 238);
                return Math.max((gap - k) * 4.3 * 0.62, y < length * 0.2 ? -9 : (-u - w * (0.72 + 0.3 * torn)) * 0.8);
            }
        };
        return new Model("night-" + (char) ('a' + kind), -9, -2, -1.6, 7, f.length + 0.5, 4)
                .add((x, y, z) -> f.form(x, y, z), (x, y, z) -> f.bump(x, y, z) * 0.7, s -> {
                    double u = s.x - f.shaft(s.y);
                    double t = s.y / f.length;
                    double edge = f.plan(s.x, s.y);
                    double g = f.grain(s.x, s.y);
                    sky(s, s.x, s.y + kind * 31, 0);
                    s.light(0.72 + 0.5 * g * smooth(0, 0.3, t));
                    s.over(0x05030C, 0.8 * smooth(0.22, 0, t));
                    s.glow *= smooth(0.04, 0.3, t);
                    boolean front = u > 0;
                    double rim = front ? smooth(-0.75, -0.15, edge) : smooth(-0.4, -0.08, edge) * smooth(0.25, 0.8, -u / 7);
                    if (rim > 0) {
                        s.over(0x06030E, 0.7 * smooth(-1.2, -0.6, edge) * (1 - rim));
                        s.over(front ? 0x9550F0 : 0x6A2CD0, rim * (front ? 0.9 : 0.7));
                        double lit = rim * (front ? 0.6 : 0.4) * smooth(0.02, 0.2, t);
                        if (lit > s.glow) {
                            s.glow(front ? 0x9A55FF : 0x7A34E0, lit * 0.8);
                        }
                    }
                    if (Math.abs(u) < 0.6 - 0.42 * t) {
                        s.color(0x1A1030).gloss(0.8);
                        s.glow = 0;
                    }
                    s.dye();
                })
                .step(0.3).quads(120).longest(11).sharp(4.8).glows();
    }

    private static Model darkCoverts() {
        Model m = new Model("night-coverts", -4, -24, -5, 39, 15, 5);
        rows(m, VOID, 3, 9, 13, 2.8, 2.2, 0.55, (s, u, v, row, id, edge) -> {
            double b = barb(u, v, id);
            s.color(0x150C2C).over(0x3A2278, 0.65 * smooth(0.4, 0.9, b) * smooth(0.1, 0.7, v)).over(0x5B36B4, 0.45 * smooth(0.5, 1, v));
            s.over(0x05030C, 0.6 * smooth(0.3, 0, v));
            // A sheen like on a raven.
            s.over(0x3C7CE0, 0.35 * smooth(0.3, 0.8, noise(s.x * 0.5, s.y * 0.5, row, 241)) * b);
            double rim = smooth(-0.42, -0.08, edge) * smooth(0.25, 0.6, v);
            s.over(0xA05CF8, 0.8 * rim);
            s.glow(0xA05CF8, 0.5 * rim);
            s.gloss(0.5);
            s.dye();
        });
        double[][] bone = VOID.chain(0, 0.99, -1.7, 0, 2.6, 0.9, 26);
        m.add((x, y, z) -> along(x, y, z * 0.9, bone)[0], (x, y, z) -> {
            double[] a = along(x, y, z, bone);
            double[] c = bone[(int) Math.round(a[1] * (bone.length - 1))];
            return 0.6 * Bones.scales(Math.atan2(z, -(y - c[1]) + 0.001) * 1.6, a[1] * 15, 242)[0] - 0.3;
        }, s -> {
            double[] a = along(s.x, s.y, s.z, bone);
            double[] c = bone[(int) Math.round(a[1] * (bone.length - 1))];
            double[] plate = Bones.scales(Math.atan2(s.z, -(s.y - c[1]) + 0.001) * 1.6, a[1] * 15, 242);
            // Dark plates with light between them.
            s.metal(0x241A48, 0.25);
            s.light(0.8 + 0.5 * plate[1] * plate[0]);
            s.over(0x7C54D8, 0.5 * smooth(0.7, 0.95, plate[0]));
            s.gloss(0.9);
            s.dye();
            double run = smooth(0.3, 0.08, plate[0]);
            if (run > 0) {
                s.over(0xA05CF8, run);
                s.metal *= 1 - run;
                s.glow(0x9A55FF, 0.8 * run);
            }
        });
        return m.step(0.36).quads(1050).longest(5).sharp(4.4).glows();
    }

    /** A long dark crystal around the y axis, pointed at both ends, one unit is 1/32 block and it is 10 long. */
    private static Model splinter() {
        Shape form = (x, y, z) -> {
            double d = -9;
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + 0.3 * random(i, 0, 0, 243);
                double q = x * Math.cos(a) + z * Math.sin(a);
                d = Math.max(d, q - 1.25 - 0.2 * random(i, 1, 0, 243));
                d = Math.max(d, (q + y * 0.3 - 2.15 - 0.3 * random(i, 2, 0, 243)) * 0.95);
                d = Math.max(d, (q - y * 0.62 - 2.6) * 0.85);
            }
            return d;
        };
        return new Model("night-shard", -2.4, -5, -2.4, 2.4, 8.5, 2.4)
                .add(form, s -> {
                    sky(s, s.x * 2 + s.z * 2, s.y * 1.6, 7);
                    s.over(0x8E4CF0, 0.35);
                    double face = random((int) Math.round(Math.atan2(s.nx, s.nz) * 4), (int) Math.round(s.ny * 4), 0, 244);
                    s.over(0xD8B8FF, 0.45 * face * face);
                    s.gloss(0.9);
                    s.wear = 0.9;
                    s.glow(0x9A5CFF, 0.15 + 0.3 * face);
                    s.dye();
                })
                .step(0.25).quads(46).sharp(5.5).crease(20).glows();
    }
}
