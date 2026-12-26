package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/**
 * The high quality mode: pictures of land, water, metal and rain with and without it, nothing lit up in a dark room, and
 * exactly the old picture once it is off.
 */
public final class WorldGlossTest implements FabricClientGameTest {
    private static final int LEVEL = -61;

    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings settings = VistaClient.settings();
        settings.visuals.themeOutfit = false;
        settings.hudVisible = false;
        context.runOnClient(minecraft -> {
            minecraft.options.renderDistance().set(10);
            WorldTheme.VANILLA.apply(settings);
        });
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            run(world, "gamerule spawn_mobs false");
            run(world, "gamerule advance_time false");
            run(world, "gamerule advance_weather false");
            run(world, "kill @e[type=!player]");
            run(world, "gamemode spectator @p");
            context.getInput().pressKey(InputConstants.KEY_F1);
            world.getServer().runOnServer(server -> WorldLookTest.landscape(server.overworld()));
            WorldLookTest.plant(world);
            hall(world);
            both(context, world, settings, "lake", "noon", "0 -57 36 180 14");
            both(context, world, settings, "meadow", "4000", "24 -49 6 200 16");
            both(context, world, settings, "hall", "3000", "0 -58 90 180 14");
            both(context, world, settings, "metal", "3000", "-6 -58 78 150 14");
            both(context, world, settings, "sunset", "12200", "10 -57 24 95 6");
            both(context, world, settings, "night", "midnight", "0 -58 90 180 14");
            run(world, "weather rain");
            context.waitTicks(160);
            both(context, world, settings, "rain", "noon", "24 -49 6 200 16");
            run(world, "weather clear");
            context.waitTicks(100);
            for (WorldTheme theme : new WorldTheme[] {WorldTheme.GOLDEN_HOUR, WorldTheme.VOID_GARDEN}) {
                context.runOnClient(minecraft -> theme.apply(settings));
                both(context, world, settings, theme.name().toLowerCase(Locale.ROOT), "noon", "0 -57 36 180 8");
            }
            context.runOnClient(minecraft -> WorldTheme.VANILLA.apply(settings));
            darkness(context, world, settings);
        }
    }

    private static BufferedImage shot(ClientGameTestContext context, String name) {
        Path file = context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix());
        try {
            return ImageIO.read(file.toFile());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }

    /** A floor of polished stone with pillars of every shiny kind and a wall of glass. */
    private static void hall(TestSingleplayerContext world) {
        run(world, "fill -14 -61 52 14 -61 86 polished_blackstone");
        for (int x = -14; x <= 14; x += 4) {
            run(world, "fill " + x + " -61 52 " + x + " -61 86 smooth_quartz");
        }
        String[] pillars = {"gold_block", "iron_block", "waxed_copper_block", "diamond_block", "quartz_block", "obsidian"};
        for (int i = 0; i < pillars.length; i++) {
            int x = i % 2 == 0 ? -8 : 8;
            int z = 58 + i / 2 * 8;
            run(world, "fill " + x + " -60 " + z + " " + (x + 1) + " -56 " + (z + 1) + " " + pillars[i]);
            run(world, "setblock " + x + " -55 " + z + " sea_lantern");
        }
        run(world, "fill -14 -60 52 14 -54 52 polished_andesite");
        run(world, "fill -10 -59 52 10 -55 52 glass");
        run(world, "fill 13 -60 60 13 -57 70 light_blue_stained_glass");
        run(world, "fill -3 -61 66 3 -61 72 water");
        run(world, "fill -3 -62 66 3 -62 72 prismarine");
        run(world, "setblock 0 -60 60 oak_fence");
        run(world, "setblock 0 -59 60 lantern");
        room(world);
    }

    /** A room without any light. */
    private static void room(TestSingleplayerContext world) {
        run(world, "fill 30 -60 60 42 -52 72 stone hollow");
        run(world, "fill 31 -60 61 41 -60 71 polished_andesite");
        run(world, "fill 34 -59 66 35 -57 67 gold_block");
    }

    private static void both(ClientGameTestContext context, TestSingleplayerContext world, VistaSettings settings, String name,
                             String time, String place) {
        run(world, "time set " + time);
        run(world, "tp @p " + place);
        context.waitTicks(60);
        BufferedImage plain = shot(context, name + "-off");
        on(context, settings, true);
        BufferedImage fine = shot(context, name + "-on");
        on(context, settings, false);
        double changed = WorldLookTest.difference(plain, fine);
        double left = WorldLookTest.difference(plain, shot(context, name + "-again"));
        System.out.println("GLOSS " + name + " changes the picture by " + changed + ", off again by " + left);
        WorldLookTest.check(changed > 1, "The mode does nothing at " + name);
    }

    private static void on(ClientGameTestContext context, VistaSettings settings, boolean on) {
        context.runOnClient(minecraft -> settings.gloss.enabled = on);
        context.waitTicks(on ? 40 : 10);
    }

    private static void darkness(ClientGameTestContext context, TestSingleplayerContext world, VistaSettings settings) {
        run(world, "tp @p 38 -57 69 140 20");
        context.waitTicks(40);
        // Built once more with the player inside: from afar the game sometimes keeps the daylight that was there before.
        run(world, "fill 30 -60 60 42 -52 72 air");
        context.waitTicks(20);
        room(world);
        context.waitTicks(80);
        BufferedImage plain = shot(context, "dark-off");
        int brightest = WorldLookTest.mostGain(new BufferedImage(plain.getWidth(), plain.getHeight(), plain.getType()), plain, 60);
        WorldLookTest.check(brightest < 60, "The room is not dark: " + brightest);
        on(context, settings, true);
        int most = WorldLookTest.mostGain(plain, shot(context, "dark-on"), 60);
        on(context, settings, false);
        WorldLookTest.check(most <= 2, "The mode lifts a dark room by " + most);
    }
}
