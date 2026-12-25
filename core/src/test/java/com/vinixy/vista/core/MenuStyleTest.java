package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MenuStyleTest {
    @Test
    void theFirstMenuIsTheUsualOne() {
        VistaSettings s = new VistaSettings();
        assertEquals(MenuStyle.STAGE, s.menu);
        assertTrue(s.wheel);
        assertEquals(8, s.quick().size());
    }

    @Test
    void theWheelIsNeverTooFullOrTooEmpty() {
        VistaSettings s = new VistaSettings();
        for (Quick q : Quick.values()) {
            s.quick(q, true);
        }
        assertEquals(Quick.MOST, s.quick().size());
        assertEquals(Quick.THEME, s.quick().getFirst());
        for (Quick q : Quick.values()) {
            s.quick(q, false);
        }
        assertEquals(Quick.LEAST, s.quick().size());
    }

    @Test
    void aWheelSurvivesBeingWrittenDown() {
        assertEquals(List.of(Quick.KNIFE, Quick.HUD, Quick.SKY), List.copyOf(Quick.read("KNIFE,HUD,SKY")));
        assertEquals("THEME,FULLBRIGHT,PRESETS,CAPE,MUSIC,INSPECT,PARTICLES,ZOOM", Quick.write(Quick.usual()));
        assertEquals(null, Quick.read("knife, nonsense"));
        assertFalse(Quick.read("knife, hud, nonsense, sky, sky").contains(null));
    }
}
