package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

/** Where the mouse is in the window. The game only tells it in its own, larger pixels. */
final class Pointer {
    private Pointer() {
    }

    static double x(Minecraft minecraft) {
        Window window = minecraft.getWindow();
        return minecraft.mouseHandler.getScaledXPos(window) * window.getScreenWidth() / window.getGuiScaledWidth();
    }

    static double y(Minecraft minecraft) {
        Window window = minecraft.getWindow();
        return minecraft.mouseHandler.getScaledYPos(window) * window.getScreenHeight() / window.getGuiScaledHeight();
    }
}
