package com.vinixy.vista.core;

import com.vinixy.vista.core.Headgear.Place;

/** Koi that swim around the head in dark, clear water. */
final class BandKoi implements Piece {
    private static final double U = Voxels.UNIT;
    /** Once around the head, in units. Places along the band start at the right end of the forehead. */
    private static final double ROUND = 76;
    private static final double SIDE = ROUND / 4;
    private static final double KNOT = 2.5 * SIDE;
    /** Half as high as the water between the two cords. */
    private static final double DEEP = 2;
    /** Pixels in one unit. */
    private static final int FINE = 4;
    private static final int WIDE = (int) ROUND * FINE;
    private static final int HIGH = (int) (DEEP * 2) * FINE;
    /** How many flat pieces of water lie on one side of the head. */
    private static final int PIECES = 10;
    /** How far the water lies behind the outside of the cords. */
    private static final double SURFACE = -0.1;

    private static final int[] WATER = {0xFF050B20, 0xFF081838, 0xFF0C2858, 0xFF113A78, 0xFF1B55A4, 0xFF3C82D0, 0xFF86BFF0, 0xFFD6F0FF};
    private static final double[] SIZE = {1, 0.86, 0.93};
    private static final int[] FIN = {0xFFE6F0FA, 0xFFFFD78A, 0xFFD2E2FA};
    private static final int[] ROOT = {0xFFFF6A48, 0xFFF0A020, 0xFF5C8CE8};
    /** Where a fish has how much of its width, from tail to nose, for its shadow. */
    private static final double[][] BODY = {{-4.4, 0.25}, {-1.8, 0.72}, {0, 1.12}, {1.6, 1.28}, {2.8, 1.16}, {4, 0.8}, {4.6, 0}};

    private static final int FISH = 3;
    private static final int FIN_WIDE = 14;
    private static final int FIN_HIGH = 6;
    /** Where the picture of the fins begins in front of and above the middle of a fish. */
    private static final double FIN_X = -9;
    private static final double FIN_Y = -3;

    /** A thin picture around a fish, and which of its pieces have something on them. */
    private record Film(Sheet picture, boolean[] filled) {
        static Film of(Pix art, Paper paper) {
            boolean[] filled = new boolean[FIN_WIDE * FIN_HIGH];
            for (int i = 0; i < art.c.length; i++) {
                filled[i / art.w / FINE * FIN_WIDE + i % art.w / FINE] |= art.c[i] >>> 24 > 0;
            }
            return new Film(paper.sheet(art, FINE), filled);
        }
    }

    private final Dye dye;
    private final Sculpt band;
    private final Sculpt[] ends;
    private final Sculpt[] koi = new Sculpt[FISH];
    private final Sculpt petal;
    private final Sheet water;
    private final Sheet light;
    private final Film[] fins = new Film[FISH];
    private final Film[] shadows = new Film[FISH];
    private final int[] tones = new int[WATER.length];
    private final int glass;
    private final Place tied = new Place(0, -11.6 * U, 0).pitch(-0.07);
    private final double[] at = new double[3];
    private final double[] bright = new double[WIDE * HIGH];
    private final double[][] grid = new double[(FIN_WIDE + 1) * (FIN_HIGH + 1)][3];

    private BandKoi(Dye dye, Paper paper) {
        this.dye = dye;
        band = Sculpt.of("px-band-koi", dye, paper);
        ends = new Sculpt[] {Sculpt.of("px-band-koi-left", dye, paper), Sculpt.of("px-band-koi-right", dye, paper)};
        petal = Sculpt.of("px-koi-petal", dye, paper);
        for (int i = 0; i < tones.length; i++) {
            tones[i] = dyed(WATER[i]);
        }
        glass = dyed(0xFF8CB4E8) & 0xFFFFFF;
        water = paper.sheet(new Pix(WIDE, HIGH), HIGH);
        light = paper.sheet(new Pix(WIDE, HIGH), HIGH);
        for (int i = 0; i < FISH; i++) {
            koi[i] = Sculpt.of("px-koi-" + i, dye, paper);
            Pix art = finsOf(i);
            fins[i] = Film.of(art, paper);
            shadows[i] = Film.of(shadowOf(art), paper);
        }
        repaint(0, paper);
    }

    static Piece make(Dye dye, Paper paper) {
        return new BandKoi(dye, paper);
    }

    private int dyed(int argb) {
        return dye.own() ? argb : dye.over(argb);
    }

    // Pictures

    /** The fins of a fish seen from above, thin enough to see through, with rays from their roots to their ends. */
    private Pix finsOf(int kind) {
        Pix art = new Pix(FIN_WIDE * FINE, FIN_HIGH * FINE);
        for (int i = 0; i < art.c.length; i++) {
            double x = FIN_X + (i % art.w + 0.5) / FINE;
            double y = FIN_Y + (i / art.w + 0.5) / FINE;
            double side = Math.abs(y);
            // The tail: two long lobes with a fork between them.
            double t = (-3.7 - x) / 4.9;
            double wide = 0.3 + 1.75 * Math.pow(Math.max(0, t), 0.75);
            double a = side / wide;
            if (t > 0 && a < 1 && t < 0.5 + 0.5 * Math.pow(a, 1.1)) {
                art.c[i] = ray(kind, t, a * 4.6, a > 0.84);
                continue;
            }
            fan(art, i, kind, x - 2.2, side - 0.7, 2.6, 1.5, 2.85);
            fan(art, i, kind, x + 1.2, side - 0.5, 1.6, 1.9, 2.95);
        }
        return art;
    }

    private void fan(Pix art, int i, int kind, double x, double y, double length, double from, double to) {
        double angle = Math.atan2(y, x);
        double far = Math.hypot(x, y) / length;
        if (angle > from && angle < to && far < 0.72 + 0.28 * Math.sin((angle - from) / (to - from) * Math.PI)) {
            art.c[i] = ray(kind, far, (angle - from) * 5, angle < from + 0.2 * (1.4 - far));
        }
    }

    private int ray(int kind, double far, double across, boolean rim) {
        double much = rim ? 0.9 : 0.72 - 0.34 * far + ((int) Math.floor(across) % 2 == 0 ? 0.12 : -0.06);
        return Colors.fade(dyed(Colors.mix(ROOT[kind], FIN[kind], far * 2.6)), much);
    }

    /** What lies below a fish gets less light. The edge is soft because the light comes from the whole sky. */
    private Pix shadowOf(Pix fin) {
        Pix art = new Pix(fin.w, fin.h);
        double[] dark = new double[fin.c.length];
        for (int i = 0; i < dark.length; i++) {
            double x = FIN_X + (i % art.w + 0.5) / FINE;
            double y = FIN_Y + (i / art.w + 0.5) / FINE;
            dark[i] = Math.abs(y) < width(x) ? 1 : (fin.c[i] >>> 24) / 255.0 * 0.6;
        }
        int deep = dyed(0xFF02040E);
        for (int i = 0; i < dark.length; i++) {
            double sum = 0;
            for (int k = 0; k < 25; k++) {
                int x = i % art.w + k % 5 - 2;
                int y = i / art.w + k / 5 - 2;
                sum += x < 0 || y < 0 || x >= art.w || y >= art.h ? 0 : dark[y * art.w + x];
            }
            art.c[i] = sum < 1 ? 0 : Colors.fade(deep, 0.75 * sum / 25);
        }
        return art;
    }

    private static double width(double x) {
        for (int i = 1; i < BODY.length; i++) {
            if (x >= BODY[i - 1][0] && x < BODY[i][0]) {
                double t = (x - BODY[i - 1][0]) / (BODY[i][0] - BODY[i - 1][0]);
                return BODY[i - 1][1] + (BODY[i][1] - BODY[i - 1][1]) * t;
            }
        }
        return 0;
    }

    @Override
    public void repaint(double time, Paper paper) {
        double[] rings = rings(time);
        for (int y = 0; y < HIGH; y++) {
            double down = (y + 0.5) / FINE - DEEP;
            for (int x = 0; x < WIDE; x++) {
                double way = (x + 0.5) / FINE;
                double net = caustic(way, down, time);
                double tone = 0.31 - 0.045 * down + 0.05 * Math.sin(Math.TAU * (2 * way / ROUND - 0.03 * time) + down * 0.5) + net;
                for (int i = 0; i < rings.length; i += 4) {
                    double d = Math.hypot(between(way, rings[i]), down - rings[i + 1]) - rings[i + 2];
                    tone += rings[i + 3] * (Math.exp(-d * d * 6) - 0.45 * Math.exp(-(d + 0.75) * (d + 0.75) * 5));
                }
                // The upper cord throws a shadow, and the water shines where it touches the lower one.
                tone += y < 2 ? -0.12 : y == HIGH - 1 ? 0.12 : 0;
                if (y == 3) {
                    // Long glints just below the upper cord, as on glass.
                    tone += 0.32 * Math.clamp(3 * Math.sin(Math.TAU * (4 * way / ROUND - 0.03 * time) + 0.8 * Math.sin(Math.TAU * (way / ROUND + 0.02 * time))) - 1.2, 0, 1);
                }
                // Bright places are rare and soft, or the lines would look like lightning.
                tone = tone < 0.5 ? tone : 0.5 + (tone - 0.5) * 0.6;
                bright[y * WIDE + x] = tone;
            }
        }
        for (int i = 0; i < bright.length; i++) {
            double tone = Math.min(bright[i], around(i));
            int color = Pix.tone(tones, Math.clamp(tone, 0, 0.99));
            water.art.c[i] = color;
            light.art.c[i] = tone < 0.62 ? 0 : Colors.fade(color, Math.min(1, (tone - 0.5) * 1.5));
        }
        paper.paint(water);
        paper.paint(light);
    }

    /** The brightest of the eight pixels next to one. None is brighter than that, so that no single dots flicker in the water. */
    private double around(int at) {
        double most = 0;
        for (int k = 0; k < 9; k++) {
            int y = at / WIDE + k / 3 - 1;
            if (k != 4 && y >= 0 && y < HIGH) {
                most = Math.max(most, bright[y * WIDE + Math.floorMod(at % WIDE + k % 3 - 1, WIDE)]);
            }
        }
        return most;
    }

    /** The net of light that waves throw on the ground: thin lines between slowly drifting cells. Only a part of it shines. */
    private static double caustic(double way, double down, double time) {
        final int cells = 10;
        double x = way / ROUND * cells + 0.20 * Math.sin(down * 1.3 + Math.TAU * 0.05 * time)
                + 0.10 * Math.sin(Math.TAU * 17 * way / ROUND + down * 1.7 - Math.TAU * 0.06 * time);
        double y = down / 2.7 + 0.22 * Math.sin(Math.TAU * 5 * way / ROUND + Math.TAU * 0.04 * time)
                + 0.07 * Math.sin(Math.TAU * 16 * way / ROUND - Math.TAU * 0.07 * time);
        int cx = (int) Math.floor(x);
        int cy = (int) Math.floor(y);
        double first = 9;
        double second = 9;
        for (int j = -1; j <= 1; j++) {
            for (int i = -1; i <= 1; i++) {
                int id = Math.floorMod(cx + i, cells) + (cy + j) * 31;
                double turn = Math.TAU * ((id % 2 == 0 ? 0.05 : 0.07) * time + Noise.at(id, 71));
                double d = Math.hypot(cx + i + 0.5 + 0.36 * Math.cos(turn) - x, cy + j + 0.5 + 0.34 * Math.sin(turn) - y);
                second = Math.min(second, Math.max(first, d));
                first = Math.min(first, d);
            }
        }
        double line = Math.pow(Math.clamp(1 - (second - first) / 0.34, 0, 1), 1.7);
        double here = 0.5 + 0.5 * Math.sin(Math.TAU * (3 * way / ROUND + 0.04 * time) + 1.4 * Math.sin(Math.TAU * (way / ROUND - 0.03 * time)));
        return line * (0.09 + 0.35 * here * here);
    }

    /** Rings on the water that a stroke of a tail has made: middle, height, how far they have spread and how strong they are. */
    private static double[] rings(double time) {
        final double every = 2.5;
        double[] out = new double[FISH * 2 * 4];
        for (int i = 0; i < FISH; i++) {
            double round = time / every + i / 3.0;
            for (int k = 0; k < 2; k++) {
                double age = (round - Math.floor(round) + k) * every;
                double way = middle(i, time - age) * ROUND - 4;
                int o = (i * 2 + k) * 4;
                out[o] = way;
                out[o + 1] = path(i, way);
                out[o + 2] = 0.6 + 2.6 * age;
                out[o + 3] = 0.30 * Math.pow(1 - age / (2 * every), 1.5) * Math.min(1, age * 4);
            }
        }
        return out;
    }

    // How the fish swim

    /** Where the middle of a fish is, from 0 to 1 around the head. Each one is a little ahead of its place now and then. */
    private static double middle(int fish, double time) {
        return ((0.05 * time + fish / 3.0 + 0.025 * Math.sin(Math.TAU * 0.09 * time + fish * 2.1)) % 1 + 1) % 1;
    }

    /** The way a fish takes up and down between the cords. */
    private static double path(int fish, double way) {
        return 0.42 * Math.sin(Math.TAU * 3 * way / ROUND + fish * 2.1);
    }

    private static double between(double a, double b) {
        return Math.IEEEremainder(a - b, ROUND);
    }

    /** From a place along, down and off the band, in units, to the place on the head. Around the corners it turns gradually. */
    private void wrap(double way, double down, double off, double[] p) {
        double w = (way % ROUND + ROUND) % ROUND;
        int side = Math.min(3, (int) (w / SIDE));
        double s = w - side * SIDE - SIDE / 2;
        double turn = Math.clamp((Math.abs(s) - SIDE / 2 + 1.2) / 1.2, 0, 1) * Math.PI / 4 * Math.signum(s);
        double x = turn == 0 ? s : s + off * Math.sin(turn);
        double z = SIDE / 2 + (turn == 0 ? off : off * Math.cos(turn));
        p[0] = (side == 0 ? x : side == 1 ? z : side == 2 ? -x : -z) * U;
        p[2] = (side == 0 ? -z : side == 1 ? x : side == 2 ? z : -x) * U;
        p[1] = down * U;
        tied.at(p);
    }

    /** Puts a point of a fish, in units, where it is while the fish winds itself through the water. */
    private void swim(int fish, double middle, double beat, double x, double y, double off, double[] p) {
        double size = SIZE[fish];
        double way = middle * ROUND + x * size;
        double back = Math.clamp((4.6 - x) / 13, 0, 1);
        double loose = 0.12 + 0.93 * back * back;
        double down = path(fish, way) + size * (y + loose * Math.sin(x * 0.55 + beat));
        // Fins may lie on the cords, but a shadow stays in the water.
        double most = off < 0 ? DEEP : 2.75;
        // Below the knot there is only room for something flat.
        double room = Math.clamp((Math.abs(between(way, KNOT)) - 4.7) / 2.5, 0.12, 1);
        double part = down / most;
        double held = down / Math.sqrt(Math.sqrt(1 + part * part * part * part));
        wrap(way, held, off < 0 ? off : off * room, p);
    }

    // Drawing

    @Override
    public void draw(Motion.Pose pose, Layers on) {
        double t = pose.time;
        band.draw(on.solid(), p -> {
            p[1] += 11 * U;
            tied.at(p);
        });
        ends(pose, on);
        pool(on.solid(), water, t, true);
        pool(on.shine(), light, t, false);
        for (int i = 0; i < FISH; i++) {
            fish(pose, on, i);
        }
        lay(petal, on, ROUND * ((0.45 - 0.01 * t) % 1 + 1), 1.1 + 0.5 * Math.sin(Math.TAU * 0.07 * t), 0, Math.TAU * 0.04 * t);
    }

    private void fish(Motion.Pose pose, Layers on, int fish) {
        double middle = middle(fish, pose.time);
        double beat = Math.TAU * 0.8 * pose.time + 1.1 * Math.sin(Math.TAU * 0.13 * pose.time + fish) + pose.run * 5 + fish * 2;
        spread(on.solid(), shadows[fish], (x, y, p) -> swim(fish, middle, beat, x, y + 0.55, SURFACE + 0.08, p));
        double stroke = 0.22 * Math.sin(beat * 0.5);
        spread(on.solid(), fins[fish], (x, y, p) -> {
            double side = Math.max(0, Math.abs(y) - 0.8);
            double tail = Math.clamp((-3.7 - x) / 4.9, 0, 1);
            double back = x > -3 ? x - side * stroke : x;
            swim(fish, middle, beat, back, y, 0.32 + 0.16 * tail * Math.sin(beat * 0.7 + y * 1.3), p);
        });
        koi[fish].draw(on.solid(), p -> swim(fish, middle, beat, p[0] / U, p[1] / U, 0.05 - p[2] / U * 0.72, p));
        koi[fish].glow(on.shine(), (argb, x, y, z) -> argb);
    }

    private interface Spot {
        void at(double x, double y, double[] out);
    }

    /** Draws the side of a thin picture that looks away from the head, in small pieces that follow the fish. */
    private void spread(Brush brush, Film film, Spot spot) {
        final int row = FIN_WIDE + 1;
        for (int i = 0; i < grid.length; i++) {
            spot.at(FIN_X + i % row, FIN_Y + i / row, grid[i]);
        }
        for (int i = 0; i < film.filled.length; i++) {
            for (int c = 0; film.filled[i] && c < 4; c++) {
                int a = i % FIN_WIDE + (c == 0 || c == 3 ? 1 : 0);
                int b = i / FIN_WIDE + (c >= 2 ? 1 : 0);
                double[] p = grid[b * row + a];
                brush.point(film.picture, p[0], p[1], p[2], (double) a / FIN_WIDE, (double) b / FIN_HIGH, Colors.WHITE);
            }
        }
    }

    /** The surface of the water. Its corners face a little up and down with the waves, which moves what it reflects. */
    private void pool(Brush brush, Sheet picture, double time, boolean mirror) {
        for (int i = 0; i < 4 * PIECES * 2; i++) {
            int column = i / 2;
            int side = column / PIECES;
            for (int c = 0; c < 4; c++) {
                int a = column + (c == 0 || c == 3 ? 1 : 0);
                int b = i % 2 + (c >= 2 ? 1 : 0);
                double s = (a - side * PIECES) * SIDE / PIECES - SIDE / 2;
                double way = (side + 0.5) * SIDE + s;
                double off = SIDE / 2 + SURFACE + (mirror ? 0 : 0.03);
                at[0] = (side == 0 ? s : side == 1 ? off : side == 2 ? -s : -off) * U;
                at[2] = (side == 0 ? -off : side == 1 ? s : side == 2 ? off : -s) * U;
                at[1] = (b - 1) * DEEP * U;
                tied.at(at);
                double lean = 0.10 * Math.sin(Math.TAU * (9 * way / ROUND - 0.15 * time) + b) + 0.25 * s / (SIDE / 2);
                double up = 0.26 * (b - 1) + 0.07 * Math.sin(Math.TAU * (7 * way / ROUND + 0.11 * time) + b * 2);
                double all = Math.sqrt(1 + lean * lean + up * up);
                double nx = side == 0 ? lean : side == 1 ? 1 : side == 2 ? -lean : -1;
                double nz = side == 0 ? -1 : side == 1 ? lean : side == 2 ? 1 : -lean;
                if (mirror) {
                    brush.polished(0.35F, glass);
                }
                brush.smooth(at[0], at[1], at[2], picture.u((double) a / (4 * PIECES)), picture.v(b / 2.0), Colors.WHITE,
                        nx / all, up / all, nz / all);
            }
        }
    }

    /** Something small and stiff that floats on the water. */
    private void lay(Sculpt thing, Layers on, double way, double down, double off, double turn) {
        double c = Math.cos(turn);
        double n = Math.sin(turn);
        thing.draw(on.solid(), p -> {
            double x = p[0] / U;
            double y = p[1] / U;
            wrap(way + x * c - y * n, down + x * n + y * c, off - p[2] / U, p);
        });
    }

    /** The ends of the cloth. They hang from the knot, stream out behind a runner and flutter most at their thin tips. */
    private void ends(Motion.Pose pose, Layers on) {
        for (int i = 0; i < 2; i++) {
            int hand = i == 0 ? 1 : -1;
            double length = (i == 0 ? 17 : 14) * U;
            double wave = pose.time * 2.1 + pose.run * 9 + i * 1.9;
            double wind = 0.30 + 0.80 * pose.speed * pose.speed + 0.6 * pose.swayZ + 0.9 * pose.fall;
            // They hang from a head that nods, but never into it.
            double angle = Math.clamp(wind - pose.nod, 0.28, 2.3);
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            double high = 0.016 + 0.034 * pose.speed + 0.02 * pose.air;
            ends[i].draw(on.solid(), p -> {
                double t = p[1] / length;
                p[0] *= 0.55 + 0.75 * Math.sin(Math.min(1, t * 1.15) * Math.PI / 2);
                double twist = hand * 0.35 * t + (0.14 + 0.35 * pose.speed) * t * Math.sin(wave * 0.7 - t * 2.6);
                // The edges curl back like the edges of a fin.
                double curl = p[2] + 3.2 * p[0] * p[0] * t;
                double wide = p[0] * Math.cos(twist) - curl * Math.sin(twist);
                double off = p[0] * Math.sin(twist) + curl * Math.cos(twist) + high * t * Math.sin(wave - t * 4.5);
                double down = p[1];
                p[0] = hand * (0.035 + 0.12 * t) + wide + pose.swayX * 1.1 * t + high * 0.5 * t * Math.sin(wave * 0.8 - t * 3);
                p[1] = -10.6 * U + down * cos - off * sin + pose.swayY * 0.5 * t;
                p[2] = 10.7 * U + down * sin + off * cos;
            }, (argb, x, y, z) -> Colors.fade(argb, 1.35 - 0.62 * y / length));
            ends[i].glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.6 + 0.4 * Math.sin(wave * 0.6 - y * 9)));
        }
    }
}
