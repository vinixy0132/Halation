package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.vinixy.vista.fabric.SkyPainter;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
    /** The fog has its place, and the game has not begun to draw yet. */
    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFog(Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V"))
    private void vista$prepareSky(CallbackInfo ci) {
        SkyPainter.paint();
    }

    /** Right after the plain sky colour, so the game's sun, moon and stars still appear in front if they are kept. */
    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/SkyRenderer;renderSkyDisc(Lcom/mojang/renderpearl/api/commands/RenderPass;Lorg/joml/Vector3fc;)V"))
    private void vista$showSky(CallbackInfo ci, @Local RenderPass pass) {
        SkyPainter.draw(pass);
    }

    @ModifyVariable(method = {"renderSun", "renderMoon"}, at = @At("HEAD"), argsOnly = true)
    private float vista$hideBodies(float visible) {
        return visible * SkyPainter.bodies();
    }
}
