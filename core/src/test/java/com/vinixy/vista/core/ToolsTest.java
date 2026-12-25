package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ToolsTest {
    @TempDir
    Path dir;

    @Test
    void particlesGrowAndShrinkByTheirPercent() {
        Tools t = new Tools();
        for (int percent : new int[] {0, 30, 100, 250, 500}) {
            t.particles(Tools.Kind.CRITS, percent);
            double made = IntStream.range(0, 1000).map(i -> t.copies(Tools.Kind.CRITS, i / 1000.0)).sum() / 1000.0;
            assertEquals(percent / 100.0, made, 1e-9);
        }
        t.particles(Tools.Kind.CRITS, 9000);
        assertEquals(500, t.particles(Tools.Kind.CRITS));
        assertEquals(100, t.particles(Tools.Kind.SWEEP), "other kinds stay as they were");
    }

    @Test
    void freeLookStaysOffWhereItIsForbidden() {
        for (String no : List.of("hypixel.net", "mc.hypixel.net", "MC.Hypixel.NET:25565", " play.mccisland.net. ")) {
            assertFalse(ServerRules.allowsFreeLook(no), no);
        }
        for (String yes : List.of("localhost", "nothypixel.net", "hypixel.net.example.org", "10.0.0.4:25570", "")) {
            assertTrue(ServerRules.allowsFreeLook(yes), yes);
        }
        assertTrue(ServerRules.allowsFreeLook(null), "alone in a world");
    }

    @Test
    void looksAroundFromWhereThePlayerFaces() {
        FreeLook look = new FreeLook();
        assertFalse(look.key(false, false, true, 90, 10));
        assertTrue(look.key(true, false, true, 90, 10));
        look.turn(200, 0);
        assertEquals(120, look.yaw(), 1e-9);
        look.turn(0, 5000);
        assertEquals(90, look.pitch(), 1e-9);
        assertFalse(look.key(false, false, true, 90, 10));
        assertTrue(look.key(true, false, true, -40, 0));
        assertEquals(-40, look.yaw(), 1e-9, "starts over each time");
        assertFalse(look.key(true, false, false, -40, 0), "ends at once where it is forbidden");
    }

    @Test
    void freeLookCanStayOnUntilTheNextPress() {
        FreeLook look = new FreeLook();
        assertTrue(look.key(true, true, true, 0, 0));
        assertTrue(look.key(true, true, true, 0, 0));
        assertTrue(look.key(false, true, true, 0, 0));
        assertFalse(look.key(true, true, true, 0, 0));
        assertFalse(look.key(false, true, true, 0, 0));
    }

    @Test
    void aLatchedKeyStaysPressed() {
        Latch latch = new Latch();
        assertTrue(latch.press(true, true));
        assertTrue(latch.press(false, true));
        assertFalse(latch.press(true, true));
        assertTrue(latch.press(true, false), "without the lock it is a normal key");
        assertFalse(latch.press(false, false));
        latch.press(true, true);
        latch.release();
        assertFalse(latch.press(false, true));
    }

    @Test
    void everythingIsSaved() throws Exception {
        VistaSettings s = new VistaSettings();
        s.tools.fullbright = true;
        s.tools.brightness = 0.6;
        s.tools.freeLookToggle = true;
        s.tools.particles(Tools.Kind.SHARPNESS, 320);
        s.tools.boxes = Tools.Boxes.PLAYERS;
        s.tools.sprint = Tools.Sprint.ALWAYS;
        s.tools.hitSound = Tools.HitSound.PLING;
        s.tools.armorWarning = 25;
        Path file = dir.resolve("tools.properties");
        s.save(file);
        Tools t = VistaSettings.load(file).tools;
        assertTrue(t.fullbright);
        assertEquals(0.6, t.brightness);
        assertTrue(t.freeLookToggle);
        assertEquals(320, t.particles(Tools.Kind.SHARPNESS));
        assertEquals(Tools.Boxes.PLAYERS, t.boxes);
        assertEquals(Tools.Sprint.ALWAYS, t.sprint);
        assertEquals(Tools.HitSound.PLING, t.hitSound);
        assertEquals(25, t.armorWarning);
    }
}
