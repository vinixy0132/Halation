package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.AirLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rain and snow in the air, drops on the ground and the sound of rain. */
@Mixin(WeatherEffectRenderer.class)
abstract class FeelDropsMixin {
    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getRainLevel(F)F"))
    private float vista$rain(float real) {
        return AirLook.rain(Minecraft.getInstance().level, real);
    }

    @ModifyExpressionValue(method = "tickRainParticles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float vista$splashes(float real) {
        return AirLook.rain(Minecraft.getInstance().level, real);
    }

    @Inject(method = "getPrecipitationAt", at = @At("RETURN"), cancellable = true)
    private void vista$kind(Level level, BlockPos at, CallbackInfoReturnable<Biome.Precipitation> ci) {
        ci.setReturnValue(AirLook.falls(level, ci.getReturnValue()));
    }
}
