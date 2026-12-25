package com.vinixy.vista.gametest;

import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Every state the bars and hearts can be in, messages, and the menus that belong to a world. */
public final class MenuSkinTestPlay implements FabricClientGameTest {
    private ClientGameTestContext context;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        use(WorldTheme.CINDER);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            this.world = world;
            world.getConnection().waitForChunksRender();
            context.runOnClient(mc -> mc.options.attackIndicator().set(AttackIndicatorStatus.HOTBAR));
            run("gamemode survival @a", "difficulty normal", "give @a iron_sword", "time set noon", "xp set @a 7 levels",
                    "item replace entity @a armor.chest with diamond_chestplate", "gamerule advance_time false",
                    "item replace entity @a armor.legs with iron_leggings", "summon horse ~ ~ ~ {Tame:1b,NoAI:1b}");
            hearts("plain", 9, player -> player.resetAttackStrengthTicker());
            hearts("poison", 13, player -> { }, "effect give @a poison 60 0 true");
            hearts("wither", 13, player -> { }, "effect clear @a", "effect give @a wither 60 0 true");
            hearts("absorption hunger", 15, player -> { }, "effect clear @a", "effect give @a absorption 60 1",
                    "effect give @a hunger 60 0");
            hearts("frozen air", 11, player -> {
                player.setTicksFrozen(200);
                player.setAirSupply(130);
            }, "effect clear @a");
            use(WorldTheme.NORTHLIGHT);
            hearts("riding", 20, player -> { }, "ride @p mount @e[type=horse,limit=1]");
            run("ride @p dismount");
            menus();
        }
        context.runOnClient(mc -> mc.options.panoramaSpeed().set(0.0));
        show("worlds", () -> new SelectWorldScreen(new TitleScreen()));
        context.setScreen(TitleScreen::new);
    }

    private void menus() {
        run("advancement grant @a only minecraft:story/mine_stone", "recipe give @a *",
                "effect give @a speed 300 1", "effect give @a strength 90 0", "give @a oak_planks 40");
        context.runOnClient(mc -> SystemToast.add(mc.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                Component.literal("Take a break"), Component.literal("You have been playing for two hours")));
        context.waitTicks(25);
        context.takeScreenshot("toasts");
        show("pause", () -> new PauseScreen(true));
        show("advancements", () -> new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements()));
        show("effects", () -> new InventoryScreen(Minecraft.getInstance().player));
        context.getInput().setCursorPos(478, 216);
        context.waitTicks(2);
        context.getInput().pressMouse(1);
        context.waitTicks(4);
        context.takeScreenshot("recipe book");
        show("chat", () -> new ChatScreen("Hello there", false));
        context.setScreen(() -> null);
    }

    private interface State {
        void set(LocalPlayer player);
    }

    private void hearts(String name, float health, State state, String... commands) {
        run(commands);
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.getFoodData().setFoodLevel(11);
            player.setHealth(health);
        });
        context.waitTicks(4);
        context.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(true);
            state.set(mc.player);
        });
        context.takeScreenshot(name);
    }

    private void run(String... commands) {
        for (String command : commands) {
            world.getServer().runCommand(command);
        }
    }

    private void use(WorldTheme theme) {
        context.runOnClient(mc -> theme.apply(VistaClient.settings()));
        context.waitTicks(20);
    }

    private void show(String name, Supplier<Screen> screen) {
        context.setScreen(screen);
        context.waitTicks(8);
        context.takeScreenshot(name);
    }
}
