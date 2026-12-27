package com.vinixy.vista.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;

/** A player in a menu, lit from the front and without a shadow, like in the inventory. */
final class Portrait {
    private Portrait() {
    }

    static EntityRenderState of(LivingEntity who) {
        EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(who).createRenderState(who, 1);
        state.lightCoords = LightTexture.FULL_BRIGHT;
        state.hitboxesRenderState = null;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        return state;
    }
}
