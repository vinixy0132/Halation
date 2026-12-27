package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vinixy.vista.fabric.SkyValue;
import com.vinixy.vista.fabric.WorldLook;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The colours of the theme for whoever asks the world for them. */
@Mixin(ClientLevel.class)
abstract class SkyColorMixin {
    @ModifyReturnValue(method = "getSkyColor", at = @At("RETURN"))
    private int vista$sky(int color) {
        return (int) WorldLook.replace(SkyValue.SKY_COLOR, color);
    }

    @ModifyReturnValue(method = "getCloudColor", at = @At("RETURN"))
    private int vista$clouds(int color) {
        return (int) WorldLook.replace(SkyValue.CLOUD_COLOR, color);
    }

    @ModifyReturnValue(method = "getStarBrightness", at = @At("RETURN"))
    private float vista$stars(float bright) {
        return (float) WorldLook.replace(SkyValue.STAR_BRIGHTNESS, bright);
    }
}
