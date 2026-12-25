package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.GameView;
import com.vinixy.vista.core.PvpStyle;
import com.vinixy.vista.core.Supply;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.fabric.VistaClient;
import java.lang.reflect.Method;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;

/** Fights in every style: falls with a mace, lights a cart, blows up crystals and draws a bow. */
public final class PlayTestStyles implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings settings = VistaClient.settings();
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("time set 2000");
            server.runCommand("gamemode survival @p");
            server.runCommand("effect give @p resistance infinite 4 true");

            style(context, settings, PvpStyle.MACE);
            server.runCommand("clear @p");
            server.runCommand("item replace entity @p weapon.mainhand with mace[enchantments={density:3}]");
            give(server, "wind_charge 41", "totem_of_undying 2", "ender_pearl 12", "golden_apple 9", "firework_rocket 30");
            server.runCommand("summon husk 0 -60 3 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
            server.runCommand("tp @p 0 -44 0 0 60");
            context.waitFor(mc -> combat(mc.player).fall() > 6);
            GameView.Combat falling = context.computeOnClient(mc -> combat(mc.player));
            picture(context, "mace_falling");
            check(falling.smash() > GameView.smash(6, 0) + 9, "Density counts: " + falling.smash());
            context.waitTicks(30);
            check(context.computeOnClient(mc -> combat(mc.player).fall()) < 0.1, "after landing it is gone");
            check(count(context, Supply.WIND_CHARGE) == 41 && count(context, Supply.ROCKET) == 30, "supplies are counted");
            context.getInput().lookAt(0F, 0F);
            server.runCommand("particle gust_emitter_large 0 -58 6");
            context.waitTicks(4);
            picture(context, "mace_wind");

            style(context, settings, PvpStyle.CART);
            server.runCommand("clear @p");
            server.runCommand("tp @e[type=!player] ~ -200 ~");
            server.runCommand("gamerule show_advancement_messages false");
            server.runCommand("tp @p 0 -60 0 0 14");
            context.waitTicks(60);
            server.runCommand("item replace entity @p weapon.mainhand with bow");
            give(server, "tnt_minecart 1", "tnt_minecart 1", "tnt_minecart 1", "powered_rail 20", "rail 30", "arrow 37",
                    "totem_of_undying 1", "cobweb 12");
            server.runCommand("setblock 0 -61 5 redstone_block");
            server.runCommand("setblock 0 -60 5 activator_rail");
            server.runCommand("summon tnt_minecart 0.5 -60 5.5");
            context.waitFor(mc -> cart(mc.level.entitiesForRendering()));
            context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(9);
            double half = context.computeOnClient(mc -> combat(mc.player).draw());
            picture(context, "cart_lit");
            check(half > 0.05 && half < 1, "the bow is on its way: " + half);
            context.waitTicks(16);
            check(context.computeOnClient(mc -> combat(mc.player).draw()) >= 1, "the bow is drawn");
            picture(context, "cart_drawn");
            context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            check(count(context, Supply.TNT_CART) == 3 && count(context, Supply.RAIL) == 50, "carts and all rails are counted");
            context.waitTicks(60);

            server.runCommand("fill -8 -61 1 8 -61 12 obsidian");
            server.runCommand("fill -8 -60 1 8 -57 12 air");
            server.runCommand("kill @e[type=!player]");
            crystals(context, server, settings, PvpStyle.CRYSTAL);
            crystals(context, server, settings, PvpStyle.OWN);

            style(context, settings, PvpStyle.POT);
            server.runCommand("clear @p");
            server.runCommand("item replace entity @p weapon.mainhand with netherite_sword");
            for (int i = 0; i < 5; i++) {
                give(server, "splash_potion[potion_contents={potion:\"minecraft:strong_healing\"}] 1");
            }
            give(server, "splash_potion[potion_contents={potion:\"minecraft:swiftness\"}] 1", "experience_bottle 64");
            server.runCommand("effect give @p speed 90 1");
            server.runCommand("effect give @p strength 90 1");
            context.waitTicks(10);
            check(count(context, Supply.HEALING) == 5, "only healing potions count: " + count(context, Supply.HEALING));
            picture(context, "pot");
        }
    }

    private static void crystals(ClientGameTestContext context, TestServerContext server, VistaSettings settings,
                                 PvpStyle style) {
        style(context, settings, style);
        server.runCommand("clear @p");
        server.runCommand("item replace entity @p weapon.mainhand with end_crystal 64");
        server.runCommand("item replace entity @p weapon.offhand with totem_of_undying");
        give(server, "totem_of_undying 1", "totem_of_undying 1", "obsidian 64", "respawn_anchor 16", "glowstone 32",
                "ender_pearl 16", "golden_apple 32");
        server.runCommand("tp @p 0 -60 0 0 14");
        server.runCommand("summon end_crystal 1.5 -60 5.5 {ShowBottom:0b}");
        server.runCommand("summon end_crystal -1.5 -60 6.5 {ShowBottom:0b}");
        context.waitTicks(20);
        String name = "crystal_" + style.name().toLowerCase(java.util.Locale.ROOT);
        picture(context, name);
        server.runCommand("damage @e[type=end_crystal,limit=1,sort=furthest] 1");
        context.waitTicks(3);
        picture(context, name + "_blast");
        context.waitTicks(40);
        server.runCommand("kill @e[type=!player]");
    }

    private static void style(ClientGameTestContext context, VistaSettings settings, PvpStyle style) {
        context.runOnClient(mc -> settings.style(style));
    }

    private static void give(TestServerContext server, String... items) {
        for (String item : items) {
            server.runCommand("give @p " + item);
        }
    }

    private static boolean cart(Iterable<Entity> all) {
        for (Entity e : all) {
            if (e instanceof MinecartTNT cart && cart.isPrimed()) {
                return true;
            }
        }
        return false;
    }

    private static int count(ClientGameTestContext context, Supply supply) {
        return context.computeOnClient(mc -> combat(mc.player).stock().get(supply.ordinal()));
    }

    /** What the HUD is told. */
    private static GameView.Combat combat(LocalPlayer player) {
        try {
            Method m = Class.forName("com.vinixy.vista.fabric.HudLayer").getDeclaredMethod("combat", LocalPlayer.class, long.class);
            m.setAccessible(true);
            return (GameView.Combat) m.invoke(null, player, 0L);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean right, String what) {
        if (!right) {
            throw new AssertionError("Not true: " + what);
        }
    }

    private static void picture(ClientGameTestContext context, String name) {
        context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
        context.takeScreenshot(name);
    }
}
