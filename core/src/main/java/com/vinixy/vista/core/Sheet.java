package com.vinixy.vista.core;

import java.util.ArrayList;
import java.util.List;

/** A pixel picture with thickness, like an item in the hand, that can be bent into any shape while it is drawn. */
final class Sheet implements Region {
    /** Puts a point of the picture (in pixels, and depth in blocks) into the model. */
    interface Bend {
        void at(double x, double y, double depth, double[] out);
    }

    private record Edge(int x, int y, int dx, int dy) {
    }

    final Pix art;
    final int left;
    final int top;
    private final List<Edge> edges = new ArrayList<>();
    private final boolean[] filled;
    private final int cell;
    private final int columns;
    private final int rows;

    /** cell is how many pixels stay flat together; smaller bends more smoothly. */
    Sheet(Pix art, int left, int top, int cell) {
        this.art = art;
        this.left = left;
        this.top = top;
        this.cell = cell;
        columns = (art.w + cell - 1) / cell;
        rows = (art.h + cell - 1) / cell;
        filled = new boolean[columns * rows];
        for (int y = 0; y < art.h; y++) {
            for (int x = 0; x < art.w; x++) {
                if (!art.solid(x, y)) {
                    continue;
                }
                filled[y / cell * columns + x / cell] = true;
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    if (!art.solid(x + d[0], y + d[1])) {
                        edges.add(new Edge(x, y, d[0], d[1]));
                    }
                }
            }
        }
    }

    @Override
    public float u(double amount) {
        return (float) ((left + amount * art.w) / Outfit.SIZE);
    }

    @Override
    public float v(double amount) {
        return (float) ((top + amount * art.h) / Outfit.HEIGHT);
    }

    void draw(Brush brush, double thick, int tint, Bend bend) {
        double[] p = new double[3];
        for (int face = -1; face <= 1; face += 2) {
            for (int i = 0; i < filled.length; i++) {
                if (!filled[i]) {
                    continue;
                }
                int x0 = i % columns * cell;
                int y0 = i / columns * cell;
                int x1 = Math.min(art.w, x0 + cell);
                int y1 = Math.min(art.h, y0 + cell);
                corner(brush, p, bend, x0, y0, face * thick / 2, tint);
                corner(brush, p, bend, face > 0 ? x0 : x1, face > 0 ? y1 : y0, face * thick / 2, tint);
                corner(brush, p, bend, x1, y1, face * thick / 2, tint);
                corner(brush, p, bend, face > 0 ? x1 : x0, face > 0 ? y0 : y1, face * thick / 2, tint);
            }
        }
        if (thick <= 0) {
            return;
        }
        for (Edge e : edges) {
            // The side of a pixel has the pixel's own colour, a little darker below.
            int shade = Colors.mix(tint, tint & 0xFF000000, e.dy > 0 ? 0.3 : e.dy < 0 ? 0 : 0.15);
            double u = (e.x + 0.5) / art.w;
            double v = (e.y + 0.5) / art.h;
            double ax = e.x + (e.dx > 0 || e.dy != 0 && e.dy > 0 ? 1 : 0);
            double ay = e.y + (e.dy > 0 || e.dx != 0 && e.dx < 0 ? 1 : 0);
            double bx = e.dx != 0 ? ax : 2 * e.x + 1 - ax;
            double by = e.dy != 0 ? ay : 2 * e.y + 1 - ay;
            for (int c = 0; c < 4; c++) {
                boolean second = c == 1 || c == 2;
                bend.at(second ? bx : ax, second ? by : ay, (c < 2 ? -thick : thick) / 2, p);
                brush.point(this, p[0], p[1], p[2], u, v, shade);
            }
        }
    }

    private void corner(Brush brush, double[] p, Bend bend, int x, int y, double depth, int tint) {
        bend.at(x, y, depth, p);
        brush.point(this, p[0], p[1], p[2], (double) x / art.w, (double) y / art.h, tint);
    }
}
