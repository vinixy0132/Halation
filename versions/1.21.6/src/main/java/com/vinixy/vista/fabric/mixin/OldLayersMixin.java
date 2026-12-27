package com.vinixy.vista.fabric.mixin;

import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** 1.21.6 lays menus in layers so thin that writing shines through the panel above it. The game itself made them 100 times as thick in 1.21.7. */
@Mixin(GuiRenderer.class)
abstract class OldLayersMixin {
    @ModifyArg(method = "addElementToMesh", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/render/state/GuiElementRenderState;buildVertices(Lcom/mojang/blaze3d/vertex/VertexConsumer;F)V"))
    private float vista$apart(float depth) {
        return depth * 100;
    }
}
