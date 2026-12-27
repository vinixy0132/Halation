package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.FogParameters;
import net.minecraft.client.renderer.FogRenderer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.joml.Vector4fc;

/**
 * The numbers our own shaders get. Before 1.21.6 every number of a shader has a name of its own, and the game writes over
 * those it knows itself. So ours have other names, which values.glsl gives back their usual ones.
 */
public final class Uniforms {
    /** For shaders that cover a whole picture or read the fog. */
    static final RenderPipeline.Snippet FOG = snippet();
    static final RenderPipeline.Snippet PLAIN = FOG;
    /** Points without anything in them. The shader works out where they are. */
    static final VertexFormat NOTHING = VertexFormat.builder().build();

    private static FogParameters land = FogParameters.NO_FOG;
    private static FogParameters sky = FogParameters.NO_FOG;

    record Values(Matrix4f view, float[] color, float[] offset, Matrix4f more, FogParameters land, FogParameters sky) {
        void give(RenderPass pass) {
            pass.setUniform("VistaView", view);
            pass.setUniform("VistaColor", color);
            pass.setUniform("VistaOffset", offset);
            pass.setUniform("VistaMore", more);
            pass.setUniform("VistaFogColor", land.red(), land.green(), land.blue(), land.alpha());
            pass.setUniform("VistaFog", land.start(), land.end(), sky.end(), land.shape().getIndex());
        }
    }

    private Uniforms() {
    }

    private static RenderPipeline.Snippet snippet() {
        return RenderPipeline.builder()
                .withUniform("ProjMat", UniformType.MATRIX4X4)
                .withUniform("VistaView", UniformType.MATRIX4X4)
                .withUniform("VistaColor", UniformType.VEC4)
                .withUniform("VistaOffset", UniformType.VEC3)
                .withUniform("VistaMore", UniformType.MATRIX4X4)
                .withUniform("VistaFogColor", UniformType.VEC4)
                .withUniform("VistaFog", UniformType.VEC4)
                .buildSnippet();
    }

    static Values writeTransform(Matrix4fc view, Vector4fc color, Vector3fc offset, Matrix4fc more) {
        return new Values(new Matrix4f(view), new float[] {color.x(), color.y(), color.z(), color.w()},
                new float[] {offset.x(), offset.y(), offset.z()}, new Matrix4f(more), land, sky);
    }

    /** The game forgets its fog when the world is finished, but the mirror and the far land still need it then. */
    public static void fog(FogRenderer.FogMode mode, FogParameters fog) {
        if (mode == FogRenderer.FogMode.FOG_SKY) {
            sky = fog;
        } else {
            land = fog;
        }
    }
}
