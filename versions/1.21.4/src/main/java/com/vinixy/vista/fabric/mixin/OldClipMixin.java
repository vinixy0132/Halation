package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.OldScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
abstract class OldClipMixin {
    @Inject(method = "applyScissor", at = @At("HEAD"))
    private void vista$clip(ScreenRectangle area, CallbackInfo ci) {
        OldScreen.clipped(area);
    }
}
