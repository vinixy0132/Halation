package com.vinixy.vista.core;

/** Which own picture is worn as a cape and which part of it. */
public final class OwnCape {
    public static final double MOST_ZOOM = 5;
    /** The name of a file in the folder for capes, or nothing. */
    public String file = "";
    /** Shows all of the picture instead of filling the cape. */
    public boolean whole;
    public double zoom = 1;
    /** From -1 to 1. */
    public double x;
    public double y;

    public void straight() {
        whole = false;
        zoom = 1;
        x = 0;
        y = 0;
    }
}
