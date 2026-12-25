package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.HandMotion;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class ToolsHandsMixin {
    @Shadow
    private void applyItemArmAttackTransform(PoseStack pose, HumanoidArm arm, float swing) {
        throw new AssertionError();
    }

    @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
    private void vista$frame(float partial, PoseStack pose, SubmitNodeCollector collector, PlayerRenderState player,
                             FirstPersonHandsAndItemsRenderState hands, CallbackInfo ci) {
        if (player.avatarRenderState != null) {
            HandMotion.frame(player.avatarRenderState, hands);
        }
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void vista$hideShield(CallbackInfo ci, @Local(argsOnly = true) FirstPersonHandsAndItemsRenderState hands,
                                  @Local(argsOnly = true) InteractionHand hand) {
        if (hand == InteractionHand.OFF_HAND && HandMotion.hidesShield(hands)) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V"))
    private void vista$swingBusyHand(FirstPersonHandsAndItemsRenderer self, PoseStack pose, HumanoidArm arm, float height,
                                     Operation<Void> original, @Local(argsOnly = true) PlayerRenderState player,
                                     @Local(argsOnly = true) InteractionHand hand) {
        original.call(self, pose, arm, height);
        float swing = HandMotion.busy(player.avatarRenderState, hand);
        if (swing > 0) {
            applyItemArmAttackTransform(pose, arm, swing);
        }
    }

    /** The first call draws crossbows, the second everything else. */
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void vista$blockWithSword(CallbackInfo ci, @Local(argsOnly = true) PlayerRenderState player,
                                      @Local(argsOnly = true) FirstPersonHandsAndItemsRenderState hands,
                                      @Local(argsOnly = true) InteractionHand hand, @Local(argsOnly = true) PoseStack pose) {
        if (hand == InteractionHand.MAIN_HAND && player.avatarRenderState.isUsingItem
                && player.avatarRenderState.useItemHand == InteractionHand.OFF_HAND && HandMotion.hidesShield(hands)) {
            HandMotion.block(pose, player.avatarRenderState.mainArm == HumanoidArm.RIGHT);
        }
    }
}
