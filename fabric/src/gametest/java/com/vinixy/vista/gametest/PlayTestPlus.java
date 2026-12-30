package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.fabric.VistaClient;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Looks at the pieces of Halation Plus from both sides, by day and by night, standing and moving. */
public final class PlayTestPlus implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set 2000");
            context.runOnClient(mc -> {
                mc.options.fov().set(48);
                // The line to the server stays closed, or it would hear about a test player and say no.
                WardrobeStand.set("address", "");
                WardrobeStand.join(mc, true);
            });
            context.getInput().lookAt(30, 8);
            context.getInput().holdKeyFor(options -> options.keyUp, 6);
            context.getInput().pressKey(options -> options.keyToggleGui);
            both(context, "eclipse", v -> v.head = Visuals.HeadCosmetic.ECLIPSE_HALO);
            both(context, "blades", v -> v.back = Visuals.BackCosmetic.BLADE_WINGS);
            both(context, "oni", v -> v.head = Visuals.HeadCosmetic.ONI_MASK);
            both(context, "dragon", v -> v.head = Visuals.HeadCosmetic.AZURE_DRAGON);
            both(context, "liquid", v -> v.head = Visuals.HeadCosmetic.LIQUID_BLUE);
            both(context, "astral", v -> v.back = Visuals.BackCosmetic.ASTRAL_WINGS);
            both(context, "cape", v -> v.cape = Visuals.Cape.EVENT_HORIZON);
            both(context, "kintsugi", v -> v.suit = Visuals.Suit.KINTSUGI);
            both(context, "koi", v -> v.companion = Visuals.Companion.SPIRIT_KOI);
            both(context, "lily", v -> v.cape = Visuals.Cape.SPIDER_LILY);
            both(context, "soul", v -> v.feet = Visuals.Feet.SOUL_STEPS);
            world.getServer().runCommand("time set 18000");
            context.waitTicks(10);
            both(context, "all", v -> {
                v.head = Visuals.HeadCosmetic.ECLIPSE_HALO;
                v.back = Visuals.BackCosmetic.BLADE_WINGS;
                v.cape = Visuals.Cape.EVENT_HORIZON;
                v.suit = Visuals.Suit.KINTSUGI;
                v.companion = Visuals.Companion.SPIRIT_KOI;
            });
            world.getServer().runCommand("time set 2000");
            camera(context, CameraType.THIRD_PERSON_BACK);
            context.getInput().holdKey(options -> options.keySprint);
            context.getInput().holdKey(options -> options.keyUp);
            context.waitTicks(16);
            context.takeScreenshot("plus_run");
            context.getInput().holdKeyFor(options -> options.keyJump, 2);
            context.waitTicks(4);
            context.takeScreenshot("plus_jump");
            context.getInput().releaseKey(options -> options.keyUp);
            context.getInput().releaseKey(options -> options.keySprint);
        }
    }

    private static void both(ClientGameTestContext context, String name, Consumer<Visuals> pieces) {
        context.runOnClient(mc -> {
            Visuals v = VistaClient.settings().visuals;
            v.head = Visuals.HeadCosmetic.NONE;
            v.back = Visuals.BackCosmetic.NONE;
            v.cape = Visuals.Cape.NONE;
            v.tail = Visuals.Tail.NONE;
            v.suit = Visuals.Suit.NONE;
            v.companion = Visuals.Companion.NONE;
            v.feet = Visuals.Feet.NONE;
            pieces.accept(v);
        });
        camera(context, CameraType.THIRD_PERSON_BACK);
        context.waitTicks(9);
        context.takeScreenshot("plus_" + name + "_back");
        camera(context, CameraType.THIRD_PERSON_FRONT);
        context.takeScreenshot("plus_" + name + "_front");
    }

    private static void camera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(mc -> mc.options.setCameraType(type));
        context.waitTick();
    }
}
