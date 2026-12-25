package com.vinixy.vista.core;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** What can lie on the quick wheel. */
public enum Quick {
    THEME("Theme"), FULLBRIGHT("Fullbright"), PRESETS("Presets"), CAPE("Cape"), MUSIC("Music"), INSPECT("Inspect"),
    PARTICLES("Particles"), ZOOM("Zoom"), SKY("Sky"), WINGS("Wings"), KNIFE("Knife"), FIGHT("PvP style"), HUD("HUD"),
    CROSSHAIR("Crosshair"), BOXES("Hitboxes"), RAINBOW("Rainbow");

    public static final int LEAST = 3;
    public static final int MOST = 10;

    public final String title;

    Quick(String title) {
        this.title = title;
    }

    static Set<Quick> usual() {
        return new LinkedHashSet<>(List.of(THEME, FULLBRIGHT, PRESETS, CAPE, MUSIC, INSPECT, PARTICLES, ZOOM));
    }

    /** Puts something on a wheel or takes it off. A wheel never gets too full or too empty. */
    static void put(Set<Quick> wheel, Quick what, boolean there) {
        if (there && wheel.size() < MOST) {
            wheel.add(what);
        } else if (!there && wheel.size() > LEAST) {
            wheel.remove(what);
        }
    }

    static String write(Set<Quick> wheel) {
        return String.join(",", wheel.stream().map(Enum::name).toList());
    }

    /** Returns null when there is no sensible wheel in the text. */
    static Set<Quick> read(String text) {
        Set<Quick> all = new LinkedHashSet<>();
        for (String word : text.toUpperCase(Locale.ROOT).split(",")) {
            for (Quick q : values()) {
                if (q.name().equals(word.strip()) && all.size() < MOST) {
                    all.add(q);
                }
            }
        }
        return all.size() < LEAST ? null : all;
    }
}
