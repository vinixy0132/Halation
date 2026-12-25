package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vinixy.vista.core.HudDodge.Box;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HudDodgeTest {
    private static List<HudElement> some(int count) {
        return new ArrayList<>(HudElements.defaults().subList(0, count));
    }

    /** Screens as small as the game allows and larger, with a short, a long and an open chat. */
    @ParameterizedTest
    @CsvSource({"427,240,9", "427,240,81", "480,270,81", "640,360,81", "640,360,180", "960,540,180"})
    void nothingCoversTheChat(int width, int height, int tall) {
        for (int rows = 1; rows <= 6; rows++) {
            for (boolean open : new boolean[] {false, true}) {
                HudDodge dodge = new HudDodge();
                Box chat = new Box(0, height - 40 - tall, 332, open ? tall + 40 : tall);
                int list = rows * 13 + 4;
                List<Box> boxes = new ArrayList<>(List.of(new Box(5, 5, 40, 15), new Box(5, 41, 80, 15),
                        new Box(5, height - 5 - list, 90, list)));
                dodge.chat(chat, 1000);
                dodge.move(some(3), boxes, width, height);
                Box moved = boxes.get(2);
                boolean room = height - 40 - tall > 60 + list || width - 332 > 98;
                assertTrue(!room || !moved.hits(chat, 0), rows + " rows cover the chat at " + moved);
                assertFalse(moved.hits(boxes.get(0), 0) || moved.hits(boxes.get(1), 0), "parts cover each other");
            }
        }
    }

    @Test
    void glidesAsideAndComesBack() {
        HudDodge dodge = new HudDodge();
        Box home = new Box(5, 300, 90, 55);
        List<HudElement> one = some(1);
        dodge.chat(null, 1000);
        dodge.move(one, new ArrayList<>(List.of(home)), 640, 360);
        int last = home.y();
        for (int t = 1016; t < 2000; t += 16) {
            List<Box> boxes = new ArrayList<>(List.of(home));
            dodge.chat(new Box(0, 240, 332, 80), t);
            dodge.move(one, boxes, 640, 360);
            assertTrue(boxes.get(0).y() <= last && last - boxes.get(0).y() < 40, "no jump");
            last = boxes.get(0).y();
        }
        assertEquals(240 - 4 - 55, last);
        List<Box> boxes = new ArrayList<>(List.of(home));
        for (int t = 2000; t < 3500; t += 16) {
            boxes = new ArrayList<>(List.of(home));
            dodge.chat(null, t);
            dodge.move(one, boxes, 640, 360);
        }
        assertEquals(home, boxes.get(0));
    }
}
