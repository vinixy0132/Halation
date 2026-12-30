package com.vinixy.vista.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Floating ambience around the camera, the aura around the player, and little pictures that several effects share. */
public final class Motes {
    private Motes() {
    }

    /** Floats around the camera. Brushes draw relative to it and have to face the way it looks. */
    public static void ambience(Visuals.Ambience style, long millis, double camX, double camY, double camZ, int color,
                                Brush brush) {
        AirMotes.draw(style, millis, camX, camY, camZ, color, brush);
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
        AuraForms.draw(style, millis, x, y, z, color, brush);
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
