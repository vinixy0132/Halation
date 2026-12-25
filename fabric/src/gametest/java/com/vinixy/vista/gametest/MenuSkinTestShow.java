package com.vinixy.vista.gametest;

import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** Large pictures of the most seen screens, to judge the look as a player sees it. */
public final class MenuSkinTestShow implements FabricClientGameTest {
    private static final WorldTheme[] THEMES = {WorldTheme.VANILLA, WorldTheme.NORTHLIGHT, WorldTheme.CINDER,
        WorldTheme.BLOSSOM, WorldTheme.VOID_GARDEN};

    private ClientGameTestContext context;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(mc -> {
            mc.options.guiScale().set(3);
            mc.options.renderDistance().set(6);
            VistaClient.settings().hudVisible = false;
        });
        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
                .adjustSettings(s -> s.setSeed("halation")).create()) {
            for (String command : new String[] {"time set 9500", "gamerule advance_time false", "difficulty peaceful",
                "gamemode survival @a", "effect give @a saturation 1 0 true", "give @a diamond_sword", "give @a bow",
                "give @a golden_apple 12", "give @a oak_planks 64", "give @a cooked_beef 33", "give @a iron_pickaxe",
                "give @a ender_pearl 16", "item replace entity @a armor.chest with iron_chestplate",
                "item replace entity @a armor.legs with diamond_leggings", "xp set @a 23 levels", "xp set @a 60 points",
                "execute at @a run fill ~-1 ~28 ~-1 ~1 ~28 ~1 grass_block", "execute as @a at @s run tp @s ~ ~29 ~ 70 14"}) {
                world.getServer().runCommand(command);
            }
            context.waitTicks(40);
            for (WorldTheme theme : THEMES) {
                use(theme);
                world.getServer().runOnServer(server -> {
                    var player = server.getPlayerList().getPlayers().getFirst();
                    player.getFoodData().setFoodLevel(15);
                    player.setHealth(13);
                });
                context.runOnClient(mc -> {
                    mc.gui.hud.getChat().clearMessages(true);
                    mc.gui.toastManager().clear();
                });
                show("play " + theme, () -> null, 3);
                context.getInput().setCursorPos(1000, 760);
                show("inventory " + theme, () -> new InventoryScreen(Minecraft.getInstance().player), 3);
                context.getInput().setCursorPos(960, 390);
                show("pause " + theme, () -> new PauseScreen(true), 3);
                context.setScreen(() -> null);
            }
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
