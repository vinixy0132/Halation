package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Before 1.21.5 the player asks the key itself and not what was made of it, so always sprinting would do nothing. */
@Mixin(LocalPlayer.class)
abstract class ToolsSprintMixin {
    @Shadow
    public ClientInput input;

    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z"))
    private boolean vista$sprint(boolean down) {
        return input.keyPresses.sprint();
    }
}
