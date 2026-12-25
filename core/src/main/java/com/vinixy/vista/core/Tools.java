package com.vinixy.vista.core;

import java.util.EnumSet;
import java.util.Set;

/** Helpers for playing: light, camera, particles, movement keys and sounds. They only change what you see and hear. */
public final class Tools {
    public enum Sprint { HOLD, TOGGLE, ALWAYS }

    public enum HitSound {
        NONE(null, 1), TICK("ui.button.click", 1.8), PLING("block.note_block.pling", 1.6),
        BELL("block.note_block.bell", 1.4), POP("entity.item.pickup", 1.2), COIN("entity.experience_orb.pickup", 1.3),
        CRYSTAL("block.amethyst_block.hit", 1.5), WOOD("block.note_block.hat", 1.2);

        /** The game's name for it, or null. */
        public final String sound;
        public final double pitch;

        HitSound(String sound, double pitch) {
            this.sound = sound;
            this.pitch = pitch;
        }
    }

    /** Kinds of particles whose number can be changed. */
    public enum Kind { CRITS, SHARPNESS, SWEEP, DAMAGE, POTIONS, SMOKE, BLOCKS, WIND, DUST, ROCKETS }

    public enum Boxes { NONE, PLAYERS, LIVING, EVERYTHING }

    public boolean fullbright;
    /** How bright the darkest places become, from 0.1 to 1. */
    public double brightness = 1;

    public boolean freeLook = true;
    /** One press starts looking around and the next one ends it. */
    public boolean freeLookToggle;

    /** Percent of the usual number for each kind, up to 500. */
    private final int[] particles = {150, 150, 100, 100, 50, 100, 100, 100, 100, 100};
    /** What does not appear at all, whatever its amount. Styles for fighting leave this alone. */
    private final Set<Clutter> removed = EnumSet.noneOf(Clutter.class);
    /** Paints crits and sharpness in the effect colour. */
    public boolean tintCrits;

    public Boxes boxes = Boxes.NONE;
    public int boxColor = 0xFFFFFFFF;
    /** For the box you are aiming at, close enough to hit. */
    public int boxAimColor = 0xFFFF5C7A;
    public double boxWidth = 2;

    public Sprint sprint = Sprint.HOLD;
    public boolean sneakToggle;

    public HitSound hitSound = HitSound.NONE;
    public double hitVolume = 0.5;

    /** A sword is held up like in old versions while the other hand blocks with a shield. */
    public boolean swordBlock;
    /** The hand also swings while you eat, drink or block. */
    public boolean swingWhileUsing = true;
    /** The item does not sink after a hit. */
    public boolean steadyHand;
    /** How fast your own arm swings. */
    public double swingSpeed = 1;

    /** Seconds left above burning TNT, also in a minecart. */
    public boolean tntTimer;
    /** Warns when a piece of armour has less than this percent left. 0 turns it off. */
    public int armorWarning = 10;
    /** The carved pumpkin's frame around the view, from 0 (gone) to 1. */
    public double pumpkin = 0.3;
    public boolean scoreboard = true;
    public boolean bossBars = true;
    /** Your own name above your head when you look at yourself. */
    public boolean ownName;

    public int particles(Kind kind) {
        return particles[kind.ordinal()];
    }

    public void particles(Kind kind, int percent) {
        particles[kind.ordinal()] = Math.clamp(percent, 0, 500);
    }

    public boolean removed(Clutter what) {
        return removed.contains(what);
    }

    public void remove(Clutter what, boolean gone) {
        if (gone) {
            removed.add(what);
        } else {
            removed.remove(what);
        }
    }

    public boolean allRemoved() {
        return removed.size() == Clutter.values().length;
    }

    public void removeAll(boolean gone) {
        removed.clear();
        if (gone) {
            removed.addAll(EnumSet.allOf(Clutter.class));
        }
    }

    /** The percent of a kind that really appears. */
    public int shown(Kind kind) {
        return removed(Clutter.of(kind)) ? 0 : particles(kind);
    }

    /** How many particles appear in place of one. roll is a random number from 0 to 1. */
    public int copies(Kind kind, double roll) {
        int percent = shown(kind);
        return percent / 100 + (roll * 100 < percent % 100 ? 1 : 0);
    }
}
