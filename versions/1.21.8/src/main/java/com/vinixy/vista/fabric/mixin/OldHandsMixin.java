package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.SubmitNodeCollector;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Both hands are drawn together, first what is solid and then what shines on it. */
@Mixin(ItemInHandRenderer.class)
abstract class OldHandsMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"))
    private void vista$begin(float partial, PoseStack pose, MultiBufferSource.BufferSource source, LocalPlayer player, int light,
                             CallbackInfo ci) {
        SubmitNodeCollector.begin(source);
    }

    @Inject(method = "renderHandsWithItems", at = @At("TAIL"))
    private void vista$end(float partial, PoseStack pose, MultiBufferSource.BufferSource source, LocalPlayer player, int light,
                           CallbackInfo ci) {
        SubmitNodeCollector.end(source);
    }
}
