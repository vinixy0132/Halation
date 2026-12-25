package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.ClickCounter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.util.Util;

/** Counts the clicks for the HUD when they happen, because a quick one can begin and end between two frames. */
public final class Clicks {
    private static final ClickCounter LEFT = new ClickCounter();
    private static final ClickCounter RIGHT = new ClickCounter();

    private Clicks() {
    }

    public static void button(InputConstants.Key key, boolean down) {
        Options options = Minecraft.getInstance().options;
        if (options.keyAttack.matches(key)) {
            LEFT.update(down, Util.getMillis());
        }
        if (options.keyUse.matches(key)) {
            RIGHT.update(down, Util.getMillis());
        }
    }

    /** The game lets go of everything when a screen opens. */
    public static void letGo() {
        LEFT.update(false, 0);
        RIGHT.update(false, 0);
    }

    static int left() {
        return LEFT.perSecond(Util.getMillis());
    }

    static int right() {
        return RIGHT.perSecond(Util.getMillis());
    }
}
