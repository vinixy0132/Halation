package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.PvpLook;
import com.vinixy.vista.fabric.VistaClient;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void vista$thinOut(Particle particle, CallbackInfo ci) {
        if (!VistaClient.settings().performance.keepsParticle(ThreadLocalRandom.current().nextDouble())
                || !PvpLook.keeps(particle)) {
            ci.cancel();
        }
    }
}
