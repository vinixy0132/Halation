package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vinixy.vista.fabric.WorldLand;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockColors.class)
abstract class WorldTintMixin {
    /** Spruce and birch have one fixed colour in every biome. */
    @ModifyReturnValue(method = "createDefault", at = @At("RETURN"))
    private static BlockColors vista$leaves(BlockColors colors) {
        colors.register((state, level, pos, layer) -> WorldLand.leaves(0xFF619961), Blocks.SPRUCE_LEAVES);
        colors.register((state, level, pos, layer) -> WorldLand.leaves(0xFF80A755), Blocks.BIRCH_LEAVES);
        return colors;
    }
}
