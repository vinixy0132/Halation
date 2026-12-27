package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.textures.GpuTexture;
import com.vinixy.vista.fabric.WorldLight;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
abstract class WorldLightmapMixin {
    @Shadow
    @Final
    private GpuTexture texture;

    /** Only reached when the table was drawn anew, so a table is never filtered twice. */
    @Inject(method = "updateLightTexture", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V"))
    private void vista$filterLight(CallbackInfo ci) {
        WorldLight.filter(texture);
    }
}
