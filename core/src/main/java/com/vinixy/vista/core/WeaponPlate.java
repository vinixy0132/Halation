package com.vinixy.vista.core;

/** The small metal plate on a weapon with the number of its kills or its name. */
public final class WeaponPlate {
    /** What can be engraved, in the order of the font. */
    static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 .!?'-";
    /** Three by five pixels each, one digit for a row. */
    private static final String[] FONT = {"25755", "65656", "34443", "65556", "74647", "74644", "34553", "55755", "72227",
        "11152",
        "55655", "44447", "57755", "65555", "25552", "65644", "25563", "65655", "34216", "72222", "55557", "55552", "55775",
        "55255", "55222", "71247", "75557", "26227", "71747", "71717", "55711", "74717", "74757", "71222", "75757", "75717",
        "00000", "00002", "22202", "71202", "22000", "00700"};

    /** The plate itself. glow holds only the pixels that shine by themselves. */
    public record Picture(int width, int height, int[] color, int[] glow) {
    }

    private WeaponPlate() {
    }

    /** At least three digits, so that the plate looks the same for a long time. */
    public static Picture counter(int kills, Finish finish) {
        return plate(String.format("%03d", Math.clamp(kills, 0, 99_999)), finish, true);
    }

    public static Picture name(String name, Finish finish) {
        return plate(name, finish, false);
    }

    private static Picture plate(String text, Finish finish, boolean lit) {
        int width = text.length() * 4 - 1 + 10;
        int height = 11;
        Pix p = new Pix(width, height);
        Pix glow = new Pix(width, height);
        int[] metal = Pix.ramp(finish.metal, 7);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int corner = Math.min(x, width - 1 - x) + Math.min(y, height - 1 - y);
                int rim = Math.min(Math.min(x, width - 1 - x), Math.min(y, height - 1 - y));
                if (corner < 2) {
                    continue;
                }
                boolean sunny = y <= 1 || x <= 1 && y < height / 2;
                p.set(x, y, corner == 2 || rim == 0 ? Colors.mix(metal[0], 0xFF08060C, 0.6) : rim == 1 ? metal[sunny ? 6 : 3]
                        : lit ? 0xFF0B0A12 : metal[y < height / 2 ? 4 : 3]);
            }
        }
        for (int side = 0; side < 2; side++) {
            int x = side == 0 ? 3 : width - 4;
            p.set(x, height / 2, metal[lit ? 5 : 1]);
        }
        int ink = lit ? Colors.mix(finish.accent | 0xFF000000, Colors.WHITE, 0.25) : metal[0];
        for (int i = 0; i < text.length(); i++) {
            int sign = LETTERS.indexOf(text.charAt(i));
            for (int k = 0; k < 15; k++) {
                int row = FONT[Math.max(0, sign)].charAt(k / 3) - '0';
                int x = 5 + i * 4 + k % 3;
                int y = 3 + k / 3;
                if ((row >> 2 - k % 3 & 1) == 1) {
                    p.set(x, y, ink);
                    if (lit) {
                        glow.set(x, y, ink);
                    } else {
                        // The far edge of an engraved letter catches the light.
                        p.set(x, y + 1, p.get(x, y + 1) == ink ? ink : metal[6]);
                    }
                } else if (lit) {
                    p.set(x, y, Colors.mix(0xFF0B0A12, ink, 0.1));
                }
            }
        }
        return new Picture(width, height, p.c, glow.c);
    }
}
