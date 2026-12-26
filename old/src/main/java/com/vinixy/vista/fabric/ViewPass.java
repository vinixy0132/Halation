package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Hands the picture to the shaders for motion blur and for hands of glass. */
public final class ViewPass {
    private static final RenderPipeline BLUR = pipeline("blur").withoutBlend().build();
    private static final RenderPipeline GLASS = pipeline("glass").withBlend(BlendFunction.TRANSLUCENT).build();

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

    private static void copy() {
        RenderTarget screen = Minecraft.getInstance().getMainRenderTarget();
        if (copy == null) {
            copy = new TextureTarget("Vista view", screen.width, screen.height, false);
        } else if (copy.width != screen.width || copy.height != screen.height) {
            copy.resize(screen.width, screen.height);
        }
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(screen.getColorTexture(), copy.getColorTexture(),
                0, 0, 0, 0, 0, screen.width, screen.height);
    }

    /** Keeps the world as it is before the hands are drawn. */
    static void keep() {
        copy();
        kept = true;
    }

    static void blur(Matrix4f view, Vector4f strengths, Vector3f player, Matrix4f before) {
        copy();
        draw(BLUR, Minecraft.getInstance().getMainRenderTarget().getDepthTextureView(), view, strengths, player, before);
    }

    public static void glass(GpuTextureView depth) {
        kept = false;
        draw(GLASS, depth, new Matrix4f(), ViewMotion.glassColors(), new Vector3f(), new Matrix4f());
    }

    private static void draw(RenderPipeline pipeline, GpuTextureView depth, Matrix4f view, Vector4f color, Vector3f offset,
                             Matrix4f more) {
        if (depth == null || !RenderSystem.getDevice().precompilePipeline(pipeline).isValid()) {
            broken = true;
            VistaClient.LOGGER.error("The graphics driver does not accept motion blur and hands of glass, so they stay off");
            return;
        }
        // Has to be written before the drawing begins.
        var values = RenderSystem.getDynamicUniforms().writeTransform(view, color, offset, more);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista view",
                Minecraft.getInstance().getMainRenderTarget().getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.bindTexture("Sampler0", copy.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.bindTexture("Sampler1", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.setUniform("DynamicTransforms", values);
            pass.draw(0, 3);
        }
    }

    private static RenderPipeline.Builder pipeline(String name) {
        return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                .withLocation(VistaClient.id("pipeline/" + name))
                .withVertexShader(VistaClient.id("core/gloss"))
                .withFragmentShader(VistaClient.id("core/" + name))
                .withSampler("Sampler0").withSampler("Sampler1")
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(false)
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withCull(false);
    }
}
