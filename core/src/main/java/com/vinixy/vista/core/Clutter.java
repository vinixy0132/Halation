package com.vinixy.vista.core;

import com.vinixy.vista.core.Tools.Kind;

/** Things flying around that can be removed completely. Those with a kind can also be thinned out. */
public enum Clutter {
    EXPLOSIONS("Explosions", null),
    TOTEMS("Totem sparks", null),
    CRITS("Crits", Kind.CRITS),
    SHARPNESS("Sharpness", Kind.SHARPNESS),
    SWEEP("Sweeps", Kind.SWEEP),
    DAMAGE("Damage hearts", Kind.DAMAGE),
    POTIONS("Potions", Kind.POTIONS),
    SMOKE("Smoke", Kind.SMOKE),
    FLAMES("Flames", null),
    BLOCKS("Broken blocks", Kind.BLOCKS),
    WIND("Wind bursts", Kind.WIND),
    DUST("Mace dust", Kind.DUST),
    ROCKETS("Rocket sparks", Kind.ROCKETS),
    DEATHS("Death puffs", null),
    PORTALS("Pearls and portals", null),
    CRUMBS("Food crumbs", null),
    WATER("Water drops", null),
    OTHERS("All the rest", null);

    public final String title;
    /** Its amount in the settings, or null. */
    public final Kind kind;

    Clutter(String title, Kind kind) {
        this.title = title;
        this.kind = kind;
    }

    public static Clutter of(Kind kind) {
        for (Clutter c : values()) {
            if (c.kind == kind) {
                return c;
            }
        }
        throw new AssertionError(kind);
    }
}
