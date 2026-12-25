package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/** Large pictures of the title screen in themes and with other names of the client. */
public final class MenuSkinTestTitle implements FabricClientGameTest {
    private static final WorldTheme[] THEMES = {WorldTheme.VANILLA, WorldTheme.NORTHLIGHT, WorldTheme.CINDER,
        WorldTheme.BLOSSOM, WorldTheme.VOID_GARDEN};

    private ClientGameTestContext context;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(mc -> mc.options.guiScale().set(3));
        for (WorldTheme theme : THEMES) {
            use(theme);
            show("title " + theme, TitleScreen::new, 30);
        }
        for (Brand brand : new Brand[] {Brand.MOONMOTH, Brand.EMBERFOX}) {
            context.runOnClient(mc -> brand.apply(VistaClient.settings()));
            show("title brand " + brand, TitleScreen::new, 4);
        }
    }

    private void use(WorldTheme theme) {
        context.runOnClient(mc -> theme.apply(VistaClient.settings()));
        context.waitTicks(12);
    }

    private void show(String name, Supplier<Screen> screen, int ticks) {
        context.setScreen(screen);
        context.waitTicks(ticks);
        context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1920, 1080).disableCounterPrefix());
    }
}
