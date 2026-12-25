package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.GameView;
import com.vinixy.vista.core.Tools;
import com.vinixy.vista.fabric.VistaClient;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Method;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;

/** Plays with particle numbers, movement locks, cooldowns and the hand. */
public final class ToolsPlayTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("time set 3000");
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("kill @e[type=!player]");
            context.getInput().lookAt(0F, 5F);

            context.getInput().resizeWindow(1920, 1080);
            context.runOnClient(mc -> mc.options.guiScale().set(3));
            context.waitTicks(3);
            particles(context);
            movement(context);

            server.runCommand("item replace entity @p weapon.mainhand with diamond_sword");
            server.runCommand("item replace entity @p weapon.offhand with shield");
            context.waitTicks(20);
            context.runOnClient(mc -> tools().swordBlock = true);
            shot(context, "sword_shield_hidden");
            context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            check(world.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().isBlocking()),
                    "the shield still blocks");
            shot(context, "sword_block");
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(2);
            shot(context, "sword_block_swing");
            context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.runOnClient(mc -> tools().swordBlock = false);
            context.waitTicks(10);

            // One slow swing is still on its way after the game's own has ended.
            context.runOnClient(mc -> tools().swingSpeed = 0.5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(9);
            check(context.computeOnClient(mc -> !mc.player.isSwinging()), "the game's swing is over");
            shot(context, "slow_swing");
            context.runOnClient(mc -> tools().swingSpeed = 1);

            server.runCommand("item replace entity @p weapon.mainhand with golden_apple 8");
            server.runCommand("item replace entity @p weapon.offhand with air");
            context.waitTicks(20);
            context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(12);
            BufferedImage still = shot(context, "eat");
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(2);
            check(changed(still, shot(context, "eat_swing")) > 0.05, "the hand swings while eating");
            check(context.computeOnClient(mc -> mc.player.isUsingItem() && !mc.player.isSwinging()),
                    "only the picture swings while eating");
            context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);

            server.runCommand("item replace entity @p weapon.mainhand with ender_pearl 4");
            context.waitTicks(10);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(3);
            GameView.Body body = context.computeOnClient(ToolsPlayTest::body);
            check(body.cooldowns().size() == 1 && body.cooldowns().getFirst().name().equals("Ender Pearl"),
                    "a thrown pearl has to recover: " + body);
            double seconds = body.cooldowns().getFirst().seconds();
            check(seconds > 0.5 && seconds <= 1, "for up to a second: " + seconds);
            check(body.saturation() > 0 && body.memoryPercent() > 0 && body.server().isEmpty(), "other facts: " + body);
            context.waitTicks(30);
            check(context.computeOnClient(ToolsPlayTest::body).cooldowns().isEmpty(), "and then it is ready");
        }
    }

    private static void particles(ClientGameTestContext context) {
        for (int percent : new int[] {0, 100, 300}) {
            context.runOnClient(mc -> {
                mc.particleEngine.clearParticles();
                tools().particles(Tools.Kind.CRITS, percent);
                for (int i = 0; i < 100; i++) {
                    mc.particleEngine.createParticle(ParticleTypes.CRIT, mc.player.getX(), mc.player.getY() + 2,
                            mc.player.getZ() + 3, 0.2, 0.2, 0);
                }
            });
            context.waitTicks(2);
            int made = shown(context);
            check(Math.abs(made - percent) <= 3, percent + " percent of 100 crits are " + made);
        }
        shot(context, "crits_300");
        int usual = pieces(context, 100);
        int half = pieces(context, 50);
        check(usual == 64, "a broken block has " + usual + " pieces");
        check(half > 12 && half < 52, "half as many are " + half);
        check(pieces(context, 200) == 128, "twice as many");
        check(pieces(context, 0) == 0, "none at all");
        context.runOnClient(mc -> tools().particles(Tools.Kind.BLOCKS, 100));
    }

    private static int pieces(ClientGameTestContext context, int percent) {
        context.runOnClient(mc -> {
            mc.particleEngine.clearParticles();
            tools().particles(Tools.Kind.BLOCKS, percent);
            mc.level.addDestroyBlockEffect(BlockPos.containing(mc.player.position()).offset(0, 1, 4),
                    Blocks.STONE.defaultBlockState());
        });
        context.waitTicks(2);
        return shown(context);
    }

    private static int shown(ClientGameTestContext context) {
        return context.computeOnClient(mc -> Integer.parseInt(mc.particleEngine.countParticles().replaceAll(".*\\D", "")));
    }

    private static void movement(ClientGameTestContext context) {
        context.runOnClient(mc -> tools().sprint = Tools.Sprint.ALWAYS);
        context.getInput().holdKey(options -> options.keyUp);
        context.waitTicks(10);
        check(context.computeOnClient(mc -> mc.player.isSprinting()), "always sprints");
        double speed = context.computeOnClient(ToolsPlayTest::body).speed();
        check(speed > 4.5 && speed < 7, "at running speed: " + speed);
        context.getInput().releaseKey(options -> options.keyUp);

        context.runOnClient(mc -> tools().sprint = Tools.Sprint.TOGGLE);
        context.waitTicks(5);
        check(movementText(context).isEmpty(), "the lock starts open");
        context.getInput().holdKeyFor(options -> options.keySprint, 2);
        context.waitTicks(2);
        check(movementText(context).equals("Sprint on"), "one press locks it");
        context.getInput().holdKeyFor(options -> options.keyUp, 6);
        context.getInput().holdKeyFor(options -> options.keySprint, 2);
        context.waitTicks(2);
        check(movementText(context).isEmpty(), "the next one opens it");

        context.runOnClient(mc -> tools().sneakToggle = true);
        context.getInput().holdKeyFor(options -> options.keyShift, 2);
        context.waitTicks(3);
        check(context.computeOnClient(mc -> mc.player.isShiftKeyDown()), "sneaks on after the key is up");
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitTicks(3);
        check(!context.computeOnClient(mc -> mc.player.isShiftKeyDown()), "but not while a screen is open");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(3);
        check(context.computeOnClient(mc -> mc.player.isShiftKeyDown()), "and again after it");
        context.getInput().holdKeyFor(options -> options.keyShift, 2);
        context.waitTicks(3);
        check(!context.computeOnClient(mc -> mc.player.isShiftKeyDown()), "stands up again");
        context.runOnClient(mc -> {
            tools().sneakToggle = false;
            tools().sprint = Tools.Sprint.HOLD;
        });
    }

    private static String movementText(ClientGameTestContext context) {
        return context.computeOnClient(ToolsPlayTest::body).movement();
    }

    /** What the HUD is told. The class is not visible to other mods. */
    private static GameView.Body body(Minecraft minecraft) {
        try {
            Method now = Class.forName("com.vinixy.vista.fabric.BodyFacts").getDeclaredMethod("now", Minecraft.class);
            now.setAccessible(true);
            return (GameView.Body) now.invoke(null, minecraft);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Tools tools() {
        return VistaClient.settings().tools;
    }

    private static BufferedImage shot(ClientGameTestContext context, String name) {
        try {
            return ImageIO.read(context.takeScreenshot(name).toFile());
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    /** How much of the lower right quarter, where the hand is, differs. */
    private static double changed(BufferedImage a, BufferedImage b) {
        int w = a.getWidth();
        int h = a.getHeight();
        double count = 0;
        for (int y = h / 2; y < h; y++) {
            for (int x = w / 2; x < w; x++) {
                count += a.getRGB(x, y) == b.getRGB(x, y) ? 0 : 1;
            }
        }
        return count / (w * h / 4.0);
    }

    private static void check(boolean right, String what) {
        if (!right) {
            throw new AssertionError("Not true: " + what);
        }
    }
}
