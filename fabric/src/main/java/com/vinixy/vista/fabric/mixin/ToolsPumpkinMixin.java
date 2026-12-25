package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
abstract class ToolsPumpkinMixin {
    /** The first call draws what is worn on the head, the second powder snow. */
    @WrapOperation(method = "extractCameraOverlays", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/Hud;extractTextureOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;F)V"))
    private void vista$pumpkin(Hud self, GuiGraphicsExtractor graphics, Identifier picture, float alpha,
                               Operation<Void> original) {
        float strength = picture.getPath().contains("pumpkin") ? (float) VistaClient.settings().tools.pumpkin : 1;
        if (strength > 0) {
            original.call(self, graphics, picture, alpha * strength);
        }
    }
}
