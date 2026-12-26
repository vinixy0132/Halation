package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Looks at single pieces from close by. Which ones: -Dvista.wear="head:HORNS,back:KATANAS,tail:FOX,cape:KOI,companion:GHOST".
 * With -Dvista.gloss=true they are seen in the high quality mode.
 */
public final class PlayTestClose implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set 2000");
            context.runOnClient(mc -> {
                mc.options.fov().set(30);
                VistaClient.settings().gloss.enabled = Boolean.getBoolean("vista.gloss");
            });
            context.getInput().lookAt(30, 10);
            context.getInput().holdKeyFor(options -> options.keyUp, 6);
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (String item : System.getProperty("vista.wear", "head:KITSUNE_MASK,back:KATANAS").split(",")) {
                String[] part = item.split(":");
                context.runOnClient(mc -> {
                    Visuals v = VistaClient.settings().visuals;
                    WorldTheme.VANILLA.wear(v);
                    switch (part[0]) {
                        case "head" -> v.head = Visuals.HeadCosmetic.valueOf(part[1]);
                        case "back" -> v.back = Visuals.BackCosmetic.valueOf(part[1]);
                        case "cape" -> v.cape = Visuals.Cape.valueOf(part[1]);
                        case "tail" -> v.tail = Visuals.Tail.valueOf(part[1]);
                        default -> v.companion = Visuals.Companion.valueOf(part[1]);
                    }
                    mc.player.getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(part[0].equals("head") ? 3.3 : 5.2);
                });
                String name = "close_" + part[1].toLowerCase(Locale.ROOT);
                both(context, name);
                if (part[0].equals("back")) {
                    // Wings open in the air.
                    context.runOnClient(mc -> {
                        mc.player.getAbilities().flying = true;
                        mc.player.setDeltaMovement(0, 0.5, 0);
                    });
                    context.waitTicks(30);
                    both(context, name + "_air");
                    context.runOnClient(mc -> mc.player.getAbilities().flying = false);
                    context.waitTicks(30);
                }
            }
        }
    }

    private static void both(ClientGameTestContext context, String name) {
        for (CameraType side : new CameraType[] {CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT}) {
            context.runOnClient(mc -> mc.options.setCameraType(side));
            context.waitTicks(8);
            context.takeScreenshot(TestScreenshotOptions.of(name + (side == CameraType.THIRD_PERSON_BACK ? "_back" : "_front"))
                    .withSize(1200, 900));
        }
    }
}
