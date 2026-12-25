package com.vinixy.vista.fabric.mixin;

import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The small texture with the colours laid over anything that was hurt. */
@Mixin(OverlayTexture.class)
public interface PvpTintAccessor {
    @Accessor("texture")
    DynamicTexture vista$texture();
}
