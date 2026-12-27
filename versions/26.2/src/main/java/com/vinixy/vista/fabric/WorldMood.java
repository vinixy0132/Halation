package com.vinixy.vista.fabric;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;

/** Draws an effect over the finished world. The newer game takes them in a list. */
public final class WorldMood {
    private static Identifier wanted;

    private WorldMood() {
    }

    /** For every picture until this is called again, null for none. */
    static void want(Identifier effect) {
        wanted = effect;
    }

    public static void draw(CrossFrameResourcePool memory) {
        Identifier effect = wanted;
        Minecraft minecraft = Minecraft.getInstance();
        PostChain chain = effect == null ? null
                : minecraft.getShaderManager().getPostChain(effect, LevelTargetBundle.MAIN_TARGETS);
        if (chain != null) {
            chain.process(minecraft.gameRenderer.mainRenderTarget(), memory);
        }
    }
}
