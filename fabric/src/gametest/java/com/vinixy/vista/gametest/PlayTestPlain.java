package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.fabric.VistaClient;
import java.util.EnumSet;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Looks at the plain pieces for PvP, standing and moving. */
public final class PlayTestPlain implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set 2000");
            context.runOnClient(mc -> {
                mc.options.fov().set(48);
                // The line to the server stays closed, or it would hear about a test player and say no.
                WardrobeStand.set("address", "");
            });
            context.getInput().lookAt(30, 8);
            context.getInput().holdKeyFor(options -> options.keyUp, 6);
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (Visuals.Cape cape : EnumSet.range(Visuals.Cape.RED_FADE, Visuals.Cape.LONE_BLADE)) {
                back(context, "cape_" + cape, v -> v.cape = cape);
            }
            for (Visuals.BackCosmetic wings : EnumSet.range(Visuals.BackCosmetic.SLIM_WINGS, Visuals.BackCosmetic.PIXEL_WINGS)) {
                back(context, "wings_" + wings, v -> v.back = wings);
            }
            both(context, "bandana", v -> v.head = Visuals.HeadCosmetic.BANDANA);
            both(context, "halo", v -> v.head = Visuals.HeadCosmetic.THIN_HALO);
            both(context, "all", v -> {
                v.head = Visuals.HeadCosmetic.BANDANA;
                v.back = Visuals.BackCosmetic.SLIM_WINGS;
                v.cape = Visuals.Cape.SLASH;
            });
            world.getServer().runCommand("time set 2000");
            camera(context, CameraType.THIRD_PERSON_BACK);
            context.getInput().holdKey(options -> options.keySprint);
            context.getInput().holdKey(options -> options.keyUp);
            context.waitTicks(16);
            context.takeScreenshot("plain_run");
            context.getInput().holdKeyFor(options -> options.keyJump, 2);
            context.waitTicks(4);
            context.takeScreenshot("plain_jump");
            context.getInput().releaseKey(options -> options.keyUp);
            context.getInput().releaseKey(options -> options.keySprint);
            // The next test starts without an outfit.
            wear(context, v -> { });
        }
    }

    private static void back(ClientGameTestContext context, String name, Consumer<Visuals> pieces) {
        wear(context, pieces);
        camera(context, CameraType.THIRD_PERSON_BACK);
        context.waitTicks(7);
        context.takeScreenshot("plain_" + name);
    }

    private static void both(ClientGameTestContext context, String name, Consumer<Visuals> pieces) {
        wear(context, pieces);
        camera(context, CameraType.THIRD_PERSON_BACK);
        context.waitTicks(9);
        context.takeScreenshot("plain_" + name + "_back");
        camera(context, CameraType.THIRD_PERSON_FRONT);
        context.takeScreenshot("plain_" + name + "_front");
    }

    private static void wear(ClientGameTestContext context, Consumer<Visuals> pieces) {
        context.runOnClient(mc -> {
            Visuals v = VistaClient.settings().visuals;
            v.head = Visuals.HeadCosmetic.NONE;
            v.back = Visuals.BackCosmetic.NONE;
            v.cape = Visuals.Cape.NONE;
            v.tail = Visuals.Tail.NONE;
            v.suit = Visuals.Suit.NONE;
            v.companion = Visuals.Companion.NONE;
            pieces.accept(v);
        });
    }

    private static void camera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(mc -> mc.options.setCameraType(type));
        context.waitTick();
    }
}
