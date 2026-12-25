package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.HandFrame;
import com.vinixy.vista.fabric.HandMotion;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class ToolsHandsMixin {
    @Shadow
    private ItemStack mainHandItem;
    @Shadow
    private ItemStack offHandItem;

    @Shadow
    private void applyItemArmAttackTransform(PoseStack pose, HumanoidArm arm, float swing) {
        throw new AssertionError();
    }

    @Inject(method = "renderHandsWithItems", at = @At("HEAD"))
    private void vista$frame(float partial, PoseStack pose, SubmitNodeCollector collector, LocalPlayer player, int light,
                             CallbackInfo ci) {
        HandFrame.begin(player, partial, ((ToolsSwingAccessor) player).vista$swingTicks(), mainHandItem, offHandItem);
    }

    /** The game reads everything from the player, so what the frame says is put in on the way to drawing. */
    @WrapOperation(method = "renderHandsWithItems", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
    private void vista$hand(ItemInHandRenderer self, AbstractClientPlayer player, float partial, float pitch,
                            InteractionHand hand, float swing, ItemStack item, float sunk, PoseStack pose,
                            SubmitNodeCollector collector, int light, Operation<Void> original) {
        HandFrame frame = HandFrame.now();
        boolean main = hand == InteractionHand.MAIN_HAND;
        if (main || !HandMotion.hidesShield(frame)) {
            original.call(self, player, partial, pitch, hand, frame.swing(hand), main ? item : frame.offHandItem,
                    frame.sunk(hand, sunk), pose, collector, light);
        }
    }

    @WrapOperation(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V"))
    private void vista$swingBusyHand(ItemInHandRenderer self, PoseStack pose, HumanoidArm arm, float height,
                                     Operation<Void> original, @Local(argsOnly = true) InteractionHand hand) {
        original.call(self, pose, arm, height);
        float swing = HandMotion.busy(HandFrame.now(), hand);
        if (swing > 0) {
            applyItemArmAttackTransform(pose, arm, swing);
        }
    }

    /** The first call draws crossbows, the second everything else. */
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
    private void vista$blockWithSword(CallbackInfo ci, @Local(argsOnly = true) AbstractClientPlayer player,
                                      @Local(argsOnly = true) InteractionHand hand, @Local(argsOnly = true) PoseStack pose) {
        HandFrame frame = HandFrame.now();
        if (hand == InteractionHand.MAIN_HAND && frame.isUsingItem && frame.useItemHand == InteractionHand.OFF_HAND
                && HandMotion.hidesShield(frame)) {
            HandMotion.block(pose, player.getMainArm() == HumanoidArm.RIGHT);
        }
    }
}
