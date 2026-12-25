package com.vinixy.vista.fabric.mixin;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(InventoryScreen.class)
public interface InventoryScreenAccessor {
    @Invoker("extractRenderState")
    static EntityRenderState vista$renderState(LivingEntity entity) {
        throw new AssertionError();
    }
}
