package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.vinixy.vista.fabric.AirLook;
import com.vinixy.vista.fabric.SkyPainter;
import com.vinixy.vista.fabric.Uniforms;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogParameters;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
abstract class WorldFogMixin {
    /** The finished colour, after the game has mixed sunset, sky and weather into it. A boss still darkens it. */
    @Inject(method = "computeFogColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getMinY()I"))
    private static void vista$meetTheSky(Camera camera, float partial, ClientLevel level, int distance, float boss,
                                         CallbackInfoReturnable<Vector4f> ci, @Local(ordinal = 2) LocalFloatRef red,
                                         @Local(ordinal = 3) LocalFloatRef green, @Local(ordinal = 4) LocalFloatRef blue) {
        if (camera.getFluidInCamera() == FogType.NONE) {
            int color = SkyPainter.fog(ARGB.colorFromFloat(1, red.get(), green.get(), blue.get()));
            red.set(ARGB.redFloat(color));
            green.set(ARGB.greenFloat(color));
            blue.set(ARGB.blueFloat(color));
        }
    }

    @ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
    private static FogParameters vista$remember(FogParameters fog, @Local(argsOnly = true) FogRenderer.FogMode mode) {
        Uniforms.fog(mode, fog);
        return fog;
    }

    @ModifyExpressionValue(method = "computeFogColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private static float vista$time(float real) {
        return AirLook.day(Minecraft.getInstance().level, AirLook.Kind.SHOWN);
    }

    @ModifyExpressionValue(method = "computeFogColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getSunAngle(F)F"))
    private static float vista$angle(float real) {
        return AirLook.day(Minecraft.getInstance().level, AirLook.Kind.SHOWN) * (float) Math.TAU;
    }

    @ModifyExpressionValue(method = "computeFogColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private static float vista$rain(float real) {
        return AirLook.rain(Minecraft.getInstance().level, real);
    }

    @ModifyExpressionValue(method = "computeFogColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getThunderLevel(F)F"))
    private static float vista$thunder(float real) {
        return AirLook.thunder(Minecraft.getInstance().level, real);
    }
}
