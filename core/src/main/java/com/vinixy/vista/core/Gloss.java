package com.vinixy.vista.core;

/** The high quality mode: reflections, sun shadows and shine over the finished world. Numbers go from 0 to 1. */
public final class Gloss {
    public boolean enabled;
    /** How much the ground looks like polished glass. */
    public double ground = 0.6;
    public double reflections = 0.8;
    public double shine = 0.7;
    public double shadows = 0.7;
    public boolean glow = true;
}
