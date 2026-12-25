package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vinixy.vista.core.LyricStage.Place;
import com.vinixy.vista.core.LyricStage.Sign;
import com.vinixy.vista.core.LyricStage.Viewer;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LyricStageTest {
    private static final Lyrics SONG = Lyrics.lines("[00:01.00]One two three four\n[00:05.00]Five six\n[00:40.00]Seven");
    private final LyricStage stage = new LyricStage();

    private List<Sign> at(long millis, Set<Place> places, double yaw) {
        return stage.signs(SONG, millis, millis, places, new Viewer(10, 64, 10, 1.62, yaw), 1, 0xFFA06BFF, false, Ground.LEVEL,
                () -> 8, text -> text.length() * 5);
    }

    @Test
    void wordsComeOneByOne() {
        assertEquals(0, at(900, Set.of(Place.SKY), 0).size());
        assertEquals(1, at(1050, Set.of(Place.SKY), 0).size());
        assertEquals(4, at(4900, Set.of(Place.SKY), 0).size());
        assertEquals(8, at(4900, EnumSet.of(Place.SKY, Place.FLOOR), 0).size());
    }

    @Test
    void aLineStaysWhereItBeganWhileYouTurn() {
        Sign before = at(4000, Set.of(Place.SKY), 0).getFirst();
        Sign turned = at(4100, Set.of(Place.SKY), 90).getFirst();
        assertEquals(before.yaw(), turned.yaw(), 0.01);
        assertEquals(before.x(), turned.x(), 0.01);
        assertTrue(before.z() > 40 && before.y() > 8, "it is not in front of you and up: " + before);
        at(6000, Set.of(Place.SKY), 90);
        List<Sign> next = at(8000, Set.of(Place.SKY), 90);
        assertTrue(next.getLast().x() < -40, "the next one is not where you look: " + next.getLast());
    }

    @Test
    void theOldLineLeaves() {
        at(4900, Set.of(Place.AIR), 0);
        assertTrue(at(5100, Set.of(Place.AIR), 0).size() > 4);
        assertEquals(2, at(7000, Set.of(Place.AIR), 0).size());
        at(20_000, Set.of(Place.AIR), 0);
        assertEquals(0, at(22_000, Set.of(Place.AIR), 0).size());
    }

    @Test
    void wordsReadFromLeftToRight() {
        List<Sign> signs = at(4900, Set.of(Place.FLOOR), 0);
        // Looking south, the right hand side is west.
        for (int i = 1; i < signs.size(); i++) {
            Sign a = signs.get(i - 1);
            Sign b = signs.get(i);
            assertTrue(b.x() < a.x() || b.z() < a.z(), a + " and " + b);
        }
        assertEquals(-1.59, signs.getFirst().y(), 0.001);
    }

    @Test
    void theMiddleOfTheViewStaysFreeInTheAir() {
        for (long start : new long[] {4900, 7900}) {
            for (Sign s : at(start, Set.of(Place.AIR), 0)) {
                assertTrue(s.y() > 0.2, "on the crosshair: " + s);
            }
        }
    }
}
