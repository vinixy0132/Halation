package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.MenuSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
abstract class SkinListMixin {
    @Inject(method = "renderSelection", at = @At("HEAD"), cancellable = true)
    private void vista$row(GuiGraphics graphics, int top, int width, int height, int outline, int inside, CallbackInfo info) {
        AbstractWidget list = (AbstractWidget) (Object) this;
        // The game outlines the row in white while the keyboard is in the list.
        if (MenuSkin.row(graphics, list.getX() + (list.getWidth() - width) / 2, top - 2, width, height + 4, outline == -1)) {
            info.cancel();
        }
    }
}
