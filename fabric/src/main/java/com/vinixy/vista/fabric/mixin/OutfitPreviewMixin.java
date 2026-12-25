package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.OutfitWear;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GuiEntityRenderer.class)
abstract class OutfitPreviewMixin {
    /** The player in the inventory is seen from the front of the screen, not from the camera. */
    @WrapMethod(method = "renderToTexture(Lnet/minecraft/client/renderer/state/gui/pip/GuiEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V")
    private void vista$picture(GuiEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                               Operation<Void> original) {
        OutfitWear.picture(true);
        try {
            original.call(state, pose, collector);
        } finally {
            OutfitWear.picture(false);
        }
    }
}
