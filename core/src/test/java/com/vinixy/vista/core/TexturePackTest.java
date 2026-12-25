package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TexturePackTest {
    @Test
    void everyModeHasPacksAndTheMostPopularOneComesFirst() {
        for (TexturePack.Mode mode : TexturePack.Mode.values()) {
            assertTrue(mode.packs().size() >= 2 && mode.packs().size() <= 3, mode + " has " + mode.packs());
            for (int i = 1; i < mode.packs().size(); i++) {
                assertTrue(mode.packs().get(i - 1).downloads >= mode.packs().get(i).downloads, mode + " is not sorted");
            }
        }
        assertEquals(TexturePack.Mode.CRYSTAL, TexturePack.Mode.of(PvpStyle.CRYSTAL));
        assertEquals(TexturePack.Mode.SWORD, TexturePack.Mode.of(PvpStyle.OWN));
    }

    @Test
    void filesAreNamedSafelyAndComeFromModrinth() {
        Set<String> names = new HashSet<>();
        for (TexturePack p : TexturePack.values()) {
            assertTrue(names.add(p.file()), p + " has the name of another one");
            assertTrue(p.file().matches("[A-Za-z0-9 +'.-]+\\.zip"), p.file());
            assertEquals("cdn.modrinth.com", p.address().getHost());
            assertEquals("https", p.address().getScheme());
            assertTrue(p.sha512.matches("[0-9a-f]{128}"), p + " cannot be checked");
        }
    }

    @Test
    void sizesAreShort() {
        assertEquals("2.4M", TexturePack.many(2_375_240));
        assertEquals("950k", TexturePack.many(950_253));
        assertEquals("585", TexturePack.many(585));
        assertEquals("71.6 MB", TexturePack.size(75_080_000));
        assertEquals("4 KB", TexturePack.size(4_300));
    }
}
