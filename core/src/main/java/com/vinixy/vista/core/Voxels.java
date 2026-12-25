package com.vinixy.vista.core;

import java.util.Arrays;

/** A model made of small cubes. Only the sides you can see are kept. */
final class Voxels {
    /** Decides the colour of the cube at a place; 0 leaves it empty. */
    interface Fill {
        int at(double x, double y, double z);
    }

    /** Moves a corner while the model is drawn. */
    interface Bend {
        void at(double[] point);
    }

    /** Changes a side's colour while the model is drawn, for lights that wander over it. */
    interface Light {
        int at(int argb, double x, double y, double z);
    }

    static final double UNIT = 1 / 32.0;
    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private float[] corners = new float[1200];
    private int[] colors = new int[100];
    private int count;

    /** Looks at every cube of a box given in cubes, and colours it by the middle of the cube, also in cubes. */
    static Voxels of(int x0, int y0, int z0, int x1, int y1, int z1, Fill fill) {
        int w = x1 - x0;
        int h = y1 - y0;
        int d = z1 - z0;
        int[] grid = new int[w * h * d];
        for (int i = 0; i < grid.length; i++) {
            grid[i] = fill.at(x0 + i % w + 0.5, y0 + i / w % h + 0.5, z0 + i / (w * h) + 0.5);
        }
        Voxels out = new Voxels();
        for (int i = 0; i < grid.length; i++) {
            if (grid[i] >>> 24 == 0) {
                continue;
            }
            int x = i % w;
            int y = i / w % h;
            int z = i / (w * h);
            for (int[] s : SIDES) {
                int nx = x + s[0];
                int ny = y + s[1];
                int nz = z + s[2];
                boolean open = nx < 0 || ny < 0 || nz < 0 || nx >= w || ny >= h || nz >= d
                        || grid[(nz * h + ny) * w + nx] >>> 24 == 0;
                if (open) {
                    out.side(x0 + x, y0 + y, z0 + z, s, grid[i]);
                }
            }
        }
        return out;
    }

    private void side(int x, int y, int z, int[] s, int argb) {
        if (count == colors.length) {
            colors = Arrays.copyOf(colors, count * 2);
            corners = Arrays.copyOf(corners, count * 24);
        }
        colors[count] = argb;
        for (int c = 0; c < 4; c++) {
            int a = c == 1 || c == 2 ? 1 : 0;
            int b = c >= 2 ? 1 : 0;
            int px = s[0] != 0 ? (s[0] > 0 ? 1 : 0) : a;
            int py = s[1] != 0 ? (s[1] > 0 ? 1 : 0) : s[0] != 0 ? a : b;
            int pz = s[2] != 0 ? (s[2] > 0 ? 1 : 0) : b;
            int at = count * 12 + c * 3;
            corners[at] = (float) ((x + px) * UNIT);
            corners[at + 1] = (float) ((y + py) * UNIT);
            corners[at + 2] = (float) ((z + pz) * UNIT);
        }
        count++;
    }

    int sides() {
        return count;
    }

    void draw(Brush brush, Bend bend) {
        draw(brush, bend, null);
    }

    void draw(Brush brush, Bend bend, Light light) {
        double[] p = new double[3];
        for (int i = 0; i < count; i++) {
            int color = colors[i];
            if (light != null) {
                color = light.at(color, corners[i * 12], corners[i * 12 + 1], corners[i * 12 + 2]);
                if (color >>> 24 < 3) {
                    continue;
                }
            }
            for (int c = 0; c < 4; c++) {
                int at = i * 12 + c * 3;
                p[0] = corners[at];
                p[1] = corners[at + 1];
                p[2] = corners[at + 2];
                if (bend != null) {
                    bend.at(p);
                }
                brush.point(Outfit.WHITE, p[0], p[1], p[2], 0.5, 0.5, color);
            }
        }
    }

    /** A cube's colour with a little grain, so flat areas look worked on. */
    static int grain(int[] ramp, double tone, double x, double y, double z, double amount) {
        double n = Noise.at((int) Math.floor(x) * 73 + (int) Math.floor(y) * 179 + (int) Math.floor(z) * 283, 420) - 0.5;
        return Pix.tone(ramp, tone + n * amount);
    }
}
