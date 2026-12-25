package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.Finish;
import com.vinixy.vista.core.Inspect;
import com.vinixy.vista.core.Weapons;
import com.vinixy.vista.fabric.VistaClient;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Pictures of finishes in the hand, in the inventory and from outside, by day and by night. */
public final class WeaponTestLook implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        Weapons w = VistaClient.settings().weapons;
        context.runOnClient(mc -> mc.getWindow().setWindowed(1920, 1080));
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("gamerule minecraft:show_advancement_messages false");
            world.getServer().runCommand("time set noon");
            List<String> items = List.of("diamond_sword", "netherite_axe", "mace", "trident", "iron_spear", "bow",
                    "crossbow", "diamond_pickaxe", "iron_sword");
            for (int i = 0; i < items.size(); i++) {
                world.getServer().runCommand("item replace entity @p hotbar." + i + " with " + items.get(i));
            }
            context.getInput().lookAt(20, 5);
            context.waitTicks(10);
            w.counter = true;
            w.name = "Moth";
            w.kills(Weapons.Kind.SWORD, 128);
            for (Finish f : List.of(Finish.EVENGLOW, Finish.MAGMA_VEIN, Finish.WYRMHIDE, Finish.LAST_FERRY)) {
                w.finish(Weapons.Kind.SWORD, f);
                context.waitTicks(8);
                context.takeScreenshot("weapon-hand-" + f.name().toLowerCase(Locale.ROOT));
            }
            context.getInput().holdKey(InputConstants.KEY_V);
            context.waitTicks(20);
            for (Finish f : List.of(Finish.WIDOW_SILK, Finish.KOI_GARDEN, Finish.GREEN_HEART, Finish.OIL_ON_WATER,
                    Finish.GRIDRUNNER, Finish.RUNEKEEPER, Finish.MAGMA_VEIN, Finish.THOUSAND_FOLDS)) {
                w.finish(Weapons.Kind.SWORD, f);
                context.waitTicks(8);
                context.takeScreenshot("weapon-raised-" + f.name().toLowerCase(Locale.ROOT));
            }
            context.getInput().releaseKey(InputConstants.KEY_V);
            Finish[] each = {Finish.STAR_ATLAS, Finish.WYRMHIDE, Finish.GILDED_IVY, Finish.EVENGLOW, Finish.MAGMA_VEIN,
                Finish.TIDEBREAK, Finish.HOARFROST, Finish.GRIDRUNNER};
            for (Weapons.Kind kind : Weapons.Kind.values()) {
                w.finish(kind, each[kind.ordinal()]);
            }
            context.waitTicks(20);
            w.inspect = Inspect.Style.CLASSIC;
            for (int i = 0; i < 8; i++) {
                int slot = i;
                context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(slot));
                context.waitTicks(26);
                context.takeScreenshot("weapon-each-" + i);
                context.getInput().holdKey(InputConstants.KEY_V);
                context.waitTicks(40);
                context.takeScreenshot("weapon-each-" + i + "-held");
                context.getInput().releaseKey(InputConstants.KEY_V);
                context.waitTicks(14);
                context.takeScreenshot("weapon-each-" + i + "-back");
            }
            context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(14);
            context.takeScreenshot("weapon-outside");
            world.getServer().runCommand("time set midnight");
            context.waitTicks(10);
            context.takeScreenshot("weapon-outside-night");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            context.waitTicks(10);
            context.takeScreenshot("weapon-night");
        }
    }
}
