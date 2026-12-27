package com.vinixy.vista.fabric.gl;

import com.mojang.blaze3d.buffers.BufferType;
import com.mojang.blaze3d.buffers.BufferUsage;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import java.nio.ByteBuffer;
import java.util.function.Supplier;

/** The graphics card. */
public final class GpuDevice {
    private static final GpuDevice CARD = new GpuDevice();
    private final CommandEncoder encoder = new CommandEncoder();

    private GpuDevice() {
    }

    public static GpuDevice get() {
        return CARD;
    }

    public CommandEncoder createCommandEncoder() {
        return encoder;
    }

    public RenderPipeline precompilePipeline(RenderPipeline pipeline) {
        return pipeline;
    }

    public GpuTexture createTexture(String name, TextureFormat format, int width, int height, int sizes) {
        int id = TextureUtil.generateTextureId();
        TextureUtil.prepareImage(NativeImage.InternalGlFormat.RGBA, id, sizes - 1, width, height);
        return new GpuTexture(id, width, height, null, false);
    }

    public GpuBuffer createBuffer(Supplier<String> name, BufferType type, BufferUsage usage, ByteBuffer from) {
        return new GpuBuffer(type, usage, from);
    }
}
