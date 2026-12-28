package com.vinixy.vista.core;

/**
 * Whole-body looks as skins, drawn as a shell just outside the player's own skin. Each suit is a set of small maps that
 * say which material lies where on the body. The maps are rounded off, so that their steps turn into smooth outlines, and
 * every material knows how it looks close up and which light it gives off while time passes.
 */
public final class SuitArt {
    /** Size of the picture that never changes, and of the pictures of the light that moves over it. */
    public static final int SIZE = 1024;
    public static final int LIGHT_SIZE = 512;
    private static final int FRAMES = 16;
    /** Letters of the maps for one pixel of a normal skin. */
    private static final int FINE = 2;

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
     * One point of the picture. across and down count letters: from the middle of the body outwards, or from front to back
     * on the sides. x, y and z are where it is in space, in skin pixels.
     */
    private static final class Spot {
        private final String[][] maps;
        private final double[] much = new double[128];
        private final char[] found = new char[16];
        private int count;
        int part;
        int face;
        double across;
        double down;
        double x;
        double y;
        double z;
        /** The material here, the one next to it, and how far away their border is: 0 there and 1 well inside. */
        char c;
        char other;
        double edge;
        /** Light on edges that look up and shadow on those that look down, from about -1 to 1. */
        double lit;

        Spot(String[][] maps) {
            this.maps = maps;
        }

        /** How much of a material lies around this point, 0 to 1. */
        double near(char letter) {
            return much[letter];
        }

        private void gather(double u, double v) {
            for (int i = 0; i < count; i++) {
                much[found[i]] = 0;
            }
            count = 0;
            double sum = 0;
            int u0 = (int) Math.floor(u - 1);
            int v0 = (int) Math.floor(v - 1);
            for (int j = v0; j <= v0 + 2; j++) {
                double dv = v - j - 0.5;
                double wv = Math.max(0, 1 - dv * dv / 2.4);
                for (int i = u0; i <= u0 + 2; i++) {
                    double du = u - i - 0.5;
                    double w = Math.max(0, 1 - du * du / 2.4) * wv;
                    w *= w;
                    w *= w;
                    // The front and the back are the same on both sides of their middle.
                    int k = i < 0 && part <= BODY && face != SIDE ? -1 - i : i;
                    char letter = letter(maps, part, face, k, j);
                    if (much[letter] == 0) {
                        found[count++] = letter;
                    }
                    much[letter] += w;
                    sum += w;
                }
            }
            for (int i = 0; i < count; i++) {
                much[found[i]] /= sum;
            }
        }

        /** Thin lines get a little more room, or their corners would break apart. */
        private static double weight(char letter) {
            return letter == 'c' || letter == 'R' || letter == 'l' || letter == 'x' ? 1.3 : 1;
        }

        private double margin(char own) {
            double most = 0;
            char next = own;
            for (int i = 0; i < count; i++) {
                double w = found[i] == own ? 0 : much[found[i]] * weight(found[i]);
                if (w > most) {
                    most = w;
                    next = found[i];
                }
            }
            other = next;
            return much[own] * weight(own) - most;
        }

        void look() {
            gather(across, down);
            double most = -1;
            for (int i = 0; i < count; i++) {
                double w = much[found[i]] * weight(found[i]);
                if (w > most) {
                    most = w;
                    c = found[i];
                }
            }
            edge = Math.clamp(margin(c), 0, 1);
            lit = 0;
            if (edge < 0.98) {
                char next = other;
                double step = 0.12;
                gather(across + step, down);
                double gu = (margin(c) - edge) / step;
                gather(across, down + step);
                double gv = (margin(c) - edge) / step;
                gather(across, down);
                double side = face == SIDE ? -1 : x > 0 ? -1 : 1;
                double l = Math.max(0.6, Math.hypot(gu, gv));
                lit = (gv * 0.85 + gu * side * 0.5) / l * (1 - smooth(0.25, 0.85, edge));
                other = next;
            }
        }

        /** Clouds that run on around the edges of the body, from 0 to 1. */
        double cloud(double size, int salt) {
            return Noise.cloud((x + z * 0.72) / size + 40, (y - z * 0.41) / size + 40, salt);
        }

        double grain(double size, int salt) {
            return Noise.flat((x + z * 0.72) / size + 90, (y - z * 0.41) / size + 90, salt);
        }

        /** Broken pieces: how close the next crack is (0 on it), and a number for the piece. */
        double[] pieces(double wide, double high, int salt) {
            double a = (x + z * 0.9 + 40) / wide;
            double b = (y + x * 0.22 - z * 0.3 + 40) / high;
            double first = 9;
            double second = 9;
            double id = 0;
            int ca = (int) Math.floor(a);
            int cb = (int) Math.floor(b);
            for (int i = 0; i < 9; i++) {
                int px = ca + i % 3 - 1;
                int py = cb + i / 3 - 1;
                int n = px * 613 + py * 7;
                double d = Math.hypot(a - px - Noise.at(n, salt), b - py - Noise.at(n, salt + 1));
                if (d < first) {
                    second = first;
                    first = d;
                    id = Noise.at(n, salt + 2);
                } else if (d < second) {
                    second = d;
                }
            }
            return new double[] {second - first, id};
        }
    }

    /** What a suit is made of. */
    private interface Look {
        /** The colour in the light of the world. */
        int body(Spot s);

        /** Light of its own on top. turn goes round once in every loop. */
        int light(Spot s, double turn);

        /** How ragged the outlines are, in letters. */
        default double rough() {
            return 0;
        }
    }

    private SuitArt() {
    }

    /** How many pictures of its light there are to go through. They loop. */
    public static int frames(Visuals.Suit suit) {
        return suit == Visuals.Suit.NONE ? 1 : FRAMES;
    }

    private static Look look(Visuals.Suit suit, Visuals v) {
        Dye dye = new Dye(v.ownColors, v.cosmeticColor);
        return switch (suit) {
            case NONE -> null;
            case STARLIGHT -> new Starlight(dye);
            case MAGMA -> new Magma(dye);
            case FROST -> new Frost(dye);
            case RUNES -> new Runes(dye);
            case KINTSUGI -> new Kintsugi(dye);
        };
    }

    private static String[][] maps(Visuals.Suit suit, boolean head) {
        return switch (suit) {
            case MAGMA -> head ? MAGMA_HEAD : MAGMA_BODY;
            case FROST -> head ? FROST_HEAD : FROST_BODY;
            case RUNES -> head ? RUNE_HEAD : RUNE_BODY;
            case KINTSUGI -> head ? KINTSUGI_HEAD : KINTSUGI_BODY;
            default -> head ? STAR_HEAD : STAR_BODY;
        };
    }

    /** The suit without its own light. */
    public static int[] body(Visuals.Suit suit, Visuals v) {
        Look look = look(suit, v);
        return paint(suit, look, SIZE, look == null ? null : look::body);
    }

    /** The light it gives off, to be shown at full brightness over the body. */
    public static int[] light(Visuals.Suit suit, Visuals v, int frame) {
        Look look = look(suit, v);
        double turn = Math.floorMod(frame, FRAMES) * Math.TAU / FRAMES;
        return paint(suit, look, LIGHT_SIZE, look == null ? null : s -> look.light(s, turn));
    }

    /** Both together, as big as the body. */
    public static int[] pixels(Visuals.Suit suit, Visuals v, int frame) {
        int[] out = body(suit, v);
        int[] light = light(suit, v, frame);
        for (int i = 0; i < out.length; i++) {
            int over = light[i / SIZE / 2 * LIGHT_SIZE + i % SIZE / 2];
            int a = over >>> 24;
            if (a > 0) {
                int alpha = Math.max(out[i] >>> 24, a);
                out[i] = alpha << 24 | (out[i] >>> 24 == 0 ? over : Colors.mix(out[i], over, a / 255.0)) & 0xFFFFFF;
            }
        }
        return out;
    }

    private static int[] paint(Visuals.Suit suit, Look look, int size, java.util.function.ToIntFunction<Spot> color) {
        int[] out = new int[size * size];
        if (look == null) {
            return out;
        }
        Spot onBody = new Spot(maps(suit, false));
        Spot onHead = new Spot(maps(suit, true));
        int scale = size / 64;
        int[] order = {0};
        Mannequin.sides((part, u, v0, width, height, corner, across, down) -> {
            // The sides always come in the same order: front, right, left, back, top, bottom.
            int number = order[0]++ % 6;
            int face = new int[] {FRONT, SIDE, SIDE, BACK, TOP, BOTTOM}[number];
            int kind = part < 2 ? part : part < 4 ? ARM : LEG;
            boolean right = part == 2 || part == 4;
            Spot s = kind == HEAD ? onHead : onBody;
            s.part = kind;
            s.face = face;
            for (int j = 0; j < height * scale; j++) {
                for (int i = 0; i < width * scale; i++) {
                    double a = (i + 0.5) / scale;
                    double b = (j + 0.5) / scale;
                    double k;
                    if (face == SIDE) {
                        k = number == 1 ? width - a : a;
                    } else if (kind == HEAD || kind == BODY) {
                        k = Math.abs(a - width / 2.0);
                    } else {
                        k = right == (face != BACK) ? width - a : a;
                    }
                    s.x = corner[0] + across[0] * a + down[0] * b;
                    s.y = corner[1] + across[1] * a + down[1] * b;
                    s.z = corner[2] + across[2] * a + down[2] * b;
                    s.across = k * FINE;
                    s.down = (face == TOP ? height - b : b) * FINE;
                    double rough = look.rough();
                    if (rough > 0 && face != TOP && face != BOTTOM) {
                        s.across += rough * (s.cloud(1.1, 191) - 0.5);
                        s.down += rough * (s.cloud(1.1, 192) - 0.5);
                    }
                    s.look();
                    out[(v0 * scale + j) * size + u * scale + i] = color.applyAsInt(s);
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

    private static double smooth(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Between the tones of a ramp, from 0 to 1. */
    private static int tone(int[] ramp, double t) {
        double at = Math.clamp(t, 0, 1) * (ramp.length - 1);
        int i = Math.min(ramp.length - 2, (int) at);
        return Colors.mix(ramp[i], ramp[i + 1], at - i);
    }

    private static int fade(int argb, double alpha) {
        return (int) Math.round(255 * Math.clamp(alpha, 0, 1)) << 24 | argb & 0xFFFFFF;
    }

    /** Metal with rounded edges, small scratches and an engraved line along its border. */
    private static int metal(Spot s, int[] ramp, double tone, int salt) {
        double scratch = Noise.flat((s.x + s.z) * 9, (s.y + s.x * 0.3) * 1.1, salt);
        double sheen = 0.16 * Math.sin((s.y + s.x * 0.4 - s.z * 0.3) * 1.3 + 2 * s.cloud(5, salt));
        return tone(ramp, tone + 0.4 * s.lit + sheen + 0.14 * (scratch - 0.5) + 0.12 * (s.cloud(1.6, salt + 1) - 0.5)
                - 0.3 * (1 - smooth(0, 0.14, s.edge)));
    }

    /** A thin line that runs along the border of a piece at some distance. */
    private static double groove(Spot s, double at) {
        return 1 - smooth(0.03, 0.09, Math.abs(s.edge - at));
    }

    /** Light that wanders over the body once in every loop: 1 in the middle of its band. */
    private static double glint(Spot s, double turn, double sharp) {
        double band = Math.cos(turn - (s.x * 0.5 + s.y * 0.42 - s.z * 0.5) * 0.42);
        return smooth(1 - sharp, 1, band);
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

    private static final class Starlight implements Look {
        private final int[] night;
        private final int[] glow;
        private final int[] gold = Pix.ramp(0xE3A83C, 9);
        private final int silver = 0xFFF4F0FF;

        Starlight(Dye dye) {
            night = dark(dye, 0x3C2E9E, 0.38, 9);
            glow = dye.own() ? Pix.ramp(0xD765C6, 9) : dye.main(0, 9);
        }

        /** A river of light runs from the right shoulder to the left hip and on down the legs. */
        private static double river(Spot s) {
            return Math.exp(-Math.pow((s.x * 0.85 - (s.y - 9) * 0.62 + s.z * 0.5 + 3 * (s.cloud(4, 203) - 0.5)) / 3.2, 2));
        }

        private int sky(Spot s) {
            double bend = 3.2 * (s.cloud(5, 204) - 0.5);
            double gas = Noise.cloud((s.x + s.z * 0.7 + bend) * 0.22 + 20, (s.y - s.z * 0.4 + bend) * 0.22 + 20, 201);
            double fine = Noise.cloud((s.x - s.z * 0.6 + bend) * 0.75 + 50, (s.y + s.z * 0.5) * 0.75 + 30, 208);
            double river = river(s);
            double veil = smooth(0.3, 0.85, 0.6 * gas + 0.4 * fine);
            int color = tone(night, 0.06 + 0.42 * veil + 0.18 * river * fine);
            double pink = river * smooth(0.25, 0.75, 0.55 * gas + 0.45 * fine);
            color = Colors.mix(color, tone(glow, 0.25 + 0.75 * pink), 0.85 * pink);
            // Dark lanes of dust cut through the bright parts.
            color = Colors.mix(color, night[0], 0.55 * river * smooth(0.62, 0.8, s.cloud(1.5, 205)));
            double dust = s.grain(0.16, 206);
            return Colors.mix(color, silver, 0.7 * smooth(0.93 - 0.08 * river, 1, dust));
        }

        @Override
        public int body(Spot s) {
            double under = 1 - 0.5 * (1 - smooth(0, 0.35, s.edge)) * (s.other == 's' || s.other == 'c' || s.other == 'o' ? 0 : 1);
            return switch (s.c) {
                case '.' -> 0;
                case 'd' -> {
                    double weave = 0.5 + 0.25 * Math.sin((s.x + s.z + s.y) * 14) + 0.25 * Math.sin((s.x + s.z - s.y) * 14);
                    double seam = 1 - smooth(0.05, 0.14, Math.abs((s.down + 40) % 5 - 1.5));
                    yield Colors.mix(tone(night, (0.12 + 0.1 * s.cloud(3, 207) + 0.07 * weave + 0.12 * s.lit) * under), night[6],
                            0.35 * seam * (Math.sin((s.x + s.z) * 11) > -0.2 ? 1 : 0));
                }
                case 'p' -> {
                    int plate = metal(s, night, 0.62, 211);
                    yield Colors.mix(Colors.mix(plate, night[1], 0.65 * groove(s, 0.62)), silver, 0.25 * Math.max(0, s.lit));
                }
                case 'g' -> metal(s, gold, 0.52, 212);
                case 'w' -> Colors.mix(tone(gold, 0.9 + 0.2 * s.lit), 0xFFFFF6DC, smooth(0.15, 0.55, s.edge));
                default -> Colors.mix(sky(s), night[0], 1 - under);
            };
        }

        @Override
        public int light(Spot s, double turn) {
            return switch (s.c) {
                case '.', 'd' -> 0;
                case 'p', 'g' -> fade(0xFFFFF2D0, 0.75 * glint(s, turn, 0.03) * (s.c == 'g' ? 1 : 0.4));
                case 'w' -> fade(Colors.mix(0xFFFFE9A8, Colors.WHITE, smooth(0.2, 0.7, s.edge)),
                        (0.62 + 0.3 * Math.sin(turn + s.y * 0.5)) * smooth(0, 0.3, s.edge));
                default -> {
                    double much = 0.32 * river(s) * smooth(0.4, 0.8, s.cloud(2.6, 214)) * (0.75 + 0.25 * Math.sin(turn + s.x));
                    int color = Colors.mix(glow[6], silver, 0.3);
                    double line = s.near('c') + s.near('o');
                    if (line > 0.2) {
                        double wave = 0.5 + 0.5 * Math.cos(turn - s.down * 0.5);
                        much = Math.max(much, Math.max((0.35 + 0.5 * wave) * smooth(0.36, 0.62, line), 0.2 * smooth(0.2, 0.5, line)));
                        much = Math.max(much, smooth(0.32, 0.5, s.near('o')) * (0.65 + 0.35 * wave));
                        color = Colors.mix(color, Colors.WHITE, smooth(0.4, 0.7, line));
                    }
                    double star = Math.max(stars(s, turn, 5.2, 221), 0.7 * stars(s, turn, 3.1, 226));
                    yield fade(Colors.mix(color, Colors.WHITE, Math.min(1, star * 2)), Math.max(much, star));
                }
            };
        }

        /** Scattered stars. Each one swells from a dot to a small cross and back at its own moment. */
        private static double stars(Spot s, double turn, double cell, int salt) {
            int a = (int) Math.floor(s.across / cell);
            int b = (int) Math.floor(s.down / cell);
            int id = a * 31 + b * 7 + s.part * 1009 + s.face * 211 + (s.x > 0 ? 97 : 0);
            if (Noise.at(id, salt) < 0.35) {
                return 0;
            }
            double dx = s.across - (a + 0.25 + 0.5 * Noise.at(id, salt + 1)) * cell;
            double dy = s.down - (b + 0.25 + 0.5 * Noise.at(id, salt + 2)) * cell;
            double shine = 0.55 + 0.45 * Math.cos(turn + Math.TAU * Noise.at(id, salt + 3));
            double size = cell * (0.045 + 0.05 * Noise.at(id, salt + 4));
            double core = Math.exp(-(dx * dx + dy * dy) / (size * size));
            double flare = Math.exp(-Math.abs(dx) / (size * 2.4)) * Math.exp(-Math.abs(dy) / (size * 0.35))
                    + Math.exp(-Math.abs(dy) / (size * 2.4)) * Math.exp(-Math.abs(dx) / (size * 0.35));
            return Math.min(1, core * (0.35 + 0.65 * shine) + 0.8 * flare * shine * shine);
        }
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

    private static final class Magma implements Look {
        private final int[] rock = Pix.ramp(0x4B3A44, 9);
        private final int[] iron = Pix.ramp(0x6A5F6E, 9);
        private final int[] lava;

        Magma(Dye dye) {
            lava = dye.own() ? new int[] {0xFF3A0A0C, 0xFF7C1410, 0xFFB82A10, 0xFFE84E10, 0xFFFF7A18, 0xFFFFA630, 0xFFFFD25C,
                0xFFFFF2B4} : dye.main(0, 8);
        }

        @Override
        public double rough() {
            return 0.95;
        }

        /** Lava comes from the chest and runs down and out; the brightness follows it. */
        private static double beat(Spot s, double turn) {
            return Math.cos(turn - (Math.abs(s.x) * 0.55 + Math.abs(s.y - 3.5) * 0.5 + (s.part == ARM ? 1 : 0)) * 0.55);
        }

        /** Fine cracks inside the rock, 1 on them. */
        private static double cracks(Spot s) {
            double thin = 1 - smooth(0.02, 0.09, s.pieces(1.9, 2.2, 237)[0]);
            return thin * smooth(0.5, 0.64, s.cloud(3.2, 238));
        }

        @Override
        public int body(Spot s) {
            return switch (s.c) {
                case '.' -> 0;
                case 'L', 'h' -> tone(lava, 0.3 + 0.35 * s.cloud(1.5, 231) + (s.c == 'h' ? 0.2 : 0));
                case 'm' -> metal(s, iron, 0.42, 234);
                default -> {
                    boolean low = s.c == 'r';
                    double[] chunk = s.pieces(1.9, 2.2, 237);
                    double pits = s.cloud(0.55, 236);
                    double tone = (low ? 0.2 : 0.4) + 0.42 * s.lit * (low ? 0.4 : 1) + 0.16 * (chunk[1] - 0.5) + 0.34 * (pits - 0.5)
                            - 0.16 * (1 - smooth(0.02, 0.12, chunk[0])) - 0.12 * smooth(0.66, 0.8, s.cloud(0.9, 239));
                    double hot = Math.max(s.near('L') + s.near('h'), 0.5 * s.near('c'));
                    int stone = tone(rock, tone);
                    // The very edge is burnt, and the light of the lava lies on the stone beside it.
                    stone = Colors.mix(stone, rock[0], 0.6 * hot * (1 - smooth(0, 0.22, s.edge)));
                    yield Colors.mix(stone, lava[3], Math.min(0.4, 0.55 * hot));
                }
            };
        }

        @Override
        public int light(Spot s, double turn) {
            double beat = beat(s, turn);
            if (s.c == '.' || s.c == 'm') {
                return 0;
            }
            if (s.c == 'L' || s.c == 'h') {
                // Two slow streams through each other, with dark crust floating on them.
                double a = Noise.cloud((s.x + s.z * 0.72) * 0.75 + 40 + 0.5 * Math.cos(turn), (s.y - s.z * 0.41) * 0.75 + 40
                        + 0.5 * Math.sin(turn), 232);
                double b = Noise.cloud((s.x + s.z * 0.72) * 1.7 + 80 - 0.6 * Math.sin(turn), (s.y - s.z * 0.41) * 1.7 + 70
                        + 0.6 * Math.cos(turn), 233);
                double heat = 0.24 + 0.3 * a + 0.3 * b + 0.13 * beat + 0.24 * smooth(0, 0.8, s.edge) + (s.c == 'h' ? 0.2 : 0)
                        - 0.28 * (1 - smooth(0, 0.2, s.edge));
                double crust = smooth(0.64, 0.74, 0.6 * b + 0.4 * (1 - a)) * (s.c == 'h' ? 0.4 : 0.85);
                return fade(tone(lava, heat - 0.45 * crust), 0.95 - 0.45 * crust);
            }
            double line = s.near('c');
            double thin = Math.max(smooth(0.3, 0.6, line), 0.8 * cracks(s));
            double halo = Math.min(0.34, 0.4 * (s.near('L') + s.near('h')) + 0.25 * line);
            double much = Math.max(thin * (0.65 + 0.3 * beat), halo * (0.7 + 0.3 * beat));
            return fade(tone(lava, thin > 0.1 ? 0.5 + 0.35 * thin + 0.1 * beat : 0.42), much);
        }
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

    private static final class Frost implements Look {
        private final int[] ice;
        private final int[] deep;
        private final int[] fur = Pix.ramp(0xDDE7F5, 9);
        private final int[] silver = Pix.ramp(0x9FB2CC, 9);
        private final int bright;

        Frost(Dye dye) {
            ice = clear(dye.main(0x2A9CF0, 9));
            deep = dark(dye, 0x2C5FB8, 0.45, 9);
            bright = Colors.mix(ice[8], Colors.WHITE, 0.6);
        }

        @Override
        public double rough() {
            return 0.3;
        }

        @Override
        public int body(Spot s) {
            return switch (s.c) {
                case '.' -> 0;
                case 'f' -> {
                    // Hairs hang down in tufts, light at their tips and blue between them.
                    double lock = Noise.cloud((s.x + s.z * 0.9) * 1.25 + 60, s.y * 0.5 + 20 + 0.6 * s.cloud(2, 246), 247);
                    double hair = Noise.flat((s.x + s.z * 0.9) * 8 + 1.6 * Math.sin(s.y * 1.6 + lock * 5), s.y * 0.95, 248);
                    double tip = Noise.flat((s.x + s.z * 0.9) * 2.6, s.y * 1.5 + 3 * lock, 249);
                    yield tone(fur, 0.34 + 0.32 * lock + 0.24 * hair + 0.2 * smooth(0.5, 0.9, tip) + 0.2 * s.lit
                            - 0.24 * (1 - smooth(0, 0.3, s.edge)));
                }
                case 's' -> metal(s, silver, 0.56, 244);
                case 'b' -> {
                    double veil = s.cloud(1.3, 243);
                    double air = smooth(0.9, 0.97, s.grain(0.42, 245));
                    int color = tone(deep, 0.2 + 0.5 * veil + 0.2 * s.lit);
                    double crack = 1 - smooth(0.015, 0.06, s.pieces(2.6, 3.1, 250)[0]);
                    yield fade(Colors.mix(color, bright, Math.max(0.35 * crack * smooth(0.4, 0.6, veil), 0.5 * air)), 0.94);
                }
                case 'x' -> Colors.mix(tone(ice, 0.8 + 0.25 * s.lit), Colors.WHITE, 0.4 + 0.6 * smooth(0.1, 0.6, s.edge));
                case 'e' -> fade(Colors.mix(tone(ice, 0.72 + 0.35 * s.lit + 0.2 * (s.cloud(0.8, 251) - 0.5)), Colors.WHITE,
                        0.5 * smooth(0.3, 0.8, s.edge)), 0.95);
                case 'I' -> {
                    double wide = smooth(0, 0.7, s.edge);
                    double rings = 0.5 + 0.5 * Math.sin(s.y * 6 + 3 * s.cloud(1, 252));
                    yield fade(tone(ice, 0.56 + 0.36 * wide + 0.1 * rings + 0.25 * s.lit), 0.78 + 0.16 * wide);
                }
                default -> {
                    double[] big = s.pieces(2.7, 3.4, 253);
                    double[] small = s.pieces(1.2, 1.5, 256);
                    double veil = s.cloud(0.9, 259);
                    double tone = 0.26 + 0.4 * big[1] + 0.12 * small[1] + 0.22 * (veil - 0.5) + 0.3 * s.lit;
                    int color = tone(ice, tone);
                    double line = 1 - smooth(0.02, 0.07, big[0]);
                    double thin = (1 - smooth(0.015, 0.05, small[0])) * smooth(0.5, 0.65, s.cloud(2, 260));
                    color = Colors.mix(color, Colors.WHITE, Math.max(0.65 * line, 0.35 * thin));
                    // Light catches one side of every facet.
                    color = Colors.mix(color, bright, 0.3 * (1 - smooth(0.05, 0.3, big[0])));
                    yield fade(color, 0.74 + 0.14 * big[1] + 0.12 * line);
                }
            };
        }

        @Override
        public int light(Spot s, double turn) {
            if (s.c == '.' || s.c == 'f') {
                return 0;
            }
            double glint = glint(s, turn, s.c == 's' ? 0.03 : 0.06);
            if (s.c == 'x') {
                double wave = 0.5 + 0.5 * Math.cos(turn - 0.45 * Math.hypot(s.across, s.down - 20));
                return fade(Colors.mix(bright, Colors.WHITE, wave), (0.45 + 0.45 * wave) * smooth(0, 0.4, s.edge));
            }
            double halo = 0.4 * s.near('x') * (0.6 + 0.4 * Math.cos(turn - 0.45 * Math.hypot(s.across, s.down - 20)));
            // Single crystals flash when the light meets them.
            double id = s.pieces(0.62, 0.7, 261)[1];
            double flash = id > 0.9 ? smooth(0.8, 1, Math.cos(turn + id * 400)) * 0.85 : 0;
            double facet = s.c == 'i' ? 0.45 + 0.55 * s.pieces(2.7, 3.4, 253)[1] : 0.7;
            double much = Math.max(Math.max(0.75 * glint * facet, halo), s.c == 's' ? 0 : flash);
            return fade(Colors.mix(bright, Colors.WHITE, Math.max(glint, flash)), much);
        }
    }

    /** Light tones that go to white instead of leaning towards yellow, so that ice stays cold. */
    private static int[] clear(int[] ramp) {
        int middle = ramp.length / 2;
        for (int i = middle + 1; i < ramp.length; i++) {
            ramp[i] = Colors.mix(ramp[middle], 0xFFE6F8FF, (i - middle) / (ramp.length - middle - 0.7));
        }
        return ramp;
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

    private static final class Runes implements Look {
        private final int light;
        private final int[] leather = Pix.ramp(0x2B3346, 9);
        private final int[] brass = Pix.ramp(0xC9973F, 9);

        Runes(Dye dye) {
            light = dye.light(0xFF35F0B4);
        }

        @Override
        public int body(Spot s) {
            double sign = s.near('R') + 0.8 * s.near('l');
            return switch (s.c) {
                case '.' -> 0;
                case 'g' -> metal(s, brass, 0.54, 253);
                case 'u' -> {
                    double weave = 0.5 + 0.5 * Math.sin((s.x + s.z) * 21) * Math.sin(s.y * 21);
                    double fold = s.cloud(3, 251);
                    yield fade(tone(leather, 0.14 + 0.16 * fold + 0.1 * weave), 0.7 + 0.12 * fold);
                }
                // The signs are pressed into the leather.
                case 'R', 'l' -> Colors.mix(tone(leather, 0.1 - 0.25 * s.lit), light, 0.28);
                default -> {
                    double[] pore = s.pieces(0.34, 0.34, 254);
                    double worn = s.cloud(2.4, 252);
                    double tone = 0.3 + 0.22 * worn + 0.12 * (pore[1] - 0.5) - 0.14 * (1 - smooth(0.02, 0.2, pore[0])) + 0.36 * s.lit;
                    int color = tone(leather, tone);
                    if (s.other != 'R' && s.other != 'l') {
                        // Stitches along the hem.
                        double dash = Math.sin((s.x + s.z + s.y) * 7);
                        color = Colors.mix(color, leather[0], 0.5 * groove(s, 0.5));
                        color = Colors.mix(color, 0xFFB99A62, 0.8 * groove(s, 0.5) * smooth(-0.1, 0.2, dash));
                    }
                    yield Colors.mix(color, leather[0], 0.45 * smooth(0.1, 0.45, sign));
                }
            };
        }

        @Override
        public int light(Spot s, double turn) {
            double sign = s.near('R');
            double line = s.near('l');
            if (sign + line < 0.02) {
                return s.c == 'g' ? fade(0xFFFFE9B0, 0.6 * glint(s, turn, 0.03)) : 0;
            }
            double lit = lit(s, turn);
            double core = Math.max(smooth(0.34, 0.62, sign), 0.75 * smooth(0.3, 0.55, line));
            double halo = smooth(0, 0.7, sign + 0.6 * line) * 0.42 * (s.c == '.' ? 0.7 : 1);
            double hot = smooth(0.55, 0.95, sign + line) * smooth(0.45, 0.95, lit);
            return fade(Colors.mix(light, Colors.WHITE, 0.75 * hot), Math.max(core * (0.4 + 0.6 * lit), halo * lit));
        }

        /** The light starts in the circle on the chest and wanders out through the arms, the legs and the head. */
        private static double lit(Spot s, double turn) {
            double way = switch (s.part) {
                case BODY -> s.face == FRONT ? s.down < 14 ? 0.03 + 0.12 * smooth(3.5, 6, Math.hypot(s.across, s.down - 7.5))
                        : 0.2 + (s.down - 14) * 0.02
                        : 0.12 + s.down / 6 * 0.07;
                case ARM -> 0.2 + s.down / 6 * 0.11;
                case LEG -> 0.42 + s.down / 7 * 0.1;
                default -> 0.25 + (s.face == FRONT || s.face == SIDE ? s.across / 5 * 0.06 : 0.2);
            };
            double wave = Math.max(0, Math.cos(turn - way * Math.TAU));
            return 0.3 + 0.7 * wave * Math.sqrt(wave);
        }
    }

    // ------------------------------------------------------------------------------------------------ kintsugi

    /** # black porcelain, w white porcelain, g gold, d dark cloth, c the stones, l thin lines of light. */
    private static final String[][] KINTSUGI_BODY = cut(
            "gggdgggg gggggggg gggggggg gggggggg gggggggg dddddddd dddddddd",
            "dggg#### ######## #g###### ######## ######## gggggggg gggggggg",
            "ddgg#### ######## #g###### ######## ######## ######## ########",
            "gddgg### ######## #gg##### ######## ######## ######## ########",
            "cgdgg### ######## ##g##### g######g ######## ######## ########",
            "ccgdg### ######## ##gg#### gggggggg gggggggg ######## ########",
            "ccgdgg## ######## ###g#### llllllll llllllll ######## ########",
            "cggddg## ######## ###gg### gggggggg gggggggg ######## ########",
            "gwwgdgg# ######## ####g### ######## ######## ######## ########",
            "gwwwgdgg gggggggg ####gggg ######## ######## ######## ########",
            "gwwwwgdd llllllll ggggllll gggggggg gggggggg ggggg### ########",
            "gwwwgggg gggggggg llllgggg dddddddd dddddddd ####gggg gggggggg",
            "gggggddd dddddddd ggggdddd dddddddd dddddddd gggggggg gggggggg",
            "llllllll llllllll llllllll dddddddd dddddddd dddddddd dddddddd",
            "gggggggg gggggggg gggggggg gggggggg gggggggg dddddddd dddddddd",
            "gcc##ggg gggggggg ggggggg# ###gg### ######## dddggddd dddddddd",
            "gccg#### ######## ######## ##gwwg## ######## ddgccgdd dddddddd",
            "ggggg### ######## ######## ##gwwg## ######## gggggggg gggggggg",
            "######gg ######## ######## ###gg### ######## ######## ########",
            "dggggg## gggggggg gg###ggg ######## ######## ##gwwg## ########",
            "dddddggg dddddddd ddgggddd gggggggg gggggggg ##gwwg## ########",
            "dddddddd dddddddd dddddddd dddddddd dddddddd ###gg### ########",
            "dddddddd dddddddd dddddddd ######## ######## gggggggg gggggggg",
            "dddddddd dddddddd dddddddd gggggggg gggggggg ######## ########");
    private static final String[][] KINTSUGI_HEAD = cut(
            "gggggggg g############### ######## gl######",
            "#g###### ################ ######## gl######",
            "cgg##### ################ ######## ggl#####",
            "ccggg### #####gggggggg### ######## #ggl####",
            "cggddggg ggggggllllllgggg gggggggg ##ggl###",
            "gg....gg llllllggggggllll llllllll ###gg###",
            "g......g gggggg#######ggg gggggggg ####g###",
            "........ ####g########### ######## ####gg##",
            "........ ###g.g########## ######## #####g##",
            "........ ##g...g######### ######## #####gg#",
            "........ ##g...g######### ######## ######g#",
            "........ ##gg...g######## ######## ######gg",
            "......g# ###gg.gg######## ######## #######g",
            ".....gg# ####ggg######### ######## #######g",
            "....gg## ################ gggggggg ########",
            "...ggg## gggggggggggggggg llllllll ########");

    /** Porcelain that broke once and was put together again with gold. The gold carries light away from the heart. */
    private static final class Kintsugi implements Look {
        private final int[] black = Pix.ramp(0x2B2438, 9);
        private final int[] white = Pix.ramp(0xE9DFD0, 9);
        private final int[] cloth = Pix.ramp(0x1D1830, 9);
        private final int[] gold;
        private final int[] stone;
        private final int light;

        Kintsugi(Dye dye) {
            gold = dye.main(0xE8A02E, 9);
            stone = dye.main(0x8A4DFF, 9);
            light = dye.light(0xFFA874FF);
        }

        /** How far inside a golden seam this is: 0 outside, 1 on its ridge. The large breaks have fine ones between them. */
        private static double seam(Spot s) {
            double wide = 0.02 + 0.045 * s.cloud(2.4, 262);
            double large = 1 - smooth(wide * 0.3, wide * 1.5, s.pieces(3.6, 4.4, 263)[0]);
            double fine = (1 - smooth(0.012, 0.05, s.pieces(1.7, 2.0, 267)[0])) * smooth(0.5, 0.6, s.cloud(2.8, 271));
            return Math.max(large, 0.8 * fine);
        }

        private int glazed(Spot s, int[] ramp, double tone) {
            double[] piece = s.pieces(3.6, 4.4, 263);
            // Every piece sits a little differently, so each one catches the light in its own place.
            double window = Math.sin((s.x * 0.8 + s.y * 0.55 - s.z * 0.6) * 0.9 + 6 * piece[1]);
            double gloss = smooth(0.8, 0.86, window) * (0.4 + 0.6 * smooth(0.8, 1, window));
            double shade = tone + 0.12 * (piece[1] - 0.5) + 0.3 * s.lit + 0.08 * (s.cloud(1.8, 272) - 0.5)
                    - 0.2 * (1 - smooth(0.05, 0.2, piece[0])) - 0.25 * (1 - smooth(0, 0.2, s.edge));
            return Colors.mix(tone(ramp, shade), 0xFFEDE4FF, 0.17 * gloss);
        }

        @Override
        public int body(Spot s) {
            return switch (s.c) {
                case '.' -> 0;
                case 'g' -> {
                    // Polished, with the world mirrored in soft bands instead of the scratches other metals have.
                    double band = 0.5 + 0.5 * Math.sin((s.y * 0.9 + s.x * 0.5 - s.z * 0.4) * 1.5 + 2.5 * s.cloud(4, 273));
                    int plate = tone(gold, 0.48 + 0.42 * s.lit + 0.3 * band * band - 0.3 * (1 - smooth(0, 0.16, s.edge)));
                    yield Colors.mix(plate, gold[1], 0.55 * groove(s, 0.55));
                }
                case 'd' -> {
                    double weave = 0.5 + 0.25 * Math.sin((s.x + s.z + s.y) * 13) + 0.25 * Math.sin((s.x + s.z - s.y) * 13);
                    yield tone(cloth, 0.22 + 0.14 * weave + 0.14 * s.cloud(2.5, 274) + 0.15 * s.lit
                            - 0.2 * (1 - smooth(0, 0.3, s.edge)));
                }
                case 'c' -> {
                    double facet = s.pieces(0.8, 0.8, 275)[1];
                    yield Colors.mix(tone(stone, 0.35 + 0.4 * facet + 0.3 * s.lit), Colors.WHITE, 0.4 * smooth(0.8, 1, facet));
                }
                case 'l' -> tone(stone, 0.4 + 0.4 * smooth(0, 0.6, s.edge));
                default -> {
                    int glaze = s.c == 'w' ? glazed(s, white, 0.72) : glazed(s, black, 0.4);
                    double seam = seam(s);
                    double rough = Noise.flat((s.x + s.z) * 5, s.y * 5, 276);
                    yield Colors.mix(glaze, tone(gold, 0.35 + 0.5 * seam + 0.25 * (rough - 0.5)), smooth(0.12, 0.5, seam));
                }
            };
        }

        /** The heart beats, and its light runs along the gold down to the hands and feet. */
        private static double beat(Spot s, double turn) {
            double far = s.part == HEAD ? 7 - s.y * 0.4 : Math.hypot(s.x * 0.8, s.y - 3);
            double wave = Math.cos(turn - far * 0.42);
            return smooth(0.45, 1, wave);
        }

        @Override
        public int light(Spot s, double turn) {
            double beat = beat(s, turn);
            return switch (s.c) {
                case '.', 'd' -> 0;
                case 'c' -> fade(Colors.mix(light, Colors.WHITE, 0.5 * beat + 0.3 * smooth(0.4, 1, s.edge)),
                        (0.45 + 0.5 * beat) * smooth(0, 0.3, s.edge));
                case 'l' -> fade(Colors.mix(light, Colors.WHITE, 0.35 * beat), (0.6 + 0.35 * beat) * smooth(0, 0.35, s.edge));
                case 'g' -> fade(gold[8], 0.8 * glint(s, turn, 0.03) + 0.18 * beat);
                default -> {
                    double seam = seam(s);
                    double glint = 0.35 * glint(s, turn, 0.02);
                    double hot = smooth(0.2, 0.8, seam) * (0.18 + 0.82 * beat);
                    yield hot > glint ? fade(Colors.mix(gold[7], Colors.WHITE, 0.55 * beat * seam), hot) : fade(0xFFF2EAFF, glint);
                }
            };
        }
    }
}
