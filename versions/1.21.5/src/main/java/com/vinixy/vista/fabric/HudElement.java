package com.vinixy.vista.fabric;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;

/** Something on the screen while playing, as newer versions of Fabric know it. */
@FunctionalInterface
interface HudElement {
    void render(GuiGraphics graphics, DeltaTracker delta);
}
