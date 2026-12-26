package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Hands a corner of a quad to the game. Everything at once is the quickest way. */
final class Corner {
    private Corner() {
    }

    static void put(VertexConsumer out, float x, float y, float z, int color, float u, float v, int light, float nx, float ny,
                    float nz) {
        out.addVertex(x, y, z, color, u, v, OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
    }
}
