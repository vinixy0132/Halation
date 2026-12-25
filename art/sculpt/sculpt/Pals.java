package sculpt;

import static sculpt.Craft.*;
import static sculpt.Shapes.*;

import java.util.List;
import sculpt.Shapes.Shape;

/** Companions. Their front is -z. */
final class Pals {
    private Pals() {
    }

    static void all(List<Model> out) {
        out.add(eye());
        out.add(mouth());
        out.add(wisp());
        out.add(wispHand());
        out.add(planet());
        out.add(planetRing());
        out.add(moon());
        out.add(shard("pal-shard", 13, 2.7));
        out.add(shard("pal-splint", 8, 1.9));
        out.add(core());
        out.add(band());
        out.add(ghost());
        out.add(ghostArm());
        out.add(lantern());
        out.add(drakeBody());
        out.add(drakeHead());
        out.add(drakeEye());
        out.add(drakeTail());
        out.add(drakeFoot());
        out.add(drakeWing());
    }

    /** A dark round eye with two lights in it. */
    private static Model eye() {
        return new Model("pal-eye", -1.8, -2.4, -1.2, 1.8, 2.4, 1)
                .add((x, y, z) -> egg(x, y, z, 1.15, 1.75, 0.65), s -> {
                    s.color(0x14122A).over(0x3E3A86, 0.8 * smooth(0.2, 1.6, s.y));
                    s.gloss(0.6);
                    s.shade = 0.2;
                    double big = Math.hypot((s.x - 0.36) / 0.44, (s.y + 0.68) / 0.55);
                    double small = Math.hypot(s.x + 0.42, s.y - 0.72) / 0.24;
                    double light = Math.max(smooth(1.1, 0.85, big), 0.85 * smooth(1.15, 0.8, small));
                    s.over(0xFFFFFF, light);
                    s.glow(0xFFFFFF, 0.6 * light);
                }).step(0.12).quads(90).sharp(14).glows();
    }

    private static Model mouth() {
        return new Model("pal-mouth", -1.6, -1.3, -0.9, 1.6, 1.3, 0.8)
                .add((x, y, z) -> egg(x, y, z, 1, 0.85, 0.4), s -> {
                    s.color(0x2A1026).over(0xF06A88, smooth(1.02, 0.86, Math.hypot(s.x / 0.8, (s.y - 0.8) / 0.7)));
                    s.gloss(0.4);
                    s.shade = 0.3;
                }).step(0.12).quads(50).sharp(12);
    }

    // ---- wisp ----

    private static void flame(Spot s, double heat) {
        double h = clamp(heat, 0, 1);
        s.color(0x1430B8).over(0x1F6CF0, smooth(0.05, 0.3, h)).over(0x36B4FF, smooth(0.28, 0.55, h)).over(0x9CECFF, smooth(0.5, 0.8, h)).over(0xF4FFFF, smooth(0.78, 1, h));
        s.glow = 0.12 + 0.3 * h;
        s.gr = s.r;
        s.gg = s.g;
        s.gb = s.b;
        s.shade = 0.3;
        s.gloss = 0.2;
        s.dye();
    }

    private static Model wisp() {
        // One large point that curls over, and smaller tongues around it.
        double[][][] licks = new double[8][][];
        licks[0] = curve(new double[][] {{0, 1, 0, 5.7}, {0, -3, 0.4, 5}, {0.9, -7.2, 0.9, 3.2}, {0.6, -11, 0.8, 1.7}, {-1.6, -13.8, 0.2, 0.7}, {-3.6, -14.2, -0.2, 0.08}}, 26);
        for (int i = 1; i < licks.length; i++) {
            double a = i * 2.05 + 1.2;
            double high = 2.5 + 3 * random(i, 0, 0, 421);
            double x = Math.sin(a);
            double z = Math.max(-0.35, -Math.cos(a));
            double top = -2.2 - 1.4 * (i % 3) - high;
            licks[i] = curve(new double[][] {{x * 3.2, 1.5 - i % 3, z * 3.2, 2.7}, {x * 5.2, -1.8 - i % 3, z * 5.2, 1.7}, {x * 6.1, -3.6 - i % 3 - high * 0.4, z * 6, 0.9}, {x * 5.2, top, z * 5.2, 0.06}}, 12);
        }
        Shape form = (x, y, z) -> {
            double d = along(x, y, z, licks[0])[0];
            for (int i = 1; i < licks.length; i++) {
                d = join(d, along(x, y, z, licks[i])[0], 1.1);
            }
            return d;
        };
        Shape swirl = (x, y, z) -> {
            double a = Math.atan2(z, x);
            return 0.3 * Math.sin(a * 5 + y * 0.75 + 2.2 * noise(x * 0.3, y * 0.3, z * 0.3, 422)) * smooth(3, -3, y);
        };
        return new Model("wisp", -9, -16, -9, 9, 8, 9)
                .add(form, swirl, s -> {
                    double wave = swirl.at(s.x, s.y, s.z) / 0.3;
                    double heat = 0.78 - 0.062 * (3 - s.y) + 0.14 * wave + 0.25 * (cloud(s.x * 0.35, s.y * 0.2, s.z * 0.35, 423) - 0.5);
                    double face = Math.hypot(s.x / 5.4, (s.y - 1.4) / 4.3);
                    if (s.z < 0) {
                        heat = Math.max(heat, 1.15 - 0.6 * smooth(0.72, 1.12, face));
                    }
                    heat -= 0.3 * smooth(4.5, 7, s.y);
                    flame(s, heat);
                    // Rosy cheeks.
                    if (s.z < 0) {
                        double cheek = Math.hypot((Math.abs(s.x) - 3.7) / 1.15, (s.y - 2.6) / 0.75);
                        double much = 0.75 * smooth(1.15, 0.5, cheek);
                        s.over(0xFF8FC0, much);
                        s.glow *= 1 - much;
                    }
                }).step(0.36).quads(900).longest(2.2).sharp(6).glows();
    }

    private static Model wispHand() {
        double[][] way = curve(new double[][] {{0, 0, 0, 2}, {0.2, -2, 0, 1.5}, {-0.3, -3.8, 0, 0.7}, {-1.1, -5.2, 0, 0.06}}, 12);
        return new Model("wisp-hand", -3, -6, -3, 3, 3, 3)
                .add((x, y, z) -> along(x, y, z, way)[0], s -> flame(s, 0.95 - 0.8 * along(s.x, s.y, s.z, way)[1] + 0.2 * (noise(s.x, s.y, s.z, 424) - 0.5)))
                .step(0.25).quads(110).sharp(6).glows();
    }

    // ---- planet ----

    private static Model planet() {
        double[] tones = {0.2, 0.75, 0.35, 0.95, 0.5, 0.1, 0.65, 0.3, 0.9, 0.45, 0.15, 0.7, 0.4};
        return new Model("planet", -7, -7, -7, 7, 7, 7)
                .add((x, y, z) -> length(x, y, z) - 6.2, s -> {
                    double a = Math.atan2(s.z, s.x);
                    double r = Math.hypot(s.x, s.z);
                    // The bands are bent by eddies along their borders.
                    double cx = s.x * 0.45;
                    double cz = s.z * 0.45;
                    double eddy = cloud(cx + 2 * cloud(cx, s.y * 1.2, cz, 431), s.y * 1.6, cz, 432) - 0.5;
                    double y = s.y + 1.5 * eddy + 0.12 * Math.sin(a * 7 + s.y * 3);
                    double[] e = {Math.IEEEremainder(a - 1.1, Math.TAU) * 5.6, s.y - 2.1};
                    double storm = Math.hypot(e[0] / 2.3, e[1] / 1.25);
                    y += 0.9 * smooth(1.7, 1, storm) * Math.signum(e[1]) * smooth(0, 0.6, Math.abs(e[1]));
                    double u = clamp((y + 6.2) / 12.4, 0, 0.9999) * (tones.length - 1);
                    int k = (int) u;
                    double f = smooth(0.32, 0.68, u - k);
                    double tone = mix(tones[k], tones[k + 1], f);
                    double thin = noise(cx * 1.4, y * 5.5, cz * 1.4, 433);
                    s.color(0xA8481E).over(0xE88A42, smooth(0.05, 0.4, tone)).over(0xF8C684, smooth(0.35, 0.72, tone)).over(0xFFF0D0, smooth(0.7, 1, tone));
                    s.over(0x7A2E16, 0.3 * smooth(0.6, 0.85, thin)).over(0xFFF6E0, 0.3 * smooth(0.4, 0.15, thin));
                    if (storm < 1.25) {
                        double turn = Math.atan2(e[1] / 1.25, e[0] / 2.3);
                        double arm = 0.5 + 0.5 * Math.sin(turn * 2 + storm * 11);
                        s.over(0xFFE9C4, 0.85 * smooth(1.25, 1.05, storm)).over(0xC8402A, smooth(1.05, 0.9, storm)).over(0xFF9A6A, 0.6 * arm * smooth(0.95, 0.75, storm)).over(0x8E1E18, 0.6 * smooth(0.35, 0.1, storm));
                    }
                    s.over(0x7A4A5E, 0.35 * smooth(4.6, 6.2, Math.abs(s.y)));
                    s.shade = 0.5;
                    s.gloss(0.15);
                    s.dye();
                }).step(0.36).quads(420).sharp(8);
    }

    private static Model planetRing() {
        return new Model("planet-ring", -12.4, -0.9, -12.4, 12.4, 0.9, 12.4)
                .add((x, y, z) -> {
                    double r = Math.hypot(x, z);
                    double in = slab(Math.abs(r - 8.5) - 0.95, y, 0.28, 0.12);
                    double out = slab(Math.abs(r - 10.75) - 0.95, y, 0.28, 0.12);
                    return Math.min(in, out);
                }, s -> {
                    double r = Math.hypot(s.x, s.z);
                    double a = Math.atan2(s.z, s.x);
                    double fine = noise(r * 6.5, 0, 0, 435);
                    double finer = noise(r * 15, 0, 0, 436);
                    double dust = noise(Math.cos(a) * r * 2.6, Math.sin(a) * r * 2.6, 0, 437);
                    if (r < 9.6) {
                        s.color(0xE8CFA0).over(0x9A7A58, 0.75 * smooth(0.55, 0.8, fine)).over(0xFFF6DC, 0.7 * smooth(0.45, 0.2, fine));
                    } else {
                        s.color(0x8FB4E0).over(0x4A648E, 0.75 * smooth(0.55, 0.8, fine)).over(0xEAF6FF, 0.7 * smooth(0.45, 0.2, fine));
                    }
                    s.light(0.85 + 0.3 * finer).light(0.92 + 0.16 * dust);
                    // Bits of ice glitter in it.
                    double[] c = cells(s.x * 2.4, 0, s.z * 2.4, 438);
                    double bit = smooth(0.16, 0.06, c[0]) * (c[2] > 0.7 ? 1 : 0);
                    s.over(0xFFFFFF, bit);
                    s.glow(0xDDF0FF, 0.7 * bit);
                    s.shade = 0.6;
                }).step(0.28).quads(260).longest(4).sharp(6.5).glows();
    }

    private static Model moon() {
        double[][] pits = {{0.6, -0.5, -0.62, 1.1}, {-0.7, 0.2, -0.68, 0.8}, {0.1, 0.8, -0.55, 0.65}, {-0.4, -0.8, 0.4, 0.95}, {0.8, 0.3, 0.5, 0.85}, {-0.2, 0.3, 0.93, 1.15}, {-0.9, -0.3, 0.1, 0.55}};
        Shape bump = (x, y, z) -> {
            double b = 0.14 * (cloud(x * 1.4, y * 1.4, z * 1.4, 441) - 0.5);
            for (double[] p : pits) {
                double l = length(p[0], p[1], p[2]);
                double d = length(x - p[0] / l * 2.5, y - p[1] / l * 2.5, z - p[2] / l * 2.5) / p[3];
                b += d < 1 ? -0.3 * (1 - d * d) : 0;
                b += 0.17 * smooth(0.3, 0, Math.abs(d - 1.05));
            }
            return b;
        };
        return new Model("planet-moon", -3, -3, -3, 3, 3, 3)
                .add((x, y, z) -> length(x, y, z) - 2.5, bump, s -> s.color(0xB9B4C8).over(0x6E687E, 0.6 * smooth(0, -0.22, bump.at(s.x, s.y, s.z)))
                        .over(0xF4F0FF, 0.5 * smooth(0.05, 0.16, bump.at(s.x, s.y, s.z))).light(0.9 + 0.2 * noise(s.x * 4, s.y * 4, s.z * 4, 442)))
                .step(0.22).quads(170).sharp(8);
    }

    // ---- crystal ----

    /** A long stone with six sides, its lower end at the origin. */
    private static Model shard(String name, double high, double wide) {
        int salt = name.length();
        Shape form = (x, y, z) -> {
            double up = -y;
            double d = -99;
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + 0.2 * random(i, 0, salt, 451);
                double q = x * Math.cos(a) + z * Math.sin(a);
                double w = wide * (0.84 + 0.2 * random(i, 1, salt, 451));
                double top = high * (0.52 + 0.16 * random(i, 2, salt, 451));
                double low = high * (0.16 + 0.08 * random(i, 3, salt, 451));
                d = Math.max(d, q - w);
                d = Math.max(d, (q + (up - top) * w / (high - top) - w) * 0.92);
                d = Math.max(d, (q + (low - up) * w / (low + 0.4) - w) * 0.8);
            }
            return d;
        };
        return new Model(name, -wide - 0.8, -high - 0.8, -wide - 0.8, wide + 0.8, 1.2, wide + 0.8)
                .add(form, s -> {
                    double t = clamp(-s.y / high, 0, 1);
                    double face = random((int) Math.round(s.nx * 5), (int) Math.round(s.ny * 5), (int) Math.round(s.nz * 5), 452);
                    s.color(0x7A2FD8).over(0x35108A, 0.8 * smooth(0.45, 0, t)).over(0xC77CFF, 0.8 * smooth(0.4, 0.85, t)).over(0xFFE4FF, 0.7 * smooth(0.8, 1, t));
                    s.over(face > 0.5 ? 0xF4D0FF : 0x3A108A, 0.6 * Math.abs(face - 0.5) * 2);
                    double veil = cloud(s.x * 0.7 + s.nx * 2, s.y * 0.35, s.z * 0.7 + s.nz * 2, 453);
                    double[] c = cells(s.x * 0.5 + s.nx, s.y * 0.24, s.z * 0.5 + s.nz, 454);
                    double crack = smooth(0.05, 0.01, c[1] - c[0]) * smooth(0.4, 0.6, veil);
                    s.over(0xFFD8FF, 0.45 * smooth(0.5, 0.75, veil)).over(0xFFFFFF, 0.6 * crack);
                    s.gloss(0.95);
                    s.wear = 1;
                    s.shade = 0.45;
                    s.glow(0xC070FF, 0.12 + 0.3 * smooth(0.5, 0.8, veil) + 0.3 * crack + 0.2 * t);
                    s.dye();
                }).step(0.22).quads(60).sharp(7.5).crease(16).glows();
    }

    private static Model core() {
        return new Model("pal-core", -3.4, -3.4, -3.4, 3.4, 3.4, 3.4)
                .add((x, y, z) -> {
                    double d = (Math.abs(x) + Math.abs(y) + Math.abs(z) - 4) * 0.577;
                    d = Math.max(d, Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))) - 2.8);
                    return Math.max(d, length(x, y, z) - 2.75);
                }, s -> {
                    s.color(0xB45CF0).over(0xF6D0FF, 0.5 * random((int) Math.round(s.nx * 3), (int) Math.round(s.ny * 3), (int) Math.round(s.nz * 3), 455));
                    s.gloss(1);
                    s.shade = 0;
                    s.glow(0xE0A0FF, 0.35);
                    s.dye();
                }).step(0.25).quads(60).sharp(6).crease(18).glows();
    }

    /** A golden hoop with signs cut into it that shine. */
    private static Model band() {
        java.util.function.ToDoubleFunction<double[]> signs = p -> {
            double a = (Math.atan2(p[2], p[0]) / Math.TAU + 0.5) * 24;
            int k = (int) Math.floor(a);
            double u = (a - k - 0.5) * 2.5;
            double v = p[1];
            double d = 9;
            // Every sign is made of a few strokes picked by its number.
            double[][] strokes = {{-0.6, -0.6, -0.6, 0.6}, {0.6, -0.6, 0.6, 0.6}, {-0.6, -0.6, 0.6, 0}, {-0.6, 0.6, 0.6, 0}, {-0.6, 0, 0.6, 0}, {0, -0.6, 0, 0.6}};
            for (int i = 0; i < strokes.length; i++) {
                if (random(k, i, 0, 456) > 0.5) {
                    double[] s = strokes[i];
                    d = Math.min(d, rod(u, v, 0, new double[] {s[0], s[1], 0}, new double[] {s[2], s[3], 0}, 0.1, 0.1));
                }
            }
            return d;
        };
        return new Model("pal-band", -11, -1.8, -11, 11, 1.8, 11)
                .add((x, y, z) -> {
                    double r = Math.hypot(x, z) - 9.7;
                    double flat = box2(r, y, 0.28, 1) - 0.12;
                    double rims = Math.hypot(r, Math.abs(y) - 1.1) - 0.38;
                    return Math.min(flat, rims);
                }, (x, y, z) -> -0.2 * smooth(0.06, -0.04, signs.applyAsDouble(new double[] {x, y, z})), s -> {
                    gold(s);
                    double d = signs.applyAsDouble(new double[] {s.x, s.y, s.z});
                    if (d < 0.05 && Math.abs(s.y) < 0.8) {
                        double much = smooth(0.05, -0.03, d);
                        s.metal *= 1 - much;
                        s.over(0xFFD0FF, much);
                        s.glow(0xE08CFF, 0.9 * much);
                    }
                }).step(0.22).quads(420).longest(4).sharp(9).glows();
    }

    // ---- ghost ----

    private static Model ghost() {
        java.util.function.DoubleBinaryOperator wide = (y, a) -> (y < -1.5 ? Math.sqrt(Math.max(0, 1 - Math.pow((y + 1.5) / 6.9, 2))) * 5.4 : 5.4 + 0.1 * (y + 1.5))
                + (0.75 * Math.cos(a * 7) + 0.3 * Math.cos(a * 3 + 1)) * smooth(-1, 7, y);
        java.util.function.DoubleUnaryOperator hem = a -> 6.4 + 1.3 * Math.cos(a * 7 + 0.4) + 0.5 * Math.sin(a * 3);
        Shape form = (x, y, z) -> {
            double r = Math.hypot(x, z);
            double a = Math.atan2(z, x);
            double w = wide.applyAsDouble(y, a);
            double out = Math.max((r - w) * (y < -6 ? 0.45 : 0.8), y < -8 ? length(x, y + 1.5, z) - 6.9 : y - hem.applyAsDouble(a));
            double in = Math.max(r - w + 0.75, 1 - y);
            return Math.max(out, -in * 0.8);
        };
        return new Model("ghost", -8, -9, -8, 8, 9, 8)
                .add(form, (x, y, z) -> {
                    double a = Math.atan2(z, x);
                    return 0.12 * Math.cos(a * 14 + Math.sin(y)) * smooth(0, 7, y) + 0.05 * weave(a * 26, y * 4.6);
                }, s -> {
                    double a = Math.atan2(s.z, s.x);
                    double r = Math.hypot(s.x, s.z);
                    double fold = Math.cos(a * 7) * smooth(-1, 7, s.y);
                    s.color(0xF6F8FF).over(0xA9B4EC, 0.6 * smooth(-3, 8, s.y)).over(0x7C7CD8, 0.35 * smooth(0, -1, fold)).over(0xFFFFFF, 0.3 * smooth(0.3, 1, fold));
                    double end = hem.applyAsDouble(a) - s.y;
                    // A seam with small stitches along the hem.
                    double stitch = Math.max(Math.abs(end - 0.95) - 0.1, Math.abs(Math.sin(a * 34)) < 0.45 ? 1 : 0);
                    if (stitch < 0.02) {
                        s.over(0x5E62B8, 0.8);
                    }
                    s.shade = 0.6;
                    s.gloss(0.15);
                    s.dye();
                    s.glow(0x9DB8FF, 0.1 + 0.14 * smooth(2, 7, s.y));
                    if (r < wide.applyAsDouble(s.y, a) - 0.5 && s.y > 1.2) {
                        s.color(0x4A4A96);
                        s.glow = 0;
                    }
                    if (s.z < 0 && r > 3) {
                        double cheek = Math.hypot((Math.abs(s.x) - 3.5) / 0.95, (s.y - 0.5) / 0.6);
                        s.over(0xFF8FB4, 0.85 * smooth(1.2, 0.5, cheek));
                    }
                    // A patch on its back.
                    double[] p = Shapes.turn(s.x - 2, s.y + 1.5, 0.3);
                    if (s.z > 2 && Math.abs(p[0]) < 1.5 && Math.abs(p[1]) < 1.5) {
                        double q = Math.max(Math.abs(p[0]), Math.abs(p[1]));
                        s.color((Math.floorMod((int) Math.floor(p[0] * 2), 2) ^ Math.floorMod((int) Math.floor(p[1] * 2), 2)) == 0 ? 0xF2A65A : 0xFFD9A0);
                        s.dye = false;
                        if (q > 1.1 && q < 1.35 && Math.sin((p[0] + p[1]) * 9) > 0) {
                            s.color(0x5E3A6A);
                        }
                    }
                }).step(0.34).quads(900).longest(3).sharp(5.8).glows();
    }

    private static Model ghostArm() {
        double[][] way = curve(new double[][] {{-1.6, 0, 0, 1.8}, {1, 0, 0, 1.75}, {3, 0.2, 0, 1.3}, {4.6, 0.7, 0, 0.35}}, 10);
        return new Model("ghost-arm", -4, -2.6, -2.6, 5.6, 2.6, 2.6)
                .add((x, y, z) -> along(x, y, z, way)[0], (x, y, z) -> 0.04 * weave(x * 4.6, Math.atan2(z, y) * 6), s -> {
                    s.color(0xF6F8FF).over(0xA9B4EC, 0.5 * smooth(-0.3, 1, s.ny));
                    s.shade = 0.6;
                    s.glow(0x9DB8FF, 0.1);
                    s.dye();
                }).step(0.24).quads(110).sharp(5.8).glows();
    }

    private static Model lantern() {
        Shape iron = (x, y, z) -> {
            double a = Math.max(Math.abs(x), Math.abs(z));
            double roof = Math.max(Math.max(a - 2.9 + (0 - y - 1) * 1.05, y + 1), -y - 3.4) * 0.72;
            double lip = Math.max(a - 3.2, Math.abs(y + 1) - 0.32);
            double foot = Math.max(a - 3, Math.abs(y - 3.7) - 0.55);
            double foot2 = Math.max(a - 2.1, Math.abs(y - 4.5) - 0.4);
            double post = Math.max(Math.hypot(Math.abs(x) - 2.35, Math.abs(z) - 2.35) - 0.38, Math.abs(y - 1.2) - 2.6);
            double bars = Math.max(Math.min(Math.hypot(x, Math.abs(z) - 2.4), Math.hypot(z, Math.abs(x) - 2.4)) - 0.18, Math.abs(y - 1.2) - 2.6);
            double loop = Math.hypot(Math.hypot(x, y + 4) - 0.95, z) - 0.26;
            return Math.min(Math.min(Math.min(roof, lip), Math.min(foot, foot2)), Math.min(Math.min(post, bars), loop));
        };
        return new Model("ghost-lantern", -3.8, -5.6, -3.8, 3.8, 5.4, 3.8)
                .add(iron, (x, y, z) -> y < -1.2 ? 0.14 * Math.sin((Math.abs(x) > Math.abs(z) ? z : x) * 5) : 0, s -> {
                    gold(s);
                    s.light(0.72);
                })
                .add((x, y, z) -> Math.max(Math.max(Math.abs(x), Math.abs(z)) - 2.12, Math.abs(y - 1.2) - 2.4), s -> {
                    // A candle flame behind the glass.
                    double u = Math.abs(s.nx) > Math.abs(s.nz) ? s.z : s.x;
                    double y = s.y - 1.4;
                    double fire = Math.hypot(u / (0.85 - 0.28 * clamp(-y, -1, 2.2)), y / 1.75);
                    s.color(0xFFA838).over(0xE8701E, 0.7 * smooth(1.2, 2.3, Math.hypot(u, y))).over(0xFFD870, smooth(1.5, 0.9, fire)).over(0xFFFFFF, smooth(0.9, 0.35, fire));
                    s.shade = 0;
                    s.gloss(0.5);
                    s.glow(0xFFB040, 0.4 + 0.5 * smooth(1.5, 0.5, fire));
                }).step(0.2).quads(480).sharp(7).crease(30).glows();
    }

    // ---- small dragon ----

    /** Points spread evenly over a shape seen from its middle, each with the direction its scale points to. */
    private static double[][] seeds(Shape form, double cx, double cy, double cz, double[] flow, int count) {
        double[][] out = new double[count][];
        for (int i = 0; i < count; i++) {
            double up = 1 - 2 * (i + 0.5) / count;
            double a = i * 2.399963;
            double w = Math.sqrt(1 - up * up);
            double dx = w * Math.cos(a);
            double dy = w * Math.sin(a);
            double dz = up;
            double near = 0;
            double far = 14;
            for (int k = 0; k < 24; k++) {
                double m = (near + far) / 2;
                if (form.at(cx + dx * m, cy + dy * m, cz + dz * m) < 0) {
                    near = m;
                } else {
                    far = m;
                }
            }
            double x = cx + dx * near;
            double y = cy + dy * near;
            double z = cz + dz * near;
            double e = 0.05;
            double nx = form.at(x + e, y, z) - form.at(x - e, y, z);
            double ny = form.at(x, y + e, z) - form.at(x, y - e, z);
            double nz = form.at(x, y, z + e) - form.at(x, y, z - e);
            double l = Math.max(1e-9, length(nx, ny, nz));
            double on = (nx * flow[0] + ny * flow[1] + nz * flow[2]) / l;
            double fx = flow[0] - nx / l * on;
            double fy = flow[1] - ny / l * on;
            double fz = flow[2] - nz / l * on;
            double g = length(fx, fy, fz);
            // Where the direction is lost, on top of a round end, any other one will do.
            if (g < 0.05) {
                fx = 0;
                fy = -1;
                fz = 0;
                g = 1;
            }
            out[i] = new double[] {x, y, z, fx / g, fy / g, fz / g, random(i, 0, 0, 470)};
        }
        return out;
    }

    /** Rounded scales that lie over each other like tiles: how high it is there, and a number that differs per scale. */
    private static double[] plates(double x, double y, double z, double[][] seeds, double size) {
        double best = 0;
        double id = 0;
        for (double[] p : seeds) {
            double dx = x - p[0];
            double dy = y - p[1];
            double dz = z - p[2];
            double all = dx * dx + dy * dy + dz * dz;
            if (all > size * size * 1.7) {
                continue;
            }
            double a = (dx * p[3] + dy * p[4] + dz * p[5]) / size;
            double b = Math.sqrt(Math.max(0, all / (size * size) - a * a));
            double in = 1 - Math.hypot(b / 0.92, a / (a > 0 ? 1.12 : 1));
            double high = Math.min(1, in * 3.4) * (0.55 + 0.4 * a);
            if (in > 0 && high > best) {
                best = high;
                id = p[6];
            }
        }
        return new double[] {best, id};
    }

    private static void scaled(Spot s, double[] c) {
        s.color(0x259A80).over(0x6FE0BC, 0.75 * smooth(0.5, 0.95, c[0])).over(0x0C443E, 0.8 * smooth(0.35, 0.05, c[0])).light(0.88 + 0.24 * c[1]);
        s.gloss(0.5);
        s.dye();
    }

    private static void horn(Spot s, double t) {
        s.color(0xB06A24).over(0xF2BE5C, smooth(0, 0.4, t)).over(0xFFF2C0, smooth(0.5, 1, t)).light(0.9 + 0.2 * noise(s.x * 3, s.y * 3, s.z * 3, 461)).gloss(0.6);
    }

    private static void belly(Spot s, double k) {
        k -= Math.floor(k);
        s.color(0xF4DDAA).over(0xFFF8DC, 0.6 * smooth(0.5, 1, k)).over(0xA8743E, 0.7 * smooth(0.2, 0, k)).gloss(0.35);
        s.dye = false;
    }

    private static Model drakeBody() {
        Shape form = (x, y, z) -> egg(x, y, z, 4, 3.9, 6.6);
        double[][] seeds = seeds(form, 0, 0, 0, new double[] {0, 0, 1}, 150);
        Model m = new Model("drake-body", -5, -7, -7.6, 5, 5, 7.6);
        m.add(form, (x, y, z) -> {
            double a = Math.atan2(x, -y);
            if (Math.abs(a) > 2.15) {
                double k = z * 0.55 + 9;
                return 0.32 * Math.pow(k - Math.floor(k), 0.7) - 0.16;
            }
            return 0.5 * plates(x, y, z, seeds, 1.35)[0] - 0.24;
        }, s -> {
            double a = Math.atan2(s.x, -s.y);
            if (Math.abs(a) > 2.15) {
                belly(s, s.z * 0.55 + 9);
            } else {
                scaled(s, plates(s.x, s.y, s.z, seeds, 1.35));
            }
        });
        for (int i = 0; i < 5; i++) {
            double z = -4 + i * 2.15;
            double y = -3.9 * Math.sqrt(1 - z * z / 43.6);
            double[] p = {0, y + 0.6, z, 0.95};
            double[] q = {0, y - 1.9 + 0.12 * Math.abs(i - 1), z + 1.1, 0.06};
            m.add((x, y0, z0) -> rod(x * 1.5, y0, z0, p, q, 0.95, 0.06) * 0.85, s -> horn(s, clamp((y + 0.4 - s.y) / 2.2, 0, 1)));
        }
        return m.step(0.28).quads(620).longest(3).sharp(5.6);
    }

    private static Model drakeHead() {
        Shape skull = (x, y, z) -> {
            double a = Math.abs(x);
            double d = egg(x, y - 0.1, z + 0.3, 4.7, 4.1, 4.4);
            double snout = egg(x, y - 1.9, z + 5.2, 3, 2.15, 3.6);
            d = join(d, snout, 1.8);
            // Brows over the eyes and round cheeks.
            d = join(d, rod(a, y, z, new double[] {1.6, -2.7, -3.9}, new double[] {4.4, -2.5, -1.6}, 0.7, 0.75), 0.9);
            return join(d, ball(a - 3.1, y - 1.7, z + 1.6, 1.7), 1.4);
        };
        double[][] seeds = seeds(skull, 0, 0.4, -2, new double[] {0, 0, 1}, 230);
        double[][] horn = curve(new double[][] {{2.5, -2.8, 0.8, 1.45}, {3.2, -4.9, 3, 1.15}, {4, -6.6, 5.4, 0.7}, {4.4, -8.4, 7, 0.06}}, 14);
        double[][] tusk = curve(new double[][] {{2.1, 2.9, -7, 0.5}, {2.3, 4, -7.4, 0.35}, {2.2, 4.9, -7.7, 0.05}}, 6);
        java.util.function.ToDoubleFunction<double[]> lips = p -> Math.abs(p[1] - 2.35 - 0.055 * p[0] * p[0] + 0.05 * (p[2] + 6)) + (p[2] > -2.6 ? 9 : 0);
        Model m = new Model("drake-head", -8, -9.4, -10, 8, 6, 8);
        m.add(skull, (x, y, z) -> {
            double a = Math.abs(x);
            double b = 0.4 * plates(x, y, z, seeds, 1.25)[0] * (y > 2.6 ? 0.2 : 1) - 0.15;
            b -= 0.35 * smooth(0.3, 0.08, lips.applyAsDouble(new double[] {x, y, z}));
            return b - 0.55 * smooth(0.65, 0.3, Math.hypot(a - 1.25, (y - 0.7) * 1.2)) * (z < -7 ? 1 : 0);
        }, s -> {
            double a = Math.abs(s.x);
            if (s.y > 3 + 0.05 * a * a && s.z > -8.5) {
                belly(s, s.z * 0.6 + 9);
            } else {
                scaled(s, plates(s.x, s.y, s.z, seeds, 1.25));
                s.over(0xA8F2D4, 0.3 * smooth(-5, -8, s.z));
            }
            double line = lips.applyAsDouble(new double[] {s.x, s.y, s.z});
            s.over(0x0A2A2A, 0.85 * smooth(0.26, 0.1, line));
            if (s.z < -7) {
                s.over(0x0A1E20, smooth(0.6, 0.35, Math.hypot(a - 1.25, (s.y - 0.7) * 1.2)));
            }
            s.over(0xFF8E7A, 0.5 * smooth(1.3, 0.4, Math.hypot(a - 4, (s.y - 1.4) * 1.1)) * (s.z < -1 ? 1 : 0));
        });
        m.add((x, y, z) -> along(Math.abs(x), y, z, horn)[0], (x, y, z) -> 0.16 * Math.sin(along(Math.abs(x), y, z, horn)[1] * 34), s -> horn(s, along(Math.abs(s.x), s.y, s.z, horn)[1]));
        m.add((x, y, z) -> along(Math.abs(x), y, z, tusk)[0], s -> s.color(0xFFF6DC).gloss(0.8));
        // Fins with three rays behind the cheeks.
        m.add((x, y, z) -> {
            double a = Math.abs(x) - 3.7;
            double w = z - 1.4;
            double r = Math.hypot(a, w * 0.6 + (y + 0.2) * 0.0);
            double ang = Math.atan2(y - 0.6, Math.max(0.01, a + w * 0.35));
            double reach = 3.7 - 0.7 * Math.abs(Math.sin(ang * 3.2));
            double d = Math.max(Math.hypot(Math.hypot(a, w), y - 0.6) - reach, Math.abs(ang) - 1.15);
            double plane = Math.abs(w - a * 0.75) * 0.8 - 0.26;
            return Math.max(Math.max(d, plane), -a) * 0.8 + 0 * r;
        }, (x, y, z) -> 0.12 * Math.cos(Math.atan2(y - 0.6, Math.abs(x) - 3.7) * 6.4), s -> {
            double a = Math.abs(s.x) - 3.7;
            s.color(0xF0783C).over(0xFFC070, 0.7 * smooth(1.5, 3.4, a)).over(0xA83A1E, 0.6 * smooth(1.2, 0, a));
            s.shade = 0.7;
        });
        return m.step(0.27).quads(1000).longest(3).sharp(5.8);
    }

    /** An amber eye with a slit; the front is -z. */
    private static Model drakeEye() {
        return new Model("drake-eye", -1.9, -2.4, -1.8, 1.9, 2.4, 1.6)
                .add((x, y, z) -> egg(x, y, z, 1.25, 1.75, 1.25), s -> {
                    double r = Math.hypot(s.x / 1.1, s.y / 1.55);
                    double a = Math.atan2(s.y, s.x);
                    s.color(0xFFC23A).over(0xFFF0A0, 0.6 * smooth(0.3, 0.7, r) * noise(a * 5, 0, 0, 464)).over(0xD8601A, 0.75 * smooth(0.6, 1, r)).over(0x3A1408, smooth(0.93, 1.05, r));
                    s.over(0x140A18, smooth(1.08, 0.9, Math.hypot(s.x / 0.46, s.y / 1.2)));
                    double light = Math.max(smooth(1.1, 0.8, Math.hypot((s.x - 0.36) / 0.34, (s.y + 0.62) / 0.42)), 0.8 * smooth(1.15, 0.8, Math.hypot(s.x + 0.4, s.y - 0.65) / 0.2));
                    s.over(0xFFFFFF, light);
                    s.gloss(0.8);
                    s.shade = 0.25;
                    s.glow(0xFFFFFF, 0.6 * light);
                }).step(0.13).quads(90).sharp(13).glows();
    }

    /** Hangs up from the origin: it runs along -y, its upper side is -z. */
    private static Model drakeTail() {
        double long2 = 17;
        double[][] spade = {{0, 12.4}, {1.2, 12.8}, {3.9, 13}, {3.1, 15}, {1.6, 16.8}, {0, 18.6}, {-1.6, 16.8}, {-3.1, 15}, {-3.9, 13}, {-1.2, 12.8}};
        Model m = new Model("drake-tail", -4.6, -19.4, -4.6, 4.6, 1.4, 4.2);
        m.add((x, y, z) -> {
            double t = clamp(-y / long2, 0, 1);
            return Math.max(Math.hypot(x, z) - (3 * (1 - t) + 0.75), Math.max(y - 0.8, -y - 13.5)) * 0.93;
        }, (x, y, z) -> {
            double a = Math.atan2(x, -z);
            return Math.abs(a) > 2.2 ? 0.26 * ((-y * 0.6 + 9) % 1) - 0.12 : 0.42 * Bones.scales((a / Math.TAU + 0.5) * 9, -y * 0.62 + 20, 465)[0] - 0.2;
        }, s -> {
            double a = Math.atan2(s.x, -s.z);
            if (Math.abs(a) > 2.2) {
                belly(s, -s.y * 0.6 + 9);
            } else {
                scaled(s, Bones.scales((a / Math.TAU + 0.5) * 9, -s.y * 0.62 + 20, 465));
            }
        });
        for (int i = 0; i < 4; i++) {
            double y = -1.6 - i * 2.9;
            double r = 3 * (1 + y / long2) + 0.7;
            double[] p = {0, y, -r + 0.6};
            double[] q = {0, y - 1.3, -r - 1.7 + 0.25 * i};
            m.add((x, y0, z0) -> rod(x * 1.5, y0, z0, p, q, 0.8, 0.06) * 0.85, s -> horn(s, clamp((-r + 0.3 - s.z) / 1.9, 0, 1)));
        }
        m.add((x, y, z) -> {
            double d = outline(x, -y, spade);
            return Math.max(d, Math.abs(z) - 0.25 - 0.55 * smooth(0, -1.6, d)) * 0.75;
        }, (x, y, z) -> 0.1 * Math.sin((-y - Math.abs(x) * 0.8) * 4), s -> {
            double d = outline(s.x, -s.y, spade);
            s.color(0xF0783C).over(0xFFC070, 0.8 * smooth(-0.9, 0, d)).over(0xA83A1E, 0.6 * smooth(0.9, 0.2, Math.abs(s.x)));
        });
        return m.step(0.28).quads(560).longest(2.2).sharp(5.6);
    }

    private static Model drakeFoot() {
        Shape leg = (x, y, z) -> join(rod(x, y, z, new double[] {0, 0, 0}, new double[] {0, 2.6, 0.2}, 1.75, 1.25), egg(x, y - 3.5, z + 0.6, 1.75, 0.95, 2.1), 0.9);
        double[][] seeds = seeds(leg, 0, 1.4, 0, new double[] {0, 1, 0}, 70);
        Model m = new Model("drake-foot", -2.6, -2.4, -4.2, 2.6, 5.2, 2.6);
        m.add(leg, (x, y, z) -> 0.3 * plates(x, y, z, seeds, 0.95)[0] - 0.14, s -> scaled(s, plates(s.x, s.y, s.z, seeds, 0.95)));
        for (int i = -1; i <= 1; i++) {
            double[] p = {i * 1.05, 3.5, -2.1};
            double[] q = {i * 1.25, 4.2, -3.6};
            m.add((x, y, z) -> rod(x, y, z, p, q, 0.55, 0.07), s -> s.color(0xFFF0CC).over(0x9A6A3A, smooth(-2.9, -2, s.z)).gloss(0.7));
        }
        return m.step(0.22).quads(200).sharp(5.6);
    }

    /** One wing lying flat: x from the shoulder outwards, z to the back. */
    private static Model drakeWing() {
        double[][] shape = {{0, -0.6}, {2.5, -2.2}, {6.5, -3.4}, {10, -2.9}, {13.5, -0.6}, {16.4, 4.6}, {14.4, 4.4}, {12.6, 5.6}, {11.6, 8.3}, {9.6, 7}, {7.4, 7}, {5.6, 8.7}, {3.8, 7}, {1.8, 5.6}, {0, 5}};
        double[][][] bones = {curve(new double[][] {{0, 0, -0.2, 1.1}, {3.4, 0, -2, 0.95}, {6.6, 0, -3.1, 0.95}}, 8),
            curve(new double[][] {{6.6, 0, -3.1, 0.8}, {11, 0, -1.9, 0.55}, {14.4, 0, 0.9, 0.42}, {16.5, 0, 4.8, 0.12}}, 12),
            curve(new double[][] {{6.6, 0, -3.1, 0.75}, {9.8, 0, 1.6, 0.48}, {11.7, 0, 8.6, 0.12}}, 10),
            curve(new double[][] {{6.6, 0, -3.1, 0.7}, {6.8, 0, 2.6, 0.46}, {5.6, 0, 9, 0.12}}, 10)};
        double[][] claw = curve(new double[][] {{6.4, 0, -3.4, 0.65}, {6.7, 0, -5, 0.45}, {7.8, 0, -6.3, 0.05}}, 8);
        Shape frame = (x, y, z) -> {
            double d = 9;
            for (double[][] b : bones) {
                d = Math.min(d, along(x, y, z, b)[0]);
            }
            return d;
        };
        return new Model("drake-wing", -1.6, -1.6, -7, 17.4, 1.6, 10)
                .add((x, y, z) -> slab(outline(x, z, shape), y - 0.25 * smooth(0.5, 3, frame.at(x, 0, z)), 0.24, 0.18), (x, y, z) -> 0.1 * noise(x * 2, z * 2, 0, 467), s -> {
                    double d = outline(s.x, s.z, shape);
                    double f = frame.at(s.x, 0, s.z);
                    double[] c = cells(s.x * 0.42, 0, s.z * 0.42, 468);
                    s.color(0xF07A3C).over(0xFFC67A, 0.75 * smooth(0.4, 2.6, f)).over(0xB03E1C, 0.6 * smooth(0.09, 0.02, c[1] - c[0])).over(0x8E2C16, 0.7 * smooth(-0.6, 0, d));
                    s.over(0xA83A1E, 0.5 * smooth(0.6, 0, f));
                    s.shade = 0.65;
                })
                .add(frame, (x, y, z) -> 0.18 * Bones.scales(Math.atan2(y, z) * 1.2 + 9, x * 0.9 + 9, 469)[0] - 0.08, s -> scaled(s, Bones.scales(Math.atan2(s.y, s.z) * 1.2 + 9, s.x * 0.9 + 9, 469)))
                .add((x, y, z) -> along(x, y, z, claw)[0], s -> horn(s, along(s.x, s.y, s.z, claw)[1]))
                .step(0.26).quads(420).longest(2.6).sharp(5.4);
    }
}
