package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vinixy.vista.fabric.SkyValue;
import com.vinixy.vista.fabric.WorldLook;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DimensionSpecialEffects.OverworldEffects.class)
abstract class SkyGlowMixin {
    @ModifyReturnValue(method = "getSunriseOrSunsetColor", at = @At("RETURN"))
    private int vista$glow(int color) {
        return (int) WorldLook.replace(SkyValue.SUNRISE_SUNSET_COLOR, color);
    }
}
