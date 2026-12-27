package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Since 1.21.9 the game turns the light around for a side that is seen from behind. Before, the inside of a sleeve and the
 * far side of a feather are as dark or bright as their front. This turns it for them, one quad after the other.
 */
final class OldSides implements VertexConsumer {
    /** Four times x, y, z, u, v and the direction the surface faces there. */
    private static final int STEP = 8;

    private final VertexConsumer out;
    /** In the interface things come closer along z. The world is drawn around the eye, so there the way to a thing is its place. */
    private final boolean picture;
    private final float[] at = new float[STEP * 4];
    private final int[] color = new int[4];
    private int light;
    private int corner;

    private OldSides(VertexConsumer out, boolean picture) {
        this.out = out;
        this.picture = picture;
    }

    static SubmitNodeCollector.CustomGeometryRenderer lit(SubmitNodeCollector.CustomGeometryRenderer shape, boolean picture) {
        return (pose, out) -> shape.render(pose, new OldSides(out, picture));
    }

    @Override
    public void addVertex(float x, float y, float z, int argb, float u, float v, int overlay, int light, float nx, float ny,
                          float nz) {
        addVertex(x, y, z).setColor(argb).setUv(u, v).setLight(light).setNormal(nx, ny, nz);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        int i = corner * STEP;
        at[i] = x;
        at[i + 1] = y;
        at[i + 2] = z;
        return this;
    }

    @Override
    public VertexConsumer setColor(int argb) {
        color[corner] = argb;
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        return setColor(alpha << 24 | red << 16 | green << 8 | blue);
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        at[corner * STEP + 3] = u;
        at[corner * STEP + 4] = v;
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int block, int sky) {
        light = sky << 16 | block;
        return this;
    }

    /** Comes last for every corner. */
    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        int i = corner * STEP + 5;
        at[i] = x;
        at[i + 1] = y;
        at[i + 2] = z;
        if (++corner == 4) {
            corner = 0;
            float side = side();
            for (int c = 0; c < STEP * 4; c += STEP) {
                Corner.put(out, at[c], at[c + 1], at[c + 2], color[c / STEP], at[c + 3], at[c + 4], light, at[c + 5] * side,
                        at[c + 6] * side, at[c + 7] * side);
            }
        }
        return this;
    }

    /** 1 when the eye sees the front of the quad, or -1. */
    private float side() {
        int b = STEP;
        int c = STEP * 2;
        int d = STEP * 3;
        float ax = at[c] - at[0];
        float ay = at[c + 1] - at[1];
        float az = at[c + 2] - at[2];
        float bx = at[d] - at[b];
        float by = at[d + 1] - at[b + 1];
        float bz = at[d + 2] - at[b + 2];
        float x = ay * bz - az * by;
        float y = az * bx - ax * bz;
        float z = ax * by - ay * bx;
        // Pictures and mirrored shapes go around the other way, so the front is where the light says it is.
        float front = x * (at[5] + at[b + 5] + at[c + 5] + at[d + 5]) + y * (at[6] + at[b + 6] + at[c + 6] + at[d + 6])
                + z * (at[7] + at[b + 7] + at[c + 7] + at[d + 7]);
        float away = picture ? -z : x * at[0] + y * at[1] + z * at[2];
        return front * away > 0 ? -1 : 1;
    }
}
