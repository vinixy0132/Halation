package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.MenuSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
abstract class SkinLevelLoadingMixin {
    @Inject(method = "drawProgressBar", at = @At("HEAD"), cancellable = true)
    private void vista$bar(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float amount,
                           CallbackInfo info) {
        // The game's bar is two pixels high, which is too thin for round ends.
        if (MenuSkin.bar(graphics, x - 1, y - 2, width + 2, height + 4, amount)) {
            info.cancel();
        }
    }
}
