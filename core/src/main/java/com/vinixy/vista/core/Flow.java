package com.vinixy.vista.core;

/** Violet smoke that folds into itself, with bright threads where it tears. In large pixels, like the rest of the game. */
final class Flow {
    private static final int CELL = 4;
    private static final int WIDE = Posters.W / CELL;
    private static final int HIGH = Posters.H / CELL;
    /** Dark to light. */
    private static final int[] TONES = {0xFF07030F, 0xFF10061F, 0xFF1D0B38, 0xFF32125F, 0xFF531C94, 0xFF7B2FD0, 0xFFA857F2, 0xFFD592FF, 0xFFFFE6FF};

    private final int[] tones = TONES.clone();

    Flow(Dye dye) {
        for (int i = 0; i < tones.length && !dye.own(); i++) {
            tones[i] = dye.over(tones[i]);
        }
    }

    void paint(int[] out, double t) {
        for (int j = 0; j < HIGH; j++) {
            for (int i = 0; i < WIDE; i++) {
                double x = i / 17.0;
                double y = j / 17.0;
                // Smoke that is pushed around by other smoke.
                double ax = soft(x + 0.11 * t, y - 0.16 * t, 701);
                double ay = soft(x - 0.09 * t + 5, y + 0.07 * t, 711);
                double fold = soft(x + 2.4 * ax, y + 2.4 * ay - 0.12 * t, 721);
                double thread = Math.max(0, 1 - Math.abs(fold - 0.5) * 11);
                double v = 0.10 + 0.50 * Math.pow(fold, 1.6) + 0.62 * thread * thread * (0.35 + ax);
                // Darker towards the rim, so that the middle seems to lie deeper.
                double rim = Math.min(Math.min(i, WIDE - 1 - i) / 5.0, Math.min(j, HIGH - 1 - j) / 6.0);
                int tone = tones[Math.clamp((int) (v * (0.55 + 0.45 * Math.min(1, rim)) * tones.length), 0, tones.length - 1)];
                for (int k = 0; k < CELL * CELL; k++) {
                    out[(j * CELL + k / CELL) * Posters.W + i * CELL + k % CELL] = tone;
                }
            }
        }
    }

    private static double soft(double x, double y, int salt) {
        return 0.68 * Noise.flat(x, y, salt) + 0.32 * Noise.flat(x * 2.1, y * 2.1, salt + 1);
    }
}
