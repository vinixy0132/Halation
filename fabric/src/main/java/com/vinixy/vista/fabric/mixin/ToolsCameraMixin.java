package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.FreeView;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Camera.class)
abstract class ToolsCameraMixin {
    /** The first two calls take the direction from the player, in a minecart and without one. */
    @WrapOperation(method = "alignWithEntity", at = {
        @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/client/Camera;setRotation(FF)V"),
        @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/client/Camera;setRotation(FF)V")})
    private void vista$lookAround(Camera self, float yaw, float pitch, Operation<Void> original) {
        boolean free = FreeView.active();
        original.call(self, free ? FreeView.yaw() : yaw, free ? FreeView.pitch() : pitch);
    }
}
