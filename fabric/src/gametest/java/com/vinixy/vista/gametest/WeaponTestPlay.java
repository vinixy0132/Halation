package com.vinixy.vista.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.Finish;
import com.vinixy.vista.core.Inspect;
import com.vinixy.vista.core.InspectPose;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.Weapons;
import com.vinixy.vista.fabric.VistaClient;
import com.vinixy.vista.fabric.WeaponLook;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Finishes and inspecting must never touch the game itself: attacks land at once, items stay as they are. */
public final class WeaponTestPlay implements FabricClientGameTest {
    private static final int V = InputConstants.KEY_V;

    private static void check(boolean fine, String what) {
        if (!fine) {
            throw new AssertionError(what);
        }
    }

    private static boolean inspecting(ClientGameTestContext context) {
        return context.computeOnClient(mc -> WeaponLook.inspecting());
    }

    /** What the game would draw for an item. Two items that look the same have the same one. */
    private static Object look(Minecraft mc, ItemStack item, ItemDisplayContext where, LivingEntity holder) {
        TrackingItemStackRenderState state = new TrackingItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(state, item, where, mc.level, holder, 0);
        return state.getModelIdentity();
    }

    private static ItemStack held(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst().getMainHandItem().copy();
    }

    private static double cost(Minecraft mc, boolean on) {
        Weapons w = VistaClient.settings().weapons;
        w.enabled = on;
        ItemStack item = mc.player.getMainHandItem();
        long start = 0;
        for (int i = 0; i < 60_000; i++) {
            if (i == 30_000) {
                start = System.nanoTime();
            }
            look(mc, item, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, mc.player);
        }
        w.enabled = true;
        return (System.nanoTime() - start) / 30_000 / 1000.0;
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        Weapons w = VistaClient.settings().weapons;
        context.runOnClient(mc -> mc.getWindow().setWindowed(1920, 1080));
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("gamerule minecraft:advance_time false");
            world.getServer().runCommand("item replace entity @p hotbar.0 with "
                    + "diamond_sword[damage=5,custom_name='\"Mine\"']");
            world.getServer().runCommand("item replace entity @p hotbar.1 with mace");
            // WeaponTestKnife does the same with knives.
            w.knife = Knife.NONE;
            w.finish(Weapons.Kind.SWORD, Finish.STAR_ATLAS);
            w.finish(Weapons.Kind.MACE, Finish.MAGMA_VEIN);
            w.counter = true;
            context.getInput().lookAt(0, 0);
            context.waitTicks(20);
            ItemStack before = world.getServer().computeOnServer(WeaponTestPlay::held);
            ItemStack beforeHere = context.computeOnClient(mc -> mc.player.getMainHandItem().copy());

            untouched(context);

            // The key starts it, and it ends by itself at rest.
            check(!inspecting(context), "inspecting without the key");
            context.getInput().pressKey(V);
            context.waitTicks(3);
            check(inspecting(context), "the key does not start it");
            context.waitTicks(130);
            check(!inspecting(context), "it does not end by itself");
            check(context.computeOnClient(mc -> WeaponLook.pose()).equals(InspectPose.REST), "it does not end at rest");

            // Holding keeps it raised; another slot ends it.
            context.getInput().holdKey(V);
            context.waitTicks(150);
            check(inspecting(context), "holding the key does not keep it raised");
            context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
            context.waitTicks(4);
            check(!inspecting(context), "another slot does not cancel");
            context.getInput().releaseKey(V);
            context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
            context.waitTicks(20);

            attack(context, world, w);

            // Being hit ends it.
            context.getInput().holdKey(V);
            context.waitTicks(20);
            check(inspecting(context), "does not start again");
            world.getServer().runCommand("damage @p 1");
            context.waitTicks(5);
            check(!inspecting(context), "being hit does not cancel");
            context.getInput().releaseKey(V);
            context.waitTicks(20);

            // Nothing about the item changed, here or on the server, apart from the use of it.
            before.remove(DataComponents.DAMAGE);
            beforeHere.remove(DataComponents.DAMAGE);
            ItemStack after = world.getServer().computeOnServer(WeaponTestPlay::held);
            ItemStack afterHere = context.computeOnClient(mc -> mc.player.getMainHandItem().copy());
            after.remove(DataComponents.DAMAGE);
            afterHere.remove(DataComponents.DAMAGE);
            check(ItemStack.matches(before, after) && ItemStack.matches(beforeHere, afterHere), "the item was changed");

            double off = context.computeOnClient(mc -> cost(mc, false));
            double on = context.computeOnClient(mc -> cost(mc, true));
            System.out.printf(Locale.ROOT, "WEAPON COST per item: %.2f us plain, %.2f us with finish%n", off, on);
            check(on - off < 40, "a finish costs " + (on - off) + " microseconds each time");

            // Together with a sword held up to block.
            VistaClient.settings().tools.swordBlock = true;
            world.getServer().runCommand("item replace entity @p weapon.offhand with shield");
            context.getInput().holdKey(V);
            context.waitTicks(20);
            context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            check(!inspecting(context), "blocking does not cancel");
            context.takeScreenshot("weapon-block");
            context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.getInput().releaseKey(V);
            world.getServer().runCommand("item replace entity @p weapon.offhand with air");
            others(context, world);
            // Tiles for the menu.
            for (Weapons.Kind kind : Weapons.Kind.values()) {
                context.waitFor(mc -> WeaponLook.tile(kind, Finish.MAGMA_VEIN) != null);
            }
        }
    }

    private static void untouched(ClientGameTestContext context) {
        context.runOnClient(mc -> {
            Weapons w = VistaClient.settings().weapons;
            ItemStack own = mc.player.getMainHandItem();
            ItemStack twin = own.copy();
            RemotePlayer other = new RemotePlayer(mc.level, new GameProfile(UUID.randomUUID(), "Other"));
            Object finished = look(mc, own, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, mc.player);
            Object theirs = look(mc, twin, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, other);
            Object ownIcon = look(mc, own, ItemDisplayContext.GUI, mc.player);
            Object shopIcon = look(mc, twin, ItemDisplayContext.GUI, mc.player);
            Object ground = look(mc, own, ItemDisplayContext.GROUND, null);
            w.enabled = false;
            Object plain = look(mc, own, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, mc.player);
            Object plainIcon = look(mc, own, ItemDisplayContext.GUI, mc.player);
            Object plainGround = look(mc, own, ItemDisplayContext.GROUND, null);
            w.enabled = true;
            check(!finished.equals(plain), "the finish does not show on the own item");
            check(theirs.equals(plain), "another player's item was changed");
            check(!ownIcon.equals(plainIcon), "the own icon has no finish");
            check(shopIcon.equals(plainIcon), "an icon that is not yours was changed");
            check(ground.equals(plainGround), "an item on the ground was changed");
        });
    }

    /** The first attack out of an inspect hits in the same tick as one without. */
    private static void attack(ClientGameTestContext context, TestSingleplayerContext world, Weapons w) {
        int kills = w.kills(Weapons.Kind.SWORD);
        int[] ticks = new int[2];
        context.getInput().lookAt(0, 30);
        for (int round = 0; round < 2; round++) {
            world.getServer().runCommand("execute at @p run summon pig ~ ~ ~2 {NoAI:1b,Silent:1b,Health:4f}");
            context.waitTicks(25);
            if (round == 1) {
                context.getInput().holdKey(V);
                context.waitTicks(16);
                check(inspecting(context), "does not start before the attack");
            }
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            while (world.getServer().computeOnServer(s -> alive(s.overworld().getAllEntities()))) {
                context.waitTick();
                check(ticks[round]++ < 20, "the attack did not land");
            }
            context.waitTicks(3);
            check(!inspecting(context), "attacking does not cancel");
            check(context.computeOnClient(mc -> WeaponLook.pose()).equals(InspectPose.REST),
                    "not back at rest after 3 ticks");
            context.getInput().releaseKey(V);
            context.waitTicks(30);
        }
        check(ticks[1] <= ticks[0], "inspecting delays the attack: " + ticks[1] + " instead of " + ticks[0] + " ticks");
        check(w.kills(Weapons.Kind.SWORD) == kills + 2, "counted " + (w.kills(Weapons.Kind.SWORD) - kills) + " of 2 kills");
    }

    private static boolean alive(Iterable<Entity> all) {
        for (Entity e : all) {
            if (e.getType() == EntityTypes.PIG && e instanceof LivingEntity pig && pig.getHealth() > 0) {
                return true;
            }
        }
        return false;
    }

    private static void others(ClientGameTestContext context, TestSingleplayerContext world) {
        Weapons w = VistaClient.settings().weapons;
        w.name = "Moth";
        w.wear = 0.3;
        for (Inspect.Style style : Inspect.Style.values()) {
            if (style == Inspect.Style.CLASSIC || style == Inspect.Style.RANDOM) {
                continue;
            }
            w.inspect = style;
            context.waitTicks(10);
            context.getInput().pressKey(V);
            for (int i = 0; i < 4; i++) {
                context.waitTicks(style == Inspect.Style.SHOWCASE ? 24 : 12);
                context.takeScreenshot("weapon-" + style.name().toLowerCase(Locale.ROOT) + "-" + i);
            }
            context.waitTicks(100);
        }
        // Yourself from the front, next to somebody else with the same sword.
        context.runOnClient(mc -> {
            RemotePlayer other = new RemotePlayer(mc.level, new GameProfile(UUID.randomUUID(), "Other"));
            other.setPos(mc.player.getX() + 1.4, mc.player.getY(), mc.player.getZ());
            other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
            other.setId(-77);
            mc.level.addEntity(other);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.player.setYBodyRot(35);
        });
        context.getInput().lookAt(-25, 0);
        context.waitTicks(5);
        context.takeScreenshot("weapon-beside-another");
        world.getServer().runCommand("time set midnight");
        context.waitTicks(10);
        context.takeScreenshot("weapon-beside-another-night");
    }
}
