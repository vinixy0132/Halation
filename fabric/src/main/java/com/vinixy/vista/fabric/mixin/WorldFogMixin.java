package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vinixy.vista.fabric.SkyPainter;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AtmosphericFogEnvironment.class)
abstract class WorldFogMixin {
    /** The finished colour, after the game has mixed sunset, sky and weather into it. */
    @ModifyReturnValue(method = "getBaseColor", at = @At("RETURN"))
    private Vector3fc vista$meetTheSky(Vector3fc color) {
        return SkyPainter.fog(color);
    }
}
