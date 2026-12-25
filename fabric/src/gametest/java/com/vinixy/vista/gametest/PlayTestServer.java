package com.vinixy.vista.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.CombatLog;
import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldEffects;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.util.Properties;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;

/** Joins a server over the network, fights another player there, dies, travels, leaves and comes back. */
public final class PlayTestServer implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings settings = VistaClient.settings();
        context.runOnClient(mc -> {
            WorldTheme.VOID_GARDEN.apply(settings);
            settings.visuals.kill = KillEffect.LIGHT_PILLAR;
        });
        try (TestDedicatedServerContext server = context.worldBuilder().createServer(new Properties())) {
            try (TestDedicatedServerConnection connection = server.connect()) {
                connection.waitForChunksRender();
                server.runCommand("time set midnight");
                server.runCommand("gamerule show_death_messages true");
                context.waitTicks(20);
                context.takeScreenshot("joined");

                server.runCommand("tp Player0 0 -60 0 0 10");
                rival(server);
                context.waitFor(mc -> mc.level.players().size() == 2);
                context.waitTicks(30);
                context.takeScreenshot("rival");
                context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
                context.waitTicks(10);
                check(context.computeOnClient(mc -> log().reach(net.minecraft.util.Util.getMillis())) > 1,
                        "a hit on a player counts");
                check(runs(context) > 0, "a hit on a player shows an effect");
                server.runCommand("effect give Player0 strength 60 100 true");
                context.waitFor(mc -> mc.player.hasEffect(MobEffects.STRENGTH), 400);
                context.waitTicks(20);
                context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
                context.waitFor(mc -> mc.level.players().stream().anyMatch(p -> p != mc.player && !p.isAlive()), 400);
                context.waitTicks(6);
                check(kills(context) == 1, "a player's death shows one kill effect: " + kills(context));
                context.takeScreenshot("rival_killed");
                server.runCommand("say this is a chat line");
                context.waitTicks(10);
                context.takeScreenshot("chat");

                server.runCommand("execute in minecraft:the_nether run tp Player0 0 80 0");
                context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER, 400);
                context.waitTicks(60);
                context.takeScreenshot("nether");
                server.runCommand("execute in minecraft:overworld run tp Player0 0 -60 0 0 10");
                context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD, 400);
                context.waitTicks(40);
                context.takeScreenshot("back");

                server.runCommand("kill Player0");
                context.waitTicks(25);
                context.takeScreenshot("died");
                context.runOnClient(mc -> {
                    mc.player.respawn();
                    mc.gui.setScreen(null);
                });
                context.waitFor(mc -> mc.player != null && mc.player.isAlive());
                context.waitTicks(30);
                context.takeScreenshot("respawned");
            }
            // The test's server has room for one player only.
            server.runOnServer(s -> java.util.List.copyOf(s.getPlayerList().getPlayers()).forEach(p -> p.connection.disconnect(
                    net.minecraft.network.chat.Component.literal("Bye"))));
            context.waitTicks(20);
            server.runOnServer(s -> java.util.List.copyOf(s.getPlayerList().getPlayers()).forEach(s.getPlayerList()::remove));
            context.takeScreenshot("left");
            try (TestDedicatedServerConnection connection = server.connect()) {
                connection.waitForChunksRender();
                context.waitTicks(20);
                check(runs(context) == 0, "nothing is left from the last visit");
                context.takeScreenshot("again");
            }
        }
    }

    /** Another player as the server sees one, only that nobody sits behind the connection. */
    private static void rival(TestDedicatedServerContext server) {
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(new byte[] {7}), "Rival");
            CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
            ServerPlayer player = new ServerPlayer(s, level, profile, ClientInformation.createDefault());
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            s.getPlayerList().placeNewPlayer(connection, player, cookie);
        });
        server.runCommand("gamemode survival Rival");
        server.runCommand("gamemode survival Player0");
        server.runCommand("tp Rival 0 -60 2.6 180 0");
        server.runCommand("effect give Player0 resistance 60 4 true");
    }

    private static long kills(ClientGameTestContext context) {
        return context.computeOnClient(mc -> {
            long n = 0;
            for (Object run : (Iterable<?>) read(effects(), WorldEffects.class, "runs")) {
                n += read(run, run.getClass(), "what") instanceof KillEffect ? 1 : 0;
            }
            return n;
        });
    }

    private static long runs(ClientGameTestContext context) {
        return context.computeOnClient(mc -> {
            long n = 0;
            for (Object ignored : (Iterable<?>) read(effects(), WorldEffects.class, "runs")) {
                n++;
            }
            return n;
        });
    }

    private static CombatLog log() {
        return (CombatLog) inside("Combat", "LOG");
    }

    private static WorldEffects effects() {
        return (WorldEffects) inside("EffectsLayer", "EFFECTS");
    }

    private static Object inside(String type, String field) {
        try {
            return read(null, Class.forName("com.vinixy.vista.fabric." + type), field);
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
    }

    private static Object read(Object owner, Class<?> type, String field) {
        try {
            Field f = type.getDeclaredField(field);
            f.setAccessible(true);
            return f.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean right, String what) {
        if (!right) {
            throw new AssertionError("Not true: " + what);
        }
    }
}
