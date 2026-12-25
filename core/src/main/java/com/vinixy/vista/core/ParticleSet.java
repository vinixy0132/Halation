package com.vinixy.vista.core;

import com.vinixy.vista.core.Tools.Kind;
import java.util.EnumSet;
import java.util.Set;

/** Ready amounts for all of the game's particles at once. */
public enum ParticleSet {
    NORMAL("Normal"), FEWER("Fewer"), FIGHT("PvP"), NONE("None");

    public final String title;

    ParticleSet(String title) {
        this.title = title;
    }

    public void apply(VistaSettings s) {
        boolean fewer = this == FEWER;
        for (Kind kind : Kind.values()) {
            s.tools.particles(kind, fewer ? 40 : 100);
        }
        s.pvp.explosionPercent = fewer ? 30 : 100;
        s.pvp.popParticles = fewer ? 30 : 100;
        s.tools.removeAll(this == NONE);
        if (this == FIGHT) {
            // More of what tells you about a hit, and nothing in the way of the next one.
            s.tools.particles(Kind.CRITS, 150);
            s.tools.particles(Kind.SHARPNESS, 150);
            s.tools.particles(Kind.SWEEP, 40);
            s.tools.particles(Kind.POTIONS, 20);
            s.tools.particles(Kind.WIND, 30);
            s.tools.particles(Kind.DUST, 30);
            s.tools.particles(Kind.ROCKETS, 30);
            s.tools.particles(Kind.BLOCKS, 40);
            s.pvp.popParticles = 20;
            for (Clutter c : removed()) {
                s.tools.remove(c, true);
            }
        }
    }

    private static Set<Clutter> removed() {
        return EnumSet.of(Clutter.EXPLOSIONS, Clutter.SMOKE, Clutter.DEATHS, Clutter.CRUMBS, Clutter.WATER, Clutter.PORTALS);
    }

    /** Whether everything is exactly as this one sets it. */
    public boolean on(VistaSettings s) {
        VistaSettings wanted = new VistaSettings();
        apply(wanted);
        for (Kind kind : Kind.values()) {
            // The amount of something removed makes no difference.
            if (s.tools.shown(kind) != wanted.tools.shown(kind)) {
                return false;
            }
        }
        for (Clutter c : Clutter.values()) {
            if (c.kind == null && s.tools.removed(c) != wanted.tools.removed(c)) {
                return false;
            }
        }
        return s.explosions() == wanted.explosions() && s.totemSparks() == wanted.totemSparks();
    }
}
