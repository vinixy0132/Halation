package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.vinixy.vista.fabric.AirLook;
import com.vinixy.vista.fabric.SkyClock;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.clock.ClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EnvironmentAttributeSystem.Builder.class)
abstract class FeelSkyTimeMixin {
    @ModifyVariable(method = "addTimelineLayerForAttribute", at = @At("HEAD"), argsOnly = true)
    private ClockManager vista$time(ClockManager clock, @Local(argsOnly = true) EnvironmentAttribute<?> what) {
        return clock instanceof SkyClock sky ? new SkyClock(sky.real(), AirLook.Kind.of(what)) : clock;
    }
}
