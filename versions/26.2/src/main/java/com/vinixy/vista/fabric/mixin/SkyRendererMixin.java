package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.vinixy.vista.fabric.SkyPainter;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
    /** Right after the plain sky colour, so the game's sun, moon and stars still appear in front if they are kept. */
    @Inject(method = "renderSkyDisc", at = @At("TAIL"))
    private void vista$showSky(CallbackInfo ci) {
        SkyPainter.paint();
        RenderTarget screen = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista sky shown",
                screen.getColorTextureView(), Optional.empty(), screen.getDepthTextureView(),
                OptionalDouble.empty())) {
            SkyPainter.draw(pass);
        }
    }

    @ModifyVariable(method = {"renderSun", "renderMoon"}, at = @At("HEAD"), argsOnly = true)
    private float vista$hideBodies(float visible) {
        return visible * SkyPainter.bodies();
    }
}
