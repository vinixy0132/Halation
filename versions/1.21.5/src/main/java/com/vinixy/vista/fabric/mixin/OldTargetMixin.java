package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.vinixy.vista.fabric.MenuScene;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets the figure in the menu be drawn into a picture of its own. */
@Mixin(Minecraft.class)
abstract class OldTargetMixin {
    @ModifyReturnValue(method = "getMainRenderTarget", at = @At("RETURN"))
    private RenderTarget vista$stage(RenderTarget screen) {
        return MenuScene.target() == null ? screen : MenuScene.target();
    }
}
