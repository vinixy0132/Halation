package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.WorldRenderContext;
import com.vinixy.vista.fabric.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** method_62214 is the part of addMainPass that draws everything solid and then water. */
@Mixin(LevelRenderer.class)
abstract class WorldMomentsMixin {
    @Inject(method = "submitEntities", at = @At("HEAD"))
    private void vista$beforeEntities(PoseStack pose, LevelRenderState state, SubmitNodeCollector collector, CallbackInfo ci) {
        WorldRenderEvents.BEFORE_ENTITIES.now(new WorldRenderContext(Minecraft.getInstance().gameRenderer, pose, collector));
    }

    @Inject(method = "method_62214", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;)V"))
    private void vista$beforeWater(CallbackInfo ci) {
        WorldRenderEvents.BEFORE_TRANSLUCENT.now(new WorldRenderContext(Minecraft.getInstance().gameRenderer, null, null));
    }

    @Inject(method = "method_62214", at = @At("TAIL"))
    private void vista$afterWater(CallbackInfo ci) {
        WorldRenderEvents.END_MAIN.now(new WorldRenderContext(Minecraft.getInstance().gameRenderer, null, null));
    }
}
