package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.SkyValue;
import com.vinixy.vista.fabric.WorldLook;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FogRenderer.class)
abstract class SkyWaterMixin {
    @ModifyExpressionValue(method = "computeFogColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/Biome;getWaterFogColor()I"))
    private static int vista$water(int color) {
        return (int) WorldLook.replace(SkyValue.WATER_FOG_COLOR, color);
    }
}
