package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.MenuSkin;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class SkinGuiMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void vista$frame(CallbackInfo info) {
        MenuSkin.frame();
    }
}
