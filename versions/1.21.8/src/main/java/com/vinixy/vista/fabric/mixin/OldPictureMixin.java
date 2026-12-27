package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.SubmitNodeCollector;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The player in the inventory. */
@Mixin(GuiEntityRenderer.class)
abstract class OldPictureMixin extends PictureInPictureRenderer<GuiEntityRenderState> {
    private OldPictureMixin(MultiBufferSource.BufferSource source) {
        super(source);
    }

    @Inject(method = "renderToTexture(Lnet/minecraft/client/gui/render/state/pip/GuiEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
            at = @At("HEAD"))
    private void vista$begin(GuiEntityRenderState state, PoseStack pose, CallbackInfo ci) {
        SubmitNodeCollector.begin(bufferSource);
    }

    @Inject(method = "renderToTexture(Lnet/minecraft/client/gui/render/state/pip/GuiEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
            at = @At("TAIL"))
    private void vista$end(GuiEntityRenderState state, PoseStack pose, CallbackInfo ci) {
        SubmitNodeCollector.end(bufferSource);
    }
}
