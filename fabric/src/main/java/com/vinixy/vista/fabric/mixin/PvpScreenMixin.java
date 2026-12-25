package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps burning and a used totem from covering the view. */
@Mixin(ScreenEffectRenderer.class)
abstract class PvpScreenMixin {
    @WrapMethod(method = "submitFire")
    private static void vista$lowFire(PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite,
                                      Operation<Void> original) {
        pose.pushPose();
        // The flames stand so close to the eye that moving them by a third of a block hides them.
        pose.translate(0, -0.6 * VistaClient.settings().pvp.lowFire, 0);
        original.call(pose, collector, sprite);
        pose.popPose();
    }

    @WrapOperation(method = "renderItemActivationAnimation", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private void vista$popSize(PoseStack pose, float x, float y, float z, Operation<Void> original) {
        float size = (float) VistaClient.settings().pvp.popSize;
        original.call(pose, x * size, y * size, z * size);
    }
}
