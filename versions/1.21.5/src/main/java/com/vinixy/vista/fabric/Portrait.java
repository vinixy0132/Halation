package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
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

    static void draw(EntityRenderState state, double up, PoseStack pose, MultiBufferSource source) {
        Minecraft.getInstance().getEntityRenderDispatcher().render(state, 0, up, 0, pose, source, LightTexture.FULL_BRIGHT);
    }
}
