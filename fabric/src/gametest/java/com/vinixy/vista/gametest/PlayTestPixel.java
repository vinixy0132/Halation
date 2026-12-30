package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.fabric.VistaClient;
import java.util.EnumSet;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Looks at the pieces made of pixels, standing and moving. */
public final class PlayTestPixel implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set 2000");
            context.runOnClient(mc -> {
                mc.options.fov().set(46);
                // The line to the server stays closed, or it would hear about a test player and say no.
                WardrobeStand.set("address", "");
            });
            context.getInput().resizeWindow(1280, 960);
            context.getInput().lookAt(30, 8);
            context.getInput().holdKeyFor(options -> options.keyUp, 6);
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (Visuals.BackCosmetic wings : EnumSet.range(Visuals.BackCosmetic.ANGEL_WINGS, Visuals.BackCosmetic.SOUL_LANTERN)) {
                back(context, "" + wings, v -> v.back = wings);
            }
            for (Visuals.Cape cape : EnumSet.range(Visuals.Cape.INK_GATE, Visuals.Cape.RIFT)) {
                back(context, "" + cape, v -> v.cape = cape);
            }
            for (Visuals.HeadCosmetic head : EnumSet.range(Visuals.HeadCosmetic.PIXEL_VISOR, Visuals.HeadCosmetic.RIFT_HORNS)) {
                both(context, "" + head, v -> v.head = head);
            }
            both(context, "chain", v -> v.neck = Visuals.Neck.GOLD_CHAIN);
            both(context, "balloon", v -> v.companion = Visuals.Companion.BALLOON);
            both(context, "fire", v -> v.feet = Visuals.Feet.FIRE_STEPS);
            both(context, "outfit", v -> {
                v.head = Visuals.HeadCosmetic.RIFT_HORNS;
                v.back = Visuals.BackCosmetic.ASTRAL_WINGS;
                v.neck = Visuals.Neck.GOLD_CHAIN;
                v.feet = Visuals.Feet.SOUL_STEPS;
            });
            both(context, "outfit_angel", v -> {
                v.head = Visuals.HeadCosmetic.PIXEL_VISOR;
                v.back = Visuals.BackCosmetic.ANGEL_WINGS;
                v.neck = Visuals.Neck.GOLD_CHAIN;
                v.cape = Visuals.Cape.GLITCH;
            });
            both(context, "outfit_ember", v -> {
                v.head = Visuals.HeadCosmetic.CAT_HEADSET;
                v.back = Visuals.BackCosmetic.EMBER_WINGS;
                v.feet = Visuals.Feet.FIRE_STEPS;
            });
            context.runOnClient(mc -> VistaClient.settings().gloss.enabled = true);
            context.waitTicks(20);
            both(context, "gloss_chain", v -> {
                v.head = Visuals.HeadCosmetic.PIXEL_VISOR;
                v.neck = Visuals.Neck.GOLD_CHAIN;
                v.back = Visuals.BackCosmetic.SOUL_LANTERN;
            });
            both(context, "gloss_astral", v -> v.back = Visuals.BackCosmetic.ASTRAL_WINGS);
            context.runOnClient(mc -> VistaClient.settings().gloss.enabled = false);
            wear(context, v -> {
                v.back = Visuals.BackCosmetic.DEVIL_WINGS;
                v.feet = Visuals.Feet.FIRE_STEPS;
            });
            camera(context, CameraType.THIRD_PERSON_BACK);
            context.waitTicks(8);
            context.getInput().holdKey(options -> options.keySprint);
            context.getInput().holdKey(options -> options.keyUp);
            context.waitTicks(16);
            context.takeScreenshot("pixel_run");
            context.getInput().holdKeyFor(options -> options.keyJump, 2);
            context.waitTicks(3);
            context.takeScreenshot("pixel_jump");
            context.waitTicks(3);
            context.takeScreenshot("pixel_jump_later");
            context.getInput().releaseKey(options -> options.keyUp);
            context.getInput().releaseKey(options -> options.keySprint);
            context.getInput().pressKey(options -> options.keyToggleGui);
            // The next test starts without an outfit.
            wear(context, v -> { });
        }
    }

    private static void back(ClientGameTestContext context, String name, Consumer<Visuals> pieces) {
        wear(context, pieces);
        camera(context, CameraType.THIRD_PERSON_BACK);
        context.waitTicks(7);
        context.takeScreenshot("pixel_" + name);
    }

    private static void both(ClientGameTestContext context, String name, Consumer<Visuals> pieces) {
        wear(context, pieces);
        camera(context, CameraType.THIRD_PERSON_BACK);
        context.waitTicks(9);
        context.takeScreenshot("pixel_" + name + "_back");
        camera(context, CameraType.THIRD_PERSON_FRONT);
        context.takeScreenshot("pixel_" + name + "_front");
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
            v.neck = Visuals.Neck.NONE;
            v.feet = Visuals.Feet.NONE;
            pieces.accept(v);
        });
    }

    private static void camera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(mc -> mc.options.setCameraType(type));
        context.waitTick();
    }
}
