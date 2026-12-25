package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Floating ambience around the camera and the aura around the player. */
public final class Motes {
    private static final double BOX = 24;
    private static final int AMBIENT_COUNT = 230;

    private Motes() {
    }

    /**
     * Each speck's place depends only on its number and the time, wrapped into a box around the camera. Nothing is
     * stored or simulated, so the cost stays the same however long you play.
     */
    public static void ambience(Visuals.Ambience style, long millis, double camX, double camY, double camZ, int color,
                                Brush brush) {
        if (style == Visuals.Ambience.NONE) {
            return;
        }
        double t = millis / 1000.0;
        int hot = Colors.mix(color, Colors.WHITE, 0.6);
        int[] petal = painted(color);
        int[] pale = painted(Colors.mix(color, Colors.WHITE, 0.5));
        int[][] leaves = {petal, painted(Colors.mix(color, 0xFFD9482E, 0.6)), painted(Colors.mix(color, 0xFFFFD35E, 0.55))};
        for (int i = 0; i < AMBIENT_COUNT; i++) {
            double r1 = Noise.at(i, 1);
            double r2 = Noise.at(i, 2);
            double r3 = Noise.at(i, 3);
            double phase = r1 * Math.TAU;
            double sway = Math.sin(t * (0.4 + r2 * 0.5) + phase) + (matte(style) ? t * 0.35 : 0);
            double vertical = switch (style) {
                case NONE -> 0;
                case FIREFLIES -> 0.6 * Math.sin(t * 0.5 + phase * 2);
                case EMBERS -> t * (0.5 + r2 * 0.5);
                case STARDUST -> -t * (0.25 + r3 * 0.35);
                case PETALS -> -t * (0.45 + r3 * 0.35);
                case SNOW -> -t * (0.8 + r3 * 0.6);
                case LEAVES -> -t * (0.55 + r3 * 0.45);
            };
            double x = wrap(r1 * BOX + sway * 0.9 - camX);
            double y = wrap(r2 * BOX + vertical - camY);
            double z = wrap(r3 * BOX + Math.cos(t * 0.35 + phase) * 0.9 - camZ);
            double distance = Math.sqrt(x * x + y * y + z * z);
            // Fades out at the edge of the box, where specks jump sides, and right in front of the eyes.
            double fade = Math.clamp((BOX / 2 - distance) / 3, 0, 1) * Math.clamp((distance - 1) / 1.5, 0, 1);
            double blink = Math.pow(0.5 + 0.5 * Math.sin(t * (1 + r3 * 1.5) + phase * 3), 2);
            // Matter shrinks instead of fading, so its pixels stay crisp to the end.
            double near = Math.sqrt(fade);
            switch (style) {
                case NONE -> {
                }
                case FIREFLIES -> {
                    brush.billboard(Sprite.GLOW, x, y, z, 0.24, 0, Colors.fade(color, 0.6 * fade * blink));
                    brush.billboard(brush.plain, x, y, z, 0.02 * Math.sqrt(fade * blink), 0, hot);
                }
                case EMBERS -> {
                    double flicker = 0.7 + 0.3 * Math.sin(t * 9 + phase * 5);
                    brush.billboard(Sprite.GLOW, x, y, z, 0.13 + 0.05 * r3, 0, Colors.fade(color, fade * 0.6 * flicker));
                    // A square crumb with a smaller, hotter one inside.
                    double size = (0.018 + 0.02 * r2) * near;
                    brush.billboard(brush.plain, x, y, z, size, 0, Colors.fade(color, flicker));
                    brush.billboard(brush.plain, x, y, z, size * 0.5, 0, Colors.fade(hot, flicker));
                }
                case STARDUST -> {
                    double shine = fade * (0.25 + 0.75 * blink);
                    brush.billboard(Sprite.SPARK, x, y, z, 0.12 + 0.12 * r2, 0, Colors.fade(hot, shine * 0.7));
                    brush.billboard(brush.plain, x, y, z, (0.014 + 0.01 * r2) * Math.sqrt(shine), 0, Colors.WHITE);
                }
                case PETALS -> SMALL_PETAL.draw(brush, x, y, z, (0.04 + 0.02 * r2) * near, t * (0.5 + r2) + phase,
                        t * (0.9 + r3) + phase * 3, phase, i % 3 == 0 ? pale : petal);
                case LEAVES -> LEAF.draw(brush, x, y, z, (0.034 + 0.018 * r2) * near, t * (0.6 + r2) + phase,
                        t * (0.8 + r3) + phase * 3, phase, leaves[i % leaves.length]);
                case SNOW -> {
                    if (i % 4 == 0) {
                        FLAKE.draw(brush, x, y, z, (0.018 + 0.011 * r2) * near, phase + t * (r3 - 0.5),
                                0.3 * Math.sin(t + phase), t * (r3 - 0.5) * 2 + phase, ICE);
                    } else {
                        brush.billboard(brush.plain, x, y, z, (0.018 + 0.026 * r2) * near, 0,
                                i % 3 == 0 ? FROST[2] : FROST[4]);
                    }
                }
            }
        }
    }

    /** Things made of matter cover what is behind them; the rest is light and adds to it. */
    public static boolean matte(Visuals.Ambience style) {
        return style == Visuals.Ambience.PETALS || style == Visuals.Ambience.SNOW || style == Visuals.Ambience.LEAVES;
    }

    public static boolean matte(Visuals.Aura style) {
        return style == Visuals.Aura.PETALS;
    }

    /** Drawn around the player's feet position. */
    public static void aura(Visuals.Aura style, long millis, double x, double y, double z, int color, Brush brush) {
        double t = millis / 1000.0;
        int hot = Colors.mix(color, Colors.WHITE, 0.6);
        switch (style) {
            case NONE -> {
            }
            case ORBIT -> {
                for (int comet = 0; comet < 3; comet++) {
                    for (int tail = 29; tail >= 0; tail--) {
                        double at = t * 2.4 - tail * 0.045 + comet * Math.TAU / 3;
                        double height = 1 + 0.6 * Math.sin(at * 0.7 + comet * 2);
                        double left = 1 - tail / 30.0;
                        double cx = x + Math.cos(at) * 0.78;
                        double cz = z + Math.sin(at) * 0.78;
                        brush.billboard(Sprite.GLOW, cx, y + height, cz, 0.04 + 0.13 * left, 0,
                                Colors.fade(color, 0.4 * left * left));
                        // The tail is made of squares that break away from its line towards the end.
                        double loose = 0.07 * (1 - left);
                        brush.billboard(brush.plain, cx + loose * Math.sin(tail * 2.4),
                                y + height + loose * Math.cos(tail * 4.1), cz, 0.008 + 0.032 * left, 0,
                                Colors.fade(tail < 4 ? hot : color, 0.25 + 0.75 * left));
                    }
                    double at = t * 2.4 + comet * Math.TAU / 3;
                    double height = 1 + 0.6 * Math.sin(at * 0.7 + comet * 2);
                    GLINT.draw(brush, x + Math.cos(at) * 0.78, y + height, z + Math.sin(at) * 0.78, 0.04, t * 3, 0, 0,
                            Colors.WHITE, hot, color);
                }
            }
            case RISING -> {
                brush.ground(Sprite.GLOW, x, y + 0.03, z, 1.2, 0, Colors.fade(color, 0.5));
                for (int i = 0; i < 38; i++) {
                    double life = (t * (0.3 + Noise.at(i, 4) * 0.3) + Noise.at(i, 5)) % 1;
                    double angle = Noise.at(i, 6) * Math.TAU + life * 1.8;
                    double radius = 0.45 + Noise.at(i, 7) * 0.4;
                    double shine = Math.sin(life * Math.PI);
                    double cx = x + Math.cos(angle) * radius;
                    double cz = z + Math.sin(angle) * radius;
                    if (i % 4 == 0) {
                        double size = 0.03 * (1 - life * 0.4);
                        GLINT.draw(brush, cx, y + life * 2.2, cz, size, angle, 0, 0, Colors.fade(Colors.WHITE, shine),
                                Colors.fade(hot, shine), Colors.fade(color, shine));
                    } else {
                        // Each square pulls a thin line of light behind it.
                        double size = (0.014 + 0.016 * Noise.at(i, 8)) * (1 - life * 0.5);
                        brush.billboard(brush.plain, cx, y + life * 2.2, cz, size, 0, Colors.fade(hot, shine));
                        for (int k = 1; k <= 3; k++) {
                            brush.billboard(brush.plain, cx, y + life * 2.2 - k * size * 2.6, cz, size * (1 - k * 0.24), 0,
                                    Colors.fade(color, shine * (0.7 - k * 0.18)));
                        }
                    }
                    brush.billboard(Sprite.GLOW, cx, y + life * 2.2, cz, 0.09 * (1 - life * 0.5), 0,
                            Colors.fade(color, 0.6 * shine));
                }
            }
            case SIGIL -> {
                brush.ground(Sprite.GLOW, x, y + 0.02, z, 1.7, 0, Colors.fade(color, 0.4));
                brush.ground(Sprite.SIGIL, x, y + 0.03, z, 1.35, t * 0.35, color);
                double pulse = t * 0.5 % 1;
                brush.ground(Sprite.RING, x, y + 0.035, z, 0.4 + 1.3 * pulse, 0, Colors.fade(hot, 0.6 * (1 - pulse)));
                veil(brush, x, y + 0.03, z, 1.25, 0.75, t, color);
                for (int i = 0; i < 20; i++) {
                    double life = (t * 0.45 + Noise.at(i, 10)) % 1;
                    double angle = i * 2.399963 + t * 0.35;
                    brush.billboard(brush.plain, x + Math.cos(angle) * 1.25, y + 0.05 + life * 1.1,
                            z + Math.sin(angle) * 1.25, 0.022 * (1 - life), 0,
                            Colors.fade(i % 3 == 0 ? hot : color, Math.min(1, life * 6)));
                }
            }
            case PETALS -> {
                int[] petal = painted(color);
                int[] pale = painted(Colors.mix(color, Colors.WHITE, 0.5));
                int[] blossom = {petal[1], petal[2], petal[3], petal[4], Colors.WHITE, 0xFFFFD35E};
                for (int i = 0; i < 46; i++) {
                    double life = (t * 0.16 + Noise.at(i, 11)) % 1;
                    double angle = i * 2.4 + life * 9;
                    double radius = 0.55 + 0.5 * Noise.at(i, 12) + 0.25 * life;
                    double size = Math.min(1, Math.sin(life * Math.PI) * 3);
                    double cx = x + Math.cos(angle) * radius;
                    double cz = z + Math.sin(angle) * radius;
                    double cy = y + 0.05 + life * 2.3;
                    if (i % 6 == 0) {
                        FLOWER.draw(brush, cx, cy, cz, 0.018 * size, Math.PI / 2 - angle, 0.5 * Math.sin(t * 2 + i), t + i,
                                blossom);
                    } else {
                        SMALL_PETAL.draw(brush, cx, cy, cz, (0.026 + 0.012 * Noise.at(i, 13)) * size, angle * 2, t * 2 + i,
                                i, i % 3 == 0 ? pale : petal);
                    }
                }
            }
            case FLAMES -> {
                brush.ground(Sprite.GLOW, x, y + 0.03, z, 1.5, 0, Colors.fade(color, 0.6));
                // Light adds up, so the outer tones are faint and only the heart of a flame gets close to white.
                int[] fire = {Colors.fade(color, 0.22), Colors.fade(color, 0.4), Colors.fade(color, 0.62),
                        Colors.fade(color, 0.85), Colors.mix(color, hot, 0.5), hot};
                for (int i = 0; i < 14; i++) {
                    double angle = Math.TAU * (i + 0.6 * Noise.at(i, 14)) / 14;
                    double radius = 0.58 + 0.3 * Noise.at(i, 15);
                    double life = (t * (0.7 + 0.4 * Noise.at(i, 16)) + Noise.at(i, 17)) % 1;
                    double tall = (0.6 + 0.6 * Noise.at(i, 18)) * Math.pow(Math.sin(life * Math.PI), 0.6);
                    Speck frame = FLAMES[Math.floorMod((int) (t * 12) + i, 3)];
                    double size = 0.068 * tall;
                    // Turned along the circle, so the flames stand around the player like a crown.
                    frame.draw(brush, x + Math.cos(angle) * radius, y + 0.02 + frame.height * size / 2 + 0.12 * life,
                            z + Math.sin(angle) * radius, size, Math.PI / 2 - angle, 0, 0, fire);
                }
                for (int i = 0; i < 22; i++) {
                    double life = (t * 0.55 + Noise.at(i, 19)) % 1;
                    double angle = Noise.at(i, 20) * Math.TAU + life * 2;
                    double cx = x + Math.cos(angle) * 0.78;
                    double cz = z + Math.sin(angle) * 0.78;
                    brush.billboard(brush.plain, cx, y + 0.2 + life * 1.9, cz, 0.024 * (1 - life), 0,
                            i % 2 == 0 ? hot : color);
                    brush.billboard(Sprite.GLOW, cx, y + 0.2 + life * 1.9, cz, 0.09 * (1 - life), 0,
                            Colors.fade(color, 0.5));
                }
            }
        }
    }

    /** A soft curtain of light standing on the edge of the sigil. */
    private static void veil(Brush brush, double x, double y, double z, double r, double height, double t, int color) {
        int sides = 48;
        for (int i = 0; i < sides; i++) {
            double a = Math.TAU * i / sides;
            double b = Math.TAU * (i + 1) / sides;
            int ca = Colors.fade(color, 0.1 + 0.3 * Noise.smooth(i / 3.0 + t * 1.5, 16, 9));
            int cb = Colors.fade(color, 0.1 + 0.3 * Noise.smooth((i + 1) / 3.0 + t * 1.5, 16, 9));
            brush.point(Sprite.SOLID, x + Math.cos(a) * r, y, z + Math.sin(a) * r, 0.5, 0.5, ca);
            brush.point(Sprite.SOLID, x + Math.cos(b) * r, y, z + Math.sin(b) * r, 0.5, 0.5, cb);
            brush.point(Sprite.SOLID, x + Math.cos(b) * r, y + height, z + Math.sin(b) * r, 0.5, 0.5, cb & 0xFFFFFF);
            brush.point(Sprite.SOLID, x + Math.cos(a) * r, y + height, z + Math.sin(a) * r, 0.5, 0.5, ca & 0xFFFFFF);
        }
    }

    private static double wrap(double value) {
        return value - Math.floor(value / BOX + 0.5) * BOX;
    }

    // ---- little pictures that several effects share. 0 is the outline or the darkest colour.

    static final int[] ROSE = {0xFF7A1238, 0xFFC4244E, 0xFFF23C64, 0xFFFF6C88, 0xFFFFA8B8, 0xFFFFFFFF};
    static final int[] FIRE = {0xFF6E1410, 0xFFC4300E, 0xFFF26A12, 0xFFFFA824, 0xFFFFE066, 0xFFFFFBD8};
    static final int[] FROST = {0xFF5E8FC0, 0xFF93BEE2, 0xFFC4E2F4, 0xFFF2FAFF, 0xFFFFFFFF};
    static final int[] BLOSSOM = {0xFFB04A78, 0xFFE0749E, 0xFFF79CBC, 0xFFFFC2D6, 0xFFFFE6EE, 0xFFFFD35E};
    static final int[] PALE = {0xFFE0749E, 0xFFF79CBC, 0xFFFFC2D6, 0xFFFFE6EE, 0xFFFFFFFF, 0xFFFFE08A};
    /** For the snowflake picture. */
    static final int[] ICE = {0xFF93BEE2, 0xFFC4E2F4, 0xFFF2FAFF, 0xFFFFFFFF};

    static final Speck STAR = Speck.outlined(2.4, 2,
            "....4....",
            "...444...",
            "...443...",
            "544433332",
            ".5443332.",
            "..43332..",
            "..33222..",
            ".332.221.",
            ".32...11.");
    static final Speck GLINT = new Speck(0, "..2..", "..1..", "21012", "..1..", "..2..");
    static final Speck HEART = Speck.outlined(2.4, 1,
            ".33.32.",
            "3543322",
            "3433322",
            "3333221",
            ".33221.",
            "..221..",
            "...1...");
    static final Speck PETAL = new Speck(0, ".3.4.", "33444", "23344", "22334", ".123.", "..1..");
    static final Speck FLOWER = new Speck(0,
            "...33.33...",
            "...33333...",
            "33.13331.44",
            "33311311444",
            ".331555134.",
            "..1155511..",
            ".231555132.",
            "2221131122.",
            "222.121.222",
            ".22.222.22.",
            "....222....");
    /** Simple ones with fewer quads, for things that are drawn in large numbers. */
    static final Speck SMALL_STAR = new Speck(2, 1, "...4...", "..443..", "4443332", ".44332.", ".43.32.", ".3...2.");
    static final Speck SMALL_HEART = new Speck(2.4, 1, ".44.33.", "4543332", "4433332", ".33322.", "..322..", "...2...");
    static final Speck SMALL_PETAL = new Speck(0, "33..", "3332", "3322", ".222", "...1");
    static final Speck LEAF = new Speck(0, "..4..", ".342.", "33422", ".342.", "33422", ".342.", "..1..", ".1...");
    static final Speck[] FLAMES = {
        new Speck(0,
                "....0..",
                "...1...",
                "0..11..",
                "..12..0",
                ".1221..",
                ".1232.1",
                "12332.1",
                "1234321",
                "1345431",
                ".24542."),
        new Speck(0,
                "..0....",
                "...1...",
                "...21..",
                ".1.21.0",
                "0.1221.",
                "1.2321.",
                "1.23321",
                "1234321",
                "1345431",
                ".24542."),
        new Speck(0,
                ".......",
                "...0..0",
                "..11...",
                ".0.21..",
                "..1221.",
                "11.232.",
                ".233321",
                "1234321",
                "1345431",
                ".24542.")};
    static final Speck FLAKE = new Speck(0,
            "...3.3...",
            "....3....",
            "..2.3.2..",
            "3..232..3",
            ".3333333.",
            "3..232..3",
            "..2.3.2..",
            "....3....",
            "...3.3...");

    /** From dark to light with an outline first and white last, for Speck pictures in a chosen colour. */
    static int[] painted(int color) {
        int[] r = Pix.ramp(color & 0xFFFFFF, 6);
        return new int[] {Colors.mix(r[0], r[1], 0.75), Colors.mix(r[1], r[2], 0.45), Colors.mix(r[2], color, 0.6),
                Colors.mix(color, Colors.WHITE, 0.14), Colors.mix(color, Colors.WHITE, 0.55), Colors.WHITE};
    }

    /** One step lighter, for things that shine by themselves. */
    static int[] bright(int color) {
        int[] c = painted(color);
        return new int[] {c[1], c[2], c[3], c[4], c[5], c[5]};
    }

    /**
     * A small pixel picture, flat or with thickness, that is drawn cube by cube. Each digit is the number of a colour in
     * the palette it is drawn with; anything else is empty. Neighbouring pixels of one colour share a quad.
     */
    static final class Speck {
        /** Flat pictures use this place in the plain spot, which tells whoever lights them that they are thin as paper. */
        static final double THIN = 0.25;
        private final List<float[]> quads = new ArrayList<>();
        private final double spot;
        final int width;
        final int height;

        /** deep is the thickness in pixels; 0 makes a flat picture seen from both sides. */
        Speck(double deep, String... rows) {
            this(deep, -1, rows);
        }

        /** side is the colour of all sides, or -1 when each side pixel takes the colour of its front. */
        private Speck(double deep, int side, String... rows) {
            height = rows.length;
            width = rows[0].length();
            spot = deep > 0 ? 0.5 : THIN;
            boolean[][] done = new boolean[height][width];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int tone = tone(rows, x, y);
                    if (tone < 0 || done[y][x]) {
                        continue;
                    }
                    int right = x + 1;
                    while (tone(rows, right, y) == tone && !done[y][right]) {
                        right++;
                    }
                    int low = y + 1;
                    while (same(rows, done, x, right, low, tone)) {
                        low++;
                    }
                    for (int j = y; j < low; j++) {
                        Arrays.fill(done[j], x, right, true);
                    }
                    face(tone, x, y, right, low, deep / 2);
                    if (deep > 0) {
                        face(tone, right, y, x, low, -deep / 2);
                    }
                }
            }
            if (deep > 0) {
                for (int y = 0; y < height; y++) {
                    edges(rows, y, 0, 1, 0, width, 0, -1, deep / 2, side);
                    edges(rows, y, 0, 1, 0, width, 0, 1, deep / 2, side);
                }
                for (int x = 0; x < width; x++) {
                    edges(rows, 0, x, 0, 1, height, -1, 0, deep / 2, side);
                    edges(rows, 0, x, 0, 1, height, 1, 0, deep / 2, side);
                }
            }
        }

        /** With a line of colour 0 around the picture, which keeps it readable in front of anything. */
        static Speck outlined(double deep, int side, String... rows) {
            String[] out = new String[rows.length + 2];
            for (int y = 0; y < out.length; y++) {
                StringBuilder line = new StringBuilder();
                for (int x = 0; x < rows[0].length() + 2; x++) {
                    int tone = tone(rows, x - 1, y - 1);
                    boolean near = tone(rows, x - 2, y - 1) >= 0 || tone(rows, x, y - 1) >= 0
                            || tone(rows, x - 1, y - 2) >= 0 || tone(rows, x - 1, y) >= 0;
                    line.append(tone >= 0 ? (char) ('0' + tone) : near ? '0' : '.');
                }
                out[y] = line.toString();
            }
            return new Speck(deep, side, out);
        }

        private static int tone(String[] rows, int x, int y) {
            if (y < 0 || y >= rows.length || x < 0 || x >= rows[y].length()) {
                return -1;
            }
            char c = rows[y].charAt(x);
            return c >= '0' && c <= '9' ? c - '0' : -1;
        }

        private static boolean same(String[] rows, boolean[][] done, int x, int right, int y, int tone) {
            for (int i = x; i < right; i++) {
                if (tone(rows, i, y) != tone || done[y][i]) {
                    return false;
                }
            }
            return true;
        }

        private void face(int tone, double x0, double y0, double x1, double y1, double z) {
            quad(tone, x0, y0, z, x0, y1, z, x1, y1, z, x1, y0, z);
        }

        /** The sides of one row or column that look towards (nx, ny). */
        private void edges(String[] rows, int y, int x, int dx, int dy, int count, int nx, int ny, double z, int side) {
            for (int i = 0; i < count; i++) {
                int from = i;
                int tone = open(rows, x + dx * i, y + dy * i, nx, ny);
                while (tone >= 0 && i + 1 < count && open(rows, x + dx * (i + 1), y + dy * (i + 1), nx, ny) == tone) {
                    i++;
                }
                if (tone < 0) {
                    continue;
                }
                boolean far = nx + ny > 0;
                double ax = x + dx * from + (dy != 0 && far ? 1 : 0);
                double ay = y + dy * from + (dx != 0 && far ? 1 : 0);
                double bx = ax + dx * (i + 1 - from);
                double by = ay + dy * (i + 1 - from);
                // Turned around for the opposite side, so that every quad faces outwards.
                double front = far == (dx != 0) ? z : -z;
                quad(side < 0 ? tone : side, ax, ay, front, ax, ay, -front, bx, by, -front, bx, by, front);
            }
        }

        private static int open(String[] rows, int x, int y, int nx, int ny) {
            return tone(rows, x + nx, y + ny) >= 0 ? -1 : tone(rows, x, y);
        }

        private void quad(int tone, double... p) {
            float[] q = new float[13];
            for (int i = 0; i < 12; i += 3) {
                q[i] = (float) (p[i] - width / 2.0);
                q[i + 1] = (float) (height / 2.0 - p[i + 1]);
                q[i + 2] = (float) p[i + 2];
            }
            q[12] = tone;
            quads.add(q);
        }


        /** pixel is the size of one pixel. Turned like Scene.box: by roll in its own plane, then pitch, then yaw. */
        void draw(Brush brush, double x, double y, double z, double pixel, double yaw, double pitch, double roll,
                int... palette) {
            if (pixel <= 0) {
                return;
            }
            double cy = Math.cos(yaw);
            double sy = Math.sin(yaw);
            double cp = Math.cos(pitch);
            double sp = Math.sin(pitch);
            double cr = Math.cos(roll) * pixel;
            double sr = Math.sin(roll) * pixel;
            for (float[] q : quads) {
                int argb = palette[(int) q[12]];
                if (argb >>> 24 < 3) {
                    continue;
                }
                for (int i = 0; i < 12; i += 3) {
                    double ax = q[i] * cr - q[i + 1] * sr;
                    double ay = q[i] * sr + q[i + 1] * cr;
                    double az = q[i + 2] * pixel;
                    double by = ay * cp - az * sp;
                    double bz = ay * sp + az * cp;
                    brush.point(brush.plain, x + ax * cy + bz * sy, y + by, z - ax * sy + bz * cy, spot, 0.5, argb);
                }
            }
        }
    }
}
