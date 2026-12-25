package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.SkinBrand;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TitleScreen.class)
abstract class SkinTitleMixin {
    /** Goes with the version line, which fades in with the rest of the screen. */
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"))
    private void vista$brand(GuiGraphicsExtractor graphics, Font font, String version, int x, int y, int color,
                             Operation<Void> original) {
        SkinBrand.draw(graphics, (color >>> 24) / 255.0);
        original.call(graphics, font, version, x, y, color);
    }
}
