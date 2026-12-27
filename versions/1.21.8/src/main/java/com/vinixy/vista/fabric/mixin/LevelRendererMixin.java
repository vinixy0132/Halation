package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vinixy.vista.core.BlockOutline;
import com.vinixy.vista.fabric.RenderSetup;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @ModifyExpressionValue(method = "renderBlockOutline", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/RenderType;lines()Lnet/minecraft/client/renderer/RenderType;"))
    private RenderType vista$width(RenderType lines) {
        BlockOutline outline = VistaClient.settings().outline;
        return outline.enabled ? RenderSetup.lines((float) outline.width) : lines;
    }

    /** The second call draws the outline itself. The first is the extra line for the high contrast option. */
    @WrapOperation(method = "renderBlockOutline", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)V"))
    private void vista$outline(LevelRenderer self, PoseStack pose, VertexConsumer lines, Entity eye, double x,
                               double y, double z, BlockPos at, BlockState state, int color, Operation<Void> original) {
        BlockOutline outline = VistaClient.settings().outline;
        original.call(self, pose, lines, eye, x, y, z, at, state, outline.enabled ? outline.color : color);
    }
}
