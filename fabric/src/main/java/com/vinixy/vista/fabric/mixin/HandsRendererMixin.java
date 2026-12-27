package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.HandView;
import com.vinixy.vista.core.Pvp;
import com.vinixy.vista.fabric.VistaClient;
import com.vinixy.vista.fabric.WeaponHand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class HandsRendererMixin {
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V"))
    private void vista$moveHand(CallbackInfo ci, @Local(argsOnly = true) InteractionHand hand,
                                @Local(argsOnly = true) ItemStack item, @Local(argsOnly = true) PoseStack pose,
                                @Local(argsOnly = true) SubmitNodeCollector collector, @Local(argsOnly = true) int light) {
        HandView view = VistaClient.settings().hand;
        Pvp pvp = VistaClient.settings().pvp;
        boolean mainIsRight = Minecraft.getInstance().options.mainHand().get() == HumanoidArm.RIGHT;
        float side = mainIsRight == (hand == InteractionHand.MAIN_HAND) ? 1 : -1;
        if (view.enabled) {
            pose.translate(side * (float) view.x, (float) view.y, (float) view.z);
            vista$scale(pose, side, -0.52F, (float) view.scale);
        }
        if (item.is(Items.SHIELD)) {
            pose.translate(0, -(float) pvp.lowShield, 0);
        } else if (item.is(Items.TOTEM_OF_UNDYING)) {
            // Around a higher point, or a small totem would sink below the screen.
            vista$scale(pose, side, -0.38F, (float) pvp.heldTotem);
        }
        WeaponHand.from(pose);
        if (hand == InteractionHand.OFF_HAND) {
            WeaponHand.beside(pose, collector, side < 0, light);
        }
    }

    /** Scales around where the game rests the hand. Scaling around the eye would not change its size on screen. */
    @Unique
    private static void vista$scale(PoseStack pose, float side, float restY, float scale) {
        float restX = side * 0.56F;
        float restZ = -0.72F;
        pose.translate(restX, restY, restZ);
        pose.scale(scale, scale, scale);
        pose.translate(-restX, -restY, -restZ);
    }
}
