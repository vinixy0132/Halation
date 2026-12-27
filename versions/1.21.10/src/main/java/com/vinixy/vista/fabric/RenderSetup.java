package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** A way to draw with one picture, written down like in newer versions of the game. */
public record RenderSetup(RenderPipeline pipeline, ResourceLocation picture) {
    private static final Map<Float, RenderType> LINES = new HashMap<>();

    static RenderSetup builder(RenderPipeline pipeline) {
        return new RenderSetup(pipeline, null);
    }

    RenderSetup withTexture(String name, ResourceLocation id) {
        return new RenderSetup(pipeline, id);
    }

    RenderSetup createRenderSetup() {
        return this;
    }

    static RenderType create(String name, RenderSetup setup) {
        return RenderType.create(name, RenderType.TRANSIENT_BUFFER_SIZE, setup.pipeline,
                RenderType.CompositeState.builder()
                        .setTextureState(new RenderStateShard.TextureStateShard(setup.picture, false))
                        .createCompositeState(false));
    }

    /** The game's own lines as wide as wanted. */
    public static RenderType lines(float width) {
        return LINES.computeIfAbsent(width, w -> RenderType.create("vista_lines", RenderType.TRANSIENT_BUFFER_SIZE,
                RenderPipelines.LINES, RenderType.CompositeState.builder()
                        .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(w)))
                        .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                        .setOutputState(RenderStateShard.ITEM_ENTITY_TARGET)
                        .createCompositeState(false)));
    }
}
