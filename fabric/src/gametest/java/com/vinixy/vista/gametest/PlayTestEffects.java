package com.vinixy.vista.gametest;

import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldEffects;
import com.vinixy.vista.fabric.VistaClient;
import java.lang.reflect.Field;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.util.Util;

/** Every jump mark, trail, aura and thing in the air, by day and by night, and the kill effects with one large shape. */
public final class PlayTestEffects implements FabricClientGameTest {
    private static final KillEffect[] KILLS = {KillEffect.BLOOD, KillEffect.FIREWORK, KillEffect.CONFETTI, KillEffect.GALAXY,
        KillEffect.BUTTERFLIES, KillEffect.BATS, KillEffect.ROSES, KillEffect.PIXELATE};

    private ClientGameTestContext context;
    private TestServerContext server;

    @Override
    public void runTest(ClientGameTestContext test) {
        context = test;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            server = world.getServer();
            for (String line : new String[] {"time set 2000", "gamerule spawn_mobs false", "gamemode creative @p",
                "kill @e[type=!player]"}) {
                server.runCommand(line);
            }
            context.runOnClient(mc -> mc.options.fov().set(70));
            context.getInput().pressKey(options -> options.keyToggleGui);
            set(v -> v.jump = Visuals.JumpStyle.NONE);
            kills();
            for (String time : new String[] {"day", "night"}) {
                server.runCommand("time set " + (time.equals("day") ? 2000 : 18000));
                for (Visuals.Ambience air : Visuals.Ambience.values()) {
                    set(v -> v.ambience = air);
                    camera(CameraType.FIRST_PERSON);
                    server.runCommand("tp @p 0.5 -60 0.5 0 -4");
                    if (air != Visuals.Ambience.NONE) {
                        context.waitTicks(20);
                        picture("air", air, time);
                    }
                }
                set(v -> v.ambience = Visuals.Ambience.NONE);
                camera(CameraType.THIRD_PERSON_BACK);
                for (Visuals.Aura aura : Visuals.Aura.values()) {
                    set(v -> v.aura = aura);
                    server.runCommand("tp @p 0.5 -60 0.5 30 18");
                    if (aura != Visuals.Aura.NONE) {
                        context.waitTicks(25);
                        picture("aura", aura, time);
                    }
                }
                set(v -> v.aura = Visuals.Aura.NONE);
            }
            server.runCommand("time set 2000");
            // In creative mode a second jump soon after the first one is the start of a flight.
            server.runCommand("gamemode survival @p");
            jumps();
            trails();
            // The next test starts with its own eyes and with the HUD.
            set(v -> v.trail = Visuals.Trail.NONE);
            context.getInput().pressKey(options -> options.keyToggleGui);
            camera(CameraType.FIRST_PERSON);
            context.runOnClient(mc -> VistaClient.settings().hudVisible = true);
        }
    }

    private void kills() {
        server.runCommand("tp @p 0.5 -60 0.5 0 4");
        context.waitTicks(20);
        for (KillEffect effect : KILLS) {
            long start = context.computeOnClient(mc -> {
                effects().clear();
                long now = Util.getMillis();
                effects().kill(effect, 0.5, -60, 5.5, 0.3, 1.8, now);
                return now;
            });
            for (double part : new double[] {0.16, 0.42, 0.7}) {
                context.waitFor(mc -> Util.getMillis() - start >= part * effect.seconds * 1000);
                picture("kill", effect, "" + Math.round(part * 100));
            }
        }
        context.runOnClient(mc -> effects().clear());
    }

    private void jumps() {
        for (Visuals.JumpStyle jump : Visuals.JumpStyle.values()) {
            if (jump == Visuals.JumpStyle.NONE) {
                continue;
            }
            set(v -> v.jump = jump);
            server.runCommand("tp @p 0.5 -60 0.5 30 35");
            context.waitTicks(15);
            context.getInput().holdKeyFor(options -> options.keyJump, 2);
            context.waitTicks(7);
            picture("jump", jump, "1");
            context.waitTicks(5);
            picture("jump", jump, "2");
        }
        set(v -> v.jump = Visuals.JumpStyle.NONE);
    }

    private void trails() {
        for (Visuals.Trail trail : Visuals.Trail.values()) {
            if (trail == Visuals.Trail.NONE) {
                continue;
            }
            set(v -> v.trail = trail);
            server.runCommand("tp @p 0.5 -60 0.5 0 14");
            context.waitTicks(10);
            context.getInput().holdKey(options -> options.keySprint);
            context.getInput().holdKey(options -> options.keyUp);
            context.waitTicks(16);
            picture("trail", trail, "run");
            context.getInput().lookAt(70F, 14F);
            context.waitTicks(5);
            picture("trail", trail, "turn");
            context.getInput().holdKeyFor(options -> options.keyJump, 2);
            context.waitTicks(6);
            picture("trail", trail, "jump");
            context.getInput().releaseKey(options -> options.keyUp);
            context.getInput().releaseKey(options -> options.keySprint);
            context.waitTicks(4);
        }
    }

    private void set(Consumer<Visuals> change) {
        context.runOnClient(mc -> {
            VistaSettings s = VistaClient.settings();
            s.hudVisible = false;
            change.accept(s.visuals);
        });
    }

    private void camera(CameraType type) {
        context.runOnClient(mc -> mc.options.setCameraType(type));
    }

    private void picture(String kind, Enum<?> which, String when) {
        context.takeScreenshot("fx_" + kind + "_" + which.name().toLowerCase(Locale.ROOT) + "_" + when);
    }

    private static WorldEffects effects() {
        try {
            Field f = Class.forName("com.vinixy.vista.fabric.EffectsLayer").getDeclaredField("EFFECTS");
            f.setAccessible(true);
            return (WorldEffects) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
