package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vinixy.vista.fabric.ParticleCount;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ClientLevel.class)
abstract class ToolsPiecesMixin {
    @WrapMethod(method = "addDestroyBlockEffect")
    private void vista$broken(BlockPos pos, BlockState state, Operation<Void> original) {
        ParticleCount.pieces(() -> original.call(pos, state));
    }

    @WrapMethod(method = "addBreakingParticles")
    private void vista$breaking(BlockPos pos, Direction side, BlockState state, Operation<Void> original) {
        ParticleCount.pieces(() -> original.call(pos, side, state));
    }
}
