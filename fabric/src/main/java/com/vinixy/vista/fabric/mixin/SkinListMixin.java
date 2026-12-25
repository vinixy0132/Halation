package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.MenuSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.layouts.LayoutElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
abstract class SkinListMixin {
    @Inject(method = "extractSelection", at = @At("HEAD"), cancellable = true)
    private void vista$row(GuiGraphicsExtractor graphics, @Coerce LayoutElement entry, int outline,
                           CallbackInfo info) {
        // The game outlines the row in white while the keyboard is in the list.
        if (MenuSkin.row(graphics, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight(), outline == -1)) {
            info.cancel();
        }
    }
}
