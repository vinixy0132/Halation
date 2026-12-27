package com.vinixy.vista.fabric;

import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.vinixy.vista.core.Atlas;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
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
    private static final EntityRenderPipelineVariant LIGHT = glowing("vista_light",
            new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE), true);
    /** The world on polished steel: it covers what is below it, whatever the light around it. */
    private static final EntityRenderPipelineVariant REFLECTION = glowing("vista_mirror", BlendFunction.TRANSLUCENT, false);
    static final RenderType MIRROR = type("vista_mirror", REFLECTION, MirrorTexture.ID);
    /** The same on what the player wears. */
    static final RenderType WORN = type("vista_worn_mirror", REFLECTION, MirrorTexture.WORN);

    private static final Map<Identifier, RenderType> LIGHTS = new HashMap<>();

    private VistaTexture() {
    }

    /** As bright in the dark as by day, seen from both sides, and not in the way of what is drawn later. */
    private static EntityRenderPipelineVariant glowing(String name, BlendFunction blend, boolean additive) {
        return new EntityRenderPipelineVariant(name, new ColorTargetState(blend),
                new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false), EntityRenderPipelineVariant.Lighting.NONE,
                true, false, true, false, false, true, false, false, additive);
    }

    /** stage says which step it is with the game's "improved transparency", which paints everything see-through in several. */
    private static RenderType type(String name, EntityRenderPipelineVariant material, Identifier texture) {
        return RenderType.create(name, RenderSetup.builder(stage ->
                        RenderPipelines.entity(new RenderPipelines.EntityParameters(material, stage)))
                .withTexture("Sampler0", texture)
                .createRenderSetup());
    }

    static void upload() {
        Pictures.upload(ID, Atlas.pixels(), Atlas.SIZE, Atlas.SIZE, true);
    }

    /** Light in the shape of a texture. */
    static RenderType light(Identifier texture) {
        return LIGHTS.computeIfAbsent(texture, id -> type("vista_light", LIGHT, id));
    }
}
