package com.vinixy.vista.core;

import java.util.List;

/** Finds the painter of a kill effect. */
public final class KillEffects {
    private KillEffects() {
    }

    static void draw(KillEffect effect, Scene s, double t) {
        if (effect.ordinal() >= KillEffect.LIGHT_PILLAR.ordinal()) {
            NewKills.draw(effect, s, t);
        } else {
            ClassicKills.draw(effect, s, t);
        }
    }

    public static List<Cue> cues(KillEffect effect) {
        return effect.ordinal() >= KillEffect.LIGHT_PILLAR.ordinal() ? NewKills.cues(effect) : ClassicKills.cues(effect);
    }
}
