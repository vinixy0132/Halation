package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vinixy.vista.fabric.SkinFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Clicking into a text field measures its letters. */
@Mixin(MouseHandler.class)
abstract class SkinMouseMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @WrapMethod(method = "onPress")
    private void vista$click(long window, int button, int action, int modifiers, Operation<Void> original) {
        SkinFont.in(minecraft.screen, () -> original.call(window, button, action, modifiers));
    }

    @WrapMethod(method = "handleAccumulatedMovement")
    private void vista$drag(Operation<Void> original) {
        SkinFont.in(minecraft.screen, () -> original.call());
    }
}
