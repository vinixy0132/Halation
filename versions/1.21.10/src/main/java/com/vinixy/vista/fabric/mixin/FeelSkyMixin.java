package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.AirLook;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Colours by the time and weather that are shown. Beds, clocks and mobs still go by the real ones. */
@Mixin(ClientLevel.class)
abstract class FeelSkyMixin {
    @ModifyExpressionValue(method = {"getSkyColor", "getCloudColor", "getStarBrightness"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private float vista$time(float real) {
        return AirLook.day((ClientLevel) (Object) this, AirLook.Kind.SHOWN);
    }

    @ModifyExpressionValue(method = {"getSkyColor", "getCloudColor"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float vista$rain(float real) {
        return AirLook.rain((ClientLevel) (Object) this, real);
    }

    @ModifyExpressionValue(method = {"getSkyColor", "getCloudColor"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getThunderLevel(F)F"))
    private float vista$thunder(float real) {
        return AirLook.thunder((ClientLevel) (Object) this, real);
    }

    @ModifyExpressionValue(method = "getSkyDarken", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private float vista$landTime(float real) {
        return AirLook.day((ClientLevel) (Object) this, AirLook.Kind.LAND);
    }

    @ModifyExpressionValue(method = "getSkyDarken", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float vista$landRain(float real) {
        return AirLook.worse((ClientLevel) (Object) this, real, false);
    }

    @ModifyExpressionValue(method = "getSkyDarken", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getThunderLevel(F)F"))
    private float vista$landThunder(float real) {
        return AirLook.worse((ClientLevel) (Object) this, real, true);
    }
}
