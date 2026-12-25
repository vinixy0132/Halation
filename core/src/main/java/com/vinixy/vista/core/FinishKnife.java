package com.vinixy.vista.core;

import com.vinixy.vista.core.Weapons.Kind;

/**
 * The picture of a knife: its straightened blade in the left half, which gets the pattern, and in the right half the
 * materials of all other parts.
 */
final class FinishKnife implements FinishModel {
    static final int SIZE = 128;
    /** Rows between the bottom of the picture and the hinge of the blade. */
    private static final int BELOW = 10;
    /** The column at which the painter has the middle line of a weapon that stands upright. */
    private static final int MIDDLE = 66;
    private static final int[] STEEL = {0xFF39404C, 0xFF59616E, 0xFF7B8491, 0xFF9DA6B2, 0xFFBEC6CF, 0xFFDDE2E7, 0xFFF7F9FB};

    private final Knife knife;
    private final int[] rest = new int[SIZE * SIZE];

    FinishKnife(Knife knife, Finish finish, int seed, double wear) {
        this.knife = knife;
        boolean plain = finish == Finish.NONE;
        int[] metal = plain ? STEEL : Pix.ramp(finish.metal, 7);
        int[] grip = Pix.ramp(plain ? 0x24262D : finish.grip, 7);
        int[] accent = Pix.ramp(plain ? 0xB0302E : finish.accent, 7);
        for (int y = 0; y < SIZE; y++) {
            for (int x = SIZE / 2; x < SIZE; x++) {
                double fine = Noise.at(x * 7 + y * 131, 77);
                double brushed = Noise.flat(x / 14.0, y * 1.0, 78);
                int c;
                if (y < 40) {
                    c = Pix.tone(metal, 0.5 + 0.09 * (brushed - 0.5) + 0.03 * (fine - 0.5));
                    double rub = Noise.cloud(x / 7.0, y / 6.0, 900 + seed);
                    if (wear > 0 && rub > 0.86 - wear * 0.5) {
                        c = Pix.tone(STEEL, 0.4 + 0.2 * fine);
                    }
                } else if (y < 104) {
                    // Woven cloth in resin: small squares that shine in turns.
                    boolean over = (x / 2 + y / 2) % 2 == 0;
                    c = Pix.tone(grip, 0.4 + (over ? 0.1 : -0.06) + 0.1 * (fine - 0.5));
                } else if (y < 120) {
                    c = Pix.tone(STEEL, 0.76 + 0.14 * (brushed - 0.5) + 0.06 * (fine - 0.5));
                } else {
                    c = Pix.tone(accent, 0.52 + 0.1 * (fine - 0.5));
                }
                rest[y * SIZE + x] = c;
            }
        }
    }

    static double column(double x) {
        return 32 + x;
    }

    static double row(double y) {
        return SIZE - BELOW - y;
    }

    @Override
    public int size() {
        return SIZE;
    }

    /** Bare steel in the outline of the blade, a little larger than the blade itself. */
    FinishShape shape() {
        int[] item = new int[SIZE * SIZE];
        byte[] parts = new byte[item.length];
        double[] reach = KnifeModel.reach(knife);
        for (int i = 0; i < item.length; i++) {
            double x = i % SIZE + 0.5 - MIDDLE;
            double y = SIZE - BELOW - (i / SIZE + 0.5);
            double[] side = KnifeModel.sides(knife, Math.clamp(y, reach[0], reach[1]));
            if (y > reach[0] - 2 && y < reach[1] + 2 && x > side[0] - 2.2 && x < side[1] + 2.2) {
                double brushed = Noise.flat(x * 0.9, y / 16, 71);
                item[i] = Pix.tone(STEEL, 0.55 + 0.22 * (brushed - 0.5) + 0.06 * (Noise.at(i, 72) - 0.5));
                parts[i] = FinishShape.BLADE;
            }
        }
        return new FinishShape(item, SIZE, Kind.SWORD, parts);
    }

    @Override
    public FinishPaint.Picture wrap(int[] color, int[] glow) {
        int[] c = rest.clone();
        int[] g = new int[c.length];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE / 2; x++) {
                int from = y * SIZE + x + MIDDLE - 32;
                c[y * SIZE + x] = FinishShape.solid(color[from]) ? color[from] : STEEL[3];
                g[y * SIZE + x] = glow[from];
            }
        }
        return new FinishPaint.Picture(SIZE, c, g);
    }
}
