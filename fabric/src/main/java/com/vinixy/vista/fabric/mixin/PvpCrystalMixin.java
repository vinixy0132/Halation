package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EndCrystalRenderer.class)
abstract class PvpCrystalMixin {
    /** The moment at which a crystal is lowest. Nothing but its movement depends on its age. */
    private static final float LOWEST = (float) (Math.PI * 1.5 / 0.2);

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/boss/enderdragon/EndCrystal;Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;F)V",
            at = @At("TAIL"))
    private void vista$still(EndCrystal crystal, EndCrystalRenderState state, float partial, CallbackInfo ci) {
        if (VistaClient.settings().pvp.crystalStill) {
            state.ageInTicks = LOWEST;
        }
    }

    /** Only the look: where it can be hit stays the same. It shrinks towards the ground it stands on. */
    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private void vista$size(PoseStack pose, float x, float y, float z, Operation<Void> original) {
        float size = (float) Math.clamp(VistaClient.settings().pvp.crystalSize, 0.5, 1);
        original.call(pose, x * size, y * size, z * size);
    }
}
