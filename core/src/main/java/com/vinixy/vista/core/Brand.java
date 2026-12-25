package com.vinixy.vista.core;

/** The client's own names. Each has a mascot and colours for the menu, the logo and the HUD. */
public enum Brand {
    HALATION("Halation", "Deep, soft and glowing", 0xA06BFF, 0xF0B6FF, 0xF5EEFF, 0x180B33, 0x43188F, 0x0D0520,
            "kplqewnhs", new int[] {0x120726, 0x5526B8, 0x8A55F2, 0xF5A8E6, 0xE3D0FF, 0xFFFFFF, 0xFF9AD5, 0xE6CCFF, 0x34127A},
            "......hhhh", "....hhwwww", "...hh.....", "....hhhhhh", "..........", "..l.......", "..ll......", "..lql.....",
            "..lqqlllll", "..pppppppp", ".ppppppppp", ".pppweeppp", ".pppekeppp", ".pppekeppn", ".pppeeepsp", ".pppppppps",
            "..pppppppp", "...sssssss"),
    EMBERFOX("Emberfox", "Warm, bold and a bit cheeky", 0xFF8A3D, 0xFFD08A, 0xFFF1DC, 0x241618, 0x4A1F1A, 0x1A1012,
            "kodcwn", new int[] {0x2A1410, 0xFF8A3D, 0xFFB37A, 0xFFF1DC, 0xFFFFFF, 0x2A1410},
            "kk......", "kok.....", "kook....", "kodok...", "koddokkk", "kooooooo", "kooooooo", "kookwooo", "kcokkooo",
            "kccooooo", "kcccoooo", ".kccccoo", "..kccccc", "...kcccc", "....kccn", ".....kkk"),
    MOONMOTH("Moonmoth", "Dreamy, calm and glowing", 0xA6ECBD, 0xC9B6FF, 0xF3F5FF, 0x141B33, 0x273264, 0x0C1122,
            "kabglp", new int[] {0x182038, 0xC9B6FF, 0xF3EFFF, 0xA6ECBD, 0xE0FBE6, 0xA58BFF},
            "........a.", ".......a..", ".kkkk...ab", "kggggkk.kb", "kgllgggkkb", "kglpplggkb", "kglpplgggb", ".kgllggggb",
            "..kggggggb", "...kkggggb", "..kgggggkb", "..kglpggkb", "..kgggggk.", "...kgggk..", "...kggk...", "..kggk....",
            "..kgk.....", ".kgk......", ".kk......."),
    GLOWTIDE("Glowtide", "Fresh, electric and deep", 0x37DBE4, 0xFF8570, 0xEAFCFF, 0x0A222E, 0x0A4A5C, 0x041620,
            "kcldomw", new int[] {0x062430, 0x37DBE4, 0xC4FBFF, 0x1F9FB8, 0xFF8570, 0x062430, 0xFFFFFF},
            ".....kkk", "...kkccc", "..kcclll", ".kccllcc", ".kclcccc", "kccccccc", "kcckwccc", "kcckkccc", "kccccccm",
            "kcdcdcdc", ".kkkkkkk", "..o.c..o", "..o..c.o", ".o...c.o", ".o..c..o", "..o..c.."),
    DUSKWING("Duskwing", "Stylish, dark and sunset-lit", 0xFF6F9C, 0xFFC46B, 0xFFEEF3, 0x231228, 0x5A1F4A, 0x160B1A,
            "krgw", new int[] {0x1C0D1E, 0xFF5F8F, 0xFFC46B, 0xFFFFFF},
            "........k.", "........kk", "..kk....kr", ".krrkk..kr", "krrrrrkkrr", "krgrrrrrwr", "krggrrrrrr", "krggggrrrr",
            "krgkggggrr", "kgk.kggkrr", "kk...kk.kr", ".........k");

    /** Width and height of a mascot's picture in pixels. */
    public static final int MASCOT = 20;

    public final String title;
    public final String line;
    /** For what is chosen or active. */
    public final int accent;
    /** For a second highlight next to the accent. */
    public final int second;
    public final int text;
    /** Windows and buttons. */
    public final int surface;
    /** The glow behind the logo, and the dark it fades into. */
    public final int glow;
    public final int ground;
    private final String keys;
    private final int[] colors;
    private final String[] rows;

    Brand(String title, String line, int accent, int second, int text, int surface, int glow, int ground,
          String keys, int[] colors, String... rows) {
        this.title = title;
        this.line = line;
        this.accent = 0xFF000000 | accent;
        this.second = 0xFF000000 | second;
        this.text = 0xFF000000 | text;
        this.surface = 0xFF000000 | surface;
        this.glow = 0xFF000000 | glow;
        this.ground = 0xFF000000 | ground;
        this.keys = keys;
        this.colors = colors;
        this.rows = rows;
    }

    /** The mascot as a square picture. The rows hold its left half; the right half mirrors it. */
    public int[] mascot() {
        int[] out = new int[MASCOT * MASCOT];
        int half = rows[0].length();
        int top = (MASCOT - rows.length) / 2;
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < half; x++) {
                int key = keys.indexOf(rows[y].charAt(x));
                if (key >= 0) {
                    int row = (top + y) * MASCOT;
                    out[row + MASCOT / 2 - half + x] = 0xFF000000 | colors[key];
                    out[row + MASCOT / 2 + half - 1 - x] = 0xFF000000 | colors[key];
                }
            }
        }
        return out;
    }

    /** Switches the client to this name. A world theme keeps its own colours in the HUD. */
    public void apply(VistaSettings s) {
        s.brand = this;
        if (s.visuals.theme == WorldTheme.VANILLA) {
            color(s);
        }
    }

    /** Colours for everything that belongs to the client when no world theme is on. */
    void color(VistaSettings s) {
        s.theme.accent = accent;
        s.theme.text = text;
        s.theme.panel = 0xB4000000 | surface & 0xFFFFFF;
        s.outline.color = 0xD8000000 | accent & 0xFFFFFF;
        s.visuals.effectColor = accent;
        s.visuals.cosmeticColor = accent;
    }
}
