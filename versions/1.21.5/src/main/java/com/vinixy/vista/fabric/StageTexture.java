package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;

/** A picture that is drawn into first and shown in a menu afterwards. */
final class StageTexture extends AbstractTexture {
    final RenderType type;
    private RenderTarget picture;

    StageTexture(String name) {
        ResourceLocation id = VistaClient.id(name);
        Minecraft.getInstance().getTextureManager().register(id, this);
        type = RenderSetup.create("vista_stage", RenderSetup.builder(MenuScene.SHOWN).withTexture("Sampler0", id).createRenderSetup());
    }

    RenderTarget fitting(int width, int height) {
        if (picture == null) {
            picture = new TextureTarget("Vista stage", width, height, true);
        } else if (picture.width != width || picture.height != height) {
            picture.resize(width, height);
        }
        texture = picture.getColorTexture();
        return picture;
    }

    @Override
    public void close() {
        if (picture != null) {
            picture.destroyBuffers();
            picture = null;
            texture = null;
        }
    }
}
