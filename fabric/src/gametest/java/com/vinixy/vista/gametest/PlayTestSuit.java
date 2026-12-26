package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** A suit is seen instead of armour, but only on the player who wears it, and only while it is there. */
public final class PlayTestSuit implements FabricClientGameTest {
    /** Everything that is wrong, told at the end so that all pictures are taken first. */
    private final List<String> wrong = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("time set 2000");
            server.runCommand("kill @e[type=!player]");
            context.runOnClient(mc -> {
                mc.options.fov().set(40);
                mc.player.getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(5);
                WorldTheme.VANILLA.wear(VistaClient.settings().visuals);
            });
            context.getInput().lookAt(30, 8);
            context.getInput().holdKeyFor(options -> options.keyUp, 6);
            context.getInput().pressKey(options -> options.keyToggleGui);
            server.runCommand("execute at @p run summon mannequin ~2 ~ ~2 {equipment:{head:{id:\"diamond_helmet\"},"
                    + "chest:{id:\"diamond_chestplate\"},legs:{id:\"diamond_leggings\"},feet:{id:\"diamond_boots\"}}}");
            armour(server);

            wear(context, Visuals.Suit.NONE);
            both(context, "suit_none");
            expect(context, "no suit", "HCLF");
            for (Visuals.Suit suit : Visuals.Suit.values()) {
                if (suit != Visuals.Suit.NONE) {
                    wear(context, suit);
                    both(context, "suit_" + suit.name().toLowerCase(Locale.ROOT));
                    expect(context, suit.name(), "");
                }
            }
            String other = context.computeOnClient(mc -> {
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e instanceof Avatar && e != mc.player) {
                        return seen(mc, e);
                    }
                }
                return "missing";
            });
            check(other.equals("HCLF"), "the other figure shows " + other);
            check(context.computeOnClient(mc -> mc.player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0 : 1) == 1,
                    "the armour itself is gone");

            context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
            context.waitTicks(3);
            shot(context, "suit_inventory");
            context.setScreen(() -> null);

            server.runCommand("item replace entity @p armor.chest with elytra");
            server.runCommand("item replace entity @p armor.head with carved_pumpkin");
            context.waitTicks(6);
            both(context, "suit_elytra");
            expect(context, "elytra", "C");
            check(context.computeOnClient(mc -> !state(mc, mc.player).headItem.isEmpty()), "the pumpkin is gone");

            armour(server);
            server.runCommand("effect give @p invisibility 60 0 true");
            context.waitTicks(6);
            both(context, "suit_invisible");
            expect(context, "invisible", "HCLF");
            server.runCommand("effect clear @p");
            context.waitTicks(6);

            // Every new colour is a new picture. The suit has to stay on until it is painted.
            context.runOnClient(mc -> {
                VistaClient.settings().visuals.ownColors = false;
                VistaClient.settings().visuals.rainbow = true;
            });
            context.waitTicks(20);
            int bare = 0;
            for (int i = 0; i < 60; i++) {
                context.waitTick();
                bare += context.computeOnClient(mc -> seen(mc, mc.player)).isEmpty() ? 0 : 1;
            }
            check(bare == 0, "the suit was gone in " + bare + " of 60 ticks of the rainbow");
            context.runOnClient(mc -> {
                VistaClient.settings().visuals.ownColors = true;
                VistaClient.settings().visuals.rainbow = false;
            });
        }
        if (!wrong.isEmpty()) {
            throw new AssertionError(String.join("; ", wrong));
        }
    }

    private void check(boolean right, String message) {
        if (!right) {
            wrong.add(message);
        }
    }

    private void expect(ClientGameTestContext context, String when, String armour) {
        String seen = context.computeOnClient(mc -> seen(mc, mc.player));
        check(seen.equals(armour), when + ": armour on show is \"" + seen + "\" instead of \"" + armour + "\"");
    }

    private static AvatarRenderState state(Minecraft mc, Entity entity) {
        return (AvatarRenderState) mc.getEntityRenderDispatcher().extractEntity(entity, 1);
    }

    /** One letter for each piece the game is about to draw: helmet, chest, leggings and feet. */
    private static String seen(Minecraft mc, Entity entity) {
        AvatarRenderState s = state(mc, entity);
        return (s.headEquipment.isEmpty() ? "" : "H") + (s.chestEquipment.isEmpty() ? "" : "C")
                + (s.legsEquipment.isEmpty() ? "" : "L") + (s.feetEquipment.isEmpty() ? "" : "F");
    }

    private static void wear(ClientGameTestContext context, Visuals.Suit suit) {
        context.runOnClient(mc -> VistaClient.settings().visuals.suit = suit);
        // The first picture of a suit is large.
        context.waitTicks(50);
    }

    private static void armour(TestServerContext server) {
        for (String slot : new String[] {"head:helmet", "chest:chestplate", "legs:leggings", "feet:boots"}) {
            String[] s = slot.split(":");
            server.runCommand("item replace entity @p armor." + s[0] + " with diamond_" + s[1]
                    + "[enchantment_glint_override=true]");
        }
    }

    private static void both(ClientGameTestContext context, String name) {
        for (CameraType side : new CameraType[] {CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT}) {
            context.runOnClient(mc -> mc.options.setCameraType(side));
            context.waitTicks(4);
            shot(context, name + (side == CameraType.THIRD_PERSON_BACK ? "_back" : "_front"));
        }
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1200, 900));
    }
}
