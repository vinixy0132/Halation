package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.WeaponLayer;
import com.vinixy.vista.fabric.WeaponShine;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.LayerRenderState.class)
abstract class WeaponLayerMixin implements WeaponLayer {
    @Shadow
    private ItemQuads quads;
    @Shadow
    private SpecialModelRenderer<Object> specialRenderer;
    @Shadow
    @Final
    private Matrix4f localTransform;
    @Shadow
    private boolean usesBlockLight;
    @Shadow
    private net.minecraft.client.resources.model.cuboid.ItemTransform itemTransform;
    @Unique
    private WeaponShine vista$shine;

    @Override
    public ItemQuads vista$quads() {
        return quads;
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
        WeaponLayerMixin other = (WeaponLayerMixin) (Object) as;
        itemTransform = other.itemTransform;
        localTransform.set((Matrix4fc) other.localTransform);
        usesBlockLight = other.usesBlockLight;
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void vista$forget(CallbackInfo ci) {
        vista$shine = null;
    }

    @Inject(method = "submit", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void vista$drawShine(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline,
                                 CallbackInfo ci) {
        if (vista$shine != null) {
            vista$shine.submit(pose, collector);
        }
    }
}
