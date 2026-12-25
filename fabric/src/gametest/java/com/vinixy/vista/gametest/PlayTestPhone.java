package com.vinixy.vista.gametest;

import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** The bar with time, compass and battery at the sizes people play with, and in every theme. */
public final class PlayTestPhone implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings settings = VistaClient.settings();
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (int scale = 1; scale <= 4; scale++) {
                int size = scale;
                context.runOnClient(mc -> mc.options.guiScale().set(size));
                context.getInput().resizeWindow(scale == 4 ? 1280 : 1600, scale == 4 ? 720 : 900);
                context.getInput().lookAt(30F * scale, 0F);
                context.waitTicks(15);
                context.takeScreenshot("phone_" + scale);
            }
            context.runOnClient(mc -> mc.options.guiScale().set(3));
            for (WorldTheme theme : WorldTheme.values()) {
                context.runOnClient(mc -> theme.apply(settings));
                context.waitTicks(8);
                context.takeScreenshot("phone_theme_" + theme.name().toLowerCase(Locale.ROOT));
            }
            context.runOnClient(mc -> settings.phoneBar(false));
            context.waitTicks(5);
            context.takeScreenshot("phone_off");
        }
    }
}
