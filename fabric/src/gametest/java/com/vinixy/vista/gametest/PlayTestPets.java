package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.Visuals.Companion;
import com.vinixy.vista.fabric.VistaClient;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Looks at everything that flies next to the player, by day, running, by night and in high quality. */
public final class PlayTestPets implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set 2000");
            context.runOnClient(mc -> {
                mc.options.fov().set(40);
                // The line to the server stays closed, or it would hear about a test player and say no.
                WardrobeStand.set("address", "");
                // The koi belongs to Halation Plus.
                VistaClient.settings().share.link = mc.getUser().getProfileId().toString().replace("-", "");
                VistaClient.settings().share.plus = true;
            });
            context.getInput().resizeWindow(1280, 960);
            context.getInput().lookAt(30, 8);
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (Companion pet : Companion.values()) {
                if (pet == Companion.NONE) {
                    continue;
                }
                context.runOnClient(mc -> VistaClient.settings().visuals.companion = pet);
                look(context, CameraType.THIRD_PERSON_BACK, 9, "pet_" + pet + "_back");
                look(context, CameraType.THIRD_PERSON_FRONT, 5, "pet_" + pet + "_front");
                camera(context, CameraType.THIRD_PERSON_BACK);
                context.getInput().holdKey(options -> options.keySprint);
                context.getInput().holdKeyFor(options -> options.keyUp, 12);
                context.takeScreenshot("pet_" + pet + "_run");
                context.getInput().releaseKey(options -> options.keySprint);
            }
            // The outfit that needs the most room on its texture.
            context.runOnClient(mc -> {
                Visuals v = VistaClient.settings().visuals;
                v.head = Visuals.HeadCosmetic.TOP_HAT;
                v.back = Visuals.BackCosmetic.SERAPH_WINGS;
                v.tail = Visuals.Tail.DRAGON;
                v.companion = Companion.SPIRIT_KOI;
                v.cape = Visuals.Cape.PINES;
                v.neck = Visuals.Neck.GOLD_CHAIN;
                v.feet = Visuals.Feet.FIRE_STEPS;
            });
            look(context, CameraType.THIRD_PERSON_BACK, 25, "pet_largest_back");
            look(context, CameraType.THIRD_PERSON_FRONT, 5, "pet_largest_front");
            context.runOnClient(mc -> {
                Visuals v = VistaClient.settings().visuals;
                v.head = Visuals.HeadCosmetic.NONE;
                v.back = Visuals.BackCosmetic.NONE;
                v.tail = Visuals.Tail.NONE;
                v.cape = Visuals.Cape.NONE;
                v.neck = Visuals.Neck.NONE;
                v.feet = Visuals.Feet.NONE;
            });
            world.getServer().runCommand("time set 18000");
            context.runOnClient(mc -> VistaClient.settings().gloss.enabled = true);
            for (Companion pet : new Companion[] {Companion.BALLOON, Companion.WISP, Companion.GHOST, Companion.MINI_DRAGON}) {
                context.runOnClient(mc -> VistaClient.settings().visuals.companion = pet);
                look(context, CameraType.THIRD_PERSON_BACK, 25, "pet_" + pet + "_night");
            }
            context.getInput().pressKey(options -> options.keyToggleGui);
            // The next test starts without an outfit.
            context.runOnClient(mc -> {
                VistaClient.settings().share.plus = false;
                VistaClient.settings().share.link = "";
                VistaClient.settings().gloss.enabled = false;
                VistaClient.settings().visuals.companion = Companion.NONE;
            });
        }
    }

    private static void look(ClientGameTestContext context, CameraType type, int ticks, String name) {
        camera(context, type);
        context.waitTicks(ticks);
        context.takeScreenshot(name);
    }

    private static void camera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(mc -> mc.options.setCameraType(type));
        context.waitTick();
    }
}
