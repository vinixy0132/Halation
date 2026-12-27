package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;

/** Draws the chosen cosmetics on the player, and on others who share theirs. */
public final class CosmeticsLayer extends RenderLayer<PlayerRenderState, PlayerModel> {
    public CosmeticsLayer(RenderLayerParent<PlayerRenderState, PlayerModel> parent) {
        super(parent);
    }

    static boolean isMe(PlayerRenderState state) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && state.id == minecraft.player.getId();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource source, int light, PlayerRenderState state, float yaw, float pitch) {
        OutfitWear wear = OutfitWear.of(state);
        // Nobody may be given away by what they wear.
        if (wear != null && !state.isInvisible && !state.isSpectator) {
            SubmitNodeCollector.draw(source, collector -> {
                wear.suit.submit(pose, collector, light, state, wear.visuals());
                wear.submit(pose, collector, light, state, getParentModel());
            });
        }
    }
}
