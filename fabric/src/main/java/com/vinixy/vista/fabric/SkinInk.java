package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;

/**
 * Draws smooth shapes and pixel art into a picture. All measures are in the interface's own pixels, of which each one
 * covers "scale" by "scale" real ones, so round corners are as sharp as the screen allows.
 */
final class SkinInk {
    final int scale;
    final int width;
    final int height;
    final int[] pixels;
    private double left;
    private double top;
    private double clipX;
    private double clipY;
    private double clipWidth;
    private double clipHeight;

    SkinInk(int width, int height, int scale) {
        this.scale = scale;
        this.width = width * scale;
        this.height = height * scale;
        pixels = new int[this.width * this.height];
        clipWidth = width;
        clipHeight = height;
    }

    /** Moves the origin. Nothing outside the given area around it is painted until the next call. */
    void area(double x, double y, double width, double height, double around) {
        left = x;
        top = y;
        clip(-around, -around, width + around * 2, height + around * 2);
    }

    void clip(double x, double y, double width, double height) {
        clipX = left + x;
        clipY = top + y;
        clipWidth = width;
        clipHeight = height;
    }

    private interface Shade {
        /** The colour at a distance from the outline, negative inside, and at a share of the height. */
        int at(double distance, double down);
    }

    /** A filled rounded box whose colour changes from top to bottom. */
    void box(double x, double y, double w, double h, double radius, int from, int to) {
        shape(x, y, w, h, radius, 0, (d, down) -> Colors.fade(Colors.mix(from, to, down), 0.5 - d * scale));
    }

    void box(double x, double y, double w, double h, double radius, int argb) {
        box(x, y, w, h, radius, argb, argb);
    }

    /** A line along the inside of a rounded box. */
    void ring(double x, double y, double w, double h, double radius, double thick, int from, int to) {
        shape(x, y, w, h, radius, 0, (d, down) -> Colors.fade(Colors.mix(from, to, down),
                Math.clamp(0.5 - d * scale, 0, 1) - Math.clamp(0.5 - (d + thick) * scale, 0, 1)));
    }

    /** Light or shadow around a rounded box. It also fills the box, so draw it first. */
    void halo(double x, double y, double w, double h, double radius, double spread, int argb) {
        shape(x, y, w, h, radius, spread, (d, down) -> {
            double t = Math.clamp(1 - d / spread, 0, 1);
            return Colors.fade(argb, t * t);
        });
    }

    private void shape(double x, double y, double w, double h, double radius, double around, Shade shade) {
        double r = Math.min(radius, Math.min(w, h) / 2);
        int x0 = pixel(Math.max(left + x - around, clipX), width);
        int y0 = pixel(Math.max(top + y - around, clipY), height);
        int x1 = end(Math.min(left + x + w + around, clipX + clipWidth), width);
        int y1 = end(Math.min(top + y + h + around, clipY + clipHeight), height);
        for (int py = y0; py < y1; py++) {
            double dy = Math.abs((py + 0.5) / scale - top - y - h / 2) - h / 2 + r;
            double down = Math.clamp(((py + 0.5) / scale - top - y) / h, 0, 1);
            for (int px = x0; px < x1; px++) {
                double dx = Math.abs((px + 0.5) / scale - left - x - w / 2) - w / 2 + r;
                double d = Math.min(Math.max(dx, dy), 0) + Math.hypot(Math.max(dx, 0), Math.max(dy, 0)) - r;
                blend(py * width + px, shade.at(d, down));
            }
        }
    }

    private int pixel(double at, int limit) {
        return Math.clamp((int) Math.floor(at * scale + 1e-6), 0, limit);
    }

    private int end(double at, int limit) {
        return Math.clamp((int) Math.ceil(at * scale - 1e-6), 0, limit);
    }

    private void blend(int index, int argb) {
        int alpha = argb >>> 24;
        if (alpha == 0) {
            return;
        }
        int under = pixels[index];
        if (alpha == 255 || under >>> 24 == 0) {
            pixels[index] = argb;
            return;
        }
        double a = alpha / 255.0;
        double b = (under >>> 24) / 255.0 * (1 - a);
        pixels[index] = (int) Math.round((a + b) * 255) << 24 | Colors.mix(under, argb, a / (a + b)) & 0xFFFFFF;
    }

    /** One square of pixel art. */
    void dot(int x, int y, int argb) {
        if (left + x < clipX || top + y < clipY || left + x >= clipX + clipWidth || top + y >= clipY + clipHeight) {
            return;
        }
        int x0 = pixel(left + x, width);
        int y0 = pixel(top + y, height);
        for (int py = y0; py < Math.min(y0 + scale, height); py++) {
            for (int px = x0; px < Math.min(x0 + scale, width); px++) {
                blend(py * width + px, argb);
            }
        }
    }

    /** Rows of letters, one for each pixel. The letters stand for colours: a is the first one. Others stay empty. */
    void stamp(int x, int y, int[] colors, String... rows) {
        for (int j = 0; j < rows.length; j++) {
            for (int i = 0; i < rows[j].length(); i++) {
                int color = rows[j].charAt(i) - 'a';
                if (color >= 0 && color < colors.length) {
                    dot(x + i, y + j, colors[color]);
                }
            }
        }
    }

    /** Copies a finished picture of the same scale here: 0 as it is, 1 upside down, 2 lying to the left, 3 to the right. */
    void copy(SkinInk from, int turn) {
        int ox = (int) Math.round(left * scale);
        int oy = (int) Math.round(top * scale);
        for (int y = 0; y < from.height; y++) {
            for (int x = 0; x < from.width; x++) {
                int tx = turn < 2 ? x : turn == 2 ? y : from.height - 1 - y;
                int ty = turn == 0 ? y : turn == 1 ? from.height - 1 - y : x;
                blend((oy + ty) * width + ox + tx, from.pixels[y * from.width + x]);
            }
        }
    }
}
