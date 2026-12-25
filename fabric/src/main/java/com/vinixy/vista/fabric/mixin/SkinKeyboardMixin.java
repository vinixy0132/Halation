package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vinixy.vista.fabric.SkinFont;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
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
    private void vista$press(long window, int action, KeyEvent event, Operation<Void> original) {
        SkinFont.in(minecraft.gui.screen(), () -> original.call(window, action, event));
    }

    @WrapMethod(method = "charTyped")
    private void vista$type(long window, CharacterEvent event, Operation<Void> original) {
        SkinFont.in(minecraft.gui.screen(), () -> original.call(window, event));
    }
}
