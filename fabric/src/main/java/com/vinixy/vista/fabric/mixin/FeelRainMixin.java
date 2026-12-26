package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.AirLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Sun, moon and fog by the weather that is shown. */
@Mixin({SkyRenderer.class, AtmosphericFogEnvironment.class})
abstract class FeelRainMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float vista$rain(float real) {
        return AirLook.rain(Minecraft.getInstance().level, real);
    }

    @ModifyExpressionValue(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getThunderLevel(F)F"))
    private float vista$thunder(float real) {
        return AirLook.thunder(Minecraft.getInstance().level, real);
    }
}
