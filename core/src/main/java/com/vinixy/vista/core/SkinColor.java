package com.vinixy.vista.core;

import java.util.function.IntBinaryOperator;

/** Finds the colour of someone's skin in the picture they wear, for an arm that the picture does not fit on. */
public final class SkinColor {
    /** When there is no picture. */
    public static final int USUAL = 0xD9A07C;

    private SkinColor() {
    }

    /** pixel: the colour at x and y of a skin that is 64 pixels wide. */
    public static int of(IntBinaryOperator pixel) {
        // The hand first. Many wear gloves or long sleeves there, then the lower half of the face says more.
        int[] hand = common(pixel, 40, 29, 14, 3);
        int[] face = common(pixel, 9, 12, 6, 4);
        return hand[1] >= 40 ? hand[0] : face[1] >= 40 ? face[0] : hand[2];
    }

    /** The middle colour of all pixels that could be skin, how many of a hundred those are, and the middle colour of all. */
    private static int[] common(IntBinaryOperator pixel, int x, int y, int width, int height) {
        long[] skin = new long[4];
        long[] all = new long[4];
        for (int i = 0; i < width * height; i++) {
            int c = pixel.applyAsInt(x + i % width, y + i / width);
            add(all, c);
            if (natural(c)) {
                add(skin, c);
            }
        }
        return new int[] {middle(skin), (int) (skin[3] * 100 / (width * height)), middle(all)};
    }

    private static void add(long[] sum, int c) {
        sum[0] += c >> 16 & 255;
        sum[1] += c >> 8 & 255;
        sum[2] += c & 255;
        sum[3]++;
    }

    private static int middle(long[] sum) {
        long n = Math.max(1, sum[3]);
        return (int) (sum[0] / n) << 16 | (int) (sum[1] / n) << 8 | (int) (sum[2] / n);
    }

    /** From very light to very dark skin the red is the strongest and the blue the weakest, and none of it is grey. */
    static boolean natural(int c) {
        int r = c >> 16 & 255;
        int g = c >> 8 & 255;
        int b = c & 255;
        return r > 56 && r > g && g >= b * 0.9 && r - Math.min(g, b) > r * 0.1 && r - Math.min(g, b) < r * 0.72 && g > r * 0.42;
    }
}
