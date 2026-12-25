package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class ToolsNameMixin {
    @ModifyReturnValue(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("RETURN"))
    private boolean vista$ownName(boolean shown, LivingEntity entity, double distance) {
        Minecraft minecraft = Minecraft.getInstance();
        return shown || entity == minecraft.player && VistaClient.settings().tools.ownName
                && !minecraft.options.getCameraType().isFirstPerson() && minecraft.gui.screen() == null
                && !minecraft.gui.hud.isHidden() && !entity.isInvisible();
    }
}
