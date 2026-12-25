package com.vinixy.vista.core;

/** Paint jobs for held weapons. {@link FinishPaint} draws them. */
public enum Finish {
    NONE("None", Tier.EVERYDAY, 0, 0, 0, 0),
    FERNWALK("Fernwalk", Tier.EVERYDAY, 0, 0x5B6158, 0x4A3B28, 0xC9B26A),
    STUDIO_FLOOR("Studio Floor", Tier.EVERYDAY, 0, 0x9AA3B0, 0x2F3440, 0xFF4F8B),
    SUGAR_RUSH("Sugar Rush", Tier.EVERYDAY, 0, 0xE9D9C8, 0xB3202E, 0x4BC97A),
    THOUSAND_FOLDS("Thousand Folds", Tier.FINE, 0, 0xB08445, 0x3A2A24, 0xE7B65A),
    SOURDROP("Sour Drop", Tier.FINE, 0, 0x6A4A9C, 0x2B1D42, 0xB6FF3C),
    HOARFROST("Hoarfrost", Tier.FINE, 0, 0xA9C6DE, 0x2F4A6E, 0xE8FBFF),
    DUSKSTRIPE("Duskstripe", Tier.FINE, 0, 0x3A3036, 0x1F1A20, 0xFFB13B),
    PETALFALL("Petalfall", Tier.CHOICE, 0, 0xD9A65B, 0x2A1622, 0xFF9CC4),
    WIDOW_SILK("Widow Silk", Tier.CHOICE, 0, 0x59606E, 0x1C1016, 0xFF2F4E),
    TIDEBREAK("Tidebreak", Tier.CHOICE, 0, 0xD8C08A, 0x17305C, 0xF4FBFF),
    LAST_FERRY("Last Ferry", Tier.CHOICE, 0, 0xF2A65A, 0x3B1C5A, 0xFFE27A),
    KOI_GARDEN("Koi Garden", Tier.CHOICE, 0, 0xC9A05A, 0x123B45, 0xFF7A3D),
    GREEN_HEART("Green Heart", Tier.PRIZED, 0, 0xD6A33C, 0x0F3B2C, 0xFFE39A),
    GILDED_IVY("Gilded Ivy", Tier.PRIZED, 0, 0xE0B04A, 0x151C3E, 0x59B7FF),
    MENDED_BOWL("Mended Bowl", Tier.PRIZED, 0, 0xDDAE45, 0x24407E, 0x3F78D8),
    SOLDERLINE("Solderline", Tier.PRIZED, 2, 0x8FA0A8, 0x16241F, 0xFF4B3E),
    OIL_ON_WATER("Oil on Water", Tier.PRIZED, 0, 0x3C4152, 0x14141F, 0x8CF5E0),
    EVENGLOW("Evenglow", Tier.PRIZED, 0, 0x4A4560, 0x221B33, 0xFFD45A),
    WYRMHIDE("Wyrmhide", Tier.FABLED, 0, 0xD9A02F, 0x3A1420, 0xFF5A36),
    GRIDRUNNER("Gridrunner", Tier.FABLED, 2, 0x343A48, 0x14161E, 0x29F3FF),
    BAD_SIGNAL("Bad Signal", Tier.FABLED, 3, 0x3E4658, 0x12141C, 0xFF2E88),
    RUNEKEEPER("Runekeeper", Tier.FABLED, 4, 0x7B8794, 0x2C2620, 0x5CFFC8),
    STORMCELL("Stormcell", Tier.FABLED, 4, 0x6E7FA6, 0x1A2036, 0xBFE6FF),
    MAGMA_VEIN("Magma Vein", Tier.HEIRLOOM, 4, 0x4B3A38, 0x1D1414, 0xFF8A1F),
    STAR_ATLAS("Star Atlas", Tier.HEIRLOOM, 6, 0xC9B7F2, 0x1A1440, 0xFFF1B8);

    /** How special a finish is. */
    public enum Tier {
        EVERYDAY("Everyday", 0xFFA9B4C4), FINE("Fine", 0xFF5FCF8E), CHOICE("Choice", 0xFF4FA8FF),
        PRIZED("Prized", 0xFFB277FF),
        FABLED("Fabled", 0xFFFF5F8F), HEIRLOOM("Heirloom", 0xFFFFC247);

        public final String title;
        public final int color;

        Tier(String title, int color) {
            this.title = title;
            this.color = color;
        }
    }

    public final String title;
    public final Tier tier;
    /** Seconds until a moving finish starts over, 0 for one that stands still. */
    public final int loop;
    final int metal;
    final int grip;
    final int accent;

    Finish(String title, Tier tier, int loop, int metal, int grip, int accent) {
        this.title = title;
        this.tier = tier;
        this.loop = loop;
        this.metal = metal;
        this.grip = grip;
        this.accent = accent;
    }

    public boolean moves() {
        return loop > 0;
    }
}
