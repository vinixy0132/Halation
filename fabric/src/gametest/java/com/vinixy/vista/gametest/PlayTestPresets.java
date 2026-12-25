package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Preset;
import com.vinixy.vista.core.PvpStyle;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.fabric.VistaClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Puts on every preset inside a world, one after the other, as someone trying them out does. */
public final class PlayTestPresets implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings settings = VistaClient.settings();
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("time set 2000");
            server.runCommand("effect give @p resistance infinite 4 true");
            server.runCommand("item replace entity @p weapon.mainhand with netherite_sword");
            server.runCommand("item replace entity @p weapon.offhand with totem_of_undying");
            server.runCommand("give @p end_crystal 40");
            server.runCommand("fill -14 -61 6 14 -61 30 grass_block");
            server.runCommand("fill 5 -60 14 8 -57 17 oak_log");
            server.runCommand("fill -9 -60 18 -6 -58 21 stone");
            for (Preset preset : Preset.values()) {
                String name = "preset_" + preset.name().toLowerCase(Locale.ROOT);
                context.runOnClient(mc -> settings.preset(preset));
                context.getInput().lookAt(0F, -4F);
                context.waitTicks(30);
                server.runCommand("summon cow 0 -60 4 {NoAI:1b,Silent:1b,Tags:[\"t\"]}");
                context.waitTicks(4);
                server.runCommand("damage @e[tag=t,limit=1] 1000 player_attack by @p");
                server.runCommand("summon tnt 2 -60 9 {fuse:1}");
                context.waitTicks(10);
                context.takeScreenshot(name + "_eyes");
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
                context.waitTicks(12);
                context.takeScreenshot(name + "_front");
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
                server.runCommand("fill -14 -61 6 14 -61 30 grass_block");
                server.runCommand("fill -14 -60 0 14 -60 13 air");
                if (settings.preset() != preset) {
                    throw new AssertionError(preset + " did not stay on, now " + settings.preset());
                }
            }
            context.runOnClient(mc -> {
                settings.preset(Preset.CLEAN);
                settings.style(PvpStyle.CRYSTAL);
                settings.preset(Preset.FROST);
            });
            context.waitTicks(30);
            context.takeScreenshot("preset_frost_crystal");
            if (settings.pvp.style() != PvpStyle.CRYSTAL || settings.preset() != Preset.FROST) {
                throw new AssertionError("the fighting style did not stay on");
            }
        }
    }
}
