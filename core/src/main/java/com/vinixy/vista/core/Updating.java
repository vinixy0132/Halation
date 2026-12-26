package com.vinixy.vista.core;

/** What happens when there is a newer version of the mod. */
public enum Updating {
    AUTO("By itself"),
    ASK("Ask first"),
    OFF("Off");

    public final String title;

    Updating(String title) {
        this.title = title;
    }
}
