package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vinixy.vista.fabric.SkinFont;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.network.chat.FontDescription;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Font.class)
abstract class SkinFontMixin implements SkinFont.Letters {
    @Shadow
    @Final
    private Font.Provider provider;

    @ModifyReturnValue(method = "getGlyphSource", at = @At("RETURN"))
    private GlyphSource vista$letters(GlyphSource own, FontDescription description) {
        return SkinFont.letters(provider, description, own);
    }

    @Override
    public Font.Provider vista$provider() {
        return provider;
    }
}
