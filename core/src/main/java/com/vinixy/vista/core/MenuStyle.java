package com.vinixy.vista.core;

/** How the settings open. All of them show the same settings. */
public enum MenuStyle {
    STAGE("Showcase", "You on a stage with everything on a shelf next to you."),
    PANELS("Drop-down", "A panel for every group. Drag them around and fold them open."),
    WINDOW("Window", "One window with groups on the left and cards with switches."),
    DRAWER("Side drawer", "Slides in from the right, so you see your changes in the world.");

    public final String title;
    public final String hint;

    MenuStyle(String title, String hint) {
        this.title = title;
        this.hint = hint;
    }
}
