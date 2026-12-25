package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.renderer.GameRenderer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
abstract class PvpShakeMixin {
    /** On top of the game's own setting for people who get dizzy. */
    @ModifyExpressionValue(method = "bobHurt", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;damageTiltStrength:D"))
    private double vista$hurtShake(double strength) {
        return strength * VistaClient.settings().pvp.hurtShake;
    }
}
