package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.MenuSkin;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TutorialToast.class)
abstract class SkinTutorialMixin {
    /** This title brings its colour along, so it can not be changed while it is drawn like the others. */
    @ModifyExpressionValue(method = "<init>(Lnet/minecraft/client/gui/Font;Lnet/minecraft/client/gui/components/toasts/TutorialToast$Icons;Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;ZI)V",
            at = @At(value = "CONSTANT", args = "intValue=-11534256"))
    private int vista$title(int color) {
        return MenuSkin.toastTitle(color);
    }
}
