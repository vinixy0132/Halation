package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.vinixy.vista.fabric.ElytraWings;
import com.vinixy.vista.fabric.OutfitWear;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game shows its own capes on elytra. This does the same for the one worn here. */
@Mixin(WingsLayer.class)
abstract class ElytraCapeMixin {
    @Inject(method = "getPlayerElytraTexture", at = @At("HEAD"), cancellable = true)
    private static void vista$cape(HumanoidRenderState state, CallbackInfoReturnable<Identifier> cir) {
        Identifier cape = OutfitWear.elytra(state);
        if (cape != null) {
            cir.setReturnValue(cape);
        }
    }

    @ModifyExpressionValue(
            method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
                    + "ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/layers/WingsLayer;"
                    + "elytraModel:Lnet/minecraft/client/model/object/equipment/ElytraModel;"))
    private ElytraModel vista$ownHalves(ElytraModel wings, @Local(argsOnly = true) HumanoidRenderState state) {
        return OutfitWear.elytra(state) == null ? wings : ElytraWings.model();
    }
}
