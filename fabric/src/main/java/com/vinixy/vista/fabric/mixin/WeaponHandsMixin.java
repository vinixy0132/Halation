package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.WeaponLook;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class WeaponHandsMixin {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
    private void vista$inspectFrame(float partial, PoseStack pose, SubmitNodeCollector collector, PlayerRenderState player,
                                    FirstPersonHandsAndItemsRenderState hands, CallbackInfo ci) {
        WeaponLook.frame(player.avatarRenderState, hands);
    }

    /** Both places that draw an item, right before they do: the hand is in place and the item not yet turned. */
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit("
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void vista$inspect(CallbackInfo ci, @Local(argsOnly = true) InteractionHand hand,
                               @Local(argsOnly = true) PoseStack pose) {
        WeaponLook.pose(pose, hand);
    }
}
