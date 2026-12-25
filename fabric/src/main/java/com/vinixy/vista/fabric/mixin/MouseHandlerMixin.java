package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.FreeView;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void vista$turn(LocalPlayer player, double x, double y, Operation<Void> turn) {
        double slowX = VistaClient.zoomMouse(x);
        double slowY = VistaClient.zoomMouse(y);
        if (!FreeView.turn(slowX, slowY)) {
            turn.call(player, slowX, slowY);
        }
    }
}
