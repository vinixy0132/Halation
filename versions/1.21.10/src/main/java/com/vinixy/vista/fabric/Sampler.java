package com.vinixy.vista.fabric;

import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;

/** How a picture is read. This version of the game keeps that with the picture itself. */
record Sampler(FilterMode filter, AddressMode edge, boolean sizes) {
    static Sampler clamp(FilterMode filter) {
        return new Sampler(filter, AddressMode.CLAMP_TO_EDGE, false);
    }

    static Sampler sizes(FilterMode filter, AddressMode edge) {
        return new Sampler(filter, edge, true);
    }

    static void bind(RenderPass pass, String name, GpuTextureView picture, Sampler how) {
        how.keep(picture.texture());
        pass.bindSampler(name, picture);
    }

    void keep(GpuTexture picture) {
        picture.setTextureFilter(filter, sizes);
        picture.setAddressMode(edge);
    }
}
