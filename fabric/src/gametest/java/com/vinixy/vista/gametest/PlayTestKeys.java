package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.lang.reflect.Method;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** The keys on the HUD in every theme and size: at rest, and with both mouse buttons clicked and one held. */
public final class PlayTestKeys implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            context.runOnClient(mc -> mc.options.guiScale().set(3));
            context.getInput().resizeWindow(1280, 720);
            context.getInput().lookAt(0F, -20F);
            for (WorldTheme theme : WorldTheme.values()) {
                String name = "keys_" + theme.name().toLowerCase(Locale.ROOT);
                context.runOnClient(mc -> theme.apply(VistaClient.settings()));
                context.waitTicks(30);
                context.takeScreenshot(name + "_rest");
                // So quick that no frame sees the button down. Few, because a slow computer must do them within a second.
                for (int i = 0; i < 4; i++) {
                    context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
                    if (i % 2 == 0) {
                        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
                    }
                }
                context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
                String counted = count("left") + " and " + count("right");
                if (!counted.equals("5 and 2")) {
                    throw new AssertionError("5 and 2 clicks were counted as " + counted);
                }
                context.waitTicks(3);
                context.takeScreenshot(name + "_clicked");
                context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
            }
            context.runOnClient(mc -> WorldTheme.VOID_GARDEN.apply(VistaClient.settings()));
            for (int scale = 1; scale <= 4; scale++) {
                int size = scale;
                context.runOnClient(mc -> mc.options.guiScale().set(size));
                context.getInput().resizeWindow(1280, 960);
                context.waitTicks(25);
                context.takeScreenshot("keys_scale_" + scale);
            }
        }
    }

    private static int count(String side) {
        try {
            Method m = Class.forName(VistaClient.class.getPackageName() + ".Clicks").getDeclaredMethod(side);
            m.setAccessible(true);
            return (int) m.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
