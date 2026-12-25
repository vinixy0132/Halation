package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.ToolKit;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyboardInput.class)
abstract class ToolsInputMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", ordinal = 5,
            target = "Lnet/minecraft/client/KeyMapping;isDown()Z"))
    private boolean vista$sneak(KeyMapping key, Operation<Boolean> original) {
        return ToolKit.sneak(original.call(key));
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", ordinal = 6,
            target = "Lnet/minecraft/client/KeyMapping;isDown()Z"))
    private boolean vista$sprint(KeyMapping key, Operation<Boolean> original) {
        return ToolKit.sprint(original.call(key));
    }
}
