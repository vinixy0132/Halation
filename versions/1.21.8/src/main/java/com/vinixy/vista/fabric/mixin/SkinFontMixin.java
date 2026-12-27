package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vinixy.vista.fabric.SkinFont;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Font.class)
abstract class SkinFontMixin implements SkinFont.Letters {
    @Shadow
    @Final
    private Function<ResourceLocation, FontSet> fonts;

    @ModifyReturnValue(method = "getFontSet", at = @At("RETURN"))
    private FontSet vista$letters(FontSet own, ResourceLocation name) {
        return SkinFont.letters(fonts, name, own);
    }

    @Override
    public Function<ResourceLocation, FontSet> vista$provider() {
        return fonts;
    }
}
