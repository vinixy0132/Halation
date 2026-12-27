package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A player in a menu, without the boxes of F3+B. */
final class Portrait {
    /** This version of the game does not say who a picture belongs to, so it is remembered. */
    private static EntityRenderer<?, ?> drawer;

    private Portrait() {
    }

    static EntityRenderState of(LivingEntity who) {
        EntityRenderer<? super LivingEntity, ?> of = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(who);
        drawer = of;
        return of.createRenderState(who, 1);
    }

    @SuppressWarnings("unchecked")
    static void draw(EntityRenderState state, double up, PoseStack pose, MultiBufferSource source) {
        var how = (EntityRenderer<?, EntityRenderState>) drawer;
        Vec3 off = how.getRenderOffset(state);
        pose.pushPose();
        pose.translate(off.x, up + off.y, off.z);
        how.render(state, pose, source, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
