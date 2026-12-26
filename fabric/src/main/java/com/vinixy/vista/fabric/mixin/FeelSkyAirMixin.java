package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.vinixy.vista.fabric.AirLook;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.WeatherAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(WeatherAttributes.class)
abstract class FeelSkyAirMixin {
    @ModifyVariable(method = "addLayer", at = @At("HEAD"), argsOnly = true)
    private static WeatherAttributes.WeatherAccess vista$air(WeatherAttributes.WeatherAccess weather,
                                                            @Local(argsOnly = true) EnvironmentAttribute<?> what) {
        return weather instanceof AirLook.Air air ? new AirLook.Air(air.real(), AirLook.Kind.of(what)) : weather;
    }
}
