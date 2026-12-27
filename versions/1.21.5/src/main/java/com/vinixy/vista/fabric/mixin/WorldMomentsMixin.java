package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.SubmitNodeCollector;
import com.vinixy.vista.fabric.WorldRenderContext;
import com.vinixy.vista.fabric.WorldRenderEvents;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** method_62214 is the part of addMainPass that draws everything solid and then water. */
@Mixin(LevelRenderer.class)
abstract class WorldMomentsMixin {
    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Inject(method = "renderEntities", at = @At("HEAD"))
    private void vista$beforeEntities(PoseStack pose, MultiBufferSource.BufferSource source, Camera camera, DeltaTracker time,
                                      List<Entity> entities, CallbackInfo ci) {
        WorldRenderEvents.BEFORE_ENTITIES.now(new WorldRenderContext(Minecraft.getInstance().gameRenderer, pose,
                SubmitNodeCollector.begin(source)));
    }

    /** By now all entities, items and blocks with something on them are there. */
    @Inject(method = "method_62214", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/OutlineBufferSource;endOutlineBatch()V"))
    private void vista$afterEntities(CallbackInfo ci) {
        SubmitNodeCollector.end(renderBuffers.bufferSource());
    }

    @Inject(method = "method_62214", at = @At(value = "INVOKE", ordinal = 3,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderSectionLayer(Lnet/minecraft/client/renderer/RenderType;DDDLorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"))
    private void vista$beforeWater(CallbackInfo ci) {
        WorldRenderEvents.BEFORE_TRANSLUCENT.now(new WorldRenderContext(Minecraft.getInstance().gameRenderer, null, null));
    }

    @Inject(method = "method_62214", at = @At("TAIL"))
    private void vista$afterWater(CallbackInfo ci) {
        WorldRenderEvents.END_MAIN.now(new WorldRenderContext(Minecraft.getInstance().gameRenderer, null, null));
    }
}
