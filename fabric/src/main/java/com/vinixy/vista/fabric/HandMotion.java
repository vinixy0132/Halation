package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vinixy.vista.core.ArmSwing;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.SwingStyle;
import com.vinixy.vista.core.Tools;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.HitResult;

/** Moves your own hands on your own screen. The game and the server never hear of these swings. */
public final class HandMotion {
    private static final int TICKS = 6;
    private static final ArmSwing ARM = new ArmSwing();
    private static final ArmSwing BUSY = new ArmSwing();
    private static LivingEntity.SwingDescription seen;
    private static LivingEntity.SwingDescription shown;
    private static boolean clicked;
    /** How far the hand that is eating, drinking or blocking has swung. */
    private static float busy;

    private HandMotion() {
    }

    /** An attack that the game ignores because the hands are busy. */
    public static void click() {
        clicked = true;
    }

    /** Changes what is about to be drawn, once a frame. */
    public static void frame(AvatarRenderState body, FirstPersonHandsAndItemsRenderState hands) {
        Tools tools = ToolKit.tools();
        double now = Util.getMillis() / 1000.0;
        LivingEntity.SwingDescription swing = body.currentSwing;
        if (tools.swingSpeed != 1) {
            if (swing != null && swing != seen && ARM.begin(now, swing.durationTicks() / 20.0 / tools.swingSpeed)) {
                seen = swing;
                shown = swing;
            }
            double at = ARM.at(now);
            show(body, hands, at > 0 ? shown : null, at);
        }
        busy = 0;
        if (tools.swingWhileUsing && body.isUsingItem) {
            HitResult target = Minecraft.getInstance().hitResult;
            boolean digging = target != null && target.getType() == HitResult.Type.BLOCK;
            if (clicked || digging && Minecraft.getInstance().options.keyAttack.isDown()) {
                BUSY.begin(now, TICKS / 20.0 / tools.swingSpeed);
            }
            double at = BUSY.at(now);
            if (body.useItemHand == InteractionHand.MAIN_HAND) {
                busy = (float) at;
            } else if (at > 0) {
                SwingAnimation way = hands.mainHandItem.getOrDefault(DataComponents.ATTACK_ANIMATION, SwingAnimation.DEFAULT);
                show(body, hands, new LivingEntity.SwingDescription(InteractionHand.MAIN_HAND, way, TICKS), at);
            }
        }
        clicked = false;
    }

    private static void show(AvatarRenderState body, FirstPersonHandsAndItemsRenderState hands,
                             LivingEntity.SwingDescription swing, double at) {
        body.currentSwing = swing;
        body.swingAnimation = (float) at;
        hands.attackHand = swing == null ? InteractionHand.MAIN_HAND : swing.hand();
    }

    public static float busy(AvatarRenderState body, InteractionHand hand) {
        return body.isUsingItem && body.useItemHand == hand ? busy : 0;
    }

    /** With a sword in hand the sword does the blocking, so the shield is not drawn. */
    public static boolean hidesShield(FirstPersonHandsAndItemsRenderState hands) {
        return ToolKit.tools().swordBlock && hands.offHandItem.is(Items.SHIELD) && hands.mainHandItem.is(ItemTags.SWORDS);
    }

    /** Draws a hit in the chosen way. False when the game should draw its own. at runs from 0 to 1. */
    public static boolean swing(PoseStack pose, int side, float at) {
        SwingStyle style = VistaClient.settings().feel.swing;
        // Knives have moves of their own.
        if (style == SwingStyle.NORMAL || WeaponLook.knife() != Knife.NONE) {
            return false;
        }
        SwingStyle.Pose p = style.pose(at);
        pose.translate(side * p.x(), p.y(), p.z());
        pose.rotateDegrees(Axis.YP, side * (float) (45 + p.yaw()));
        pose.rotateDegrees(Axis.ZP, side * (float) p.roll());
        pose.rotateDegrees(Axis.XP, (float) p.pitch());
        pose.rotateDegrees(Axis.YP, side * -45F);
        return true;
    }

    /** The pose the game still has for a blocking item that is not a shield. */
    public static void block(PoseStack pose, boolean right) {
        int side = right ? 1 : -1;
        pose.translate(side * -0.14142136F, 0.08F, 0.14142136F);
        pose.rotateDegrees(Axis.XP, -102.25F);
        pose.rotateDegrees(Axis.YP, side * 13.365F);
        pose.rotateDegrees(Axis.ZP, side * 78.05F);
    }
}
