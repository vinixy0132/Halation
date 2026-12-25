package com.vinixy.vista.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldBuilder;

/** What the test tools of the newer game can do themselves. */
final class Look {
    private static int[] size;

    private Look() {
    }

    /** The older game draws a blurred picture while a world loads, which takes a slow computer forever in a big window. */
    static TestWorldBuilder worldBuilder(ClientGameTestContext context) {
        size = context.computeOnClient(minecraft ->
                new int[] {minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight()});
        context.getInput().resizeWindow(427, 240);
        return context.worldBuilder();
    }

    static void ready(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getClientWorld().waitForChunksRender();
        // The older game picks another place to start every time.
        world.getServer().runCommand("tp @p 0.5 -60 0.5 0 0");
        context.getInput().resizeWindow(size[0], size[1]);
        context.waitTicks(2);
    }

    /** Turns the player. */
    static void at(ClientGameTestContext context, float yaw, float pitch) {
        context.runOnClient(minecraft -> {
            minecraft.player.setYRot(yaw);
            minecraft.player.setXRot(pitch);
            minecraft.player.yRotO = yaw;
            minecraft.player.xRotO = pitch;
            minecraft.player.yHeadRot = yaw;
        });
    }
}
