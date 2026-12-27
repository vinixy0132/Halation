package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;

/** The finished world as a texture, for steel that reflects it. */
record MirrorTexture(GpuTextureView textureView, GpuSampler sampler) implements TextureHandle {
    static final Identifier ID = VistaClient.id("weapon/world");
    /** The same for what the player wears: softer, and without the player. */
    static final Identifier WORN = VistaClient.id("outfit/world");

    /** The picture belongs to GlossPass, which throws it away itself. */
    static ExternalTextureProvider of(RenderTarget world) {
        return new ExternalTextureProvider(new MirrorTexture(world.getColorTextureView(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)), (id, folder) -> {
                });
    }
}
