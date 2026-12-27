package com.vinixy.vista.fabric.gl;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class RenderPipelines {
    /** Both draw with a shader the game has already, only mixed differently. */
    public static final RenderPipeline.Snippet MATRICES_COLOR_FOG_LIGHT_DIR_SNIPPET = game("core/rendertype_eyes", DefaultVertexFormat.NEW_ENTITY);
    public static final RenderPipeline.Snippet GUI_TEXTURED_SNIPPET = game("core/position_tex_color", DefaultVertexFormat.POSITION_TEX_COLOR);

    private RenderPipelines() {
    }

    private static RenderPipeline.Snippet game(String shader, VertexFormat format) {
        return new RenderPipeline.Snippet(ResourceLocation.withDefaultNamespace(shader), format, List.of());
    }

    public static RenderPipeline register(RenderPipeline pipeline) {
        return pipeline;
    }
}
