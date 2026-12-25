package com.vinixy.vista.fabric;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;

/** What is about to be drawn of your hands. Changing it changes only the picture. The newer game has this built in. */
public final class HandFrame {
    /** One swing. Every new one is another object. */
    public record Swing(InteractionHand hand, SwingAnimation animation, int durationTicks) {
    }

    private static Swing running;
    private static int ticks;
    private static HandFrame now = new HandFrame();

    public ItemStack mainHandItem = ItemStack.EMPTY;
    public ItemStack offHandItem = ItemStack.EMPTY;
    public InteractionHand attackHand = InteractionHand.MAIN_HAND;
    public Swing currentSwing;
    public float swingAnimation;
    public boolean isUsingItem;
    public InteractionHand useItemHand = InteractionHand.MAIN_HAND;
    /** 1 for a hand that must not sink, otherwise the game decides. */
    public float mainHandHeight;
    public float oldMainHandHeight;
    public float offHandHeight;
    public float oldOffHandHeight;

    private HandFrame() {
    }

    /** Once for every picture in first person, before the hands are drawn. */
    public static void begin(LocalPlayer player, float partial, int swingTicks, ItemStack main, ItemStack other) {
        InteractionHand hand = player.swingingArm == null ? InteractionHand.MAIN_HAND : player.swingingArm;
        if (!player.swinging) {
            running = null;
        } else if (running == null || player.swingTime < ticks) {
            running = new Swing(hand, player.getItemInHand(hand).getSwingAnimation(), swingTicks);
        }
        ticks = player.swingTime;
        HandFrame f = new HandFrame();
        f.mainHandItem = main;
        f.offHandItem = WeaponLook.other(main, other);
        f.attackHand = hand;
        f.currentSwing = running;
        f.swingAnimation = player.getAttackAnim(partial);
        f.isUsingItem = player.isUsingItem();
        f.useItemHand = player.getUsedItemHand();
        now = f;
        HandMotion.frame(f, f);
        WeaponLook.frame(f, f);
    }

    public static HandFrame now() {
        return now;
    }

    public float swing(InteractionHand hand) {
        return hand == attackHand ? swingAnimation : 0;
    }

    /** How far a hand has sunk. */
    public float sunk(InteractionHand hand, float original) {
        return (hand == InteractionHand.MAIN_HAND ? mainHandHeight : offHandHeight) == 1 ? 0 : original;
    }
}
