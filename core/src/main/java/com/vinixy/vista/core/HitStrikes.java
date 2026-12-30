package com.vinixy.vista.core;

import com.vinixy.vista.core.Motes.Speck;
import java.util.Arrays;

/**
 * The hard hits: sparks, cuts, lightning, fire, blood, sound, crystal, comic and void. Their large shapes are painted on a
 * grid of pixels that stands in front of the target, so they keep one clear outline and need few quads. Places are the
 * same as in HitEffects.
 */
final class HitStrikes {
    private static final double PIXEL = 0.045;

    private static final int[] BLOOD = {0xFF3A0612, 0xFF6A0A18, 0xFF9C1220, 0xFFCF2230, 0xFFF25A56, 0xFFFFB0A0};
    private static final int[] VOID = {0xFF0A0414, 0xFF2A0E4C, 0xFF5A1E9A, 0xFF9A3CE8, 0xFFD884FF, 0xFFFFE4FF};
    private static final int[] VOLT = {0xFF1E3C9A, 0xFF3F86F0, 0xFF8FD0FF, 0xFFFFE65A, 0xFFFFFBD0, 0xFFFFFFFF};
    private static final int[] SOUND = {0xFF0A3A50, 0xFF14708A, 0xFF24B0C0, 0xFF6CECE6, 0xFFD2FFFA};
    private static final int[] COMIC = {0xFF1A1020, 0xFFD8262C, 0xFFFF8A1E, 0xFFFFD22E, 0xFFFFF6C8, 0xFFF0323A, 0xFFA8142A};

    private static final Speck STAR = Speck.outlined(0, 0,
            "....4....",
            "...444...",
            "...443...",
            "544433332",
            ".5443332.",
            "..44332..",
            "..43332..",
            ".433.322.",
            ".33...22.");
    private static final Speck CRYSTAL = new Speck(1.2,
            "..5..",
            "..5..",
            ".542.",
            ".542.",
            "55421",
            "54321",
            "54321",
            ".431.",
            ".431.",
            ".321.",
            "..2..",
            "..1..");
    private static final Speck[] SPLINTERS = {
        new Speck(0, ".5.", ".52", "542", "542", "431", ".31", ".1."),
        new Speck(0, "55...", "5544.", "54432", ".4321", "..21."),
        new Speck(0, "..5", ".54", "543", "432", "31.", "1..")};

    private static final String[] MARK = {"111", "111", "111", "111", ".1.", "...", "111", "111"};
    private static final String[][] SHOUTS = {
        shout(new String[] {"11111.", "111111", "11..11", "11..11", "111111", "11111.", "11....", "11...."},
                new String[] {".1111.", "111111", "11..11", "11..11", "11..11", "11..11", "111111", ".1111."},
                new String[] {"11...11", "11...11", "11...11", "11.1.11", "1111111", "1111111", "111.111", ".1...1."}),
        shout(new String[] {"11111.", "111111", "11..11", "11111.", "111111", "11..11", "111111", "11111."},
                new String[] {"..11..", ".1111.", ".1111.", "11..11", "11..11", "111111", "111111", "11..11"},
                new String[] {"11...11", "111.111", "1111111", "1111111", "11.1.11", "11...11", "11...11", "11...11"}),
        shout(new String[] {"111111", "111111", "...11.", "..111.", ".111..", ".11...", "111111", "111111"},
                new String[] {"..11..", ".1111.", ".1111.", "11..11", "11..11", "111111", "111111", "11..11"},
                new String[] {"11111.", "111111", "11..11", "11..11", "111111", "11111.", "11....", "11...."})};
    private static final Speck[] WORDS = new Speck[SHOUTS.length];
    /** What lies behind each word like the shadow of a sticker. */
    private static final Speck[] SHADOWS = new Speck[SHOUTS.length];

    static {
        for (int i = 0; i < SHOUTS.length; i++) {
            WORDS[i] = Speck.outlined(0, 0, SHOUTS[i]);
            String[] plain = new String[SHOUTS[i].length];
            for (int y = 0; y < plain.length; y++) {
                plain[y] = SHOUTS[i][y].replaceAll("[0-9]", "0");
            }
            SHADOWS[i] = Speck.outlined(0, 0, plain);
        }
    }

    private HitStrikes() {
    }

    // ---- the grid

    /** Says which tone a pixel gets, or -1 to leave it as it is. */
    @FunctionalInterface
    private interface Shade {
        int at(double x, double y);
    }

    /** A picture in front of the target, as wide as a swing reaches and from the floor to above the head. */
    private static final class Grid {
        private static final int WIDE = 60;
        private static final int HIGH = 64;
        private static final double LEFT = -WIDE / 2 * PIXEL;
        private static final double LOW = -0.9;

        private final byte[] tones = new byte[WIDE * HIGH];

        Grid() {
            Arrays.fill(tones, (byte) -1);
        }

        private int get(int i, int j) {
            return i < 0 || j < 0 || i >= WIDE || j >= HIGH ? -1 : tones[j * WIDE + i];
        }

        /** Paints every pixel within reach of a place. */
        void fill(double x, double y, double reach, Shade shade) {
            int i1 = Math.min(WIDE - 1, column(x + reach));
            int j1 = Math.min(HIGH - 1, row(y + reach));
            for (int j = Math.max(0, row(y - reach)); j <= j1; j++) {
                for (int i = Math.max(0, column(x - reach)); i <= i1; i++) {
                    int tone = shade.at(LEFT + (i + 0.5) * PIXEL - x, LOW + (j + 0.5) * PIXEL - y);
                    if (tone >= 0) {
                        tones[j * WIDE + i] = (byte) tone;
                    }
                }
            }
        }

        private static int column(double x) {
            return (int) Math.floor((x - LEFT) / PIXEL);
        }

        private static int row(double y) {
            return (int) Math.floor((y - LOW) / PIXEL);
        }

        /** A round stroke that changes its radius on the way. */
        void stroke(double x0, double y0, double r0, double x1, double y1, double r1, int tone) {
            double most = Math.max(r0, r1);
            // Thinner than this and a slanted line would fall apart.
            double least = PIXEL * 0.56;
            double pad = Math.max(most, least);
            double dx = x1 - x0;
            double dy = y1 - y0;
            double square = Math.max(1e-9, dx * dx + dy * dy);
            int iEnd = Math.min(WIDE - 1, column(Math.max(x0, x1) + pad));
            int jEnd = Math.min(HIGH - 1, row(Math.max(y0, y1) + pad));
            for (int j = Math.max(0, row(Math.min(y0, y1) - pad)); j <= jEnd; j++) {
                for (int i = Math.max(0, column(Math.min(x0, x1) - pad)); i <= iEnd; i++) {
                    double px = LEFT + (i + 0.5) * PIXEL - x0;
                    double py = LOW + (j + 0.5) * PIXEL - y0;
                    double u = Math.clamp((px * dx + py * dy) / square, 0, 1);
                    double ox = px - dx * u;
                    double oy = py - dy * u;
                    double reach = Math.max(least, r0 + (r1 - r0) * u);
                    if (ox * ox + oy * oy <= reach * reach) {
                        tones[j * WIDE + i] = (byte) tone;
                    }
                }
            }
        }

        void dot(double x, double y, double radius, int tone) {
            stroke(x, y, radius, x, y, radius, tone);
        }

        /** A star with four points and hollow sides, white in the middle. */
        void star(double x, double y, double length, double wide, double angle, int... inside) {
            double c = Math.cos(angle);
            double n = Math.sin(angle);
            fill(x, y, Math.max(length, wide), (px, py) -> {
                double d = Math.sqrt(Math.abs(px * c + py * n) / length) + Math.sqrt(Math.abs(py * c - px * n) / wide);
                return d > 1.06 ? -1 : inside[Math.min(inside.length - 1, (int) (d * inside.length / 1.07))];
            });
        }

        /** Draws a line of one tone around everything, which keeps it readable in front of anything. */
        void rim(int tone) {
            for (int at = 0; at < tones.length; at++) {
                int i = at % WIDE;
                int j = at / WIDE;
                if (tones[at] == -1 && (get(i - 1, j) >= 0 || get(i + 1, j) >= 0 || get(i, j - 1) >= 0
                        || get(i, j + 1) >= 0)) {
                    tones[at] = -2;
                }
            }
            for (int at = 0; at < tones.length; at++) {
                if (tones[at] == -2) {
                    tones[at] = (byte) tone;
                }
            }
        }

        /** Light from the upper left on everything of tone body that lies next to the rim. */
        void gleam(int body, int rim, int lit) {
            for (int j = 0; j < HIGH; j++) {
                for (int i = 0; i < WIDE; i++) {
                    if (get(i, j) == body && get(i, j + 1) == rim && get(i + 1, j) >= 0 && get(i + 1, j) != rim) {
                        tones[j * WIDE + i] = (byte) lit;
                    }
                }
            }
        }

        /**
         * Neighbours of one tone share a quad. The sides bend back around the target. Tones whose bit is set in shining give
         * light of their own, so they stay white hot at night. This uses the picture up.
         */
        void draw(Scene s, double z, double bend, int shining, int... palette) {
            for (int j = 0; j < HIGH; j++) {
                for (int i = 0; i < WIDE; i++) {
                    int tone = tones[j * WIDE + i];
                    if (tone < 0) {
                        continue;
                    }
                    int right = i + 1;
                    while (right < WIDE && tones[j * WIDE + right] == tone) {
                        right++;
                    }
                    int top = j + 1;
                    while (top < HIGH && same(top, i, right, tone)) {
                        top++;
                    }
                    for (int k = j; k < top; k++) {
                        Arrays.fill(tones, k * WIDE + i, k * WIDE + right, (byte) -1);
                    }
                    double x0 = LEFT + i * PIXEL;
                    double x1 = LEFT + right * PIXEL;
                    double y0 = LOW + j * PIXEL;
                    double y1 = LOW + top * PIXEL;
                    double z0 = z - bend * x0 * x0;
                    double z1 = z - bend * x1 * x1;
                    quad(s.solid, x0, y0, z0, x1, y1, z1, palette[tone]);
                    if ((shining >> tone & 1) != 0) {
                        quad(s.glow, x0, y0, z0 + 0.004, x1, y1, z1 + 0.004, Colors.fade(palette[tone], 0.35));
                    }
                }
            }
        }

        private static void quad(Brush brush, double x0, double y0, double z0, double x1, double y1, double z1, int argb) {
            brush.point(brush.plain, x0, y1, z0, 0.5, 0.5, argb);
            brush.point(brush.plain, x0, y0, z0, 0.5, 0.5, argb);
            brush.point(brush.plain, x1, y0, z1, 0.5, 0.5, argb);
            brush.point(brush.plain, x1, y1, z1, 0.5, 0.5, argb);
        }

        private boolean same(int j, int from, int to, int tone) {
            for (int i = from; i < to; i++) {
                if (tones[j * WIDE + i] != tone) {
                    return false;
                }
            }
            return true;
        }
    }

    // ---- shared pieces

    private static double front(Scene s) {
        return s.width + 0.2;
    }

    private static double floor(Scene s) {
        return -s.height / 2;
    }

    /** No two hits land on exactly the same spot. */
    private static double hitX(Scene s) {
        return s.rnd(0, 600, -0.1, 0.1);
    }

    private static double hitY(Scene s) {
        return s.rnd(1, 600, 0.02, 0.24);
    }

    private static double side(Scene s) {
        return s.rnd(2, 600) > 0.5 ? 1 : -1;
    }

    /** How far something has come that the air slows down. */
    private static double far(double t, double speed, double drag) {
        return speed * (1 - Math.exp(-drag * Math.max(0, t))) / drag;
    }

    private static double fall(double t, double pull) {
        double own = Math.max(0, t);
        return pull * own * own / 2;
    }

    /** When something thrown up from y with this speed touches the floor. */
    private static double landing(Scene s, double y, double up, double pull) {
        return (up + Math.sqrt(up * up + 2 * pull * Math.max(0, y - floor(s)))) / pull;
    }

    /** A flat line on the floor. */
    private static void crack(Brush brush, double x0, double z0, double x1, double z1, double y, double thick, int argb) {
        double length = Math.hypot(x1 - x0, z1 - z0);
        if (length < 1e-6 || thick <= 0) {
            return;
        }
        double rx = (z1 - z0) / length * thick / 2;
        double rz = (x0 - x1) / length * thick / 2;
        brush.point(brush.plain, x0 - rx, y, z0 - rz, 0.5, 0.5, argb);
        brush.point(brush.plain, x1 - rx, y, z1 - rz, 0.5, 0.5, argb);
        brush.point(brush.plain, x1 + rx, y, z1 + rz, 0.5, 0.5, argb);
        brush.point(brush.plain, x0 + rx, y, z0 + rz, 0.5, 0.5, argb);
    }

    // ---- the effects

    /** Metal on metal: a hard flash, then one fan of hot streaks to the side the blow went, which bends down and cools. */
    static void sparks(Scene s, double t) {
        double x = hitX(s);
        double y = hitY(s);
        double z = front(s);
        double side = side(s);
        double aim = s.rnd(1, 30, -0.1, 0.7);
        int[] c = HitEffects.tones(s.color);
        Grid g = new Grid();
        for (int i = 0; i < 20; i++) {
            double life = i < 6 ? s.rnd(i, 31, 0.42, 0.6) : s.rnd(i, 31, 0.22, 0.44);
            if (t >= life) {
                continue;
            }
            boolean back = i % 7 == 6;
            boolean big = i < 6;
            double angle = aim + (big ? (i - 2.5) * 0.2 + 0.14 * s.rnd(i, 32) : (s.rnd(i, 32) - s.rnd(i, 33)) * 1.1);
            double speed = big ? s.rnd(i, 34, 9, 14) : s.rnd(i, 34, 4, 11);
            double way = back ? -0.5 * side : side;
            double vx = Math.cos(angle) * speed * way;
            double vy = Math.sin(angle) * speed + 0.6;
            double age = t / life;
            double thick = (big ? 0.058 : 0.03) * (1 - age * age);
            // The tail is where the spark was a moment ago, and it is colder than the head.
            for (int k = 3; k >= 1; k--) {
                double from = t - 0.042 * k;
                double to = from + 0.042;
                int tone = Math.min(4, (int) (age * 3.4) + k - (big ? 1 : 0));
                g.stroke(x + far(from, vx, 9), y + far(from, vy, 9) - fall(from, 6), thick * (1 - k * 0.32),
                        x + far(to, vx, 9), y + far(to, vy, 9) - fall(to, 6), thick * (1.32 - k * 0.32), tone);
            }
        }
        if (t < 0.12) {
            double power = 1 - Scene.ease(t, 0.04, 0.08);
            g.star(x, y, 0.78 * Scene.out(t, -0.03, 0.08), 0.42 * power, side * (aim + 1.25), 0, 0, 1, 2, 3);
            s.light(Atlas.Sprite.GLOW, x, y, z + 0.02, 0.6, 0, Colors.fade(s.color, 0.45 * power));
        }
        g.draw(s, z, 0.25, 0b111, c);
        for (int i = 0; i < 5; i++) {
            double vx = side * s.rnd(i, 35, 0.6, 2.4);
            double vy = s.rnd(i, 36, 0.8, 2.6);
            double land = landing(s, y, vy, 15);
            double hop = Math.clamp(t - land, 0, 0.2);
            double high = t < land ? y + vy * t - fall(t, 15) : floor(s) + hop * (0.2 - hop) * 9;
            HitEffects.hot(s, x + vx * Math.min(t, land + 0.08), Math.max(floor(s) + 0.03, high), z - 0.1 * i,
                    0.06 * (1 - Scene.ease(t, 0.44, 0.2)), t * 9 + i, t * 7, c[1 + i % 3]);
        }
    }

    /** One wide cut with a thin echo inside. Behind its edge it breaks up into long streaks. */
    static void slash(Scene s, double t) {
        double x = hitX(s);
        double y = hitY(s);
        double z = front(s);
        int way = side(s) > 0 ? 1 : -1;
        double base = s.rnd(1, 40, -0.9, 0.9) + (s.rnd(2, 40) > 0.5 ? Math.PI : 0);
        int[] c = HitEffects.tones(s.color);
        double r = 1.02;
        double half = 1.4;
        double head = Scene.out(t, -0.02, 0.13);
        double tail = Scene.ease(t, 0.07, 0.3);
        double thick = 0.36 * (1 - 0.45 * tail);
        double cx = x - Math.cos(base) * r * 0.5;
        double cy = y - Math.sin(base) * r * 0.5;
        Grid g = new Grid();
        if (tail < 1) {
            g.fill(cx, cy, r, (px, py) -> {
                double far = Math.sqrt(px * px + py * py);
                if (far > r || far < r - thick * 1.1) {
                    return -1;
                }
                double off = Math.IEEEremainder(Math.atan2(py, px) - base, Math.TAU) / half * way;
                if (off * off >= 1) {
                    return -1;
                }
                // The point is behind the middle, so that the cut looks thrown forward.
                double body = Math.pow(1 - off * off, 0.75) * (0.8 + 0.3 * off);
                double depth = (r - far) / (thick * body);
                double u = off / 2 + 0.5;
                int band = (int) (far / PIXEL);
                double worn = tail * 1.35 + (Noise.at(band, 41) - 0.62) * 0.5 * Math.min(1, tail * 5 + 0.15);
                if (depth > 1 || u > head || u < worn) {
                    return -1;
                }
                int tone = depth < 0.14 ? 2 : depth < 0.4 ? 0 : depth < 0.56 ? 1 : depth < 0.72 ? 3 : depth < 0.88 ? 4 : 5;
                return Math.min(5, tone + (u - worn < 0.12 && tail > 0 ? 1 : 0));
            });
        }
        double late = Scene.ease(t, 0.1, 0.2);
        if (t > 0.03 && late < 1) {
            double er = r * 0.7;
            double front = Scene.out(t, 0.03, 0.13);
            g.fill(cx, cy, er, (px, py) -> {
                double far = Math.sqrt(px * px + py * py);
                if (far > er || far < er - 0.13) {
                    return -1;
                }
                double off = Math.IEEEremainder(Math.atan2(py, px) - base, Math.TAU) / 1.05 * way;
                double u = off / 2 + 0.5;
                if (off * off >= 1 || u > front || u < late) {
                    return -1;
                }
                double depth = (er - far) / (0.13 * (1 - 0.5 * late) * Math.pow(1 - off * off, 0.7));
                return depth > 1 ? -1 : depth < 0.5 ? 1 : 3;
            });
        }
        for (int i = 0; i < 9; i++) {
            // Thrown off along the way the edge moves, mostly near its end.
            double u = s.rnd(i, 42, 0.45, 1);
            double own = t - 0.1 * u;
            double life = s.rnd(i, 43, 0.22, 0.42);
            if (own < 0 || own > life) {
                continue;
            }
            double angle = base + (u * 2 - 1) * half * way;
            double speed = s.rnd(i, 44, 2, 5);
            double vx = -Math.sin(angle) * way * speed + Math.cos(angle);
            double vy = Math.cos(angle) * way * speed + Math.sin(angle);
            double sx = cx + Math.cos(angle) * r * 0.92;
            double sy = cy + Math.sin(angle) * r * 0.92;
            double back = own - 0.035;
            g.stroke(sx + far(back, vx, 7), sy + far(back, vy, 7) - fall(back, 6), 0,
                    sx + far(own, vx, 7), sy + far(own, vy, 7) - fall(own, 6), 0.045 * (1 - own / life),
                    own < life * 0.5 ? 1 : 3);
        }
        g.draw(s, z, 0.3, 0b111, c);
        double shine = Scene.out(t, 0, 0.04) * (1 - Scene.ease(t, 0.08, 0.14));
        s.light(Atlas.Sprite.GLOW, x + Math.cos(base) * 0.4, y + Math.sin(base) * 0.4, z - 0.05, 0.75, 0,
                Colors.fade(s.color, 0.35 * shine));
    }

    /** A bolt comes down in thick steps, flickers twice, and what is left of it crawls over the target and the floor. */
    static void thunder(Scene s, double t) {
        double x = hitX(s);
        double y = hitY(s);
        double z = front(s);
        Grid g = new Grid();
        double strong = t < 0.075 ? 1 : t < 0.12 ? 0.6 : t >= 0.17 && t < 0.215 ? 0.4 : 0;
        int shape = t < 0.075 ? 0 : t < 0.12 ? 1 : 2;
        if (strong > 0) {
            bolt(s, g, shape, x, y, strong);
        }
        for (int i = 0; i < 6; i++) {
            double own = t - 0.09 - i * 0.052;
            if (own >= 0 && own < 0.1) {
                crawl(s, g, i * 11 + (own > 0.05 ? 5 : 0), i % 2 == 0 ? 1 : -1, s.rnd(i, 71, -0.6, 0.55));
            }
        }
        if (t < 0.13) {
            double power = 1 - Scene.ease(t, 0.06, 0.07);
            g.star(x, y, 0.5 * Scene.out(t, -0.02, 0.06), 0.5 * power, 0.5 + shape, 5, 5, 4, 3, 1);
            s.light(Atlas.Sprite.GLOW, x, y, z + 0.02, 0.7, 0, Colors.fade(VOLT[1], 0.5 * power));
        }
        g.draw(s, z, 0.35, 0b111100, VOLT);
        double low = floor(s) + 0.02;
        for (int i = 0; i < 6; i++) {
            double angle = Math.TAU * (i + 0.7 * s.rnd(i, 78)) / 6;
            double px = 0;
            double pz = 0;
            for (int part = 0; part < 4; part++) {
                double grown = Scene.out(t, 0.05 + part * 0.02, 0.04);
                double thick = 0.075 * (1 - part * 0.18) * (1 - Scene.ease(t, 0.2 + part * 0.04, 0.16));
                double turn = angle + (part % 2 == 0 ? 1 : -1) * s.rnd(i * 5 + part, 74, 0.4, 0.85);
                double nx = px + Math.cos(turn) * 0.26 * grown;
                double nz = pz + Math.sin(turn) * 0.26 * grown;
                if (grown > 0) {
                    crack(s.solid, px, pz, nx, nz, low, thick, VOLT[1]);
                    crack(s.solid, px, pz, nx, nz, low + 0.004, thick * 0.45, VOLT[5]);
                }
                px = nx;
                pz = nz;
            }
        }
        for (int i = 0; i < 6; i++) {
            double way = i % 2 == 0 ? 1 : -1;
            double vx = way * s.rnd(i, 75, 1.4, 3);
            double vy = s.rnd(i, 76, 0.6, 3);
            HitEffects.hot(s, x + far(t, vx, 3), Math.max(low, y + vy * t - fall(t, 13)), z - 0.2,
                    0.055 * (1 - Scene.ease(t, 0.26 + 0.03 * i, 0.14)), t * 9, t * 12, VOLT[1 + i % 3]);
        }
    }

    /** Lightning with a dark edge, a blue skin and a white core. Each shape comes from another place above. */
    private static void bolt(Scene s, Grid g, int shape, double x, double y, double strong) {
        int parts = 6;
        double[] px = new double[parts + 1];
        double[] py = new double[parts + 1];
        double lean = s.rnd(shape, 70, -0.55, 0.55);
        double way = s.rnd(shape, 72) > 0.5 ? 1 : -1;
        px[0] = x;
        py[0] = y;
        for (int k = 1; k <= parts; k++) {
            double up = (double) k / parts;
            // Long slants up and short jumps back between them.
            boolean slant = k % 2 == 1;
            px[k] = x + lean * up
                    + way * (slant ? s.rnd(k + shape * 9, 73, 0.12, 0.26) : -s.rnd(k + shape * 9, 73, 0.02, 0.12));
            py[k] = y + (1.68 - y) * (up - (slant ? 0 : 0.045));
        }
        for (int layer = 0; layer < 3; layer++) {
            double grow = (2 - layer) * PIXEL * 0.95;
            int tone = layer == 0 ? 0 : layer == 1 ? 2 : 5;
            for (int k = 0; k < parts; k++) {
                g.stroke(px[k], py[k], (0.03 + 0.007 * k) * strong + grow, px[k + 1], py[k + 1],
                        (0.037 + 0.007 * k) * strong + grow, tone);
            }
            for (int k = 2; k <= 4; k += 2) {
                double out = (k == 2 ? way : -way) * 0.36 * strong;
                double mx = px[k] + out * 0.6;
                double my = py[k] - 0.1;
                g.stroke(px[k], py[k], 0.02 * strong + grow, mx, my, grow, tone);
                if (layer > 0) {
                    g.stroke(mx, my, grow * 0.6, mx + out * 0.55, my - 0.24 * strong, 0, tone);
                }
            }
        }
    }

    /** A short jagged arc that hugs one side of the target. */
    private static void crawl(Scene s, Grid g, int shape, int side, double y) {
        for (int layer = 0; layer < 2; layer++) {
            double px = side * 0.24;
            double py = y;
            for (int part = 1; part <= 4; part++) {
                double nx = side * (0.3 + (part % 2 == 0 ? 0 : 0.2) + 0.12 * s.rnd(shape + part, 77));
                double ny = py + (part % 2 == 0 ? 0.03 : 0.2) + 0.06 * s.rnd(shape + part, 79);
                g.stroke(px, py, layer == 0 ? 0.055 : 0, nx, ny, layer == 0 ? 0.055 : 0, layer == 0 ? 1 : 5);
                px = nx;
                py = ny;
            }
        }
    }

    /** Fire bursts open, licks up on both sides of the target, tears off and ends in embers. */
    static void flames(Scene s, double t) {
        double x = hitX(s);
        double y = hitY(s);
        double z = front(s);
        Grid g = new Grid();
        int tongues = 8;
        double[] thick = {1, 0.78, 0.56, 0.34};
        // All tongues of one heat at once, so that they melt into a single fire.
        for (int heat = 0; heat < 4; heat++) {
            for (int i = 0; i < tongues; i++) {
                double side = i % 2 == 0 ? 1 : -1;
                int place = i / 2;
                double own = t - 0.025 * s.rnd(i, 100);
                double life = s.rnd(i, 101, 0.44, 0.68);
                if (own <= 0 || own >= life) {
                    continue;
                }
                double root = side * (0.13 + 0.2 * place + 0.08 * s.rnd(i, 102));
                double tall = (place == 0 ? 0.42 : place == 3 ? 0.66 : 1.05) * s.rnd(i, 103, 0.75, 1.25);
                double rise = Scene.out(own, 0, 0.17);
                double burn = Scene.ease(own, 0.14, life - 0.14);
                double low = -0.68 + 0.13 * place + 0.85 * burn;
                double wide = (0.17 - 0.012 * place) * (1 - burn * burn) * Math.min(1, own * 14);
                double bx = 0;
                double by = 0;
                double br = 0;
                int steps = 7;
                for (int k = 0; k <= steps; k++) {
                    double u = (double) k / steps;
                    double px = root + side * (s.rnd(i, 109, -0.02, 0.24) * u + 0.2 * burn)
                            + 0.11 * u * Math.sin(u * 5.5 - t * 17 + i * 2);
                    double py = low + u * tall * rise * (1 - 0.72 * burn);
                    double pr = wide * thick[heat] * (u < 0.18 ? 0.75 + 1.4 * u : Math.pow(1 - (u - 0.18) / 0.82, 0.8));
                    if (k > 0 && u < 1.02 - heat * 0.2 && pr + br > PIXEL * 0.5) {
                        g.stroke(bx, by, br, px, py, pr, heat + 1);
                    }
                    bx = px;
                    by = py;
                    br = pr;
                }
            }
        }
        if (t < 0.13) {
            double ball = 0.34 * Scene.out(t, -0.02, 0.07) * (1 - Scene.ease(t, 0.06, 0.07));
            for (int k = 0; k < 7; k++) {
                double angle = Math.TAU * (k + 0.6 * s.rnd(k, 104)) / 7;
                g.stroke(x, y, ball * 0.5, x + Math.cos(angle) * ball * 1.45, y + Math.sin(angle) * ball * 1.45, 0, 2);
            }
            g.dot(x, y, ball * 0.72, 3);
            g.dot(x, y, ball * 0.45, 5);
        }
        for (int i = 0; i < 12; i++) {
            double life = s.rnd(i, 105, 0.4, 0.78);
            double own = t - 0.06 * s.rnd(i, 108);
            if (own < 0 || own > life) {
                continue;
            }
            double side = i % 2 == 0 ? 1 : -1;
            double px = x + side * (0.2 + far(own, s.rnd(i, 106, 1, 4.4), 5)) + 0.05 * Math.sin(own * 13 + i);
            double py = y - 0.2 + far(own, s.rnd(i, 107, 0, 4), 4) + 0.7 * own * own;
            double left = 1 - own / life;
            g.dot(px, py, 0.05 * left, left > 0.6 ? 4 : left > 0.35 ? 3 : 2);
        }
        g.rim(0);
        g.draw(s, z, 0.45, 0b111000, Motes.FIRE);
        double warm = Scene.out(t, 0, 0.08) * (1 - Scene.ease(t, 0.2, 0.35));
        for (int i = -1; i <= 1; i += 2) {
            s.light(Atlas.Sprite.GLOW, i * 0.5, -0.25 + 0.5 * t, z - 0.15, 0.75, 0, Colors.fade(Motes.FIRE[2], 0.4 * warm));
        }
    }

    /** The wound splashes open, throws long strings of blood to one side that tear into drops, and they blot the floor. */
    static void blood(Scene s, double t) {
        double x = hitX(s);
        double y = hitY(s);
        double z = front(s);
        double side = side(s);
        double left = 1 - Scene.ease(t, 0.58, 0.21);
        if (left <= 0) {
            return;
        }
        Grid g = new Grid();
        double open = Scene.out(t, -0.02, 0.07) * (1 - Scene.ease(t, 0.09, 0.1));
        if (open > 0) {
            for (int i = 0; i < 9; i++) {
                double angle = Math.TAU * (i + 0.7 * s.rnd(i, 61)) / 9;
                double reach = s.rnd(i, 62, 0.2, 0.42) * (1 + 0.45 * side * Math.cos(angle)) * Scene.out(t, -0.02, 0.09);
                double ex = x + Math.cos(angle) * reach;
                double ey = y + Math.sin(angle) * reach;
                g.stroke(x, y, 0.1 * open, ex, ey, 0.026 * open, 3);
                g.dot(ex, ey, 0.05 * open, 3);
            }
            g.dot(x, y, 0.18 * open, 3);
        }
        int strings = 5;
        int beads = 8;
        for (int i = 0; i < strings; i++) {
            double way = i == strings - 1 ? -side * 0.8 : side;
            double angle = i == strings - 1 ? 0.5 : s.rnd(i, 63, -0.1, 0.25) + i * 0.33;
            double bx = 0;
            double by = 0;
            double br = 0;
            boolean near = false;
            for (int k = 0; k < beads; k++) {
                // Later drops of a string are slower, so it stretches until it tears.
                double own = t - k * 0.006;
                double speed = s.rnd(i, 64, 3.2, 4.4) * (1 - 0.115 * k) * (0.92 + 0.16 * s.rnd(i * 9 + k, 65));
                double turn = angle + 0.09 * k * (s.rnd(i, 68) - 0.3);
                double vx = Math.cos(turn) * speed * 0.62 * way;
                double vy = Math.sin(turn) * speed + 0.8;
                double size = (k == 0 ? 0.078 : k % 3 == 0 ? 0.058 : s.rnd(i * 9 + k, 66, 0.018, 0.036)) * left;
                double land = landing(s, y, vy, 14);
                if (own <= 0) {
                    near = false;
                    continue;
                }
                double px = x + vx * Math.min(own, land);
                if (own >= land) {
                    near = false;
                    double wide = size * (1.6 + 1.6 * Scene.out(own, land, 0.1));
                    double low = floor(s) + 0.008 + 0.0006 * (i * beads + k);
                    double pz = z - 0.35 + 0.5 * s.rnd(i * 9 + k, 67);
                    int tone = 1 + (i + k) % 3;
                    crack(s.solid, px - wide, pz, px + wide, pz, low, wide * 1.1, BLOOD[tone]);
                    crack(s.solid, px - wide * 0.55, pz, px + wide * 0.55, pz, low + 0.0003, wide * 1.8, BLOOD[tone]);
                    crack(s.solid, px - wide * 0.6, pz - wide * 0.3, px, pz - wide * 0.3, low + 0.026, wide * 0.25,
                            BLOOD[4]);
                    continue;
                }
                double py = y + vy * own - fall(own, 14);
                if (near && Math.hypot(px - bx, py - by) < 0.115) {
                    g.stroke(bx, by, br * 0.45, px, py, size * 0.45, 3);
                }
                g.dot(px, py, size, 3);
                bx = px;
                by = py;
                br = size;
                near = true;
            }
        }
        g.gleam(3, -1, 4);
        g.rim(1);
        g.draw(s, z, 0.2, 0, BLOOD);
    }

    /** Sound breaks out to both sides in bent waves, the first one the heaviest. */
    static void sonic(Scene s, double t) {
        double x = hitX(s);
        double y = hitY(s);
        double z = front(s);
        double axis = s.rnd(1, 163, -0.6, 0.6);
        Grid g = new Grid();
        for (int k = 2; k >= 0; k--) {
            double p = (t - k * 0.085) / 0.44;
            if (p <= 0 || p >= 1) {
                continue;
            }
            double r = Scene.lerp(0.14, 1.08 - 0.1 * k, Scene.out(p, 0, 1));
            double span = Scene.lerp(1.25, 0.95, p) * (1 - p * p * p);
            double thick = Math.max(PIXEL * 1.5, (k == 0 ? 0.27 : 0.17) * Math.pow(1 - p, 0.7));
            double shake = 0.03 * (1 - p);
            int cool = p < 0.35 ? 0 : p < 0.75 ? 1 : 2;
            g.fill(x, y, r + shake, (px, py) -> {
                double far = Math.sqrt(px * px + py * py);
                if (far > r + shake || far < r - shake - thick) {
                    return -1;
                }
                double off = Math.IEEEremainder(Math.atan2(py, px) - axis, Math.PI) / span;
                if (off * off >= 1) {
                    return -1;
                }
                double edge = r + shake * Math.sin(off * 11 + t * 75);
                double depth = (edge - far) / Math.max(PIXEL * 1.05, thick * Math.pow(1 - off * off, 0.7));
                if (!(depth >= 0 && depth <= 1)) {
                    return -1;
                }
                int tone = depth < 0.4 ? 4 : depth < 0.65 ? 3 : depth < 0.85 ? 2 : 1;
                return Math.max(1, tone - cool);
            });
        }
        if (t < 0.11) {
            double ring = 0.42 * Scene.out(t, -0.02, 0.12);
            double thick = 0.13 * (1 - t / 0.11);
            g.fill(x, y, ring, (px, py) -> {
                double far = Math.hypot(px, py);
                return far > ring || far < ring - thick ? -1 : far > ring - thick * 0.6 ? 4 : 3;
            });
        }
        for (int i = 0; i < 8; i++) {
            double own = (t - s.rnd(i, 164, 0.1, 0.24)) / 0.34;
            if (own <= 0 || own >= 1) {
                continue;
            }
            // Dashes ride in front of the waves.
            double angle = axis + (i % 2 == 0 ? 0 : Math.PI) + s.rnd(i, 165, -0.7, 0.7);
            double near = 0.75 + 0.4 * Scene.out(own, 0, 1);
            double to = near + s.rnd(i, 166, 0.05, 0.14) * Math.sin(Math.PI * own);
            g.stroke(x + Math.cos(angle) * near, y + Math.sin(angle) * near, 0, x + Math.cos(angle) * to,
                    y + Math.sin(angle) * to, 0, own < 0.5 ? 3 : 2);
        }
        g.draw(s, z, 0.35, 0b11000, SOUND);
        double shine = 1 - Scene.ease(t, 0.05, 0.2);
        s.light(Atlas.Sprite.GLOW, x, y, z - 0.05, 0.4 + 1.6 * t, 0, Colors.fade(SOUND[2], 0.35 * shine));
    }

    /** Crystal shoots out of the hit in long spikes, breaks, and the pieces fly on, fall and lie glinting. */
    static void shards(Scene s, double t) {
        double x = hitX(s);
        double y = hitY(s);
        double z = front(s);
        int[] ramp = Pix.ramp(s.color & 0xFFFFFF, 6);
        int[] c = {ramp[0], ramp[2], s.color, Colors.mix(s.color, Colors.WHITE, 0.4),
            Colors.mix(s.color, Colors.WHITE, 0.75), Colors.WHITE};
        double crack = 0.13;
        int spikes = 8;
        Grid g = new Grid();
        for (int n = 0; n < spikes; n++) {
            // The short ones first, so that the long ones lie on top.
            int i = spikes - 1 - n;
            double angle = spike(s, i, spikes);
            double grown = Scene.out(t, -0.015 + 0.004 * i, 0.07);
            double gone = Scene.ease(t, crack, 0.06);
            double length = (i < 3 ? s.rnd(i, 171, 0.8, 1) : s.rnd(i, 171, 0.36, 0.58)) * grown;
            double half = (i < 3 ? 0.13 : 0.085) * (1 - gone);
            if (t < crack + 0.06 && length > 0) {
                double cos = Math.cos(angle);
                double sin = Math.sin(angle);
                g.fill(x, y, length, (px, py) -> {
                    double u = (px * cos + py * sin) / length;
                    double wide = half * (u < 0.35 ? 0.35 + u * 1.86 : (1 - u) / 0.65);
                    double v = (py * cos - px * sin) * (cos > 0 ? 1 : -1) / Math.max(PIXEL * 0.5, wide);
                    if (u < gone * 0.8 || u > 1 || Math.abs(v) > 1) {
                        return -1;
                    }
                    return v > 0.6 ? 5 : v > 0.1 ? 4 : v > -0.25 ? 3 : v > -0.7 ? 1 : 0;
                });
            }
            double own = t - crack;
            if (own <= 0) {
                continue;
            }
            for (int k = 0; k < 2; k++) {
                int id = i * 2 + k;
                double start = length * (k == 0 ? 0.62 : 0.3);
                double speed = s.rnd(id, 173, 1.2, 2.6);
                double vx = Math.cos(angle) * speed;
                double vy = Math.sin(angle) * speed + 0.7;
                double from = y + Math.sin(angle) * start;
                double land = landing(s, from, vy, 13);
                double air = Math.min(own, land);
                double high = Math.max(floor(s) + 0.05, from + vy * air - fall(air, 13));
                boolean large = k == 0 && i < 5;
                double size = (large ? 0.034 : 0.03) * (1 - Scene.ease(t, 0.54 + 0.012 * id, 0.09));
                double turn = angle - Math.PI / 2 + air * s.rnd(id, 175, -7, 7);
                double yaw = air * s.rnd(id, 176, -6, 6);
                (large ? CRYSTAL : SPLINTERS[id % 3]).draw(s.solid, x + Math.cos(angle) * start + vx * air, high,
                        z - 0.1 + 0.3 * s.rnd(id, 177) * air, size, yaw, 0, turn, c);
            }
        }
        if (t >= crack - 0.02 && t < crack + 0.09) {
            double power = 1 - Scene.ease(t, crack, 0.09);
            g.star(x, y, 0.6 * power, 0.45 * power, spike(s, 0, spikes) + 0.4, 5, 5, 4);
        }
        for (int i = 0; i < 5; i++) {
            // A few pieces catch the light on their way.
            double shine = Math.sin(Math.PI * Math.clamp((t - 0.2 - 0.07 * i) / 0.13, 0, 1));
            double angle = spike(s, i, spikes);
            if (shine > 0) {
                g.star(x + Math.cos(angle) * 0.85, y + Math.sin(angle) * 0.75 - 0.35 * t, 0.17 * shine, 0.17 * shine, 0,
                        5, 5, 4);
            }
        }
        g.draw(s, z, 0.25, 0b110000, c);
        s.light(Atlas.Sprite.GLOW, x, y, z - 0.08, 0.7, 0, Colors.fade(s.color, 0.4 * (1 - Scene.ease(t, 0.06, 0.18))));
    }

    /** The long spikes come first in the count but lie far apart around the hit. */
    private static double spike(Scene s, int i, int count) {
        return Math.TAU * (i * 3 % count + 0.55 * s.rnd(i, 170) + s.rnd(0, 172) * count) / count;
    }

    /** A jagged blast opens where it hit and a shout jumps out next to the target. */
    static void comic(Scene s, double t) {
        double x = hitX(s);
        double y = hitY(s);
        double z = front(s);
        Grid g = new Grid();
        if (t < 0.17) {
            double grown = Scene.out(t, -0.02, 0.1);
            double hole = Scene.ease(t, 0.05, 0.12);
            double turn = s.rnd(3, 160) * 6;
            g.fill(x, y, 0.8, (px, py) -> {
                double a = (Math.atan2(py, px) + Math.PI) / Math.TAU * 11 + turn;
                double spike = Math.abs((a - Math.floor(a)) * 2 - 1);
                double tip = 0.3 + 0.16 * Noise.at(Math.floorMod((int) Math.floor(a + 0.5), 11), 163);
                double rim = (0.3 + tip * spike) * grown;
                double d = Math.hypot(px, py) / rim;
                return d > 1 || d < hole || hole > 0.7 ? -1 : d > 0.84 ? 0 : d > 0.7 ? 1 : d > 0.45 ? 3 : 4;
            });
        }
        double side = side(s);
        for (int i = 0; i < 6; i++) {
            // Strokes of speed, thick outside and thin inside.
            double own = Math.clamp((t - 0.08) / 0.2, 0, 1);
            double angle = -0.4 - i * 0.44 + (side > 0 ? 0 : 0.2);
            double near = 0.55 + 0.35 * Scene.out(own, 0, 1);
            double to = near + 0.3 * (1 - own);
            if (own > 0 && own < 1) {
                double thick = 0.055 * (1 - own);
                g.stroke(x + Math.cos(angle) * near, y + Math.sin(angle) * near, 0.03, x + Math.cos(angle) * to,
                        y + Math.sin(angle) * to, thick + 0.045, 0);
                g.stroke(x + Math.cos(angle) * near, y + Math.sin(angle) * near, 0, x + Math.cos(angle) * to,
                        y + Math.sin(angle) * to, thick, 3);
            }
        }
        g.draw(s, z, 0.15, 0, COMIC);
        double jump = Scene.pop(t, 0.01, 0.13);
        double gone = Scene.ease(t, 0.5, 0.16);
        // It rattles at first and then stands still.
        double shake = 0.022 * Math.sin(t * 75) * (1 - Scene.ease(t, 0.08, 0.16));
        double wx = side * Scene.lerp(0.1, s.width + 0.5, Scene.out(t, 0, 0.09)) + shake;
        double wy = Scene.lerp(0.15, s.height * 0.34 + s.rnd(4, 160, 0.08, 0.24), Scene.out(t, 0, 0.09)) + 0.06 * t;
        double size = 0.027 * jump * (1 - gone);
        double roll = -side * s.rnd(5, 160, 0.02, 0.22) + shake * 3 + side * gone * 0.7;
        int word = (int) (s.rnd(1, 160) * WORDS.length);
        SHADOWS[word].draw(s.solid, wx + size * 1.5, wy - size * 1.5, z + 0.02, size, 0, 0, roll, COMIC);
        WORDS[word].draw(s.solid, wx, wy, z + 0.06, size, 0, 0, roll, COMIC);
        for (int i = 0; i < 3; i++) {
            double way = i == 0 ? side : -side;
            double angle = s.rnd(i, 161, 0, 0.5) + i * 0.4;
            double px = x + far(t, way * Math.cos(angle) * 4.4, 5);
            double py = y + far(t, Math.sin(angle) * 5 - (i == 0 ? 1.5 : 0), 5) - fall(t, 4.5);
            double large = 0.026 * Scene.pop(t, 0.02, 0.12) * (1 - Scene.ease(t, 0.42 + 0.05 * i, 0.12));
            STAR.draw(s.solid, px, py, z - 0.05, large, 0, 0, way * -t * 7 + i, COMIC[0], COMIC[1], COMIC[2], COMIC[3],
                    COMIC[4], Colors.WHITE);
        }
    }

    /** Puts thick letters into a jagged bubble. Each letter stands a little higher or lower than the one before. */
    private static String[] shout(String[]... letters) {
        int w = 45;
        int h = 27;
        boolean[][] ink = new boolean[h][w];
        int wide = MARK[0].length() - 1;
        for (String[] letter : letters) {
            wide += letter[0].length() + 1;
        }
        int x = (w - wide) / 2;
        for (int i = 0; i <= letters.length; i++) {
            String[] letter = i < letters.length ? letters[i] : MARK;
            int y = 9 + (i % 2 == 0 ? 1 : -1);
            for (int j = 0; j < letter.length; j++) {
                for (int k = 0; k < letter[j].length(); k++) {
                    ink[y + j][x + k] = letter[j].charAt(k) == '1';
                }
            }
            x += letter[0].length() + 1;
        }
        String[] rows = new String[h];
        for (int y = 0; y < h; y++) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < w; i++) {
                double dx = (i + 0.5 - w / 2.0) / (w / 2.0);
                double dy = (y + 0.5 - h / 2.0) / (h / 2.0);
                double turn = (Math.atan2(dy, dx) / Math.TAU + 1) * 12 % 12;
                double spike = Math.abs(turn % 1 * 2 - 1);
                double rim = 0.7 + (0.18 + 0.14 * Noise.at((int) Math.round(turn) % 12, 162)) * spike;
                double d = Math.hypot(dx, dy) / rim;
                int tone = d > 1 ? -1 : d > 0.87 ? 1 : d > 0.7 ? 3 : 4;
                String letter = y > 11 ? "6" : "5";
                line.append(ink[y][i] ? letter : near(ink, i, y) ? "0" : tone < 0 ? "." : String.valueOf(tone));
            }
            rows[y] = line.toString();
        }
        return rows;
    }

    private static boolean near(boolean[][] ink, int x, int y) {
        for (int j = Math.max(0, y - 1); j <= Math.min(ink.length - 1, y + 1); j++) {
            for (int i = Math.max(0, x - 1); i <= Math.min(ink[0].length - 1, x + 1); i++) {
                if (ink[j][i]) {
                    return true;
                }
            }
        }
        return false;
    }

    /** A small hole opens, winds its arms and everything near into itself, and snaps shut with one long flash. */
    static void rift(Scene s, double t) {
        double x = hitX(s);
        double y = hitY(s);
        double z = front(s);
        double way = side(s);
        double lean = s.rnd(3, 130, -0.7, 0.7);
        double snap = 0.35;
        double pull = Scene.ease(t, 0.06, snap - 0.06);
        Grid g = new Grid();
        if (t < snap) {
            double cos = Math.cos(lean);
            double sin = Math.sin(lean);
            double most = Scene.lerp(0.98, 0.16, pull) * Scene.out(t, -0.02, 0.09);
            int arms = 3;
            for (int layer = 0; layer < 3; layer++) {
                for (int arm = 0; arm < arms; arm++) {
                    double bx = 0;
                    double by = 0;
                    double br = 0;
                    int steps = 10;
                    for (int k = 0; k <= steps; k++) {
                        double u = (double) k / steps;
                        double r = Scene.lerp(0.12, most * (arm == 0 ? 1 : 0.84), u);
                        double a = Math.TAU * arm / arms + s.rnd(1, 131) * 6 + way * (t * 13 + 4 * pull - 2.7 * u);
                        // Flat like a plate that is seen from the side.
                        double fx = Math.cos(a) * r;
                        double fy = Math.sin(a) * r * 0.62;
                        double px = x + fx * cos - fy * sin;
                        double py = y + fx * sin + fy * cos;
                        double pr = 0.125 * Math.pow(1 - u, 0.6) - 0.036 * layer;
                        if (k > 0 && (pr > 0 || layer == 0)) {
                            g.stroke(bx, by, br, px, py, Math.max(0, pr), layer == 0 ? 3 : layer == 1 ? 2 : 1);
                        }
                        bx = px;
                        by = py;
                        br = Math.max(0, pr);
                    }
                }
            }
            for (int i = 0; i < 9; i++) {
                double own = Math.clamp((t - 0.07 * s.rnd(i, 132)) / (snap - 0.08), 0, 1);
                double in = own * own;
                double a = i * 2.399963 + way * 4.5 * in;
                double r = Scene.lerp(s.rnd(i, 133, 0.75, 1.15), 0.1, in);
                double px = x + Math.cos(a) * r;
                double py = y + Math.sin(a) * r * 0.8;
                if (own > 0 && own < 1) {
                    double back = a - way * 0.35 * own;
                    g.stroke(x + Math.cos(back) * r * 1.12, y + Math.sin(back) * r * 0.9, 0, px, py,
                            s.rnd(i, 134, 0.03, 0.06) * (1 - 0.6 * in), i % 3 == 0 ? 4 : 2);
                }
            }
            double hole = 0.2 * Scene.pop(t, -0.01, 0.09) * (1 - Scene.ease(t, snap - 0.09, 0.09));
            g.dot(x, y, hole + PIXEL * 1.6, 4);
            g.dot(x, y, hole + PIXEL * 0.7, 3);
            g.dot(x, y, hole, 0);
        }
        double own = t - snap + 0.02;
        if (own > 0 && own < 0.2) {
            double power = 1 - Scene.ease(own, 0.05, 0.15);
            g.star(x, y, 1.1 * Scene.out(own, -0.01, 0.07), 0.3 * power, lean, 5, 5, 4, 3, 2);
        }
        for (int i = 0; i < 14; i++) {
            double late = t - snap;
            double life = s.rnd(i, 135, 0.2, 0.43);
            if (late <= 0 || late >= life) {
                continue;
            }
            // What comes out again leaves along the flash, not evenly around it.
            double a = lean + (i % 2 == 0 ? 0 : Math.PI) + s.rnd(i, 136, -0.8, 0.8);
            double speed = s.rnd(i, 137, 3, 7);
            double back = late - 0.04;
            g.stroke(x + far(back, Math.cos(a) * speed, 7), y + far(back, Math.sin(a) * speed, 7), 0,
                    x + far(late, Math.cos(a) * speed, 7), y + far(late, Math.sin(a) * speed, 7) - fall(late, 2),
                    0.055 * (1 - late / life), late < life * 0.4 ? 5 : late < life * 0.7 ? 4 : 3);
        }
        g.draw(s, z, 0.25, 0b110000, VOID);
        double shine = t < snap ? 0.3 * Scene.out(t, 0, 0.08) : 0.5 * (1 - Scene.ease(t, snap, 0.14));
        s.light(Atlas.Sprite.GLOW, x, y, z - 0.06, 0.8, 0, Colors.fade(VOID[3], shine));
    }
}
