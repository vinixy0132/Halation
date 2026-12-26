package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DioramaTest {
    private static final int WIDTH = 160;
    private static final int HEIGHT = 90;
    private static final Look DAY = SkyPreset.DUSK.look;

    private static Map<String, Diorama.Tile> tiles() {
        Map<String, Diorama.Tile> all = new HashMap<>();
        int color = 0x305070;
        for (String name : Diorama.TILES) {
            int[] pixels = new int[256];
            Arrays.fill(pixels, 0xFF000000 | (color += 0x0B0D11) & 0xFFFFFF);
            all.put(name, new Diorama.Tile(16, pixels));
        }
        return all;
    }

    @ParameterizedTest
    @EnumSource(SkyPreset.class)
    void noPixelIsLeftOut(SkyPreset sky) {
        for (Diorama.Shot shot : Diorama.Shot.values()) {
            for (Map<String, Diorama.Tile> tiles : Arrays.asList(tiles(), Map.<String, Diorama.Tile>of())) {
                int[] picture = Diorama.paint(sky.look, shot, tiles, WIDTH, HEIGHT, 1);
                assertEquals(WIDTH * HEIGHT, picture.length);
                assertTrue(Arrays.stream(picture).allMatch(c -> c >>> 24 == 255), "the menu shines through");
                assertTrue(Arrays.stream(picture).distinct().count() > 50, "there is hardly anything to see");
            }
        }
    }

    @Test
    void theSamePictureComesOutEveryTime() {
        assertArrayEquals(Diorama.paint(DAY, Diorama.Shot.VALLEY, tiles(), WIDTH, HEIGHT, 1),
                Diorama.paint(DAY, Diorama.Shot.VALLEY, tiles(), WIDTH, HEIGHT, 1));
    }

    @Test
    void zoomingChangesThePicture() {
        assertFalse(Arrays.equals(Diorama.paint(DAY, Diorama.Shot.BLOCK, tiles(), WIDTH, HEIGHT, 1),
                Diorama.paint(DAY, Diorama.Shot.BLOCK, tiles(), WIDTH, HEIGHT, 3)));
    }

    @Test
    void theOutlineLiesInsideThePicture() {
        for (double[] e : Diorama.edges(WIDTH, HEIGHT)) {
            for (int i = 0; i < 4; i++) {
                assertTrue(e[i] >= 0 && e[i] <= (i % 2 == 0 ? WIDTH : HEIGHT), "outside: " + Arrays.toString(e));
            }
        }
    }
}
