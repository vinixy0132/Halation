package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vinixy.vista.fabric.SkyPainter;
import net.minecraft.client.renderer.fog.environment.AirBasedFogEnvironment;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AirBasedFogEnvironment.class)
abstract class WorldFogMixin {
    /** The finished colour, after the game has mixed sunset, sky and weather into it. A boss keeps its own fog. */
    @ModifyReturnValue(method = "getBaseColor", at = @At("RETURN"))
    private int vista$meetTheSky(int color) {
        return (Object) this instanceof AtmosphericFogEnvironment ? SkyPainter.fog(color) : color;
    }
}
