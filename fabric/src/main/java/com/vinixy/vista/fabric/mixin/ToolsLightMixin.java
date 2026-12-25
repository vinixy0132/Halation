package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.ToolKit;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
abstract class ToolsLightMixin {
    @Inject(method = "extract", at = @At("TAIL"))
    private void vista$fullbright(LightmapRenderState state, float partial, CallbackInfo ci) {
        // The Darkness effect still works because the game applies it afterwards.
        state.ambientColor = new Vector3f(state.ambientColor).lerp(new Vector3f(1), ToolKit.lift());
    }
}
