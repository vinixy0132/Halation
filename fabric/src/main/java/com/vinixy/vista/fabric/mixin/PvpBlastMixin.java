package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.PvpLook;
import net.minecraft.client.multiplayer.ClientExplosionTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientExplosionTracker.class)
abstract class PvpBlastMixin {
    @Inject(method = "addParticle", at = @At("HEAD"), cancellable = true)
    private void vista$thinSmoke(CallbackInfo ci) {
        if (!PvpLook.keepsSmoke()) {
            ci.cancel();
        }
    }
}
