package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.Falls;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
abstract class FeelItemMixin {
    private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL"))
    private void vista$read(ItemEntity item, ItemEntityRenderState state, float partial, CallbackInfo ci) {
        Falls.read(item, state);
    }

    @WrapOperation(method = SUBMIT, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void vista$lie(PoseStack pose, float x, float y, float z, Operation<Void> original,
                           @Local(argsOnly = true) ItemEntityRenderState state) {
        if (!Falls.place(pose, state)) {
            original.call(pose, x, y, z);
        }
    }

    @ModifyExpressionValue(method = SUBMIT, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"))
    private float vista$still(float spin, @Local(argsOnly = true) ItemEntityRenderState state) {
        return Falls.falling(state) ? 0 : spin;
    }
}
