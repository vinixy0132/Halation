package com.vinixy.vista.core;

import com.vinixy.vista.core.Motes.Speck;
import com.vinixy.vista.core.TrailPath.Point;

/** Trails of many small things that hang together: petals in the wind, a falling star, crumbling blocks, a ribbon of hearts. */
final class TrailSwarms {
    private static final int[] WIND = {0xFFE88AAE, 0xFFFFC2D6, 0xFFFFF2F6};
    private static final int[] SATIN = {0xFF8E1438, 0xFFCE2850, 0xFFF64468, 0xFFFF8098, 0xFFFFC4CC};
    private static final Speck STAR = new Speck(2, "...4...", "...4...", ".44433.", "4444333", ".44332.", ".43.32.", ".3...2.");
    /** Places of the blocks across the way and upwards, and when each of them lets go. The core stays longest. */
    private static final double[][] BLOCKS = {{0, 0.98, 0.95}, {0.24, 0.8, 0.7}, {-0.24, 0.8, 0.62}, {0.13, 0.55, 0.86},
        {-0.13, 0.55, 0.78}, {0, 1.24, 0.45}};

    private TrailSwarms() {
    }

    /** Two gusts wind around each other and carry petals, close together at first and looser towards the end. */
    static void petals(TrailPath path, double seconds, Brush solid) {
        Point[] way = path.points;
        double[][] last = new double[2][];
        double[][] next = new double[2][];
        for (int i = 0; i < way.length; i++) {
            Point p = way[i];
            double nose = TrailBands.nose(p, 0.9);
            double far = (0.16 + 0.26 * p.age()) * (0.3 + 0.7 * nose) * Math.min(1, p.wide() * 5);
            double high = 0.95 - 0.55 * p.age() * p.age();
            for (int k = 0; k < 2; k++) {
                double turn = p.number() * 0.5 + k * Math.PI - seconds * 1.8;
                next[k] = new double[] {Math.cos(turn) * far, high + Math.sin(turn) * far * 1.15,
                    0.022 * p.wide() * nose, turn};
                if (i > 0) {
                    Point o = way[i - 1];
                    double[] a = last[k];
                    double[] b = next[k];
                    int ca = TrailBands.blend(WIND, o.wide());
                    int cb = TrailBands.blend(WIND, p.wide());
                    TrailPath.strip(solid, o, a[0] - a[2], a[1], a[0] + a[2], a[1], ca, p, b[0] - b[2], b[1], b[0] + b[2], b[1],
                            cb);
                    TrailPath.strip(solid, o, a[0], a[1] - a[2], a[0], a[1] + a[2], ca, p, b[0], b[1] - b[2], b[0], b[1] + b[2],
                            cb);
                }
                int id = (int) Math.rint(p.number() * 2);
                if (!path.holds(i, 2) || (id + k) % 4 == 3) {
                    continue;
                }
                double flutter = Math.sin(seconds * 5 + id * 1.7);
                double loose = 0.16 * p.age() * (Noise.at(id, 700 + k) - 0.3);
                double size = (0.074 + 0.026 * Noise.at(id, 702 + k)) * Math.pow(p.wide(), 0.45) * nose;
                double side = next[k][0] * (1 + loose * 4);
                // Each one is turned a little differently, so from every side some of them show their face.
                Motes.SMALL_PETAL.draw(solid, p.x() + p.ax() * side, p.y() + Math.max(0.05, next[k][1] + loose),
                        p.z() + p.az() * side, size, Math.atan2(-p.az(), p.ax()) + 0.7 * side * 5 + 0.4 * flutter,
                        0.55 + 1.2 * Noise.at(id, 704 + k) * (1 + p.age()) + 0.4 * flutter, id * 1.3 + 0.8 * p.age() * flutter, id % 3 == 0 ? Motes.PALE : Motes.BLOSSOM);
            }
            double[][] swap = last;
            last = next;
            next = swap;
        }
    }

    /** A falling star flies at the player's back. Its tail is three streaks of light with small stars that come off them. */
    static void stars(TrailPath path, double seconds, int color, Brush solid, Brush glow) {
        int[] c = Motes.bright(color);
        int[] dark = Pix.ramp(color & 0xFFFFFF, 6);
        int[] tones = {dark[1], color, Colors.mix(color, Colors.WHITE, 0.45), Colors.WHITE};
        Point[] way = path.points;
        double[] side = {0, -0.2, 0.2};
        double[] up = {0, -0.12, -0.12};
        double[] length = {0, 0.34, 0.24};
        for (int i = 1; i < way.length; i++) {
            Point o = way[i - 1];
            Point p = way[i];
            double ya = 0.55 + 0.45 * o.wide();
            double yb = 0.55 + 0.45 * p.wide();
            for (int k = 0; k < 3; k++) {
                double wa = Math.max(0, o.wide() - length[k]) / (1 - length[k]) * TrailBands.nose(o, k == 0 ? 0.3 : 0.8);
                double wb = Math.max(0, p.wide() - length[k]) / (1 - length[k]) * TrailBands.nose(p, k == 0 ? 0.3 : 0.8);
                if (wa + wb <= 0) {
                    continue;
                }
                double thick = k == 0 ? 0.15 : 0.05;
                double a = side[k] * Math.sqrt(o.wide());
                double b = side[k] * Math.sqrt(p.wide());
                double ha = ya + up[k] * o.wide();
                double hb = yb + up[k] * p.wide();
                int ca = TrailBands.blend(tones, wa);
                int cb = TrailBands.blend(tones, wb);
                TrailPath.strip(solid, o, a - thick * wa, ha, a + thick * wa, ha, ca, p, b - thick * wb, hb, b + thick * wb, hb,
                        cb);
                TrailPath.strip(solid, o, a, ha - thick * wa, a, ha + thick * wa, ca, p, b, hb - thick * wb, b, hb + thick * wb,
                        cb);
            }
            TrailPath.strip(glow, o, -0.4 * o.wide(), ya, 0.4 * o.wide(), ya, Colors.fade(color, 0.3 * o.wide()), p,
                    -0.4 * p.wide(), yb, 0.4 * p.wide(), yb, Colors.fade(color, 0.3 * p.wide()));
            if (path.holds(i, 1)) {
                scattered(p, yb, seconds, c, color, solid, glow);
            }
        }
        if (path.head > 0.01) {
            int at = way.length - 1;
            while (at > 0 && way[at].ahead() < 0.42) {
                at--;
            }
            // Between two points, so it glides along instead of hopping from one to the next.
            Point a = way[at];
            Point b = way[Math.min(way.length - 1, at + 1)];
            double t = Math.clamp((a.ahead() - 0.42) / Math.max(1e-6, a.ahead() - b.ahead()), 0, 1);
            double x = Scene.lerp(a.x(), b.x(), t);
            double y = Scene.lerp(a.y() + 0.45 * a.wide(), b.y() + 0.45 * b.wide(), t) + 0.55;
            double z = Scene.lerp(a.z(), b.z(), t);
            STAR.draw(solid, x, y, z, 0.075 * path.head, seconds * 1.7, 0, seconds * 3, c);
            glow.billboard(Atlas.Sprite.GLOW, x, y, z, 0.6 * path.head, 0, Colors.fade(color, 0.4));
        }
    }

    private static void scattered(Point p, double high, double seconds, int[] c, int color, Brush solid, Brush glow) {
        int id = (int) Math.rint(p.number());
        double born = TrailBands.nose(p, 0.8);
        double loose = Scene.out(p.age(), 0, 1);
        double shrink = Math.min(1, p.wide() * 2.2) * born;
        for (int k = 0; k < 2; k++) {
            double way = (k == 0 ? 1 : -1) * (id % 2 == 0 ? 1 : -1);
            double side = way * (0.12 + (0.2 + 0.3 * Noise.at(id, 710 + k)) * loose);
            double y = high + (Noise.at(id, 712 + k) - 0.4) * 1.1 * loose - 0.25 * p.age() * p.age();
            double x = p.x() + p.ax() * side;
            double z = p.z() + p.az() * side;
            if (k == 0 && id % 4 == 0) {
                STAR.draw(solid, x, p.y() + y, z, 0.038 * shrink, seconds * 2.4 + id, 0, 0.6 * Math.sin(seconds * 2 + id), c);
                glow.billboard(Atlas.Sprite.GLOW, x, p.y() + y, z, 0.34 * shrink, 0, Colors.fade(color, 0.35));
            } else {
                double wink = 0.6 + 0.4 * Math.sin(seconds * 9 + id * 1.7 + k * 2);
                glint(solid, x, p.y() + y, z, 0.085 * shrink * wink, c[2 + (id + k & 1)]);
            }
        }
    }

    /** A thin cross that faces the viewer: two long quads. */
    private static void glint(Brush b, double x, double y, double z, double size, int argb) {
        b.streak(b.plain, x, y, z, size, size * 0.2, argb);
        b.streak(b.plain, x, y, z, size * 0.2, size, argb);
    }

    /** A solid body of blocks follows the player. It wears away from the outside, and what lets go falls and shrinks. */
    static void pixels(TrailPath path, int color, Brush solid, Brush glow) {
        int[] c = Motes.painted(color);
        for (int i = 0; i < path.points.length; i++) {
            if (!path.holds(i, 2)) {
                continue;
            }
            Point p = path.points[i];
            int id = (int) Math.rint(p.number() * 2);
            for (int k = id & 1; k < BLOCKS.length; k += 2) {
                double[] block = BLOCKS[k];
                double hold = block[2] * (0.72 + 0.28 * Noise.at(id, 720 + k));
                double lost = Math.max(0, 1 - p.wide() - hold * 0.62);
                // The size goes down in clear steps, but each step is quick and not a jump.
                double left = Math.clamp(1 - lost / 0.36, 0, 1) * 4;
                double stairs = (Math.floor(left) + Scene.ease(left - Math.floor(left), 0, 0.45)) / 4;
                double size = 0.27 * Math.min(stairs, 1) * Math.min(1, p.wide() * 6) * TrailBands.nose(p, 0.7);
                double side = block[0] * (1 + lost * 1.6) * (0.4 + 0.6 * TrailBands.nose(p, 0.9));
                double high = Math.max(size / 2 + 0.01, block[1] - 2.2 * lost * lost - 0.1 * p.age());
                int tone = Math.clamp((int) (0.7 + 3.2 * p.wide() + 1.7 * (Noise.at(id, 730 + k) - 0.4)), 1, 5);
                cube(solid, p, side, high, size, c, tone);
                if (tone >= 4) {
                    glow.billboard(Atlas.Sprite.GLOW, p.x() + p.ax() * side, p.y() + high, p.z() + p.az() * side, size * 1.6, 0,
                            Colors.fade(color, 0.3));
                }
            }
        }
    }

    /** Turned along the way, so that neighbours fit together. The top is lighter and the bottom darker. */
    private static void cube(Brush b, Point p, double side, double high, double size, int[] c, int tone) {
        if (size < 0.004) {
            return;
        }
        double h = size / 2;
        double x = p.x() + p.ax() * side;
        double y = p.y() + high;
        double z = p.z() + p.az() * side;
        for (int axis = 0; axis < 3; axis++) {
            for (int way = -1; way <= 1; way += 2) {
                int argb = c[axis == 1 ? Math.clamp(tone + way, 0, 5) : tone];
                for (int corner = 0; corner < 4; corner++) {
                    double q = corner == 0 || corner == 3 ? -h : h;
                    double r = (corner < 2 ? -h : h) * way;
                    double n = way * h;
                    double u = axis == 0 ? n : axis == 1 ? r : q;
                    double v = axis == 1 ? n : axis == 2 ? r : q;
                    double w = axis == 2 ? n : axis == 0 ? r : q;
                    b.point(b.plain, x + p.ax() * u - p.az() * w, y + v, z + p.az() * u + p.ax() * w, 0.5, 0.5, argb);
                }
            }
        }
    }

    /** A satin ribbon that turns slowly, with hearts tied to it on both sides like charms. */
    static void hearts(TrailPath path, double seconds, Brush solid, Brush glow) {
        Point[] way = path.points;
        double[] last = null;
        for (int i = 0; i < way.length; i++) {
            Point p = way[i];
            double nose = TrailBands.nose(p, 0.9);
            double turn = p.number() * 0.34 + seconds * 1.6;
            double wave = 0.13 * Math.sin(p.number() * 0.45 - seconds * 3) * Math.min(1, p.ahead() / 1.5);
            double half = 0.2 * Math.pow(p.wide(), 0.7) * nose;
            double[] now = {wave, 0.55 + 0.4 * p.wide() + wave * 0.6, Math.cos(turn) * half, Math.sin(turn) * half};
            if (i > 0) {
                Point o = way[i - 1];
                // A light seam on each edge and a fold in the middle.
                double[] from = {-1, -0.72, 0, 0.72};
                double[] to = {-0.72, 0, 0.72, 1};
                for (int k = 0; k < 4; k++) {
                    int argb = SATIN[k == 0 || k == 3 ? 4 : k == 1 ? 2 : 1];
                    TrailPath.strip(solid, o, last[0] + last[2] * from[k], last[1] + last[3] * from[k], last[0] + last[2] * to[k],
                            last[1] + last[3] * to[k], argb, p, now[0] + now[2] * from[k], now[1] + now[3] * from[k],
                            now[0] + now[2] * to[k], now[1] + now[3] * to[k], argb);
                }
            }
            last = now;
            if (!path.holds(i, 1)) {
                continue;
            }
            int id = (int) Math.rint(p.number());
            double side = id % 2 == 0 ? 1 : -1;
            double born = TrailBands.nose(p, 1);
            if (id % 3 == 0) {
                // A beat runs along the ribbon from the player to its end.
                double beat = 1 + 0.18 * Math.pow(Math.max(0, Math.sin(p.number() * 0.4 + seconds * 7)), 3);
                double across = side * (0.24 + 0.16 * p.age()) + now[0];
                double y = p.y() + now[1] + 0.14 + 0.3 * p.age() * Noise.at(id, 740);
                double size = (0.04 + 0.012 * Noise.at(id, 741)) * Math.min(1, p.wide() * 2) * born * beat;
                double x = p.x() + p.ax() * across;
                double z = p.z() + p.az() * across;
                Motes.SMALL_HEART.draw(solid, x, y, z, size, Math.atan2(-p.az(), p.ax()) + side * 0.8
                        + 0.4 * Math.sin(seconds * 2 + id), 0,
                        0.25 * Math.sin(seconds * 3 + id), Motes.ROSE);
                glow.billboard(Atlas.Sprite.GLOW, x, y, z, size * 8, 0, Colors.fade(Motes.ROSE[2], 0.3));
            } else {
                double across = -side * (0.15 + 0.35 * Noise.at(id, 742) * p.age()) + now[0];
                TrailBands.dot(solid, glow, p.x() + p.ax() * across, p.y() + now[1] + 0.1 + 0.5 * p.age() * Noise.at(id, 743),
                        p.z() + p.az() * across, 0.024 * Math.sqrt(p.wide()) * born, Motes.ROSE[3 + id % 2]);
            }
        }
    }
}
