package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.vinixy.vista.fabric.WorldLand;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Biome.class)
abstract class WorldBiomeMixin {
    @ModifyReturnValue(method = "getGrassColor", at = @At("RETURN"))
    private int vista$grass(int color, double x, double z) {
        return WorldLand.grass(color, x, z);
    }

    @ModifyReturnValue(method = "getFoliageColor", at = @At("RETURN"))
    private int vista$leaves(int color) {
        return WorldLand.leaves(color);
    }

    @ModifyReturnValue(method = "getDryFoliageColor", at = @At("RETURN"))
    private int vista$fallenLeaves(int color) {
        return WorldLand.fallenLeaves(color);
    }

    @ModifyReturnValue(method = "getWaterColor", at = @At("RETURN"))
    private int vista$water(int color) {
        return WorldLand.water(color);
    }
}
