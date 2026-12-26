package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;

/** The finished world as a texture, for steel that reflects it. */
final class MirrorTexture extends AbstractTexture {
    static final Identifier ID = VistaClient.id("weapon/world");
    /** The same for what the player wears: softer, and without the player. */
    static final Identifier WORN = VistaClient.id("outfit/world");

    MirrorTexture(RenderTarget world) {
        texture = world.getColorTexture();
        textureView = world.getColorTextureView();
        sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
    }

    @Override
    public void close() {
        // The picture belongs to GlossPass, which throws it away itself.
    }
}
