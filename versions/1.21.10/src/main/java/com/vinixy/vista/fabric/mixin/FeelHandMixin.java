package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.HandMotion;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class FeelHandMixin {
    @Shadow
    protected abstract void applyItemArmTransform(PoseStack pose, HumanoidArm arm, float sunk);

    /** The game puts the hand in its place in here too, which has to come first. */
    @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
    private void vista$swing(float at, float sunk, PoseStack pose, int side, HumanoidArm arm, CallbackInfo ci) {
        PoseStack.Pose before = pose.last().copy();
        applyItemArmTransform(pose, arm, sunk);
        if (HandMotion.swing(pose, side, at)) {
            ci.cancel();
        } else {
            pose.last().set(before);
        }
    }
}
