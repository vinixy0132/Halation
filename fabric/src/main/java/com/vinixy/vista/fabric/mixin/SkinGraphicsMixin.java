package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.vinixy.vista.fabric.MenuSkin;
import com.vinixy.vista.fabric.SkinFont;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** All sprites, whole pictures and writing of the interface pass through these. */
@Mixin(GuiGraphicsExtractor.class)
abstract class SkinGraphicsMixin {
    @Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
            at = @At("HEAD"), cancellable = true)
    private void vista$sprite(RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height, int color,
                              CallbackInfo info) {
        if (MenuSkin.sprite((GuiGraphicsExtractor) (Object) this, pipeline, sprite, x, y, width, height, color)) {
            info.cancel();
        }
    }

    @Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V",
            at = @At("HEAD"), cancellable = true)
    private void vista$region(RenderPipeline pipeline, Identifier sprite, int spriteWidth, int spriteHeight, int u, int v,
                              int x, int y, int width, int height, int color, CallbackInfo info) {
        if (MenuSkin.region((GuiGraphicsExtractor) (Object) this, pipeline, sprite, spriteWidth, spriteHeight, u, v, x, y,
                width, height, color)) {
            info.cancel();
        }
    }

    @ModifyVariable(method = "innerBlit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIFFFFI)V",
            at = @At("HEAD"), argsOnly = true)
    private Identifier vista$page(Identifier picture) {
        return MenuSkin.page(picture);
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int vista$text(int color) {
        return MenuSkin.text(color);
    }

    /** The number of items in a slot looks the same in a container as in the hotbar. */
    @WrapMethod(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V")
    private void vista$count(Font font, ItemStack stack, int x, int y, String count, Operation<Void> original) {
        SkinFont.out(() -> original.call(font, stack, x, y, count));
    }

    /** White numbers get lost on crystals and cobwebs, so they have a dark edge all around. */
    @WrapOperation(method = "itemCount", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V"))
    private void vista$edge(GuiGraphicsExtractor graphics, Font font, String count, int x, int y, int color, boolean shadow,
                            Operation<Void> original) {
        boolean edge = MenuSkin.on();
        for (int i = 0; edge && i < 9; i++) {
            if (i != 4) {
                original.call(graphics, font, count, x + i % 3 - 1, y + i / 3 - 1, 0xFF14101C, false);
            }
        }
        original.call(graphics, font, count, x, y, color, shadow && !edge);
    }
}
