package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.vinixy.vista.core.Crosshair;
import com.vinixy.vista.fabric.GuiCanvas;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
abstract class HudMixin {
    /** Swaps only the crosshair image, so the attack indicator and the game's own hiding rules still apply. */
    @WrapOperation(method = "extractCrosshair", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void vista$crosshair(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite,
                                 int x, int y, int width, int height, Operation<Void> original) {
        Crosshair crosshair = VistaClient.settings().crosshair;
        if (crosshair.enabled) {
            crosshair.draw(new GuiCanvas(graphics), x + width / 2, y + height / 2);
        } else {
            original.call(graphics, pipeline, sprite, x, y, width, height);
        }
    }
}
