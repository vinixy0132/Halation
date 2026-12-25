package com.vinixy.vista.core;

import com.vinixy.vista.core.Visuals.Ambience;
import com.vinixy.vista.core.Visuals.Aura;
import com.vinixy.vista.core.Visuals.BackCosmetic;
import com.vinixy.vista.core.Visuals.Cape;
import com.vinixy.vista.core.Visuals.Companion;
import com.vinixy.vista.core.Visuals.HeadCosmetic;
import com.vinixy.vista.core.Visuals.JumpStyle;
import com.vinixy.vista.core.Visuals.Suit;
import com.vinixy.vista.core.Visuals.Tail;

/**
 * One choice that changes the whole game: sky, land, water, light, air, effects, interface and outfit. Light colours
 * never have a part above the game's own, so a theme can not make dark places easier to see.
 */
public enum WorldTheme {
    VANILLA(SkyPreset.VANILLA, new Land(0, 0, 0, 0xFFFFFF), 0xA06BFF, 0x180B33, Ambience.NONE, JumpStyle.RING,
            HitEffect.SPARKS, KillEffect.SOULS, new Outfit(HeadCosmetic.NONE, BackCosmetic.NONE, Cape.NONE, Tail.NONE,
            Suit.NONE, Companion.NONE, Aura.NONE, true)),
    GOLDEN_HOUR(SkyPreset.DUSK, new Land(0xE8B84E, 0xF0803A, 0xC46A6E, 0xFFDDBB), 0xFFB45E, 0x211519, Ambience.LEAVES,
            JumpStyle.RING, HitEffect.COINS, KillEffect.LIGHT_PILLAR, new Outfit(HeadCosmetic.FOX_EARS, BackCosmetic.NONE,
            Cape.SUNRISE, Tail.FOX, Suit.NONE, Companion.WISP, Aura.NONE, true)),
    NORTHLIGHT(SkyPreset.AURORA, new Land(0xDDEFF6, 0xBFE3EE, 0x2FA3C4, 0xCFE6FF), 0x7BE6E8, 0x0D1A22, Ambience.SNOW,
            JumpStyle.SNOW, HitEffect.SNOW, KillEffect.FROST, new Outfit(HeadCosmetic.SHARD_CROWN, BackCosmetic.CRYSTAL_WINGS,
            Cape.NONE, Tail.NONE, Suit.FROST, Companion.CRYSTAL, Aura.NONE, true)),
    BLOSSOM(SkyPreset.ROSE, new Land(0xF7A9CB, 0xFF9CCB, 0x8FC4FF, 0xFFE3F0), 0xFF9CCB, 0x23161F, Ambience.PETALS,
            JumpStyle.PETALS, HitEffect.PETALS, KillEffect.CHERRY_BLOSSOM, new Outfit(HeadCosmetic.FLOWER_CROWN,
            BackCosmetic.BUTTERFLY_WINGS, Cape.NONE, Tail.NONE, Suit.NONE, Companion.NONE, Aura.PETALS, false)),
    VOID_GARDEN(SkyPreset.DEEP_SPACE, new Land(0x8C5CF0, 0xC45CFF, 0x5B34E0, 0xC9B6FF), 0xBE9BFF, 0x150F24,
            Ambience.STARDUST, JumpStyle.RUNES, HitEffect.VOID, KillEffect.GALAXY, new Outfit(HeadCosmetic.HALO,
            BackCosmetic.VOID_WINGS, Cape.NONE, Tail.NONE, Suit.STARLIGHT, Companion.PLANET, Aura.ORBIT, true)),
    CINDER(SkyPreset.CRIMSON, new Land(0x7A4640, 0xD9482E, 0x7E2433, 0xFFB9A6), 0xFF7048, 0x1E1012, Ambience.EMBERS,
            JumpStyle.FLAMES, HitEffect.FLAMES, KillEffect.INFERNO, new Outfit(HeadCosmetic.HORNS, BackCosmetic.DRAGON_WINGS,
            Cape.NONE, Tail.DRAGON, Suit.MAGMA, Companion.MINI_DRAGON, Aura.FLAMES, true)),
    LAGOON(SkyPreset.MINT, new Land(0x55E0A6, 0x3FD0B4, 0x35E6E0, 0xE0FFF6), 0x66E8CC, 0x0E1C1E, Ambience.FIREFLIES,
            JumpStyle.DOUBLE_RING, HitEffect.STARS, KillEffect.BUTTERFLIES, new Outfit(HeadCosmetic.BRIM_HAT,
            BackCosmetic.NONE, Cape.OCEAN, Tail.NONE, Suit.NONE, Companion.WISP, Aura.RISING, true)),
    MOONLIT(SkyPreset.MOONLIT, new Land(0x4F7FA6, 0x44639E, 0x2A4FB8, 0xB9CBFF), 0x9DB8FF, 0x0E1426, Ambience.FIREFLIES,
            JumpStyle.STAR, HitEffect.SOULS, KillEffect.SOUL_HARVEST, new Outfit(HeadCosmetic.WITCH_HAT, BackCosmetic.NONE,
            Cape.MOON, Tail.CAT, Suit.NONE, Companion.GHOST, Aura.SIGIL, true)),
    NOIR(SkyPreset.INK, new Land(0x9B9DA3, 0x7E8087, 0x4B4E57, 0xE4E6EC), 0xE8E6E1, 0x141518, Ambience.NONE,
            JumpStyle.PIXELS, HitEffect.INK, KillEffect.SWORD_RAIN, new Outfit(HeadCosmetic.KITSUNE_MASK,
            BackCosmetic.KATANAS, Cape.SWORDS, Tail.NONE, Suit.NONE, Companion.NONE, Aura.NONE, true));

    /** Colours of growing things and water, and the colour that light is filtered through. */
    public record Land(int grass, int leaves, int water, int light) {
    }

    /** own means every piece keeps its designed colours; otherwise they take the theme's accent. */
    record Outfit(HeadCosmetic head, BackCosmetic back, Cape cape, Tail tail, Suit suit, Companion companion, Aura aura,
                  boolean own) {
    }

    public final SkyPreset sky;
    public final Land land;
    public final int accent;
    public final int surface;
    final Ambience ambience;
    final JumpStyle jump;
    final HitEffect hit;
    final KillEffect kill;
    final Outfit outfit;

    WorldTheme(SkyPreset sky, Land land, int accent, int surface, Ambience ambience, JumpStyle jump,
               HitEffect hit, KillEffect kill, Outfit outfit) {
        this.sky = sky;
        this.land = land;
        this.accent = accent;
        this.surface = surface;
        this.ambience = ambience;
        this.jump = jump;
        this.hit = hit;
        this.kill = kill;
        this.outfit = outfit;
    }

    public Ambience ambience() {
        return ambience;
    }

    /** Sets everything the theme decides. Each part can be changed afterwards. */
    public void apply(VistaSettings s) {
        Visuals v = s.visuals;
        v.theme = this;
        v.sky = sky;
        v.ambience = ambience;
        v.jump = jump;
        v.hit = hit;
        v.kill = kill;
        v.effectColor = 0xFF000000 | accent;
        v.rainbow = false;
        s.theme.accent = 0xFF000000 | accent;
        s.theme.panel = 0xB4000000 | surface;
        s.outline.color = 0xFF000000 | accent;
        if (v.themeOutfit) {
            wear(v);
        }
        if (this == VANILLA) {
            s.brand.color(s);
        }
    }

    public void wear(Visuals v) {
        v.head = outfit.head;
        v.back = outfit.back;
        v.cape = outfit.cape;
        v.tail = outfit.tail;
        v.suit = outfit.suit;
        v.companion = outfit.companion;
        v.aura = outfit.aura;
        v.ownColors = outfit.own;
        v.cosmeticColor = 0xFF000000 | accent;
    }
}
