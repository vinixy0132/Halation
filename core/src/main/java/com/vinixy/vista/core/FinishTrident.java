package com.vinixy.vista.core;

import com.vinixy.vista.core.Weapons.Kind;

/** Looks at the boxes of the trident model from the front, and wraps a painted front view around them again. */
final class FinishTrident implements FinishModel {
    /** Pixels of the game's texture, and pixels of ours for each of them. */
    private static final int WIDTH = 32;
    private static final int FINE = 4;
    private static final int SIZE = WIDTH * FINE;

    /** Corner in the texture, size, and corner in the front view. All boxes are one pixel deep. */
    private record Box(int u, int v, int wide, int high, int x, int y) {
    }

    private static final Box POLE = new Box(0, 6, 1, 25, 16, 6);
    private static final Box BASE = new Box(4, 0, 3, 2, 15, 4);
    private static final Box MIDDLE = new Box(0, 0, 1, 4, 16, 0);
    /** Both side spikes share one piece of the texture. */
    private static final Box SIDE = new Box(4, 3, 1, 4, 14, 1);
    private static final Box OTHER_SIDE = new Box(4, 3, 1, 4, 18, 1);

    private final int[] texture = new int[SIZE * SIZE];
    private final int[] front = new int[WIDTH * WIDTH];
    private final byte[] parts = new byte[WIDTH * WIDTH];
    /** For each pixel of the texture the pixel of the front view it shows, or -1. */
    private final int[] from = new int[SIZE * SIZE];

    FinishTrident(int[] source, int width) {
        for (int i = 0; i < texture.length; i++) {
            texture[i] = source[i / SIZE * width / SIZE * width + i % SIZE * width / SIZE];
            from[i] = -1;
        }
        for (Box b : new Box[] {POLE, BASE, MIDDLE, SIDE, OTHER_SIDE}) {
            for (int y = 0; y < b.high; y++) {
                for (int x = 0; x < b.wide; x++) {
                    int at = (b.y + y) * WIDTH + b.x + x;
                    front[at] = texture[((b.v + 1 + y) * SIZE + b.u + 1 + x) * FINE];
                    boolean held = b == POLE && y > 7 && y < 14;
                    parts[at] = b == BASE || b == POLE && y == 24 ? FinishShape.GUARD
                            : held ? FinishShape.GRIP : FinishShape.BLADE;
                }
            }
        }
        for (Box b : new Box[] {POLE, BASE, MIDDLE, SIDE}) {
            int w = b.wide * FINE;
            int h = b.high * FINE;
            for (int y = 0; y < h; y++) {
                // Around the box: right, front, left, back.
                for (int k = 0; k < 2 * w + 2 * FINE; k++) {
                    int x = k < FINE ? FINE / 2 : k < FINE + w ? k - FINE
                            : k < 2 * FINE + w ? w - 1 - FINE / 2 : 2 * w + 2 * FINE - 1 - k;
                    link(b, k, FINE + y, x, y);
                }
            }
            for (int y = 0; y < FINE; y++) {
                for (int x = 0; x < w; x++) {
                    link(b, FINE + x, y, x, 1);
                    link(b, FINE + w + x, y, x, h - 2);
                }
            }
        }
    }

    private void link(Box b, int u, int v, int x, int y) {
        from[(b.v * FINE + v) * SIZE + b.u * FINE + u] = (b.y * FINE + y) * SIZE + b.x * FINE + x;
    }

    @Override
    public int size() {
        return SIZE;
    }

    FinishShape shape() {
        return new FinishShape(front, WIDTH, Kind.TRIDENT, parts);
    }

    @Override
    public FinishPaint.Picture wrap(int[] color, int[] glow) {
        int[] c = texture.clone();
        int[] g = new int[c.length];
        for (int i = 0; i < c.length; i++) {
            if (from[i] >= 0 && FinishShape.solid(color[from[i]])) {
                c[i] = color[from[i]];
                g[i] = glow[from[i]];
            }
        }
        return new FinishPaint.Picture(SIZE, c, g);
    }
}
