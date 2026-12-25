package com.vinixy.vista.core;

/** The colours of the HUD and the menus. */
public final class Theme {
    public int accent = 0xFFA06BFF;
    public int text = 0xFFF5EEFF;
    /** Behind HUD elements, see-through. */
    public int panel = 0xB4180B33;

    /** For labels that should step back behind their values. */
    public int muted() {
        return Colors.fade(text, 0.62);
    }

    /** The solid colour of windows and buttons. */
    public int surface() {
        return panel | 0xFF000000;
    }
}
