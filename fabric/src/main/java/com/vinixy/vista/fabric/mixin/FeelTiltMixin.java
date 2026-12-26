package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.Moments;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class FeelTiltMixin {
    /** Called for the world and again for the hands. */
    @Inject(method = "bobHurt", at = @At("HEAD"))
    private void vista$tilt(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        Moments.tilt(pose);
    }
}
