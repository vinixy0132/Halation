package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CloudStatus;

/** Takes large pictures of every theme over the same bay of a natural world, by day and by night. */
public final class WorldLookTestViews implements FabricClientGameTest {
    /** Chunks within 8 chunks of the camera, without the ones in the corners that may still be on their way. */
    private static final int ENOUGH_CHUNKS = 270;

    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings settings = VistaClient.settings();
        settings.visuals.themeOutfit = false;
        settings.hudVisible = false;
        context.runOnClient(minecraft -> {
            minecraft.options.renderDistance().set(8);
            minecraft.options.cloudStatus().set(CloudStatus.FANCY);
            minecraft.options.fov().set(80);
        });
        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
                .adjustSettings(creation -> creation.setSeed("vista")).create()) {
            world.getServer().runCommand("gamemode spectator @p");
            world.getServer().runCommand("gamerule advance_time false");
            world.getServer().runCommand("gamerule advance_weather false");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("tp @p 0 80 1216 172 -1");
            context.waitTicks(40);
            context.waitFor(minecraft -> minecraft.level.getChunkSource().getLoadedChunksCount() > ENOUGH_CHUNKS, 2400);
            context.waitTicks(60);
            context.getInput().pressKey(InputConstants.KEY_F1);
            // One set of pictures at a time keeps a run short.
            switch (System.getenv().getOrDefault("VISTA_VIEWS", "noon")) {
                case "midnight" -> {
                    world.getServer().runCommand("time set midnight");
                    view(context, settings, WorldTheme.VANILLA, "midnight");
                    view(context, settings, WorldTheme.GOLDEN_HOUR, "midnight");
                    view(context, settings, WorldTheme.NORTHLIGHT, "midnight");
                    view(context, settings, WorldTheme.MOONLIT, "midnight");
                }
                case "high" -> {
                    world.getServer().runCommand("tp @p 0 150 1216 172 12");
                    for (WorldTheme theme : WorldTheme.values()) {
                        view(context, settings, theme, "high");
                    }
                }
                default -> {
                    for (WorldTheme theme : WorldTheme.values()) {
                        view(context, settings, theme, "noon");
                    }
                }
            }
        }
    }

    private static void view(ClientGameTestContext context, VistaSettings settings, WorldTheme theme, String time) {
        context.runOnClient(minecraft -> theme.apply(settings));
        context.waitTicks(35);
        context.takeScreenshot(TestScreenshotOptions.of(time + "-" + theme.name().toLowerCase(Locale.ROOT))
                .withSize(1920, 1080));
    }
}
