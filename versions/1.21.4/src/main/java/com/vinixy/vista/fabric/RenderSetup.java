package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.vinixy.vista.fabric.gl.RenderPipeline;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.TriState;

/** A way to draw with one picture, written down like in newer versions of the game. */
public record RenderSetup(RenderPipeline pipeline, ResourceLocation picture) {
    private static final int MEMORY = 1536;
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
        RenderPipeline how = setup.pipeline;
        return RenderType.create(name, how.format(), how.mode(), MEMORY, RenderType.CompositeState.builder()
                .setShaderState(new RenderStateShard.ShaderStateShard(how.game()))
                .setTextureState(new RenderStateShard.TextureStateShard(setup.picture, TriState.DEFAULT, false))
                .setTransparencyState(new RenderStateShard.TransparencyStateShard(name, how::blend, () -> {
                    GlStateManager._disableBlend();
                    GlStateManager._blendFuncSeparate(770, 771, 1, 0);
                }))
                .setCullState(new RenderStateShard.CullStateShard(how.cull()))
                .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, how.depthWrite()))
                .createCompositeState(false));
    }

    /** The game's own lines as wide as wanted. */
    public static RenderType lines(float width) {
        return LINES.computeIfAbsent(width, w -> RenderType.create("vista_lines", DefaultVertexFormat.POSITION_COLOR_NORMAL,
                VertexFormat.Mode.LINES, MEMORY, RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_LINES_SHADER)
                        .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(w)))
                        .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setOutputState(RenderStateShard.ITEM_ENTITY_TARGET)
                        .setCullState(RenderStateShard.NO_CULL)
                        .createCompositeState(false)));
    }
}
