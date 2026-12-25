package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.MenuSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Panorama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Panorama.class)
abstract class SkinPanoramaMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void vista$backdrop(GuiGraphicsExtractor graphics, int width, int height, CallbackInfo info) {
        if (MenuSkin.backdrop(graphics, width, height)) {
            info.cancel();
        }
    }
}
