package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.vinixy.vista.core.Atlas;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Puts the generated atlas on the graphics card and has the material for things made of light. */
public final class VistaTexture {
    public static final Identifier ID = VistaClient.id("atlas");

    /**
     * Adds its colour to what is behind it, whatever the light around it. The game's own material for glowing eyes
     * covers what is behind it instead, which turns every glow into a pale disc.
     */
    private static final RenderPipeline LIGHT = RenderPipelines.register(RenderPipeline
            .builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(VistaClient.id("pipeline/light"))
            .withVertexShader("core/entity")
            .withFragmentShader("core/entity")
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE, SourceFactor.ZERO, DestFactor.ONE)))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            .build());

    /** The world on polished steel: it covers what is below it, whatever the light around it. */
    private static final RenderPipeline REFLECTION = RenderPipelines.register(RenderPipeline
            .builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(VistaClient.id("pipeline/mirror"))
            .withVertexShader("core/entity")
            .withFragmentShader("core/entity")
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            .build());
    static final RenderType MIRROR = mirror("vista_mirror", MirrorTexture.ID);
    /** The same on what the player wears. */
    static final RenderType WORN = mirror("vista_worn_mirror", MirrorTexture.WORN);

    private static final Map<Identifier, RenderType> LIGHTS = new HashMap<>();

    private VistaTexture() {
    }

    private static RenderType mirror(String name, Identifier world) {
        return RenderType.create(name, RenderSetup.builder(REFLECTION).withTexture("Sampler0", world).createRenderSetup());
    }

    static void upload() {
        Pictures.upload(ID, Atlas.pixels(), Atlas.SIZE, Atlas.SIZE, true);
    }

    /** Light in the shape of a texture. */
    static RenderType light(Identifier texture) {
        return LIGHTS.computeIfAbsent(texture, id -> RenderType.create("vista_light", RenderSetup.builder(LIGHT)
                .withTexture("Sampler0", id)
                .createRenderSetup()));
    }

    /** Solid things are drawn first, then what glitters or is mirrored on them, then what can be seen through, then light. */
    static OrderedSubmitNodeCollector queue(SubmitNodeCollector collector, RenderType type) {
        return collector.order(LIGHTS.containsValue(type) ? 3 : type.sortOnUpload() ? 2
                : type == RenderTypes.entityGlint() || type == MIRROR || type == WORN ? 1 : 0);
    }
}
