package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.AirLook;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Drops on the ground and the sound of rain. */
@Mixin(ClientLevel.class)
abstract class FeelSplashMixin {
    @ModifyExpressionValue(method = "tickWeatherEffects", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float vista$rain(float real) {
        return AirLook.rain((ClientLevel) (Object) this, real);
    }

    @ModifyExpressionValue(method = "tickWeatherEffects", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
    private Biome.Precipitation vista$kind(Biome.Precipitation real) {
        return AirLook.falls((ClientLevel) (Object) this, real);
    }
}
