package com.vinixy.vista.core;

import java.util.Arrays;
import java.util.function.Consumer;

/** Draws brush strokes into a small picture without a graphics card, for the tiles in the menu. */
public final class Thumbnail {
    private static final int FINE = 3;

    private final int width;
    private final int height;
    private final float[] red;
    private final float[] green;
    private final float[] blue;
    private final float[] cover;
    private final float[] depth;
    private final double[] turn = new double[4];
    private double scale;
    private double middleX;
    private double middleY;

    public Thumbnail(int width, int height) {
        this.width = width * FINE;
        this.height = height * FINE;
        int size = this.width * this.height;
        red = new float[size];
        green = new float[size];
        blue = new float[size];
        cover = new float[size];
        depth = new float[size];
        Arrays.fill(depth, Float.MAX_VALUE);
    }

    /** Turned by yaw and pitch in degrees; reach is how many blocks fit into the picture's height. */
    public Thumbnail view(double yaw, double pitch, double reach, double x, double y) {
        double a = Math.toRadians(yaw);
        double b = Math.toRadians(pitch);
        turn[0] = Math.cos(a);
        turn[1] = Math.sin(a);
        turn[2] = Math.cos(b);
        turn[3] = Math.sin(b);
        scale = height / reach;
        middleX = x;
        middleY = y;
        return this;
    }

    public Thumbnail solid(int[] texture, int size, Consumer<Brush> shape) {
        return solid(texture, size, texture.length / size, Atlas.Sprite.SOLID, shape);
    }

    public Thumbnail glow(int[] texture, int size, Consumer<Brush> shape) {
        return glow(texture, size, texture.length / size, Atlas.Sprite.SOLID, shape);
    }

    Thumbnail solid(int[] texture, int size, int high, Region plain, Consumer<Brush> shape) {
        shape.accept(new Brush(new Quads(texture, size, high, false), plain));
        return this;
    }

    Thumbnail glow(int[] texture, int size, int high, Region plain, Consumer<Brush> shape) {
        shape.accept(new Brush(new Quads(texture, size, high, true), plain));
        return this;
    }

    /** Smooth ARGB pixels at the size asked for. */
    public int[] pixels() {
        int w = width / FINE;
        int h = height / FINE;
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double r = 0;
                double g = 0;
                double b = 0;
                double a = 0;
                for (int i = 0; i < FINE * FINE; i++) {
                    int at = (y * FINE + i / FINE) * width + x * FINE + i % FINE;
                    r += Math.min(1, red[at]);
                    g += Math.min(1, green[at]);
                    b += Math.min(1, blue[at]);
                    a += Math.min(1, cover[at]);
                }
                double alpha = Math.min(1, a / (FINE * FINE));
                if (alpha > 0.004) {
                    double k = 255 / (alpha * FINE * FINE);
                    out[y * w + x] = (int) Math.round(alpha * 255) << 24 | channel(r * k) << 16 | channel(g * k) << 8
                            | channel(b * k);
                }
            }
        }
        return out;
    }

    private static int channel(double value) {
        return Math.clamp(Math.round(value), 0, 255);
    }

    private final class Quads implements Brush.Sink {
        private final int[] texture;
        private final int size;
        private final int high;
        private final boolean glow;
        private final double[][] corner = new double[4][];
        private int next;
        private boolean round;

        /** high is the height of the whole texture, even if its last rows are missing because they are empty. */
        Quads(int[] texture, int size, int high, boolean glow) {
            this.texture = texture;
            this.size = size;
            this.high = high;
            this.glow = glow;
        }

        @Override
        public void vertex(double x, double y, double z, float u, float v, int argb, double nx, double ny, double nz) {
            double rz = nx * turn[1] + nz * turn[0];
            double[] to = {nx * turn[0] - nz * turn[1], ny * turn[2] - rz * turn[3], ny * turn[3] + rz * turn[2]};
            round = true;
            vertex(x, y, z, u, v, argb, to);
        }

        @Override
        public void vertex(double x, double y, double z, float u, float v, int argb) {
            vertex(x, y, z, u, v, argb, null);
        }

        private void vertex(double x, double y, double z, float u, float v, int argb, double[] n) {
            double rx = x * turn[0] - z * turn[1];
            double rz = x * turn[1] + z * turn[0];
            double ry = y * turn[2] - rz * turn[3];
            double far = y * turn[3] + rz * turn[2];
            corner[next++] = new double[] {(rx - middleX) * scale + width / 2.0, (ry - middleY) * scale + height / 2.0,
                far * scale, u * size, v * high, argb >>> 24, argb >> 16 & 255, argb >> 8 & 255, argb & 255,
                n == null ? 0 : n[0], n == null ? 0 : n[1], n == null ? 0 : n[2]};
            if (next == 4) {
                next = 0;
                light();
                round = false;
                triangle(corner[0], corner[1], corner[2]);
                triangle(corner[2], corner[3], corner[0]);
            }
        }

        /** Leaves the light at each corner in the place of its direction. */
        private void light() {
            double ax = corner[2][0] - corner[0][0];
            double ay = corner[2][1] - corner[0][1];
            double az = corner[2][2] - corner[0][2];
            double bx = corner[3][0] - corner[1][0];
            double by = corner[3][1] - corner[1][1];
            double bz = corner[3][2] - corner[1][2];
            double nx = ay * bz - az * by;
            double ny = az * bx - ax * bz;
            double nz = ax * by - ay * bx;
            double length = Math.max(1e-9, Math.sqrt(nx * nx + ny * ny + nz * nz));
            // Always lit from the viewer's side, a little from the upper left.
            double side = nz > 0 ? -1 : 1;
            for (double[] c : corner) {
                double toward = round ? c[9] * -0.35 + c[10] * -0.6 + c[11] * -0.72 : (nx * -0.35 + ny * -0.6 + nz * -0.72) / length;
                c[9] = glow ? 1 : 0.5 + 0.55 * Math.max(0, side * toward);
            }
        }

        private void triangle(double[] a, double[] b, double[] c) {
            double area = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]);
            if (Math.abs(area) < 1e-9) {
                return;
            }
            int x0 = (int) Math.max(0, Math.floor(Math.min(a[0], Math.min(b[0], c[0]))));
            int x1 = (int) Math.min(width - 1, Math.ceil(Math.max(a[0], Math.max(b[0], c[0]))));
            int y0 = (int) Math.max(0, Math.floor(Math.min(a[1], Math.min(b[1], c[1]))));
            int y1 = (int) Math.min(height - 1, Math.ceil(Math.max(a[1], Math.max(b[1], c[1]))));
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    double px = x + 0.5;
                    double py = y + 0.5;
                    double wb = ((px - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (py - a[1])) / area;
                    double wc = ((b[0] - a[0]) * (py - a[1]) - (px - a[0]) * (b[1] - a[1])) / area;
                    double wa = 1 - wb - wc;
                    if (wa < 0 || wb < 0 || wc < 0) {
                        continue;
                    }
                    int at = y * width + x;
                    double far = a[2] * wa + b[2] * wb + c[2] * wc;
                    if (far > depth[at] + 0.4) {
                        continue;
                    }
                    int tx = Math.clamp((int) (a[3] * wa + b[3] * wb + c[3] * wc), 0, size - 1);
                    int ty = Math.clamp((int) (a[4] * wa + b[4] * wb + c[4] * wc), 0, high - 1);
                    int texel = texture[ty * size + tx];
                    double alpha = (a[5] * wa + b[5] * wb + c[5] * wc) / 255 * (texel >>> 24) / 255;
                    if (alpha < 0.02) {
                        continue;
                    }
                    double light = a[9] * wa + b[9] * wb + c[9] * wc;
                    double r = (a[6] * wa + b[6] * wb + c[6] * wc) / 255 * (texel >> 16 & 255) / 255 * light;
                    double g = (a[7] * wa + b[7] * wb + c[7] * wc) / 255 * (texel >> 8 & 255) / 255 * light;
                    double l = (a[8] * wa + b[8] * wb + c[8] * wc) / 255 * (texel & 255) / 255 * light;
                    double keep = glow ? 1 : 1 - alpha;
                    red[at] = (float) (red[at] * keep + r * alpha);
                    green[at] = (float) (green[at] * keep + g * alpha);
                    blue[at] = (float) (blue[at] * keep + l * alpha);
                    cover[at] = (float) (glow ? Math.min(1, cover[at] + Math.max(r, Math.max(g, l)) * alpha)
                            : cover[at] * keep + alpha);
                    if (!glow && alpha > 0.5) {
                        depth[at] = (float) far;
                    }
                }
            }
        }
    }
}
