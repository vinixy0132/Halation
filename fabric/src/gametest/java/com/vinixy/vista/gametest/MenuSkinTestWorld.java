package com.vinixy.vista.gametest;

import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.Optional;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** Containers and the display while playing, in themes. */
public final class MenuSkinTestWorld implements FabricClientGameTest {
    private ClientGameTestContext context;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            this.world = world;
            world.getConnection().waitForChunksRender();
            for (String command : new String[] {"gamemode survival @a", "difficulty peaceful", "give @a diamond_sword",
                "give @a golden_apple 12", "give @a oak_planks 64", "give @a cooked_beef 33", "give @a iron_pickaxe",
                "give @a ender_pearl 16", "give @a lapis_lazuli 20",
                "item replace entity @a armor.chest with iron_chestplate",
                "item replace entity @a armor.head with golden_helmet", "item replace entity @a weapon.offhand with shield",
                "xp set @a 23 levels", "xp set @a 60 points", "bossbar add vista:one \"The Frost Warden\"",
                "bossbar set vista:one max 100", "bossbar set vista:one value 64", "bossbar set vista:one color blue",
                "bossbar set vista:one style notched_10", "bossbar set vista:one players @a",
                "bossbar add vista:two \"Raid\"", "bossbar set vista:two max 100", "bossbar set vista:two value 35",
                "bossbar set vista:two color red", "bossbar set vista:two players @a"}) {
                world.getServer().runCommand(command);
            }
            context.waitTicks(5);
            for (WorldTheme theme : new WorldTheme[] {WorldTheme.NORTHLIGHT, WorldTheme.CINDER, WorldTheme.BLOSSOM}) {
                context.runOnClient(mc -> theme.apply(VistaClient.settings()));
                context.waitTicks(20);
                context.runOnClient(mc -> mc.gui.toastManager().clear());
                display(theme.name());
                containers(theme.name());
            }
        }
    }

    private void display(String theme) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.getFoodData().setFoodLevel(13);
            player.setHealth(13);
        });
        context.waitTicks(3);
        context.takeScreenshot("play " + theme);
    }

    private void containers(String theme) {
        context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
        context.getInput().setCursorPos(300, 375);
        shot("inventory", theme);
        open("Chest", (id, inventory, player) -> {
            SimpleContainer chest = new SimpleContainer(27);
            chest.setItem(3, new ItemStack(Items.DIAMOND, 12));
            chest.setItem(12, new ItemStack(Items.BREAD, 5));
            chest.setItem(22, new ItemStack(Items.IRON_SWORD));
            return ChestMenu.threeRows(id, inventory, chest);
        });
        shot("chest", theme);
        open("\uE123 Server menu", (id, inventory, player) -> ChestMenu.threeRows(id, inventory));
        shot("server menu", theme);
        open("Furnace", (id, inventory, player) -> {
            SimpleContainerData data = new SimpleContainerData(4);
            data.set(0, 120);
            data.set(1, 200);
            data.set(2, 110);
            data.set(3, 200);
            return new FurnaceMenu(id, inventory, new SimpleContainer(new ItemStack(Items.RAW_IRON, 8),
                    new ItemStack(Items.COAL, 3), new ItemStack(Items.IRON_INGOT, 4)), data);
        });
        shot("furnace", theme);
        open("Enchant", MenuSkinTestWorld::enchanting);
        shot("enchanting", theme);
        open("Repair & Name", (id, inventory, player) -> new AnvilMenu(id, inventory));
        shot("anvil", theme);
        open("Librarian", (id, inventory, player) -> new MerchantMenu(id, inventory));
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            MerchantOffers offers = new MerchantOffers();
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 5), new ItemStack(Items.BOOKSHELF, 3), 12, 5, 0.05f));
            offers.add(new MerchantOffer(new ItemCost(Items.PAPER, 24), Optional.of(new ItemCost(Items.EMERALD)),
                    new ItemStack(Items.MAP), 12, 5, 0.05f));
            for (int i = 0; i < 8; i++) {
                offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, i + 1), new ItemStack(Items.GLASS, 4), 0,
                        5, 0.05f));
            }
            player.sendMerchantOffers(player.containerMenu.containerId, offers, 2, 40, true, true);
        });
        shot("villager", theme);
        world.getServer().runCommand("gamemode creative @a");
        context.waitTicks(3);
        context.setScreen(() -> {
            var mc = Minecraft.getInstance();
            return new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false);
        });
        shot("creative", theme);
        context.setScreen(() -> null);
        world.getServer().runCommand("gamemode survival @a");
    }

    private void open(String title, MenuConstructor menu) {
        world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                .openMenu(new SimpleMenuProvider(menu, Component.literal(title))));
    }

    private void shot(String name, String theme) {
        context.waitTicks(6);
        context.takeScreenshot(name + " " + theme);
    }

    /** An enchanting table with something in it. */
    private static EnchantmentMenu enchanting(int id, Inventory inventory, Player player) {
        EnchantmentMenu menu = new EnchantmentMenu(id, inventory);
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
        menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 3));
        menu.costs[0] = 5;
        menu.costs[1] = 14;
        menu.costs[2] = 30;
        return menu;
    }
}
