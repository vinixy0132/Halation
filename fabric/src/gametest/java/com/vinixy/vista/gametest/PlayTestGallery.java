package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.sun.net.httpserver.HttpServer;
import com.vinixy.vista.core.Finish;
import com.vinixy.vista.core.HitEffect;
import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.LyricStage;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Weapons;
import com.vinixy.vista.core.WorldEffects;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Large pictures of complete outfits in their own worlds, and of fights from the attacker's eyes. */
public final class PlayTestGallery implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        // Everything at once takes minutes on a slow computer, so one part can be chosen.
        String part = System.getenv().getOrDefault("VISTA_SHOTS", "outfits fights");
        context.runOnClient(mc -> mc.options.renderDistance().set(8));
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.waitTicks(60);
            TestServerContext server = world.getServer();
            for (String rule : new String[] {"random_tick_speed 0", "advance_time false", "advance_weather false",
                "mob_drops false", "natural_health_regeneration false"}) {
                server.runCommand("gamerule " + rule);
            }
            server.runCommand("tp @p 0 -60 0");
            garden(server);
            context.waitTicks(40);
            server.runCommand("time set 3000");
            context.getInput().pressKey(options -> options.keyToggleGui);
            if (part.contains("outfits")) {
                outfits(context, server);
            }
            if (part.contains("fights")) {
                fights(context, server);
            }
            if (part.contains("page")) {
                page(context, server);
            }
            if (part.contains("song") && System.getenv("VISTA_SONGS") != null) {
                sing(context, server, Path.of(System.getenv("VISTA_SONGS")));
            }
            if (part.contains("survey")) {
                survey(context);
            }
        }
    }

    private static void outfits(ClientGameTestContext context, TestServerContext server) {
        context.runOnClient(mc -> {
            mc.options.fov().set(48);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        });
        context.getInput().lookAt(150F, 6F);
        context.getInput().holdKeyFor(options -> options.keyUp, 6);
        for (WorldTheme theme : new WorldTheme[] {WorldTheme.NORTHLIGHT, WorldTheme.BLOSSOM, WorldTheme.LAGOON,
            WorldTheme.GOLDEN_HOUR}) {
            both(context, theme, "day");
        }
        server.runCommand("time set 14500");
        for (WorldTheme theme : new WorldTheme[] {WorldTheme.VOID_GARDEN, WorldTheme.CINDER, WorldTheme.MOONLIT}) {
            both(context, theme, "night");
        }

        server.runCommand("time set 3000");
        wear(context, WorldTheme.GOLDEN_HOUR);
        context.waitTicks(20);
        context.getInput().holdKey(options -> options.keySprint);
        context.getInput().holdKey(options -> options.keyUp);
        context.waitTicks(18);
        shot(context, "sprinting", 35);
        context.getInput().releaseKey(options -> options.keyUp);
        context.getInput().releaseKey(options -> options.keySprint);
        for (WorldTheme theme : new WorldTheme[] {WorldTheme.CINDER, WorldTheme.BLOSSOM}) {
            wear(context, theme);
            server.runCommand("execute at @p run tp @p ~ ~40 ~");
            context.waitTicks(16);
            shot(context, "falling_" + theme.name().toLowerCase(Locale.ROOT), 30);
            server.runCommand("effect give @p slow_falling 20 0 true");
            context.waitTicks(16);
        }
    }

    private static void fights(ClientGameTestContext context, TestServerContext server) {
        // Back to the ground: the outfits end in the air.
        server.runCommand("effect clear @p");
        server.runCommand("tp @p 0 -60 0");
        server.runCommand("item replace entity @p weapon.mainhand with diamond_sword");
        context.getInput().lookAt(0F, 4F);
        context.runOnClient(mc -> {
            VistaSettings s = VistaClient.settings();
            WorldTheme.VANILLA.apply(s);
            s.visuals.effectColor = 0xFFA06BFF;
        });
        Object[][] best = {{KillEffect.DRAGON, 1.9}, {KillEffect.SOUL_HARVEST, 0.5}, {KillEffect.FROST, 0.6},
            {KillEffect.SWORD_RAIN, 1.5}, {KillEffect.GALAXY, 1.6}, {KillEffect.METEOR, 1.0},
            {KillEffect.LIGHT_PILLAR, 0.8}};
        for (Object[] one : best) {
            KillEffect kill = (KillEffect) one[0];
            choose(context, HitEffect.NONE, kill);
            husk(context, server, 5.5, "Health:0.5f,");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                Arrow arrow = new Arrow(s.overworld(), player, new ItemStack(Items.ARROW), null);
                arrow.setPos(player.getX(), player.getEyeY(), player.getZ() + 1);
                arrow.shoot(0, 0, 1, 2, 0);
                s.overworld().addFreshEntity(arrow);
            });
            context.waitFor(mc -> born() > 0);
            wait(context, (double) one[1]);
            large(context, "kill_" + kill.name().toLowerCase(Locale.ROOT));
            context.waitTicks(20);
            context.runOnClient(mc -> effects().clear());
        }
        context.getInput().pressKey(options -> options.keyToggleGui);
        for (HitEffect hit : new HitEffect[] {HitEffect.SLASH, HitEffect.STARS, HitEffect.THUNDER, HitEffect.COMIC}) {
            choose(context, hit, KillEffect.NONE);
            husk(context, server, 2.7, "");
            context.waitTicks(14);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitFor(mc -> born() > 0);
            wait(context, 0.12);
            large(context, "hit_" + hit.name().toLowerCase(Locale.ROOT));
            server.runCommand("tp @e[type=husk] ~ ~ ~900");
            context.waitTicks(4);
            context.runOnClient(mc -> effects().clear());
        }
    }

    /** For the page where the client is offered: knives, the HUD and a made-up song. */
    private static void page(ClientGameTestContext context, TestServerContext server) {
        VistaSettings s = VistaClient.settings();
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(mc -> {
            mc.options.guiScale().set(3);
            // The frame rate of a test says nothing, and the song that plays right now belongs to nobody else.
            s.elements.stream().filter(e -> e.id.equals("fps") || e.id.equals("music")).forEach(e -> e.enabled = false);
        });
        context.getInput().pressKey(options -> options.keyToggleGui);
        server.runCommand("gamerule show_advancement_messages false");
        // The second hand is only there while it holds nothing.
        server.runCommand("item replace entity @p hotbar.0 with netherite_sword");
        server.runCommand("item replace entity @p hotbar.1 with end_crystal 64");
        server.runCommand("item replace entity @p hotbar.2 with golden_apple 32");
        server.runCommand("item replace entity @p hotbar.3 with totem_of_undying");
        context.getInput().lookAt(150F, 2F);
        Object[][] knives = {{Knife.KARAMBIT, Finish.WYRMHIDE, WorldTheme.BLOSSOM}, {Knife.BUTTERFLY, Finish.EVENGLOW, WorldTheme.VOID_GARDEN},
            {Knife.BAYONET, Finish.STAR_ATLAS, WorldTheme.NORTHLIGHT}};
        for (Object[] one : knives) {
            context.runOnClient(mc -> ((WorldTheme) one[2]).apply(s));
            s.weapons.knife = (Knife) one[0];
            s.weapons.finish(Weapons.Kind.SWORD, (Finish) one[1]);
            context.waitTicks(40);
            String name = "page_" + one[0].toString().toLowerCase(Locale.ROOT);
            context.takeScreenshot(name + "_held");
            context.getInput().holdKey(InputConstants.KEY_V);
            for (int i = 0; i < 4; i++) {
                context.waitTicks(9);
                context.takeScreenshot(name + "_inspect_" + i);
            }
            context.getInput().releaseKey(InputConstants.KEY_V);
            context.waitTicks(50);
        }
    }

    /** A made-up song on open ground. Like all tests with music, it needs a folder that is on the PATH. */
    private static void sing(ClientGameTestContext context, TestServerContext server, Path folder) {
        VistaSettings s = VistaClient.settings();
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(mc -> {
            mc.options.guiScale().set(3);
            s.elements.stream().filter(e -> e.id.equals("fps")).forEach(e -> e.enabled = false);
        });
        context.getInput().pressKey(options -> options.keyToggleGui);
        server.runCommand("clear @p");
        server.runCommand("fill -14 -60 -14 14 -58 14 air");
        context.getInput().lookAt(166F, 0F);
        try {
            HttpServer site = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            site.createContext("/", exchange -> {
                byte[] answer = ("[{\"trackName\":\"Paper Lanterns\",\"artistName\":\"Mira Voss\",\"duration\":214.0,"
                        + "\"syncedLyrics\":\"[00:20.00]Paper lanterns over the water\\n[00:24.00]Carry my wish to the other side\"}]")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, answer.length);
                exchange.getResponseBody().write(answer);
                exchange.close();
            });
            site.start();
            System.setProperty("vista.lyrics", "http://127.0.0.1:" + site.getAddress().getPort() + "/");
            Files.writeString(folder.resolve("art"), "\n");
            Files.writeString(folder.resolve("song"), "spotify\tPaused\t22800000\t214000000\tPaper Lanterns\tMira Voss\thttps://open.spotify.com/track/1\n");
            Path script = Files.writeString(folder.resolve("playerctl"), "#!/bin/sh\ncd '" + folder
                    + "'\ncase \"$*\" in\n*artUrl*) cat art ;;\n*) cat song ;;\nesac\n");
            if (!script.toFile().setExecutable(true)) {
                throw new AssertionError("no permission for the pretend player");
            }
            for (WorldTheme theme : new WorldTheme[] {WorldTheme.VOID_GARDEN, WorldTheme.GOLDEN_HOUR}) {
                for (LyricStage.Place place : new LyricStage.Place[] {LyricStage.Place.FLOOR, LyricStage.Place.SKY}) {
                    context.runOnClient(mc -> {
                        theme.apply(s);
                        for (LyricStage.Place each : LyricStage.Place.values()) {
                            s.lyrics(each, each == place);
                        }
                        s.lyricBar(true);
                        mc.player.setXRot(place == LyricStage.Place.FLOOR ? 24 : -6);
                    });
                    context.waitTicks(45);
                    context.takeScreenshot("page_lyrics_" + theme.name().toLowerCase(Locale.ROOT) + "_" + place.name().toLowerCase(Locale.ROOT));
                }
            }
            site.stop(0);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    /** Every effect at two moments, small. */
    private static void survey(ClientGameTestContext context) {
        context.getInput().lookAt(0F, 4F);
        for (Object effect : Stream.concat(Stream.of(KillEffect.values()), Stream.of(HitEffect.values())).toList()) {
            double seconds = effect instanceof KillEffect k ? k.seconds : ((HitEffect) effect).seconds;
            if (seconds == 0) {
                continue;
            }
            context.runOnClient(mc -> {
                double x = mc.player.getX();
                double z = mc.player.getZ();
                if (effect instanceof KillEffect k) {
                    effects().kill(k, x, mc.player.getY(), z + 5.5, 0.3, 1.95, Util.getMillis());
                } else {
                    effects().hit((HitEffect) effect, x, mc.player.getY() + 1, z + 2.7, 0.3, 1.95, Util.getMillis());
                }
            });
            String name = (effect.getClass().getSimpleName() + "_" + effect).toLowerCase(Locale.ROOT);
            for (double part : new double[] {0.22, 0.55}) {
                wait(context, seconds * part);
                context.takeScreenshot("survey_" + name + "_" + Math.round(part * 100));
            }
            context.runOnClient(mc -> effects().clear());
        }
    }

    private static void choose(ClientGameTestContext context, HitEffect hit, KillEffect kill) {
        context.runOnClient(mc -> {
            VistaClient.settings().visuals.hit = hit;
            VistaClient.settings().visuals.kill = kill;
        });
    }

    private static void husk(ClientGameTestContext context, TestServerContext server, double away, String more) {
        server.runCommand("execute at @p run summon husk ~ ~ ~" + away + " {" + more
                + "NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
        context.waitTicks(5);
    }

    private static WorldEffects effects() {
        try {
            Field f = Class.forName("com.vinixy.vista.fabric.EffectsLayer").getDeclaredField("EFFECTS");
            f.setAccessible(true);
            return (WorldEffects) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** When the newest effect began, or 0 without any. */
    private static long born() {
        try {
            Field f = WorldEffects.class.getDeclaredField("runs");
            f.setAccessible(true);
            long newest = 0;
            for (Object run : (Iterable<?>) f.get(effects())) {
                Field born = run.getClass().getDeclaredField("born");
                born.setAccessible(true);
                newest = Math.max(newest, born.getLong(run));
            }
            return newest;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void wait(ClientGameTestContext context, double seconds) {
        long start = context.computeOnClient(mc -> born());
        context.waitFor(mc -> Util.getMillis() - start >= seconds * 1000);
    }

    private static void large(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1920, 1080));
    }

    /** A clearing with low hills and trees around it. */
    private static void garden(TestServerContext server) {
        server.runOnServer(s -> {
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            for (int x = -56; x <= 56; x++) {
                for (int z = -56; z <= 56; z++) {
                    for (int y = 0; y < hill(x, z); y++) {
                        Block block = y + 1 == hill(x, z) ? Blocks.GRASS_BLOCK : Blocks.DIRT;
                        s.overworld().setBlock(at.set(x, -60 + y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        });
        for (String lamp : new String[] {"-2 -60 -4", "3 -60 3", "-4 -60 2", "5 -60 -3", "-1 -60 6", "2 -60 -7"}) {
            server.runCommand("setblock " + lamp + " lantern");
        }
        Random random = new Random(11);
        String[] trees = {"cherry", "oak", "birch", "fancy_oak", "cherry"};
        String[] plants = {"short_grass", "short_grass", "fern", "poppy", "cornflower", "oxeye_daisy", "pink_tulip"};
        for (int i = 0; i < 420; i++) {
            int x = random.nextInt(101) - 50;
            int z = random.nextInt(101) - 50;
            String place = " " + x + " " + (-60 + hill(x, z)) + " " + z;
            if (i % 8 == 0 && Math.hypot(x, z) > 15) {
                server.runCommand("place feature minecraft:" + trees[random.nextInt(trees.length)] + place);
            } else if (Math.hypot(x, z) > 3 && Math.hypot(x, z) < 34) {
                server.runCommand("setblock" + place + " " + plants[random.nextInt(plants.length)] + " keep");
            }
        }
    }

    private static int hill(int x, int z) {
        double far = Math.max(0, Math.hypot(x, z) - 14);
        return (int) (Math.min(far, 24) * (0.22 + 0.16 * Math.sin(x * 0.13) * Math.cos(z * 0.11 + 1)));
    }

    private static void wear(ClientGameTestContext context, WorldTheme theme) {
        context.runOnClient(mc -> {
            VistaSettings s = VistaClient.settings();
            theme.apply(s);
            theme.wear(s.visuals);
        });
    }

    private static void both(ClientGameTestContext context, WorldTheme theme, String time) {
        wear(context, theme);
        context.waitTicks(30);
        String name = time + "_" + theme.name().toLowerCase(Locale.ROOT);
        shot(context, name + "_back", 28);
        context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        shot(context, name + "_front", 25);
        context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
    }

    /** Looks from a little to the side, without giving the body time to follow. */
    private static void shot(ClientGameTestContext context, String name, float aside) {
        float yaw = context.computeOnClient(mc -> mc.player.getYRot());
        context.runOnClient(mc -> turn(mc, yaw + aside));
        large(context, name);
        context.runOnClient(mc -> turn(mc, yaw));
    }

    private static void turn(Minecraft mc, float yaw) {
        mc.player.setYRot(yaw);
        mc.player.yRotO = yaw;
    }
}
