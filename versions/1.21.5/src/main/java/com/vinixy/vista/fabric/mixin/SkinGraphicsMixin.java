package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.fabric.MenuSkin;
import com.vinixy.vista.fabric.SkinFont;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** All sprites, whole pictures and writing of the interface pass through these. */
@Mixin(GuiGraphics.class)
abstract class SkinGraphicsMixin {
    @Inject(method = "blitSprite(Ljava/util/function/Function;Lnet/minecraft/resources/ResourceLocation;IIIII)V",
            at = @At("HEAD"), cancellable = true)
    private void vista$sprite(Function<ResourceLocation, RenderType> pipeline, ResourceLocation sprite, int x, int y,
                              int width, int height, int color, CallbackInfo info) {
        if (MenuSkin.sprite((GuiGraphics) (Object) this, pipeline, sprite, x, y, width, height, color)) {
            info.cancel();
        }
    }

    @Inject(method = "blitSprite(Ljava/util/function/Function;Lnet/minecraft/resources/ResourceLocation;IIIIIIII)V",
            at = @At("HEAD"), cancellable = true)
    private void vista$region(Function<ResourceLocation, RenderType> pipeline, ResourceLocation sprite, int spriteWidth,
                              int spriteHeight, int u, int v, int x, int y, int width, int height, CallbackInfo info) {
        if (MenuSkin.region((GuiGraphics) (Object) this, pipeline, sprite, spriteWidth, spriteHeight, u, v, x, y,
                width, height, Colors.WHITE)) {
            info.cancel();
        }
    }

    @ModifyVariable(method = "innerBlit(Ljava/util/function/Function;Lnet/minecraft/resources/ResourceLocation;IIIIFFFFI)V",
            at = @At("HEAD"), argsOnly = true)
    private ResourceLocation vista$page(ResourceLocation picture) {
        return MenuSkin.page(picture);
    }

    /** The game leaves the first two digits out where a colour is not see-through. */
    @ModifyVariable(method = {"drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I",
            "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I"}, at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int vista$text(int color) {
        return MenuSkin.text(color >>> 26 == 0 ? color | 0xFF000000 : color);
    }

    /** The number of items in a slot looks the same in a container as in the hotbar. */
    @WrapMethod(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V")
    private void vista$count(Font font, ItemStack stack, int x, int y, String count, Operation<Void> original) {
        SkinFont.out(() -> original.call(font, stack, x, y, count));
    }

    /** White numbers get lost on crystals and cobwebs, so they have a dark edge all around. */
    @WrapOperation(method = "renderItemCount", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I"))
    private int vista$edge(GuiGraphics graphics, Font font, String count, int x, int y, int color, boolean shadow,
                            Operation<Integer> original) {
        boolean edge = MenuSkin.on();
        for (int i = 0; edge && i < 9; i++) {
            if (i != 4) {
                original.call(graphics, font, count, x + i % 3 - 1, y + i / 3 - 1, 0xFF14101C, false);
            }
        }
        return original.call(graphics, font, count, x, y, color, shadow && !edge);
    }
}
