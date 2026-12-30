package com.vinixy.vista.core;

import static com.vinixy.vista.core.PixelModel.dye;

import com.vinixy.vista.core.PixelModel.Place;

/**
 * Hit effects that throw small models around: stars, hearts, notes, petals, snow, ink, souls, coins and pixels. Laid out
 * like all of HitEffects: x to the right, y up, z towards the player, the middle of the target at 0, 0, 0. Each one has a
 * single large shape that is gone from the middle after a blink, and everything else follows from that shape.
 */
final class HitBursts {
    private static final double GOLDEN = 2.399963;

    private static final int[] GOLD = {0xFF5A2A12, 0xFF8E4A16, 0xFFBE7218, 0xFFE59A22, 0xFFFFC83A, 0xFFFFE98A, 0xFFFFFFFF};
    private static final int[] ROSE = {0xFF6A0F38, 0xFFA81A48, 0xFFD62C54, 0xFFF64468, 0xFFFF7088, 0xFFFFAEB8, 0xFFFFFFFF};
    private static final int[] BLOSSOM = {0xFFA83E72, 0xFFD5648F, 0xFFEE87AD, 0xFFFBA6C3, 0xFFFFC6D8, 0xFFFFE4EC,
            0xFFFFFFFF};
    private static final int[] PALE = {0xFFD5648F, 0xFFEE9ABA, 0xFFFBB8CF, 0xFFFFD0DE, 0xFFFFE4EC, 0xFFFFF6F8, 0xFFFFFFFF};
    private static final int[] POLLEN = {0xFFE09428, 0xFFFFD35E, 0xFFFFF0A8};
    private static final int[] ICE = {0xFF4F7FC0, 0xFF86B4E4, 0xFFB9DDF6, 0xFFE4F5FF, 0xFFFFFFFF};
    private static final int[] SNOW = {0xFF7FA6D2, 0xFFA5C6E6, 0xFFC9E0F3, 0xFFE2F0FA, 0xFFF4FAFF, 0xFFFFFFFF, 0xFFFFFFFF};
    private static final int[] INK = {0xFF07060D, 0xFF14111F, 0xFF241F3A, 0xFF3F3A66, 0xFF7C7CB8, 0xFFD8DCFF};
    private static final int[] SOUL = {0xFF0A4650, 0xFF127078, 0xFF1F9C9C, 0xFF38CEC4, 0xFF84F4E6, 0xFFCFFFF6, 0xFFFFFFFF};
    /** How far to the side each note goes and how fast it is thrown up. */
    private static final double[][] NOTE_PLACES = {{0.2, 3.9}, {0.26, 1.8}, {0.62, 0.6}, {0.62, 3.8}, {0.5, -1.4}};
    private static final int[] TUNES = {0xFF4FC3FF, 0xFFFF6FB0, 0xFFFFD04A, 0xFF7CE66A, 0xFFB58CFF};

    private static final String[] STAR_PICTURE = {
            ".....1.....",
            "....161....",
            "...15551...",
            "11115551111",
            "15555554441",
            ".155554441.",
            "..1554441..",
            "..1554431..",
            ".155514431.",
            ".1511.1131.",
            "..1.....1.."};
    private static final PixelModel BIG_STAR = puffy(2, STAR_PICTURE);
    private static final PixelModel STAR = puffy(1, STAR_PICTURE);
    private static final PixelModel BIG_HEART = puffy(3,
            "..111...111..",
            ".1555111441..",
            "1566551444331",
            "1566554444331",
            "1555544444331",
            "1554444443331",
            ".15444443331.",
            "..154443331..",
            "...1544331...",
            "....15331....",
            ".....131.....",
            "......1......");
    private static final PixelModel HEART = puffy(1,
            ".11.11.",
            "1551441",
            "1654431",
            "1544331",
            ".14331.",
            "..131..",
            "...1...");
    private static final PixelModel NOTE = puffy(1,
            "....111..",
            "....1541.",
            "....15441",
            "....15141",
            "....15111",
            "....151..",
            ".111151..",
            "15555541.",
            "1655441..",
            "1444431..",
            ".11111...");
    private static final PixelModel NOTES = puffy(1,
            "...111111111",
            "...155555551",
            "...144444441",
            "...151111141",
            "...151...141",
            "...151...141",
            ".11151.11141",
            "155551155541",
            "165441164441",
            "144431144431",
            ".1111..1111.");
    /** Petals row by row from the base to the tip: how far each half begins and ends from the middle, in cells. */
    private static final double[][] PETAL = {{0, 0.6}, {0, 1.4}, {0, 2.2}, {0, 3}, {0, 3.6}, {0, 3.8}, {0, 3.4}, {0.6,
            2.8}, {1.4, 2.2}};
    private static final double[][] SMALL_PETAL = {{0, 0.6}, {0, 1.4}, {0, 2}, {0, 1.9}, {0.4, 1.4}};
    private static final PixelModel LUMP = PixelModel.of(4, 4, 4, 2, 2, 2, (x, y, z) -> {
        int out = (x % 3 == 0 ? 1 : 0) + (y % 3 == 0 ? 1 : 0) + (z % 3 == 0 ? 1 : 0);
        return out > 2 ? 0 : dye((y + 2.5) / 7);
    });
    /** An open mouth and round eyes: it did not expect that either. */
    private static final PixelModel GHOST = ghost(
            "...55555...",
            "..5555554..",
            ".555555544.",
            ".500555004.",
            "55005550044",
            "55065550644",
            "55555555443",
            "45555005443",
            "44555004433",
            "44455444333",
            ".444444333.");
    private static final PixelModel BIG_COIN = coin(
            "....00000....",
            "..005555400..",
            ".05522222440.",
            ".05222222240.",
            "0522222222240",
            "0525225225230",
            "0425525525230",
            "0425555555230",
            "0425555555230",
            ".04222222230.",
            ".04422222330.",
            "..004422200..",
            "....00000....");
    private static final PixelModel COIN = coin(
            "..000..",
            ".05540.",
            "0544430",
            "0545430",
            "0444330",
            ".04330.",
            "..000..");
    /** A square of a screen seen up close, with a lit and a dark edge. */
    private static final PixelModel BLOCK = PixelModel.of(4, 4, 4, 2, 2, 2, (x, y, z) ->
            dye((x == 0 && y == 3 ? 6.5 : x == 0 || y == 3 ? 4.5 : x == 3 || y == 0 ? 1.5 : 3.5) / 7));

    private HitBursts() {
    }

    // ---- models from pictures: a digit is one of the seven tones, anything else is empty

    private static int cell(String[] rows, int x, int y) {
        if (y < 0 || y >= rows.length || x < 0 || x >= rows[y].length()) {
            return -1;
        }
        char c = rows[y].charAt(x);
        return c >= '0' && c <= '6' ? c - '0' : -1;
    }

    /** Thicker the further a cell is from the edge, up to this many cells. The back is flat and dark: nobody looks at it. */
    private static PixelModel puffy(int most, String... rows) {
        int w = rows[0].length();
        int h = rows.length;
        return PixelModel.of(w, h, most + 1, w / 2.0, h / 2.0, 1, (x, y, z) -> {
            int tone = cell(rows, x, h - 1 - y);
            return tone < 0 || z > inside(rows, x, h - 1 - y, most) ? 0 : dye((z == 0 ? 1.5 : tone + 0.5) / 7);
        });
    }

    /** How many steps it is to the nearest empty cell, but no more than most. */
    private static int inside(String[] rows, int x, int y, int most) {
        for (int far = 1; far < most; far++) {
            for (int i = 0; i <= far; i++) {
                if (cell(rows, x + i, y + far - i) < 0 || cell(rows, x - i, y + far - i) < 0
                        || cell(rows, x + i, y - far + i) < 0 || cell(rows, x - i, y - far + i) < 0) {
                    return far;
                }
            }
        }
        return most;
    }

    /** Round from all sides, with the face pressed into the front. */
    private static PixelModel ghost(String... rows) {
        int w = rows[0].length();
        int h = rows.length;
        return PixelModel.of(w, h, 7, w / 2.0, h / 2.0, 3.5, (x, y, z) -> {
            int tone = cell(rows, x, h - 1 - y);
            double a = (x + 0.5 - w / 2.0) / 5.6;
            double b = Math.max(0, y - 4.5) / 6.6;
            double c = (z - 3) / 3.6;
            if (tone < 0 || a * a + b * b + c * c > 1.05) {
                return 0;
            }
            // Only the front has a face.
            boolean face = tone == 0 || tone == 6;
            return dye(((face && z < 4 ? 4 : tone) + 0.5) / 7);
        });
    }

    private static PixelModel coin(String... rows) {
        int w = rows[0].length();
        int h = rows.length;
        return PixelModel.of(w, h, 2, w / 2.0, h / 2.0, 1, (x, y, z) -> {
            int tone = cell(rows, x, h - 1 - y);
            return tone < 0 ? 0 : dye((tone + 0.5) / 7);
        });
    }

    // ---- shared movement

    private static double floor(Scene s) {
        return -s.height / 2;
    }

    /** How far something has come that starts with speed 1 and is slowed down by the air. */
    private static double glide(double t, double drag) {
        return (1 - Math.exp(-drag * Math.max(0, t))) / drag;
    }

    /** When something thrown up from y with this speed is down at low. */
    private static double landing(double y, double up, double pull, double low) {
        return (up + Math.sqrt(up * up + 2 * pull * Math.max(0, y - low))) / pull;
    }

    /** Draws a model, unless it has shrunk to nothing. */
    private static void put(Scene s, PixelModel model, Place at, int[] colors) {
        if (Math.abs(at.x(1, 0, 0) - at.x(0, 0, 0)) + Math.abs(at.y(1, 0, 0) - at.y(0, 0, 0))
                + Math.abs(at.z(1, 0, 0) - at.z(0, 0, 0)) > 1e-4) {
            model.draw(s.solid, at, colors);
        }
    }

    /** Seven tones of a colour from the outline to white. */
    private static int[] shades(int color) {
        int[] r = Pix.ramp(color & 0xFFFFFF, 6);
        return new int[] {Colors.mix(r[0], r[1], 0.6), Colors.mix(r[1], r[2], 0.3), Colors.mix(r[2], color, 0.5), color,
            Colors.mix(color, Colors.WHITE, 0.35), Colors.mix(color, Colors.WHITE, 0.68), Colors.WHITE};
    }

    /** A small cross of light that opens and closes. Shine runs from 0 to 1. */
    private static void glint(Scene s, double x, double y, double z, double size, double shine, int argb) {
        if (shine <= 0 || shine >= 1) {
            return;
        }
        double open = Math.sin(Math.PI * shine) * size;
        s.box(x, y, z, open, size * 0.16, size * 0.16, 0, 0, 0, argb, s.solid);
        s.box(x, y, z, size * 0.16, open, size * 0.16, 0, 0, 0, argb, s.solid);
        s.light(Atlas.Sprite.GLOW, x, y, z, open * 0.9, 0, Colors.fade(argb, 0.35));
    }

    // ---- the effects

    /** A big star is struck off and breaks into five, which shoot off the way its points looked. */
    static void stars(Scene s, double t, double z) {
        int[] c = shades(s.color);
        double way = s.rnd(0, 50) > 0.5 ? 1 : -1;
        double lean = way * s.rnd(1, 50, 0.4, 0.8);
        double split = 0.09;
        if (t < split) {
            double size = 0.062 * Scene.pop(t, 0, 0.06);
            put(s, BIG_STAR, Place.at(0, 0.1, z + 0.12, 0, 0, lean - way * 1.2 * (1 - Scene.out(t, 0, split)), size), c);
            s.light(Atlas.Sprite.GLOW, 0, 0.1, z, 0.75, 0, Colors.fade(s.color, 0.4 * (1 - t / split * 0.7)));
        }
        int large = (int) (s.rnd(2, 50) * 5);
        for (int i = 0; i < 5; i++) {
            double own = t - split + 0.03;
            if (t < split) {
                break;
            }
            double angle = Math.PI / 2 + lean + i * Math.TAU / 5;
            double speed = i == large ? 4.6 : s.rnd(i, 51, 4.2, 6.8);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double push = s.rnd(i, 52, 0, 0.9);
            double end = 0.48 + 0.035 * ((i * 2 + large) % 5);
            double x = cos * speed * glide(own, 6.5);
            double y = 0.1 + sin * speed * 0.9 * glide(own, 6.5) + 0.35 * own - 2.1 * own * own;
            double w = z + push * glide(own, 6.5);
            // A tail of light that is drawn in as the star slows down.
            double px = x;
            double py = y;
            double pw = w;
            for (int k = 1; k <= 3; k++) {
                double late = Math.max(0, own - 0.032 * k);
                double qx = cos * speed * glide(late, 6.5);
                double qy = 0.1 + sin * speed * 0.9 * glide(late, 6.5) + 0.35 * late - 2.1 * late * late;
                double qw = z + push * glide(late, 6.5);
                double thick = (i == large ? 0.17 : 0.12) * (1.1 - k * 0.3) * (1 - Scene.ease(own, 0.1, 0.24));
                s.bar(px, py, pw - 0.03, qx, qy, qw - 0.03, thick, c[Math.max(2, 6 - k)], s.solid);
                px = qx;
                py = qy;
                pw = qw;
            }
            double size = (i == large ? 0.048 : s.rnd(i, 53, 0.028, 0.036)) * Scene.pop(own, 0, 0.12) * (1
                    - Scene.ease(t, end, 0.1));
            put(s, STAR, Place.at(x, y, w, 0.7 * Math.sin(own * 9 + i), 0, angle - Math.PI / 2 - way * 5 * glide(own, 3),
                    size), c);
            s.light(Atlas.Sprite.GLOW, x, y, w - 0.05, size * 8, 0, Colors.fade(s.color, 0.35));
            glint(s, x, y, w, i == large ? 0.3 : 0.2, (t - end - 0.03) / 0.13, c[5]);
        }
    }

    /** A heart jumps out next to the target, beats twice and dissolves into small ones. */
    static void hearts(Scene s, double t, double z) {
        double side = s.rnd(0, 80) > 0.5 ? 1 : -1;
        double away = Scene.out(t, 0.03, 0.26);
        double x = side * (s.width + 0.36) * away;
        double y = 0.1 + s.rnd(1, 80, 0.2, 0.42) * away + 0.16 * t;
        double w = Scene.lerp(z + 0.1, 0.15, away);
        double beat = 0;
        for (int k = 0; k < 2; k++) {
            double own = t - 0.2 - 0.2 * k;
            if (own < 0) {
                continue;
            }
            beat += Math.sin(Math.PI * Math.min(1, own / 0.13)) * (k == 0 ? 0.26 : 0.2);
            wave(s, own / 0.19, x, y, w, -side * 0.12);
        }
        double gone = 1 - Scene.ease(t, 0.6, 0.06);
        double size = 0.044 * Scene.pop(t, 0, 0.09) * gone;
        put(s, BIG_HEART, Place.at(x, y, w, side * -0.35 + 0.25 * Math.sin(t * 7), 0, -side * (0.12 + 0.3 * (1 - away)),
                size).stretched(1 + beat, 1 + beat * 0.7, 1 + beat), ROSE);
        // A few rise on the other side, so the pair of sides stays in balance.
        for (int i = 0; i < 4; i++) {
            double own = t - 0.05 - 0.07 * i;
            if (own < 0) {
                continue;
            }
            double out = (1.7 + 0.65 * ((i * 2 + 1) % 4) + 0.4 * s.rnd(i, 81)) * glide(own, 5);
            double hx = -side * (0.12 + out) + 0.07 * Math.sin(own * 8 + i * 2);
            double hy = 0.05 + s.rnd(i, 82, -0.3, 0.12) + 0.95 * own;
            double small = s.rnd(i, 83, 0.024, 0.036) * Scene.pop(own, 0, 0.13) * (1 - Scene.ease(t, 0.62 + 0.05 * i, 0.12));
            put(s, HEART, Place.at(hx, hy, z - 0.25 * i, 0.5 * Math.sin(own * 6 + i), 0,
                    0.3 * Math.cos(own * 8 + i * 2), small), ROSE);
        }
        for (int i = 0; i < 5; i++) {
            double own = t - 0.66;
            if (own < 0) {
                break;
            }
            double angle = Math.PI / 2 + i * Math.TAU / 5;
            double far = 0.1 + 2.6 * glide(own, 7);
            double small = 0.024 * Scene.pop(own, 0, 0.06) * (1 - Scene.ease(t, 0.73 + 0.02 * i, 0.09));
            put(s, HEART, Place.at(x + Math.cos(angle) * far, y + Math.sin(angle) * far + 0.3 * own, w, 0, 0,
                    angle - Math.PI / 2, small), ROSE);
        }
    }

    /** The outline of a heart that a beat sends out. */
    private static void wave(Scene s, double p, double x, double y, double z, double roll) {
        if (p >= 1) {
            return;
        }
        int parts = 22;
        double size = 0.22 + 0.22 * Scene.out(p, 0, 1);
        double thick = 0.055 * (1 - p);
        double cos = Math.cos(roll);
        double sin = Math.sin(roll);
        double px = 0;
        double py = 0;
        for (int i = 0; i <= parts; i++) {
            double a = Math.TAU * i / parts;
            double hx = Math.pow(Math.sin(a), 3) * size * 1.1;
            double hy = (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 15 * size;
            double nx = x + hx * cos - hy * sin;
            double ny = y + hx * sin + hy * cos;
            if (i > 0) {
                s.bar(px, py, z - 0.04, nx, ny, z - 0.04, thick, ROSE[p < 0.4 ? 5 : 4], s.solid);
            }
            px = nx;
            py = ny;
        }
    }

    /** The blow plucks five strings around the target, and notes jump off them. */
    static void notes(Scene s, double t, double z) {
        int parts = 14;
        double grown = Scene.out(t, 0, 0.07);
        double open = Scene.ease(t, 0.24, 0.26);
        double up = s.rnd(0, 150) > 0.5 ? 1 : -1;
        double lean = s.rnd(1, 150, -0.14, 0.14);
        for (int line = 0; line < 5 && open < 1; line++) {
            double swing = up * 0.15 * Math.exp(-6.5 * t) * Math.cos(t * 62 + line * 0.5) * Math.min(1, t / 0.02);
            for (int i = 0; i < parts; i++) {
                double a = i * 2.0 / parts - 1;
                double b = (i + 1) * 2.0 / parts - 1;
                // They let go in the middle first, so the view is free again.
                if (Math.min(Math.abs(a), Math.abs(b)) < open - 0.001 || Math.max(Math.abs(a), Math.abs(b)) > grown
                + 0.001) {
                    continue;
                }
                int color = Colors.mix(TUNES[0], TUNES[4], (a + 1) / 2);
                string(s.solid, a, b, line, swing, lean, z, 0.012 * (1 - 0.6 * open), Colors.mix(color, Colors.WHITE, 0.55));
                string(s.glow, a, b, line, swing, lean, z - 0.005, 0.04, Colors.fade(color, 0.4));
            }
        }
        int first = (int) (s.rnd(2, 150) * TUNES.length);
        for (int i = 0; i < 5; i++) {
            double own = t - 0.03 - 0.045 * i;
            if (own < 0) {
                continue;
            }
            double side = i == 0 || i == 2 ? up : -up;
            double out = s.width + NOTE_PLACES[i][0] + s.rnd(i, 151, -0.04, 0.06);
            double x = side * Scene.lerp(0.16, out, Scene.out(own, 0, 0.24));
            // Thrown up hard, then they hang in the air and hop to a beat.
            double hop = Math.abs(Math.sin(own * 9 + i));
            double y = 0.12 + (NOTE_PLACES[i][1] + s.rnd(i, 152, -0.4, 0.4)) * glide(own, 6)
                    + 0.1 * hop * Math.min(1, own * 5);
            double size = (i == 0 ? 0.042 : 0.03) * Scene.pop(own, 0, 0.12) * (1 - Scene.ease(t, 0.7 + 0.04 * i, 0.11));
            double tall = 0.86 + 0.24 * hop;
            put(s, i % 2 == 0 ? NOTES : NOTE, Place.at(x, y, z - 0.12 * i, -side * 0.35 + 0.3 * Math.sin(own * 7), 0,
                    0.24 * Math.sin(own * 9 + i * 2), size).stretched(2 - tall, tall, 1.6),
                    shades(TUNES[(first + i) % TUNES.length]));
        }
    }

    /** One piece of a string, bent around the target. */
    private static void string(Brush brush, double a, double b, int line, double swing, double lean, double z, double half,
            int argb) {
        for (int c = 0; c < 4; c++) {
            double at = c < 2 ? a : b;
            // They run together at both ends.
            double y = 0.08 + (line - 2) * 0.085 * Math.sqrt(1.02 - at * at) + at * lean
            + swing * Math.cos(at * Math.PI / 2) + 0.05 * Math.sin(at * 3);
            brush.point(brush.plain, at * 0.86, y + (c == 0 || c == 3 ? half : -half), z + 0.06 - 0.5 * at * at, 0.5, 0.5,
                    argb);
        }
    }

    /** A blossom opens, spins and lets its petals go in a whirl around the target. */
    static void petals(Scene s, double t, double z) {
        double way = s.rnd(0, 90) > 0.5 ? 1 : -1;
        double turn = s.rnd(1, 90, 0, Math.TAU);
        double open = Scene.out(t, 0, 0.12);
        for (int i = 0; i < 5; i++) {
            double free = 0.13 + 0.018 * i;
            double own = Math.max(0, t - free);
            double angle = turn + i * Math.TAU / 5 + way * (3.4 * Math.min(t, free) * Math.min(t, free) * 10);
            double size = 0.043 * Scene.pop(t, 0, 0.1) * (1 - 0.35 * Scene.out(own, 0, 0.3)) * (1
                    - Scene.ease(t, 0.84 + 0.03 * i, 0.12));
            if (own == 0) {
                // Closed like a bud at first, then the petals fold out.
                petal(s, PETAL, Place.at(0, 0.1, z + 0.08, 0, 0, angle, size)
                        .with(Place.at(0, 0.8, 0.04 * i, 0, 1.35 - 1.2 * open, 0, 1)), BLOSSOM);
                continue;
            }
            sail(s, PETAL, own, angle + Math.PI / 2, way, 0.2, s.rnd(i, 91, 0.42, 0.62), z, size, i, BLOSSOM);
        }
        double heart = 0.13 * Scene.pop(t, 0.02, 0.08) * (1 - Scene.ease(t, 0.15, 0.08));
        for (int k = 0; k < 3; k++) {
            s.box(0, 0.1, z + 0.1 + 0.025 * k, heart * (1 - 0.3 * k), heart * (1 - 0.3 * k), 0.04, 0, 0, turn, POLLEN[k], s.solid);
        }
        for (int i = 0; i < 18; i++) {
            double own = t - 0.06 - 0.012 * i;
            if (own < 0) {
                break;
            }
            double size = s.rnd(i, 92, 0.034, 0.05) * Scene.out(own, 0, 0.08) * (1 - Scene.ease(t, 0.68 + 0.02 * i, 0.12));
            sail(s, SMALL_PETAL, own, turn + i * GOLDEN, way, 0.12, s.rnd(i, 93, 0.35, 0.8), z - 0.02 * i, size, i + 7,
                    i % 3 == 0 ? BLOSSOM : PALE);
        }
    }

    /** A petal is carried round and outwards, then rocks down to the floor. */
    private static void sail(Scene s, double[][] petal, double own, double angle, double way, double from, double far,
            double z,
            double size, int i, int[] colors) {
        double out = 1 - Math.exp(-7 * own);
        double a = angle + way * 1.9 * out;
        double r = from + far * out;
        double calm = Scene.ease(own, 0.12, 0.35);
        double rock = Math.sin(own * 7.5 + i * 1.7);
        double x = Math.cos(a) * r * 1.1 + 0.09 * rock * calm;
        // It sinks slowest at the ends of a swing, like a sheet of paper.
        double y = 0.1 + Math.sin(a) * r * 0.85 - calm * (0.5 * own + 0.035 * Math.cos(own * 15 + i * 3.4));
        petal(s, petal, Place.at(x, Math.max(floor(s) + 0.03, y), z - 0.25 * out * (1 - Math.sin(a)), 0.7 * rock * out,
                (0.55 * Math.cos(own * 7.5 + i * 1.7) - 0.25) * calm, a - Math.PI / 2 * way * (1 - calm) + rock * calm,
                size), colors);
    }

    /** Hollow like a spoon, with a fold along the middle: one half is in the light, the other in the shade. */
    private static void petal(Scene s, double[][] rows, Place at, int[] colors) {
        int n = rows.length;
        for (int row = 0; row < n; row++) {
            int tone = 1 + row * 4 / (n - 1);
            for (int side = -1; side <= 1; side += 2) {
                for (int c = 0; c < 4; c++) {
                    double x = rows[row][c < 2 ? 0 : 1];
                    double y = row + (c == 0 || c == 3 ? 1 : 0);
                    double z = 1.3 * y * y / n / n + x * 0.25;
                    s.solid.point(s.solid.plain, at.x(side * x, y, z), at.y(side * x, y, z), at.z(side * x, y, z),
                            Motes.Speck.THIN, 0.5, colors[side < 0 ? tone + 1 : tone]);
                }
            }
        }
    }

    /** A crystal of frost grows out of the hit, breaks and comes down with lumps of snow. */
    static void snow(Scene s, double t, double z) {
        double turn = s.rnd(0, 110, 0, Math.PI / 3);
        double way = s.rnd(1, 110) > 0.5 ? 1 : -1;
        double snap = 0.17;
        for (int i = 0; i < 6; i++) {
            double angle = turn + i * Math.PI / 3 + way * 0.35 * Scene.out(t, 0, snap);
            double own = Math.max(0, t - snap);
            double speed = s.rnd(i, 111, 1.5, 2.8);
            double x = Math.cos(angle) * (0.05 + speed * glide(own, 3.5));
            double y = 0.1 + Math.sin(angle) * (0.05 + speed * 0.7 * glide(own, 3.5)) + 0.7 * own - 3.1 * own * own;
            double size = (1 - 0.3 * Scene.ease(own, 0, 0.2)) * (1 - Scene.ease(t, 0.62 + 0.025 * i, 0.12));
            arm(s, x, Math.max(floor(s) + 0.05, y), z + 0.1 + 0.4 * glide(own, 4), size, own * s.rnd(i, 112, -5, 5),
                    own * s.rnd(i, 113, -4, 4),
                    angle - Math.PI / 2 + own * s.rnd(i, 114, -5, 5), t);
        }
        for (int i = 0; i < 13; i++) {
            boolean large = i < 5;
            double angle = turn + i * GOLDEN;
            double size = large ? s.rnd(i, 115, 0.12, 0.17) : s.rnd(i, 115, 0.04, 0.08);
            double up = s.rnd(i, 116, 0.6, 2.8);
            double pull = 13;
            double low = floor(s) + size * 0.2;
            double land = landing(0.1, up, pull, low);
            double run = Math.min(t, land);
            double x = Math.cos(angle) * (0.08 + s.rnd(i, 117, 2.2, 4) * glide(run, 4)) * (large ? 0.8 : 1);
            double w = z - 0.1 + s.rnd(i, 118, -0.3, 0.7) * run;
            double y = Math.max(low, 0.1 + up * t - pull / 2 * t * t);
            double flat = Scene.out(t, land, 0.1);
            double left = Scene.out(t, 0, 0.05) * (1 - Scene.ease(t, 0.68 + 0.01 * i, 0.12));
            Place at = Place.at(x, y, w, angle + run * 4, (1 - flat) * run * 6, 0, size / 4 * left)
                    .stretched(1 + 0.6 * flat, 1 - 0.55 * flat, 1 + 0.6 * flat);
            if (large) {
                put(s, LUMP, at, SNOW);
            } else {
                s.box(x, y, w, size * left * (1 + 0.6 * flat), size * left * (1 - 0.5 * flat),
                        size * left * (1 + 0.6 * flat),
                        angle + run * 4, (1 - flat) * run * 6, 0, SNOW[2 + i % 4], s.solid);
            }
        }
        s.light(Atlas.Sprite.GLOW, 0, 0.1, z, 0.6, 0, Colors.fade(ICE[1], 0.35 * (1 - Math.min(1, t / 0.2))));
    }

    /** One arm of the crystal with two pairs of twigs, which grow after the stem has passed them. */
    private static void arm(Scene s, double x, double y, double z, double size, double yaw, double pitch, double roll,
            double t) {
        double length = 0.5 * Scene.out(t, 0, 0.1);
        Place at = Place.at(x, y, z, yaw, pitch, roll, 1);
        if (size <= 0) {
            return;
        }
        twig(s, at, 0, 0, length * size, 0.052 * size, yaw, pitch, roll, 0, ICE[3]);
        for (int k = 0; k < 2; k++) {
            double from = (k == 0 ? 0.2 : 0.34) * size;
            double twig = (k == 0 ? 0.19 : 0.12) * Scene.out(t, 0.04 + 0.03 * k, 0.07) * size;
            twig(s, at, 0, from, twig, 0.04 * size, yaw, pitch, roll, 0.95, ICE[k == 0 ? 1 : 2]);
            twig(s, at, 0, from, twig, 0.04 * size, yaw, pitch, roll, -0.95, ICE[k == 0 ? 2 : 3]);
        }
        double tip = 0.085 * Scene.pop(t, 0.06, 0.07) * size;
        double ty = length * size;
        s.box(at.x(0, ty, 0), at.y(0, ty, 0), at.z(0, ty, 0), tip, tip, tip * 0.7, yaw, pitch, roll + Math.PI / 4, ICE[4],
                s.solid);
    }

    /** A straight piece that starts at a point of the arm and leans away from it. */
    private static void twig(Scene s, Place at, double px, double py, double length, double thick, double yaw, double pitch,
            double roll, double lean, int argb) {
        double mx = px - Math.sin(lean) * length / 2;
        double my = py + Math.cos(lean) * length / 2;
        s.box(at.x(mx, my, 0), at.y(mx, my, 0), at.z(mx, my, 0), thick, length, thick * 0.8, yaw, pitch, roll + lean, argb,
                s.solid);
    }

    /** A splash of thick ink: arms shoot out, tear off into drops, and the drops fall and blot the floor. */
    static void ink(Scene s, double t, double z) {
        int arms = 7;
        double[] ball = new double[(arms * 5 + 1) * 3];
        double turn = s.rnd(0, 120, 0, Math.TAU);
        int n = 0;
        ball[n++] = 0;
        ball[n++] = 0.1 - 0.5 * t * t;
        ball[n++] = 0.16 * Scene.out(t, 0, 0.03) * (1 - Scene.ease(t, 0.06, 0.15));
        for (int i = 0; i < arms; i++) {
            double angle = turn + Math.TAU * (i + s.rnd(i, 121, -0.22, 0.22)) / arms;
            double speed = s.rnd(i, 122, 7.5, 13);
            double size = s.rnd(i, 123, 0.075, 0.12);
            for (int k = 0; k < 5; k++) {
                // The ones behind the tip are slower and thinner, so the arm stretches until it tears.
                double share = 1 - 0.17 * k;
                double thin = k == 0 ? 1 : (0.85 - 0.06 * k) * (1 - Scene.ease(t, 0.07 + 0.02 * k, 0.17));
                double x = Math.cos(angle) * speed * share * glide(t, 13);
                double y = 0.1 + Math.sin(angle) * speed * 0.8 * share * glide(t, 13) + 0.5 * t
                        - 5.5 * t * t * (0.75 + 0.25 * share);
                double r = size * thin * Scene.out(t, 0, 0.05);
                double under = floor(s) - y;
                if (k == 0 && under > -0.03) {
                    double wide = size * (1.5 + 1.8 * Math.min(1, Math.max(0, under) / 0.16)) * (1
                            - Scene.ease(t, 0.7 + 0.015 * i, 0.12));
                    double w = z + 0.25 * s.rnd(i, 124, -1, 1);
                    double low = floor(s) + 0.012 + i * 0.002;
                    s.box(x, low, w, wide, 0.02, wide * 0.62, 0, 0, 0, INK[1], s.solid);
                    s.box(x + wide * 0.08, low + 0.0008, w, wide * 0.62, 0.02, wide * 0.95, 0, 0, 0, INK[1], s.solid);
                    s.box(x - wide * 0.16, low + 0.004, w - wide * 0.14, wide * 0.3, 0.02, wide * 0.1, 0, 0, 0, INK[4],
                            s.solid);
                    continue;
                }
                if (r > 0) {
                    ball[n++] = x;
                    ball[n++] = y;
                    ball[n++] = r;
                }
            }
        }
        splash(s, ball, n, z);
    }

    /** Draws all balls as one liquid: where they come close they melt into each other. */
    private static void splash(Scene s, double[] ball, int n, double z) {
        double cell = 0.048;
        int wide = 21;
        int low = (int) Math.ceil(floor(s) / cell);
        for (int gy = low; gy <= 19; gy++) {
            int from = Integer.MAX_VALUE;
            for (int gx = -wide; gx <= wide + 1; gx++) {
                double f = gx > wide ? 0 : thick(ball, n, gx * cell, gy * cell);
                if (f > 1) {
                    from = Math.min(from, gx);
                    boolean lit = f < 5 && thick(ball, n, (gx - 1) * cell, (gy + 2) * cell) < 1
                            && thick(ball, n, (gx + 1) * cell, (gy - 1) * cell) > 1;
                    if (lit || f > 9) {
                        double x = gx * cell;
                        double half = cell / 2;
                        double w = z + 0.08 - 0.3 * x * x + 0.045;
                        int color = lit ? INK[f > 2.4 ? 5 : 4] : INK[2];
                        for (int c = 0; c < 4; c++) {
                            s.solid.point(s.solid.plain, x + (c < 2 ? -half : half), gy * cell
                                    + (c == 0 || c == 3 ? half : -half), w,
                                    0.5, 0.5, color);
                        }
                    }
                } else if (from <= wide) {
                    double middle = (from + gx - 1) / 2.0 * cell;
                    s.box(middle, gy * cell, z + 0.08 - 0.3 * middle * middle, (gx - from) * cell, cell, 0.07, 0, 0, 0,
                            INK[1], s.solid);
                    from = Integer.MAX_VALUE;
                }
            }
        }
    }

    private static double thick(double[] ball, int n, double x, double y) {
        double sum = 0;
        for (int i = 0; i < n; i += 3) {
            double dx = x - ball[i];
            double dy = y - ball[i + 1];
            double near = ball[i + 2] * ball[i + 2] / (dx * dx + dy * dy + 1e-4);
            sum += near * near;
        }
        return sum;
    }

    /** One soul is knocked out of the target, looks shocked and winds upwards; a smaller one follows. */
    static void souls(Scene s, double t, double z) {
        double side = s.rnd(0, 140) > 0.5 ? 1 : -1;
        // The place it slips out of closes behind it.
        double p = t / 0.26;
        if (p < 1) {
            int parts = 16;
            double r = 0.12 + 0.34 * Scene.out(p, 0, 1);
            for (int i = 0; i < parts; i++) {
                double a = Math.TAU * i / parts;
                double b = Math.TAU * (i + 0.8) / parts;
                s.bar(Math.cos(a) * r, 0.1 + Math.sin(a) * r, z + 0.05, Math.cos(b) * r, 0.1 + Math.sin(b) * r, z + 0.05,
                        0.05 * (1 - p), SOUL[p < 0.4 ? 5 : 4], s.solid);
            }
            s.light(Atlas.Sprite.GLOW, 0, 0.1, z, 0.7, 0, Colors.fade(SOUL[3], 0.5 * (1 - p)));
        }
        soul(s, t, z, side, 0.036, 0);
        soul(s, t - 0.12, z, -side, 0.022, 1);
        for (int i = 0; i < 9; i++) {
            double life = s.rnd(i, 145, 0.35, 0.8);
            double angle = i * GOLDEN;
            double left = 1 - Math.min(1, t / life);
            HitEffects.hot(s, Math.cos(angle) * 3.2 * glide(t, 5.5) + 0.03 * Math.sin(t * 11 + i),
                    0.1 + Math.sin(angle) * 1.8 * glide(t, 5.5) + 0.9 * t * t, z - 0.3 * s.rnd(i, 146), 0.045 * left, 0, 0,
                    SOUL[3 + i % 3]);
        }
    }

    private static void soul(Scene s, double t, double z, double side, double size, int i) {
        if (t < 0) {
            return;
        }
        double end = 0.74 - 0.12 * i;
        double gone = Scene.ease(t, end, 0.16);
        double grow = Scene.pop(t, 0, 0.14) * (1 - gone);
        double far = s.width + s.rnd(i, 141, 0.26, 0.4);
        double rise = s.rnd(i, 142, 0.8, 1.05);
        double[] head = path(t, side, far, rise, z);
        double[] ahead = path(t + 0.03, side, far, rise, z);
        double lean = Math.clamp(-(ahead[0] - head[0]) * 5, -0.7, 0.7);
        // The tail runs through the places where the head was.
        for (int k = 7; k >= 1; k--) {
            double[] q = path(t - 0.028 * k, side, far, rise, z);
            double drop = size * (3.2 + 1.7 * k);
            double wide = size * (9.4 - 1.2 * k) * grow;
            double sway = size * 1.1 * Math.sin(t * 15 - k * 0.9) * k / 7;
            s.box(q[0] + sway, q[1] - drop * grow, q[2] - 0.01 * k, wide, size * 2.6 * grow, wide * 0.62, side * -0.25, 0,
                    lean * 0.6,
                    SOUL[Math.max(1, 5 - (k + 1) / 2)], s.solid);
        }
        put(s, GHOST, Place.at(head[0], head[1], head[2], side * -0.3 + 0.2 * Math.sin(t * 8), 0, lean * 0.6, size * grow),
                SOUL);
        for (int k = -1; k <= 1; k += 2) {
            double wag = 0.5 * Math.sin(t * 17 + k);
            s.box(head[0] + k * size * 6.6 * grow, head[1] - size * (2.2 - wag * 1.4) * grow, head[2] + size * 1.5,
                    size * 3 * grow,
                    size * 2 * grow, size * 2 * grow, 0, 0, k * (0.5 + wag), SOUL[k < 0 ? 5 : 4], s.solid);
        }
        s.light(Atlas.Sprite.GLOW, head[0], head[1], head[2] - 0.08, size * 13 * grow, 0, Colors.fade(SOUL[3], 0.32));
    }

    private static double[] path(double t, double side, double far, double rise, double z) {
        double own = Math.max(0, t);
        double out = Scene.out(own, 0, 0.36);
        return new double[] {side * far * out + 0.09 * Math.sin(own * 9) * out, 0.05 + rise * own * (0.5 + 0.7 * own),
            Scene.lerp(z + 0.12, 0.1, out)};
    }

    /** A large coin is flipped into the air, comes down on its edge and rattles flat between small ones. */
    static void coins(Scene s, double t, double z) {
        double side = s.rnd(0, 150) > 0.5 ? 1 : -1;
        double size = 0.04;
        double pull = 15;
        double up = s.rnd(1, 153, 2.5, 3);
        double low = floor(s);
        double tilt = 1.15;
        double radius = size * 6.5;
        double land = landing(0.1, up, pull, low + radius * Math.sin(tilt));
        double left = Scene.pop(t, 0, 0.07) * (1 - Scene.ease(t, 0.87, 0.1));
        double x = side * (s.width + 0.3) * (1 - Math.exp(-7 * t));
        double w = Scene.lerp(z + 0.1, 0.2, Scene.out(t, 0, 0.3));
        if (t < land) {
            double p = t / land;
            // Turned so that it meets the floor exactly as the rattling begins.
            put(s, BIG_COIN, Place.at(x, 0.1 + up * t - pull / 2 * t * t, w, 0.6 * p,
                    -(Math.PI * 2 + Math.PI / 2 - tilt) * p, side * -0.3 * (1 - p), size * left), GOLD);
        } else {
            double own = t - land;
            double lie = tilt * Math.pow(Math.max(0, 1 - own / 0.3), 1.4);
            put(s, BIG_COIN, Place.at(x, low + radius * Math.sin(lie) + size, w, 0.6
                    + side * (9 * own + 40 * own * own) * Math.min(1, lie * 6),
                    -Math.PI / 2 + lie, 0, size * left), GOLD);
            glint(s, x - 0.08, low + radius * Math.sin(lie) + 0.12, w + 0.1, 0.34, (own - 0.02) / 0.2, GOLD[5]);
        }
        glint(s, x + 0.1, 0.24 + up * t - pull / 2 * t * t, w + 0.3, 0.3, (t - 0.1) / 0.16, GOLD[6]);
        // Short rays around the place where it was struck.
        for (int i = 0; i < 8 && t < 0.13; i++) {
            double angle = (i + 0.5) * Math.PI / 4;
            double far = (i % 2 == 0 ? 0.52 : 0.4) * Scene.out(t, 0, 0.09);
            double near = far * (0.5 + 0.5 * Scene.ease(t, 0.04, 0.09));
            s.bar(Math.cos(angle) * near, 0.1 + Math.sin(angle) * near, z, Math.cos(angle) * far, 0.1
                    + Math.sin(angle) * far, z,
                    0.05, GOLD[i % 2 == 0 ? 5 : 4], s.solid);
        }
        for (int i = 0; i < 6; i++) {
            double way = i % 2 == 0 ? -side : side;
            double rise = s.rnd(i, 154, 1.2, 3.8);
            double small = s.rnd(i, 155, 0.022, 0.027);
            double down = landing(0.1, rise, pull, low + small * 2);
            double hop = t - down;
            double cx = way * s.rnd(i, 151, 0.4, 0.95) * (1 - Math.exp(-8 * Math.min(t, down + 0.12)));
            double cy = hop < 0 ? 0.1 + rise * t - pull / 2 * t * t : low + small
                    + Math.max(0, hop * 1.3 - pull / 2 * hop * hop);
            double calm = Scene.ease(hop, 0.05, 0.13);
            double turn = Math.min(t, down + 0.1) * s.rnd(i, 156, 10, 16) + i;
            put(s, COIN, Place.at(cx, cy + small * 2.5 * (1 - calm), z * 0.5 + s.rnd(i, 157, -0.3, 0.5) * Math.min(1, t * 3),
                    turn * (1 - calm), -Math.PI / 2 * calm, 0.4 * i,
                    small * Scene.out(t, 0, 0.08) * (1 - Scene.ease(t, 0.76 + 0.02 * i, 0.09))), GOLD);
        }
    }

    /** One pixel is struck and splits, and its parts split again. They move in steps, as on an old screen. */
    static void pixels(Scene s, double t, double z) {
        int[] c = shades(s.color);
        int[] hot = {c[3], c[4], c[4], c[5], c[5], c[6], c[6]};
        int[] deep = {c[0], c[1], c[1], c[2], c[3], c[4], c[4]};
        boolean cross = s.rnd(0, 180) > 0.5;
        double step = Math.floor(t * 30 + 0.001) / 30;
        double first = 0.066;
        double second = 0.166;
        if (step < first) {
            block(s, 0, 0.1, z + 0.12, step < 0.03 ? 0.26 : 0.38, hot);
        }
        for (int i = 0; i < 4; i++) {
            double angle = (i + (cross ? 0 : 0.5)) * Math.PI / 2;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double far = 0.14 + 3.4 * glide(Math.min(step, second) - first, 7);
            if (step >= first && step < second) {
                block(s, cos * far, 0.1 + sin * far, z + 0.08, 0.2, step < 0.1 ? hot : c);
                // Smaller squares trail back to where it came from.
                block(s, cos * far * 0.62, 0.1 + sin * far * 0.62, z, 0.12, step < 0.1 ? c : deep);
                block(s, cos * far * 0.32, 0.1 + sin * far * 0.32, z - 0.03, step < 0.13 ? 0.07 : 0, deep);
            } else if (step >= second) {
                double own = step - second;
                for (int k = 0; k < 4; k++) {
                    int id = i * 4 + k;
                    double turn = angle + (k - 1.5) * 0.6 + s.rnd(id, 181, -0.2, 0.2);
                    double speed = (k == 1 ? 2.2 : k == 2 ? 3.2 : 1.5) * s.rnd(id, 182, 0.75, 1.3);
                    double size = k == 1 ? 0.17 : k == 2 ? 0.12 : 0.075;
                    // Gone in three steps, not faded.
                    double old = t - 0.5 - 0.014 * id;
                    size *= old < 0 ? 1 : old < 0.03 ? 0.66 : old < 0.06 ? 0.33 : 0;
                    // The larger ones leave smaller squares behind on their way.
                    for (int echo = 0; echo < (k == 1 || k == 2 ? 3 : 1); echo++) {
                        double then = own - echo * 0.05;
                        if (then < 0 || echo > 0 && own > 0.3) {
                            break;
                        }
                        double out = 0.08 + speed * glide(then, 4.5);
                        double x = cos * far + Math.cos(turn) * out;
                        double y = 0.1 + sin * far + Math.sin(turn) * out + 1.1 * then - 6.5 * then * then;
                        block(s, x, Math.max(floor(s) + size / 2, y), z + 0.05
                                + 0.5 * glide(then, 4) * s.rnd(id, 183, -1, 1),
                                size * (1 - 0.3 * echo), own < 0.034 ? hot : echo > 0 || k == 0 ? deep : k == 3 ? hot : c);
                    }
                }
            }
        }
        if (t < 0.2) {
            s.light(Atlas.Sprite.GLOW, 0, 0.1, z, 0.7, 0, Colors.fade(s.color, 0.45 * (1 - t / 0.2)));
        }
    }

    /** Places jump from cell to cell of one grid. */
    private static void block(Scene s, double x, double y, double z, double size, int[] colors) {
        double grid = 0.033;
        if (size > 0) {
            put(s, BLOCK, Place.at(Math.round(x / grid) * grid, Math.round(y / grid) * grid, Math.round(z / grid) * grid,
                    0, 0, 0,
                    size / 4), colors);
        }
    }
}
