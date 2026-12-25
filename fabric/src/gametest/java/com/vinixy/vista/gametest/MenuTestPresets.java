package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.ParticleSet;
import com.vinixy.vista.core.Preset;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;
import java.util.Locale;

/** Chooses presets, saves own ones, loads them and takes a change back. */
public final class MenuTestPresets extends MenuTestMouse {
    private static final int ROW = 22;

    @Override
    void use(VistaSettings s) {
        page(0);
        tab(1);
        picture("presets");
        s.weapons.knife = Knife.KARAMBIT;
        for (Preset preset : Preset.values()) {
            itemTile("Preset", preset.ordinal());
            check(s.preset() == preset && saved().preset() == preset, "clicking " + preset + " gave " + s.preset());
            picture("preset-" + preset.name().toLowerCase(Locale.ROOT));
        }
        check(s.weapons.knife == Knife.KARAMBIT, "a preset changed the knife");

        itemTile("Preset", Preset.FROST.ordinal());
        s.visuals.trail = Visuals.Trail.STARS;
        s.elements.getFirst().offsetX = 33;
        press(0, true);
        itemTile("Preset", Preset.INFERNO.ordinal());
        press(0, true);
        picture("preset-slots-ask");
        check(s.preset() == Preset.INFERNO, "asking changed something");
        press(0, false);
        check(s.visuals.trail == Visuals.Trail.STARS && s.elements.getFirst().offsetX == 33, "the slot did not load");
        picture("preset-slots-loaded");
        press(5, false);
        check(s.preset() == Preset.INFERNO, "it was not taken back, but " + s.preset());
        press(5, false);
        check(s.visuals.trail == Visuals.Trail.STARS && s.preset() == null, "taking it back twice");
        press(1, false);
        check(s.visuals.trail == Visuals.Trail.STARS, "an empty slot did something");
        press(0, true);
        s.visuals.trail = Visuals.Trail.HEARTS;
        press(0, true);
        press(0, false);
        check(s.visuals.trail == Visuals.Trail.HEARTS, "the second click did not replace the slot");

        page(5);
        tab(2);
        for (ParticleSet set : ParticleSet.values()) {
            chip("Preset", set.title);
            check(set.on(s), set + " is not on");
        }
        chip("Preset", ParticleSet.FIGHT.title);
        picture("preset-particles");
    }

    private void press(int row, boolean save) {
        int[] at = row("My presets", row * ROW, ROW);
        click(at[0] + at[2] - 9 - (save || row == 5 ? 20 : 70), at[1] + 2 + (row + 0.4) * ROW);
    }
}
