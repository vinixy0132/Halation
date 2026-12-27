package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.vinixy.vista.fabric.mixin.PvpTintAccessor;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;

/** The small picture with the colours laid over anything that was hurt. The game's own can't be changed, so a new one takes its place. */
final class HurtColors {
    private static final int SIZE = 16;

    private final OverlayTexture target;
    private final NativeImage pixels = new NativeImage(SIZE, SIZE, false);

    HurtColors(OverlayTexture target) {
        this.target = target;
        // The lower half, as the game paints it.
        for (int y = SIZE / 2; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                pixels.setPixel(x, y, ARGB.white((int) ((1 - x / 15F * 0.75F) * 255)));
            }
        }
    }

    NativeImage getPixels() {
        return pixels;
    }

    void upload() {
        GpuDevice device = RenderSystem.getDevice();
        GpuTexture texture = device.createTexture(() -> "Halation hurt colours",
                GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, SIZE, SIZE, 1, 1);
        GpuTextureView view = device.createTextureView(texture);
        pixels.writeToGpuTexture(device.createCommandEncoder(), texture);
        pixels.close();
        // The view keeps it alive.
        texture.close();
        GpuTextureView before = target.getTextureView();
        ((PvpTintAccessor) target).vista$show(view);
        before.close();
    }
}
