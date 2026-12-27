package com.vinixy.vista.fabric;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** One side of an item. This version of the game keeps its corners as one row of numbers, eight for each corner. */
final class Quads {
    private static final int CORNER = 8;
    private static final int COLOR = 3;
    private static final int U = 4;
    private static final int V = 5;

    private Quads() {
    }

    static BakedQuad of(Vector3fc a, Vector3fc b, Vector3fc c, Vector3fc d, long uvA, long uvB, long uvC, long uvD, int tint,
                        Direction side, TextureAtlasSprite sprite, boolean shade, int light) {
        int[] all = new int[4 * CORNER];
        corner(all, 0, a, uvA);
        corner(all, 1, b, uvB);
        corner(all, 2, c, uvC);
        corner(all, 3, d, uvD);
        return new BakedQuad(all, tint, side, sprite, shade, light);
    }

    private static void corner(int[] all, int k, Vector3fc at, long uv) {
        int from = k * CORNER;
        all[from] = Float.floatToRawIntBits(at.x());
        all[from + 1] = Float.floatToRawIntBits(at.y());
        all[from + 2] = Float.floatToRawIntBits(at.z());
        all[from + COLOR] = -1;
        all[from + U] = Float.floatToRawIntBits(unpackU(uv));
        all[from + V] = Float.floatToRawIntBits(unpackV(uv));
    }

    static Vector3f position(BakedQuad q, int k) {
        int[] all = q.vertices();
        return new Vector3f(Float.intBitsToFloat(all[k * CORNER]), Float.intBitsToFloat(all[k * CORNER + 1]),
                Float.intBitsToFloat(all[k * CORNER + 2]));
    }

    static long packedUV(BakedQuad q, int k) {
        int[] all = q.vertices();
        return pack(Float.intBitsToFloat(all[k * CORNER + U]), Float.intBitsToFloat(all[k * CORNER + V]));
    }

    static long pack(float u, float v) {
        return (long) Float.floatToRawIntBits(u) << 32 | Float.floatToRawIntBits(v) & 0xFFFFFFFFL;
    }

    static float unpackU(long uv) {
        return Float.intBitsToFloat((int) (uv >> 32));
    }

    static float unpackV(long uv) {
        return Float.intBitsToFloat((int) uv);
    }
}
