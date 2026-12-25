package com.vinixy.vista.core;

import java.util.List;
import java.util.Set;

/**
 * Ways of fighting. Choosing one sets the view, the particles and the parts of the HUD that matter for it. It never
 * changes looks such as themes, outfits and effects, and nothing in it plays for you.
 */
public enum PvpStyle {
    OWN("My own", "Your own mix. It is kept while you try the others."),
    SWORD("Sword", "Big crits, small sweeps, combo, reach and hit strength."),
    CRYSTAL("Crystal", "Hardly any explosion clouds, crystals that stand still, tiny pops."),
    MACE("Mace", "Fall height and smash damage, less wind and dust in your face."),
    CART("Cart", "Fuse timers, bow draw, carts and rails counted, thin explosions."),
    AXE("Axe and shield", "Low shield, cooldowns and hit strength."),
    SPEAR("Spear", "Your speed, the charge and few rocket sparks."),
    POT("Pot", "Healing potions counted and no potion bubbles in the way."),
    UHC("UHC and bow", "Bow draw, reach, very low fire and arrows counted.");

    /** The parts of the HUD that styles switch on and off. All others stay as they are. */
    static final Set<String> PARTS = Set.of("stock", "charge", "combo", "reach", "cooldowns", "armorWarning", "speed",
            "smash", "draw");

    public final String title;
    public final String hint;

    PvpStyle(String title, String hint) {
        this.title = title;
        this.hint = hint;
    }

    public PvpStyle next() {
        return values()[(ordinal() + 1) % values().length];
    }

    void apply(VistaSettings s) {
        Pvp p = s.pvp;
        Tools t = s.tools;
        if (this == OWN) {
            return;
        }
        // What helps in every fight.
        p.lowFire = 0.42;
        p.lowShield = 0.2;
        p.hurtShake = 0.2;
        p.popSize = 0.3;
        p.popParticles = 30;
        p.heldTotem = 0.7;
        p.lowHealth = true;
        p.explosionPercent = 40;
        p.crystalSize = 1;
        p.crystalStill = false;
        t.tntTimer = false;
        for (Tools.Kind kind : Tools.Kind.values()) {
            t.particles(kind, 100);
        }
        t.particles(Tools.Kind.POTIONS, 30);
        t.particles(Tools.Kind.SMOKE, 60);
        switch (this) {
            case SWORD -> {
                p.hurtShake = 0.1;
                t.particles(Tools.Kind.CRITS, 200);
                t.particles(Tools.Kind.SHARPNESS, 200);
                t.particles(Tools.Kind.SWEEP, 40);
                t.particles(Tools.Kind.DAMAGE, 50);
                hud(s, "charge", "combo", "reach", "armorWarning");
                carry(p, Supply.GOLDEN_APPLE, Supply.PEARL, Supply.TOTEM);
            }
            case CRYSTAL -> {
                p.hurtShake = 0;
                p.popSize = 0.2;
                p.popParticles = 15;
                p.heldTotem = 0.5;
                p.explosionPercent = 10;
                p.crystalSize = 0.8;
                p.crystalStill = true;
                t.particles(Tools.Kind.SMOKE, 20);
                t.particles(Tools.Kind.BLOCKS, 40);
                hud(s, "cooldowns", "armorWarning");
                carry(p, Supply.TOTEM, Supply.CRYSTAL, Supply.OBSIDIAN, Supply.ANCHOR, Supply.GLOWSTONE, Supply.PEARL,
                        Supply.GOLDEN_APPLE);
            }
            case MACE -> {
                p.hurtShake = 0.1;
                p.popSize = 0.25;
                t.particles(Tools.Kind.WIND, 30);
                t.particles(Tools.Kind.DUST, 40);
                t.particles(Tools.Kind.ROCKETS, 30);
                hud(s, "smash", "charge", "cooldowns", "armorWarning");
                carry(p, Supply.WIND_CHARGE, Supply.TOTEM, Supply.PEARL, Supply.GOLDEN_APPLE, Supply.ROCKET);
            }
            case CART -> {
                p.hurtShake = 0.1;
                p.explosionPercent = 15;
                t.tntTimer = true;
                t.particles(Tools.Kind.SMOKE, 30);
                t.particles(Tools.Kind.BLOCKS, 50);
                hud(s, "draw", "cooldowns", "armorWarning");
                carry(p, Supply.TNT_CART, Supply.RAIL, Supply.ARROW, Supply.TOTEM, Supply.PEARL, Supply.GOLDEN_APPLE,
                        Supply.COBWEB);
            }
            case AXE -> {
                p.lowShield = 0.35;
                t.particles(Tools.Kind.CRITS, 200);
                t.particles(Tools.Kind.SHARPNESS, 150);
                hud(s, "charge", "cooldowns", "combo", "reach", "armorWarning");
                carry(p, Supply.GOLDEN_APPLE, Supply.ARROW, Supply.PEARL, Supply.TOTEM);
            }
            case SPEAR -> {
                p.hurtShake = 0.1;
                t.particles(Tools.Kind.WIND, 50);
                t.particles(Tools.Kind.ROCKETS, 30);
                hud(s, "speed", "charge", "reach", "cooldowns", "armorWarning");
                carry(p, Supply.ROCKET, Supply.WIND_CHARGE, Supply.TOTEM, Supply.PEARL, Supply.GOLDEN_APPLE);
            }
            case POT -> {
                p.hurtShake = 0.1;
                t.particles(Tools.Kind.POTIONS, 10);
                t.particles(Tools.Kind.CRITS, 150);
                t.particles(Tools.Kind.SHARPNESS, 150);
                hud(s, "charge", "combo", "cooldowns", "armorWarning");
                carry(p, Supply.HEALING, Supply.TOTEM, Supply.PEARL, Supply.GOLDEN_APPLE, Supply.XP_BOTTLE);
            }
            case UHC -> {
                p.lowFire = 0.54;
                p.lowShield = 0.3;
                hud(s, "draw", "charge", "reach", "cooldowns", "armorWarning");
                carry(p, Supply.GOLDEN_APPLE, Supply.ARROW, Supply.COBWEB, Supply.PEARL);
            }
            default -> throw new AssertionError(this);
        }
    }

    private static void carry(Pvp p, Supply... counted) {
        p.supplies.clear();
        p.supplies.addAll(List.of(counted));
    }

    private static void hud(VistaSettings s, String... shown) {
        Set<String> on = Set.of(shown);
        for (HudElement e : s.elements) {
            if (PARTS.contains(e.id)) {
                e.enabled = e.id.equals("stock") || on.contains(e.id);
            }
        }
    }
}
