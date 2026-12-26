package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.CosmeticsLayer;
import com.vinixy.vista.fabric.OutfitWear;
import com.vinixy.vista.fabric.SuitShell;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin extends LivingEntityRenderer<LivingEntity, AvatarRenderState, PlayerModel> {
    private AvatarRendererMixin(EntityRendererProvider.Context context, PlayerModel model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vista$addCosmetics(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        addLayer(new CosmeticsLayer(this));
    }

    /** Every layer reads the armour from here, so it is gone everywhere at once: glint, trims and the room for capes. */
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;"
            + "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void vista$suitOverArmour(Avatar avatar, AvatarRenderState state, float part, CallbackInfo ci) {
        SuitShell.replaceArmour(state);
        OutfitWear.liftName(state);
    }

    /** Suits cover the arm in first person too. */
    @Inject(method = "renderHand", at = @At("TAIL"))
    private void vista$suitHand(PoseStack pose, SubmitNodeCollector collector, int light, Identifier skin, ModelPart arm,
                                boolean sleeve, CallbackInfo ci) {
        SuitShell.hand(pose, collector, light, arm == getModel().leftArm);
    }
}
