package com.vinixy.vista.fabric;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.vinixy.vista.core.Atlas;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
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
    private static final RenderPipeline LIGHT = glowing("light", new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE,
            BlendFactor.ZERO, BlendFactor.ONE));
    /** The world on polished steel: it covers what is below it, whatever the light around it. */
    private static final RenderPipeline REFLECTION = glowing("mirror", BlendFunction.TRANSLUCENT);
    static final RenderType MIRROR = mirror("vista_mirror", MirrorTexture.ID);
    /** The same on what the player wears. */
    static final RenderType WORN = mirror("vista_worn_mirror", MirrorTexture.WORN);

    private static final Map<Identifier, RenderType> LIGHTS = new HashMap<>();

    private VistaTexture() {
    }

    /** As bright in the dark as by day, seen from both sides, and not in the way of what is drawn later. */
    private static RenderPipeline glowing(String name, BlendFunction blend) {
        return RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withLocation(VistaClient.id("pipeline/" + name))
                .withVertexShader("core/entity")
                .withFragmentShader("core/entity")
                .withShaderDefine("EMISSIVE")
                .withShaderDefine("NO_OVERLAY")
                .withShaderDefine("NO_CARDINAL_LIGHTING")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withColorTargetState(new ColorTargetState(blend))
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                .withCull(false)
                .build());
    }

    private static RenderType mirror(String name, Identifier world) {
        return RenderType.create(name, RenderSetup.builder(REFLECTION)
                .withTexture("Sampler0", world)
                .createRenderSetup());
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
}
