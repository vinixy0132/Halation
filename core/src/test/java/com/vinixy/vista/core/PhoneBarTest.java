package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PhoneBarTest {
    @Test
    void theBatteryDrainsAndIsChargedAgain() {
        assertEquals(100, HudElements.Compass.battery(0));
        assertEquals(73, HudElements.Compass.battery(27 * 120_000));
        int before = 100;
        for (long t = 0; t < 40_000_000; t += 24_000) {
            int now = HudElements.Compass.battery(t);
            assertTrue(now >= 15 && now <= 100, "at " + t + ": " + now);
            assertTrue(Math.abs(now - before) <= 4, "it jumps at " + t);
            before = now;
        }
    }

    @Test
    void theTimeIsShownAsInTheRegion() {
        assertTrue(HudElements.twelve(Locale.US));
        assertFalse(HudElements.twelve(Locale.UK));
        assertFalse(HudElements.twelve(Locale.GERMANY));
        LocalTime evening = LocalTime.of(23, 48);
        assertEquals("11:48", HudElements.clock(true).format(evening));
        assertEquals("23:48", HudElements.clock(false).format(evening));
    }

    @Test
    void theSignalFollowsThePing() {
        assertEquals(4, HudElements.Compass.bars(-1));
        assertEquals(4, HudElements.Compass.bars(30));
        assertEquals(1, HudElements.Compass.bars(600));
    }

    @Test
    void itCanBeSwitchedOff(@TempDir Path dir) throws IOException {
        VistaSettings s = new VistaSettings();
        assertTrue(s.phoneBar());
        s.phoneBar(false);
        s.save(dir.resolve("s.properties"));
        assertFalse(VistaSettings.load(dir.resolve("s.properties")).phoneBar());
    }

    @Test
    void theDayLeavesTheKeystrokesUnlessItWasMoved(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("old.properties");
        Files.writeString(file, "client.brand=HALATION\npvp.style=OWN\nhud.day.right=true\nhud.day.x=5\nhud.day.y=41\n"
                + "hud.memory.right=true\nhud.memory.x=30\nhud.memory.y=77\n");
        VistaSettings s = VistaSettings.load(file);
        HudElement day = s.elements.stream().filter(e -> e.id.equals("day")).findFirst().orElseThrow();
        HudElement memory = s.elements.stream().filter(e -> e.id.equals("memory")).findFirst().orElseThrow();
        assertFalse(day.fromRight);
        assertEquals(149, day.offsetY);
        assertTrue(memory.fromRight);
        assertEquals(30, memory.offsetX);
    }
}
