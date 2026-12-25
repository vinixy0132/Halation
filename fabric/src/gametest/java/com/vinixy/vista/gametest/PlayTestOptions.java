package com.vinixy.vista.gametest;

import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldEffects;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.util.Util;

/** Settings that change how everything is drawn: rainbow colours, first person and the game's improved transparency. */
public final class PlayTestOptions implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set 2000");
            context.getInput().lookAt(0F, 8F);
            context.getInput().holdKeyFor(options -> options.keyUp, 6);

            for (Visuals.Suit suit : Visuals.Suit.values()) {
                visuals(context, v -> v.suit = suit);
                context.waitTicks(16);
                context.takeScreenshot("arm_" + suit);
            }

            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            visuals(context, v -> {
                WorldTheme.CINDER.wear(v);
                v.trail = Visuals.Trail.STARS;
                v.rainbow = true;
            });
            context.waitTicks(20);
            int first = middle(context.takeScreenshot("rainbow_1"));
            context.waitTicks(30);
            int second = middle(context.takeScreenshot("rainbow_2"));
            check(first != second, "the rainbow moves on");
            visuals(context, v -> v.rainbow = false);

            context.runOnClient(mc -> mc.options.improvedTransparency().set(true));
            context.waitTicks(10);
            for (WorldTheme theme : new WorldTheme[] {WorldTheme.VOID_GARDEN, WorldTheme.MOONLIT}) {
                visuals(context, theme::wear);
                context.waitTicks(16);
                context.takeScreenshot("improved_" + theme);
            }
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            for (KillEffect kill : new KillEffect[] {KillEffect.FROST, KillEffect.LIGHT_PILLAR, KillEffect.SLIME}) {
                context.runOnClient(mc -> effects().kill(kill, mc.player.getX(), mc.player.getY(), mc.player.getZ() + 5, 0.3,
                        1.95, Util.getMillis()));
                context.waitTicks(14);
                context.takeScreenshot("improved_" + kill);
                context.runOnClient(mc -> effects().clear());
            }
        }
    }

    private static void visuals(ClientGameTestContext context, Consumer<Visuals> change) {
        context.runOnClient(mc -> change.accept(VistaClient.settings().visuals));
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

    /** The average colour on the player's back. */
    private static int middle(Path picture) {
        try {
            var image = ImageIO.read(picture.toFile());
            long red = 0;
            long blue = 0;
            for (int i = 0; i < 1600; i++) {
                int rgb = image.getRGB(image.getWidth() / 2 - 20 + i % 40, image.getHeight() / 2 - 20 + i / 40);
                red += rgb >> 16 & 255;
                blue += rgb & 255;
            }
            return (int) (red / 1600 << 8 | blue / 1600);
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
