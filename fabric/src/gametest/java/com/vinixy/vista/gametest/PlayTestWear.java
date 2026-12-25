package com.vinixy.vista.gametest;

import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** Puts on the outfit of every theme and looks at it from behind and in front, then moves in it. */
public final class PlayTestWear implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set 2000");
            context.runOnClient(mc -> {
                mc.options.fov().set(48);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            context.getInput().lookAt(30, 12);
            // The body only turns to where the head looks when walking.
            context.getInput().holdKeyFor(options -> options.keyUp, 6);
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (WorldTheme theme : WorldTheme.values()) {
                if (theme != WorldTheme.VANILLA) {
                    wear(context, theme);
                    context.waitTicks(9);
                    String name = "wear_" + theme.name().toLowerCase(Locale.ROOT);
                    context.takeScreenshot(name + "_back");
                    camera(context, CameraType.THIRD_PERSON_FRONT);
                    context.takeScreenshot(name + "_front");
                    camera(context, CameraType.THIRD_PERSON_BACK);
                }
            }
            moves(context, WorldTheme.CINDER);
            moves(context, WorldTheme.LAGOON);
            context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
            context.waitTicks(3);
            context.takeScreenshot("wear_inventory");
            context.setScreen(() -> null);
            wear(context, WorldTheme.VANILLA);
            context.waitTicks(3);
            context.takeScreenshot("wear_nothing");
        }
    }

    private static void wear(ClientGameTestContext context, WorldTheme theme) {
        context.runOnClient(mc -> theme.wear(VistaClient.settings().visuals));
    }

    private static void camera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(mc -> mc.options.setCameraType(type));
        context.waitTick();
    }

    private static void moves(ClientGameTestContext context, WorldTheme theme) {
        String name = "move_" + theme.name().toLowerCase(Locale.ROOT);
        wear(context, theme);
        context.waitTicks(12);
        context.getInput().holdKey(options -> options.keySprint);
        context.getInput().holdKey(options -> options.keyUp);
        context.waitTicks(16);
        context.takeScreenshot(name + "_sprint");
        context.getInput().holdKeyFor(options -> options.keyJump, 2);
        context.waitTicks(4);
        context.takeScreenshot(name + "_jump");
        context.getInput().releaseKey(options -> options.keyUp);
        context.getInput().releaseKey(options -> options.keySprint);
        context.waitTicks(12);
        context.getInput().holdKey(options -> options.keyShift);
        context.waitTicks(8);
        context.takeScreenshot(name + "_crouch");
        context.getInput().releaseKey(options -> options.keyShift);
        context.waitTicks(4);
    }
}
