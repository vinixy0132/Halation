package com.vinixy.vista.fabric.mixin;

import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ItemEntityRenderer.class)
public interface OldBoxAccessor {
    /** How large an item is. */
    @Invoker("calculateModelBoundingBox")
    static AABB vista$box(ItemStackRenderState item) {
        throw new AssertionError();
    }
}
