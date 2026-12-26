package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.vinixy.vista.fabric.Gliding;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
abstract class FeelHotbarMixin {
    /** The first picture is the bar, the second the frame around the chosen slot. */
    @WrapOperation(method = "extractItemHotbar", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void vista$frame(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width,
                             int height, Operation<Void> original, @Local Player player) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(Gliding.selection(player.getInventory().getSelectedSlot()), 0);
        original.call(graphics, pipeline, sprite, x, y, width, height);
        graphics.pose().popMatrix();
    }

    /** number counts the slots from 1; the other hand comes last. */
    @WrapOperation(method = "extractItemHotbar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Hud;extractSlot(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/client/DeltaTracker;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;I)V"))
    private void vista$item(Hud self, GuiGraphicsExtractor graphics, int x, int y, DeltaTracker delta, Player player,
                            ItemStack item, int number, Operation<Void> original) {
        boolean lifted = Gliding.lift(graphics.pose(), number - 1, player.getInventory().getSelectedSlot(), x, y);
        original.call(self, graphics, x, y, delta, player, item, number);
        if (lifted) {
            graphics.pose().popMatrix();
        }
    }
}
