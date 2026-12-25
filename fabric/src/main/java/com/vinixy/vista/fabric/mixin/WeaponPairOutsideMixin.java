package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.VistaClient;
import com.vinixy.vista.fabric.WeaponLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The second push dagger as you see it on yourself from outside. */
@Mixin(ArmedEntityRenderState.class)
abstract class WeaponPairOutsideMixin {
    @WrapOperation(method = "extractArmedEntityRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getItemHeldByArm(Lnet/minecraft/world/entity/HumanoidArm;)"
            + "Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack vista$secondDagger(LivingEntity who, HumanoidArm arm, Operation<ItemStack> held) {
        ItemStack item = held.call(who, arm);
        return who == Minecraft.getInstance().player && arm != who.getMainArm() && VistaClient.settings().weapons.outside
                ? WeaponLook.other(who.getMainHandItem(), item) : item;
    }
}
