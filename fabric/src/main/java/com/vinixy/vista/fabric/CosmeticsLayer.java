package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Draws the chosen cosmetics on the player, and on others who share theirs. */
public final class CosmeticsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public CosmeticsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    static boolean isMe(AvatarRenderState state) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && state.id == minecraft.player.getId();
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yaw, float pitch) {
        OutfitWear wear = OutfitWear.of(state);
        // Nobody may be given away by what they wear.
        if (wear != null && !state.isInvisible && !state.isSpectator) {
            wear.suit.submit(pose, collector, light, state, wear.visuals());
            wear.submit(pose, collector, light, state, getParentModel());
        }
    }
}
