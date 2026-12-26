package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.vinixy.vista.fabric.ViewMotion;
import com.vinixy.vista.fabric.ViewPass;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class FeelViewMixin {
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V"))
    private void vista$world(CallbackInfo ci, @Local CameraRenderState camera, @Local Matrix4f projection) {
        ViewMotion.world(projection, camera.viewRotationMatrix, camera.pos);
    }

    @Inject(method = "renderItemInHand", at = @At("RETURN"))
    private void vista$glass(CallbackInfo ci, @Local(argsOnly = true) GpuTextureView depth) {
        if (ViewMotion.wantsGlass()) {
            ViewPass.glass(depth);
        }
    }
}
