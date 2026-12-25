package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.Combat;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Listens to what the server says about hits, deaths and totems. */
@Mixin(ClientPacketListener.class)
abstract class CombatPacketMixin {
    @WrapOperation(method = "handleDamageEvent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;handleDamageEvent(Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void vista$hurt(Entity victim, DamageSource source, Operation<Void> original) {
        original.call(victim, source);
        Combat.hurt(victim, source);
    }

    @WrapOperation(method = "handleEntityEvent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;handleEntityEvent(B)V"))
    private void vista$died(Entity entity, byte event, Operation<Void> original) {
        original.call(entity, event);
        if (event == EntityEvent.DEATH) {
            Combat.died(entity);
        }
    }

    @WrapOperation(method = "handleEntityEvent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/particle/ParticleEngine;createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V"))
    private void vista$saved(ParticleEngine particles, Entity entity, ParticleOptions options, int ticks,
                             Operation<Void> original) {
        original.call(particles, entity, options, ticks);
        Combat.saved(entity);
    }
}
