package com.vinixy.vista.fabric;

import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.vinixy.vista.core.Atlas;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

/** Puts the generated atlas on the graphics card and has the material for things made of light. */
public final class VistaTexture {
    public static final Identifier ID = VistaClient.id("atlas");

    /**
     * Adds its colour to what is behind it, whatever the light around it. The game's own material for glowing eyes
     * covers what is behind it instead, which turns every glow into a pale disc.
     */
    private static final RenderPipeline LIGHT = RenderPipelines.register(RenderPipeline
            .builder(RenderPipelines.ENTITY_NO_LIGHTMAP_SNIPPET, RenderPipelines.EYES_SNIPPET)
            .withLocation(VistaClient.id("pipeline/light"))
            .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE,
                    BlendFactor.ZERO, BlendFactor.ONE)))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .withCull(false)
            .build());
    /** The same for the game's "improved transparency", which paints everything see-through in several steps. */
    private static final OitPipelineSet LIGHT_IN_STEPS = RenderPipelines.register(OitPipelineSet.builder("vista_light",
            RenderPipeline.builder(RenderPipelines.OIT_ENTITY_SNIPPET, RenderPipelines.EYES_SNIPPET)
                    .withShaderDefine("OIT_ADDITIVE")
                    .withCull(false)).build());

    /** The world on polished steel: it covers what is below it, whatever the light around it. */
    private static final RenderPipeline REFLECTION = RenderPipelines.register(RenderPipeline
            .builder(RenderPipelines.ENTITY_NO_LIGHTMAP_SNIPPET, RenderPipelines.EYES_SNIPPET)
            .withLocation(VistaClient.id("pipeline/mirror"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .withCull(false)
            .build());
    private static final OitPipelineSet REFLECTION_IN_STEPS = RenderPipelines.register(OitPipelineSet.builder("vista_mirror",
            RenderPipeline.builder(RenderPipelines.OIT_ENTITY_SNIPPET, RenderPipelines.EYES_SNIPPET)
                    .withCull(false)).build());
    static final RenderType MIRROR = mirror("vista_mirror", MirrorTexture.ID);
    /** The same on what the player wears. */
    static final RenderType WORN = mirror("vista_worn_mirror", MirrorTexture.WORN);

    private static final Map<Identifier, RenderType> LIGHTS = new HashMap<>();

    private VistaTexture() {
    }

    private static RenderType mirror(String name, Identifier world) {
        return RenderType.create(name, RenderSetup.builder(REFLECTION)
                .setOitPipelines(REFLECTION_IN_STEPS)
                .withTexture("Sampler0", world)
                .createRenderSetup());
    }

    static void upload() {
        Pictures.upload(ID, Atlas.pixels(), Atlas.SIZE, Atlas.SIZE, true);
    }

    /** Light in the shape of a texture. */
    static RenderType light(Identifier texture) {
        return LIGHTS.computeIfAbsent(texture, id -> RenderType.create("vista_light", RenderSetup.builder(LIGHT)
                .setOitPipelines(LIGHT_IN_STEPS)
                .withTexture("Sampler0", id)
                .createRenderSetup()));
    }
}
