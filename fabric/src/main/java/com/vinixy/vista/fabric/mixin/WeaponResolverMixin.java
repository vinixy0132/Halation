package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.WeaponSkins;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
abstract class WeaponResolverMixin {
    /** The game has just collected what an item looks like. Your own weapons get their finish on top. */
    @Inject(method = "updateForTopItem", at = @At("TAIL"))
    private void vista$finish(ItemStackRenderState state, ItemStack item, ItemDisplayContext context, Level level,
                              ItemOwner owner, int seed, CallbackInfo ci) {
        WeaponSkins.dress(state, item, context, owner);
    }
}
