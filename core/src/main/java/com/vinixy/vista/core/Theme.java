package com.vinixy.vista.core;

import java.util.function.BooleanSupplier;

/** The colours of the HUD and the menus. */
public final class Theme {
    private static final int BLACK = 0x0C0C0E;

    private final BooleanSupplier black;
    public int accent = 0xFFA06BFF;
    public int text = 0xFFF5EEFF;
    /** Behind HUD elements, see-through. */
    public int panel = 0xB4180B33;

    Theme(BooleanSupplier black) {
        this.black = black;
    }

    /** What boxes are really painted in: as see-through as the player chose, but black if the menus are. */
    public int panel() {
        return black.getAsBoolean() ? panel & 0xFF000000 | BLACK : panel;
    }

    /** For labels that should step back behind their values. */
    public int muted() {
        return Colors.fade(text, 0.62);
    }

    /** The solid colour of windows and buttons. */
    public int surface() {
        return panel() | 0xFF000000;
    }
}
