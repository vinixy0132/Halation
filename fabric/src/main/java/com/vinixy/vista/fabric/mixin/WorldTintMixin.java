package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.vinixy.vista.fabric.WorldLand;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(BlockColors.class)
abstract class WorldTintMixin {
    /** Spruce and birch have one fixed colour in every biome. The slice ends before melon and pumpkin stems. */
    @ModifyExpressionValue(method = "createDefault", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/color/block/BlockTintSources;constant(I)Lnet/minecraft/client/color/block/BlockTintSource;"),
            slice = @Slice(to = @At(value = "FIELD",
                    target = "Lnet/minecraft/world/level/block/Blocks;BIRCH_LEAVES:Lnet/minecraft/world/level/block/Block;")))
    private static BlockTintSource vista$leaves(BlockTintSource fixed) {
        return state -> WorldLand.leaves(fixed.color(state));
    }
}
