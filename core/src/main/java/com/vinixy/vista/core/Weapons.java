package com.vinixy.vista.core;

/** Finishes for the weapons you hold and how they are inspected. All of it is only seen on your own screen. */
public final class Weapons {
    /** What can carry a finish of its own. */
    public enum Kind {
        SWORD("Sword"), AXE("Axe"), MACE("Mace"), TRIDENT("Trident"), SPEAR("Spear"), BOW("Bow"), CROSSBOW("Crossbow"),
        TOOL("Tools");

        public final String title;

        Kind(String title) {
            this.title = title;
        }
    }

    /** How many of your hands are seen when you hold a knife. */
    public enum Hands {
        NONE("None"), ONE("One"), TWO("Two");

        public final String title;

        Hands(String title) {
            this.title = title;
        }
    }

    public static final int SEEDS = 1000;
    public static final int NAME_LENGTH = 14;

    public boolean enabled = true;

    public Finish sword = Finish.EVENGLOW;
    /** What a sword looks like when you hold it. */
    public Knife knife = Knife.BUTTERFLY;
    /** Hands in gloves when you look through your eyes: around the knife, and the empty one beside it. */
    public Hands hands = Hands.TWO;
    /** The arms behind the gloves. */
    public boolean arms = true;
    public Finish axe = Finish.NONE;
    public Finish mace = Finish.NONE;
    public Finish trident = Finish.NONE;
    public Finish spear = Finish.NONE;
    public Finish bow = Finish.NONE;
    public Finish crossbow = Finish.NONE;
    /** Pickaxes, shovels and hoes. */
    public Finish tool = Finish.NONE;

    /** Moves and turns the pattern, from 0 to 999. */
    public int seed = 7;
    /** From 0, just painted, to 1, mostly rubbed off. */
    public double wear;
    /** A light that runs over the weapon as you turn. */
    public boolean shine = true;
    /** The enchantment glint stays visible on finished weapons. */
    public boolean glint;
    /** In your hand when you look at yourself from outside. */
    public boolean outside = true;
    /** In the hotbar and in your inventory. */
    public boolean icons = true;

    /** A small plate on the weapon that counts what it defeated. */
    public boolean counter;
    /** Engraved on the weapon when it is not empty. */
    public String name = "";
    private final int[] kills = new int[Kind.values().length];

    public Inspect.Style inspect = Inspect.Style.CLASSIC;
    /** How fast the inspect animation plays. */
    public double inspectSpeed = 1;
    public boolean inspectSounds = true;
    /** The name of the finish on the screen while you look at the weapon. */
    public boolean caption = true;
    /** A short flourish when you take a weapon into your hand. */
    public boolean draw = true;

    public Finish finish(Kind kind) {
        return switch (kind) {
            case SWORD -> sword;
            case AXE -> axe;
            case MACE -> mace;
            case TRIDENT -> trident;
            case SPEAR -> spear;
            case BOW -> bow;
            case CROSSBOW -> crossbow;
            case TOOL -> tool;
        };
    }

    public void finish(Kind kind, Finish finish) {
        switch (kind) {
            case SWORD -> sword = finish;
            case AXE -> axe = finish;
            case MACE -> mace = finish;
            case TRIDENT -> trident = finish;
            case SPEAR -> spear = finish;
            case BOW -> bow = finish;
            case CROSSBOW -> crossbow = finish;
            case TOOL -> tool = finish;
        }
    }

    public int kills(Kind kind) {
        return kills[kind.ordinal()];
    }

    public void kills(Kind kind, int count) {
        kills[kind.ordinal()] = Math.max(0, count);
    }

    /** The name as it fits on the plate: capital letters, digits and a few signs. */
    public String plateName() {
        String clean = name.strip().toUpperCase(java.util.Locale.ROOT).replaceAll("[^" + WeaponPlate.LETTERS + "]", "");
        return clean.length() > NAME_LENGTH ? clean.substring(0, NAME_LENGTH).strip() : clean;
    }

    public static String wearTitle(double wear) {
        return wear < 0.07 ? "Pristine" : wear < 0.2 ? "Lightly carried" : wear < 0.42 ? "Seasoned"
                : wear < 0.7 ? "Weathered"
                : "Veteran";
    }
}
