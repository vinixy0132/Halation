package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;

/** Wears wings, a cape and a companion where a body bends in ways they were not made for. */
public final class PlayTestPoses implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("time set 2000");
            context.runOnClient(mc -> {
                mc.options.fov().set(55);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            context.getInput().lookAt(0, 10);
            context.getInput().holdKeyFor(options -> options.keyUp, 6);
            context.getInput().pressKey(options -> options.keyToggleGui);

            for (boolean wings : new boolean[] {true, false}) {
                String name = wings ? "wings_" : "cape_";
                wear(context, wings);
                armour(server);
                context.waitTicks(12);
                context.takeScreenshot("pose_" + name + "armour");
                context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
                context.waitTicks(3);
                context.takeScreenshot("pose_" + name + "inventory");
                context.setScreen(() -> null);
                server.runCommand("clear @a");

                server.runCommand("execute at @p run summon horse ~ ~ ~ {Tame:1b,NoAI:1b,Tags:[\"seat\"],"
                        + "equipment:{saddle:{id:\"saddle\"}}}");
                server.runCommand("ride @p mount @e[tag=seat,limit=1]");
                context.waitFor(mc -> mc.player.isPassenger());
                context.waitTicks(8);
                side(context, "pose_" + name + "riding");
                server.runCommand("ride @p dismount");
                server.runCommand("kill @e[tag=seat]");
                context.waitTicks(4);
            }

            server.runCommand("execute at @p run fill ~-3 ~-3 ~ ~3 ~-1 ~24 water");
            server.runCommand("execute at @p run tp @p ~ ~-2.5 ~2 0 0");
            context.waitTicks(4);
            context.getInput().lookAt(0F, 0F);
            context.getInput().holdKey(options -> options.keySprint);
            context.getInput().holdKey(options -> options.keyUp);
            context.waitFor(mc -> mc.player.getPose() == Pose.SWIMMING);
            context.waitTicks(14);
            side(context, "pose_cape_swimming");
            wear(context, true);
            context.waitTicks(14);
            side(context, "pose_wings_swimming");
            context.getInput().releaseKey(options -> options.keyUp);
            context.getInput().releaseKey(options -> options.keySprint);

            server.runCommand("item replace entity @p armor.chest with elytra");
            server.runCommand("execute at @p run tp @p ~20 ~60 ~ 0 5");
            context.waitTicks(6);
            context.getInput().holdKeyFor(options -> options.keyJump, 2);
            context.waitFor(mc -> mc.player.isFallFlying());
            context.waitTicks(14);
            side(context, "pose_wings_gliding");
            wear(context, false);
            context.waitTicks(8);
            side(context, "pose_cape_gliding");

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
            side(context, "pose_cape_sleeping");
        }
    }

    /** Swings the camera around without giving the body time to follow. */
    private static void side(ClientGameTestContext context, String name) {
        float yaw = context.computeOnClient(mc -> mc.player.getYRot());
        context.runOnClient(mc -> turn(mc, yaw + 75));
        context.takeScreenshot(name);
        context.runOnClient(mc -> turn(mc, yaw));
    }

    private static void turn(Minecraft mc, float yaw) {
        mc.player.setYRot(yaw);
        mc.player.yRotO = yaw;
    }

    private static void armour(TestServerContext server) {
        server.runCommand("item replace entity @p armor.head with diamond_helmet");
        server.runCommand("item replace entity @p armor.chest with diamond_chestplate");
        server.runCommand("item replace entity @p armor.legs with diamond_leggings");
        server.runCommand("item replace entity @p armor.feet with diamond_boots");
    }

    private static void wear(ClientGameTestContext context, boolean wings) {
        context.runOnClient(mc -> {
            Visuals v = VistaClient.settings().visuals;
            WorldTheme.CINDER.wear(v);
            if (!wings) {
                v.back = Visuals.BackCosmetic.NONE;
                v.cape = Visuals.Cape.GALAXY;
                v.tail = Visuals.Tail.FOX;
                v.head = Visuals.HeadCosmetic.CROWN;
                v.suit = Visuals.Suit.RUNES;
            }
        });
    }
}
