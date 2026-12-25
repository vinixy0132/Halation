package com.vinixy.vista.core;

import com.vinixy.vista.core.Look.Body;

/** Sky looks. Only colours and scenery change; how far you can see and how bright blocks are stays the same. */
public enum SkyPreset {
    /** The game's own sky. Its look is only used for pictures in the menu. */
    VANILLA(new Look(0x6E9DF5, 0x9CC2FF, 0xC9DFFF, 0, false, 0, Body.NONE, Scenery.HILLS, 0x5C9A4A)),
    DUSK(new Look(0x2B2A5E, 0xF0705E, 0xFFBE86, 0.5, false, 0, Body.LOW_SUN, Scenery.PEAKS, 0x4A2A52)),
    AURORA(new Look(0x050B1F, 0x0E3547, 0x2A6A78, 1, true, 0, Body.NONE, Scenery.SNOW_PEAKS, 0x12303F)),
    ROSE(new Look(0x7C8BE0, 0xF3A3D2, 0xFFDCE8, 0.12, false, 0, Body.PALE_SUN, Scenery.LONE_MOUNTAIN, 0x8C6FA8)),
    DEEP_SPACE(new Look(0x04020F, 0x2A1258, 0x6A3AA0, 1, false, 0xA24BE8, Body.RINGED_PLANET, Scenery.SPIRES,
            0x23104A)),
    MINT(new Look(0x2B8FA8, 0x8FE6D2, 0xE8FFF4, 0, false, 0, Body.SMALL_MOON, Scenery.ISLANDS, 0x2F8F86)),
    CRIMSON(new Look(0x120206, 0x6E1420, 0xD8503A, 0.4, false, 0x8E1B2B, Body.ECLIPSE, Scenery.VOLCANO, 0x1E0A10)),
    MOONLIT(new Look(0x060A22, 0x16265C, 0x4467A8, 1, false, 0x2E4FA8, Body.GREAT_MOON, Scenery.PINES, 0x0B1533)),
    INK(new Look(0x17181C, 0x4A4C54, 0x9A9CA4, 0.25, false, 0, Body.GREAT_MOON, Scenery.CITY, 0x141519)),
    /** Uses the two sky colours from the settings. */
    CUSTOM(new Look(0, 0, 0, 0.4, false, 0, Body.NONE, Scenery.NONE, 0));

    public final Look look;

    SkyPreset(Look look) {
        this.look = look;
    }
}
