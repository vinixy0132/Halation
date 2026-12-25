package com.vinixy.vista.core;

/** Things to carry into a fight that can be counted on the HUD, in the order they are shown. */
public enum Supply {
    TOTEM("Totems"), CRYSTAL("End crystals"), PEARL("Ender pearls"), GOLDEN_APPLE("Golden apples"), OBSIDIAN("Obsidian"),
    ANCHOR("Respawn anchors"), GLOWSTONE("Glowstone"), WIND_CHARGE("Wind charges"), ROCKET("Rockets"),
    TNT_CART("TNT carts"), RAIL("Rails"), ARROW("Arrows"), HEALING("Healing potions"), XP_BOTTLE("XP bottles"),
    COBWEB("Cobwebs");

    public final String title;

    Supply(String title) {
        this.title = title;
    }
}
