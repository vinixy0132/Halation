package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Hands the picture to the shaders for motion blur and for hands of glass. */
public final class ViewPass {
    private static final RenderPipeline BLUR = pipeline("blur", ColorTargetState.DEFAULT);
    private static final RenderPipeline GLASS = pipeline("glass", new ColorTargetState(BlendFunction.TRANSLUCENT));

    /** The picture before a shader changes it. */
    private static RenderTarget copy;
    private static boolean kept;
    private static boolean broken;

    private ViewPass() {
    }

    static boolean broken() {
        return broken;
    }

    static boolean kept() {
        return kept;
    }

    private static RenderTarget screen() {
        return Minecraft.getInstance().gameRenderer.mainRenderTarget();
    }

    private static void copy() {
        RenderTarget screen = screen();
        if (copy == null) {
            copy = new TextureTarget("Vista view", screen.width, screen.height, screen.getColorTexture().getFormat(), null);
        } else if (copy.width != screen.width || copy.height != screen.height) {
            copy.resize(screen.width, screen.height);
        }
        copy.copyColorFrom(screen);
    }

    /** Keeps the world as it is before the hands are drawn. */
    static void keep() {
        copy();
        kept = true;
    }

    static void blur(Matrix4f view, Vector4f strengths, Vector3f player, Matrix4f before) {
        copy();
        draw(BLUR, screen().getDepthTextureView(), view, strengths, player, before);
    }

    public static void glass(GpuTextureView depth) {
        kept = false;
        draw(GLASS, depth, new Matrix4f(), ViewMotion.glassColors(), new Vector3f(), new Matrix4f());
    }

    private static void draw(RenderPipeline which, GpuTextureView depth, Matrix4f view, Vector4f color, Vector3f offset,
                             Matrix4f more) {
        CompiledRenderPipeline pipeline = depth == null ? null : RenderSystem.getCompiledPipelineNullable(which);
        if (pipeline == null) {
            broken = true;
            VistaClient.LOGGER.error("The graphics driver does not accept motion blur and hands of glass, so they stay off");
            return;
        }
        var values = RenderSystem.getDynamicUniforms().writeTransform(view, color, offset, more);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista view",
                screen().getColorTextureView(), Optional.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("Sampler0", copy.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.setUniform("Sampler1", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.setUniform("DynamicTransforms", values);
            pass.draw(3, 1, 0, 0);
        }
    }

    private static RenderPipeline pipeline(String name, ColorTargetState target) {
        return RenderPipeline.builder()
                .withLocation(VistaClient.id("pipeline/" + name))
                .withVertexShader(VistaClient.id("core/gloss"))
                .withFragmentShader(VistaClient.id("core/" + name))
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayout.builder().withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("Sampler1", UniformType.COMBINED_IMAGE_SAMPLER).build())
                .withColorTargetState(target)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(false)
                .build();
    }
}
