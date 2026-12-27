package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.OutfitWear;
import com.vinixy.vista.fabric.SubmitNodeCollector;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InventoryScreen.class)
abstract class OutfitPreviewMixin {
    /** The player in the inventory is seen from the front of the screen, not from the camera. */
    @WrapOperation(method = "renderEntityInInventory", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawSpecial(Ljava/util/function/Consumer;)V"))
    private static void vista$picture(GuiGraphics graphics, Consumer<MultiBufferSource> figure, Operation<Void> original) {
        OutfitWear.picture(true);
        try {
            original.call(graphics, (Consumer<MultiBufferSource>) source -> {
                SubmitNodeCollector.begin(source);
                figure.accept(source);
                SubmitNodeCollector.end((MultiBufferSource.BufferSource) source);
            });
        } finally {
            OutfitWear.picture(false);
        }
    }
}
