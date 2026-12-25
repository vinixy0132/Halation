package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vinixy.vista.fabric.MenuSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ToastManager.class)
abstract class SkinToastMixin {
    @WrapMethod(method = "extractRenderState")
    private void vista$toasts(GuiGraphicsExtractor graphics, Operation<Void> original) {
        MenuSkin.toasts(() -> original.call(graphics));
    }
}
