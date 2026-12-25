package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.SkinFont;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiTextRenderState.class)
abstract class SkinTextMixin {
    @Shadow
    @Final
    @Mutable
    private Font font;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void vista$letters(CallbackInfo info) {
        font = SkinFont.carry(font);
    }
}
