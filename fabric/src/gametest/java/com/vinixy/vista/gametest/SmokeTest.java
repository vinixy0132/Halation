package com.vinixy.vista.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import org.spongepowered.asm.mixin.MixinEnvironment;

/** Starts the real game and enters a world. */
public final class SmokeTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.takeScreenshot("title");
        // Loads every class of the game the mod changes, so a change that no longer fits fails here and not while playing.
        context.runOnClient(mc -> MixinEnvironment.getCurrentEnvironment().audit());
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(10);
            context.takeScreenshot("world");
        }
    }
}
