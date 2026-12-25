package com.vinixy.vista.core;

/** What polished steel throws back: a small picture of bright windows and a dark room, looked up by direction. */
public final class KnifeShine {
    public static final int SIZE = 64;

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
}
