package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.fabric.VistaClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** The flat capes with a picture: standing, at a sprint and in a jump with and without waving, at night, under wings. */
public final class PlayTestCapes implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("time set 3000");
            context.runOnClient(mc -> {
                mc.options.fov().set(45);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            context.getInput().resizeWindow(1280, 720);
            context.getInput().lookAt(25F, 4F);
            context.getInput().holdKeyFor(options -> options.keyUp, 6);
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (Visuals.Cape cape : Visuals.Cape.values()) {
                if (cape == Visuals.Cape.SUNRISE) {
                    break;
                }
                if (cape != Visuals.Cape.NONE) {
                    wear(context, cape, true);
                    context.takeScreenshot("capes_" + cape.name().toLowerCase(Locale.ROOT));
                }
            }
            for (boolean wavy : new boolean[] {true, false}) {
                String name = wavy ? "wavy" : "straight";
                wear(context, Visuals.Cape.SYNTHWAVE, wavy);
                side(context, "capes_" + name + "_standing");
                context.getInput().holdKey(options -> options.keySprint);
                context.getInput().holdKey(options -> options.keyUp);
                context.waitTicks(6);
                side(context, "capes_" + name + "_starting");
                context.waitTicks(16);
                side(context, "capes_" + name + "_sprinting");
                context.getInput().holdKeyFor(options -> options.keyJump, 2);
                context.waitTicks(6);
                side(context, "capes_" + name + "_jumping");
                context.getInput().releaseKey(options -> options.keyUp);
                context.getInput().releaseKey(options -> options.keySprint);
                context.waitTicks(5);
                side(context, "capes_" + name + "_stopping");
                context.waitTicks(20);
            }
            server.runCommand("time set 18000");
            for (Visuals.Cape cape : new Visuals.Cape[] {Visuals.Cape.NEON_HEART, Visuals.Cape.EMBER, Visuals.Cape.WHITE}) {
                wear(context, cape, true);
                context.takeScreenshot("capes_night_" + cape.name().toLowerCase(Locale.ROOT));
            }
            server.runCommand("time set 3000");
            context.runOnClient(mc -> VistaClient.settings().visuals.back = Visuals.BackCosmetic.FEATHER_WINGS);
            wear(context, Visuals.Cape.MIDNIGHT, true);
            context.takeScreenshot("capes_wings");
            context.runOnClient(mc -> {
                VistaClient.settings().visuals.back = Visuals.BackCosmetic.NONE;
                VistaClient.settings().visuals.tail = Visuals.Tail.FOX;
            });
            wear(context, Visuals.Cape.SAKURA, false);
            side(context, "capes_tail");
        }
    }

    private static void wear(ClientGameTestContext context, Visuals.Cape cape, boolean wavy) {
        context.runOnClient(mc -> {
            VistaClient.settings().visuals.cape = cape;
            VistaClient.settings().visuals.wavyCape = wavy;
        });
        context.waitTicks(14);
    }

    /** Swings the camera around without giving the body time to follow. */
    private static void side(ClientGameTestContext context, String name) {
        float yaw = context.computeOnClient(mc -> mc.player.getYRot());
        turn(context, yaw + 62);
        context.takeScreenshot(name);
        turn(context, yaw);
    }

    private static void turn(ClientGameTestContext context, float yaw) {
        context.runOnClient(mc -> {
            mc.player.setYRot(yaw);
            mc.player.yRotO = yaw;
        });
    }
}
