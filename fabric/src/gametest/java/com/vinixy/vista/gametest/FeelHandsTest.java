package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Feel;
import com.vinixy.vista.core.SwingStyle;
import com.vinixy.vista.fabric.VistaClient;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Swing styles, hands of glass, a real mace smash and a real totem. */
public final class FeelHandsTest implements FabricClientGameTest {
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
            world.getServer().runCommand("fill -3 -57 28 3 -50 40 air");
            world.getServer().runCommand("fill -3 -58 28 3 -58 40 smooth_stone");
            context.runOnClient(mc -> mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE);
            world.getServer().runCommand("recipe give @p *");
            VistaClient.settings().hudVisible = false;
            VistaClient.settings().weapons.enabled = false;
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("tp @p 0 -57 38 180 6");
            world.getServer().runCommand("item replace entity @p hotbar.0 with diamond_sword");
            world.getServer().runCommand("effect give @p mining_fatigue 600 4 true");
            context.waitTicks(30);
            for (SwingStyle style : SwingStyle.values()) {
                f.swing = style;
                context.getInput().pressKey(options -> options.keyAttack);
                for (int i = 0; i < 5; i++) {
                    context.waitTicks(i == 0 ? 1 : 3);
                    context.takeScreenshot("swing_" + style.name().toLowerCase(Locale.ROOT) + "_" + i);
                }
                context.waitTicks(10);
            }
            f.swing = SwingStyle.NORMAL;
            f.glassHands = true;
            for (String item : List.of("air", "diamond_sword", "grass_block", "bow")) {
                world.getServer().runCommand("item replace entity @p hotbar.0 with " + item);
                context.waitTicks(25);
                context.takeScreenshot("glass_" + item);
            }
            f.glass = 0.15;
            context.waitTicks(3);
            context.takeScreenshot("glass_bow_clear");
            f.glassHands = false;
            world.getServer().runCommand("effect clear @p");
            world.getServer().runCommand("item replace entity @p hotbar.0 with mace");
            f.smash = true;
            f.impact = 1;
            world.getServer().runCommand("summon husk 0 -57 34 {NoAI:1b,Health:20f,Silent:1b}");
            context.waitTicks(30);
            context.takeScreenshot("mace_before");
            world.getServer().runCommand("tp @p 0 -45 35.6 180 60");
            context.waitFor(mc -> mc.player.getY() < -54.6 && mc.player.getY() > -57, 200);
            context.getInput().pressKey(options -> options.keyAttack);
            for (int i = 0; i < 7; i++) {
                context.waitTicks(1);
                context.takeScreenshot("mace_" + i);
            }
            world.getServer().runCommand("kill @e[type=husk]");
            f.pop = true;
            world.getServer().runCommand("tp @p 0 -57 38 180 6");
            world.getServer().runCommand("item replace entity @p weapon.offhand with totem_of_undying");
            context.waitTicks(40);
            world.getServer().runCommand("damage @p 1000 minecraft:generic");
            for (int i = 0; i < 9; i++) {
                context.waitTicks(1);
                context.takeScreenshot("totem_" + i);
            }
        }
    }
}
