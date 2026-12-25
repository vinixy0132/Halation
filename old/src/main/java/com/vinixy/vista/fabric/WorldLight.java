package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.vinixy.vista.core.WorldTheme;
import java.util.OptionalInt;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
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
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(VistaClient.id("pipeline/light"))
            .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
            .withFragmentShader(VistaClient.id("core/light"))
            .withBlend(new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ZERO, SourceFactor.ZERO, DestFactor.ONE))
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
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
        if (!RenderSystem.getDevice().precompilePipeline(PIPELINE).isValid()) {
            return;
        }
        Vector3f lamps = WorldLook.white().lerp(tint, LAMPS);
        var values = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), new Vector4f(tint, open), lamps,
                new Matrix4f());
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
                .createRenderPass(() -> "Vista light", table, OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", values);
            pass.draw(0, 3);
        }
    }
}
