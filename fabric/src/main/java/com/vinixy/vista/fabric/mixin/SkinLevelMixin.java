package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.MenuSkin;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ContextualBar.class)
interface SkinLevelMixin {
    @ModifyExpressionValue(method = "extractExperienceLevel", at = @At(value = "CONSTANT", args = "intValue=-8323296"))
    private static int vista$level(int color) {
        return MenuSkin.level(color);
    }
}
