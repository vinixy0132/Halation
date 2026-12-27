package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vinixy.vista.fabric.SkinFont;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Typing into a text field measures its letters. */
@Mixin(KeyboardHandler.class)
abstract class SkinKeyboardMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @WrapMethod(method = "keyPress")
    private void vista$press(long window, int key, int scancode, int action, int modifiers, Operation<Void> original) {
        SkinFont.in(minecraft.screen, () -> original.call(window, key, scancode, action, modifiers));
    }

    @WrapMethod(method = "charTyped")
    private void vista$type(long window, int character, int modifiers, Operation<Void> original) {
        SkinFont.in(minecraft.screen, () -> original.call(window, character, modifiers));
    }
}
