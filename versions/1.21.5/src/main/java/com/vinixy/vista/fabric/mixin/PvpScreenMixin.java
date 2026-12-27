package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;

/** Keeps burning from covering the view. */
@Mixin(ScreenEffectRenderer.class)
abstract class PvpScreenMixin {
    @WrapMethod(method = "renderFire")
    private static void vista$lowFire(PoseStack pose, MultiBufferSource buffers,
                                      Operation<Void> original) {
        pose.pushPose();
        // The flames stand so close to the eye that moving them by a third of a block hides them.
        pose.translate(0, -0.6 * VistaClient.settings().pvp.lowFire, 0);
        original.call(pose, buffers);
        pose.popPose();
    }
}
