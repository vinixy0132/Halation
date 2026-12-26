package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.Finish;
import com.vinixy.vista.core.Inspect;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.Weapons;
import com.vinixy.vista.fabric.VistaClient;
import com.vinixy.vista.fabric.WeaponLook;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** The knives in the hand: held, drawn, inspected, used, from outside, in the inventory, at night and reflecting. */
public final class WeaponTestKnife implements FabricClientGameTest {
    /** Pictures of all knives take minutes, so a run can be told which ones. */
    private static final List<Knife> KNIVES = Arrays.stream(Knife.values()).filter(k -> k != Knife.NONE
            && !List.of(System.getProperty("vista.skip", "").split(",")).contains(k.name())).toList();

    private static Finish own(Knife knife) {
        return switch (knife) {
            case BAYONET -> Finish.GILDED_IVY;
            case HUNTING -> Finish.THOUSAND_FOLDS;
            case KUNAI -> Finish.MAGMA_VEIN;
            case DAGGERS -> Finish.STAR_ATLAS;
            case KARAMBIT -> Finish.WYRMHIDE;
            default -> Finish.EVENGLOW;
        };
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        Weapons w = VistaClient.settings().weapons;
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(mc -> mc.options.guiScale().set(3));
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("gamerule minecraft:show_advancement_messages false");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("item replace entity @p hotbar.0 with diamond_sword");
            world.getServer().runCommand("item replace entity @p hotbar.1 with stone");
            world.getServer().runCommand("item replace entity @p hotbar.2 with netherite_sword");
            context.getInput().lookAt(20, 5);
            w.counter = true;
            w.kills(Weapons.Kind.SWORD, 128);
            for (Knife knife : KNIVES) {
                String name = knife.name().toLowerCase(Locale.ROOT);
                w.knife = knife;
                w.finish(Weapons.Kind.SWORD, own(knife));
                context.waitTicks(30);
                context.takeScreenshot(name + "_held");
                context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
                context.waitTicks(12);
                context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
                for (int i = 0; i < 12; i++) {
                    context.waitTick();
                    context.takeScreenshot(name + "_draw_" + i);
                }
                context.waitTicks(20);
                w.inspect = Inspect.Style.CLASSIC;
                context.getInput().holdKey(InputConstants.KEY_V);
                context.waitTicks(12);
                for (int i = 0; i < 4; i++) {
                    context.takeScreenshot(name + "_inspect_" + i);
                    context.waitTicks(4);
                }
                context.waitTicks(30);
                if (!context.computeOnClient(mc -> WeaponLook.inspecting())) {
                    throw new AssertionError("Holding the key does not hold the look");
                }
                for (Finish f : List.of(Finish.STAR_ATLAS, Finish.MAGMA_VEIN, Finish.GILDED_IVY, Finish.NONE)) {
                    w.finish(Weapons.Kind.SWORD, f);
                    context.waitTicks(12);
                    context.takeScreenshot(name + "_finish_" + f.name().toLowerCase(Locale.ROOT));
                }
                w.finish(Weapons.Kind.SWORD, own(knife));
                context.getInput().releaseKey(InputConstants.KEY_V);
                context.waitTicks(60);
                for (int i = 0; i < 2; i++) {
                    context.getInput().pressKey(options -> options.keyAttack);
                    for (int k = 0; k < 4; k++) {
                        context.waitTick();
                        context.takeScreenshot(name + "_slash_" + i + k);
                    }
                    context.waitTicks(12);
                }
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
                context.waitTicks(14);
                context.takeScreenshot(name + "_outside");
                context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
                context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
                context.waitTicks(12);
                context.takeScreenshot(name + "_inventory");
                context.setScreen(() -> null);
            }
            world.getServer().runCommand("time set midnight");
            context.waitTicks(20);
            context.takeScreenshot("night");
            world.getServer().runCommand("time set noon");
            VistaClient.settings().gloss.enabled = true;
            for (Finish f : List.of(Finish.NONE, own(w.knife))) {
                w.finish(Weapons.Kind.SWORD, f);
                context.waitTicks(20);
                context.takeScreenshot("reflecting_" + f.name().toLowerCase(Locale.ROOT));
            }
            VistaClient.settings().gloss.enabled = false;
            w.knife = Knife.NONE;
            context.waitTicks(20);
            context.takeScreenshot("normal_sword");
        }
    }
}
