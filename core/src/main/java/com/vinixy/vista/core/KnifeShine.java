package com.vinixy.vista.core;

/** What polished steel throws back: a small picture of bright windows and a dark room, looked up by direction. */
public final class KnifeShine {
    public static final int SIZE = 64;
    /** Where the picture is brightest. */
    public static final float BRIGHT_U = 0.5F;
    public static final float BRIGHT_V = 0.267F;
    /** How much of the world fits on a blade: more than in a flat mirror, so that it can be made out. */
    private static final float WIDE = 2.4F;

    private KnifeShine() {
    }

    /** Light only: how strong it is in each direction is in its alpha. */
    public static int[] pixels() {
        int[] out = new int[SIZE * SIZE];
        for (int i = 0; i < out.length; i++) {
            double x = (i % SIZE + 0.5) / SIZE * 2 - 1;
            double y = 1 - (i / SIZE + 0.5) / SIZE * 2;
            // Slanted bands, a wide soft one with a thin one next to it, and a weak glow from the ground.
            double at = y * 0.9 + x * 0.42;
            double light = 0.62 * bell((at - 0.42) / 0.17) + 0.3 * bell((at - 0.08) / 0.05) + 0.16 * bell((at + 0.62) / 0.2);
            light += 0.12 * KnifeModel.soft((at + 0.1) / 1.2);
            boolean low = at < -0.2;
            out[i] = (int) (Math.clamp(light, 0, 1) * 255) << 24 | (low ? 0xCFE0D0 : 0xF4F7FF);
        }
        return out;
    }

    private static double bell(double t) {
        return Math.exp(-t * t);
    }

    /** Where in that picture a point of a surface looks. Both are given as seen from the eye. */
    public static void place(float x, float y, float z, float nx, float ny, float nz, float[] uv) {
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        float dot = 2 * (x * nx + y * ny + z * nz) / l;
        float rx = x / l - dot * nx;
        float ry = y / l - dot * ny;
        float rz = z / l - dot * nz + 1;
        float m = (float) Math.sqrt(rx * rx + ry * ry + rz * rz) * 2;
        uv[0] = m < 1e-4F ? 0.5F : rx / m + 0.5F;
        uv[1] = m < 1e-4F ? 0.5F : 0.5F - ry / m;
    }

    /** How bright the sun is on a surface, from 0 to 1. to is the way to the sun, everything else is seen from the eye. */
    public static float sun(float x, float y, float z, float nx, float ny, float nz, float toX, float toY, float toZ) {
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        float dot = 2 * (x * nx + y * ny + z * nz) / l;
        float spot = Math.max(0, (x / l - dot * nx) * toX + (y / l - dot * ny) * toY + (z / l - dot * nz) * toZ);
        float wide = spot * spot * spot;
        wide *= wide * wide;
        return 0.35F * wide + 0.65F * wide * wide * wide * wide;
    }

    /**
     * Like {@link #place}, but for the finished picture of the world, which stands on its head like everything the graphics card has
     * drawn. What is behind the player is not in it, so steel shows what is in front.
     *
     * @return how much the surface is seen from the side, from 0 to 1: that is where everything reflects most
     */
    public static float world(float x, float y, float z, float nx, float ny, float nz, float[] uv) {
        place(x, y, z, nx, ny, nz, uv);
        uv[0] = 0.5F + (uv[0] - 0.5F) * WIDE;
        uv[1] = 0.5F - (uv[1] - 0.5F) * WIDE;
        float side = 1 - Math.min(1, Math.abs(x * nx + y * ny + z * nz) / (float) Math.sqrt(x * x + y * y + z * z));
        return side * side * side;
    }
}
