package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(NativeImage.class)
public interface OldImageAccessor {
    /** Where its pixels lie in memory. */
    @Accessor("pixels")
    long vista$pixels();
}
