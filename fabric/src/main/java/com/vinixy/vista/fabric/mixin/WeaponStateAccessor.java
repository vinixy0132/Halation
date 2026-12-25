package com.vinixy.vista.fabric.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface WeaponStateAccessor {
    @Accessor("layers")
    ItemStackRenderState.LayerRenderState[] vista$layers();

    @Accessor("activeLayerCount")
    int vista$count();
}
