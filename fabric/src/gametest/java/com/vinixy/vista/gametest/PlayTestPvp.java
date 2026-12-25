package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.HitEffect;
import com.vinixy.vista.core.Pvp;
import com.vinixy.vista.fabric.VistaClient;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

/** Compares the game's own look in a fight with the clearer one. */
public final class PlayTestPvp implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("time set 2000");
            server.runCommand("gamerule mob_drops false");
            server.runCommand("gamerule natural_health_regeneration false");
            context.getInput().lookAt(0F, 5F);
            context.waitTicks(4);

            plain(context);
            server.runCommand("effect give @p fire_resistance infinite 0 true");
            player(server, p -> p.setRemainingFireTicks(400));
            context.waitTicks(6);
            context.takeScreenshot("fire_normal");
            pvp(context, p -> p.lowFire = 0.3);
            context.takeScreenshot("fire_low");
            context.getInput().pressKey(options -> options.keyToggleGui);
            int low = flames(context, "fire_low_only");
            pvp(context, p -> p.lowFire = 0);
            int high = flames(context, "fire_normal_only");
            context.getInput().pressKey(options -> options.keyToggleGui);
            check(low > high + 30, "low fire starts further down: " + low + " instead of " + high);
            player(server, p -> p.setRemainingFireTicks(0));

            plain(context);
            int large = pop(context, server, "pop_normal");
            pvp(context, p -> {
                p.popSize = 0.4;
                p.popParticles = 40;
                p.popTinted = true;
                p.popRing = true;
            });
            int small = pop(context, server, "pop_small");
            check(small < large * 0.5, "a small totem covers less: " + small + " instead of " + large);

            plain(context);
            server.runCommand("item replace entity @p weapon.offhand with shield");
            server.runCommand("item replace entity @p weapon.mainhand with diamond_sword");
            context.waitTicks(12);
            context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            context.takeScreenshot("shield_normal");
            pvp(context, p -> p.lowShield = 0.3);
            context.waitTick();
            context.takeScreenshot("shield_low");
            context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            server.runCommand("item replace entity @p weapon.offhand with totem_of_undying");
            context.waitTicks(12);
            pvp(context, p -> p.heldTotem = 1);
            context.takeScreenshot("held_totem_normal");
            pvp(context, p -> p.heldTotem = 0.5);
            context.takeScreenshot("held_totem_small");
            server.runCommand("clear @p");

            for (boolean tinted : new boolean[] {false, true}) {
                pvp(context, p -> {
                    p.hitTint = tinted;
                    p.hitColor = 0xFF8A4DFF;
                });
                server.runCommand("execute at @p run summon husk ~ ~ ~2.4 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
                context.waitTicks(12);
                context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
                context.waitTicks(3);
                context.takeScreenshot(tinted ? "hurt_tinted" : "hurt_normal");
                server.runCommand("tp @e[type=husk] ~ ~ ~900");
                context.waitTicks(4);
            }

            server.runCommand("execute at @p run summon end_crystal ~-1.5 ~ ~5 {ShowBottom:0b}");
            context.waitTicks(4);
            context.takeScreenshot("crystal_normal");
            pvp(context, p -> p.crystalSize = 0.5);
            context.waitTick();
            context.takeScreenshot("crystal_small");
            server.runCommand("kill @e[type=end_crystal]");

            for (int percent : new int[] {100, 20}) {
                pvp(context, p -> p.explosionPercent = percent);
                server.runCommand("execute at @p run summon tnt ~ ~1 ~14 {fuse:1}");
                context.waitTicks(6);
                context.takeScreenshot("explosion_" + percent);
                context.waitTicks(40);
            }

            pvp(context, p -> p.lowHealth = true);
            context.waitTicks(10);
            context.takeScreenshot("health_full");
            player(server, p -> p.setHealth(3));
            context.waitTicks(20);
            context.takeScreenshot("health_low");
        }
    }

    /** As the game looks without any of this. */
    private static void plain(ClientGameTestContext context) {
        pvp(context, p -> {
            p.lowFire = 0;
            p.popSize = 1;
            p.popParticles = 100;
            p.popTinted = false;
            p.popRing = false;
            p.lowShield = 0;
            p.heldTotem = 1;
            p.hurtShake = 1;
            p.hitTint = false;
            p.crystalSize = 1;
            p.explosionPercent = 100;
            p.lowHealth = false;
        });
        context.runOnClient(mc -> VistaClient.settings().visuals.hit = HitEffect.NONE);
    }

    private static void pvp(ClientGameTestContext context, Consumer<Pvp> change) {
        context.runOnClient(mc -> change.accept(VistaClient.settings().pvp));
    }

    private static void player(TestServerContext server, Consumer<ServerPlayer> what) {
        server.runOnServer(s -> what.accept(s.getPlayerList().getPlayers().getFirst()));
    }

    /** Uses up a totem and says how many brown and golden pixels it puts around the middle of the screen. */
    private static int pop(ClientGameTestContext context, TestServerContext server, String name) {
        server.runCommand("item replace entity @p weapon.offhand with totem_of_undying");
        context.waitTicks(3);
        player(server, p -> p.hurtServer(p.level(), p.damageSources().generic(), 100));
        context.waitTicks(14);
        int covered = count(context.takeScreenshot(name), 0.3, 0.7, PlayTestPvp::totem);
        player(server, p -> p.setHealth(20));
        context.waitTicks(40);
        return covered;
    }

    private static boolean totem(int rgb) {
        int r = rgb >> 16 & 255;
        int g = rgb >> 8 & 255;
        int b = rgb & 255;
        return r > g + 8 && g > b + 15;
    }

    /** The highest row that the moving flames reach in a few pictures. */
    private static int flames(ClientGameTestContext context, String name) {
        int top = Integer.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            context.waitTicks(3);
            top = Math.min(top, flames(context.takeScreenshot(name)));
        }
        return top;
    }

    private static int flames(Path picture) {
        BufferedImage image = read(picture);
        for (int y = 0; y < image.getHeight(); y++) {
            int found = 0;
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                found += (rgb >> 16 & 255) > 190 && (rgb & 255) < 120 ? 1 : 0;
            }
            if (found > 12) {
                return y;
            }
        }
        return image.getHeight();
    }

    private static int count(Path picture, double from, double to, IntPredicate wanted) {
        BufferedImage image = read(picture);
        int found = 0;
        for (int y = (int) (image.getHeight() * 0.1); y < image.getHeight() * 0.75; y++) {
            for (int x = (int) (image.getWidth() * from); x < image.getWidth() * to; x++) {
                found += wanted.test(image.getRGB(x, y)) ? 1 : 0;
            }
        }
        return found;
    }

    private static BufferedImage read(Path picture) {
        try {
            return ImageIO.read(picture.toFile());
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean right, String what) {
        if (!right) {
            throw new AssertionError("Not true: " + what);
        }
    }
}
