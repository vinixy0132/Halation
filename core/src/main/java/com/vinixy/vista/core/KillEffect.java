package com.vinixy.vista.core;

/** What happens where something you fought falls. seconds is how long it plays. */
public enum KillEffect {
    NONE(0), RANDOM(0),
    POOF(2.2), LIGHTNING(2.4), BLOOD(2.8), SOULS(2.8), EXPLOSION(3), FIREWORK(3), ENDER(2.8), TOTEM(2.8), CONFETTI(3.4),
    CHERRY_BLOSSOM(4), FROST(3.2), BLOOD_RAIN(3.6), SHOCKWAVE(2.4), INFERNO(3.2), TORNADO(3.6), SOUL_HARVEST(3.2),
    METEOR(3.4), BLACK_HOLE(3.6), DOOMSDAY(4.4),
    LIGHT_PILLAR(2.6), GALAXY(3.4), BUTTERFLIES(3.4), BATS(2.8), COIN_RAIN(3), HEARTBREAK(2.6), MUSIC(3), ROSES(3.6),
    SWORD_RAIN(3), SKULL(3), DRAGON(3.8), PIXELATE(2.6), GLITCH(2.2), SLIME(2.6);

    public final double seconds;

    /** Whether it comes down from high above, so that it has to break through a ceiling. */
    boolean falls() {
        return this == LIGHTNING || this == METEOR || this == DOOMSDAY;
    }

    KillEffect(double seconds) {
        this.seconds = seconds;
    }
}
