package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PresetTest {
    private static String saved(VistaSettings s, Path dir) throws IOException {
        Path file = dir.resolve("compare.properties");
        s.save(file);
        return String.join("\n", Files.readAllLines(file).stream().filter(l -> !l.startsWith("#") && !l.startsWith("pvp.own"))
                .sorted().toList());
    }

    @Test
    void theSamePresetGivesTheSameWhateverWasOnBefore(@TempDir Path dir) throws IOException {
        for (Preset preset : Preset.values()) {
            VistaSettings direct = new VistaSettings();
            direct.preset(preset);
            for (Preset before : Preset.values()) {
                if (preset.keepsOutfit()) {
                    continue;
                }
                VistaSettings s = new VistaSettings();
                s.preset(before);
                s.style(PvpStyle.CRYSTAL);
                s.preset(preset);
                assertSame(preset == Preset.PLAIN ? PvpStyle.OWN : PvpStyle.CRYSTAL, s.pvp.style());
                assertSame(preset, s.preset());
                s.style(PvpStyle.OWN);
                assertSame(preset, s.preset());
                assertEquals(saved(direct, dir), saved(s, dir), before + " then " + preset);
            }
        }
    }

    @Test
    void whatIsYoursStays() {
        VistaSettings s = new VistaSettings();
        s.weapons.knife = Knife.KARAMBIT;
        s.crosshair.length = 9;
        s.brand = Brand.EMBERFOX;
        s.elements.getFirst().offsetX = 77;
        s.visuals.back = Visuals.BackCosmetic.PHOENIX_WINGS;
        s.visuals.aura = Visuals.Aura.SIGIL;
        s.preset(Preset.CLEAN);
        assertSame(Visuals.BackCosmetic.PHOENIX_WINGS, s.visuals.back);
        assertSame(Visuals.Aura.SIGIL, s.visuals.aura);
        s.preset(Preset.PLAIN);
        assertSame(Visuals.BackCosmetic.NONE, s.visuals.back);
        assertSame(Knife.KARAMBIT, s.weapons.knife);
        assertSame(Brand.EMBERFOX, s.brand);
        assertEquals(9, s.crosshair.length);
        assertEquals(77, s.elements.getFirst().offsetX);
        assertTrue(s.elements.stream().noneMatch(e -> e.enabled));
    }

    @Test
    void aPresetIsOnUntilYouChangeSomething(@TempDir Path dir) throws IOException {
        VistaSettings s = new VistaSettings();
        assertNull(s.preset());
        for (Preset preset : Preset.values()) {
            s.preset(preset);
            assertSame(preset, s.preset());
            s.save(dir.resolve("s.properties"));
            assertSame(preset, VistaSettings.load(dir.resolve("s.properties")).preset());
        }
        s.crosshair.length = 3;
        assertSame(Preset.PLAIN, s.preset());
        s.visuals.trail = Visuals.Trail.STARS;
        assertNull(s.preset());
    }

    @Test
    void aSavedSetupComesBackButKillsAreKept(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("1.properties");
        VistaSettings s = new VistaSettings();
        assertFalse(s.restore(file));
        s.preset(Preset.FROST);
        s.elements.getFirst().offsetX = 50;
        s.weapons.kills(Weapons.Kind.SWORD, 3);
        s.save(file);
        s.preset(Preset.FPS);
        s.elements.getFirst().offsetX = 5;
        s.weapons.kills(Weapons.Kind.SWORD, 8);
        assertTrue(s.restore(file));
        assertSame(Preset.FROST, s.preset());
        assertEquals(50, s.elements.getFirst().offsetX);
        assertEquals(8, s.weapons.kills(Weapons.Kind.SWORD));
        Files.writeString(file, "nonsense");
        assertFalse(s.restore(file));
        assertSame(Preset.FROST, s.preset());
    }

    @Test
    void particleSetsKnowWhenTheyAreOn() {
        for (ParticleSet set : ParticleSet.values()) {
            VistaSettings s = new VistaSettings();
            set.apply(s);
            for (ParticleSet other : ParticleSet.values()) {
                assertEquals(set == other, other.on(s));
            }
        }
        VistaSettings s = new VistaSettings();
        ParticleSet.NONE.apply(s);
        assertEquals(0, s.explosions() + s.totemSparks());
    }

    @Test
    void onlyThePlayerTurnsTheRedEdgeOn(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("vista.properties");
        Path setup = folder.resolve("1.properties");
        new VistaSettings().save(setup);
        for (boolean wanted : new boolean[] {false, true}) {
            VistaSettings s = new VistaSettings();
            s.pvp.lowHealth = wanted;
            for (Preset preset : Preset.values()) {
                s.preset(preset);
                assertEquals(wanted, s.pvp.lowHealth, preset.name());
                assertSame(preset, s.preset());
            }
            for (PvpStyle style : PvpStyle.values()) {
                s.style(style);
                assertEquals(wanted, s.pvp.lowHealth, style.name());
            }
            s.style(PvpStyle.OWN);
            assertEquals(wanted, s.pvp.lowHealth);
            s.restore(setup);
            assertEquals(wanted, s.pvp.lowHealth);
            s.save(file);
            assertEquals(wanted, VistaSettings.load(file).pvp.lowHealth);
        }
    }

    @Test
    void theStateChangesWithEverySetting() {
        VistaSettings s = new VistaSettings();
        int before = s.state();
        assertEquals(before, new VistaSettings().state());
        s.pvp.lowHealth = false;
        assertNotEquals(before, s.state());
    }
}
