package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.vinixy.vista.fabric.ViewMotion;
import com.vinixy.vista.fabric.ViewPass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class FeelViewMixin {
    @Shadow
    @Final
    private FeatureRenderDispatcher featureRenderDispatcher;
    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZLnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;)V"))
    private void vista$world(CallbackInfo ci, @Local CameraRenderState camera, @Local Matrix4f projection) {
        ViewMotion.world(projection, camera.viewRotationMatrix, camera.pos);
    }

    /** The game draws the hands together with the fire and water in front of the eyes, which are not glass. */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;renderScreenEffect(ZZFLnet/minecraft/client/renderer/SubmitNodeCollector;Z)V"))
    private void vista$glass(CallbackInfo ci) {
        if (ViewMotion.wantsGlass()) {
            featureRenderDispatcher.renderAllFeatures();
            renderBuffers.bufferSource().endBatch();
            ViewPass.glass(Minecraft.getInstance().getMainRenderTarget().getDepthTextureView());
        }
    }
}
