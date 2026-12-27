package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;

/** What the newer game does with the graphics card by itself. */
final class Card {
    private Card() {
    }

    /** Says how the depth of the finished world is stored, which depends on the graphics card. */
    static RenderPipeline.Builder pipeline() {
        RenderPipeline.Builder pipeline = RenderPipeline.builder();
        return RenderSystem.getDevice().getDeviceInfo().isZZeroToOne()
                ? pipeline.withShaderDefine("RENDERPEARL_DEPTH_IS_ZERO_TO_ONE") : pipeline;
    }

    /** The same again, or null if the graphics driver does not like it. The game keeps the answer. */
    static RenderPipeline ready(RenderPipeline pipeline) {
        return RenderSystem.getDevice().precompilePipeline(pipeline).isValid() ? pipeline : null;
    }

    static void copy(RenderTarget from, RenderTarget to) {
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(from.getColorTexture(), to.getColorTexture(),
                0, 0, 0, 0, 0, from.width, from.height);
    }
}
