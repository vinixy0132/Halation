package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * A texture that keeps its picture, to change it at any time. The game had this itself up to 26.3. Since then it asks
 * whoever registered a name for the texture, and that is the texture itself here.
 */
class DynamicTexture implements TextureHandle, TextureProvider<DynamicTexture.Nothing, TextureHandle> {
    /** The game wants to load something first, but the picture is already there. */
    static final class Nothing implements TextureProvider.IntermediaryResources {
        private static final Nothing ONE = new Nothing();

        @Override
        public void close() {
            // There is nothing in it.
        }
    }

    protected GpuSampler sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
    private final GpuTexture texture;
    private final GpuTextureView view;
    private final NativeImage pixels;
    private boolean used;

    DynamicTexture(Supplier<String> label, NativeImage pixels) {
        this.pixels = pixels;
        texture = RenderSystem.getDevice().createTexture(label, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                GpuFormat.RGBA8_UNORM, pixels.getWidth(), pixels.getHeight(), 1, 1);
        view = RenderSystem.getDevice().createTextureView(texture);
        upload();
    }

    /** Puts it under a name, replacing what was there. */
    static void register(Identifier id, DynamicTexture texture) {
        var textures = Minecraft.getInstance().getTextureManager();
        textures.registerProvider(id, texture);
        // The game only lets go of textures it has asked for once, so one that is never drawn would stay forever.
        textures.getTexture(id);
    }

    final NativeImage getPixels() {
        return pixels;
    }

    final GpuTexture getTexture() {
        return texture;
    }

    final void upload() {
        pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture);
    }

    @Override
    public final GpuTextureView textureView() {
        return view;
    }

    @Override
    public final GpuSampler sampler() {
        return sampler;
    }

    @Override
    public final Nothing prepareState(ResourceManager resources, Identifier id) {
        return Nothing.ONE;
    }

    @Override
    public final Nothing missingState() {
        return Nothing.ONE;
    }

    @Override
    public final TextureHandle createTexture(Nothing state, Identifier id) {
        used = true;
        return this;
    }

    @Override
    public final void dumpContents(Identifier id, Path folder, TextureHandle handle) {
        // Only for a debug key of the game. There is nothing to see in it that is not in the mod's files.
    }

    @Override
    public final void releaseTexture(TextureHandle handle) {
        // Also called when the resource packs are loaded anew, and right after that the game asks for it again.
        used = false;
        Minecraft.getInstance().schedule(() -> {
            if (!used) {
                used = true;
                view.close();
                texture.close();
                pixels.close();
            }
        });
    }
}
