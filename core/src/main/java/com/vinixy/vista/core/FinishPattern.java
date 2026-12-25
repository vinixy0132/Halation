package com.vinixy.vista.core;

/**
 * The patterns themselves. u runs along the weapon towards its tip and v across it, both in units of a sixty-fourth of
 * the item, so nothing here depends on how large the item's picture is.
 */
final class FinishPattern {
    private static final double TAU = Math.PI * 2;

    private static final int[] STEEL = {0xFF1C222E, 0xFF303A4B, 0xFF4B586C, 0xFF6B7A8F, 0xFF92A1B3, 0xFFBAC7D3, 0xFFE4ECF2};
    private static final int[] BRONZE = {0xFF2C1A18, 0xFF4F2E22, 0xFF7A4A2C, 0xFFA66C38, 0xFFCC954F, 0xFFE8C07A, 0xFFFBE7B8};
    private static final int[] GOLD = {0xFF3A1D12, 0xFF6E3C16, 0xFFA8661C, 0xFFD6972B, 0xFFF2C24A, 0xFFFFE287, 0xFFFFF8D2};
    private static final int[] GREEN = {0xFF04221E, 0xFF083B30, 0xFF0C5A43, 0xFF138059, 0xFF2BA873, 0xFF62CE97, 0xFFB2F0CB};
    private static final int[] TIGER = {0xFF4A1410, 0xFF86290F, 0xFFC04A12, 0xFFEB7419, 0xFFFF9C33, 0xFFFFC46B, 0xFFFFEBC2};
    private static final int[] SOOT = {0xFF09080D, 0xFF110F18, 0xFF1B1824, 0xFF282432, 0xFF383343, 0xFF4E4759, 0xFF6D6476};
    private static final int[] BLOOD = {0xFF120309, 0xFF260511, 0xFF45081A, 0xFF6D0D22, 0xFF9A162B, 0xFFC92A39, 0xFFF05C5A};
    private static final int[] ICE = {0xFF16345E, 0xFF23548A, 0xFF3A7DB8, 0xFF62A8DA, 0xFF95CEF0, 0xFFC8EBFB, 0xFFF6FDFF};
    private static final int[] CARBON = {0xFF07080C, 0xFF0E1016, 0xFF161922, 0xFF20242F, 0xFF2D323F, 0xFF3F4554, 0xFF5A6172};
    private static final int[] SCALE = {0xFF031C1E, 0xFF06363A, 0xFF0A5652, 0xFF127C69, 0xFF2BA67F, 0xFF67D094, 0xFFC5F5B4};
    private static final int[] BOARD = {0xFF04201A, 0xFF073327, 0xFF0B4A35, 0xFF106344, 0xFF1A8055, 0xFF31A06B, 0xFF6CCB93};
    private static final int[] NAVY = {0xFF060A22, 0xFF0B1235, 0xFF121D4E, 0xFF1C2D6D, 0xFF2B4490, 0xFF4666B5, 0xFF7C9BDC};
    private static final int[] ROCK = {0xFF0C080C, 0xFF171014, 0xFF241A1E, 0xFF34272A, 0xFF483738, 0xFF624D4A, 0xFF857066};
    private static final int[] SLATE = {0xFF13171F, 0xFF1F2631, 0xFF2F3947, 0xFF435061, 0xFF5D6C7D, 0xFF80909F, 0xFFABB9C3};
    private static final int[] PLUM = {0xFF08040C, 0xFF110817, 0xFF1D0E25, 0xFF2D1736, 0xFF42234B, 0xFF603763, 0xFF8B5585};
    private static final int[] PINK = {0xFF6A1746, 0xFFA32C66, 0xFFD6508A, 0xFFF27DAA, 0xFFFFABC8, 0xFFFFD2E0, 0xFFFFF3F5};
    private static final int[] CHINA = {0xFF5B6A8E, 0xFF8494B4, 0xFFAEBBD1, 0xFFCED7E4, 0xFFE4E9F0, 0xFFF3F5F8, 0xFFFFFFFF};
    private static final int[] COBALT = {0xFF0A1A55, 0xFF122C80, 0xFF1C44AB, 0xFF3063D0, 0xFF5588E8, 0xFF8BB2F6, 0xFFC5DBFF};
    private static final int[] SEA = {0xFF051C3C, 0xFF08305A, 0xFF0C4B7E, 0xFF146E9F, 0xFF2E98BC, 0xFF68C4D4, 0xFFB5E9E8};
    private static final int[] CLOUD = {0xFF0A0D20, 0xFF141A35, 0xFF212B4D, 0xFF334067, 0xFF4B5B84, 0xFF6C7EA5, 0xFF9AACC9};
    private static final int[] CHERRY = {0xFF4A0716, 0xFF7D0D20, 0xFFB5162B, 0xFFDF2B3A, 0xFFF65A57, 0xFFFF938A, 0xFFFFD3C9};
    private static final int[] CREAM = {0xFF8C6C80, 0xFFB79AA6, 0xFFDBC5C8, 0xFFF0E1DD, 0xFFFBF2EA, 0xFFFFFAF4, 0xFFFFFFFF};
    private static final int[] MINT = {0xFF07402E, 0xFF0C6340, 0xFF188C55, 0xFF38B56F, 0xFF70D791, 0xFFABF0B8, 0xFFE0FFE3};
    private static final int[] KOI = {0xFF6A1A10, 0xFFA82E12, 0xFFDC4B18, 0xFFF97329, 0xFFFF9C4C, 0xFFFFC58A, 0xFFFFE9CF};
    private static final int[] POND = {0xFF03222E, 0xFF063A47, 0xFF0A5560, 0xFF117378, 0xFF25938F, 0xFF58B8A8, 0xFFA3DEC8};
    private static final int[] GRAPE = {0xFF190B36, 0xFF2B1457, 0xFF43217E, 0xFF6034A6, 0xFF8351C9, 0xFFAB7FE4, 0xFFD9BDF9};
    private static final int[] SLIME = {0xFF1C3A06, 0xFF356208, 0xFF578F0C, 0xFF82BF15, 0xFFB0E62C, 0xFFD8FB6B, 0xFFF7FFC6};
    private static final int[] SKY = {0xFFFFE08A, 0xFFFFB85C, 0xFFFF8A55, 0xFFF75C6C, 0xFFD43F87, 0xFF97349A, 0xFF5B2C93,
        0xFF33237A,
        0xFF1D1957};
    private static final int[] FILM = {0xFF120E24, 0xFF2A1B5E, 0xFF3D3AA6, 0xFF1F7CC4, 0xFF17B3A6, 0xFF6FD45E, 0xFFE9D94A,
        0xFFF58A3C, 0xFFDD3F7C, 0xFF7A2A9A, 0xFF2C1650};
    private static final int[] SPLASH = {0xFFFF3F86, 0xFF16B7E8, 0xFFFFC928, 0xFF8A4DF0, 0xFFFF7A2B, 0xFF27C88A};
    private static final int[] FERN = {0xFF22301D, 0xFF3C5029, 0xFF66763A, 0xFFA59B66};

    /** Signs of no real script. Each line has the numbers u0 v0 u1 v1. */
    private static final double[][][] RUNES = {
        {{-4, 0, 4, 0}, {4, 0, 1, 3}, {4, 0, 1, -3}},
        {{-4, -3, 4, -3}, {4, -3, -2, 3}, {-2, 3, 4, 3}},
        {{-1, 3, 2, 0}, {2, 0, -1, -3}, {-1, -3, -4, 0}, {-4, 0, -1, 3}, {2, 0, 5, 0}},
        {{-4, 3, 4, 3}, {4, 3, 0, -1}, {0, -1, 2, -3}, {-4, 3, -4, 0}},
        {{-4, 3, -1, 0}, {-1, 0, -4, -3}, {-1, 0, 2, 0}, {2, 0, 5, 3}, {2, 0, 5, -3}},
        {{-4, 0, 4, 0}, {2, -3, 2, 3}, {-1.4, -3, -1.4, 3}},
        {{-4, -3, -4, 3}, {-4, 0, 1, 0}, {1, 0, 4, 3}, {1, 0, 4, -3}},
    };

    private final FinishShape shape;
    private final Finish finish;
    private final int salt;
    /** Where this seed starts in patterns that go on forever. */
    private final double du;
    private final double dv;
    private final double chance;
    private final double length;
    private final double centre;

    /** Set by the pattern: how much the last pixel shines by itself, and in which colour. */
    double glow;
    int light;

    private double p;
    private int x;
    private int y;
    private double t;
    private double lit;

    // The last answer of near().
    private double d1;
    private double d2;
    private double nu;
    private double nv;
    private int id;
    private int other;

    FinishPattern(FinishShape shape, Finish finish, int seed) {
        this.shape = shape;
        this.finish = finish;
        salt = 9000 + seed * 61;
        du = 300 + Noise.at(seed, 1) * 400;
        dv = 300 + (Noise.at(seed, 2) - 0.5) * 8;
        chance = Noise.at(seed, 3);
        length = Math.max(1, shape.to - shape.from);
        centre = (shape.left + shape.right) / 2;
    }

    /** From 0 to 1 within the loop. */
    void time(double phase) {
        p = phase;
    }

    int paint(int i, double u, double v, double shade) {
        x = i % shape.size;
        y = i / shape.size;
        t = Math.clamp((u - shape.from) / length, 0, 1);
        lit = shade;
        return switch (finish) {
            case NONE -> shape.item[i];
            case FERNWALK -> fernwalk();
            case STUDIO_FLOOR -> studioFloor(u + du, v + dv);
            case SUGAR_RUSH -> sugarRush(u + du, v);
            case THOUSAND_FOLDS -> thousandFolds(u + du, v);
            case SOURDROP -> sourdrop(u, v);
            case HOARFROST -> hoarfrost(i, u + du, v + dv);
            case DUSKSTRIPE -> duskstripe(u + du, v);
            case PETALFALL -> petalfall(u + du, v);
            case WIDOW_SILK -> widowSilk(u + du, v + dv);
            case TIDEBREAK -> tidebreak(u + du, v);
            case LAST_FERRY -> lastFerry(u, v - centre);
            case KOI_GARDEN -> koiGarden(u + du, v);
            case GREEN_HEART -> greenHeart(u + du, v + dv);
            case GILDED_IVY -> gildedIvy(u + du, v);
            case MENDED_BOWL -> mendedBowl(u + du, v + dv);
            case SOLDERLINE -> solderline(u + du, v);
            case OIL_ON_WATER -> oilOnWater(u + du, v + dv);
            case EVENGLOW -> evenglow(u, v);
            case WYRMHIDE -> wyrmhide(u + du, v);
            case GRIDRUNNER -> gridrunner(u + du, v);
            case BAD_SIGNAL -> badSignal(u, v);
            case RUNEKEEPER -> runekeeper(u, v);
            case STORMCELL -> stormcell(u + du, v);
            case MAGMA_VEIN -> magmaVein(u + du, v + dv);
            case STAR_ATLAS -> starAtlas(u + du, v + dv);
        };
    }

    // ---- Helpers

    private int tone(int[] ramp, double level) {
        return Pix.tone(ramp, level + lit);
    }

    /** Light and shadow on a colour that has no ramp, in steps so that pixels form clear groups. */
    private int shade(int rgb, double amount) {
        double s = Math.round((lit + amount) * 12) / 12.0;
        return s < 0 ? Colors.mix(rgb, 0xFF150A2C, -s * 1.5) : Colors.mix(rgb, 0xFFFFF4DC, s * 1.3);
    }

    private int shine(int argb, double strength, int base) {
        double s = Math.round(Math.clamp(strength, 0, 1) * 8) / 8.0;
        glow = Math.max(glow, s);
        light = argb;
        return Colors.mix(base, argb, s);
    }

    private static double frac(double d) {
        return d - Math.floor(d);
    }

    private static double wave(double turns) {
        return Math.sin(turns * TAU);
    }

    static double line(double u, double v, double u0, double v0, double u1, double v1) {
        double a = u1 - u0;
        double b = v1 - v0;
        double k = Math.clamp(((u - u0) * a + (v - v0) * b) / Math.max(1e-9, a * a + b * b), 0, 1);
        return Math.hypot(u - u0 - a * k, v - v0 - b * k);
    }

    /** Finds the nearest and second nearest of points scattered one per cell. */
    private void near(double u, double v, double cell, int with) {
        int cu = (int) Math.floor(u / cell);
        int cv = (int) Math.floor(v / cell);
        d1 = 1e9;
        d2 = 1e9;
        for (int b = cv - 1; b <= cv + 1; b++) {
            for (int a = cu - 1; a <= cu + 1; a++) {
                int key = a * 911 + b;
                double pu = (a + 0.15 + 0.7 * Noise.at(key, with)) * cell;
                double pv = (b + 0.15 + 0.7 * Noise.at(key, with + 1)) * cell;
                double d = Math.hypot(u - pu, v - pv);
                if (d < d1) {
                    d2 = d1;
                    other = id;
                    d1 = d;
                    id = key;
                    nu = u - pu;
                    nv = v - pv;
                } else if (d < d2) {
                    d2 = d;
                    other = key;
                }
            }
        }
    }

    // ---- Everyday

    private int fernwalk() {
        double cx = Math.floor(x / shape.scale / 2);
        double cy = Math.floor(y / shape.scale / 2);
        double a = Noise.cloud((cx + du) / 4.2, cy / 4.2, salt) + 0.10 * (Noise.at((int) (cx * 57 + cy), salt + 9) - 0.5);
        double b = Noise.cloud(cx / 3.1, (cy + du) / 3.1, salt + 20)
                + 0.10 * (Noise.at((int) (cx * 57 + cy), salt + 8) - 0.5);
        int c = a > 0.6 ? FERN[3] : b > 0.58 ? FERN[0] : a > 0.47 ? FERN[2] : FERN[1];
        return shade(c, 0);
    }

    private int studioFloor(double u, double v) {
        int c = Pix.tone(CREAM, 0.68 + lit + 0.1 * (Noise.flat(u / 5, v / 1.4, salt) - 0.5));
        for (int layer = 0; layer < 2; layer++) {
            double cell = layer == 0 ? 17 : 12.5;
            near(u + layer * 7.3, v + layer * 3.1, cell, salt + layer * 5);
            double angle = Math.atan2(nv, nu);
            double size = cell * (0.2 + 0.16 * Noise.at(id, salt + 40 + layer));
            double r = size * (0.92 + 0.2 * Math.sin(angle * 3 + id % 7) + 0.16 * Math.sin(angle * 5 + id % 5));
            int paint = SPLASH[Math.floorMod((int) (Noise.at(id, salt + 50 + layer) * 60), SPLASH.length)];
            if (d1 < r) {
                double rim = d1 > r - 1 ? nv > 0 ? -0.3 : 0.28 : 0;
                c = shade(paint, rim + 0.04);
            } else {
                // Drops that flew off the splash.
                double turn = angle / TAU * 5 + Noise.at(id, salt + 60);
                double away = size + 1.8 + 2.5 * Noise.at(id * 7 + (int) Math.floor(turn), salt + 61);
                if (Math.hypot(d1 - away, (frac(turn) - 0.5) * d1 * TAU / 5) < 0.8) {
                    c = shade(paint, 0);
                }
            }
        }
        return c;
    }

    private int sugarRush(double u, double v) {
        double f = frac((u + v * 0.95) / 15);
        double gloss = Math.abs(v + 2.4) < 0.75 ? 0.24 : v > 3.5 ? -0.08 : 0;
        if (Noise.at(x * 83 + y, salt) > 0.965) {
            gloss += 0.25;
        }
        double rim = f > 0.36 && f < 0.4 || f > 0.96 ? -0.18 : 0;
        return f < 0.4 ? tone(CHERRY, 0.5 + gloss + rim) : f > 0.62 && f < 0.75 ? tone(MINT, 0.52 + gloss)
                : tone(CREAM, 0.66 + gloss + rim);
    }

    // ---- Fine

    private int thousandFolds(double u, double v) {
        double bend = 15 * (Noise.cloud(u / 24, v / 15, salt) - 0.5) + 1.6 * wave(u / 17);
        double layer = (v + bend) / 3.1;
        double f = frac(layer);
        int number = (int) Math.floor(layer);
        double level = f < 0.2 ? 0.16 : f < 0.5 ? 0.42 : f < 0.8 ? 0.62 : 0.84;
        level += 0.1 * (Noise.at(number, salt + 7) - 0.5);
        return tone(Math.floorMod(number, 5) == 0 ? BRONZE : STEEL, level);
    }

    private int sourdrop(double u, double v) {
        // Slime runs down from the tip in drops of different length.
        double column = (v + 60) / 3.6;
        int lane = (int) Math.floor(column);
        double reach = 0.66 - 0.5 * Math.pow(Noise.at(lane, salt), 1.4);
        double end = shape.from + length * reach;
        double side = Math.abs(frac(column) - 0.5) * 3.6;
        double solidFrom = shape.from + length * 0.68 + 1.5 * wave(v / 9);
        double round = u < end + 2 ? Math.hypot(side, u - end - 2) - 1.75
                : side - 1.25 - 0.35 * Math.clamp((u - end) / 20, 0, 1);
        double d = Math.min(round, solidFrom - u);
        if (d < 0) {
            near(u * 1.2, v * 1.2, 8, salt + 5);
            double level = d > -0.75 ? 0.4 : 0.66;
            if (u > solidFrom && d1 < 2.1) {
                level = d1 > 1.4 ? 0.36 : nv < -0.2 && nu > 0.2 ? 0.98 : 0.8;
            }
            if (u < solidFrom && side < 0.8 && u > end + 1 && u < end + 3.5) {
                level = 0.96;
            }
            glow = 0.42;
            light = tone(SLIME, level);
            return light;
        }
        double drip = d < 1 ? -0.28 : 0;
        boolean dot = Math.hypot(frac((u + v) / 5) - 0.5, frac((u - v) / 5) - 0.5) < 0.12 + 0.3 * (1 - t);
        return tone(GRAPE, (dot ? 0.62 : 0.44) + drip);
    }

    private int hoarfrost(int i, double u, double v) {
        near(u * 0.72, v, 8.5, salt);
        double facet = 0.3 + 0.42 * Noise.at(id, salt + 3) + (nu * 0.5 - nv) * 0.035;
        double seam = d2 - d1;
        double level = seam < 0.8 ? 0.95 : seam < 1.7 ? facet - 0.14 : facet;
        // Rime grows in from the edges in fine needles.
        double rime = 2.4 + 3.4 * Noise.flat(u / 1.3, v / 3, salt + 4) - (1 - t) * 1.2;
        if (shape.edge[i] < rime) {
            level = Math.max(level, 0.88 + 0.1 * Noise.at(x * 31 + y, salt + 5));
        }
        near(u, v, 17, salt + 8);
        if (Math.min(Math.abs(nu), Math.abs(nv)) < 0.45 && d1 < 3) {
            level = 1;
            glow = 0.5;
            light = 0xFFFFFFFF;
        }
        return tone(ICE, level);
    }

    private int duskstripe(double u, double v) {
        double w = Math.abs(((v + 7) % 14 + 14) % 14 - 7) / 7;
        double shift = Math.floor(Math.floor(v / 7) / 2) * 0.5;
        double k = u / 9.5 + shift + 0.22 * Noise.flat(u / 14, v / 9, salt)
                + 0.07 * Math.abs(v - Math.floor(v / 14 + 0.5) * 14);
        double f = Math.abs(frac(k) - 0.5);
        double thick = 0.31 * Math.pow(w, 0.8) - 0.035
                + 0.07 * (Noise.at((int) Math.floor(k) * 5 + (int) Math.floor(v / 7), salt + 3) - 0.5);
        if (f < thick) {
            return tone(SOOT, 0.3 + (frac(k) > 0.5 && f > thick - 0.09 ? 0.2 : 0));
        }
        double fur = 0.12 * (Noise.flat(u / 3.5, v * 1.2, salt + 4) - 0.5);
        return tone(TIGER, 0.5 + 0.26 * w * w + fur + (f < thick + 0.07 ? -0.16 : 0));
    }

    // ---- Choice

    private int petalfall(double u, double v) {
        double lane = Math.floor((v + 9) / 18);
        double w = v - lane * 18;
        double branch = 4.4 * wave(u / 47 + lane * 0.37 + chance) + 1.1 * wave(u / 13);
        double twig = Math.abs(w - branch);
        int c = tone(PLUM, 0.34 + 0.14 * (Noise.cloud(u / 15, v / 8, salt) - 0.5));
        if (twig < 1.25) {
            c = tone(BRONZE, w < branch - 0.3 ? 0.52 : 0.24);
        }
        near(u, v + 70, 12.5, salt + 1);
        double r = d1;
        if (Noise.at(id, salt + 2) < 0.82) {
            double turn = frac(Math.atan2(nv, nu) / TAU * 5 + Noise.at(id, salt + 3));
            double petal = 4.9 * (0.74 + 0.26 * Math.sin(turn * Math.PI)) - (Math.abs(turn - 0.5) < 0.07 ? 0.9 : 0);
            petal *= 0.72 + 0.34 * Noise.at(id, salt + 4);
            if (r < petal) {
                if (r < 1.05) {
                    return tone(GOLD, 0.8);
                }
                double level = 0.36 + 0.46 * r / petal - nv * 0.02 - (turn < 0.1 || turn > 0.9 ? 0.2 : 0);
                return tone(PINK, r < 2 && turn > 0.4 && turn < 0.6 ? 0.2 : level);
            }
            if (r < petal + 0.9) {
                return Colors.mix(c, 0xFF050208, 0.6);
            }
        }
        near(u + 40, v + 40, 7.5, salt + 9);
        if (Noise.at(id, salt + 10) > 0.62) {
            double a = Noise.at(id, salt + 11) * TAU;
            double along = nu * Math.cos(a) + nv * Math.sin(a);
            double across = nv * Math.cos(a) - nu * Math.sin(a);
            if (along * along / 3.2 + across * across / 0.9 < 1) {
                return tone(PINK, along > 0 ? 0.76 : 0.56);
            }
        }
        return c;
    }

    private int widowSilk(double u, double v) {
        // Webs of eight threads whose rings are straight between them, one behind the other along the weapon.
        double step = 23;
        double row = Math.floor((v - dv + 11.5) / step);
        double at = u / step + 0.5 * (row % 2);
        int n = (int) Math.floor(at);
        int key = n * 31 + (int) row;
        double a = (frac(at) - 0.5) * step;
        double b = v - dv - row * step - (Noise.at(key, salt) - 0.5) * 5;
        double r = Math.max(Math.max(Math.abs(a), Math.abs(b)), (Math.abs(a) + Math.abs(b)) * 0.7071);
        double spoke = Math.min(Math.min(Math.abs(a), Math.abs(b)), Math.abs(Math.abs(a) - Math.abs(b)) * 0.7071);
        double gap = 2.5 + 0.35 * r / 4;
        double ring = frac(r / gap) * gap;
        double fade = 0.16 * (Noise.cloud(u / 12, v / 9, salt + 6) - 0.5);
        int c = tone(BLOOD, 0.6 - Math.min(0.3, r * 0.024) + fade);
        boolean torn = Noise.at((int) Math.floor(r / gap) * 9 + (int) (Math.atan2(b, a) / TAU * 8 + 8), salt + key) > 0.86;
        boolean inside = r > 1 && r < 11.6;
        // Its owner waits next to the middle.
        double side = Noise.at(key, salt + 3) > 0.5 ? 1 : -1;
        double su = a - side * 4.4;
        double sv = b + 0.4;
        double body = Math.min(Math.hypot(su + 1.4 * side, sv) - 1.9, Math.hypot(su - 1.3 * side, sv) - 1.15);
        for (int leg = -1; leg <= 1; leg += 2) {
            body = Math.min(body, line(su, Math.abs(sv), leg * 0.6, 0.8, leg * 2.6, 3) - 0.32);
            body = Math.min(body, line(su, Math.abs(sv), leg * 2.6, 3, leg * 3.8, 5) - 0.3);
        }
        if (Noise.at(key, salt + 4) > 0.4 && body < 0) {
            return Math.hypot(su + 1.5 * side, sv) < 0.85 ? 0xFFFF3B52 : tone(SOOT, sv < -0.4 ? 0.46 : 0.12);
        }
        if (inside && spoke < 0.38) {
            return tone(STEEL, 0.94 - r * 0.02);
        }
        if (inside && ring < 0.75 && r > 2.2 && !torn) {
            return tone(STEEL, 0.76 - r * 0.016);
        }
        return c;
    }

    private int tidebreak(double u, double v) {
        double period = 15;
        double swell = 3.1 * wave(v / 21 + chance) + 1.2 * wave(v / 9 + chance * 3);
        double at = (u - swell) / period;
        int row = (int) Math.floor(at);
        double shift = Noise.at(row, salt) * 9;
        double claw = Math.abs(wave((v + shift) / 6.4));
        double d = frac(at) * period;
        double foam = period - 4.1 + 2.4 * claw;
        if (d > foam) {
            double deep = d - foam;
            return deep < 0.9 ? tone(ICE, 0.52) : tone(CHINA, deep < 1.8 ? 0.62 : 0.9);
        }
        if (d < 1.1) {
            return tone(SEA, 0.12);
        }
        // Spray above the next crest and curved lines in the water.
        near(u, v + 30, 4.2, salt + 4);
        if (d < 5 && d1 < 0.85 && Noise.at(id, salt + 5) > 0.45) {
            return tone(CHINA, 0.88);
        }
        double lines = frac((d + 0.8 * wave((v + shift) / 12.8)) / 3.1);
        return tone(SEA, 0.16 + 0.5 * d / period + (lines < 0.34 ? 0.2 : 0));
    }

    private int lastFerry(double u, double v) {
        double h = shape.from + length * 0.2;
        double wide = Math.max(6, (shape.right - shape.left) / 2);
        double sun = Math.clamp(wide * 0.74, 5, 11);
        double up = u - h;
        double sway = (chance - 0.5) * wide * 0.7;
        if (up < 0) {
            double glint = Math.abs(v - sway * 0.5) < sun * (0.9 + up * 0.03) && frac(up / 2.9) < 0.42
                    && Noise.at((int) Math.floor(up / 2.9) * 31 + (int) Math.floor(v / 3), salt) > 0.25 ? 1 : 0;
            return glint > 0 ? shade(SKY[1], 0) : tone(SEA, 0.34 + up * 0.012 + (frac(up / 2.9 + 0.5) < 0.3 ? 0.13 : 0));
        }
        // The boat, then the palms, then the sun, then the sky.
        double bv = v - wide * 0.18 + sway;
        boolean hull = up < 1.8 && Math.abs(bv) < 3.7 - (1.8 - up) * 0.5 || up < 3.2 && Math.abs(bv) < 2.3
                || up < 5 && Math.abs(bv - 0.8) < 0.55;
        if (hull) {
            return up > 1.9 && up < 2.7 && Math.abs(Math.abs(bv) - 1.2) < 0.45 ? 0xFFFFE9A0 : 0xFF2A1140;
        }
        for (int side = -1; side <= 1; side += 2) {
            double tall = length * (side < 0 ? 0.36 : 0.52);
            double rootV = side * (wide - 0.8);
            double topV = rootV - side * Math.min(4.2, wide * 0.4);
            double k = Math.clamp(up / tall, 0, 1);
            double trunk = rootV + (topV - rootV) * k * k;
            if (up < tall && Math.abs(v - trunk) < 0.8) {
                return 0xFF23103A;
            }
            double ru = up - tall;
            double rv = v - topV;
            for (int leaf = 0; leaf < 6; leaf++) {
                double a = leaf * TAU / 6 + 0.5;
                double du1 = Math.cos(a) * 3.4 + 1.2;
                double dv1 = Math.sin(a) * 3.6;
                double tipU = Math.cos(a) * 4.4 - 1.6;
                double tipV = Math.sin(a) * 6;
                if (Math.min(line(ru, rv, 0, 0, du1, dv1) - 0.35, line(ru, rv, du1, dv1, tipU, tipV) - 0.25) < 0.45) {
                    return shade(0xFF2B1244, Math.cos(a) > 0.3 ? 0.06 : 0);
                }
            }
        }
        double su = up - sun * 0.42;
        double sv = v - sway * 0.5;
        if (Math.hypot(su, sv) < sun && !(su < sun * 0.45 && frac(su / 2.8) < 0.16 + 0.3 * (0.45 - su / sun) / 1.4)) {
            return shade(su > sun * 0.45 ? 0xFFFFF0A8 : su > 0 ? 0xFFFFD873 : 0xFFFFB65A, -lit * 0.6);
        }
        double band = 1.4 + up / (length * 0.8) * (SKY.length - 1.4) + 0.4 * wave(v / 26);
        int c = SKY[Math.clamp((int) Math.floor(band), 0, SKY.length - 1)];
        if (band > 5.6 && Noise.at(x * 57 + y, salt + 3) > 0.955) {
            return 0xFFFFF2C9;
        }
        return shade(c, (frac(band) < 0.3 ? 0.03 : 0) - lit * 0.3);
    }

    private int koiGarden(double u, double v) {
        double lane = Math.floor((v + 9) / 18);
        double w = v - lane * 18;
        double step = 23;
        double at = u / step + lane * 0.5;
        int n = (int) Math.floor(at);
        double fu = (frac(at) - 0.5) * step;
        int key = n * 13 + (int) lane;
        boolean down = Noise.at(key, salt) > 0.5;
        double along = down ? -fu : fu;
        double spine = (Noise.at(key, salt + 1) - 0.5) * 4 + 1.7 * Math.sin(along * 0.36 + Noise.at(key, salt + 2) * 6);
        double off = w - spine;
        double body = along > 6.6 || along < -5 ? -1 : 2.9 * Math.pow(Math.clamp((6.6 - along) / 4.6, 0, 1), 0.5)
                * Math.clamp((along + 7.6) / 6.6, 0, 1);
        if (Math.abs(off) < body) {
            if (Math.abs(along - 4.7) < 0.5 && Math.abs(Math.abs(off) - 1.2) < 0.5) {
                return 0xFF1B0F16;
            }
            double level = 0.72 - off * 0.05 - (Math.abs(off) > body - 0.75 ? 0.4 : 0);
            boolean patch = Noise.flat(along / 3.1 + key * 7, off / 2.4, salt + 3) > 0.5 || along > 5.4;
            return tone(patch ? KOI : CHINA, patch ? level - 0.12 : level + 0.05);
        }
        // Tail and fins let the water show through.
        double tail = along < -4 && along > -10 ? Math.abs(Math.abs(off) - (-4 - along) * 0.42) : 9;
        double fin = Math.min(line(along, Math.abs(off), 2.2, 2, -0.4, 4.4), line(along, Math.abs(off), -2.2, 1.6, -3.8, 3));
        if (tail < 1 || fin < 0.75) {
            return tone(CHINA, 0.5);
        }
        near(u + 11, v + 50, 23, salt + 6);
        if (d1 < 4.6 && !(Math.abs(nv - nu * 0.5) < 0.6 + nu * 0.2 && nu > 0)) {
            double vein = Math.abs(wave(Math.atan2(nv, nu) / TAU * 4)) < 0.2 ? 0.12 : 0;
            return d1 > 3.8 ? tone(MINT, 0.2) : tone(MINT, 0.42 + vein - nv * 0.03);
        }
        double ripple = Math.abs(Noise.cloud(u / 9, v / 6, salt + 7) - 0.5);
        double shadow = Math.abs(off - 2) < body ? -0.16 : 0;
        return tone(POND, ripple < 0.022 ? 0.68 : 0.36 + shadow);
    }

    // ---- Prized

    private int greenHeart(double u, double v) {
        double warp = 3 * (Noise.cloud(u / 10, v / 10, salt + 5) - 0.5);
        near(u + warp, v - warp, 17, salt);
        double seam = d2 - d1;
        if (seam < 1.5) {
            return tone(GOLD, seam < 0.75 ? 0.82 : 0.5);
        }
        if (seam < 2.5) {
            return tone(GREEN, 0.05);
        }
        double rings = d1 * 0.62 + 1.1 * Noise.flat(u / 5, v / 5, salt + 8);
        int ring = (int) Math.floor(rings);
        double level = 0.14 + 0.66 * Noise.at(ring * 17 + id, salt + 9);
        return tone(GREEN, level + (frac(rings) < 0.28 ? 0.13 : 0));
    }

    private int gildedIvy(double u, double v) {
        double lane = Math.floor((v + 8.5) / 17);
        double w = (v - lane * 17) * (lane % 2 == 0 ? 1 : -1);
        double period = 25;
        double s = frac(u / period + lane * 0.3);
        double stem = 3.7 * wave(s);
        double slope = Math.cos(s * TAU) * 3.7 * TAU / period;
        double best = Math.abs(w - stem) / Math.sqrt(1 + slope * slope) - 0.62;
        boolean leaf = false;
        // Every bend of the stem holds a curl on its inner side, with leaves on the outer one.
        for (int k = -1; k <= 2; k++) {
            double side = Math.floorMod(k, 2) == 0 ? 1 : -1;
            double cu = (0.25 + k * 0.5 - s) * period;
            double r = Math.hypot(cu, w + side * 1.4);
            double turn = frac(Math.atan2((w + side * 1.4) * side, -cu) / TAU);
            for (int ring = 0; ring < 2; ring++) {
                double wound = (turn + ring) * 2.05;
                if (wound < 4 && r < 4.6) {
                    best = Math.min(best, Math.abs(r - wound) - 0.5);
                }
            }
            for (int j = -1; j <= 1; j += 2) {
                double lu = -cu + j * 4.4;
                double lv = (w - side * 4.9) * side;
                double a = lu * 0.8 * j + lv * 0.6;
                double b = lv * 0.8 - lu * j * 0.6;
                double d = Math.sqrt(a * a / 6.2 + b * b / 1.5) - 1;
                if (d < best) {
                    best = d;
                    leaf = d < 0 && Math.abs(b) > 0.35;
                }
            }
            if (Math.hypot(cu, w + side * 1.4) < 1.1) {
                return tone(COBALT, w + side * 1.4 < -0.1 ? 0.95 : 0.66);
            }
        }
        if (best < 0) {
            return tone(GOLD, leaf ? 0.56 : 0.76);
        }
        double cloth = Math.floorMod((int) Math.floor(u / 2.1) + (int) Math.floor(v / 2.1), 2) == 0 ? 0.05 : 0;
        return tone(NAVY, best < 0.9 ? 0.06 : 0.3 + cloth);
    }

    private int mendedBowl(double u, double v) {
        double warp = 2.4 * (Noise.cloud(u / 8, v / 8, salt + 5) - 0.5);
        near(u * 0.8 + warp, v + warp, 17, salt);
        double seam = d2 - d1;
        if (seam < 1.55) {
            return tone(GOLD, seam < 0.8 ? 0.86 : 0.5);
        }
        double glaze = seam < 2.4 ? -0.3 : 0;
        // Painted bands: a pair of lines, a row of leaves, clouds in between.
        double band = frac(u / 31) * 31;
        double wv = v - 300;
        boolean cobalt = Math.abs(band - 4) < 0.6 || Math.abs(band - 17) < 0.6 || Math.abs(band - 5.8) < 0.35
                || Math.abs(band - 15.2) < 0.35;
        double cell = frac(wv / 6.5) - 0.5;
        double leafV = cell * 6.5;
        double leafU = band - 10.5;
        double petal = Math.abs(leafV) / 2.4 + Math.abs(leafU) / 3.7;
        cobalt |= petal < 1 && petal > 0.62 || petal < 0.26;
        double scroll = Math.hypot(band - 24, (frac(wv / 9 + 0.5) - 0.5) * 9);
        double swirl = frac(Math.atan2(band - 24, (frac(wv / 9 + 0.5) - 0.5) * 9) / TAU) * 2.1;
        cobalt |= scroll < 4 && (Math.abs(scroll - swirl) < 0.45 || Math.abs(scroll - swirl - 2.1) < 0.45);
        return cobalt ? tone(COBALT, 0.42 + glaze * 0.4) : tone(CHINA, 0.68 + glaze);
    }

    private int solderline(double u, double v) {
        double pitch = 3.4;
        // Chips sit in a loose row; the traces run between and under them.
        double lane = Math.floor((v + 9) / 18);
        double w = v - lane * 18;
        double at = u / 27 + lane * 0.4;
        int n = (int) Math.floor(at);
        double cu = (frac(at) - 0.5) * 27;
        double cv = w - (Noise.at(n, salt + 1) - 0.5) * 3;
        if (Math.abs(cu) < 5.4 && Math.abs(cv) < 3) {
            boolean dot = Math.hypot(cu - 3.9, cv + 1.6) < 0.7;
            boolean text = Math.abs(cv) < 1.4 && Math.abs(cu + 0.6) < 3
                    && Noise.at((int) Math.floor(cu / 1.4) + (int) Math.floor(cv / 1.4)
                    * 31, salt + n) > 0.45;
            return dot ? tone(STEEL, 0.7) : tone(CARBON, text ? 0.86 : cv < -2 ? 0.6 : 0.3);
        }
        if (Math.abs(cu) < 5 && Math.abs(cv) < 4.6) {
            return frac(cu / 2.4 + 0.5) < 0.55 ? tone(STEEL, cv < 0 ? 0.86 : 0.62) : tone(BOARD, 0.06);
        }
        // Lights between the chips take turns.
        double lu = Math.abs(cu) - 13.5;
        double lv = w - (n % 2 == 0 ? 3.4 : -3.4);
        double led = Math.hypot(lu, lv);
        if (led < 1.9) {
            int color = Math.floorMod(n, 3) == 0 ? 0xFFFF4B3E : Math.floorMod(n, 3) == 1 ? 0xFF54FF9A : 0xFFFFC53B;
            double on = 0.3 + 0.7 * Math.pow(Math.max(0, wave(p + n * 0.37)), 0.5);
            int body = tone(CHINA, 0.6);
            return led < 1.35 ? shine(color, on, body) : body;
        }
        int track = (int) Math.floor(v / pitch);
        double jog = Noise.at(track * 5 + (int) Math.floor(u / 13), salt + 2) > 0.5 ? pitch / 2 : 0;
        double before = Noise.at(track * 5 + (int) Math.floor(u / 13) - 1, salt + 2) > 0.5 ? pitch / 2 : 0;
        double k = Math.clamp(frac(u / 13) * 13 / 1.7, 0, 1);
        double trace = frac(v / pitch) * pitch - (before + (jog - before) * k) - 0.6;
        near(u, v + 90, 9, salt + 3);
        if (d1 < 1.5) {
            return d1 < 0.65 ? tone(BOARD, 0.02) : tone(GOLD, 0.74 - nv * 0.12);
        }
        boolean cut = Noise.at(track * 11 + (int) Math.floor(u / 19), salt + 4) > 0.8;
        if (Math.abs(trace) < 0.62 && !cut) {
            return tone(GOLD, 0.64);
        }
        return tone(BOARD, Math.abs(trace) < 1.3 && !cut ? 0.24 : 0.44);
    }

    private int oilOnWater(double u, double v) {
        double flow = Noise.cloud(u / 26, v / 13, salt);
        double film = flow * 3.6 + 0.35 * Noise.cloud(u / 9, v / 9, salt + 9) + u * 0.004;
        double f = frac(film) * FILM.length;
        int c = FILM[(int) f];
        double thin = Noise.cloud(u / 17, v / 10, salt + 14);
        c = Colors.mix(c, 0xFF0E0C1A, thin < 0.42 ? 0.7 : thin < 0.48 ? 0.36 : 0.08);
        return shade(c, frac(f) < 0.22 ? 0.09 : 0);
    }

    private int evenglow(double u, double v) {
        int[] fade = {0xFFFFD84D, 0xFFFFA63D, 0xFFFF6A4D, 0xFFF0407C, 0xFFB92FA8, 0xFF6F2DB8, 0xFF3626A0, 0xFF1C5FC8};
        double along = chance < 0.5 ? t : 1 - t;
        double at = (along * 0.92 + 0.12 * (chance * 4 % 1) - 0.04 + v * 0.004) * (fade.length - 1);
        at = Math.clamp(Math.floor(at * 3.4) / 3.4, 0, fade.length - 1.001);
        int c = Colors.mix(fade[(int) at], fade[(int) at + 1], at - (int) at);
        // Fine brush marks along the blade.
        double brush = Noise.flat((u + du) / 8, v * 1.5, salt) - 0.5;
        return shade(c, brush > 0.24 ? 0.1 : brush < -0.26 ? -0.1 : 0);
    }

    // ---- Fabled

    private int wyrmhide(double u, double v) {
        // Pointed scales whose edges run along the pixel grid; each lies on top of the row below it.
        double row = 5.66;
        double wide = 8.48;
        int first = (int) Math.floor(u / row);
        for (int r = first + 3; r >= first; r--) {
            double offset = Math.floorMod(r, 2) * wide / 2;
            int column = (int) Math.floor((v + offset + wide / 2) / wide);
            double sv = v + offset - column * wide;
            double down = r * row - u;
            double inner = (11.3 - Math.abs(sv) - down) * 0.7071;
            if (down < 0 || inner < 0) {
                continue;
            }
            int key = r * 71 + column;
            boolean gold = Noise.at(key, salt + 1) > 0.86;
            int[] ramp = gold ? GOLD : SCALE;
            if (inner < 0.7) {
                return tone(ramp, 0.02);
            }
            double level = 0.3 + 0.022 * down + 0.14 * (Noise.at(key, salt) - 0.5) + (sv < 0 ? 0.13 : 0);
            if (inner < 1.45) {
                level += 0.3;
            } else if (Math.abs(sv) < 0.4) {
                level += 0.14;
            }
            return tone(ramp, level);
        }
        return tone(SCALE, 0.02);
    }

    private double neon(double u, double v, int with, double lane) {
        double step = 15;
        int n = (int) Math.floor(u / step);
        double a = (Math.floor(Noise.at(n * 3, with) * 3) - 1) * 3.3;
        double b = (Math.floor(Noise.at(n * 3 + 3, with) * 3) - 1) * 3.3;
        double along = frac(u / step) * step;
        double k = Math.abs(b - a);
        double turn = step - k;
        double course = along < turn ? a : a + Math.signum(b - a) * (along - turn);
        double lean = along < turn || k < 0.1 ? 1 : 0.707;
        return Math.abs(v - lane - course) * lean;
    }

    private int gridrunner(double u, double v) {
        int a = (int) Math.floor(u / 2.83);
        int b = (int) Math.floor(v / 2.83);
        boolean over = Math.floorMod(a + b, 4) < 2;
        double thread = over ? frac(v / 2.83) : frac(u / 2.83);
        int c = tone(CARBON, (over ? 0.62 : 0.26) + (thread < 0.35 ? 0.12 : thread > 0.8 ? -0.2 : 0));
        double lane = Math.floor((v + 8) / 16) * 16;
        double blue = neon(u, v, salt, lane);
        double red = neon(u + 7, v, salt + 40, lane);
        for (int k = 0; k < 2; k++) {
            double d = k == 0 ? red : blue;
            int color = k == 0 ? 0xFFFF2FA0 : 0xFF29F3FF;
            double run = Math.pow(0.5 + 0.5 * wave(u / 60 * (k == 0 ? -1 : 1) - p), 6);
            if (d < 0.55) {
                c = Colors.mix(color, 0xFFFFFFFF, 0.25 + 0.6 * run);
                glow = 0.8 + 0.2 * run;
                light = c;
            } else if (d < 1.7) {
                c = Colors.mix(c, color, d < 1.1 ? 0.42 + 0.25 * run : 0.2 + 0.2 * run);
                glow = Math.max(glow, 0.3);
                light = c;
            }
        }
        return c;
    }

    /** The picture that the bad signal breaks up: bold wedges and a frame counter. */
    private double card(double u, double v) {
        double f = frac((u + Math.abs(v - centre) * 1.1) / 17);
        double fine = frac((u - v) / 5.6);
        return f < 0.34 ? 1 : f < 0.42 ? 0 : f < 0.62 ? fine < 0.5 ? 0.75 : 0.12 : 0.1;
    }

    private int badSignal(double u, double v) {
        int step = (int) Math.floor(p * 30 + 1e-6);
        double calm = Noise.at(step / 5, salt + 1);
        double force = calm > 0.55 ? 1 : calm > 0.3 ? 0.35 : 0.12;
        int bar = (int) Math.floor((u + 5 * Noise.at(step, salt + 2)) / (3.5 + 3 * Noise.at(step / 2, salt + 3)));
        double jump = Noise.at(bar * 41 + step, salt + 4);
        double shift = jump > 1 - force * 0.55 ? (Noise.at(bar * 43 + step, salt + 5) - 0.5) * 17 : 0;
        double split = 1.4 + force * 2.4 * Noise.at(step, salt + 6);
        double w = v + shift;
        double red = card(u + split, w);
        double green = card(u, w);
        double blue = card(u - split, w);
        double scan = Math.floorMod((int) Math.floor(u / 1.42), 2) == 0 ? 1 : 0.72;
        if (jump > 1 - force * 0.16) {
            double snow = Noise.at(x * 97 + y * 13 + step * 7919, salt + 7);
            red = snow;
            green = snow;
            blue = snow;
        }
        int r = (int) (255 * Math.clamp((0.1 + red * 0.9) * scan, 0, 1));
        int g = (int) (255 * Math.clamp((0.09 + green * 0.9) * scan, 0, 1));
        int b = (int) (255 * Math.clamp((0.17 + blue * 0.83) * scan, 0, 1));
        int c = 0xFF000000 | r << 16 | g << 8 | b;
        glow = 0.55;
        light = c;
        return shade(c, -0.02);
    }

    private int runekeeper(double u, double v) {
        double lane = Math.floor((v + 7) / 14);
        double w = v - lane * 14;
        double step = 12.6;
        double at = (u - shape.from - 4) / step + 0.5 * (lane % 2);
        int n = (int) Math.floor(at);
        double fu = (frac(at) - 0.5) * step;
        double[][] rune = RUNES[(int) (Noise.at(n * 7 + (int) lane, salt) * RUNES.length)];
        double d = 9;
        for (double[] s : rune) {
            d = Math.min(d, line(fu, w, s[0] * 0.95, s[1] * 0.95, s[2] * 0.95, s[3] * 0.95));
        }
        double pulse = Math.pow(0.5 + 0.5 * wave(p - (u - shape.from) / 75 + chance), 2);
        double power = 0.35 + 0.65 * pulse;
        near(u * 0.8, v, 12, salt + 3);
        double crack = d2 - d1;
        double grain = Noise.cloud(u / 6, v / 5, salt + 5) - 0.5;
        int c = tone(SLATE, 0.44 + 0.5 * grain + (crack < 0.7 ? -0.3 : crack < 1.5 ? 0.1 : 0));
        if (d < 0.62) {
            return shine(Colors.mix(0xFF2FE0B0, 0xFFE8FFF4, pulse), power, 0xFF0C3B36);
        }
        if (d < 1.35) {
            c = Colors.mix(c, 0xFF07131A, 0.75);
            return shine(0xFF19A58A, 0.4 * power * power, c);
        }
        return d < 2.2 ? shine(0xFF19A58A, 0.22 * pulse, c) : c;
    }

    private double bolt(double u, double v, int with, double lane) {
        double step = 5.2;
        int n = (int) Math.floor(u / step);
        double a = (Noise.at(n, with) - 0.5) * 9;
        double b = (Noise.at(n + 1, with) - 0.5) * 9;
        double d = line(u, v - lane, n * step, a, (n + 1) * step, b);
        if (Noise.at(n, with + 1) > 0.62) {
            double side = a > 0 ? -1 : 1;
            d = Math.min(d, line(u, v - lane, n * step, a, (n - 0.9) * step, a + side * 4.5) + 0.25);
        }
        return d;
    }

    private static double flash(double since) {
        double s = frac(since);
        return s < 0.02 ? s / 0.02 : s < 0.07 ? 1 - (s - 0.02) * 13 : s < 0.09 ? 0.35 + (s - 0.07) * 30
                : Math.max(0, 1 - (s - 0.09) * 6);
    }

    private int stormcell(double u, double v) {
        double turnU = 0.5 * Math.cos(p * TAU);
        double turnV = 0.5 * Math.sin(p * TAU);
        double puff = Noise.cloud(u / 15 + turnU, v / 9 + turnV, salt);
        double under = Noise.cloud(u / 15 + turnU + 0.12, v / 9 + turnV - 0.22, salt);
        double lane = Math.floor((v + 9) / 18) * 18;
        double best = 0;
        int c = 0;
        double sky = 0;
        for (int k = 0; k < 2; k++) {
            double power = Math.max(0.3, flash(p - 0.06 - k * 0.47));
            double d = bolt(u, v, salt + 30 + k * 7, lane);
            sky = Math.max(sky, (power - 0.3) * Math.clamp(1 - d / 9, 0, 1));
            double s = d < 0.6 ? power : d < 1.4 ? power * 0.55 : 0;
            if (s > best) {
                best = s;
                c = d < 0.6 ? 0xFFF2FAFF : 0xFF69B2FF;
            }
        }
        int cloud = tone(CLOUD, 0.4 + 0.9 * (puff - 0.5) + 1.7 * (puff - under) + sky * 0.5);
        return best > 0 ? shine(c, best, cloud) : cloud;
    }

    // ---- Heirloom

    private int magmaVein(double u, double v) {
        double warp = 3.4 * (Noise.cloud(u / 7, v / 7, salt + 5) - 0.5);
        near(u * 0.78 + warp, v - warp, 9.4, salt);
        double seam = d2 - d1;
        double open = 1.3 + 1.1 * Noise.flat(u / 11, v / 11, salt + 8);
        double flow = 0.5 + 0.25 * wave(u / 31 - p) + 0.25 * wave(u / 13 + v / 17 + 2 * p + Noise.at(id + other, salt + 9));
        if (seam < open) {
            double heat = Math.clamp((1 - seam / open) * 0.7 + 0.5 * flow, 0, 1);
            int[] hot = {0xFF8E1409, 0xFFC92A0A, 0xFFF2570E, 0xFFFF8A1C, 0xFFFFBB3A, 0xFFFFE57A, 0xFFFFFBD6};
            light = Pix.tone(hot, heat);
            glow = 0.9;
            return light;
        }
        double near = seam - open;
        double grain = Noise.at(x * 61 + y, salt + 10) > 0.86 ? 0.12 : 0;
        int c = tone(ROCK, 0.42 + 0.2 * (Noise.at(id, salt + 11) - 0.5) + grain - nv * 0.03);
        return near < 0.9 ? shine(0xFF9A1E0C, 0.45 + 0.35 * flow, c)
                : near < 2 ? shine(0xFF6E150E, 0.25 * flow + 0.1, c) : c;
    }

    private int starAtlas(double u, double v) {
        double turnU = 0.55 * Math.cos(p * TAU);
        double turnV = 0.55 * Math.sin(p * TAU);
        double a = Noise.cloud(u / 19 + turnU, v / 12 + turnV, salt);
        double b = Noise.cloud(u / 15 - turnV + 40, v / 10 + turnU, salt + 9);
        int[] violet = {0xFF07061C, 0xFF100C33, 0xFF1F1452, 0xFF3A1E7C, 0xFF6630A8, 0xFFA04BD0, 0xFFE07BE8, 0xFFFFC0F0};
        int[] teal = {0xFF05091F, 0xFF081538, 0xFF0D2A58, 0xFF14497C, 0xFF1F75A2, 0xFF3FA8C4, 0xFF83DDE0, 0xFFD5FFF4};
        double level = Math.pow(Math.clamp((a - 0.24) * 1.75, 0, 1), 1.35);
        int c = Pix.tone(b > 0.52 ? teal : violet, level + lit * 0.5);
        glow = 0.35;
        light = c;
        // Lines between bright stars, like on a chart.
        near(u, v, 11.5, salt + 20);
        double r = d1;
        int star = id;
        double pu = u - nu;
        double pv = v - nv;
        double chart = 9;
        for (int k = -1; k <= 1; k += 2) {
            double qu = u + k * 11.5;
            double hu = nu;
            double hv = nv;
            near(qu, v, 11.5, salt + 20);
            double tu = qu - nu;
            double tv = v - nv;
            if (id != star) {
                chart = Math.min(chart, line(u, v, pu, pv, tu, tv));
            }
            nu = hu;
            nv = hv;
        }
        if (chart < 0.42 && r > 2.6 && Math.floorMod((int) Math.floor(u / 1.5), 2) == 0) {
            c = Colors.mix(c, 0xFFBFD4FF, 0.55);
        }
        double beat = 0.62 + 0.38 * wave(p * (1 + Math.floorMod(star, 3)) + Noise.at(star, salt + 23));
        double ray = Math.min(Math.abs(nu + nv), Math.abs(nu - nv));
        if (r < 0.95 || ray < 0.5 && r < 1.4 + 2.2 * beat * Noise.at(star, salt + 24)) {
            return shine(r < 0.95 ? 0xFFFFFFFF : 0xFFFFE9B0, 0.5 + 0.5 * beat, c);
        }
        near(u + 5, v + 5, 4.1, salt + 26);
        if (d1 < 0.55) {
            return shine(0xFFDCE6FF, 0.35 + 0.5 * Math.abs(wave(p * 2 + Noise.at(id, salt + 27))), c);
        }
        // One shooting star each time around.
        double fly = (p - 0.3) / 0.16;
        if (fly > 0 && fly < 1.4) {
            double head = shape.to - length * 1.15 * fly;
            double back = u - du - head;
            double off = Math.abs(v - dv - centre - (shape.right - shape.left) * 0.22 + back * 0.12);
            if (back > 0 && back < 15 && off < 0.9 * (1 - back / 15)) {
                return shine(0xFFFFF6D8, 1 - back / 18, c);
            }
        }
        return c;
    }
}
