package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.HandMotion;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
abstract class ToolsClickMixin {
    /** While an item is in use the game takes the clicks and does nothing with them. */
    @WrapOperation(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z"))
    private boolean vista$busyClick(KeyMapping key, Operation<Boolean> original) {
        boolean clicked = original.call(key);
        Minecraft self = (Minecraft) (Object) this;
        if (clicked && key == self.options.keyAttack && self.player.isUsingItem()) {
            HandMotion.click();
        }
        return clicked;
    }
}
