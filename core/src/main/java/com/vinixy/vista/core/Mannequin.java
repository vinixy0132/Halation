package com.vinixy.vista.core;

/** The player's body as the game builds it: six boxes and where each of their sides lies on a skin. */
public final class Mannequin {
    /** Sizes and positions in skin pixels, 16 to a block. */
    record Part(int u, int v, int width, int height, int depth, int x, int y, int z) {
    }

    static final Part[] PARTS = {new Part(0, 0, 8, 8, 8, -4, -8, -4), new Part(16, 16, 8, 12, 4, -4, 0, -2),
        new Part(40, 16, 4, 12, 4, -8, 0, -2), new Part(32, 48, 4, 12, 4, 4, 0, -2),
        new Part(0, 16, 4, 12, 4, -4, 12, -2), new Part(16, 48, 4, 12, 4, 0, 12, -2)};

    private Mannequin() {
    }

    interface Side {
        /** A side's place on the skin, its first corner in space, and the steps along its width and height. */
        void accept(int part, int u, int v, int width, int height, double[] corner, double[] across, double[] down);
    }

    static void sides(Side out) {
        for (int i = 0; i < PARTS.length; i++) {
            Part p = PARTS[i];
            int w = p.width;
            int h = p.height;
            int d = p.depth;
            double x = p.x;
            double y = p.y;
            double z = p.z;
            double[] down = {0, 1, 0};
            out.accept(i, p.u + d, p.v + d, w, h, new double[] {x, y, z}, new double[] {1, 0, 0}, down);
            out.accept(i, p.u, p.v + d, d, h, new double[] {x, y, z + d}, new double[] {0, 0, -1}, down);
            out.accept(i, p.u + d + w, p.v + d, d, h, new double[] {x + w, y, z}, new double[] {0, 0, 1}, down);
            out.accept(i, p.u + d * 2 + w, p.v + d, w, h, new double[] {x + w, y, z + d}, new double[] {-1, 0, 0}, down);
            out.accept(i, p.u + d, p.v, w, d, new double[] {x, y, z + d}, new double[] {1, 0, 0}, new double[] {0, 0, -1});
            out.accept(i, p.u + d + w, p.v, w, d, new double[] {x, y + h, z}, new double[] {1, 0, 0}, new double[] {0, 0, 1});
        }
    }

    /** Draws the body for pictures, with u and v going over the whole skin. */
    static void draw(Brush brush, int argb) {
        Region skin = new Region() {
            @Override
            public float u(double amount) {
                return (float) amount;
            }

            @Override
            public float v(double amount) {
                return (float) amount;
            }
        };
        sides((part, u, v, width, height, corner, across, down) -> {
            for (int c = 0; c < 4; c++) {
                int a = c == 1 || c == 2 ? width : 0;
                int b = c >= 2 ? height : 0;
                brush.point(skin, (corner[0] + across[0] * a + down[0] * b) / 16,
                        (corner[1] + across[1] * a + down[1] * b) / 16, (corner[2] + across[2] * a + down[2] * b) / 16,
                        (u + a) / 64.0, (v + b) / 64.0, argb);
            }
        });
    }
}
