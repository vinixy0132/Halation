package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.fabric.VistaClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;

/** A flat cape wherever the body bends: sneaking, turning, landing, in armour, riding, swimming, gliding and asleep. */
public final class PlayTestCapePoses implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("time set 2000");
            context.runOnClient(mc -> {
                mc.options.fov().set(50);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                VistaClient.settings().visuals.cape = Visuals.Cape.MIDNIGHT;
            });
            context.getInput().resizeWindow(1280, 720);
            context.getInput().lookAt(0, 8);
            context.getInput().holdKeyFor(options -> options.keyUp, 6);
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(16);

            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(14);
            context.takeScreenshot("cape_sneaking");
            side(context, "cape_sneaking_side");
            context.getInput().releaseKey(options -> options.keyShift);
            context.waitTicks(10);
            context.runOnClient(mc -> turn(mc, mc.player.getYRot() + 170));
            context.getInput().holdKeyFor(options -> options.keyUp, 3);
            context.waitTicks(1);
            context.takeScreenshot("cape_turning");
            context.waitTicks(14);
            context.getInput().holdKey(options -> options.keyJump);
            for (int i = 0; i < 4; i++) {
                context.waitTicks(3);
                side(context, "cape_jump_" + i);
            }
            context.getInput().releaseKey(options -> options.keyJump);
            context.waitTicks(14);

            for (String slot : new String[] {"head:helmet", "chest:chestplate", "legs:leggings", "feet:boots"}) {
                String[] s = slot.split(":");
                server.runCommand("item replace entity @p armor." + s[0] + " with netherite_" + s[1]);
            }
            context.waitTicks(10);
            side(context, "cape_armour");
            context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
            context.waitTicks(3);
            context.takeScreenshot("cape_inventory");
            context.setScreen(() -> null);
            server.runCommand("clear @p");

            server.runCommand("execute at @p run summon horse ~ ~ ~ {Tame:1b,NoAI:1b,Tags:[\"seat\"],"
                    + "equipment:{saddle:{id:\"saddle\"}}}");
            server.runCommand("ride @p mount @e[tag=seat,limit=1]");
            context.waitFor(mc -> mc.player.isPassenger());
            context.waitTicks(10);
            side(context, "cape_riding");
            context.waitTicks(20);
            side(context, "cape_riding_still");
            context.takeScreenshot("cape_riding_behind");
            context.runOnClient(mc -> VistaClient.settings().visuals.cape = Visuals.Cape.ROYAL);
            context.waitTicks(12);
            side(context, "cape_riding_cloth");
            context.runOnClient(mc -> VistaClient.settings().visuals.cape = Visuals.Cape.MIDNIGHT);
            server.runCommand("ride @p dismount");
            server.runCommand("kill @e[tag=seat]");
            context.waitTicks(4);

            server.runCommand("execute at @p run fill ~-3 ~-3 ~ ~3 ~-1 ~24 water");
            server.runCommand("execute at @p run tp @p ~ ~-2.5 ~2 0 0");
            context.waitTicks(4);
            context.getInput().lookAt(0F, 0F);
            context.getInput().holdKey(options -> options.keySprint);
            context.getInput().holdKey(options -> options.keyUp);
            context.waitFor(mc -> mc.player.getPose() == Pose.SWIMMING);
            context.waitTicks(14);
            side(context, "cape_swimming");
            context.getInput().releaseKey(options -> options.keyUp);
            context.getInput().releaseKey(options -> options.keySprint);

            server.runCommand("item replace entity @p armor.chest with elytra");
            server.runCommand("execute at @p run tp @p ~12 -60 ~ 0 8");
            context.waitTicks(20);
            for (Visuals.Cape cape : new Visuals.Cape[] {Visuals.Cape.MIDNIGHT, Visuals.Cape.BLACK_CAT, Visuals.Cape.DRAGON,
                Visuals.Cape.EMBER, Visuals.Cape.SYNTHWAVE, Visuals.Cape.SKYLINE, Visuals.Cape.BUTTERFLY, Visuals.Cape.NONE}) {
                context.runOnClient(mc -> VistaClient.settings().visuals.cape = cape);
                context.waitTicks(12);
                context.takeScreenshot("cape_elytra_" + cape.name().toLowerCase(Locale.ROOT));
            }
            context.runOnClient(mc -> VistaClient.settings().visuals.cape = Visuals.Cape.MIDNIGHT);
            server.runCommand("item replace entity @p armor.chest with elytra[enchantment_glint_override=true]");
            context.waitTicks(12);
            context.takeScreenshot("cape_elytra_enchanted");
            context.runOnClient(mc -> VistaClient.settings().visuals.cape = Visuals.Cape.NONE);
            context.waitTicks(12);
            context.takeScreenshot("cape_elytra_enchanted_none");
            context.runOnClient(mc -> VistaClient.settings().visuals.cape = Visuals.Cape.MIDNIGHT);
            context.waitTicks(12);
            server.runCommand("item replace entity @p armor.chest with elytra");
            server.runCommand("execute at @p run tp @p ~20 ~60 ~ 0 5");
            context.waitTicks(3);
            side(context, "cape_elytra_falling");
            context.waitTicks(3);
            context.getInput().holdKeyFor(options -> options.keyJump, 2);
            context.waitFor(mc -> mc.player.isFallFlying());
            context.waitTicks(14);
            side(context, "cape_elytra_gliding");
            context.takeScreenshot("cape_elytra_behind");
            server.runCommand("clear @p");
            server.runCommand("time set 18000");
            server.runCommand("execute at @p run tp @p ~40 -60 ~ 0 40");
            context.waitTicks(4);
            server.runCommand("execute at @p run setblock ~ ~ ~1 red_bed[facing=south,part=foot]");
            server.runCommand("execute at @p run setblock ~ ~ ~2 red_bed[facing=south,part=head]");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                BlockPos bed = player.blockPosition().south(2);
                player.startSleeping(bed);
            });
            context.waitFor(mc -> mc.player.isSleeping(), 40);
            context.waitTicks(4);
            side(context, "cape_sleeping");
        }
    }

    /** Swings the camera around without giving the body time to follow. */
    private static void side(ClientGameTestContext context, String name) {
        float yaw = context.computeOnClient(mc -> mc.player.getYRot());
        context.runOnClient(mc -> turn(mc, yaw + 70));
        context.takeScreenshot(name);
        context.runOnClient(mc -> turn(mc, yaw));
    }

    private static void turn(Minecraft mc, float yaw) {
        mc.player.setYRot(yaw);
        mc.player.yRotO = yaw;
    }
}
