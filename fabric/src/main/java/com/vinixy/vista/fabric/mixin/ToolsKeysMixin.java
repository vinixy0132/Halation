package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.fabric.Clicks;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the HUD about every press of a button. It only listens. */
@Mixin(KeyMapping.class)
abstract class ToolsKeysMixin {
    @Inject(method = "set", at = @At("HEAD"))
    private static void vista$button(InputConstants.Key key, boolean down, CallbackInfo info) {
        Clicks.button(key, down);
    }

    @Inject(method = "releaseAll", at = @At("HEAD"))
    private static void vista$letGo(CallbackInfo info) {
        Clicks.letGo();
    }
}
