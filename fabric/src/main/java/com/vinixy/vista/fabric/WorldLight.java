package com.vinixy.vista.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.vinixy.vista.core.WorldTheme;
import java.util.Optional;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Filters light through the theme's colour. The game first works out how bright everything is, brightness setting
 * included, and the result is only ever multiplied by something between 0 and 1. So no part of any light can get stronger.
 */
public final class WorldLight {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(VistaClient.id("pipeline/light"))
            .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
            .withFragmentShader(VistaClient.id("core/light"))
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ZERO,
                    BlendFactor.ZERO, BlendFactor.ONE)))
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .build();
    /** Lamps keep most of their own warmth, which makes them stand out against a tinted world. */
    private static final float LAMPS = 0.35F;

    private static final Vector3f tint = WorldLook.white();
    private static float open;

    private WorldLight() {
    }

    static void update(ClientLevel level, WorldTheme theme, float seconds) {
        Vector3f wanted = WorldLook.white();
        if (level != null && theme != WorldTheme.VANILLA) {
            boolean sky = level.dimensionType().skybox() == DimensionType.Skybox.OVERWORLD;
            wanted.lerp(SkyTones.color(theme.land.light()), sky ? 1 : 0.5F);
            open = sky ? 1 : 0;
        }
        tint.lerp(wanted, 1 - (float) Math.exp(-seconds * 6));
        if (tint.distance(wanted) < 0.002F) {
            tint.set(wanted);
        }
    }

    /** Right after the game has worked out its table of light colours. */
    public static void filter(GpuTextureView table) {
        if (tint.x == 1 && tint.y == 1 && tint.z == 1) {
            return;
        }
        CompiledRenderPipeline pipeline = RenderSystem.getCompiledPipelineNullable(PIPELINE);
        if (pipeline == null) {
            return;
        }
        Vector3f lamps = WorldLook.white().lerp(tint, LAMPS);
        // Some versions of the game want this written before the drawing begins.
        var values = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), new Vector4f(tint, open), lamps,
                new Matrix4f());
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
                .createRenderPass(() -> "Vista light", table, Optional.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("DynamicTransforms", values);
            pass.draw(3, 1, 0, 0);
        }
    }
}
