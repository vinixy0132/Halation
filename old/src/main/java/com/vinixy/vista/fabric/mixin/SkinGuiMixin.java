package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.MenuSkin;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class SkinGuiMixin {
    /** Before the first part of the interface is drawn. */
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/render/state/GuiRenderState;reset()V"))
    private void vista$frame(CallbackInfo info) {
        MenuSkin.frame();
    }
}
