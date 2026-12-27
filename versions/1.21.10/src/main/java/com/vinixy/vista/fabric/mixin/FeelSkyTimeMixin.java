package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.AirLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.fog.environment.AirBasedFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Sun, moon and fog by the time that is shown. */
@Mixin({SkyRenderer.class, AirBasedFogEnvironment.class})
abstract class FeelSkyTimeMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private float vista$time(float real) {
        return AirLook.day(Minecraft.getInstance().level, AirLook.Kind.SHOWN);
    }

    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getSunAngle(F)F"))
    private float vista$angle(float real) {
        return AirLook.day(Minecraft.getInstance().level, AirLook.Kind.SHOWN) * (float) Math.TAU;
    }

    @ModifyExpressionValue(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getMoonPhase()I"))
    private int vista$moon(int real) {
        var level = Minecraft.getInstance().level;
        return level.dimensionType().moonPhase(AirLook.time(level, AirLook.Kind.SHOWN));
    }
}
