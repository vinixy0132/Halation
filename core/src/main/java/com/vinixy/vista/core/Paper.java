package com.vinixy.vista.core;

import java.util.Arrays;

/** The texture all pictures of an outfit are painted on. */
final class Paper {
    final int[] pixels = new int[Outfit.SIZE * Outfit.HEIGHT];
    /** How far down each column is taken. */
    private final int[] line = new int[Outfit.SIZE];
    boolean changed = true;

    Paper() {
        for (int i = 0; i < 16; i++) {
            pixels[i / 4 * Outfit.SIZE + i % 4] = Colors.WHITE;
        }
        Arrays.fill(line, 0, 5, 5);
    }

    /** Finds the highest free place for something this big and takes it. */
    private int[] room(int w, int h) {
        int least = Integer.MAX_VALUE;
        int best = 0;
        for (int x = 0; x + w <= Outfit.SIZE; x++) {
            int y = 0;
            for (int i = 0; i < w && y < least; i++) {
                y = Math.max(y, line[x + i]);
            }
            if (y < least) {
                least = y;
                best = x;
            }
        }
        if (least > Outfit.HEIGHT - h) {
            throw new IllegalStateException("The outfit's texture is full");
        }
        Arrays.fill(line, best, Math.min(Outfit.SIZE, best + w + 1), least + h + 1);
        return new int[] {best, least};
    }

    int used() {
        return Arrays.stream(line).max().orElseThrow();
    }

    /** Puts a finished picture on the paper. Returns its left and top. */
    int[] place(int[] art, int w, int h) {
        int[] at = room(w, h);
        copy(art, w, h, at[0], at[1]);
        return at;
    }

    /** Finds room for a picture and gives it thickness. cell is how many pixels stay flat together when it bends. */
    Sheet sheet(Pix art, int cell) {
        int[] at = room(art.w, art.h);
        Sheet s = new Sheet(art, at[0], at[1], cell);
        paint(s);
        return s;
    }

    /** Call after changing a sheet's art. The outline has to stay the same. */
    void paint(Sheet s) {
        copy(s.art.c, s.art.w, s.art.h, s.left, s.top);
    }

    private void copy(int[] art, int w, int h, int left, int top) {
        for (int j = 0; j < h; j++) {
            System.arraycopy(art, j * w, pixels, (top + j) * Outfit.SIZE + left, w);
        }
        changed = true;
    }
}
