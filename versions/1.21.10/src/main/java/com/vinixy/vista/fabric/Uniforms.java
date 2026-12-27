package com.vinixy.vista.fabric;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.joml.Vector4fc;

/** The numbers our own shaders get. */
final class Uniforms {
    private Uniforms() {
    }

    static GpuBufferSlice writeTransform(Matrix4fc view, Vector4fc color, Vector3fc offset, Matrix4fc more) {
        // This version of the game wants the width of lines too, which none of our shaders reads.
        return RenderSystem.getDynamicUniforms().writeTransform(view, color, offset, more, 1);
    }
}
