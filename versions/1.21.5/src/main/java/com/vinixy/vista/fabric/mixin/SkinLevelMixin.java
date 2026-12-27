package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.MenuSkin;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
abstract class SkinLevelMixin {
    @ModifyExpressionValue(method = "renderExperienceLevel", at = @At(value = "CONSTANT", args = "intValue=8453920"))
    private int vista$level(int color) {
        return MenuSkin.level(color);
    }
}
