package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vinixy.vista.fabric.MenuSkin;
import com.vinixy.vista.fabric.SkinFont;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(Screen.class)
abstract class SkinScreenMixin {
    @ModifyConstant(method = "extractTransparentBackground", constant = {@Constant(intValue = 0xC0101010),
        @Constant(intValue = 0xD0101010)})
    private int vista$veil(int color) {
        return MenuSkin.veil(color);
    }

    @WrapMethod(method = "init(II)V")
    private void vista$init(int width, int height, Operation<Void> original) {
        SkinFont.in((Screen) (Object) this, () -> original.call(width, height));
    }

    @WrapMethod(method = "rebuildWidgets")
    private void vista$rebuild(Operation<Void> original) {
        SkinFont.in((Screen) (Object) this, () -> original.call());
    }

    @WrapMethod(method = "resize")
    private void vista$resize(int width, int height, Operation<Void> original) {
        SkinFont.in((Screen) (Object) this, () -> original.call(width, height));
    }

    @WrapMethod(method = "extractRenderStateWithTooltipAndSubtitles")
    private void vista$draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, Operation<Void> original) {
        SkinFont.in((Screen) (Object) this, () -> original.call(graphics, mouseX, mouseY, delta));
    }
}
