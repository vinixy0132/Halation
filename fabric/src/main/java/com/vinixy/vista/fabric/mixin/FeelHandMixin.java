package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.HandMotion;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FeelHandMixin {
    @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
    private void vista$swing(float at, PoseStack pose, int side, HumanoidArm arm, CallbackInfo ci) {
        if (HandMotion.swing(pose, side, at)) {
            ci.cancel();
        }
    }
}
