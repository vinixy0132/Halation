package com.vinixy.vista.fabric;

import net.minecraft.client.gui.screens.Screen;

/** A key that was pressed or let go. The game has something like it since 1.21.9. */
public record KeyEvent(int key, int scancode, int modifiers) {
    public boolean hasControlDown() {
        return Screen.hasControlDown();
    }
}
