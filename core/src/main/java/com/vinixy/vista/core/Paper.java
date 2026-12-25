package com.vinixy.vista.core;

import java.util.function.Supplier;

/** The texture all pixel pictures of an outfit are painted on. */
final class Paper {
    final int[] pixels = new int[Outfit.SIZE * Outfit.SIZE];
    private int x;
    private int y = 5;
    private int row;
    boolean changed = true;

    Paper() {
        for (int i = 0; i < 16; i++) {
            pixels[i / 4 * Outfit.SIZE + i % 4] = Colors.WHITE;
        }
    }

    /** Finds room for a picture and gives it thickness. cell is how many pixels stay flat together when it bends. */
    Sheet sheet(Pix art, int cell) {
        if (x + art.w > Outfit.SIZE) {
            x = 0;
            y += row + 1;
            row = 0;
        }
        if (y + art.h > Outfit.SIZE) {
            throw new IllegalStateException("The outfit's texture is full");
        }
        Sheet s = new Sheet(art, x, y, cell);
        x += art.w + 1;
        row = Math.max(row, art.h);
        paint(s);
        return s;
    }

    /** Call after changing a sheet's art. The outline has to stay the same. */
    void paint(Sheet s) {
        for (int j = 0; j < s.art.h; j++) {
            System.arraycopy(s.art.c, j * s.art.w, pixels, (s.top + j) * Outfit.SIZE + s.left, s.art.w);
        }
        changed = true;
    }
}
