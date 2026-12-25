package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
abstract class PvpShakeMixin {
    /** On top of the game's own setting for people who get dizzy. */
    @ModifyExpressionValue(method = "bobHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object vista$hurtShake(Object strength) {
        return (Double) strength * VistaClient.settings().pvp.hurtShake;
    }
}
