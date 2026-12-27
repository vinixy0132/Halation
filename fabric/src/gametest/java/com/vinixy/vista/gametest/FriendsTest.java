package com.vinixy.vista.gametest;

import com.mojang.authlib.GameProfile;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.VistaClient;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Outfits go to a cosmetics server and back, and other players are dressed. The other players are made up, the messages are real. */
public final class FriendsTest implements FabricClientGameTest {
    private static final String[] OUTFITS = {
        "head=TOP_HAT cape=SYNTHWAVE friend=WISP", "back=VOID_WINGS tail=KITSUNE color=37dbe4", "suit=MAGMA head=CROWN cape=WAVE"};

    private static void check(boolean fine, String wrong) {
        if (!fine) {
            throw new AssertionError(wrong);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T inside(Object of, Class<?> type, String name) {
        try {
            Field f = type.getDeclaredField(name);
            f.setAccessible(true);
            return (T) f.get(of);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Ids that start differently, as real ones do. */
    private static UUID friend(int i) {
        return new UUID((long) (i + 16) << 56, i);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings s = VistaClient.settings();
        context.getInput().resizeWindow(1280, 720);
        context.runOnClient(mc -> mc.options.guiScale().set(3));
        UUID me = context.computeOnClient(mc -> mc.getUser().getProfileId());
        try (WardrobeStand stand = new WardrobeStand(context); TestSingleplayerContext world = context.worldBuilder().create()) {
            Map<UUID, String> server = stand.outfits;
            for (String c : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false",
                    "time set 4000", "fill -8 -61 -8 8 -61 8 smooth_stone")) {
                world.getServer().runCommand(c);
            }
            s.hudVisible = false;
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("tp @p 0 -60 4 180 6");
            context.runOnClient(mc -> {
                WorldTheme.VANILLA.wear(s.visuals);
                s.visuals.cape = Visuals.Cape.AURORA;
                for (int i = 0; i < OUTFITS.length; i++) {
                    RemotePlayer p = new RemotePlayer(mc.level, new GameProfile(friend(i), "Friend" + i));
                    p.snapTo(-2.2 + i * 2.2, -60, 0, i == 0 ? 30 : i == 1 ? 200 : 20, 0);
                    p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = p.getYRot();
                    p.setId(90_000 + i);
                    mc.level.addEntity(p);
                }
            });
            context.waitTicks(60);
            for (int i = 0; i < OUTFITS.length; i++) {
                server.put(friend(i), OUTFITS[i]);
            }
            context.waitTicks(20);
            context.takeScreenshot("off");
            s.share.others = true;
            s.share.mine = true;
            pause(1500);
            context.waitTicks(20);
            check(stand.heard.isEmpty(), "something was sent from a world for one: " + stand.heard);
            s.share.mine = false;
            context.runOnClient(WardrobeStand::open);
            context.waitTicks(20);
            pause(1500);
            context.waitTicks(10);
            context.takeScreenshot("theirs");
            check(stand.heard.stream().allMatch(h -> h.equals("POST /see 10 11 12")), "asked was " + stand.heard);
            check(server.size() == OUTFITS.length, "mine was told although only theirs was switched on");
            s.share.mine = true;
            for (int i = 0; i < 30 && !server.containsKey(me); i++) {
                pause(100);
                context.waitTicks(5);
            }
            check("cape=AURORA".equals(server.get(me)), "the server knows " + server.get(me));
            context.runOnClient(mc -> {
                RemotePlayer p = (RemotePlayer) mc.level.getEntity(90_002);
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                ((RemotePlayer) mc.level.getEntity(90_001)).setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
                RemotePlayer first = (RemotePlayer) mc.level.getEntity(90_000);
                first.setInvisible(true);
            });
            context.waitTicks(20);
            context.takeScreenshot("armour");
            context.runOnClient(mc -> mc.level.getEntity(90_000).setInvisible(false));
            server.remove(friend(1));
            WardrobeStand.set("asked", 0L);
            context.runOnClient(mc -> {
                mc.player.getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(3);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            pause(300);
            context.waitTicks(20);
            context.takeScreenshot("left");
            s.share.mine = false;
            s.share.others = false;
            for (int i = 0; i < 30 && server.containsKey(me); i++) {
                pause(100);
                context.waitTicks(5);
            }
            check(!server.containsKey(me), "the server still knows mine");
            check(!s.share.left, "the mod still thinks that something of mine is there");
            context.waitTicks(10);
            context.takeScreenshot("off_again");
            crowd(context, server);
            trouble(context, stand, me);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    /** A server that is down is left alone for a while, the outfits stay, and mine is taken back later all the same. */
    private static void trouble(ClientGameTestContext context, WardrobeStand stand, UUID me) {
        VistaSettings s = VistaClient.settings();
        s.share.mine = true;
        for (int i = 0; i < 30 && !stand.outfits.containsKey(me); i++) {
            pause(100);
            context.waitTicks(5);
        }
        check(stand.outfits.containsKey(me) && s.share.left, "mine is not there");
        stand.broken = 503;
        stand.heard.clear();
        s.share.mine = false;
        for (int i = 0; i < 20; i++) {
            pause(200);
            context.waitTicks(5);
        }
        check(stand.heard.size() == 1, "a server in trouble was asked " + stand.heard);
        check(WardrobeStand.get("state").toString().equals("AWAY"), "the menu does not say so");
        stand.broken = 0;
        // As after a restart of the game: nothing is known but what was saved.
        WardrobeStand.set("told", null);
        WardrobeStand.set("restUntil", 0L);
        for (int i = 0; i < 30 && stand.outfits.containsKey(me); i++) {
            pause(100);
            context.waitTicks(5);
        }
        check(!stand.outfits.containsKey(me) && !s.share.left, "mine was not taken back later");
    }

    /** Nine in a half circle, each a little further away. Only the nearest six are dressed. */
    private static void crowd(ClientGameTestContext context, Map<UUID, String> server) {
        String[] heads = {"CROWN", "TOP_HAT", "SAMURAI_HELMET"};
        String[] rest = {"cape=WAVE", "back=VOID_WINGS", "tail=KITSUNE suit=RUNES"};
        context.runOnClient(mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            for (int i = 0; i < OUTFITS.length; i++) {
                mc.level.removeEntity(90_000 + i, Entity.RemovalReason.DISCARDED);
            }
            for (int i = 0; i < 9; i++) {
                RemotePlayer p = new RemotePlayer(mc.level, new GameProfile(friend(10 + i), "Guest" + i));
                double turn = Math.toRadians(-40 + i * 10);
                double far = 5.5 + i * 0.25;
                p.snapTo(Math.sin(turn) * far, -60, 4 - Math.cos(turn) * far, i * 40, 0);
                p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = p.getYRot();
                p.setId(91_000 + i);
                mc.level.addEntity(p);
            }
        });
        for (int i = 0; i < 9; i++) {
            server.put(friend(10 + i), "head=" + heads[i % 3] + " " + rest[i / 3]);
        }
        VistaClient.settings().share.others = true;
        for (int i = 0; i < 20; i++) {
            pause(200);
            context.waitTicks(5);
        }
        context.takeScreenshot("crowd");
        Map<Integer, ?> dressed;
        try {
            dressed = inside(null, Class.forName("com.vinixy.vista.fabric.Guests"), "DRESSED");
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
        check(dressed.keySet().equals(Set.of(91_000, 91_001, 91_002, 91_003, 91_004, 91_005)), "dressed are " + dressed.keySet());
    }

    /** Outfits are made in the background and told after a moment, both by the real clock. */
    private static void pause(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
