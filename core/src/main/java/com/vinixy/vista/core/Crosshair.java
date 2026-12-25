package com.vinixy.vista.core;

/** A crosshair built from plain rectangles, centred on a point. */
public final class Crosshair {
    public enum Style { CROSS, DOT, CROSS_DOT, SQUARE }

    public boolean enabled = true;
    public Style style = Style.CROSS_DOT;
    public int length = 4;
    public int gap = 2;
    public int color = Colors.WHITE;
    public boolean outline = true;

    public void draw(Canvas canvas, int centerX, int centerY) {
        if (!enabled) {
            return;
        }
        if (outline) {
            shape(canvas, centerX, centerY, 1, 0xA0000000);
        }
        shape(canvas, centerX, centerY, 0, color);
    }

    private void shape(Canvas canvas, int x, int y, int grow, int argb) {
        if (style == Style.CROSS || style == Style.CROSS_DOT) {
            bar(canvas, x - gap - length, y, length, 1, grow, argb);
            bar(canvas, x + gap + 1, y, length, 1, grow, argb);
            bar(canvas, x, y - gap - length, 1, length, grow, argb);
            bar(canvas, x, y + gap + 1, 1, length, grow, argb);
        }
        if (style == Style.DOT || style == Style.CROSS_DOT) {
            bar(canvas, x, y, 1, 1, grow, argb);
        }
        if (style == Style.SQUARE) {
            int side = length * 2 + 1;
            bar(canvas, x - length, y - length, side, 1, grow, argb);
            bar(canvas, x - length, y + length, side, 1, grow, argb);
            bar(canvas, x - length, y - length + 1, 1, side - 2, grow, argb);
            bar(canvas, x + length, y - length + 1, 1, side - 2, grow, argb);
        }
    }

    private static void bar(Canvas canvas, int x, int y, int width, int height, int grow, int argb) {
        canvas.fill(x - grow, y - grow, width + grow * 2, height + grow * 2, argb);
    }
}
