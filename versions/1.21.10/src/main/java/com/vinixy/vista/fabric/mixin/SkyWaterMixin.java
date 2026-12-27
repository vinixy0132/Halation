package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vinixy.vista.fabric.SkyValue;
import com.vinixy.vista.fabric.WorldLook;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WaterFogEnvironment.class)
abstract class SkyWaterMixin {
    @ModifyReturnValue(method = "getBaseColor", at = @At("RETURN"))
    private int vista$water(int color) {
        return (int) WorldLook.replace(SkyValue.WATER_FOG_COLOR, color);
    }
}
