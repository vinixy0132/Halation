package com.vinixy.vista.gametest;

import com.vinixy.vista.core.SkyPreset;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.SkyPainter;
import com.vinixy.vista.fabric.VistaClient;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

/** Mods like Polydium draw the sky after the land. The painted sky must not cover the blocks then. */
public final class WorldTestLateSky implements FabricClientGameTest {
    private static volatile boolean late;

    @Override
    public void runTest(ClientGameTestContext context) {
        WorldRenderEvents.END_MAIN.register(drawing -> {
            if (late) {
                SkyPainter.draw();
            }
        });
        VistaSettings settings = VistaClient.settings();
        try (TestSingleplayerContext world = Look.worldBuilder(context).create()) {
            Look.ready(context, world);
            world.getServer().runCommand("gamerule spawn_mobs false");
            world.getServer().runCommand("kill @e[type=!player]");
            world.getServer().runCommand("time set noon");
            context.runOnClient(minecraft -> {
                WorldTheme.NOIR.apply(settings);
                settings.visuals.sky = SkyPreset.CRIMSON;
                settings.hudVisible = false;
                minecraft.options.hideGui = true;
            });
            // Half ground, half sky.
            Look.at(context, 0, 0);
            context.waitTicks(80);
            BufferedImage first = shot(context, "sky-first");
            late = true;
            context.waitTicks(5);
            BufferedImage after = shot(context, "sky-late");
            late = false;
            double ground = difference(first, after, first.getHeight() * 3 / 4, first.getHeight());
            if (ground > 3) {
                throw new AssertionError("A late sky covers the ground: it differs by " + ground);
            }
        }
    }

    private static BufferedImage shot(ClientGameTestContext context, String name) {
        try {
            return ImageIO.read(context.takeScreenshot(name).toFile());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** How much the rows between these two differ on average, from 0 to 255. */
    private static double difference(BufferedImage a, BufferedImage b, int top, int bottom) {
        long sum = 0;
        for (int y = top; y < bottom; y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                for (int shift = 0; shift <= 16; shift += 8) {
                    sum += Math.abs((a.getRGB(x, y) >> shift & 0xFF) - (b.getRGB(x, y) >> shift & 0xFF));
                }
            }
        }
        return sum / 3.0 / a.getWidth() / (bottom - top);
    }
}
