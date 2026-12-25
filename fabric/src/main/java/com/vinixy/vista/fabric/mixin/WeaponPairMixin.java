package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.WeaponLook;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Push daggers come in pairs, so an empty second hand shows one too. */
@Mixin(FirstPersonHandsAndItems.class)
abstract class WeaponPairMixin {
    @Shadow
    private ItemStack mainHandItem;

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/player/FirstPersonHandsAndItems;offHandItem:Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack vista$secondDagger(ItemStack held) {
        return WeaponLook.other(mainHandItem, held);
    }
}
