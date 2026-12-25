package com.vinixy.vista.core;

/** What flies off something you hit. */
public enum HitEffect {
    NONE(0), RANDOM(0),
    SPARKS(0.65), SLASH(0.6), STARS(0.8), BLOOD(0.8), THUNDER(0.6), HEARTS(0.9), NOTES(1), PETALS(1.1), FLAMES(0.8),
    SNOW(0.9), INK(0.9), VOID(0.8), SOULS(1), COINS(1), COMIC(0.7), SHARDS(0.8), SONIC(0.7), PIXELS(0.8);

    public final double seconds;

    HitEffect(double seconds) {
        this.seconds = seconds;
    }
}
