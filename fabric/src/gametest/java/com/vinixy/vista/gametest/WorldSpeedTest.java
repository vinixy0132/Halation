package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.SkyPreset;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Prints what each part of a theme costs, in milliseconds a frame. Checks nothing: machines differ too much. */
public final class WorldSpeedTest implements FabricClientGameTest {
    private static final int ROUNDS = 3;

    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings settings = VistaClient.settings();
        settings.visuals.themeOutfit = false;
        settings.hudVisible = false;
        context.runOnClient(minecraft -> {
            minecraft.options.renderDistance().set(8);
            minecraft.options.framerateLimit().set(260);
            minecraft.options.enableVsync().set(false);
        });
        Map<String, Consumer<Visuals>> parts = new LinkedHashMap<>();
        parts.put("nothing", v -> { });
        parts.put("land", v -> v.themeLand = true);
        parts.put("light", v -> v.themeLight = true);
        parts.put("grade", v -> v.themeGrade = true);
        parts.put("ambience", v -> v.ambience = WorldTheme.VOID_GARDEN.ambience());
        for (SkyPreset sky : SkyPreset.values()) {
            if (sky != SkyPreset.VANILLA && sky != SkyPreset.CUSTOM) {
                parts.put("sky " + sky, v -> v.sky = sky);
            }
        }
        parts.put("everything", v -> {
            v.themeLand = true;
            v.themeLight = true;
            v.themeGrade = true;
            v.sky = WorldTheme.VOID_GARDEN.sky;
            v.ambience = WorldTheme.VOID_GARDEN.ambience();
        });
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("gamemode spectator @p");
            world.getServer().runCommand("tp @p 0 -50 0 90 0");
            context.getInput().pressKey(InputConstants.KEY_F1);
            context.waitTicks(80);
            Map<String, Double> best = new LinkedHashMap<>();
            for (int round = 0; round < ROUNDS; round++) {
                parts.forEach((name, part) -> {
                    context.runOnClient(minecraft -> {
                        WorldTheme.VOID_GARDEN.apply(settings);
                        Visuals v = settings.visuals;
                        v.sky = SkyPreset.VANILLA;
                        v.ambience = Visuals.Ambience.NONE;
                        v.themeLand = false;
                        v.themeLight = false;
                        v.themeGrade = false;
                        part.accept(v);
                    });
                    // The game counts frames for whole seconds, so the first count still has the part before in it.
                    context.waitTicks(48);
                    best.merge(name, 1000.0 / context.computeOnClient(minecraft -> minecraft.getFps()), Math::min);
                });
            }
            best.forEach((name, millis) -> System.out.printf("SPEED %-18s %6.1f ms%n", name, millis));
        }
    }
}
