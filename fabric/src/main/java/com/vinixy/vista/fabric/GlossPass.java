package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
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
import org.slf4j.LoggerFactory;

/** Hands the finished picture to the shader of the high quality mode. */
final class GlossPass {
    private static final RenderPipeline PLAIN = pipeline("gloss", false);
    private static final RenderPipeline WATER = pipeline("gloss_water", true);

    private static final RenderPipeline MIRROR = RenderPipeline.builder()
            .withLocation(VistaClient.id("pipeline/world_mirror"))
            .withVertexShader(VistaClient.id("core/mirror"))
            .withFragmentShader(VistaClient.id("core/mirror"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .build();
    private static final RenderPipeline WORN = RenderPipeline.builder()
            .withLocation(VistaClient.id("pipeline/world_worn"))
            .withVertexShader(VistaClient.id("core/worn"))
            .withFragmentShader(VistaClient.id("core/worn"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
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

    private static RenderTarget screen() {
        return Minecraft.getInstance().gameRenderer.mainRenderTarget();
    }

    static void keepDepth() {
        RenderTarget screen = screen();
        if (dry == null) {
            dry = new TextureTarget("Vista depth", screen.width, screen.height, screen.getColorTexture().getFormat(),
                    screen.getDepthTexture().getFormat());
        } else if (dry.width != screen.width || dry.height != screen.height) {
            dry.resize(screen.width, screen.height);
        }
        dry.copyDepthFrom(screen);
        kept = true;
    }

    static void draw(GpuTextureView map, Vector4f strengths, Vector3f camera, Matrix4f more) {
        RenderTarget screen = screen();
        boolean water = kept && dry.width == screen.width && dry.height == screen.height;
        kept = false;
        GpuTextureView depth = screen.getDepthTextureView();
        CompiledRenderPipeline pipeline = depth == null ? null
                : RenderSystem.getCompiledPipelineNullable(water ? WATER : PLAIN);
        if (pipeline == null) {
            broken = true;
            LoggerFactory.getLogger("Vista").error("The graphics driver does not accept the high quality mode, so it stays off");
            return;
        }
        if (seen == null) {
            seen = new TextureTarget("Vista world", screen.width, screen.height, screen.getColorTexture().getFormat(), null);
        } else if (seen.width != screen.width || seen.height != screen.height) {
            seen.resize(screen.width, screen.height);
        }
        seen.copyColorFrom(screen);
        var values = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), strengths,
                camera, more);
        var exact = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista gloss",
                screen.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("Sampler0", seen.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.setUniform("Sampler1", depth, exact);
            pass.setUniform("Sampler2", map, exact);
            if (water) {
                pass.setUniform("Sampler3", dry.getDepthTextureView(), exact);
            }
            pass.setUniform("DynamicTransforms", values);
            pass.draw(3, 1, 0, 0);
        }
    }

    static boolean mirrored() {
        return mirror != null;
    }

    /** Keeps a small copy of the finished picture for steel. */
    static void mirror() {
        CompiledRenderPipeline pipeline = RenderSystem.getCompiledPipelineNullable(MIRROR);
        if (pipeline == null) {
            return;
        }
        RenderTarget screen = screen();
        if (mirror == null) {
            mirror = new TextureTarget("Vista mirror", MIRROR_SIZE, MIRROR_SIZE, screen.getColorTexture().getFormat(), null);
            Minecraft.getInstance().getTextureManager().register(MirrorTexture.ID, new MirrorTexture(mirror));
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista mirror",
                mirror.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("Sampler0", screen.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(3, 1, 0, 0);
        }
    }

    static boolean worn() {
        return worn != null;
    }

    /** Takes the player out of that copy. body says where they are: left, bottom, right and top, one block in front of the eye. */
    static void worn(Vector4f body) {
        CompiledRenderPipeline pipeline = RenderSystem.getCompiledPipelineNullable(WORN);
        if (pipeline == null || mirror == null) {
            return;
        }
        if (worn == null) {
            worn = new TextureTarget("Vista worn mirror", WORN_SIZE, WORN_SIZE, screen().getColorTexture().getFormat(), null);
            Minecraft.getInstance().getTextureManager().register(MirrorTexture.WORN, new MirrorTexture(worn));
        }
        var values = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), body,
                new Vector3f(), new Matrix4f());
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista worn mirror",
                worn.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("Sampler0", mirror.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.setUniform("DynamicTransforms", values);
            pass.draw(3, 1, 0, 0);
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

    private static RenderPipeline pipeline(String name, boolean water) {
        RenderPipeline.Builder all = RenderPipeline.builder()
                .withLocation(VistaClient.id("pipeline/" + name))
                .withVertexShader(VistaClient.id("core/gloss"))
                .withFragmentShader(VistaClient.id("core/gloss"))
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(false);
        return !water ? all.build() : all.withShaderDefine("FAR_WATER").withBindGroupLayout(BindGroupLayout.builder()
                .withUniform("Sampler3", UniformType.COMBINED_IMAGE_SAMPLER).build()).build();
    }
}
