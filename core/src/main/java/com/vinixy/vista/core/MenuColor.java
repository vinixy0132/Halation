package com.vinixy.vista.core;

/** What the menus and the boxes of the HUD are painted in. The accent always comes from the client look. */
public enum MenuColor {
    BLACK("Black"),
    THEME("Theme colours");

    public final String title;

    MenuColor(String title) {
        this.title = title;
    }
}
