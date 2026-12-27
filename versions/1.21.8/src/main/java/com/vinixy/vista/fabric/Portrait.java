package com.vinixy.vista.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;

/** A player in a menu, without the boxes of F3+B. */
final class Portrait {
    private Portrait() {
    }

    static EntityRenderState of(LivingEntity who) {
        EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(who).createRenderState(who, 1);
        state.hitboxesRenderState = null;
        return state;
    }
}
