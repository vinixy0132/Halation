package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Hands a corner of a quad to the game. Everything at once is the quickest way, but VulkanMod swaps red and blue then. */
final class Corner {
    private static final boolean IN_PARTS = FabricLoader.getInstance().isModLoaded("vulkanmod");

    private Corner() {
    }

    static void put(VertexConsumer out, float x, float y, float z, int color, float u, float v, int light, float nx, float ny,
                    float nz) {
        if (IN_PARTS) {
            out.addVertex(x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(nx, ny, nz);
        } else {
            out.addVertex(x, y, z, color, u, v, OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
        }
    }
}
