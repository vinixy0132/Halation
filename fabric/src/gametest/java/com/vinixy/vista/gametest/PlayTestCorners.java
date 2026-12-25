package com.vinixy.vista.gametest;

import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldEffects;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.lang.reflect.Field;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Effects on stairs and slabs and below low ceilings, tails under capes, and the potion list next to the chat. */
public final class PlayTestCorners implements FabricClientGameTest {
    private static final KillEffect[] ON_STEPS = {KillEffect.SHOCKWAVE, KillEffect.DOOMSDAY, KillEffect.BLOOD, KillEffect.FROST,
        KillEffect.DRAGON};
    private static final KillEffect[] INSIDE = {KillEffect.BLOOD_RAIN, KillEffect.SKULL, KillEffect.BUTTERFLIES,
        KillEffect.SWORD_RAIN, KillEffect.METEOR, KillEffect.GALAXY, KillEffect.LIGHTNING};

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("time set 2000");
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("kill @e[type=!player]");
            // Stairs going up to the east, a field of slabs behind them, and a room two blocks high.
            for (int i = 0; i < 5; i++) {
                server.runCommand("fill " + (2 + i) + " " + (-60 + i) + " 3 " + (2 + i) + " " + (-60 + i)
                        + " 9 stone_brick_stairs[facing=east]");
                if (i > 0) {
                    server.runCommand("fill " + (2 + i) + " -60 3 " + (2 + i) + " " + (-61 + i) + " 9 stone_bricks");
                }
            }
            for (int x = -10; x < -2; x++) {
                for (int z = 3; z < 11; z++) {
                    if ((x + z * 3) % 4 < 2) {
                        server.runCommand("setblock " + x + " -60 " + z + " smooth_stone_slab");
                    }
                }
            }
            server.runCommand("fill 20 -61 0 32 -57 12 stone_bricks");
            server.runCommand("fill 21 -60 1 31 -58 11 air");
            server.runCommand("fill 21 -58 6 31 -58 11 stone_bricks");
            server.runCommand("fill 21 -60 11 31 -59 11 sea_lantern");
            context.runOnClient(mc -> mc.options.fov().set(70));
            context.getInput().pressKey(options -> options.keyToggleGui);

            server.runCommand("tp @p -1.0 -56 6.0 -90 42");
            server.runCommand("setblock -1 -57 5 barrier");
            server.runCommand("setblock -2 -57 5 barrier");
            server.runCommand("setblock -1 -57 6 barrier");
            server.runCommand("setblock -2 -57 6 barrier");
            context.waitTicks(20);
            for (KillEffect effect : ON_STEPS) {
                play(context, effect, "stairs", 4.6, -57, 6.4, 0.35, 0.9);
            }
            context.getInput().lookAt(90F, 42F);
            context.waitTicks(10);
            play(context, KillEffect.SHOCKWAVE, "slabs", -5.5, -60, 6.5, 0.35, 0.8);
            play(context, KillEffect.GALAXY, "slabs", -5.5, -60, 6.5, 0.6, 1.2);

            aura(context, Visuals.Aura.SIGIL);
            server.runCommand("tp @p 4.6 -57 6.4 -60 40");
            context.waitTicks(20);
            context.takeScreenshot("corner_aura_sigil_stairs");
            aura(context, Visuals.Aura.FLAMES);
            context.waitTicks(4);
            context.takeScreenshot("corner_aura_flames_stairs");
            aura(context, Visuals.Aura.SIGIL);
            server.runCommand("tp @p -5.5 -59 6.5 -60 40");
            context.waitTicks(20);
            context.takeScreenshot("corner_aura_sigil_slabs");
            aura(context, Visuals.Aura.NONE);

            server.runCommand("tp @p 26 -60 2.0 0 2");
            context.waitTicks(20);
            for (KillEffect effect : INSIDE) {
                play(context, effect, "low", 26, -60, 8, effect.seconds * 0.3, effect.seconds * 0.55);
            }

            tails(context, server);
            chat(context, server);
        }
    }

    private static void play(ClientGameTestContext context, KillEffect effect, String where, double x, double y, double z,
                             double... seconds) {
        long start = context.computeOnClient(mc -> {
            effects().clear();
            long now = Util.getMillis();
            effects().kill(effect, x, y, z, 0.3, 1.8, now);
            return now;
        });
        for (double at : seconds) {
            context.waitFor(mc -> Util.getMillis() - start >= at * 1000);
            context.takeScreenshot("corner_" + where + "_" + effect.name().toLowerCase(Locale.ROOT) + "_" + Math.round(at * 100));
        }
    }

    private static void aura(ClientGameTestContext context, Visuals.Aura aura) {
        context.runOnClient(mc -> {
            effects().clear();
            VistaClient.settings().visuals.aura = aura;
            mc.options.setCameraType(aura == Visuals.Aura.NONE ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
        });
    }

    private static void tails(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("tp @p 0.5 -60 -20.5 180 8");
        context.runOnClient(mc -> {
            mc.options.fov().set(45);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        });
        for (WorldTheme theme : new WorldTheme[] {WorldTheme.GOLDEN_HOUR, WorldTheme.MOONLIT}) {
            context.runOnClient(mc -> theme.wear(VistaClient.settings().visuals));
            String name = "corner_tail_" + VistaClient.settings().visuals.tail.name().toLowerCase(Locale.ROOT);
            context.getInput().holdKeyFor(options -> options.keyUp, 5);
            context.waitTicks(20);
            context.takeScreenshot(name + "_still");
            context.getInput().lookAt(215F, 8F);
            context.waitTicks(2);
            context.takeScreenshot(name + "_side");
            context.getInput().lookAt(180F, 8F);
            context.getInput().holdKey(options -> options.keyUp);
            context.waitTicks(14);
            context.takeScreenshot(name + "_walk");
            context.getInput().releaseKey(options -> options.keyUp);
        }
    }

    private static void chat(ClientGameTestContext context, TestServerContext server) {
        context.runOnClient(mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            VistaClient.settings().hudVisible = true;
        });
        context.getInput().pressKey(options -> options.keyToggleGui);
        for (String effect : new String[] {"speed", "strength", "fire_resistance", "regeneration", "absorption"}) {
            server.runCommand("effect give @p " + effect + " 200 1");
        }
        context.waitTicks(30);
        context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(true));
        context.waitTicks(20);
        context.takeScreenshot("corner_chat_none");
        context.runOnClient(mc -> {
            for (int i = 1; i <= 6; i++) {
                mc.gui.hud.getChat().addClientSystemMessage(Component.literal("Somebody says something long enough to read, line " + i));
            }
        });
        context.waitTicks(20);
        context.takeScreenshot("corner_chat_closed");
        context.setScreen(() -> new ChatScreen("", false));
        context.waitTicks(20);
        context.takeScreenshot("corner_chat_open");
        context.setScreen(() -> null);
        context.waitTicks(10);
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
