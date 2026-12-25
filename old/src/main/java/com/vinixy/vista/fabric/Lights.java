package com.vinixy.vista.fabric;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** What the newer game can do with the two light levels that are packed into one number. */
final class Lights {
    private Lights() {
    }

    static int max(int a, int b) {
        return LightTexture.pack(Math.max(LightTexture.block(a), LightTexture.block(b)),
                Math.max(LightTexture.sky(a), LightTexture.sky(b)));
    }

    static int at(Level level, BlockPos place) {
        return LevelRenderer.getLightColor(level, place);
    }
}
