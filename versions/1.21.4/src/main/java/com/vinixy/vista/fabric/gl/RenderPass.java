package com.vinixy.vista.fabric.gl;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** Draws into one picture and leaves everything as the game expects it when closed. */
public final class RenderPass implements AutoCloseable {
    private static int frame;
    private static int points;
    private RenderPipeline pipeline;
    private CompiledShaderProgram program;
    private VertexFormat.IndexType numbers;
    /** Whether the shader has to be told its numbers again. */
    private boolean changed;

    RenderPass(GpuTexture picture) {
        if (frame == 0) {
            frame = GlStateManager.glGenFramebuffers();
            points = GlStateManager._glGenVertexArrays();
        }
        CommandEncoder.attach(GL30.GL_FRAMEBUFFER, frame, picture);
        GlStateManager._viewport(0, 0, picture.width, picture.height);
        // The game remembers which points it used last.
        BufferUploader.invalidate();
        GlStateManager._glBindVertexArray(points);
    }

    public void setPipeline(RenderPipeline next) {
        pipeline = next;
        program = next.program();
        next.prepare();
        program.setDefaultUniforms(next.mode(), RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(),
                Minecraft.getInstance().getWindow());
        changed = true;
    }

    public void bindSampler(String name, GpuTexture picture) {
        program.bindSampler(name, picture.id);
        changed = true;
    }

    public void setUniform(String name, float... values) {
        program.safeGetUniform(name).set(values);
        changed = true;
    }

    public void setUniform(String name, Matrix4f matrix) {
        program.safeGetUniform(name).set(matrix);
        changed = true;
    }

    public void setVertexBuffer(int slot, GpuBuffer buffer) {
        buffer.bind();
        pipeline.format().setupBufferState();
    }

    public void setIndexBuffer(GpuBuffer buffer, VertexFormat.IndexType type) {
        buffer.bind();
        numbers = type;
    }

    public void draw(int first, int count) {
        apply();
        GL11.glDrawArrays(pipeline.mode().asGLMode, first, count);
    }

    public void drawIndexed(int first, int count) {
        apply();
        GlStateManager._drawElements(pipeline.mode().asGLMode, count, numbers.asGLType, (long) first * numbers.bytes);
    }

    private void apply() {
        if (changed) {
            program.apply();
            changed = false;
        }
    }

    @Override
    public void close() {
        if (program != null) {
            program.clear();
        }
        VertexBuffer.unbind();
        GlStateManager._disableBlend();
        GlStateManager._blendFuncSeparate(770, 771, 1, 0);
        GlStateManager._disableDepthTest();
        GlStateManager._depthFunc(515);
        GlStateManager._depthMask(true);
        GlStateManager._enableCull();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }
}
