package com.vinixy.vista.fabric;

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
import org.slf4j.LoggerFactory;

/** Hands the finished picture to the shader of the high quality mode. */
final class GlossPass {
    private static final RenderPipeline PLAIN = pipeline("gloss", false);
    private static final RenderPipeline WATER = pipeline("gloss_water", true);

    private static final RenderPipeline MIRROR = RenderPipeline.builder()
            .withLocation(VistaClient.id("pipeline/world_mirror"))
            .withVertexShader(VistaClient.id("core/mirror"))
            .withFragmentShader(VistaClient.id("core/mirror"))
            .withSampler("Sampler0")
            .withoutBlend()
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            .withCull(false)
            .build();
    private static final RenderPipeline WORN = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(VistaClient.id("pipeline/world_worn"))
            .withVertexShader(VistaClient.id("core/worn"))
            .withFragmentShader(VistaClient.id("core/worn"))
            .withSampler("Sampler0")
            .withoutBlend()
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            .withCull(false)
            .build();
    /** As in mirror.fsh and worn.fsh. */
    private static final int MIRROR_SIZE = 512;
    private static final int WORN_SIZE = 160;

    /** The finished picture before the mode changes it. */
    private static RenderTarget seen;
    /** How far away everything is without water and glass. */
    private static RenderTarget dry;
    /** The world as polished steel shows it. */
    private static RenderTarget mirror;
    /** The same without the player, for what they wear. */
    private static RenderTarget worn;
    private static boolean kept;
    private static boolean broken;

    private GlossPass() {
    }

    static boolean broken() {
        return broken;
    }

    static void keepDepth() {
        RenderTarget screen = Minecraft.getInstance().getMainRenderTarget();
        dry = fitting(dry, "Vista depth", screen, true);
        dry.copyDepthFrom(screen);
        kept = true;
    }

    static void draw(GpuTextureView map, Vector4f strengths, Vector3f camera, Matrix4f more) {
        RenderTarget screen = Minecraft.getInstance().getMainRenderTarget();
        boolean water = kept && dry.width == screen.width && dry.height == screen.height;
        kept = false;
        GpuTextureView depth = screen.getDepthTextureView();
        RenderPipeline pipeline = water ? WATER : PLAIN;
        if (depth == null || !RenderSystem.getDevice().precompilePipeline(pipeline).isValid()) {
            broken = true;
            LoggerFactory.getLogger("Vista").error("The graphics driver does not accept the high quality mode, so it stays off");
            return;
        }
        seen = fitting(seen, "Vista world", screen, false);
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(screen.getColorTexture(), seen.getColorTexture(),
                0, 0, 0, 0, 0, screen.width, screen.height);
        // Has to be written before the drawing begins.
        var values = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(), strengths, camera, more);
        var exact = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista gloss",
                screen.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.bindTexture("Sampler0", seen.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.bindTexture("Sampler1", depth, exact);
            pass.bindTexture("Sampler2", map, exact);
            if (water) {
                pass.bindTexture("Sampler3", dry.getDepthTextureView(), exact);
            }
            pass.setUniform("DynamicTransforms", values);
            pass.draw(0, 3);
        }
    }

    static boolean mirrored() {
        return mirror != null;
    }

    /** Keeps a small copy of the finished picture for steel. */
    static void mirror() {
        if (!RenderSystem.getDevice().precompilePipeline(MIRROR).isValid()) {
            return;
        }
        if (mirror == null) {
            mirror = new TextureTarget("Vista mirror", MIRROR_SIZE, MIRROR_SIZE, false);
            Minecraft.getInstance().getTextureManager().register(MirrorTexture.ID, new MirrorTexture(mirror));
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista mirror",
                mirror.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(MIRROR);
            pass.bindTexture("Sampler0", Minecraft.getInstance().getMainRenderTarget().getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(0, 3);
        }
    }

    static boolean worn() {
        return worn != null;
    }

    /** Takes the player out of that copy. body says where they are: left, bottom, right and top, one block in front of the eye. */
    static void worn(Vector4f body) {
        if (mirror == null || !RenderSystem.getDevice().precompilePipeline(WORN).isValid()) {
            return;
        }
        if (worn == null) {
            worn = new TextureTarget("Vista worn mirror", WORN_SIZE, WORN_SIZE, false);
            Minecraft.getInstance().getTextureManager().register(MirrorTexture.WORN, new MirrorTexture(worn));
        }
        // Has to be written before the drawing begins.
        var values = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(), body, new Vector3f(),
                new Matrix4f());
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista worn mirror",
                worn.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(WORN);
            RenderSystem.bindDefaultUniforms(pass);
            pass.bindTexture("Sampler0", mirror.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.setUniform("DynamicTransforms", values);
            pass.draw(0, 3);
        }
    }

    static void close() {
        if (seen != null) {
            seen.destroyBuffers();
            seen = null;
        }
        if (dry != null) {
            dry.destroyBuffers();
            dry = null;
            kept = false;
        }
        if (mirror != null) {
            mirror.destroyBuffers();
            mirror = null;
        }
        if (worn != null) {
            worn.destroyBuffers();
            worn = null;
        }
    }

    /** As large as the screen, which may have changed. */
    private static RenderTarget fitting(RenderTarget old, String name, RenderTarget screen, boolean depth) {
        if (old == null) {
            return new TextureTarget(name, screen.width, screen.height, depth);
        }
        if (old.width != screen.width || old.height != screen.height) {
            old.resize(screen.width, screen.height);
        }
        return old;
    }

    private static RenderPipeline pipeline(String name, boolean water) {
        RenderPipeline.Builder all = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withLocation(VistaClient.id("pipeline/" + name))
                .withVertexShader(VistaClient.id("core/gloss"))
                .withFragmentShader(VistaClient.id("core/gloss"))
                .withSampler("Sampler0").withSampler("Sampler1").withSampler("Sampler2")
                .withoutBlend()
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(false)
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withCull(false);
        return water ? all.withSampler("Sampler3").withShaderDefine("FAR_WATER").build() : all.build();
    }
}
