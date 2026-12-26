package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.vinixy.vista.fabric.AirLook;
import com.vinixy.vista.fabric.SkyClock;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.WeatherAttributes;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Marks what a world on this side asks about time and weather. A server in the same game keeps the real ones. */
@Mixin(EnvironmentAttributeSystem.class)
abstract class FeelSkyMixin {
    @ModifyVariable(method = "addDynamicLayers", at = @At("STORE"))
    private static ClockManager vista$clock(ClockManager real, @Local(argsOnly = true) Level level) {
        return AirLook.changes(level) ? new SkyClock(real, AirLook.Kind.REAL) : real;
    }

    @ModifyExpressionValue(method = "addDynamicLayers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/attribute/WeatherAttributes$WeatherAccess;from(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/attribute/WeatherAttributes$WeatherAccess;"))
    private static WeatherAttributes.WeatherAccess vista$weather(WeatherAttributes.WeatherAccess real,
                                                                @Local(argsOnly = true) Level level) {
        return AirLook.changes(level) ? new AirLook.Air(real, AirLook.Kind.REAL) : real;
    }
}
