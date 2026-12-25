package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vinixy.vista.fabric.ParticleCount;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
abstract class ToolsParticlesMixin {
    @WrapMethod(method = "createParticle")
    private Particle vista$count(ParticleOptions options, double x, double y, double z, double xd, double yd, double zd,
                                 Operation<Particle> original) {
        return ParticleCount.make(options, (a, b, c, d, e, f) -> original.call(options, a, b, c, d, e, f), x, y, z, xd, yd, zd);
    }

    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void vista$fewerPieces(Particle particle, CallbackInfo ci) {
        if (particle instanceof TerrainParticle && !ParticleCount.keepsPiece()) {
            ci.cancel();
        }
    }
}
