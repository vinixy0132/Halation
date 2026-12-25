package com.vinixy.vista.core;

import java.util.Set;

/**
 * Ready setups for the whole client: world, outfit, effects, particles, view and which parts of the HUD are shown. They
 * leave weapons, crosshair, hands, controls and the places of the HUD's parts alone.
 */
public enum Preset {
    HALATION("Halation", "The full look: purple space, void wings and galaxies.", WorldTheme.VOID_GARDEN),
    COZY("Cozy", "Pink skies, petals in the air and a small HUD.", WorldTheme.BLOSSOM),
    INFERNO("Inferno", "Red skies, embers, magma suit and dragon wings.", WorldTheme.CINDER),
    FROST("Frost", "Northern lights, snow and crystal wings.", WorldTheme.NORTHLIGHT),
    SHOW_OFF("Show-off", "Rainbow everything, phoenix wings and a dragon for every kill.", WorldTheme.GOLDEN_HOUR),
    CLEAN("Clean PvP", "Normal world, clear view, no clutter. Keeps your outfit.", WorldTheme.VANILLA),
    FPS("Max FPS", "Everything that costs frames is off.", WorldTheme.VANILLA),
    CINEMATIC("Cinematic", "Moonlit world without the client's HUD. H brings it back.", WorldTheme.MOONLIT),
    PLAIN("Plain", "The game's own look. Your weapons and crosshair stay.", WorldTheme.VANILLA);

    public final String title;
    public final String hint;
    private final WorldTheme theme;

    Preset(String title, String hint, WorldTheme theme) {
        this.title = title;
        this.hint = hint;
        this.theme = theme;
    }

    boolean keepsOutfit() {
        return this == CLEAN;
    }

    /** Everything a preset decides has its first value again when this is called. */
    void apply(VistaSettings s) {
        Visuals v = s.visuals;
        Pvp p = s.pvp;
        v.themeOutfit = !keepsOutfit();
        theme.apply(s);
        v.themeOutfit = true;
        switch (this) {
            case HALATION -> v.trail = Visuals.Trail.GLOW;
            case COZY -> {
                v.trail = Visuals.Trail.PETALS;
                hud(s, "fps", "clock", "effects", "music", "armorWarning");
            }
            case INFERNO -> v.trail = Visuals.Trail.FLAMES;
            case FROST -> v.trail = Visuals.Trail.SNOW;
            case SHOW_OFF -> {
                v.rainbow = true;
                v.trail = Visuals.Trail.RAINBOW;
                v.aura = Visuals.Aura.ORBIT;
                v.jump = Visuals.JumpStyle.SHOCKWAVE;
                v.kill = KillEffect.DRAGON;
                v.killScope = Visuals.KillScope.EVERYONE;
                v.back = Visuals.BackCosmetic.PHOENIX_WINGS;
                v.cape = Visuals.Cape.NONE;
            }
            case CLEAN -> {
                v.jump = Visuals.JumpStyle.NONE;
                v.kill = KillEffect.NONE;
                p.lowFire = 0.42;
                p.hurtShake = 0.1;
                p.popSize = 0.25;
                p.heldTotem = 0.6;
                ParticleSet.FIGHT.apply(s);
                hud(s, "fps", "ping", "keystrokes", "armor", "effects", "stock", "cooldowns", "armorWarning", "smash",
                        "movement");
            }
            case FPS -> {
                nothing(s);
                ParticleSet.NONE.apply(s);
                s.performance.unfocusedFps = 10;
                hud(s, "fps", "ping", "keystrokes");
            }
            case CINEMATIC -> s.hudVisible = false;
            case PLAIN -> {
                nothing(s);
                ParticleSet.NORMAL.apply(s);
                p.lowFire = 0;
                p.lowShield = 0;
                p.hurtShake = 1;
                p.popSize = 1;
                p.heldTotem = 1;
                p.lowHealth = false;
                p.hitTint = false;
                s.outline.enabled = false;
                s.performance.unfocusedFps = 0;
                hud(s);
            }
        }
    }

    private static void nothing(VistaSettings s) {
        Visuals v = s.visuals;
        v.jump = Visuals.JumpStyle.NONE;
        v.hit = HitEffect.NONE;
        v.kill = KillEffect.NONE;
        s.pvp.popTinted = false;
        s.pvp.popRing = false;
    }

    private static void hud(VistaSettings s, String... shown) {
        Set<String> on = Set.of(shown);
        s.elements.forEach(e -> e.enabled = on.contains(e.id));
    }
}
