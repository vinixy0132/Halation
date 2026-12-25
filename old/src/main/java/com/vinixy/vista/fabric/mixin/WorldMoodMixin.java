package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.vinixy.vista.fabric.WorldLook;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class WorldMoodMixin {
    @Shadow
    @Final
    private CrossFrameResourcePool resourcePool;

    /** First, so that the game's own effects still have the last word. */
    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V"))
    private void vista$mood(CallbackInfo ci) {
        WorldLook.mood(resourcePool);
    }
}
