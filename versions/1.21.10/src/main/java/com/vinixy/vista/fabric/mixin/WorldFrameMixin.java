package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.WorldLook;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class WorldFrameMixin {
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/GameRenderer;extractCamera(F)V"))
    private void vista$updateWorld(DeltaTracker time, CallbackInfo ci) {
        WorldLook.frame((GameRenderer) (Object) this, time);
    }
}
