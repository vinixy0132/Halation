package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ShapesTest {
    @TempDir
    Path dir;

    private record Vertex(double x, double y, double z, int argb) {
    }

    private static final class Recorder implements Brush.Sink {
        final List<Vertex> vertices = new ArrayList<>();

        @Override
        public void vertex(double x, double y, double z, float u, float v, int argb) {
            assertTrue(u >= 0 && u <= 1 && v >= 0 && v <= 1);
            vertices.add(new Vertex(x, y, z, argb));
        }

        void check(double limit) {
            assertFalse(vertices.isEmpty());
            assertEquals(0, vertices.size() % 4);
            for (Vertex v : vertices) {
                assertTrue(Double.isFinite(v.x + v.y + v.z));
                assertTrue(Math.abs(v.x) <= limit && Math.abs(v.y) <= limit && Math.abs(v.z) <= limit, v.toString());
            }
        }
    }

    @Test
    void jumpingLeavesAMarkButWalkingOffAnEdgeDoesNot() {
        for (Visuals.JumpStyle style : Visuals.JumpStyle.values()) {
            Visuals v = new Visuals();
            v.jump = style;
            WorldEffects e = new WorldEffects();
            e.tick(v, 10, 64, 10, true, 0, 0);
            e.tick(v, 10, 63.9, 10, false, -0.1, 50);
            assertFalse(e.expire(50));
            e.tick(v, 10, 64, 10, true, 0, 100);
            e.tick(v, 10, 64.4, 10, false, 0.4, 150);
            assertEquals(style != Visuals.JumpStyle.NONE, e.expire(150));
            if (style != Visuals.JumpStyle.NONE) {
                Recorder r = new Recorder();
                e.draw(v, 400, false, 10, 64, 10, new double[3], new Brush(r), new Brush(r));
                r.check(4);
            }
            assertFalse(e.expire(150 + (long) (JumpEffects.SECONDS * 1000)));
        }
    }

    @Test
    void trailFollowsAndBreaksOnTeleport() {
        Visuals v = new Visuals();
        v.trail = Visuals.Trail.FLAMES;
        WorldEffects e = new WorldEffects();
        for (int i = 0; i < 10; i++) {
            e.tick(v, i * 0.3, 64, 0, true, 0, i * 50);
        }
        assertTrue(e.expire(500));
        Recorder r = new Recorder();
        e.draw(v, 500, true, 0, 64, 0, new double[3], new Brush(r), new Brush(r));
        r.check(5);
        e.tick(v, 500, 64, 0, true, 0, 550);
        assertFalse(e.expire(550));
    }

    @Test
    void ambienceStaysAroundTheCameraAnywhereInTheWorld() {
        for (Visuals.Ambience style : Visuals.Ambience.values()) {
            for (double far : new double[] {0, -3.5, 29_000_000}) {
                Recorder r = new Recorder();
                Motes.ambience(style, 123_456_789, far, 70, -far, Colors.WHITE, new Brush(r).facing(35, -20));
                if (style == Visuals.Ambience.NONE) {
                    assertTrue(r.vertices.isEmpty());
                } else {
                    r.check(13);
                }
            }
        }
    }

    @Test
    void aurasStayAroundThePlayer() {
        for (Visuals.Aura style : Visuals.Aura.values()) {
            Recorder r = new Recorder();
            Motes.aura(style, 5000, 0, 0, 0, Colors.WHITE, new Brush(r));
            if (style != Visuals.Aura.NONE) {
                r.check(3);
            }
        }
    }

    @Test
    void skyMeshesAreWholeQuads() {
        for (SkyPreset preset : SkyPreset.values()) {
            Recorder r = new Recorder();
            SkyMesh.dome(preset.look, new Brush(r));
            SkyMesh.lights(preset.look, new Brush(r));
            SkyMesh.front(preset.look, new Brush(r));
            r.check(140);
        }
    }

    @Test
    void visualsSurviveSaveAndLoad() throws Exception {
        VistaSettings s = new VistaSettings();
        s.visuals.sky = SkyPreset.AURORA;
        s.visuals.jump = Visuals.JumpStyle.STAR;
        s.visuals.head = Visuals.HeadCosmetic.CROWN;
        s.visuals.back = Visuals.BackCosmetic.VOID_WINGS;
        s.visuals.cape = Visuals.Cape.GALAXY;
        s.visuals.ownColors = false;
        s.visuals.hit = HitEffect.COMIC;
        s.visuals.kill = KillEffect.RANDOM;
        s.visuals.killScope = Visuals.KillScope.EVERYONE;
        s.visuals.trail = Visuals.Trail.SNOW;
        s.visuals.rainbow = true;
        s.visuals.ambience = Visuals.Ambience.EMBERS;
        s.visuals.aura = Visuals.Aura.SIGIL;
        s.visuals.stretch = 1.25;
        s.visuals.tail = Visuals.Tail.FOX;
        s.visuals.suit = Visuals.Suit.MAGMA;
        s.visuals.companion = Visuals.Companion.WISP;
        s.visuals.themeGrade = false;
        s.pvp.lowFire = 0.45;
        s.pvp.popParticles = 5;
        s.pvp.hitColor = 0xFF010203;
        Path file = dir.resolve("vista.properties");
        s.save(file);
        VistaSettings back = VistaSettings.load(file);
        Visuals v = back.visuals;
        assertEquals(Visuals.Tail.FOX, v.tail);
        assertEquals(Visuals.Suit.MAGMA, v.suit);
        assertEquals(Visuals.Companion.WISP, v.companion);
        assertFalse(v.themeGrade);
        assertEquals(0.45, back.pvp.lowFire);
        assertEquals(5, back.pvp.popParticles);
        assertEquals(0xFF010203, back.pvp.hitColor);
        assertEquals(SkyPreset.AURORA, v.sky);
        assertEquals(Visuals.JumpStyle.STAR, v.jump);
        assertEquals(Visuals.HeadCosmetic.CROWN, v.head);
        assertEquals(Visuals.BackCosmetic.VOID_WINGS, v.back);
        assertEquals(Visuals.Cape.GALAXY, v.cape);
        assertFalse(v.ownColors);
        assertEquals(HitEffect.COMIC, v.hit);
        assertEquals(KillEffect.RANDOM, v.kill);
        assertEquals(Visuals.KillScope.EVERYONE, v.killScope);
        assertEquals(Visuals.Trail.SNOW, v.trail);
        assertTrue(v.rainbow);
        assertEquals(Visuals.Ambience.EMBERS, v.ambience);
        assertEquals(Visuals.Aura.SIGIL, v.aura);
        assertEquals(1.25, v.stretch);
    }

    @Test
    void atlasSpritesFadeOutBeforeTheirEdges() throws Exception {
        int[] pixels = Atlas.pixels();
        // These fill their box on purpose; NOTCH is the outside of a circle.
        var full = java.util.EnumSet.of(Atlas.Sprite.SOLID, Atlas.Sprite.CAPE, Atlas.Sprite.DISC, Atlas.Sprite.FEATHER,
                Atlas.Sprite.NOTCH, Atlas.Sprite.EDGE, Atlas.Sprite.MEMBRANE, Atlas.Sprite.FUR, Atlas.Sprite.SCALES,
                Atlas.Sprite.FELT, Atlas.Sprite.PETAL, Atlas.Sprite.LEAF, Atlas.Sprite.FLAME);
        for (Atlas.Sprite s : Atlas.Sprite.values()) {
            if (full.contains(s)) {
                continue;
            }
            int strongest = 0;
            for (int i = 0; i < s.width; i++) {
                for (int row : new int[] {0, s.height - 1}) {
                    strongest = Math.max(strongest, pixels[(s.y + row) * Atlas.SIZE + s.x + i] >>> 24);
                }
            }
            assertTrue(strongest < 12, s + " is cut off with alpha " + strongest);
        }
        var image = new java.awt.image.BufferedImage(Atlas.SIZE, Atlas.SIZE, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, Atlas.SIZE, Atlas.SIZE, pixels, 0, Atlas.SIZE);
        var file = new java.io.File(System.getProperty("vista.atlas", dir.resolve("atlas.png").toString()));
        assertTrue(javax.imageio.ImageIO.write(image, "png", file));
    }

    @Test
    void rainbowIsOpaqueAndMoves() {
        assertEquals(0xFF, Colors.rainbow(0) >>> 24);
        assertNotEquals(Colors.rainbow(0), Colors.rainbow(2000));
        assertEquals(Colors.rainbow(0), Colors.rainbow(6000));
    }

    @Test
    void themesChangeEverythingAndNeverAddLight() {
        for (WorldTheme theme : WorldTheme.values()) {
            VistaSettings s = new VistaSettings();
            theme.apply(s);
            assertEquals(theme, s.visuals.theme);
            assertEquals(theme.sky, s.visuals.sky);
            assertEquals(theme == WorldTheme.VANILLA ? s.brand.accent : 0xFF000000 | theme.accent, s.theme.accent);
            if (theme != WorldTheme.VANILLA) {
                assertNotEquals(Visuals.HeadCosmetic.NONE, s.visuals.head);
                assertTrue(s.visuals.back != Visuals.BackCosmetic.NONE || s.visuals.cape != Visuals.Cape.NONE);
                assertEquals(theme.kill, s.visuals.kill);
                assertNotEquals(0xFFFFFF, theme.land.light());
            }
            s = new VistaSettings();
            s.visuals.themeOutfit = false;
            theme.apply(s);
            assertEquals(Visuals.HeadCosmetic.NONE, s.visuals.head, "keeps my own clothes");
        }
    }

    @Test
    void switchingTheClientsLook() throws Exception {
        for (Brand brand : Brand.values()) {
            VistaSettings s = new VistaSettings();
            s.menuColor = MenuColor.THEME;
            brand.apply(s);
            assertEquals(brand.accent, s.theme.accent);
            assertEquals(brand.surface, s.theme.surface());
            WorldTheme.CINDER.apply(s);
            for (Brand other : Brand.values()) {
                other.apply(s);
                assertEquals(0xFF000000 | WorldTheme.CINDER.accent, s.theme.accent, "a world theme keeps its colours");
            }
            brand.apply(s);
            WorldTheme.VANILLA.apply(s);
            assertEquals(brand.accent, s.theme.accent);
            Path file = dir.resolve(brand + ".properties");
            s.save(file);
            assertEquals(brand, VistaSettings.load(file).brand);
            long painted = java.util.Arrays.stream(brand.mascot()).filter(p -> p >>> 24 == 0xFF).count();
            assertTrue(painted > 80, brand + " has a mascot");
        }
    }

    @Test
    void settingsFromAnOlderVersionTakeTheNewColours() throws Exception {
        Path file = dir.resolve("old.properties");
        java.nio.file.Files.writeString(file, "theme.accent=\\#FFF2B155\nzoom.strength=6\n");
        VistaSettings s = VistaSettings.load(file);
        assertEquals(6, s.zoomStrength);
        assertEquals(Brand.HALATION.accent, s.theme.accent);
    }

    @Test
    void picturesForTheMenuShowSomething() {
        Wardrobe wardrobe = new Wardrobe(Atlas.pixels());
        int[] bare = wardrobe.picture(new Visuals(), Wardrobe.Shot.WHOLE, 40, 40);
        for (WorldTheme theme : WorldTheme.values()) {
            Visuals v = new Visuals();
            theme.wear(v);
            int[] worn = wardrobe.picture(v, Wardrobe.Shot.WHOLE, 40, 40);
            assertEquals(theme == WorldTheme.VANILLA, java.util.Arrays.equals(bare, worn), theme.name());
            for (int pixel : Backdrop.paint(theme.sky.look, 64, 36)) {
                assertEquals(0xFF, pixel >>> 24);
            }
        }
    }
}
