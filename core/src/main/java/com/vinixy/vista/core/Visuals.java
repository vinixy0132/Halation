package com.vinixy.vista.core;

/** Themes, sky, world effects and cosmetics. Everything here is drawn on this computer only. */
public final class Visuals {
    public enum JumpStyle { NONE, RING, DOUBLE_RING, SQUARE, STAR, SHOCKWAVE, PETALS, FLAMES, SNOW, RUNES, PIXELS }

    public enum Trail { NONE, GLOW, FLAMES, PETALS, STARS, PIXELS, HEARTS, SNOW, RAINBOW }

    /** Whose falls get a kill effect. */
    public enum KillScope { MINE, EVERYONE }

    public enum Ambience { NONE, FIREFLIES, EMBERS, STARDUST, PETALS, SNOW, LEAVES }

    public enum Aura { NONE, ORBIT, RISING, SIGIL, PETALS, FLAMES }

    public enum HeadCosmetic {
        NONE,
        AZURE_DRAGON, KOI_HEADBAND, BLUE_STEEL, LIQUID_BLUE, STORM_HEADBAND, NIGHT_BLOSSOM, FOXFIRE, KINTSUGI, MOON_TIDE, INK_STROKE, BLACK_HEADBAND, WHITE_HEADBAND, BLACK_PAISLEY,
        PIXEL_VISOR, CAT_HEADSET, RIFT_HORNS,
        HALO, CROWN, BRIM_HAT, WITCH_HAT, HORNS, FOX_EARS, SHARD_CROWN, FLOWER_CROWN, BUNNY_EARS, SANTA_HAT,
        HEADPHONES, KITSUNE_MASK,
        TOP_HAT, FEDORA, RONIN_HAT, SUN_HEADBAND, IRON_HEADBAND, SAMURAI_HELMET, COWBOY_HAT, PIRATE_HAT,
        ECLIPSE_HALO, ONI_MASK, BANDANA, THIN_HALO
    }

    public enum BackCosmetic {
        NONE,
        ANGEL_WINGS, RAVEN_WINGS, DEVIL_WINGS, BONE_WINGS, ASTRAL_WINGS, EMBER_WINGS, SOUL_LANTERN,
        SLIM_WINGS, SMALL_WINGS, EDGE_WINGS, DEMON_WINGS, LINE_WINGS, PIXEL_WINGS,
        FEATHER_WINGS, DRAGON_WINGS, CRYSTAL_WINGS, BUTTERFLY_WINGS, PHOENIX_WINGS, MECHA_WINGS, VOID_WINGS, KATANAS,
        SERAPH_WINGS, MOTH_WINGS, BAT_WINGS, SCYTHE, BLADE_WINGS
    }

    public enum Cape {
        NONE,
        INK_GATE, SPIDER_LILY, CHROME, GLITCH, RIFT,
        BLACK, WHITE, RED_FADE, ICE_FADE, PURPLE_FADE, SLASH, SPLIT, OUTLINE, CARBON, BOLT, CRESCENT, CHEVRON, DARK_CAMO, LONE_BLADE,
        GLITTER, SYNTHWAVE, MIDNIGHT, WAVE, SAKURA, EMBER, PINES, ROSE, NEON_HEART, BUTTERFLY, ECLIPSE,
        BLACK_CAT, GHOST, SKYLINE, CLOUDS,
        SUNRISE, GALAXY, FLAME, OCEAN, BLOSSOM, AURORA, MOON, DRAGON, SKULL, SWORDS, HEARTS, CIRCUIT, STORM, RUNES,
        ROYAL, CHECKER, STRIPES,
        HALATION, REAPER, DUSKWING, KOI, EMBERFOX, GLOWTIDE, MOONMOTH, EVENT_HORIZON,
        /** The player's own picture. */
        MY_PICTURE
    }

    public enum Tail { NONE, FOX, CAT, DRAGON, KITSUNE }

    /** Covers the whole player. */
    public enum Suit { NONE, STARLIGHT, MAGMA, FROST, RUNES, KINTSUGI }

    /** Hangs around the neck. */
    public enum Neck { NONE, GOLD_CHAIN }

    /** Around both feet. */
    public enum Feet { NONE, FIRE_STEPS, SOUL_STEPS }

    /** Floats next to the player's shoulder. */
    public enum Companion { NONE, BALLOON, WISP, PLANET, CRYSTAL, GHOST, MINI_DRAGON, SPIRIT_KOI }

    public WorldTheme theme = WorldTheme.VANILLA;
    /** Parts of a theme that can be turned off one by one. */
    public boolean themeLand = true;
    public boolean themeLight = true;
    public boolean themeGrade = true;
    public boolean themeMenus = true;
    public boolean themeFont = true;
    /** Whether choosing a theme also puts on its cosmetics. */
    public boolean themeOutfit = true;

    public SkyPreset sky = SkyPreset.VANILLA;
    public int skyTop = 0xFF5B8CFF;
    public int skyHorizon = 0xFFFF8AC6;

    public JumpStyle jump = JumpStyle.RING;
    public HitEffect hit = HitEffect.SPARKS;
    public KillEffect kill = KillEffect.SOULS;
    public KillScope killScope = KillScope.MINE;
    public boolean effectSounds = true;
    public Trail trail = Trail.NONE;
    public Ambience ambience = Ambience.NONE;
    public Aura aura = Aura.NONE;
    public int effectColor = 0xFFA06BFF;
    /** Cycles effects and cosmetics through every hue instead of using their colours. */
    public boolean rainbow;

    public HeadCosmetic head = HeadCosmetic.NONE;
    public BackCosmetic back = BackCosmetic.NONE;
    public Cape cape = Cape.NONE;
    /** The player's own picture for a cape, or null. It is read from a file and not saved with the settings. */
    public CapePicture picture;
    /** Whether capes wave in the wind while the player stands still. */
    public boolean wavyCape = true;
    public Tail tail = Tail.NONE;
    public Suit suit = Suit.NONE;
    public Companion companion = Companion.NONE;
    public Neck neck = Neck.NONE;
    public Feet feet = Feet.NONE;
    /** Pieces keep the colours they were designed with. Otherwise their main part takes cosmeticColor. */
    public boolean ownColors = true;
    public int cosmeticColor = 0xFFA06BFF;

    /** How much wider things look, from 1 to 2. Below 1 would show more to the sides than the game allows. */
    public double stretch = 1;

    /** The sky as it is drawn now, with the player's own colours filled in. */
    public Look look() {
        if (sky != SkyPreset.CUSTOM) {
            return sky.look;
        }
        return new Look(skyTop & 0xFFFFFF, Colors.mix(skyTop, skyHorizon, 0.6) & 0xFFFFFF, skyHorizon & 0xFFFFFF,
                sky.look.stars(), false, 0, Look.Body.NONE, Scenery.NONE, 0);
    }

    public int effectColor(long millis) {
        return rainbow ? Colors.rainbow(millis) : effectColor;
    }

    public int cosmeticColor(long millis) {
        return rainbow ? Colors.rainbow(millis) : cosmeticColor;
    }
}
