package com.vinixy.vista.fabric.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import com.vinixy.vista.fabric.SkinTone;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.core.ClientAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game throws the pictures of skins away as soon as the graphics card has them, so their colour is read before. */
@Mixin(SkinTextureDownloader.class)
abstract class SkinDownloadMixin {
    @Inject(method = "registerTextureInManager", at = @At("HEAD"))
    private void vista$color(ClientAsset.Texture skin, NativeImage picture,
                             CallbackInfoReturnable<CompletableFuture<ClientAsset.Texture>> info) {
        SkinTone.remember(skin.texturePath(), picture);
    }
}
