package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.SkyPainter;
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
        SkyPainter.draw();
    }

    @ModifyVariable(method = {"renderSun", "renderMoon"}, at = @At("HEAD"), argsOnly = true)
    private float vista$hideBodies(float visible) {
        return visible * SkyPainter.bodies();
    }
}
