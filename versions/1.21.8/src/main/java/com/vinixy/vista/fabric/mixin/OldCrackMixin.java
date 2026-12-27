package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vinixy.vista.fabric.ParticleCount;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;

/** Pieces that fly off while a block is being broken. */
@Mixin(ParticleEngine.class)
abstract class OldCrackMixin {
    @WrapMethod(method = "crack")
    private void vista$breaking(BlockPos pos, Direction side, Operation<Void> original) {
        ParticleCount.pieces(() -> original.call(pos, side));
    }
}
