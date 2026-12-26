package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Feel;
import com.vinixy.vista.core.Impact;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.MaceItem;
import org.joml.Matrix4f;

/** What your screen does after a mace smash or when a totem saves someone. */
public final class Moments {
    private static final Impact IMPACT = new Impact();
    /** Falling this far makes a smash as strong as it gets. */
    private static final double DEEP = 16;
    private static final double LIGHTEST = 0.55;
    /** For a totem of someone you just hit. */
    private static final double OTHERS = 0.55;
    private static final int EDGE_WIDTH = 160;
    private static final int EDGE_HEIGHT = 90;

    private Moments() {
    }

    private static Feel feel() {
        return VistaClient.settings().feel;
    }

    /** Right before a blow, while the player still falls. */
    static void strike(Player player, LivingEntity target) {
        if (feel().smash && player.getMainHandItem().getItem() instanceof MaceItem && MaceItem.canSmashAttack(player)) {
            smash(target, Math.min(1, player.fallDistance / DEEP));
        }
    }

    public static void smash(Entity target, double deep) {
        long now = Util.getMillis();
        double power = LIGHTEST + (1 - LIGHTEST) * deep;
        IMPACT.hit(feel().impact * power, now);
        EffectsLayer.EFFECTS.wave(target.getX(), target.getY(), target.getZ(), power, now);
    }

    static void saved(Entity e, boolean struck) {
        boolean me = e == Minecraft.getInstance().player;
        if (feel().pop && (me || struck)) {
            IMPACT.hit(feel().impact * (me ? 1 : OTHERS), Util.getMillis());
        }
    }

    static double fov() {
        return IMPACT.fov(Util.getMillis());
    }

    /** Tilts the world and the hands together. */
    public static void tilt(PoseStack pose) {
        long now = Util.getMillis();
        if (IMPACT.active(now)) {
            pose.mulPose(new Matrix4f().rotateX((float) Math.toRadians(IMPACT.pitch(now)))
                    .rotateZ((float) Math.toRadians(IMPACT.roll(now))));
        }
    }

    /** Light at the edges of the screen in the player's colour, under the rest of the HUD. */
    static void glow(GuiCanvas canvas, int width, int height) {
        if (!feel().smash && !feel().pop) {
            return;
        }
        // Asked for early, so that it is there when it is needed.
        Identifier edge = Pictures.get("edge glow", EDGE_WIDTH, EDGE_HEIGHT, true, Moments::edge);
        double glow = IMPACT.glow(Util.getMillis());
        if (edge != null && glow > 0.004) {
            canvas.picture(edge, 0, 0, width, height, Colors.fade(VistaClient.settings().theme.accent, glow));
        }
    }

    private static int[] edge() {
        int[] all = new int[EDGE_WIDTH * EDGE_HEIGHT];
        for (int i = 0; i < all.length; i++) {
            double x = Math.abs((i % EDGE_WIDTH + 0.5) / EDGE_WIDTH * 2 - 1);
            double y = Math.abs((i / EDGE_WIDTH + 0.5) / EDGE_HEIGHT * 2 - 1);
            // Rounder than the screen, so the corners get the most.
            double out = Math.clamp((Math.pow(Math.pow(x, 3.4) + Math.pow(y, 3.4), 1 / 3.4) - 0.62) / 0.5, 0, 1);
            all[i] = (int) (215 * out * out + 0.5) << 24 | 0xFFFFFF;
        }
        return all;
    }
}
