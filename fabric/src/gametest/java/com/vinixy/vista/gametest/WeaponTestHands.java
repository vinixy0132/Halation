package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Weapons;
import com.vinixy.vista.fabric.VistaClient;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.HumanoidArm;

/** The gloves and the arms: around every knife, both, one or none, without arms, in other colours and out of the way. */
public final class WeaponTestHands implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings settings = VistaClient.settings();
        Weapons w = settings.weapons;
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(mc -> mc.options.guiScale().set(3));
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("gamerule minecraft:show_advancement_messages false");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("item replace entity @p hotbar.0 with diamond_sword");
            world.getServer().runCommand("item replace entity @p hotbar.1 with stone");
            context.getInput().lookAt(20, 5);
            for (Knife knife : Knife.values()) {
                w.knife = knife;
                context.waitTicks(30);
                context.takeScreenshot("two_" + knife.name().toLowerCase(Locale.ROOT));
            }
            w.knife = Knife.KARAMBIT;
            for (Weapons.Hands hands : Weapons.Hands.values()) {
                w.hands = hands;
                context.waitTicks(20);
                context.takeScreenshot("hands_" + hands.name().toLowerCase(Locale.ROOT));
            }
            w.arms = false;
            context.waitTicks(10);
            context.takeScreenshot("gloves_only");
            w.arms = true;
            settings.brand = Brand.EMBERFOX;
            context.waitTicks(30);
            context.takeScreenshot("other_theme");
            settings.brand = Brand.HALATION;
            // A torch in the other hand takes the place of the empty glove, and a block that of the knife.
            world.getServer().runCommand("item replace entity @p weapon.offhand with torch");
            context.waitTicks(4);
            context.takeScreenshot("torch_soon");
            context.waitTicks(20);
            context.takeScreenshot("torch");
            world.getServer().runCommand("item replace entity @p weapon.offhand with air");
            context.waitTicks(30);
            context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
            context.waitTicks(20);
            context.takeScreenshot("block");
            context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
            context.waitTicks(40);
            mainArm(context, HumanoidArm.LEFT);
            context.waitTicks(20);
            context.takeScreenshot("left_handed");
            mainArm(context, HumanoidArm.RIGHT);
            settings.gloss.enabled = true;
            context.waitTicks(30);
            context.takeScreenshot("reflecting");
            settings.gloss.enabled = false;
        }
    }

    /** The game draws the arms the way the server knows them. */
    private static void mainArm(ClientGameTestContext context, HumanoidArm arm) {
        context.runOnClient(mc -> {
            mc.options.mainHand().set(arm);
            mc.options.broadcastOptions();
        });
        context.waitFor(mc -> mc.player.getMainArm() == arm);
    }
}
