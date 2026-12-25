package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.MenuSkin;
import com.vinixy.vista.fabric.VistaClient;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;

/** The menus without a world, in the game's own look and in themes. */
public final class MenuSkinTest implements FabricClientGameTest {
    private ClientGameTestContext context;
    private Screen title;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        title = context.computeOnClient(mc -> mc.gui.screen());
        // A panorama that stands still makes pictures comparable.
        context.runOnClient(mc -> {
            mc.options.panoramaSpeed().set(0.0);
            VistaClient.settings().visuals.themeOutfit = false;
        });
        use(WorldTheme.VANILLA);
        context.takeScreenshot("title VANILLA");
        Path before = options("before");

        for (WorldTheme theme : new WorldTheme[] {WorldTheme.NORTHLIGHT, WorldTheme.CINDER, WorldTheme.BLOSSOM}) {
            use(theme);
            context.waitTicks(40);
            context.takeScreenshot("title " + theme);
            if (same(before, options(theme.name()))) {
                throw new AssertionError("The options look like the game's own in " + theme);
            }
        }
        show("language", () -> new LanguageSelectScreen(title, Minecraft.getInstance().options,
                Minecraft.getInstance().getLanguageManager()));
        context.runOnClient(mc -> CreateWorldScreen.openFresh(mc, () -> mc.gui.setScreen(title)));
        context.waitForScreen(CreateWorldScreen.class);
        context.waitTicks(10);
        context.getInput().setCursorPos(420, 140);
        context.getInput().pressMouse(1);
        context.getInput().typeChars(" of Quiet Snow");
        context.waitTicks(3);
        context.takeScreenshot("text field");

        // The landscape follows the mouse smoothly, so it may still be a hair away from where it was.
        Path themed = options("themed");
        var reload = context.computeOnClient(mc -> mc.reloadResourcePacks());
        context.waitFor(mc -> reload.isDone() && mc.gui.overlay() == null);
        context.waitTicks(20);
        if (difference(themed, options("reloaded")) > 1) {
            throw new AssertionError("Loading the resource packs again changed the look");
        }
        context.runOnClient(mc -> VistaClient.settings().visuals.themeMenus = false);
        context.waitTicks(5);
        if (!same(before, options("off"))) {
            throw new AssertionError("The menus are still changed although that is turned off");
        }
        context.runOnClient(mc -> VistaClient.settings().visuals.themeMenus = true);
        use(WorldTheme.VANILLA);
        if (!same(before, options("after"))) {
            throw new AssertionError("The game's own look did not come back unchanged");
        }
        context.runOnClient(mc -> Brand.MOONMOTH.apply(VistaClient.settings()));
        show("title MOONMOTH", () -> title);
    }

    private void use(WorldTheme theme) {
        context.runOnClient(mc -> theme.apply(VistaClient.settings()));
        context.waitTicks(20);
        if (context.computeOnClient(mc -> MenuSkin.on()) == (theme == WorldTheme.VANILLA)) {
            throw new AssertionError("The menus do not follow the theme " + theme);
        }
    }

    private Path options(String name) {
        Path picture = show("options " + name, () -> new OptionsScreen(title, Minecraft.getInstance().options));
        context.setScreen(() -> title);
        return picture;
    }

    private Path show(String name, Supplier<Screen> screen) {
        context.getInput().setCursorPos(550, 190);
        context.setScreen(screen);
        context.waitTicks(8);
        return context.takeScreenshot(name);
    }

    private static boolean same(Path one, Path other) {
        return difference(one, other) == 0;
    }

    /** How far apart the greens of two pictures are on average, from 0 to 255. */
    private static double difference(Path one, Path other) {
        try {
            BufferedImage a = ImageIO.read(one.toFile());
            BufferedImage b = ImageIO.read(other.toFile());
            double sum = 0;
            for (int y = 0; y < a.getHeight(); y++) {
                for (int x = 0; x < a.getWidth(); x++) {
                    int p = a.getRGB(x, y);
                    int q = b.getRGB(x, y);
                    sum += p == q ? 0 : Math.max(0.01, Math.abs((p >> 8 & 255) - (q >> 8 & 255)));
                }
            }
            return sum / (a.getWidth() * a.getHeight());
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }
}
