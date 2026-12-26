package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.vinixy.vista.fabric.Gliding;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
abstract class FeelChatMixin {
    @Shadow
    @Final
    private List<GuiMessage.Line> trimmedMessages;
    @Shadow
    private int chatScrollbarPos;
    /** All lines are made again when the chat changes its size. */
    @Unique
    private boolean vista$again;

    @Inject(method = "refreshTrimmedMessages", at = @At("HEAD"))
    private void vista$again(CallbackInfo ci) {
        vista$again = true;
    }

    @Inject(method = "refreshTrimmedMessages", at = @At("RETURN"))
    private void vista$done(CallbackInfo ci) {
        vista$again = false;
    }

    @Inject(method = "addMessageToDisplayQueue", at = @At("TAIL"))
    private void vista$slide(CallbackInfo ci) {
        // Someone who reads older messages keeps them where they are.
        if (vista$again || chatScrollbarPos > 0) {
            return;
        }
        int lines = 1;
        while (lines < trimmedMessages.size() && !trimmedMessages.get(lines).endOfEntry()) {
            lines++;
        }
        Gliding.lines(lines);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
            at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lorg/joml/Matrix3x2fStack;pushMatrix()Lorg/joml/Matrix3x2fStack;"))
    private void vista$move(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor graphics) {
        graphics.pose().translate(0, Gliding.chat());
    }
}
