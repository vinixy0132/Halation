package com.vinixy.vista.core;

import java.util.EnumSet;
import java.util.Set;

/** Clears the view in fights and dresses up hits. Nothing here tells you more than the game itself shows. */
public final class Pvp {
    /** Change it with VistaSettings.style(), which also applies it. */
    PvpStyle style = PvpStyle.OWN;
    /** Your own values while another style is on, as they would be saved. */
    String own = "";
    /** What the HUD counts. */
    public final Set<Supply> supplies = EnumSet.of(Supply.TOTEM, Supply.CRYSTAL, Supply.PEARL, Supply.GOLDEN_APPLE);
    /** How far the flames on the screen are moved down, from 0 (normal) to 0.6 (nearly out of sight). */
    public double lowFire = 0.3;
    /** Size of the totem that flies across the screen, from 0.1 to 1. */
    public double popSize = 0.4;
    /** Share of a totem's particles that are kept. */
    public int popParticles = 40;
    /** Paints those particles in the effect colour. */
    public boolean popTinted = true;
    /** A ring of light where a totem saves someone. */
    public boolean popRing = true;
    public double lowShield = 0.2;
    /** Size of a totem held in the hand. */
    public double heldTotem = 0.7;
    /** How much the camera tilts when hurt, from 0 to 1. */
    public double hurtShake = 0.4;
    /** Colour of anything that was just hit, instead of red. */
    public boolean hitTint = true;
    public int hitColor = 0xFFFF5C7A;
    public double crystalSize = 1;
    /** End crystals neither turn nor float up and down. */
    public boolean crystalStill;
    public int explosionPercent = 40;
    /** A red edge around the screen when your own health is low. */
    public boolean lowHealth = true;

    public void count(Supply supply, boolean counted) {
        if (counted) {
            supplies.add(supply);
        } else {
            supplies.remove(supply);
        }
    }

    public PvpStyle style() {
        return style;
    }
}
