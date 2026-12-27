package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.WeaponLayer;
import com.vinixy.vista.fabric.WeaponShine;
import java.util.List;
import com.vinixy.vista.fabric.Dressed;
import com.vinixy.vista.fabric.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.BakedModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.LayerRenderState.class)
abstract class WeaponLayerMixin implements WeaponLayer {
    @Shadow
    BakedModel model;
    @Shadow
    private SpecialModelRenderer<Object> specialRenderer;
    @Unique
    private WeaponShine vista$shine;

    @Override
    public List<BakedQuad> vista$quads() {
        return Dressed.of(model);
    }

    @Override
    public BakedModel vista$model() {
        return model;
    }

    @Override
    public SpecialModelRenderer<?> vista$special() {
        return specialRenderer;
    }

    @Override
    public void vista$shine(WeaponShine shine) {
        vista$shine = shine;
    }

    @Override
    public void vista$sameplace(ItemStackRenderState.LayerRenderState as) {
        model = ((WeaponLayerMixin) (Object) as).model;
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void vista$forget(CallbackInfo ci) {
        vista$shine = null;
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void vista$drawShine(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource source, int light, int overlay,
                                 CallbackInfo ci) {
        if (vista$shine != null) {
            SubmitNodeCollector.draw(source, collector -> vista$shine.submit(pose, collector));
        }
    }
}
