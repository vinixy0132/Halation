package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Takes pictures of themes in the Nether and the End, which keep their own skies. */
public final class WorldLookTestNether implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings settings = VistaClient.settings();
        settings.visuals.themeOutfit = false;
        settings.hudVisible = false;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("gamemode spectator @p");
            context.getInput().pressKey(InputConstants.KEY_F1);
            for (String place : new String[] {"the_nether 0 70 0", "the_end 60 80 60"}) {
                String[] p = place.split(" ", 2);
                world.getServer().runCommand("execute in " + p[0] + " run tp @p " + p[1] + " 135 15");
                context.waitTicks(260);
                for (WorldTheme theme : new WorldTheme[] {WorldTheme.VANILLA, WorldTheme.CINDER, WorldTheme.MOONLIT}) {
                    context.runOnClient(minecraft -> theme.apply(settings));
                    context.waitTicks(50);
                    context.takeScreenshot(p[0] + "-" + theme.name().toLowerCase(Locale.ROOT));
                }
            }
        }
    }
}
