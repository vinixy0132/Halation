package com.vinixy.vista.fabric.mixin;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OverlayTexture.class)
public interface PvpTintAccessor {
    @Mutable
    @Accessor("textureView")
    void vista$show(GpuTextureView picture);
}
