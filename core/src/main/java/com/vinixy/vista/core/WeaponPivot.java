package com.vinixy.vista.core;

import com.vinixy.vista.core.Weapons.Kind;

/** Where the hand holds a weapon, seen from the place at which the game draws the item of the right hand. */
public final class WeaponPivot {
    private WeaponPivot() {
    }

    /** x, y and z in blocks. */
    public static double[] of(Kind kind) {
        return switch (kind) {
            case SWORD -> new double[] {0.07, 0.03, 0};
            case AXE, TOOL -> new double[] {0.07, 0.1, 0.02};
            case MACE -> new double[] {0, 0.06, 0};
            case TRIDENT -> new double[] {0.05, 0.25, 0.05};
            case SPEAR -> new double[] {0.17, 0.12, 0};
            case BOW -> new double[] {0.07, 0.24, 0.03};
            case CROSSBOW -> new double[] {0.07, 0.17, 0};
        };
    }
}
