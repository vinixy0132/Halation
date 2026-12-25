package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Tools;
import com.vinixy.vista.fabric.VistaClient;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ServerData;

/** Plays with fullbright, free look, hitboxes and what else changes the view. */
public final class ToolsViewTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set 18000");
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("execute at @p run fill ~-6 ~ ~3 ~6 ~5 ~14 stone hollow");
            server.runCommand("execute at @p run tp @p ~ ~1 ~6 0 8");
            server.runCommand("execute at @p run summon husk ~-1.6 ~ ~4 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
            server.runCommand("execute at @p run summon husk ~0 ~ ~2.6 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
            server.runCommand("execute at @p run summon tnt ~1.8 ~ ~4 {fuse:9999}");
            context.getInput().resizeWindow(1920, 1080);
            context.runOnClient(mc -> mc.options.guiScale().set(3));
            context.waitTicks(60);

            double dark = light(shot(context, "fullbright_off"));
            KeyMapping bright = key(context, "key.vista.fullbright");
            context.getInput().pressKey(bright);
            context.waitTicks(4);
            double lit = light(shot(context, "fullbright_on"));
            check(context.computeOnClient(mc -> tools().fullbright), "the key turns fullbright on");
            check(lit > dark * 3 && lit > 60, "a dark room becomes bright: " + dark + " to " + lit);
            context.runOnClient(mc -> tools().brightness = 0.35);
            context.waitTicks(4);
            double half = light(shot(context, "fullbright_35"));
            check(half > dark * 1.3 && half < lit * 0.8, "and less so with less brightness: " + half);

            context.runOnClient(mc -> {
                tools().brightness = 1;
                tools().boxes = Tools.Boxes.LIVING;
                tools().tntTimer = true;
                tools().boxWidth = 4;
            });
            server.runCommand("execute as @e[type=tnt] run data merge entity @s {fuse:70}");
            context.waitTicks(8);
            long boxed = pink(shot(context, "boxes_and_timer"));
            server.runCommand("kill @e[type=tnt]");
            // A wall in front of them must cover the boxes.
            server.runCommand("execute at @p run fill ~-5 ~-1 ~2 ~5 ~3 ~2 stone");
            context.waitTicks(20);
            long walled = pink(shot(context, "boxes_behind_wall"));
            check(boxed > 200, "the box you aim at is drawn in its colour: " + boxed);
            check(walled == 0, "boxes do not show through walls: " + walled);
            server.runCommand("execute at @p run fill ~-5 ~-1 ~2 ~5 ~3 ~2 air");
            server.runCommand("kill @e[type=!player]");
            context.runOnClient(mc -> {
                tools().boxes = Tools.Boxes.NONE;
                tools().fullbright = false;
            });

            server.runCommand("time set 3000");
            server.runCommand("execute at @p run tp @p ~ ~12 ~-20 0 8");
            server.runCommand("execute at @p run setblock ~ ~-1 ~ stone");
            context.waitTicks(40);
            freeLook(context, world);

            context.runOnClient(mc -> {
                tools().ownName = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            context.waitTicks(3);
            shot(context, "own_name");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

            server.runCommand("item replace entity @p armor.head with carved_pumpkin");
            server.runCommand("scoreboard objectives add kills dummy \"Kills\"");
            server.runCommand("scoreboard objectives setdisplay sidebar kills");
            server.runCommand("scoreboard players set @p kills 7");
            server.runCommand("bossbar add vista:test \"A boss\"");
            server.runCommand("bossbar set vista:test players @p");
            context.waitTicks(5);
            shot(context, "pumpkin_board_boss");
            context.runOnClient(mc -> {
                tools().pumpkin = 0;
                tools().scoreboard = false;
                tools().bossBars = false;
            });
            context.waitTicks(3);
            shot(context, "all_hidden");
        }
    }

    private static void freeLook(ClientGameTestContext context, TestSingleplayerContext world) {
        KeyMapping look = key(context, "key.vista.freelook");
        // The game ignores the first movement after it caught the mouse.
        context.getInput().moveCursor(1, 0);
        context.getInput().moveCursor(200, 0);
        context.waitTicks(2);
        float yaw = context.computeOnClient(mc -> mc.player.getYRot());
        float pitch = context.computeOnClient(mc -> mc.player.getXRot());
        check(yaw > 5, "the mouse turns the player: " + yaw);
        context.getInput().holdKey(look);
        context.waitTicks(2);
        check(camera(context) == CameraType.THIRD_PERSON_BACK, "free look goes behind the player");
        context.getInput().moveCursor(900, 60);
        context.waitTicks(3);
        float turned = context.computeOnClient(mc -> mc.gameRenderer.mainCamera().yRot());
        shot(context, "free_look");
        check(context.computeOnClient(mc -> mc.player.getYRot()) == yaw
                && context.computeOnClient(mc -> mc.player.getXRot()) == pitch, "the player keeps facing the same way");
        check(world.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getYRot()) == yaw,
                "the server sees no turn");
        check(Math.abs(turned - yaw) > 60, "the camera turned from " + yaw + " to " + turned);
        context.getInput().releaseKey(look);
        context.waitTicks(2);
        check(camera(context) == CameraType.FIRST_PERSON, "the old view comes back");
        check(Math.abs(context.computeOnClient(mc -> mc.gameRenderer.mainCamera().yRot()) - yaw) < 0.01, "and looks ahead");

        // Pretends to be on a server that forbids it.
        context.runOnClient(mc -> server(mc.getConnection(), "mc.hypixel.net:25565"));
        context.getInput().holdKey(look);
        context.waitTicks(2);
        check(camera(context) == CameraType.FIRST_PERSON, "free look stays off where it is forbidden");
        check(context.computeOnClient(mc -> read(mc.gui.hud, Hud.class, "overlayMessageString").toString()).contains("forbidden"),
                "and says why");
        shot(context, "free_look_forbidden");
        context.getInput().releaseKey(look);
        context.runOnClient(mc -> server(mc.getConnection(), null));
        context.waitTicks(2);
    }

    private static CameraType camera(ClientGameTestContext context) {
        return context.computeOnClient(mc -> mc.options.getCameraType());
    }

    private static void server(ClientCommonPacketListenerImpl connection, String address) {
        try {
            Field f = ClientCommonPacketListenerImpl.class.getDeclaredField("serverData");
            f.setAccessible(true);
            f.set(connection, address == null ? null : new ServerData("Test", address, ServerData.Type.OTHER));
        } catch (ReflectiveOperationException e) {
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

    private static KeyMapping key(ClientGameTestContext context, String name) {
        return context.computeOnClient(mc -> KeyMapping.get(name));
    }

    private static Tools tools() {
        return VistaClient.settings().tools;
    }

    private static BufferedImage shot(ClientGameTestContext context, String name) {
        Path file = context.takeScreenshot(name);
        try {
            return ImageIO.read(file.toFile());
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    /** Average brightness of the middle of the picture, from 0 to 255. */
    private static double light(BufferedImage image) {
        double sum = 0;
        int count = 0;
        for (int y = image.getHeight() / 4; y < image.getHeight() * 5 / 8; y += 3) {
            for (int x = image.getWidth() / 4; x < image.getWidth() * 3 / 4; x += 3) {
                int c = image.getRGB(x, y);
                sum += ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) / 3.0;
                count++;
            }
        }
        return sum / count;
    }

    /** How many points have the colour of the box that is aimed at. */
    private static long pink(BufferedImage image) {
        long count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int c = image.getRGB(x, y);
                int red = c >> 16 & 255;
                // The game darkens the edges of the view, which scales all three alike.
                boolean same = red > 180 && Math.abs((c >> 8 & 255) - red * 92 / 255) < 5 && Math.abs((c & 255) - red * 122 / 255) < 5;
                count += same ? 1 : 0;
            }
        }
        return count;
    }

    private static void check(boolean right, String what) {
        if (!right) {
            throw new AssertionError("Not true: " + what);
        }
    }
}
