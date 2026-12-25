package com.vinixy.vista.core;

/**
 * Whole-body looks as skins, drawn as a shell just outside the player's own skin. Each suit is a set of small maps that
 * say which material lies where on the body, and every material knows how to shade itself and how to move.
 */
public final class SuitArt {
    public static final int SIZE = 256;
    private static final int FRAMES = 16;
    /** Pixels of the art for one pixel of a normal skin, and pixels of the picture for one of the art. */
    private static final int FINE = 2;
    private static final int SCALE = SIZE / 64 / FINE;

    private static final int HEAD = 0;
    private static final int BODY = 1;
    private static final int ARM = 2;
    private static final int LEG = 3;
    private static final int FRONT = 0;
    private static final int BACK = 1;
    private static final int SIDE = 2;
    private static final int TOP = 3;
    private static final int BOTTOM = 4;

    /**
     * One pixel of the art: its material and those around it, where it is on its side of the body and where in space
     * (in skin pixels). across counts from the middle of the body outwards, or from front to back on the sides.
     */
    private record Spot(char c, char above, char below, char before, char after, int part, int face, int across, int down,
                        double x, double y, double z) {
        /** Repeatable randomness that runs on around the edges of the body, in lumps of some pixels. */
        double lump(double size, int salt) {
            return Noise.at((int) Math.floor((x + 40) * FINE / size) * 71 + (int) Math.floor((y + 40) * FINE / size) * 1031
                    + (int) Math.floor((z + 40) * FINE / size) * 7919, salt);
        }

        boolean near(char other) {
            return above == other || below == other || before == other || after == other;
        }
    }

    private interface Material {
        int at(Spot s, double turn);
    }

    private SuitArt() {
    }

    /** How many pictures there are to go through, for suits that move. They loop. */
    public static int frames(Visuals.Suit suit) {
        return suit == Visuals.Suit.NONE ? 1 : FRAMES;
    }

    public static int[] pixels(Visuals.Suit suit, Visuals v, int frame) {
        int[] out = new int[SIZE * SIZE];
        Dye dye = new Dye(v.ownColors, v.cosmeticColor);
        String[][] body;
        String[][] head;
        Material paint;
        switch (suit) {
            case STARLIGHT -> {
                body = STAR_BODY;
                head = STAR_HEAD;
                paint = starlight(dye);
            }
            case MAGMA -> {
                body = MAGMA_BODY;
                head = MAGMA_HEAD;
                paint = magma(dye);
            }
            case FROST -> {
                body = FROST_BODY;
                head = FROST_HEAD;
                paint = frost(dye);
            }
            case RUNES -> {
                body = RUNE_BODY;
                head = RUNE_HEAD;
                paint = runes(dye);
            }
            default -> {
                return out;
            }
        }
        double turn = Math.floorMod(frame, FRAMES) * Math.TAU / FRAMES;
        int[] order = {0};
        Mannequin.sides((part, u, v0, width, height, corner, across, down) -> {
            // The sides always come in the same order: front, right, left, back, top, bottom.
            int number = order[0]++ % 6;
            int face = new int[] {FRONT, SIDE, SIDE, BACK, TOP, BOTTOM}[number];
            int kind = part < 2 ? part : part < 4 ? ARM : LEG;
            boolean right = part == 2 || part == 4;
            String[][] maps = kind == HEAD ? head : body;
            int w = width * FINE;
            int h = height * FINE;
            for (int j = 0; j < h; j++) {
                for (int i = 0; i < w; i++) {
                    int k;
                    if (face == SIDE) {
                        k = number == 1 ? w - 1 - i : i;
                    } else if (kind == HEAD || kind == BODY) {
                        k = i < w / 2 ? w / 2 - 1 - i : i - w / 2;
                    } else {
                        k = right == (face != BACK) ? w - 1 - i : i;
                    }
                    int row = face == TOP ? h - 1 - j : j;
                    double a = (i + 0.5) / FINE;
                    double b = (j + 0.5) / FINE;
                    Spot s = new Spot(letter(maps, kind, face, k, row), letter(maps, kind, face, k, row - 1),
                            letter(maps, kind, face, k, row + 1), letter(maps, kind, face, k - 1, row),
                            letter(maps, kind, face, k + 1, row), kind, face, k, row,
                            corner[0] + across[0] * a + down[0] * b, corner[1] + across[1] * a + down[1] * b,
                            corner[2] + across[2] * a + down[2] * b);
                    int argb = paint.at(s, turn);
                    for (int p = 0; p < SCALE * SCALE; p++) {
                        out[((v0 * FINE + j) * SCALE + p / SCALE) * SIZE + (u * FINE + i) * SCALE + p % SCALE] = argb;
                    }
                }
            }
        });
        return out;
    }

    /**
     * The material at a place. Maps of the head: front, side, back, top. Maps of the rest: front, side and back of the
     * body, front and side of an arm, front and side of a leg.
     */
    private static char letter(String[][] maps, int part, int face, int across, int down) {
        int map;
        int row = down;
        int column = across;
        if (part == HEAD) {
            if (face == BOTTOM) {
                return '.';
            }
            map = face == FRONT ? 0 : face == SIDE ? 1 : face == BACK ? 2 : 3;
        } else {
            int first = part == BODY ? 0 : part == ARM ? 3 : 5;
            map = first + (face == SIDE ? 1 : face == BACK && part == BODY ? 2 : face == BACK && part == LEG ? 1 : 0);
            if (face == TOP) {
                // Shoulders go on over the top: from the side for arms, from front and back for the body.
                map = part == ARM ? 4 : down < 4 ? 0 : 2;
                column = part == ARM ? down : across;
                row = 0;
            } else if (face == BOTTOM) {
                row = 23;
            }
        }
        String[] m = maps[map];
        String line = m[Math.clamp(row, 0, m.length - 1)];
        return line.charAt(Math.clamp(column, 0, line.length() - 1));
    }

    /** Turns lines that hold a row of every map into the maps. */
    private static String[][] cut(String... lines) {
        String[][] out = new String[lines[0].split(" ").length][lines.length];
        for (int j = 0; j < lines.length; j++) {
            String[] parts = lines[j].split(" ");
            for (int i = 0; i < out.length; i++) {
                out[i][j] = parts[i];
            }
        }
        return out;
    }

    /** The player's colour, but darker, for materials that light things have to stand out from. */
    private static int[] dark(Dye dye, int natural, double amount, int tones) {
        return dye.own() ? Pix.ramp(natural, tones)
                : Pix.ramp(Colors.mix(dye.main(0, 9)[4], 0xFF0B0E2A, amount) & 0xFFFFFF, tones);
    }

    /** Light on upper edges and shadow on lower ones, against anything that is not the same material. */
    private static double bevel(Spot s) {
        return (s.above != s.c ? 0.2 : 0) - (s.below != s.c ? 0.2 : 0) + (s.before != s.c ? 0.05 : 0)
                - (s.after != s.c ? 0.07 : 0);
    }

    private static int fade(int argb, double alpha) {
        return (int) Math.round(255 * Math.clamp(alpha, 0, 1)) << 24 | argb & 0xFFFFFF;
    }

    // ------------------------------------------------------------------------------------------------ starlight

    /** s night sky, p plates, d dark cloth, g gold, w bright emblems, c lines and o stars of the constellations. */
    private static final String[][] STAR_BODY = cut(
            "...gssss ssssssss gsssssss pppppppp pppwwppp ssssssss ssssssss",
            "..gsssss ssssssss ssssssss pppppppp ppgwwgpp ssssssss ssssosss",
            ".gssssss ssssssss gwssssss pppppppp pwwwwwwp ssssssss sssscsss",
            "gsssssss ssssssss wwgsssss pppppppp ppgwwgpp ssssssss ssscssss",
            "gsssssss ssssssss wwwgssss pppppppp pppwwppp ssssssss ssosssss",
            "wsssssss ssssssss wwwgssos gggggggg gggggggg ssssssss sscsssss",
            "wgsssssg ssssssss wwgsscss dddddddd dddddddd ssssssss ssscssss",
            "wgsgsssg ssssssss gwsscsss ssssssss ssosssss ssssssss ssssosss",
            "wwgssssg ssssssss ssssocss ssssssss sscsssss sssggsss ssssscss",
            "wwwwgssg ssssssss gsssssco ssssssss ssscssss ssgwwgss sssssscs",
            "wwwwgsgg ssssssss wssssscs ssssssss sssscsss sgwwwwgs ssssssos",
            "wwgsssgs ssssssss wgssssos ssssssss sssssoss ssgwwgss ssssssss",
            "wgsgsggs ssssssss wssssocs ssssssss ssssscss sssggsss ssssssss",
            "wgssggss ssssssss gssscsss ssssssss ssssosss ssssssss ssssssss",
            "wssggsss ssssssss ssoccsss gggggggg gggggggg gggggggg gggggggg",
            "gsggssss ssssssss gsssssss dgdgdgdg gdgdgdgd dggggggd dddddddd",
            "gggsssss ssssssss ssssssss gggggggg gggggggg ddggggdd dddddddd",
            "ssssssss ssssssss ssssssss dddddddd dddddddd dddggddd dddddddd",
            "gggggggg gggggggg gggggggg dddddddd dddwwddd dddddddd dddddddd",
            "wgdddgdd ddgdddgd gdddgddd dddddddd ddwwwwdd dddddddd dddddddd",
            "gggggggg gggggggg gggggggg dddddddd dddwwddd dddddddd dddddddd",
            "gssdsssd ssdsssds ssdsssds dddddddd dddddddd ddddgggg dddddddd",
            "gssdsssd ssdsssds ssdsssds dddddddd dddddddd gggggggg gggddddd",
            "gggggggg gggggggg gggggggg dddddddd dddddddd gggggggg gggggggg");
    private static final String[][] STAR_HEAD = cut(
            "ggssssss gsssssssssssssss ssssssss gsssssss",
            "wgggssss gsssssssssssssss ssssssss gsssssss",
            "wwg.gggg ggssssssosssssss wsssssos wgssssss",
            "wg.....g .gsssssscsssssss wsssscss wwgsssss",
            "g....... .ggssssssocsssss wwsssoss wgssssss",
            "........ ..gsssssssscssss gsssscss gsssssss",
            "........ ..gssssssssossss sssssgss gsssssss",
            "........ ..ggssssssscssss ssssswgs gsssosss",
            "........ ...gssssssscssss ssssswgs gssssccs",
            "........ ...gssssssosssss ssssgwgs gsssssso",
            "........ ...gsssssscsssss ggggwwgs gsssssss",
            "........ ...ggssssscsssss wwwwwgss gsssssss",
            "........ ....gsssssosssss gwwwggss wgssssss",
            "........ ....gsssssssssss sggggsss wwgsssss",
            "........ ....gsssssssssss ssssssss wgssssss",
            "........ ....gggggggggggg gggggggg gsssssss");

    private static Material starlight(Dye dye) {
        int[] night = dark(dye, 0x3C2E9E, 0.38, 9);
        int[] glow = dye.own() ? Pix.ramp(0xD765C6, 7) : dye.main(0, 9);
        int[] gold = Pix.ramp(0xE3A83C, 7);
        int silver = 0xFFF4F0FF;
        return (s, turn) -> {
            double gas = 0.5 * Noise.cloud((s.x + s.z * 0.7) * 0.19 + 20, (s.y - s.z * 0.4) * 0.19 + 20, 201)
                    + 0.5 * Noise.cloud((s.x - s.z * 0.6) * 0.34 + 50, (s.y + s.z * 0.5) * 0.34 + 30, 208);
            // A river of light runs from the right shoulder to the left hip and on down the legs.
            double river = Math.exp(-Math.pow((s.x * 0.85 - (s.y - 9) * 0.62 + s.z * 0.5) / 3.4, 2));
            double check = (s.across + s.down) % 2 == 0 ? 0.025 : -0.025;
            return switch (s.c) {
                case '.' -> 0;
                case 's', 'd' -> {
                    int star = star(s, turn, night[8]);
                    if (star != 0) {
                        yield star;
                    }
                    double v = 0.08 + 0.5 * gas + 0.32 * river * gas * 2 + check;
                    if (s.c == 'd') {
                        // Gloves and boots: plain dark cloth with seams.
                        yield Pix.tone(night, 0.18 + 0.14 * gas + (s.down % 5 == 1 ? 0.12 : 0) + bevel(s) * 0.6);
                    }
                    double shade = (s.above == 'g' || s.above == 'p' ? -0.16 : 0);
                    double pink = river * (gas + 0.5 * (s.lump(3, 209) - 0.5));
                    yield pink > 0.32 + check ? Pix.tone(glow, 0.05 + 0.95 * pink + check + shade)
                            : Pix.tone(night, v + shade);
                }
                case 'p' -> Pix.tone(night, 0.62 + bevel(s) + 0.12 * (s.lump(2, 211) - 0.5) - 0.02 * s.down);
                case 'g' -> {
                    // A glint runs along the gold.
                    double run = Math.cos(turn - (s.x + s.y * 0.6 + s.z) * 0.32);
                    yield run > 0.965 ? 0xFFFFF6D0 : Pix.tone(gold, 0.52 + bevel(s) + 0.12 * (s.lump(1, 212) - 0.5));
                }
                case 'w' -> {
                    double pulse = 0.5 + 0.5 * Math.sin(turn + s.lump(3, 213) * 2);
                    boolean rim = s.near('g') || s.near('s') || s.near('p') || s.near('d');
                    yield rim ? Colors.mix(0xFFFFE08A, 0xFFFFF3C4, pulse) : Colors.mix(0xFFFFF0C0, Colors.WHITE, pulse);
                }
                case 'c' -> Colors.mix(night[6], silver, 0.35 + 0.3 * Math.cos(turn - s.down * 0.5));
                default -> Math.cos(turn - s.down * 0.8) > -0.2 ? Colors.WHITE : Colors.mix(silver, night[7], 0.4);
            };
        };
    }

    /** Scattered stars. Each one swells from a dot to a small cross and back at its own moment. */
    private static int star(Spot s, double turn, int dim) {
        int cell = 5;
        int id = Math.floorDiv(s.across, cell) * 31 + Math.floorDiv(s.down, cell) * 7 + s.part * 1009 + s.face * 211
                + (s.x > 0 ? 97 : 0);
        if (Noise.at(id, 221) < 0.38) {
            return 0;
        }
        int dx = Math.floorMod(s.across, cell) - 1 - (int) (Noise.at(id, 222) * 3);
        int dy = Math.floorMod(s.down, cell) - 1 - (int) (Noise.at(id, 223) * 3);
        double shine = Math.cos(turn + Math.TAU * Noise.at(id, 224));
        if (dx == 0 && dy == 0) {
            return shine > 0.1 ? Colors.WHITE : shine > -0.6 ? 0xFFC9C2F2 : dim;
        }
        return Math.abs(dx) + Math.abs(dy) == 1 && shine > 0.72 && Noise.at(id, 225) > 0.4 ? 0xFFB9B2EE : 0;
    }

    // ------------------------------------------------------------------------------------------------ magma

    /** # rock plates, r rough rock below them, L lava, h its hottest places, c fine cracks, m dark iron. */
    private static final String[][] MAGMA_BODY = cut(
            "..LL#### ######## ##LL#### ######## ######## ######## ########",
            ".LL##### ######## m##LL### ######## ###cc### ######## ########",
            "LL###### ######## hm##LL## ######## ##cLLc## ######## ##c#####",
            "L####c## ######## hm###LL# #c###### #cLhhLc# ###c#### ###cc###",
            "mm####c# ######## mm####LL ##c##### ##cLLc## ####c### ####c###",
            "hhm##### ######## Lm#####L ######## ###cc### ######## ########",
            "hhhm#### ######## hm#c#### #L##L##L L##L##L# ######## ########",
            "hhhmLLLL LLLLLLLL mm##LLLL LLLLLLLL LLLLLLLL L##LL##L L##LL##L",
            "hhhm#### ######## LmLLL### rrrrrrrr rrrrrrrr LLLLLLLL LLLLLLLL",
            "hhm###c# ######## hm###### rrcrrrrr rrrcrrrr #mmmmmm# r######r",
            "mm#####c ######## mm####c# rrrccrrr rrcrrcrr #mhhhhm# r######r",
            "LL###### ######## Lm###cc# rrrrrcrr rcrrrrcr #mhhhhm# r######r",
            "LLLL#### ##LLLL## hmLLL### LLLLLLLL LLLLLLLL ##mmmm## LLLLLLLL",
            "###LLLLL LLL##LLL mm##LLLL mmmmmmmm mmmmmmmm L##mm##L ########",
            "L####L## ######## Lm###### ######## ######## ##LmmL## ########",
            "L####L## ######## hm##c### ###LL### ###LL### ###LL### ##c#####",
            "LLLLLL## ######## mm###c## ##LhhL## ##LhhL## ###LL### ###c####",
            "L####L## ######## Lm###### ###LL### ###LL### ###LL### ###cc###",
            "mmmmmmmm mmmmmmmm mmmmmmmm ######## ######## mmmLLmmm mmmmmmmm",
            "hhm#m#m# #m#m#m#m #m#m#m#m mmmmmmmm mmmmmmmm ######## ########",
            "mmmmmmmm mmmmmmmm mmmmmmmm #L#L#L#L L#L#L#L# ######## ########",
            "LL#L##L# #L##L##L L#L##L## ######## ######## ##L##L## #L##L###",
            "#L#L##L# #L##L##L L#L##L## ######## ######## #LL##LL# LL##LL#L",
            "#LcL#cLc cL##Lc#L LcL##L#c LLLLLLLL LLLLLLLL LLLLLLLL LLLLLLLL");
    private static final String[][] MAGMA_HEAD = cut(
            "Lm###### #######c######## Lm###### Lm######",
            "hm##L### ########c####### hm###### hm##c###",
            "hm##LL## #########L###### hm##L### hm###c##",
            "mm#.#L## #L#######LL##### mm##LL## mm####LL",
            "#...##L# LL####c###LL##c# ##c##LL# Lm#####L",
            ".....### ##L###cc##.L##cc ###c##LL hm######",
            "......## ##LL###c###L#### LLLL###L hm##c###",
            ".......# .##LL#####LL#### ##LLLLLL hm###L##",
            "........ .###L###LLL##### ##L##### mm###LL#",
            "........ ..##LLLLL####### #LL##c## Lm####LL",
            "........ ..###L#####c#### #L####c# hm#####L",
            "........ ...##LL####cc### LL###### hm##c###",
            "........ ...###L########L L###LL## hm###cc#",
            "........ ....#.L#.##LL.LL ##LLL#L# mm######",
            "........ .......#..#.L..L #.L#..#. Lm######",
            "........ ................ ........ hm######");

    private static Material magma(Dye dye) {
        int[] rock = Pix.ramp(0x4B3A44, 9);
        int[] iron = Pix.ramp(0x6A5F6E, 7);
        int[] lava = dye.own() ? new int[] {0xFF5C100E, 0xFF9C1E10, 0xFFD63C10, 0xFFF76A14, 0xFFFF9A24, 0xFFFFC84C,
                0xFFFFEFA6}
                : dye.main(0, 7);
        return (s, turn) -> {
            // Lava comes from the chest and runs down and out; the brightness follows it.
            double far = Math.abs(s.x) * 0.55 + Math.abs(s.y - 3.5) * 0.5 + (s.part == ARM ? 1 : 0);
            double beat = Math.cos(turn - far * 0.55);
            double flow = 0.56 + 0.2 * beat + 0.3 * (s.lump(2, 231) - 0.5) * Math.cos(turn + s.lump(3, 232) * Math.TAU);
            return switch (s.c) {
                case '.' -> 0;
                case 'L' -> Pix.tone(lava, flow + (s.near('h') ? 0.14 : 0) - (s.above == '#' || s.above == 'm' ? 0.16 : 0));
                case 'h' -> Pix.tone(lava, 0.8 + 0.16 * Math.cos(turn) + 0.2 * (s.lump(1, 233) - 0.5)
                        - (s.near('m') ? 0.12 : 0));
                case 'c' -> Pix.tone(lava, 0.3 + 0.24 * beat);
                case 'm' -> Pix.tone(iron, 0.44 + bevel(s) + 0.1 * (s.lump(1, 234) - 0.5));
                default -> {
                    boolean low = s.c == 'r';
                    double tone = low ? 0.16 + 0.16 * (s.lump(2, 235) - 0.5)
                            : 0.4 + bevel(s) * 1.1 + 0.2 * (s.lump(2, 235) - 0.5)
                            + 0.1 * (s.lump(1, 236) - 0.5) - (s.above == 'c' ? 0.12 : 0);
                    int stone = Pix.tone(rock, tone);
                    // Rock next to lava catches its light.
                    double warm = s.near('L') || s.near('h') ? 0.2 + 0.1 * beat : s.near('c') ? 0.09 : 0;
                    yield Colors.mix(stone, lava[3], warm);
                }
            };
        };
    }

    // ------------------------------------------------------------------------------------------------ frost

    /** i clear ice, e its bright edges, x the snowflake, b deep ice, f white fur, s silver, I icicles. */
    private static final String[][] FROST_BODY = cut(
            "ffffffff ffffffff ffffffff ffffffff ffffffff eiiiiiie iiiiiiii",
            "ffffffff ffffffff ffffffff ffffffff ffffffff ebbiibbe ibbiibbi",
            "ffffffee iiiiiiii fffffeee eeeeeeee eeeeeeee eibbbbie ibbbbbbi",
            "fffeeiii iiiiiiii ffeeiiii iiiieiii iiieeiii eiibbiie iibbbbii",
            "xeebbbbb iiiiiiie xbbbbbbe iiieiiii iieiieii eiiiiiie iiibbiii",
            "xbxbbbxb iiiiiiei xbxbbeeb iieiiiii ieiiiiei eeiiiiee eiiiiiie",
            "xxbbbbxx iiiiieii xxbbebbb eeeeeeee eeeeeeee .eeiiee. eeiiiiee",
            "xbbbxxxb iiiieiii xbbbxbbb IIIIIIII IIIIIIII ..eeee.. .eeiiee.",
            "xbbxxbbx iiieiiii xbbxxbbb .I.II.I. I.II.I.I ...ee... ..eeee..",
            "xbxxbbbb iieiiiii xbxxbbbe .I..I.I. I..I.I.. ...ee... ...ee...",
            "xxbbbbbb ieiiiiii xxbbbbeb ....I... I....I.. ..exxe.. ........",
            "xbxxbbbb eiiiiiii xbxxbebb ........ ........ .exxxxe. ........",
            "xbbxxbbx iiiiiiii xbbxebbb ........ ........ .exbbxe. ........",
            "xbbbxxxb iiiiiiii xbbbxbbb ffffffff ffffffff ..exxe.. ........",
            "xxbbbbxx eeeeeeee xxbeebbb ffffffff ffffffff ...ee... ........",
            "xbxbbbxb iiiiiiii xbxbbeeb eeeeeeee eeeeeeee ffffffff ffffffff",
            "xeebbbbe iiiiiiii xebbbbee iiiiiiii iiiiieii ffffffff ffffffff",
            "eiieeeei eeeeeeee eiieeeei iiiieiii iiiieiii eeeeeeee eeeeeeee",
            "ssssssss ssssssss ssssssss iiieiiii iixeiiii iiiieiii iiieiiii",
            "xxsbbsbb sbbsbbsb sbbsbbsb iieiiiii xxxxxiii iiieiiii iieiiiii",
            "ssssssss ssssssss ssssssss eeeeeeee iixiiiei iieiiiii iieiiiei",
            "IIIIIIII IIIIIIII IIIIIIII iieiieii eeeeeeee iiiiiiii iiiieeii",
            "I.II.II. I.II.I.I I.I.II.I iieiieii iiiiiiii eeeeeeee eeeeeeee",
            "I..I..I. I..I...I ..I.I..I eeeeeeee eeeeeeee ffffffff ffffffff");
    private static final String[][] FROST_HEAD = cut(
            "xeiieiie iiieiiiiieiiiiii iiieiiii xeiiiiii",
            "xxeieiei iiiieiiieiiiiiie iieiiiie xxeiiiie",
            "xsssssss sssssssseiiiiiei ieiiiiei xeiiiiei",
            "xx..I.II III.IIIIsssssiii siiiieii xeiiieii",
            "x.....I. .I...I.I.II.Isss ssssssss xxeeeiii",
            "x....... .I.....I.I...III xIIIxIII xeiiieii",
            "........ ........I....I.I xI.IxI.I xeiiiiei",
            "........ .............I.. .I..x..I xxeiiiie",
            "........ ................ ....x... xeiiiiii",
            "........ ................ ........ xeiiiiie",
            "........ ................ ........ xxeiieei",
            "........ ................ ........ xeiieiii",
            "........ ................ ........ xeieiiii",
            "........ ................ ........ xxeiiiii",
            "........ ................ ........ xeiiiiii",
            "........ ................ ........ xeiiiiii");

    private static Material frost(Dye dye) {
        int[] ice = clear(dye.main(0x2A9CF0, 9));
        int[] deep = dark(dye, 0x2C5FB8, 0.45, 7);
        int[] fur = Pix.ramp(0xDDE7F5, 7);
        int[] silver = Pix.ramp(0x9FB2CC, 7);
        int bright = Colors.mix(ice[8], Colors.WHITE, 0.6);
        return (s, turn) -> {
            // A slanted band of light wanders over the ice once in every loop.
            double band = Math.cos(turn - (s.x * 0.5 + s.y * 0.42 - s.z * 0.5) * 0.42);
            double glint = band > 0.985 ? 1 : band > 0.94 ? 0.5 : 0;
            double sparkle = s.lump(1, 241) > 0.955 && Math.cos(turn + Math.TAU * s.lump(1, 242)) > 0.75 ? 1 : 0;
            return switch (s.c) {
                case '.' -> 0;
                case 'i' -> {
                    double facet = facet(s);
                    double tone = 0.34 + 0.4 * facet + 0.35 * glint;
                    int color = sparkle > 0 ? Colors.WHITE : Pix.tone(ice, tone);
                    yield fade(color, 0.7 + 0.14 * facet + 0.25 * glint + 0.3 * sparkle);
                }
                case 'e' -> fade(Colors.mix(Pix.tone(ice, 0.84), Colors.WHITE, 0.1 + 0.8 * glint), 0.94);
                case 'x' -> Colors.mix(bright, Colors.WHITE,
                        0.5 + 0.5 * Math.cos(turn - 0.45 * Math.hypot(s.across, s.down - 10)));
                case 'b' -> fade(Pix.tone(deep, 0.42 + 0.3 * (s.lump(2, 243) - 0.5) + bevel(s) * 0.6 + 0.3 * glint), 0.92);
                case 's' -> Pix.tone(silver, 0.55 + bevel(s) + 0.3 * glint + 0.1 * (s.lump(1, 244) - 0.5));
                case 'I' -> fade(sparkle > 0 ? Colors.WHITE
                        : Pix.tone(ice, s.below == '.' ? 0.95 : 0.62 + (s.above != 'I' ? 0.2 : 0)
                        + 0.14 * (s.lump(1, 245) - 0.5) + 0.3 * glint), s.below == '.' ? 0.75 : 0.9);
                default -> {
                    // Fur: light tufts over blue shadows.
                    double tuft = ((s.across + s.down * 2 + s.face) % 3 == 0 ? -0.18 : 0.04) + 0.26 * (s.lump(2, 246) - 0.5);
                    yield Pix.tone(fur, Math.max(0.36, 0.66 + tuft + bevel(s) * 0.8));
                }
            };
        };
    }

    /** Light tones that go to white instead of leaning towards yellow, so that ice stays cold. */
    private static int[] clear(int[] ramp) {
        int middle = ramp.length / 2;
        for (int i = middle + 1; i < ramp.length; i++) {
            ramp[i] = Colors.mix(ramp[middle], 0xFFE6F8FF, (i - middle) / (ramp.length - middle - 0.7));
        }
        return ramp;
    }

    /** Flat pieces of ice with straight edges: every pixel belongs to the nearest of some scattered points. */
    private static double facet(Spot s) {
        double u = (s.x + s.z * 0.9 + 40) / 2.7;
        double v = (s.y + s.x * 0.22 - s.z * 0.3 + 40) / 3.4;
        double best = 9;
        double value = 0;
        for (int i = 0; i < 9; i++) {
            int cx = (int) Math.floor(u) + i % 3 - 1;
            int cy = (int) Math.floor(v) + i / 3 - 1;
            int id = cx * 613 + cy;
            double d = Math.abs(u - cx - Noise.at(id, 247)) + Math.abs(v - cy - Noise.at(id, 248));
            if (d < best) {
                best = d;
                value = Noise.at(id, 249);
            }
        }
        return value;
    }

    // ------------------------------------------------------------------------------------------------ runes

    /** R signs that light up in turn, l lines joining them, k dark leather, u thin dark cloth, g brass. */
    private static final String[][] RUNE_BODY = cut(
            "..kkkk.. kkkkkkkk Rkkkkk.. kkkkkkkk gkkkkkkg kkkkkkkk kkkkkkkk",
            "..kggk.. ........ Rkkggk.. kkkkkkkk kkkRRkkk kkkkkkkk kRRRRRRk",
            "RRRkkkk. ........ kRkkkkk. klllllkk kkRkkRkk kkkkkkkk kkkRRkkk",
            "uuuRRkk. ........ RRkkkkkk kkkkklkk kRkRRkRk gggggggg gggggggg",
            "uRuuuRk. ........ RkkkRRRk ggggglgg kkRkkRkk uuuuuuuu uukkkkuu",
            "uRRuuuRk kkkkkkkk kkkRkkkR kkkkklkk kkkRRkkk uuuuuuuu uukRkkuu",
            "RuRuuuRl llllllll RkRkRRkR gkkkklkg gkkkkkkg uuuuuuuu uukRRkuu",
            "RuuRuuuR kkkkkkkk RRlkkRkR gggggggg gggggggg uulluuuu uukRkRuu",
            "RuuRuuuR ........ kRlkRRkR uuuulluu uukkkkuu uuuluuuu uukRkkuu",
            "RuRuuuRl ........ RkRkkkkR uuuuuluu uuRkkRuu uuulluuu uukkkkuu",
            "uRRuuuRk ........ RkkRkkRk uuuuuluu uukRRkuu gggggggg uuRkRkuu",
            "uRuuuRk. ........ kkkkRRkk uuuuuluu uuRkkRuu gkRRRRkg uuRRRkuu",
            "uuuRRkk. ........ RRkkkk.. uuuuuluu uukkkkuu gRkkkkRg uuRkkkuu",
            "RRRkkk.. ........ kRkk.... uuuuuluu uukRRRuu gkRkkRkg uuRkkkuu",
            "kkkk.... ........ RRk..... uuuulluu uukRkkuu gkkRRkkg uukkkkuu",
            "kRk..... ........ Rkk..... gggggggg gggggggg gggggggg gggggggg",
            "Rkk..... ........ kRk..... kkkkkkkk kkRRRRkk kkkllkkk kkRRRkkk",
            "kkg..... ........ Rkg..... kkkkkkkk kRkkkkRk kkkllkkk kRkkRkkk",
            "gggggggg gggggggg gggggggg kkkkkkkk kRkRRkRk kkkllkkk kRkRRkkk",
            "gRkRkRkk RkkRRkRk RkRRkkRk kklkklkk kRkkkkRk kkkllkkk kkRkkkkk",
            "gggggggg gggggggg gggggggg gglgglgg kkRRRRkk kkkllkkk kkkRRkkk",
            "kRkk.... ........ kRkk.... kklkklkk kkkkkkkk ggggllgg gggggggg",
            "RkRk.... ........ RkRk.... kkkkkkkk kkkkkkkk kkkkkkkk kkkkkkkk",
            "gggg.... ........ gggg.... kkkkkkkk gggggggg gggggggg gggggggg");
    private static final String[][] RUNE_HEAD = cut(
            "kk...... ........kkkk.... kk...... Rk......",
            "Rk...... ........kRRk.... Rk...... kR......",
            "RRkkkkkk kkkkkkkkkRkkkkkk RRkkkkkk RRkkkkkk",
            "kRkRRkRk RkRRkRkkRRkRRkkR kRkRkRRk Rkkkkkk.",
            "ggkkkkkk kkkkkkkkkkkkkkkk Rkkkkkkk kRk.....",
            "g....... ........gkkg.... Rk..kg.. RRk.....",
            "........ ........gRRg.... kk...... Rkk.....",
            "........ ........kRkk.... Rk...... kkkkkkkk",
            "........ ........kRRk.... RR...... RkRRkRRk",
            "........ ........kkRk.... kR...... kkkkkkkk",
            "........ ........gRRg.... kk...... kRk.....",
            "........ .........gg..... gg...... RRk.....",
            "........ ................ ........ Rkk.....",
            "........ ................ ........ kRkkkkk.",
            "........ ................ ........ RRkkkkkk",
            "........ ................ ........ kk......");

    private static Material runes(Dye dye) {
        int light = dye.light(0xFF35F0B4);
        int[] leather = Pix.ramp(0x2B3346, 8);
        int[] brass = Pix.ramp(0xC9973F, 7);
        return (s, turn) -> {
            double lit = lit(s, turn);
            boolean beside = s.near('R') || s.near('l');
            return switch (s.c) {
                case 'R' -> lit > 0.8 ? Colors.mix(light, Colors.WHITE, 0.75) : lit > 0.45
                        ? Colors.mix(light, Colors.WHITE, 0.25)
                        : Colors.mix(leather[2], light, 0.32 + lit * 0.9);
                case 'l' -> Colors.mix(leather[1], lit > 0.7 ? Colors.mix(light, Colors.WHITE, 0.5)
                        : light, 0.3 + 0.7 * lit);
                case 'k' -> Colors.mix(Pix.tone(leather, 0.42 + bevel(s) * 0.9 + 0.12 * (s.lump(2, 252) - 0.5)
                        + ((s.across + s.down) % 4 == 0 ? 0.05 : 0)), light, beside ? 0.34 * lit : 0);
                case 'u' -> fade(Colors.mix(leather[1], light, beside ? 0.5 * lit : 0.04), beside ? 0.72 + 0.2 * lit : 0.62);
                case '.' -> beside && lit > 0.3 ? fade(light, 0.3 * lit) : 0;
                default -> Pix.tone(brass, 0.52 + bevel(s) + 0.12 * (s.lump(1, 253) - 0.5) + 0.2 * (beside ? lit : 0));
            };
        };
    }

    /** The light starts in the circle on the chest and wanders out through the arms, the legs and the head, sign by sign. */
    private static double lit(Spot s, double turn) {
        double way = switch (s.part) {
            case BODY -> s.face == FRONT ? s.down < 14 ? 0.03 + 0.12 * (Math.hypot(s.across, s.down - 7.5) > 5 ? 1 : 0)
                    : 0.2 + (s.down - 14) * 0.02
                    : 0.12 + (s.down / 6) * 0.07;
            case ARM -> 0.2 + (s.down / 6) * 0.11;
            case LEG -> 0.42 + (s.down / 7) * 0.1;
            default -> 0.25 + (s.face == FRONT || s.face == SIDE ? s.across / 5 * 0.06 : 0.2);
        };
        double wave = Math.max(0, Math.cos(turn - way * Math.TAU));
        return 0.3 + 0.7 * wave * Math.sqrt(wave);
    }
}
