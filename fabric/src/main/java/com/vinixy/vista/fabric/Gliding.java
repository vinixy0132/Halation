package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Glide;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.util.Util;
import org.joml.Matrix3x2fStack;

/** Lets the hotbar and the chat move instead of jump. */
public final class Gliding {
    private static final int SLOT = 20;
    private static final int SLOTS = 9;
    /** A flood of messages comes in no further away than this many lines. */
    private static final double MOST_LINES = 3;
    private static final Glide SELECTION = new Glide(24);
    private static final Glide[] LIFTS = new Glide[SLOTS];
    private static final Glide LINES = new Glide(15);

    static {
        for (int i = 0; i < SLOTS; i++) {
            LIFTS[i] = new Glide(20);
        }
    }

    private Gliding() {
    }

    /** How far the frame around the chosen slot still is from where it belongs. */
    public static float selection(int slot) {
        return !VistaClient.settings().feel.hotbar ? 0 : (float) (SELECTION.follow(slot * SLOT, Util.getMillis()) - slot * SLOT);
    }

    /** Lifts the item in the chosen slot a little. False when it stays as it is. */
    public static boolean lift(Matrix3x2fStack pose, int slot, int chosen, int x, int y) {
        if (!VistaClient.settings().feel.hotbar || slot < 0 || slot >= SLOTS) {
            return false;
        }
        float up = (float) LIFTS[slot].follow(slot == chosen ? 1 : 0, Util.getMillis());
        if (up == 0) {
            return false;
        }
        pose.pushMatrix();
        pose.translate(x + 8, y + 8 - up);
        pose.scale(1 + 0.14F * up);
        pose.translate(-x - 8, -y - 8);
        return true;
    }

    /** New lines have come into the chat. */
    public static void lines(int count) {
        if (VistaClient.settings().feel.chat && count > 0) {
            long now = Util.getMillis();
            double left = LINES.follow(0, now);
            LINES.push(Math.min(MOST_LINES, left + count) - left, now);
        }
    }

    /** How far below its place the chat is. */
    public static float chat() {
        if (!VistaClient.settings().feel.chat) {
            return 0;
        }
        Options options = Minecraft.getInstance().options;
        double line = (int) (9 * (options.chatLineSpacing().get() + 1)) * options.chatScale().get();
        return (float) (LINES.follow(0, Util.getMillis()) * line);
    }
}
