package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;

/** The small pictures of the survival display as pixel art: hearts, food, armour, bubbles and the sword. */
final class SkinIcons {
    private static final String[] HEART_EDGE = {
        ".aaa.aaa.",
        "abbbabbba",
        "abcccccba",
        "abcccccba",
        "abcccccba",
        ".abcccba.",
        "..abcba..",
        "...aba...",
        "....a....",
    };
    private static final String[] HEART = {
        ".........",
        ".efe.dec.",
        ".egfedcc.",
        ".effeddb.",
        ".deeddcb.",
        "..dddcb..",
        "...dcb...",
        "....b....",
        ".........",
    };
    /** Marks of the kinds of hearts, drawn over them so that they can be told apart without their colour. */
    private static final String[] HARDCORE = {"", "", "..aa.aa..", "..ba.ab..", "", "...aba...", "...a.a..."};
    private static final String[] BUBBLES = {"", "", ".....b...", "..b...a..", "..a.b....", "....a...."};
    private static final String[] CRACK = {"", "....a....", "...a.....", "....aa...", "...a.....", "....a....", "...a....."};
    private static final String[] FROST = {"", "......b..", "..b..b...", "...bb..b.", "..b.bb...", "..b.b....", "....b...."};
    private static final String[] SADDLE = {"", "", "", "..aaaaa..", "..abbba..", "...aba..."};

    private static final String[] FOOD_EDGE = {
        "..aaaa...",
        ".abbbba..",
        "abccccba.",
        "abccccba.",
        "abccccba.",
        ".abccba.a",
        "..abbaaba",
        "...aaabba",
        ".....aaa.",
    };
    private static final String[] FOOD = {
        ".........",
        "..eed....",
        ".efeedc..",
        ".eeeddc..",
        ".deddcb..",
        "..ddcb...",
        "...cbij..",
        ".....jii.",
        "......j..",
    };
    private static final String[] ARMOR_EDGE = {
        ".aaa.aaa.",
        "abbbabbba",
        "abcbbbcba",
        "aabcccbaa",
        ".abcccba.",
        ".abcccba.",
        ".abcccba.",
        ".abbbbba.",
        "..aaaaa..",
    };
    private static final String[] ARMOR = {
        ".........",
        ".efe.edc.",
        ".efeeedc.",
        "..feedd..",
        "..feedc..",
        "..eeddc..",
        "..eeddc..",
        "..ddccb..",
        ".........",
    };
    private static final String[] BUBBLE = {
        "..bbbbb..",
        ".bdeeddb.",
        "bdg...dcb",
        "beg....cb",
        "be.....cb",
        "bd.....cb",
        "bdd..gccb",
        ".bcccccb.",
        "..bbbbb..",
    };
    private static final String[] BURST = {
        "..e...e..",
        "...d.....",
        "e......de",
        ".d.......",
        ".........",
        ".......d.",
        "ed......e",
        ".....d...",
        "..e...e..",
    };
    private static final String[] BUBBLE_GONE = {
        "",
        "",
        "...bbb...",
        "..bc..b..",
        "..b...b..",
        "..b...b..",
        "...bbb...",
    };
    private static final String[] SWORD = {
        "",
        "..............aaa",
        ".............afea",
        "............afeda",
        "...........afeda.",
        "..........afeda..",
        ".........afeda...",
        "........afeda....",
        "..aa...afeda.....",
        ".ahia.afeda......",
        ".aiihafeda.......",
        "..aiihgda........",
        "...ahiia.........",
        "...ajihia........",
        "..ajkaahia.......",
        ".ajka..aaa.......",
        ".aka.............",
        "..a..............",
    };
    static final String[] BOOK = {
        ".aaaaaaaaaa.",
        "aeffffffffda",
        "aefeeeeeeeda",
        "aefehhhheeda",
        "aefeeeeeeeda",
        "aefehhheeeda",
        "aefeeeeeeeda",
        "aefeeeeeeeda",
        "aeddddddddca",
        "aciiiiiiiica",
        "acbbbbbbbbba",
        ".aaaaaaaaaa.",
    };
    private static final String[] LOCK = {
        "..aaaa..",
        ".a....a.",
        ".a....a.",
        "aaaaaaaa",
        "abbccbba",
        "abbccbba",
        "abbbbbba",
        "aaaaaaaa",
    };
    private static final String[] CROSS = {
        "a.....a",
        "aa...aa",
        ".aa.aa.",
        "..aaa..",
        ".aa.aa.",
        "aa...aa",
        "a.....a",
    };
    static final String[] CHECK = {
        ".......a",
        "......aa",
        "a....aa.",
        "aa..aa..",
        ".aaaa...",
        "..aa....",
    };

    private SkinIcons() {
    }

    /** One of the game's heart pictures by the end of its name, for example "poisoned_hardcore_half_blinking". */
    static void heart(SkinInk ink, SkinColors c, String name) {
        boolean blinking = name.endsWith("_blinking");
        boolean vehicle = name.startsWith("vehicle");
        if (name.contains("container")) {
            edge(ink, c, HEART_EDGE, blinking ? 0xFFFFFFFF : c.sink(0.72), c.sink(0.34));
            return;
        }
        int base = vehicle ? 0xE07A3C : name.startsWith("absorbing") ? 0xF2B92E : name.startsWith("poisoned") ? 0x8FA32B
                : name.startsWith("withered") ? 0x4A414C : name.startsWith("frozen") ? 0x6FD2F5
                : c.lean(0xE5304A, 18) & 0xFFFFFF;
        int[] tones = SkinColors.ramp(base, 7);
        if (blinking) {
            for (int i = 0; i < tones.length; i++) {
                tones[i] = Colors.mix(tones[i], Colors.WHITE, 0.5);
            }
        }
        if (name.contains("half")) {
            // The left half; the rest of the heart stays empty.
            ink.clip(0, 0, 5, 9);
        }
        ink.stamp(0, 0, tones, HEART);
        int dark = tones[0];
        int light = tones[6];
        if (vehicle) {
            ink.stamp(0, 0, new int[] {tones[1], 0xFFF4E3C8}, SADDLE);
        } else if (name.startsWith("poisoned")) {
            ink.stamp(0, 0, new int[] {dark, light}, BUBBLES);
        } else if (name.startsWith("withered")) {
            ink.stamp(0, 0, new int[] {blinking ? 0xFFB0606A : 0xFF8E2F3C}, CRACK);
        } else if (name.startsWith("frozen")) {
            ink.stamp(0, 0, new int[] {dark, 0xFFFFFFFF}, FROST);
        }
        if (name.contains("hardcore")) {
            ink.stamp(0, 0, new int[] {Colors.mix(dark, 0xFF000000, 0.35), Colors.mix(light, dark, 0.2)}, HARDCORE);
        }
    }

    static void food(SkinInk ink, SkinColors c, String name) {
        boolean hunger = name.endsWith("_hunger");
        if (name.startsWith("empty")) {
            edge(ink, c, FOOD_EDGE, hunger ? 0xFF2C4A16 : c.sink(0.72), hunger ? 0xFF1A2A12 : c.sink(0.34));
            return;
        }
        int[] tones = java.util.Arrays.copyOf(SkinColors.ramp(hunger ? 0x86963A : c.lean(0xD9803A, 14) & 0xFFFFFF, 7), 10);
        tones[8] = hunger ? 0xFFD8DE9A : 0xFFFFF3DC;
        tones[9] = hunger ? 0xFFA6AE5E : 0xFFD9BE9C;
        if (name.startsWith("half")) {
            ink.clip(4, 0, 5, 9);
        }
        ink.stamp(0, 0, tones, FOOD);
    }

    static void armor(SkinInk ink, SkinColors c, String name) {
        edge(ink, c, ARMOR_EDGE, c.sink(0.72), c.sink(0.34));
        if (name.equals("empty")) {
            return;
        }
        if (name.equals("half")) {
            ink.clip(0, 0, 5, 9);
        }
        ink.stamp(0, 0, SkinColors.ramp(Colors.mix(0xB4BECB, c.accent() & 0xFFFFFF, 0.3) & 0xFFFFFF, 7), ARMOR);
    }

    static void air(SkinInk ink, SkinColors c, String name) {
        int[] tones = SkinColors.ramp(c.lean(0x3E9BF0, 14) & 0xFFFFFF, 7);
        if (name.equals("air")) {
            ink.box(1, 1, 7, 7, 3.5, tones[3] & 0xFFFFFF | 0x60000000);
            ink.stamp(0, 0, tones, BUBBLE);
        } else if (name.equals("air_bursting")) {
            ink.stamp(0, 0, tones, BURST);
        } else {
            ink.stamp(0, 0, new int[] {0, c.sink(0.7), c.raise(0.3)}, BUBBLE_GONE);
        }
    }

    /** The outline of an icon and the hollow inside it. */
    private static void edge(SkinInk ink, SkinColors c, String[] shape, int line, int inside) {
        ink.stamp(0, 0, new int[] {line, inside, Colors.mix(inside, c.surface(), 0.5)}, shape);
    }

    static void sword(SkinInk ink, SkinColors c, boolean lit) {
        int[] tones = lit ? java.util.Arrays.copyOf(SkinColors.ramp(c.accent() & 0xFFFFFF, 7), 11) : new int[11];
        java.util.Arrays.fill(tones, lit ? 7 : 1, 11, c.sink(0.35));
        tones[0] = c.sink(0.75);
        if (lit) {
            tones[7] = 0xFFFFF0C8;
            tones[8] = 0xFFD9A441;
            tones[9] = 0xFF8A5A34;
            tones[10] = 0xFF5C3A26;
        }
        ink.stamp(1, 0, tones, SWORD);
    }

    static void lock(SkinInk ink, SkinColors c, boolean open, int argb) {
        String[] rows = LOCK.clone();
        if (open) {
            rows[1] = ".a......";
            rows[2] = ".a......";
        }
        ink.stamp(6, 6, new int[] {argb, c.sink(0.3), argb}, rows);
    }

    static void cross(SkinInk ink, int x, int y, int argb) {
        ink.stamp(x, y, new int[] {argb}, CROSS);
    }

    static void book(SkinInk ink, SkinColors c, int x, int y) {
        int[] tones = java.util.Arrays.copyOf(SkinColors.ramp(c.accent() & 0xFFFFFF, 7), 9);
        tones[0] = c.sink(0.7);
        tones[7] = c.onAccent();
        tones[8] = 0xFFF4EBD8;
        ink.stamp(x, y, tones, BOOK);
    }
}
