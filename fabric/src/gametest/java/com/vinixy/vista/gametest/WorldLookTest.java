package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.SkyPreset;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.IntPredicate;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Checks that themes only tint, never light up, and that the game looks as before once they are off. */
public final class WorldLookTest implements FabricClientGameTest {
    private static final int GROUND = -61;
    /** Steps of brightness that rounding may add. */
    private static final int ROUNDING = 2;

    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings settings = VistaClient.settings();
        settings.visuals.themeOutfit = false;
        settings.hudVisible = false;
        context.runOnClient(minecraft -> {
            minecraft.options.renderDistance().set(8);
            minecraft.options.framerateLimit().set(260);
            minecraft.options.enableVsync().set(false);
        });
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("gamerule spawn_mobs false");
            world.getServer().runCommand("kill @e[type=!player]");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("gamemode spectator @p");
            world.getServer().runOnServer(server -> landscape(server.overworld()));
            plant(world);
            hudKeepsItsColours(context, world, settings);
            world.getServer().runCommand("gamemode spectator @p");
            context.getInput().pressKey(InputConstants.KEY_F1);
            world.getServer().runCommand("tp @p 40 -40 -60 90 78");
            context.waitTicks(60);
            lightIsOnlyTinted(context, settings);
            everythingComesBack(context, settings);
            world.getServer().runCommand("time set midnight");
            darknessStaysDark(context, settings);
            world.getServer().runCommand("time set noon");
            creaturesKeepTheirEyes(context, world, settings);
            world.getServer().runCommand("tp @p 0 -48 40 172 0");
            measure(context, settings);
        }
    }

    private static void only(ClientGameTestContext context, VistaSettings settings, WorldTheme theme, boolean light,
                             boolean grade) {
        context.runOnClient(minecraft -> {
            theme.apply(settings);
            Visuals v = settings.visuals;
            v.sky = SkyPreset.VANILLA;
            v.ambience = Visuals.Ambience.NONE;
            v.themeLand = false;
            // Themes bring hearts of their own, which is not what this is about.
            v.themeMenus = false;
            v.themeLight = light;
            v.themeGrade = grade;
        });
        context.waitTicks(25);
    }

    private static void hudKeepsItsColours(ClientGameTestContext context, TestSingleplayerContext world,
                                           VistaSettings settings) {
        world.getServer().runCommand("gamemode survival @p");
        world.getServer().runCommand("tp @p 0 -50 40 172 20");
        world.getServer().runCommand("effect give @p instant_health 1 5");
        world.getServer().runCommand("effect give @p resistance infinite 4 true");
        only(context, settings, WorldTheme.VANILLA, false, false);
        context.waitTicks(40);
        IntPredicate heart = rgb -> (rgb >> 16 & 0xFF) > 240 && (rgb >> 8 & 0xFF) < 40 && (rgb & 0xFF) < 40;
        long before = count(shot(context, "hud-off"), heart);
        only(context, settings, WorldTheme.NORTHLIGHT, false, true);
        long after = count(shot(context, "hud-mood"), heart);
        check(before > 100 && before == after, "Hearts changed colour: " + before + " red pixels, then " + after);
    }

    private static void lightIsOnlyTinted(ClientGameTestContext context, VistaSettings settings) {
        only(context, settings, WorldTheme.VANILLA, false, false);
        BufferedImage plain = shot(context, "light-vanilla");
        for (WorldTheme theme : WorldTheme.values()) {
            only(context, settings, theme, true, false);
            BufferedImage tinted = shot(context, "light-" + theme.name().toLowerCase(Locale.ROOT));
            int most = mostGain(plain, tinted, 255);
            check(most <= ROUNDING, theme + " light is brighter than the game's by " + most);
            check(theme == WorldTheme.VANILLA || difference(plain, tinted) > 0.5, theme + " light does nothing");
        }
    }

    private static void darknessStaysDark(ClientGameTestContext context, VistaSettings settings) {
        only(context, settings, WorldTheme.VANILLA, false, false);
        BufferedImage plain = shot(context, "dark-vanilla");
        for (WorldTheme theme : WorldTheme.values()) {
            only(context, settings, theme, true, true);
            int most = mostGain(plain, shot(context, "dark-" + theme.name().toLowerCase(Locale.ROOT)), 60);
            check(most <= ROUNDING, theme + " lifts dark places by " + most);
        }
    }

    private static void everythingComesBack(ClientGameTestContext context, VistaSettings settings) {
        context.runOnClient(minecraft -> {
            settings.visuals.themeLand = true;
            settings.visuals.themeMenus = true;
            WorldTheme.VANILLA.apply(settings);
        });
        context.waitTicks(60);
        List<Integer> tints = tints(context);
        BufferedImage before = shot(context, "before");
        context.runOnClient(minecraft -> WorldTheme.BLOSSOM.apply(settings));
        context.waitTicks(60);
        check(!tints.equals(tints(context)), "The theme does not change the land");
        double changed = difference(before, shot(context, "during"));
        check(changed > 10, "The theme hardly changes the picture: " + changed);
        context.runOnClient(minecraft -> WorldTheme.VANILLA.apply(settings));
        context.waitTicks(80);
        check(tints.equals(tints(context)), "Land keeps the colours of a theme that is off");
        double left = difference(before, shot(context, "after"));
        check(left < 0.2, "The picture is not the same as before: " + left);
    }

    private static void creaturesKeepTheirEyes(ClientGameTestContext context, TestSingleplayerContext world,
                                               VistaSettings settings) {
        only(context, settings, WorldTheme.GOLDEN_HOUR, true, true);
        for (String kind : new String[] {"creeper", "spider"}) {
            world.getServer().runCommand("summon " + kind + " 40 -40 -60 {NoAI:1b,NoGravity:1b,Rotation:[90f,20f]}");
            context.waitTicks(20);
            context.runOnClient(minecraft -> {
                for (Entity entity : minecraft.level.entitiesForRendering()) {
                    if (entity.getType().toShortString().equals(kind)) {
                        minecraft.setCameraEntity(entity);
                    }
                }
            });
            context.waitTicks(10);
            String effects = context.computeOnClient(minecraft ->
                    minecraft.gameRenderer.getRequestedPostEffects().toString());
            shot(context, "eyes-" + kind);
            check(effects.contains(kind) && effects.contains("mood_golden_hour"), "Effects are only " + effects);
            context.runOnClient(minecraft -> minecraft.setCameraEntity(minecraft.player));
        }
    }

    /** Frames a second with and without themes, in turns, so that a busy machine is unfair to both. */
    private static void measure(ClientGameTestContext context, VistaSettings settings) {
        for (int round = 0; round < 3; round++) {
            for (WorldTheme theme : new WorldTheme[] {WorldTheme.VANILLA, WorldTheme.VOID_GARDEN}) {
                context.runOnClient(minecraft -> theme.apply(settings));
                context.waitTicks(80);
                int fps = context.computeOnClient(minecraft -> minecraft.getFps());
                System.out.println("FPS " + theme + " " + fps);
            }
        }
    }

    private static List<Integer> tints(ClientGameTestContext context) {
        return context.computeOnClient(minecraft -> {
            List<Integer> all = new ArrayList<>();
            for (int x = -40; x <= 40; x += 16) {
                BlockPos at = new BlockPos(x, GROUND, -40);
                all.add(minecraft.level.getBlockTint(at, BiomeColors.GRASS_COLOR_RESOLVER));
                all.add(minecraft.level.getBlockTint(at, BiomeColors.FOLIAGE_COLOR_RESOLVER));
                all.add(minecraft.level.getBlockTint(at, BiomeColors.WATER_COLOR_RESOLVER));
            }
            return all;
        });
    }

    private static BufferedImage shot(ClientGameTestContext context, String name) {
        Path file = context.takeScreenshot(name);
        try {
            return ImageIO.read(file.toFile());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static long count(BufferedImage image, IntPredicate wanted) {
        return Arrays.stream(image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth()))
                .filter(wanted).count();
    }

    /**
     * The most that any channel got brighter, among pixels that were no brighter than the limit. The edges of leaves can
     * flicker, so the twelve worst of all pixels do not count.
     */
    private static int mostGain(BufferedImage before, BufferedImage after, int limit) {
        int[] pixels = new int[256];
        for (int y = 0; y < before.getHeight(); y++) {
            for (int x = 0; x < before.getWidth(); x++) {
                int a = before.getRGB(x, y);
                int b = after.getRGB(x, y);
                if (Math.max(a >> 16 & 0xFF, Math.max(a >> 8 & 0xFF, a & 0xFF)) <= limit) {
                    int most = 0;
                    for (int shift = 0; shift <= 16; shift += 8) {
                        most = Math.max(most, (b >> shift & 0xFF) - (a >> shift & 0xFF));
                    }
                    pixels[most]++;
                }
            }
        }
        int most = 255;
        for (int seen = pixels[255]; seen <= 12 && most > 0; seen += pixels[most]) {
            most--;
        }
        return most;
    }

    private static double difference(BufferedImage a, BufferedImage b) {
        long sum = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                for (int shift = 0; shift <= 16; shift += 8) {
                    sum += Math.abs((a.getRGB(x, y) >> shift & 0xFF) - (b.getRGB(x, y) >> shift & 0xFF));
                }
            }
        }
        return sum / 3.0 / a.getWidth() / a.getHeight();
    }

    private static void check(boolean fine, String otherwise) {
        if (!fine) {
            throw new AssertionError(otherwise);
        }
    }

    /** Hills around a lake. */
    private static void landscape(ServerLevel level) {
        BlockState[] layers = {Blocks.STONE.defaultBlockState(), Blocks.DIRT.defaultBlockState(),
            Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.WATER.defaultBlockState(), Blocks.SAND.defaultBlockState()};
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = -90; x <= 90; x++) {
            for (int z = -100; z <= 45; z++) {
                int high = height(x, z);
                for (int y = -4; y <= Math.max(0, high); y++) {
                    BlockState block = y > high ? layers[3] : high <= 0 && y == high ? layers[4]
                            : y == high ? layers[2] : y > high - 3 ? layers[1] : layers[0];
                    level.setBlock(at.set(x, GROUND + y, z), block, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static int height(int x, int z) {
        double lake = Math.exp(-(x * x / 500.0 + (z - 8) * (z - 8) / 260.0));
        double hills = 5 + 4 * Math.sin(x / 15.0) * Math.cos(z / 19.0) + 2.5 * Math.sin((x + z) / 9.0);
        return (int) Math.max(-3, hills * (1 - lake) - 5 * lake + Math.max(0, Math.abs(x) - 45) * 0.18);
    }

    private static void plant(TestSingleplayerContext world) {
        String[] trees = {"oak", "fancy_oak", "birch", "spruce", "oak", "cherry"};
        Random random = new Random(4);
        for (int i = 0; i < 90; i++) {
            int x = random.nextInt(150) - 75;
            int z = random.nextInt(105) - 92;
            int high = height(x, z);
            if (high > 1 && Math.abs(x) > 14 - z / 12) {
                world.getServer().runCommand("place feature minecraft:" + trees[i % trees.length] + " " + x + " "
                        + (GROUND + high + 1) + " " + z);
            }
        }
        for (int i = 0; i < 700; i++) {
            int x = random.nextInt(80) - 40;
            int z = random.nextInt(90) - 50;
            int high = height(x, z);
            if (high > 0) {
                String plant = i % 9 == 0 ? "poppy" : i % 11 == 0 ? "cornflower" : i % 7 == 0 ? "fern" : "short_grass";
                world.getServer().runCommand("setblock " + x + " " + (GROUND + high + 1) + " " + z + " " + plant + " keep");
            }
        }
        for (int i = 0; i < 3; i++) {
            int x = 14 + i * 13;
            int z = -20 - i * 5;
            world.getServer().runCommand("place template minecraft:village/plains/houses/plains_small_house_" + (i + 1)
                    + " " + x + " " + (GROUND + height(x + 3, z + 3)) + " " + z);
        }
    }
}
