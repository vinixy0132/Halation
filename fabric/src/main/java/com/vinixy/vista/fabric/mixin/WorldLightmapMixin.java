package com.vinixy.vista.fabric.mixin;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.vinixy.vista.fabric.WorldLight;
import net.minecraft.client.renderer.Lightmap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Lightmap.class)
abstract class WorldLightmapMixin {
    @Shadow
    @Final
    private GpuTextureView textureView;

    /** Only reached when the table was drawn anew, so a table is never filtered twice. */
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/MappableRingBuffer;rotate()V"))
    private void vista$filterLight(CallbackInfo ci) {
        WorldLight.filter(textureView);
    }
}
