package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.WorldLook;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric's event for the end of the world comes while the game still draws into it, so nothing else can be drawn there. */
@Mixin(LevelRenderer.class)
abstract class WorldEndMixin {
    @Shadow @Final private GameRenderer gameRenderer;
    @Shadow @Final private LevelRenderState levelRenderState;

    @Inject(method = "executeOutline", at = @At("HEAD"))
    private void vista$finish(CallbackInfo ci) {
        WorldLook.finish(gameRenderer, levelRenderState.cloudHeight);
    }
}
