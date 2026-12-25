package com.vinixy.vista.core;

import static com.vinixy.vista.core.PixelModel.dye;

import com.vinixy.vista.core.PixelModel.Place;
import java.util.Arrays;

/** The small pixel models the new kill effects are staged with. All are built once; y points up, the front is +z. */
final class KillModels {
    /** Cells this opaque lie along the crack of the heart. */
    static final int CRACK = 0xFE;

    static final int[] GOLD = Pix.ramp(0xE3A72F, 7);
    static final int[] WOOD = Pix.ramp(0x8A5630, 7);
    static final int[] BONE = Pix.ramp(0xCDBE9C, 7);
    static final int[] RED = Pix.ramp(0xD2243F, 7);
    static final int[] GREEN = Pix.ramp(0x3F8F3C, 7);
    static final int[] SLATE = Pix.ramp(0x4C5468, 7);
    static final int[] CLOTH = Pix.ramp(0x8E93A8, 7);
    static final int[] JADE = Pix.ramp(0x1E8C78, 7);
    static final int[] EMBER = Pix.ramp(0xF07A1E, 7);
    static final int[] DUSK = Pix.ramp(0x59437E, 7);
    static final int[] MURK = Pix.ramp(0x35503F, 7);
    static final int[] GOO = Pix.ramp(0x5FBF3F, 7);
    private static final int[] BATTY = Pix.ramp(0x5E4A78, 7);

    private KillModels() {
    }

    /** The body as a hull of cubes in the proportions of a player: 16 wide, 32 high, 8 deep. */
    static final class Figure {
        static final int COUNT;
        static final byte[] X;
        static final byte[] Y;
        static final byte[] Z;
        /** A bit for each side that is on the outside: +x, -x, +y, -y, +z, -z. */
        static final byte[] OPEN;
        static final int[] COLOR;

        static {
            byte[][] at = new byte[4][2048];
            int[] color = new int[2048];
            int n = 0;
            for (int i = 0; i < 16 * 32 * 8; i++) {
                int x = i % 16;
                int y = i / 16 % 32;
                int z = i / 512;
                int part = part(x, y, z);
                int open = 0;
                for (int side = 0; side < 6; side++) {
                    int step = side % 2 == 0 ? 1 : -1;
                    int beside = part(x + (side < 2 ? step : 0), y + (side / 2 == 1 ? step : 0), z + (side > 3 ? step : 0));
                    open |= beside != part ? 1 << side : 0;
                }
                if (part != 0 && open != 0) {
                    at[0][n] = (byte) x;
                    at[1][n] = (byte) y;
                    at[2][n] = (byte) z;
                    at[3][n] = (byte) open;
                    color[n++] = skin(part, x, y, z);
                }
            }
            COUNT = n;
            X = Arrays.copyOf(at[0], n);
            Y = Arrays.copyOf(at[1], n);
            Z = Arrays.copyOf(at[2], n);
            OPEN = Arrays.copyOf(at[3], n);
            COLOR = Arrays.copyOf(color, n);
        }

        private Figure() {
        }

        /** Head, body, right and left arm, right and left leg from 1 to 6, or 0 for air. */
        private static int part(int x, int y, int z) {
            if (x < 0 || x > 15 || y < 0 || y > 31 || z < 0 || z > 7) {
                return 0;
            }
            if (y >= 24) {
                return x >= 4 && x < 12 ? 1 : 0;
            }
            if (z < 2 || z > 5) {
                return 0;
            }
            if (y >= 12) {
                return x < 4 ? 3 : x < 12 ? 2 : 4;
            }
            return x < 4 || x >= 12 ? 0 : x < 8 ? 5 : 6;
        }

        /** A nameless hooded figure: a cloak in the effect's tones, a dark face with two lights in it, straps and boots. */
        private static int skin(int part, int x, int y, int z) {
            double grain = 0.14 * (Noise.at(x * 73 + y * 179 + z * 283, 620) - 0.5);
            boolean front = z == (part == 1 ? 7 : 5);
            double dx = Math.abs(x - 7.5);
            if (part == 1) {
                // The opening of the hood is pointed at the top.
                double edge = dx + Math.max(0, y - 28) * 0.9;
                if (front && edge < 3) {
                    return y == 27 && dx == 1.5 ? 0xFFE9FBFF : Pix.tone(SLATE, y < 26 ? 0.2 : 0.02);
                }
                boolean seam = x == 7 && (y == 31 || z == 0);
                return dye(0.42 + (y - 24) * 0.05 + grain + (front && edge < 4 ? 0.2 : 0) - (seam ? 0.2 : 0));
            }
            boolean edge = x % 4 == 0 && x != 8 || x % 4 == 3 && x != 7;
            double tone = 0.5 + y % 12 * 0.022 + grain - (edge ? 0.12 : 0);
            if (part == 2) {
                if (y == 16 || y == 17) {
                    boolean buckle = front && dx < 1;
                    return Pix.tone(buckle ? GOLD : WOOD, buckle ? 0.85 : 0.2 + (y - 16) * 0.16 + grain);
                }
                if (front && y > 21 && dx < 1) {
                    return Pix.tone(GOLD, y == 23 ? 0.9 : 0.55);
                }
                // A strap runs across the chest; the cloak is open below the belt.
                boolean strap = y > 17 && Math.abs(x - 4 - (y - 17) * 1.1) < 0.8 && (front || z == 2);
                boolean gap = front && y < 16 && dx < 1.6;
                return strap ? Pix.tone(WOOD, 0.5 + grain) : gap ? Pix.tone(SLATE, 0.2 + grain)
                        : dye(tone - (y < 16 ? 0.12 : 0) - (front && x == 7 ? 0.14 : 0));
            }
            if (part < 5) {
                return y < 16 ? Pix.tone(SLATE, 0.24 + (y - 12) * 0.05 + grain) : y == 16 ? Pix.tone(GOLD, 0.6 + grain)
                        : dye(tone - 0.06 - (y == 20 ? 0.12 : 0));
            }
            if (y < 5) {
                return Pix.tone(WOOD, y == 4 ? 0.62 : 0.2 + y * 0.06 + grain);
            }
            return Pix.tone(SLATE, tone - 0.16 - (y == 7 && front ? 0.14 : 0));
        }

        /** The outer sides of one cube of the body, moved sideways by some cells. */
        static void cell(Brush b, Place at, int i, double aside, int argb) {
            double x = X[i] - 8 + aside;
            double y = Y[i];
            double z = Z[i] - 4;
            for (int side = 0; side < 6; side++) {
                if ((OPEN[i] >> side & 1) == 0) {
                    continue;
                }
                for (int c = 0; c < 4; c++) {
                    int k = CORNERS[side][c];
                    double px = x + (k & 1);
                    double py = y + (k >> 1 & 1);
                    double pz = z + (k >> 2);
                    b.point(b.plain, at.x(px, py, pz), at.y(px, py, pz), at.z(px, py, pz), 0.5, 0.5, argb);
                }
            }
        }

        private static final int[][] CORNERS = {{1, 3, 7, 5}, {0, 4, 6, 2}, {2, 6, 7, 3}, {0, 1, 5, 4}, {4, 5, 7, 6},
                {0, 2, 3, 1}};
    }

    private static double grain(int x, int y, int z, double amount) {
        return amount * (Noise.at(x * 73 + y * 179 + z * 283, 621) - 0.5);
    }

    /** A picture from rows of letters. */
    private static Pix art(String keys, int[] colors, String... rows) {
        int wide = 0;
        for (String row : rows) {
            wide = Math.max(wide, row.length());
        }
        Pix p = new Pix(wide, rows.length);
        p.stamp(0, 0, keys, colors, rows);
        return p;
    }

    /** The same picture several cells thick. */
    private static PixelModel block(Pix p, int depth) {
        return PixelModel.of(p.w, p.h, depth, p.w / 2.0, p.h / 2.0, depth / 2.0, (x, y, z) -> p.get(x, p.h - 1 - y));
    }

    // ---- light pillar

    /** Rings, a star out of two squares, eight signs. Drawn as light, so only the tones matter. */
    static final PixelModel SEAL = PixelModel.card(seal(), 29, 29);
    static final PixelModel PYLON = PixelModel.of(7, 13, 7, 3.5, 0, 3.5, (x, y, z) -> {
        int out = Math.max(Math.abs(x - 3), Math.abs(z - 3));
        double tone = 0.35 + y * 0.03 + grain(x, y, z, 0.2);
        if (y < 2) {
            return out <= 3 ? Pix.tone(GOLD, 0.35 + y * 0.25 + grain(x, 0, z, 0.2)) : 0;
        }
        if (y < 8) {
            boolean slit = out == 2 && (x == 3 || z == 3) && y > 2 && y < 7;
            return out <= 2 ? slit ? dye(0.95) : Pix.tone(SLATE, tone) : 0;
        }
        if (y == 8) {
            return out <= 3 ? Pix.tone(GOLD, 0.7 + grain(x, y, z, 0.3)) : 0;
        }
        return Math.abs(x - 3) + Math.abs(z - 3) <= 12 - y ? dye(0.55 + (y - 9) * 0.12 + (x < 3 ? 0.1 : 0)) : 0;
    });

    private static Pix seal() {
        Pix p = new Pix(58, 58);
        for (int y = 0; y < 58; y++) {
            for (int x = 0; x < 58; x++) {
                double dx = Math.abs(x - 28.5);
                double dy = Math.abs(y - 28.5);
                double r = Math.hypot(dx, dy);
                double square = Math.max(dx, dy);
                double turned = (dx + dy) * 0.7071;
                double tone = r > 27 && r < 28.6 ? 0.9 : r > 25.2 && r < 26.1 ? 0.45 : 0;
                if (r < 25.2) {
                    boolean over = Math.abs(square - 17.5) < 0.6 || Math.abs(turned - 17.5) < 0.6;
                    tone = over ? 0.75 : tone;
                    tone = Math.abs(square - 15.5) < 0.6 && turned < 17 || Math.abs(turned - 15.5) < 0.6 && square < 17
                            ? 0.35 : tone;
                    tone = Math.abs(r - 9.5) < 0.6 ? 0.8 : Math.abs(r - 11.5) < 0.6 && (x + y) % 3 != 0 ? 0.4 : tone;
                    tone = dx + dy < 5.6 ? dx + dy > 3.6 ? 0.95 : dx + dy > 2 ? 0 : 0.7 : tone;
                }
                if (tone > 0) {
                    p.set(x, y, dye(tone));
                }
            }
        }
        String[][] signs = {{"1.1", "111", ".1.", "111"}, {"111", "1..", "111", "..1"}, {".1.", "1.1", "111", "1.1"},
                {"11.", ".11", "11.", ".11"}};
        for (int i = 0; i < 8; i++) {
            double a = Math.TAU * (i + 0.5) / 8;
            p.stamp((int) Math.round(27.5 + Math.cos(a) * 20.8), (int) Math.round(27 + Math.sin(a) * 20.8), "1",
                    new int[] {dye(0.95)}, signs[i % 4]);
        }
        return p;
    }

    // ---- galaxy

    static final PixelModel PLANET = planet(5.5, 0xE08A4C, 0xF6D9A2);
    static final PixelModel MOON = planet(2.6, 0x5FA8E8, 0xD9F1FF);
    static final PixelModel BELT = PixelModel.card(belt(), 11, 11);
    static final PixelModel SUN = PixelModel.of(9, 9, 9, 4.5, 4.5, 4.5, (x, y, z) -> {
        double r = Math.sqrt((x - 4) * (x - 4) + (y - 4) * (y - 4) + (z - 4) * (z - 4));
        return r > 4.4 ? 0 : Colors.mix(0xFFFFF6D8, 0xFFFFB648, r / 4.4 - 0.45 + grain(x, y, z, 0.7));
    });

    private static PixelModel planet(double radius, int land, int band) {
        int[] a = Pix.ramp(land, 7);
        int[] b = Pix.ramp(band, 7);
        int n = (int) Math.ceil(radius * 2);
        return PixelModel.of(n, n, n, n / 2.0, n / 2.0, n / 2.0, (x, y, z) -> {
            double dx = x + 0.5 - n / 2.0;
            double dy = y + 0.5 - n / 2.0;
            double dz = z + 0.5 - n / 2.0;
            if (dx * dx + dy * dy + dz * dz > radius * radius) {
                return 0;
            }
            boolean stripe = Math.floorMod((int) Math.floor(y * 1.3 + Math.sin(x * 0.9 + z * 0.7)), 4) < 2;
            return Pix.tone(stripe ? a : b, 0.42 + 0.4 * dy / radius - 0.12 * dx / radius + grain(x, y, z, 0.12));
        });
    }

    private static Pix belt() {
        Pix p = new Pix(22, 22);
        for (int i = 0; i < 484; i++) {
            double r = Math.hypot(i % 22 - 10.5, i / 22 - 10.5);
            if (r > 7.2 && r < 10.9 && (r < 8.8 || r > 9.4)) {
                p.set(i % 22, i / 22, Pix.tone(GOLD, 0.95 - (r - 7.2) * 0.13 + grain(i % 22, i / 22, 0, 0.2)));
            }
        }
        return p;
    }

    // ---- smoke

    /** A lump of smoke, lit from above. */
    static final PixelModel PUFF = PixelModel.of(6, 6, 6, 3, 3, 3, (x, y, z) -> {
        int rims = (x % 5 == 0 ? 1 : 0) + (y % 5 == 0 ? 1 : 0) + (z % 5 == 0 ? 1 : 0);
        return rims > 1 ? 0 : dye(0.3 + y / 2 * 0.14 + grain(x / 3, y / 2, z / 3, 0.34));
    });

    /** A puddle or a burn with a ragged edge, drawn flat on the floor. */
    static final PixelModel BLOT = PixelModel.card(blot(), 17, 17);

    private static Pix blot() {
        Pix p = new Pix(34, 34);
        for (int i = 0; i < 34 * 34; i++) {
            double dx = i % 34 - 16.5;
            double dy = i / 34 - 16.5;
            double a = Math.atan2(dy, dx) / Math.TAU * 14 + 14;
            double edge = 9.5 + 6.5 * Noise.smooth(a, 14, 624) - Math.hypot(dx, dy);
            // A few drops that got further than the rest.
            for (int k = 0; k < 7; k++) {
                double way = Math.TAU * (k + 0.6 * Noise.at(k, 625)) / 7;
                double far = 14 + 1.4 * Noise.at(k, 626);
                edge = Math.max(edge, 1 + 1.2 * Noise.at(k, 627) - Math.hypot(dx - Math.cos(way) * far, dy
                        - Math.sin(way) * far));
            }
            if (edge > 0) {
                double tone = edge < 1.3 ? 0.22 : 0.45 + 0.4 * (Noise.flat(i % 34 / 3.0, i / 34 / 3.0, 628) - 0.5);
                p.set(i % 34, i / 34, dye(edge > 1.3 && edge < 2.6 && dx + dy > 4 ? 0.8 : tone));
            }
        }
        return p;
    }

    // ---- butterflies and bats

    /** The right wing with the body at its left edge, in five colourings. */
    static final PixelModel[] WINGS = new PixelModel[5];
    /** The tones of the same five colourings. */
    static final int[][] PATCHES = new int[5][];
    static final int[] INSECT = {0xFF2A2230, 0xFF4A3B4E, 0xFF6B5668};
    static final PixelModel BAT_ARM;
    static final PixelModel BAT_HAND;
    static final PixelModel BAT = PixelModel.of(7, 9, 7, 3.5, 4, 3.5, (x, y, z) -> {
        double dx = Math.abs(x - 3);
        boolean ear = y > 6 && dx == 2 && z > 2 && z < 5 - (y - 7);
        boolean head = y > 2 && y < 7 && dx < 3 - (y == 6 ? 1 : 0) && z > 1 && z < 7 - (y == 6 || y == 3 ? 1 : 0);
        boolean belly = y < 4 && dx < 2.5 - (y == 0 ? 1 : 0) && z < 5 && z > 0;
        if (!ear && !head && !belly) {
            return 0;
        }
        if (head && z == 6 && y == 5 && dx == 1) {
            return 0xFFFF5A48;
        }
        if (head && z == 6 && y == 4 && dx < 2) {
            return dx == 0 ? 0xFF1B1424 : 0xFFF3E9DC;
        }
        return Pix.tone(BATTY, (ear ? 0.55 : 0.3) + y * 0.04 + grain(x / 2, y / 2, z / 3, 0.35));
    });

    static {
        String[] round = {
            ".....kkk.",
            "...kkabwk",
            "..kabbbkk",
            ".kabbbcwk",
            "kabbcbckk",
            "kbbcbckk.",
            ".kcbckk..",
            "kbbbakk..",
            "kabyabk..",
            ".kabbck..",
            "..kkkk..."};
        String[] tailed = {
            "....kkkk.",
            "..kkabbwk",
            ".kabbbckk",
            "kabbcbcwk",
            "kbbcccckk",
            ".kbbcckk.",
            "kabbbbk..",
            "kbayybck.",
            ".kbyybck.",
            "..kbbck..",
            "...kkck..",
            "....kkk..",
            ".....kk.."};
        int[] base = {0xF28A1F, 0x3E8CF0, 0xE85AA8, 0xF2CB3A, 0x9A62E8};
        int[] spot = {0xFFFFE9A8, 0xFFA8F5FF, 0xFFFFE27A, 0xFFF06A3C, 0xFF7CF2D8};
        for (int i = 0; i < WINGS.length; i++) {
            int[] c = Pix.ramp(base[i], 7);
            PATCHES[i] = c;
            WINGS[i] = PixelModel.card(art("kabcwy", new int[] {0xFF241B2C, c[5], c[4], c[2], 0xFFFFF7EA, spot[i]},
                    i % 2 == 0 ? round : tailed), 0, i % 2 == 0 ? 5 : 7);
        }
        int[] skin = Pix.ramp(0x6E3A66, 7);
        int[] bat = {BATTY[5], BATTY[2], skin[3], skin[2]};
        BAT_ARM = PixelModel.card(art("ldmn", bat,
                "......l",
                "....lld",
                "..lldmm",
                "lldmmdm",
                "dmmmmdm",
                "mmmmdmm",
                "mmmmdmm",
                "nmmmdmn",
                ".nmmdn.",
                "..nndn."), 0, 5.5);
        BAT_HAND = PixelModel.card(art("ldmn", bat,
                "ll.......",
                "dmll.....",
                "mdmmll...",
                "mdmmmdll.",
                "mmdmmmddl",
                "mmdmmmmmd",
                "nmmdmmmnd",
                ".nmdmmn.d",
                "..ndmn...",
                "....d...."), 0, 5.5);
    }

    static final PixelModel BUTTERFLY = PixelModel.of(1, 1, 9, 0.5, 0.5, 4, (x, y, z) -> INSECT[z < 4 ? z % 2 : z < 7
            ? 2 : 0]);
    static final int[] SPARKLE = {0xFFFFE9A8, 0xFFA8F5FF, 0xFFFFB0D8, 0xFFD8B8FF};

    // ---- treasure

    static final PixelModel CHEST = PixelModel.of(18, 9, 12, 9, 0, 6, (x, y, z) -> {
        boolean wall = x == 0 || x == 17 || z == 0 || z == 11 || y == 0;
        if (!wall) {
            double heap = 6.4 + 1.6 * Math.cos((x - 8.5) * 0.34) * Math.cos((z - 5.5) * 0.4) + grain(x, 0, z, 1.6);
            return y < heap ? Pix.tone(GOLD, 0.62 + grain(x, y, z, 0.9)) : 0;
        }
        boolean post = (x < 2 || x > 15) && (z < 2 || z > 9);
        if (z == 11 && y > 4 && x > 6 && x < 11) {
            return x == 8 || x == 9 ? y == 6 ? 0xFF2A1A18 : Pix.tone(GOLD, 0.9) : Pix.tone(GOLD, 0.45 + y * 0.03);
        }
        if (y == 8 || y == 0 || post) {
            boolean rivet = post && y % 3 == 1;
            return Pix.tone(GOLD, rivet ? 0.95 : 0.36 + y * 0.03 + grain(x, y, z, 0.22));
        }
        double plank = y % 3 == 0 ? -0.2 : y % 3 == 2 ? 0.1 : 0;
        return Pix.tone(WOOD, 0.48 + plank + grain((x + z) / 4, y, 0, 0.16) + grain(x, y, z, 0.12));
    });
    /** Hinged at its lower back edge. */
    static final PixelModel LID = PixelModel.of(18, 6, 12, 9, 0, 0, (x, y, z) -> {
        double r = Math.hypot((z - 5.5) / 6.2, (y + 0.2) / 6);
        if (r > 1 || r < 0.74 && x > 0 && x < 17) {
            return 0;
        }
        if (z == 11 && y < 2 && x > 6 && x < 11) {
            return Pix.tone(GOLD, 0.75 + y * 0.12);
        }
        boolean band = x < 2 || x > 15 || y == 0;
        return band ? Pix.tone(GOLD, 0.45 + y * 0.07 + grain(x, y, z, 0.24))
                : Pix.tone(WOOD, 0.5 + y * 0.05 - (z % 3 == 0 ? 0.2 : 0) + grain(x, y, z, 0.12));
    });
    static final PixelModel COIN = block(art("dmlhs", new int[] {GOLD[1], GOLD[3], GOLD[4], GOLD[6], GOLD[2]},
            "..mll..",
            ".mhhlm.",
            "lhsshmm",
            "lhshhmd",
            "lhhsmsd",
            ".lmsmd.",
            "..mdd.."), 1);
    static final PixelModel[] GEMS = {gem(0x2FC46A), gem(0xE0304E), gem(0x3C82F0), gem(0x7CE6F0)};

    private static PixelModel gem(int rgb) {
        int[] c = Pix.ramp(rgb, 7);
        return PixelModel.of(5, 6, 5, 2.5, 3, 2.5, (x, y, z) -> {
            int out = Math.abs(x - 2) + Math.abs(z - 2);
            int most = y == 5 ? 1 : y == 4 ? 2 : Math.min(y, 3);
            return out > most ? 0 : Pix.tone(c, y == 5 ? 0.99 : 0.28 + y * 0.1 + (x < 2 ? 0.24 : 0) + (z > 2 ? 0.12 : 0));
        });
    }

    // ---- hearts

    static final PixelModel HEART_LEFT = heart(true);
    static final PixelModel HEART_RIGHT = heart(false);
    static final PixelModel SMALL_HEART = block(art("dmlh", new int[] {RED[1], RED[3], RED[4], RED[6]},
            ".ll.ll.",
            "lhhlllm",
            "lhlllmm",
            "mllllmd",
            ".mllmd.",
            "..mmd..",
            "...d..."), 2);

    /** Where the crack runs at a height, in cells from the middle. */
    static double crack(int y) {
        int k = Math.floorMod(y, 6);
        return 0.5 + (k < 3 ? k - 1 : 4 - k) * 1.1 + (y % 12 < 6 ? 0.6 : -0.6);
    }

    /** How deep a cell lies inside the outline of the heart, in cells; 0 is outside. */
    private static double inHeart(double x, double y) {
        double best = 9;
        for (int i = 0; i < 22 * 21; i++) {
            double px = i % 21 - 10;
            double py = i / 21 - 1;
            double lobe = Math.hypot(Math.abs(px) - 4.7, py - 11.6);
            boolean in = lobe < 5.3 || py < 11.6 && py > -1 && Math.abs(px) < 10.2 * Math.pow((py + 1) / 12.6, 0.72)
                    && Math.abs(px) < 10 && (py < 11 || lobe < 5.3);
            if (!in) {
                best = Math.min(best, Math.hypot(px - x, py - y));
            }
        }
        return best;
    }

    private static PixelModel heart(boolean left) {
        double[] depth = new double[21 * 19];
        for (int i = 0; i < depth.length; i++) {
            depth[i] = Math.min(5, inHeart(i % 21 - 10, i / 21));
        }
        return PixelModel.rows(21, 19, 11, 10.5, 9, 5.5, (x, y, z) -> {
            double dx = x - 10;
            double dz = z - 5;
            double deep = depth[y * 21 + x];
            if (Math.abs(dz) > 5.4 * Math.sqrt(1 - Math.pow(1 - deep / 5, 2)) - 0.4 || dx < crack(y) != left) {
                return 0;
            }
            boolean rim = deep < 1.2;
            double shine = Math.hypot(dx + 4.6, (y - 13) * 1.15);
            double tone = 0.34 + y * 0.026 - dx * 0.014 + dz * 0.02 + grain(x / 2, y / 2, z, 0.1);
            int argb = z > 6 && shine < 1.5 ? 0xFFFFF0F0 : z > 6 && shine < 2.7 ? RED[6]
                    : Pix.tone(RED, tone - (rim ? 0.2 : 0));
            boolean edge = Math.abs(dx - crack(y)) < 1.1;
            return edge ? CRACK << 24 | argb & 0xFFFFFF : argb;
        });
    }

    // ---- music

    static final PixelModel SPEAKER = PixelModel.of(16, 25, 11, 8, 0, 5.5, (x, y, z) -> {
        boolean front = z == 10;
        double low = Math.hypot(x - 7.5, y - 7.5);
        double high = Math.hypot(x - 7.5, y - 18.5);
        if (front && (low < 5.6 || high < 3.7)) {
            return 0;
        }
        if (z == 9 && (low < 5.6 || high < 3.7)) {
            return 0xFF14121C;
        }
        boolean trim = (x == 0 || x == 15) && (y == 0 || y == 24) || (x == 0 || x == 15) && (z == 0 || front)
                || (y == 0 || y == 24) && (z == 0 || front);
        if (trim) {
            return dye(0.62 + (y == 24 ? 0.2 : 0) + grain(x, y, z, 0.2));
        }
        if (front && (low < 6.6 || high < 4.7)) {
            return Pix.tone(GOLD, 0.35 + (y - (low < 6.6 ? 2 : 14)) * 0.05 + grain(x, y, z, 0.15));
        }
        if (front && (x == 2 || x == 13) && (y == 22 || y == 2)) {
            return GOLD[5];
        }
        if (front && y == 13 && x > 4 && x < 11) {
            return dye(x % 2 == 0 ? 0.95 : 0.5);
        }
        return Pix.tone(SLATE, 0.24 + y * 0.012 + grain(x, y, z, 0.16));
    });
    static final PixelModel WOOFER = cone(11, 5.6);
    static final PixelModel TWEETER = cone(8, 3.7);
    static final PixelModel[] NOTES = {
        block(art("abc", new int[] {dye(0.95), dye(0.75), dye(0.45)},
                "...aa...",
                "...aab..",
                "...babb.",
                "...bb.bb",
                "...bb..b",
                "...bb...",
                ".aabb...",
                "aabbb...",
                "abbbc...",
                ".bcc...."), 2),
        block(art("abc", new int[] {dye(0.95), dye(0.75), dye(0.45)},
                "..aaaaaaaa",
                "..aabbbbbb",
                "..bb....bb",
                "..bb....bb",
                "..bb....bb",
                "aabb..aabb",
                "abbb..abbb",
                "bbcc..bbcc",
                ".cc....cc."), 2)};

    /** A loudspeaker's cone: a rubber edge, a paper funnel and a coloured dome. */
    private static PixelModel cone(int n, double radius) {
        return PixelModel.of(n, n, 3, n / 2.0, n / 2.0, 0, (x, y, z) -> {
            double r = Math.hypot(x + 0.5 - n / 2.0, y + 0.5 - n / 2.0);
            double p = r / radius;
            int front = p > 0.78 ? 1 : p > 0.42 ? 0 : p > 0.25 ? 1 : 2;
            if (r > radius || z > front) {
                return 0;
            }
            double sheen = (y - x) * 0.4 / n;
            return p > 0.78 ? Pix.tone(SLATE, 0.2 + sheen * 0.5) : p > 0.42 ? Pix.tone(SLATE, 0.62 - (p - 0.42) * 0.8
                    + sheen)
                    : dye(0.7 + sheen + (p < 0.25 ? 0.15 : -0.1));
        });
    }

    // ---- roses

    static final PixelModel LEAF = PixelModel.card(art("dmlh", new int[] {GREEN[1], GREEN[3], GREEN[4], GREEN[5]},
            "..h..",
            ".lhm.",
            "llhmm",
            "lhlmd",
            "lldmd",
            ".ldm.",
            "..d.."), 2.5, 0);
    static final PixelModel PETAL = PixelModel.card(art("dmlh", new int[] {RED[2], RED[3], RED[4], RED[5]},
            ".hh.",
            "hllm",
            "llmm",
            ".md."), 2, 2);

    /** A curved petal of the bud, of the middle and of the outer ring. */
    static final PixelModel[] ROSE = {rosePetal(4, 7, 0.1), rosePetal(6, 7, 0), rosePetal(8, 8, -0.06)};

    private static PixelModel rosePetal(int w, int h, double light) {
        return PixelModel.of(w, h, 3, w / 2.0, h / 2.0, 1, (x, y, z) -> {
            double dx = Math.abs(x + 0.5 - w / 2.0);
            // Its lip rolls over, and the big ones bulge outwards in the middle.
            int depth = y >= h - 1 ? 2 : w > 7 && dx < 2 ? 1 : 0;
            if (z != depth || dx + Math.max(0, y - h + 2.5) + Math.max(0, 1.5 - y) > w / 2.0 + 0.6) {
                return 0;
            }
            return Pix.tone(RED, 0.3 + light + 0.42 * (y / 2 * 2) / h + (y == h - 1 ? 0.18 : 0));
        });
    }

    // ---- swords

    /** The tip is the pivot and the blade points down. The second one can appear and vanish row by row. */
    static final PixelModel SWORD = PixelModel.of(13, 36, 3, 6.5, 0, 1.5, KillModels::sword);
    static final PixelModel SWORD_ROWS = PixelModel.rows(13, 36, 3, 6.5, 0, 1.5, KillModels::sword);

    private static int sword(int x, int y, int z) {
        int out = Math.abs(x - 6);
        boolean middle = z == 1;
        if (y < 25) {
            double half = y > 21 ? 1.4 : Math.min(2.4, 0.3 + y * 0.45);
            if (out > half || !middle && out > half - 1) {
                return 0;
            }
            // Ground edges in the full colour, a bright flat and a groove with marks in it.
            boolean groove = out == 0 && y > 6 && y < 22;
            return out > half - 1 ? dye(x < 6 ? 0.6 : 0.45) : groove ? y % 5 == 3 ? dye(0.4) : 0xFFFFFFFF
                    : dye(x < 6 ? 0.95 : 0.74);
        }
        if (y < 28) {
            boolean guard = y == 25 ? out > 3 && out < 6 : y == 26 ? out < 6 : out < 3;
            if (!guard || !middle && out > 3) {
                return 0;
            }
            return out < 2 && !middle ? dye(y == 27 ? 0.95 : 0.6) : Pix.tone(GOLD, 0.42 + (y - 25) * 0.2 - x * 0.02);
        }
        if (y < 33) {
            return out < 1 || middle && out < 2 ? y % 2 == 0 ? SLATE[1] : SLATE[3] : 0;
        }
        return out < (y == 34 ? 3 : 2) && (middle || out < 2) ? Pix.tone(GOLD, 0.5 + (y - 33) * 0.2 - out * 0.1) : 0;
    }

    // ---- skull

    static final PixelModel SKULL = PixelModel.of(18, 15, 18, 9, 0, 9, KillModels::skull);
    /** Hinged at its upper back edge. */
    static final PixelModel JAW = PixelModel.of(14, 6, 13, 7, 6, 1, (x, y, z) -> {
        double dx = Math.abs(x - 6.5);
        boolean teeth = y > 3;
        double wide = teeth ? 4.6 : y == 0 ? 3.6 : y == 1 ? 5 : 5.7;
        double deep = teeth ? 10.2 : y == 0 ? 10.6 : 11.6;
        double r = Math.pow(dx / (wide + 0.5), 4) + (z > 5 ? Math.pow((z - 5) / (deep - 4.5), 4) : 0);
        boolean branch = z < 4 && dx > 4 && dx < 6.6 - (z == 0 ? 1 : 0) && y > 1;
        if (teeth && !branch) {
            boolean row = r < 1 && (Math.pow(dx / (wide - 0.8), 4) + (z > 5 ? Math.pow((z - 5) / (deep - 5.8), 4) : 0) > 1);
            boolean gap = z > 8 ? x % 3 == 1 : z % 3 == 1;
            return row && z > 3 && !gap ? Pix.tone(BONE, y == 5 ? 0.95 : 0.8) : 0;
        }
        if (!branch && (r > 1 || y == 3 && r < 0.12)) {
            return 0;
        }
        return Pix.tone(BONE, 0.3 + y * 0.07 + z * 0.012 - (dx > 5 ? 0.06 : 0) + grain(x, y, z, 0.18));
    });

    private static int skull(int x, int y, int z) {
        double dx = Math.abs(x - 8.5);
        double dz = z - 8.5;
        // A wide brain case that narrows below the cheekbones.
        double wide = y > 5 ? 9 : y > 3 ? 8.2 : 6.4;
        double front = y > 5 ? 9 : 8.4;
        double r = Math.pow(dx / wide, 3.2) + Math.pow(Math.abs(dz) / (dz > 0 ? front : y > 4 ? 9 : 5), 3.2)
                + Math.pow(Math.max(0, y - 6) / 8.8, 3);
        if (r > 1) {
            return 0;
        }
        double ex = dx - 4.1;
        double ey = y - 7.0 + ex * 0.28;
        boolean socket = Math.abs(ex) < 2.4 && Math.abs(ey) < 2.3 && Math.abs(ex) + Math.abs(ey) < 3.9;
        boolean nose = dx < 1.6 - Math.max(0, y - 4) * 0.5 && y > 2 && y < 6;
        if (socket && z > 12 || nose && z > 14) {
            return 0;
        }
        if (socket && z > 10 || nose && z > 13) {
            return z == 11 || z == 12 ? 0xFF1A1220 : 0xFF2C1F2E;
        }
        if (y < 2) {
            boolean gap = z > 13 ? x % 3 == 0 : z % 3 == 0;
            return dz < -2 || r < 0.35 || y == 0 && gap ? 0 : Pix.tone(BONE, gap ? 0.3 : 0.82 + y * 0.08);
        }
        boolean brow = z > 14 && Math.abs(ey - 2.9) < 0.6 && dx > 1 && dx < 7.4;
        boolean cheek = y == 4 && dx > 4;
        boolean split = z > 8 && Math.abs(x - 12 - (y % 3 - 1)) < 0.6 && y > 10 || y == 12 && x == 14 && z > 9;
        double tone = 0.36 + y * 0.03 + dz * 0.012 + grain(x, y, z, 0.16) + grain(x / 3, y / 3, z / 3, 0.16);
        return Pix.tone(BONE, split ? 0.12 : tone + (brow || cheek ? 0.18 : 0) - (y < 4 ? 0.1 : 0)
                - (dx > 7 && y < 9 ? 0.12 : 0));
    }

    // ---- dragon

    /** Two scale rows of the serpent's body; the second kind carries a spine plate. */
    static final PixelModel[] SCALES = {scales(false), scales(true)};
    /** The pivot is where the neck ends. */
    static final PixelModel DRAGON_HEAD = PixelModel.of(13, 15, 21, 6.5, 5, 4, KillModels::dragonHead);
    static final PixelModel DRAGON_JAW = PixelModel.of(9, 3, 12, 4.5, 3, 0, (x, y, z) -> {
        int dx = Math.abs(x - 4);
        double half = z > 8 ? 2.2 : 3.4;
        if (y == 2) {
            return dx == (int) half && z > 3 && z % 2 == 0 || z == 11 && dx == 1 ? 0xFFFFF8E6 : 0;
        }
        return dx > half - (y == 0 ? 1 : 0) || z == 11 && dx > 1 ? 0
                : y == 1 && dx < half - 0.8 && z > 1 ? RED[z % 2 + 2] : Pix.tone(GOLD, 0.5 + y * 0.12
                        + grain(x, y, z, 0.25));
    });
    static final PixelModel CLAW = PixelModel.of(3, 8, 5, 1.5, 7, 1.5, (x, y, z) -> y > 1
            ? z < 3 - (y < 4 ? 1 : 0) ? Pix.tone(JADE, 0.35 + y * 0.05 + grain(x, y, z, 0.2)) : 0
            : x != 1 || y == 1 ? z < 4 ? y == 0 && z < 2 ? 0 : z == 3 || y == 0 ? 0xFFF6E7C4 : JADE[3] : 0 : 0);

    private static PixelModel scales(boolean plate) {
        return PixelModel.of(9, 14, 5, 4.5, 4.5, 2.5, (x, y, z) -> {
            double dx = Math.abs(x - 4);
            double dy = y - 4;
            if (plate && y > 7 && dx < 1) {
                double tall = 5.4 - Math.abs(z - 1.4) * 1.5;
                return y - 7 < tall ? Pix.tone(EMBER, 0.35 + (y - 7) * 0.12) : 0;
            }
            // Each row flares towards its rear edge, so the rows overlap like roof tiles.
            double r = z < 2 ? 4.7 : 4.2;
            if (Math.max(Math.max(dx, Math.abs(dy)), (dx + Math.abs(dy)) * 0.72) > r) {
                return 0;
            }
            if (z == 0 || dy < -2) {
                return dy < -2 ? Pix.tone(GOLD, z == 0 ? 0.3 : 0.56 + z / 3 * 0.12) : JADE[1];
            }
            boolean gap = (x + (plate ? 1 : 0)) % 3 == 0;
            return Pix.tone(JADE, 0.5 + z / 3 * 0.12 + Math.floor(dy / 2.5) * 0.12 - (gap ? 0.14 : 0));
        });
    }

    private static int dragonHead(int x, int y, int z) {
        int dx = Math.abs(x - 6);
        // Horns sweep back and up from the crown.
        double hy = 9 + (6 - z) * 0.75;
        if (dx > 2 && dx < 5 && z < 7 && Math.abs(y - hy) < 1.1 && dx == 3 + (z < 3 ? 1 : 0)) {
            return Pix.tone(BONE, 0.95 - z * 0.08);
        }
        // A mane of flames behind the cheeks.
        if (z < 4 && (dx > 4 || y > 8 && dx < 2)) {
            double reach = 5.2 + Noise.at(y * 5, 622) * 1.8 - Math.abs(y - 5) * 0.3 - z * 0.2;
            return dx <= reach && y > 1 && y < 11 ? Pix.tone(EMBER, 0.3 + dx * 0.05 + (y % 3) * 0.12) : 0;
        }
        boolean skull = z < 11 && dx < 5 - (y > 7 || z == 10 ? 1 : 0) && y > 2 && y < 9;
        double muzzle = z < 18 ? 3.2 : 2.6;
        boolean snout = z > 9 && dx < muzzle + 0.5 && y > 2 && y < (z > 17 ? 7 : z > 13 ? 6 : 7);
        boolean brow = z > 6 && z < 11 && y == 9 && dx > 1 && dx < 5;
        boolean fang = y > 0 && y < 3 && dx == 3 && (z == 18 && y > 0 || z > 10 && z % 2 == 0 && y == 2);
        if (fang) {
            return 0xFFFFF8E6;
        }
        if (!skull && !snout && !brow) {
            return 0;
        }
        if (skull && dx == 4 && y > 5 && y < 8 && z > 6 && z < 10) {
            return z == 8 ? 0xFF2A1408 : 0xFFFFD83C;
        }
        if (z == 20 && y == 5 && dx == 1) {
            return 0xFF0E3A36;
        }
        if (brow || snout && y == 3) {
            return Pix.tone(GOLD, 0.5 + z * 0.01 + grain(x, y, z, 0.25));
        }
        return Pix.tone(JADE, 0.3 + y * 0.055 - (z % 3 == 0 && dx > 1 ? 0.14 : 0) + grain(x, y, z, 0.16));
    }

    // ---- glitch and slime

    static final PixelModel PLATE = PixelModel.of(1, 1, 1, 0.5, 0.5, 0.5, (x, y, z) -> 0xFFFFFFFF);
    /** The pattern every player knows from a texture that is not there. */
    static final PixelModel MISSING = PixelModel.of(4, 4, 4, 2, 2, 2, (x, y, z) -> (x / 2 + y / 2 + z / 2) % 2 == 0
            ? 0xFFF800F8 : 0xFF000000);
    /** The edges and the shiny spots of a slime; the clear sides between them are drawn as light. */
    static final PixelModel SLIME_SHELL = PixelModel.of(14, 14, 14, 7, 0, 7, (x, y, z) -> {
        int sides = (x % 13 == 0 ? 1 : 0) + (y % 13 == 0 ? 1 : 0) + (z % 13 == 0 ? 1 : 0);
        if (sides == 0) {
            return 0;
        }
        boolean gleam = y == 13 && z > 1 && z < 6 && x > 1 && x < 6 && (x + z < 8 && (x < 3 || z < 3))
                || z == 13 && x > 1 && x < 4 && y > 7 && y < 12 && (x == 2 || y == 11);
        if (gleam) {
            return 0xFFF2FFE0;
        }
        return sides > 1 ? Pix.tone(GOO, 0.3 + y * 0.035 + grain(x / 3, y / 3, z / 3, 0.24)) : 0;
    });
    static final PixelModel SLIME_SKIN = PixelModel.of(14, 14, 14, 7, 0, 7, (x, y, z) ->
            GOO[4 + ((x / 3 + y / 4 + z / 3) % 3 == 0 ? 1 : 0)]);
    static final PixelModel SLIME_CORE = PixelModel.of(10, 10, 10, 5, -2, 5, (x, y, z) -> {
        int out = (x % 9 == 0 ? 1 : 0) + (y % 9 == 0 ? 1 : 0) + (z % 9 == 0 ? 1 : 0);
        if (out > 1) {
            return 0;
        }
        boolean face = z == 9;
        if (face && y > 4 && y < 8 && (x > 0 && x < 4 || x > 5 && x < 9)) {
            return y == 7 && (x == 1 || x == 6) ? 0xFFE8FFD0 : 0xFF17301A;
        }
        if (face && (y == 3 && x > 3 && x < 7 || y == 2 && x > 4 && x < 7)) {
            return y == 2 ? 0xFFD8566A : 0xFF17301A;
        }
        return Pix.tone(GOO, 0.22 + y * 0.045 + grain(x / 2, y / 2, z / 2, 0.34));
    });
}
