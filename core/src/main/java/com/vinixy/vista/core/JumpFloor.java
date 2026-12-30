package com.vinixy.vista.core;

import java.util.Arrays;

/**
 * What jump marks are painted with. The grid is a picture that lies on the floor, with pixels as large as those of the
 * game's blocks; the rest are flat lines, arcs and ridges that need one or two quads each.
 */
final class JumpFloor {
    static final double PIXEL = 1 / 16.0;
    private static final int SIZE = 48;
    private static final double LOW = -SIZE / 2 * PIXEL;

    /** Says which tone a pixel gets, or -1 to leave it as it is. */
    @FunctionalInterface
    interface Shade {
        int at(double x, double z);
    }

    private final byte[] tones = new byte[SIZE * SIZE];

    JumpFloor() {
        Arrays.fill(tones, (byte) -1);
    }

    private int get(int i, int j) {
        return i < 0 || j < 0 || i >= SIZE || j >= SIZE ? -1 : tones[j * SIZE + i];
    }

    /** Paints every pixel within reach of the middle. */
    void fill(double reach, Shade shade) {
        int from = Math.max(0, (int) Math.floor((-reach - LOW) / PIXEL));
        for (int j = from; j < SIZE - from; j++) {
            for (int i = from; i < SIZE - from; i++) {
                int tone = shade.at(LOW + (i + 0.5) * PIXEL, LOW + (j + 0.5) * PIXEL);
                if (tone >= 0) {
                    tones[j * SIZE + i] = (byte) tone;
                }
            }
        }
    }

    /** Draws a line of one tone around everything. */
    void rim(int tone) {
        for (int at = 0; at < tones.length; at++) {
            int i = at % SIZE;
            int j = at / SIZE;
            if (tones[at] == -1 && (get(i - 1, j) >= 0 || get(i + 1, j) >= 0 || get(i, j - 1) >= 0 || get(i, j + 1) >= 0)) {
                tones[at] = -2;
            }
        }
        for (int at = 0; at < tones.length; at++) {
            if (tones[at] == -2) {
                tones[at] = (byte) tone;
            }
        }
    }

    /**
     * Neighbours of one tone share a quad. tall is how thick the picture is; its walls take the colour side. Tones whose
     * bit is set in shining give light of their own. This uses the picture up.
     */
    void draw(Scene s, double y, double tall, int side, int shining, int... palette) {
        if (tall > 0.004) {
            walls(s.solid, y, y + tall, side);
        }
        double top = y + tall;
        for (int j = 0; j < SIZE; j++) {
            for (int i = 0; i < SIZE; i++) {
                int tone = tones[j * SIZE + i];
                if (tone < 0) {
                    continue;
                }
                int right = i + 1;
                while (right < SIZE && tones[j * SIZE + right] == tone) {
                    right++;
                }
                int low = j + 1;
                while (low < SIZE && same(low, i, right, tone)) {
                    low++;
                }
                for (int k = j; k < low; k++) {
                    Arrays.fill(tones, k * SIZE + i, k * SIZE + right, (byte) -1);
                }
                flat(s.solid, i, j, right, low, top, palette[tone]);
                if ((shining >> tone & 1) != 0) {
                    flat(s.glow, i, j, right, low, top + 0.004, Colors.fade(palette[tone], 0.22));
                }
            }
        }
    }

    private boolean same(int j, int from, int to, int tone) {
        for (int i = from; i < to; i++) {
            if (tones[j * SIZE + i] != tone) {
                return false;
            }
        }
        return true;
    }

    private static void flat(Brush b, int i, int j, int right, int low, double y, int argb) {
        double x0 = LOW + i * PIXEL;
        double x1 = LOW + right * PIXEL;
        double z0 = LOW + j * PIXEL;
        double z1 = LOW + low * PIXEL;
        quad(b, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0, argb);
    }

    /** Along every line of the grid where the picture ends. */
    private void walls(Brush b, double y0, double y1, int argb) {
        for (int line = 0; line <= SIZE; line++) {
            double at = LOW + line * PIXEL;
            for (int way = 0; way < 2; way++) {
                int start = -1;
                for (int k = 0; k <= SIZE; k++) {
                    boolean edge = k < SIZE && (way == 0 ? get(k, line - 1) >= 0 != get(k, line) >= 0
                            : get(line - 1, k) >= 0 != get(line, k) >= 0);
                    if (edge && start < 0) {
                        start = k;
                    } else if (!edge && start >= 0) {
                        double p = LOW + start * PIXEL;
                        double q = LOW + k * PIXEL;
                        if (way == 0) {
                            quad(b, p, y0, at, p, y1, at, q, y1, at, q, y0, at, argb);
                        } else {
                            quad(b, at, y0, p, at, y1, p, at, y1, q, at, y0, q, argb);
                        }
                        start = -1;
                    }
                }
            }
        }
    }

    // ---- shapes without a grid

    static void quad(Brush b, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2,
            double z2, double x3, double y3, double z3, int argb) {
        b.point(b.plain, x0, y0, z0, 0.5, 0.5, argb);
        b.point(b.plain, x1, y1, z1, 0.5, 0.5, argb);
        b.point(b.plain, x2, y2, z2, 0.5, 0.5, argb);
        b.point(b.plain, x3, y3, z3, 0.5, 0.5, argb);
    }

    /** A flat line on the floor that may get wider or thinner on its way. */
    static void line(Brush b, double x0, double z0, double wide0, double x1, double z1, double wide1, double y, int argb) {
        double length = Math.hypot(x1 - x0, z1 - z0);
        if (length < 1e-6 || Math.max(wide0, wide1) < 0.002 || argb >>> 24 < 3) {
            return;
        }
        double nx = (z1 - z0) / length / 2;
        double nz = (x0 - x1) / length / 2;
        quad(b, x0 - nx * wide0, y, z0 - nz * wide0, x1 - nx * wide1, y, z1 - nz * wide1, x1 + nx * wide1, y,
                z1 + nz * wide1, x0 + nx * wide0, y, z0 + nz * wide0, argb);
    }

    /** A part of a flat circle, from one angle to another. */
    static void arc(Brush b, double r, double wide, double from, double to, int parts, double y, int argb) {
        if (wide < 0.002 || argb >>> 24 < 3) {
            return;
        }
        double in = r - wide / 2;
        double out = r + wide / 2;
        for (int i = 0; i < parts; i++) {
            double a = Scene.lerp(from, to, (double) i / parts);
            double c = Scene.lerp(from, to, (i + 1.0) / parts);
            quad(b, Math.cos(a) * in, y, Math.sin(a) * in, Math.cos(c) * in, y, Math.sin(c) * in, Math.cos(c) * out, y,
                    Math.sin(c) * out, Math.cos(a) * out, y, Math.sin(a) * out, argb);
        }
    }

    /** A long crystal that lies on the floor: two slopes that meet in a ridge, one lit and one in the shade. */
    static void ridge(Brush b, double x0, double z0, double wide0, double x1, double z1, double wide1, double steep,
            int lit, int shade) {
        double length = Math.hypot(x1 - x0, z1 - z0);
        if (length < 1e-6 || Math.max(wide0, wide1) < 0.002) {
            return;
        }
        double nx = (z1 - z0) / length / 2;
        double nz = (x0 - x1) / length / 2;
        double y = 0.012;
        double y0 = y + wide0 * steep;
        double y1 = y + wide1 * steep;
        // The side that looks to the upper left of the map catches the light.
        boolean first = nx + nz * 0.6 > 0;
        quad(b, x0, y0, z0, x1, y1, z1, x1 + nx * wide1, y, z1 + nz * wide1, x0 + nx * wide0, y, z0 + nz * wide0,
                first ? lit : shade);
        quad(b, x0, y0, z0, x1, y1, z1, x1 - nx * wide1, y, z1 - nz * wide1, x0 - nx * wide0, y, z0 - nz * wide0,
                first ? shade : lit);
    }

    /** A curtain of light around the middle that fades out upwards. */
    static void curtain(Brush b, double r, double tall, double lean, int argb) {
        int sides = 40;
        if (tall < 0.01 || argb >>> 24 < 3) {
            return;
        }
        for (int i = 0; i < sides; i++) {
            double a = Math.TAU * i / sides;
            double c = Math.TAU * (i + 1) / sides;
            double far = r + lean;
            b.point(b.plain, Math.cos(a) * r, 0.03, Math.sin(a) * r, 0.5, 0.5, argb);
            b.point(b.plain, Math.cos(c) * r, 0.03, Math.sin(c) * r, 0.5, 0.5, argb);
            b.point(b.plain, Math.cos(c) * far, 0.03 + tall, Math.sin(c) * far, 0.5, 0.5, argb & 0xFFFFFF);
            b.point(b.plain, Math.cos(a) * far, 0.03 + tall, Math.sin(a) * far, 0.5, 0.5, argb & 0xFFFFFF);
        }
    }
}
