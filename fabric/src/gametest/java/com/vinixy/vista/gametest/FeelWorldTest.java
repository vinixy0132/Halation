package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Daytime;
import com.vinixy.vista.core.Feel;
import com.vinixy.vista.core.SkyPreset;
import com.vinixy.vista.core.Weather;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Hotbar and chat on the move, motion blur, items on the ground, and the sky at another time and in other weather. */
public final class FeelWorldTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        Feel f = VistaClient.settings().feel;
        context.getInput().resizeWindow(960, 540);
        context.runOnClient(mc -> mc.options.guiScale().set(2));
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            for (String c : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false",
                    "gamerule show_advancement_messages false", "time set 4000")) {
                world.getServer().runCommand(c);
            }
            world.getServer().runOnServer(server -> WorldLookTest.landscape(server.overworld()));
            WorldLookTest.plant(world);
            context.runOnClient(mc -> mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE);
            world.getServer().runCommand("recipe give @p *");
            VistaClient.settings().hudVisible = false;
            context.runOnClient(mc -> mc.options.fov().set(80));
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("fill -3 -57 28 3 -50 40 air");
            world.getServer().runCommand("fill -3 -58 28 3 -58 40 smooth_stone");
            world.getServer().runCommand("tp @p 0 -57 38 180 4");
            String[] bar = {"diamond_sword", "golden_apple", "ender_pearl 16", "grass_block 64", "bow", "mace", "shield"};
            for (int i = 0; i < bar.length; i++) {
                world.getServer().runCommand("item replace entity @p hotbar." + i + " with " + bar[i]);
            }
            context.waitTicks(40);
            f.hotbar = true;
            f.chat = true;
            context.waitTicks(5);
            context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(6));
            for (int i = 0; i < 6; i++) {
                context.takeScreenshot("hotbar_" + i);
            }
            for (int i = 0; i < 3; i++) {
                world.getServer().runCommand("tellraw @a \"Message number " + (i + 1) + "\"");
                context.waitTicks(1);
                context.takeScreenshot("chat_" + i + "_new");
                context.waitTicks(12);
                context.takeScreenshot("chat_" + i + "_still");
            }
            f.blur = 1;
            for (int i = 0; i < 4; i++) {
                context.waitTicks(2);
                context.runOnClient(mc -> mc.player.turn(110, 0));
                context.takeScreenshot("blur_" + i);
            }
            context.waitTicks(5);
            context.takeScreenshot("blur_stands");
            f.blur = 0;
            world.getServer().runCommand("tp @p 0 -57 38 180 42");
            f.items = true;
            List<String> drops = List.of("diamond_sword", "golden_apple", "grass_block", "ender_pearl", "oak_log", "totem_of_undying",
                    "shield", "stone_slab", "mace");
            for (int i = 0; i < drops.size(); i++) {
                world.getServer().runCommand(String.format(Locale.ROOT, "summon item %.1f -54.6 %.1f {Item:{id:\"%s\",count:%d},PickupDelay:32767s}",
                        -1.4 + i % 3 * 1.4, 36.2 - i / 3 * 1.1, drops.get(i), i % 4 == 1 ? 20 : 1));
            }
            for (int i = 0; i < 4; i++) {
                context.waitTicks(3);
                context.takeScreenshot("items_fall_" + i);
            }
            context.waitTicks(40);
            context.takeScreenshot("items_lie");
            f.items = false;
            context.waitTicks(3);
            context.takeScreenshot("items_normal");
            world.getServer().runCommand("kill @e[type=item]");
            world.getServer().runCommand("tp @p 0 -57 36 200 -8");
            for (WorldTheme theme : new WorldTheme[] {WorldTheme.VANILLA, null}) {
                if (theme != null) {
                    context.runOnClient(mc -> theme.wear(VistaClient.settings().visuals));
                }
                String name = theme == null ? "own_" : "game_";
                for (Daytime time : List.of(Daytime.AS_IT_IS, Daytime.SUNSET, Daytime.NIGHT)) {
                    f.daytime = time;
                    world.getServer().runCommand("tp @p 0 -57 36 " + (time == Daytime.SUNSET ? 100 : 200) + " -8");
                    context.waitTicks(70);
                    context.takeScreenshot(name + "day_as_" + time.name().toLowerCase(Locale.ROOT));
                }
                f.daytime = Daytime.AS_IT_IS;
                world.getServer().runCommand("tp @p 0 -57 36 200 -8");
                if (theme == null) {
                    break;
                }
                for (Weather weather : List.of(Weather.RAIN, Weather.SNOW, Weather.STORM)) {
                    f.weather = weather;
                    context.waitTicks(80);
                    context.takeScreenshot(name + "weather_" + weather.name().toLowerCase(Locale.ROOT));
                }
                f.weather = Weather.AS_IT_IS;
                world.getServer().runCommand("time set 18000");
                context.waitTicks(80);
                context.takeScreenshot(name + "night_as_it_is");
                f.daytime = Daytime.NOON;
                context.waitTicks(80);
                context.takeScreenshot(name + "night_as_noon");
                f.daytime = Daytime.AS_IT_IS;
                world.getServer().runCommand("time set 4000");
                world.getServer().runCommand("weather rain");
                context.waitTicks(120);
                context.takeScreenshot(name + "rain_as_it_is");
                f.weather = Weather.CLEAR;
                context.waitTicks(80);
                context.takeScreenshot(name + "rain_as_clear");
                f.weather = Weather.AS_IT_IS;
                world.getServer().runCommand("weather clear");
                context.runOnClient(mc -> VistaClient.settings().visuals.sky = SkyPreset.values()[2]);
            }
        }
    }
}
