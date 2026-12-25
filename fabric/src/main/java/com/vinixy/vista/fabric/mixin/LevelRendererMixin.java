package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.BlockOutline;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    /** The second call draws the outline itself. The first is the extra line for the high contrast option. */
    @WrapOperation(method = "submitBlockOutline", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;submitHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/state/level/BlockOutlineRenderState;IFZ)V"))
    private void vista$outline(LevelRenderer self, PoseStack pose, SubmitNodeCollector collector, RenderType type,
                               BlockOutlineRenderState state, int color, float width, boolean translucent,
                               Operation<Void> original) {
        BlockOutline outline = VistaClient.settings().outline;
        original.call(self, pose, collector, type, state, outline.enabled ? outline.color : color,
                outline.enabled ? (float) outline.width : width, translucent);
    }
}
