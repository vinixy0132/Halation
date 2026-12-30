package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.fabric.VistaClient;
import java.util.EnumSet;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Looks at the headbands from the front and the back, in high quality mode and while running. */
public final class PlayTestHeads implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set 2000");
            context.runOnClient(mc -> {
                mc.options.fov().set(30);
                // The line to the server stays closed, or it would hear about a test player and say no.
                WardrobeStand.set("address", "");
            });
            context.getInput().resizeWindow(1280, 960);
            context.getInput().lookAt(30, 8);
            context.getInput().holdKeyFor(options -> options.keyUp, 6);
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (Visuals.HeadCosmetic head : EnumSet.range(Visuals.HeadCosmetic.AZURE_DRAGON, Visuals.HeadCosmetic.BLACK_PAISLEY)) {
                wear(context, v -> v.head = head);
                context.waitTicks(3);
                // Half from the right, where the light falls.
                turned(context, head + "_front", CameraType.THIRD_PERSON_FRONT, -35);
                turned(context, head + "_back", CameraType.THIRD_PERSON_BACK, 25);
            }
            context.runOnClient(mc -> VistaClient.settings().gloss.enabled = true);
            context.waitTicks(20);
            for (Visuals.HeadCosmetic head : EnumSet.range(Visuals.HeadCosmetic.AZURE_DRAGON, Visuals.HeadCosmetic.BLACK_PAISLEY)) {
                wear(context, v -> v.head = head);
                // Frames take longer in this mode, and the piece from before stays until the new one is ready.
                context.waitTicks(10);
                turned(context, "gloss_" + head, CameraType.THIRD_PERSON_FRONT, -35);
            }
            context.runOnClient(mc -> VistaClient.settings().gloss.enabled = false);
            wear(context, v -> v.head = Visuals.HeadCosmetic.AZURE_DRAGON);
            camera(context, CameraType.THIRD_PERSON_BACK);
            context.waitTicks(8);
            context.getInput().holdKey(options -> options.keySprint);
            context.getInput().holdKey(options -> options.keyUp);
            for (int i = 0; i < 4; i++) {
                context.waitTicks(i == 0 ? 16 : 3);
                context.takeScreenshot("head_run_" + i);
            }
            context.getInput().releaseKey(options -> options.keyUp);
            context.getInput().releaseKey(options -> options.keySprint);
            // The next test starts without an outfit.
            wear(context, v -> { });
        }
    }

    /** The head turns to the side, while the body stays behind a little. */
    private static void turned(ClientGameTestContext context, String name, CameraType type, float angle) {
        context.getInput().lookAt(30, 4);
        camera(context, type);
        context.runOnClient(mc -> {
            mc.player.yHeadRot += angle;
            mc.player.yHeadRotO += angle;
        });
        context.takeScreenshot("head_" + name);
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
