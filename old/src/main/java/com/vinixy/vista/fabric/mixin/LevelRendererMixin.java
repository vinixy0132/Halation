package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vinixy.vista.core.BlockOutline;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.BlockOutlineRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    /** The second call draws the outline itself. The first is the extra line for the high contrast option. */
    @WrapOperation(method = "renderBlockOutline", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;DDDLnet/minecraft/client/renderer/state/BlockOutlineRenderState;IF)V"))
    private void vista$outline(LevelRenderer self, PoseStack pose, VertexConsumer lines, double x, double y, double z,
                               BlockOutlineRenderState state, int color, float width, Operation<Void> original) {
        BlockOutline outline = VistaClient.settings().outline;
        original.call(self, pose, lines, x, y, z, state, outline.enabled ? outline.color : color,
                outline.enabled ? (float) outline.width : width);
    }
}
