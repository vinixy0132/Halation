package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SurfacesTest {
    private static int solid(String name) {
        return Surfaces.block(name, false, true, false, false, false);
    }

    private static int matter(int block) {
        return block >> 16 & 0xFF;
    }

    private static int smooth(int block) {
        return block >> 8 & 0xFF;
    }

    private static int stops(int block) {
        return block & 0xFF;
    }

    @Test
    void everyBlockIsMadeOfTheRightMatter() {
        assertEquals(Surfaces.METAL, matter(solid("gold_block")));
        assertEquals(Surfaces.METAL, matter(solid("waxed_copper_block")));
        assertEquals(Surfaces.GLASS, matter(Surfaces.block("light_blue_stained_glass", false, false, false, false, false)));
        assertEquals(Surfaces.GLASS, matter(solid("blue_ice")));
        assertEquals(Surfaces.STONE, matter(solid("grass_block")));
        assertEquals(Surfaces.LEAF, matter(Surfaces.block("oak_leaves", false, false, true, false, false)));
        assertEquals(Surfaces.PLANT, matter(Surfaces.block("poppy", false, false, false, false, true)));
        assertEquals(Surfaces.WATER, matter(Surfaces.block("water", true, false, false, false, false)));
    }

    @Test
    void polishedBlocksAreSmootherThanRoughOnes() {
        assertTrue(smooth(solid("obsidian")) > smooth(solid("polished_andesite")));
        assertTrue(smooth(solid("polished_andesite")) > smooth(solid("stone_bricks")));
        assertTrue(smooth(solid("stone_bricks")) > smooth(solid("grass_block")));
        assertEquals(0, smooth(solid("white_wool")));
        assertTrue(smooth(solid("white_concrete_powder")) < smooth(solid("white_concrete")));
        assertTrue(smooth(solid("oxidized_copper")) < smooth(solid("copper_block")));
    }

    @Test
    void onlySolidThingsStopTheSun() {
        assertEquals(255, stops(solid("stone")));
        assertEquals(0, stops(Surfaces.block("glass", false, false, false, false, false)));
        assertEquals(0, stops(Surfaces.block("poppy", false, false, false, false, true)));
        assertEquals(0, stops(Surfaces.block("water", true, false, false, false, false)));
        int leaves = stops(Surfaces.block("oak_leaves", false, false, true, false, false));
        assertTrue(leaves > 0 && leaves < 255);
    }

    @Test
    void lightDoesNotChangeTheBlock() {
        int block = solid("gold_block");
        int lit = Surfaces.lit(block, 15, 7);
        assertEquals(block, lit & 0xFFFFFF);
        assertEquals(15, lit >>> 28);
        assertEquals(7, lit >>> 24 & 15);
    }

    @Test
    void everyBlockOfTheAreaHasAPixelOfItsOwn() {
        Set<Integer> groups = new HashSet<>();
        for (int x = -3; x < Surfaces.WIDE - 3; x++) {
            for (int y = -2; y < Surfaces.HIGH - 2; y++) {
                for (int z = 5; z < Surfaces.WIDE + 5; z++) {
                    groups.add(Surfaces.group(x, y, z));
                }
            }
        }
        assertEquals(Surfaces.GROUPS, groups.size());
        assertTrue(groups.stream().allMatch(g -> g >= 0 && g < Surfaces.GROUPS));
        // The squares have to fit on the picture.
        assertEquals(Surfaces.SIZE / Surfaces.TILE * (Surfaces.SIZE / Surfaces.TILE), Surfaces.GROUPS);
        Set<Integer> pixels = new HashSet<>();
        for (int i = 0; i < 4096; i++) {
            pixels.add(Surfaces.pixel(i & 15, i >> 4 & 15, i >> 8));
        }
        assertEquals(4096, pixels.size());
        assertTrue(pixels.stream().allMatch(p -> p >= 0 && p < Surfaces.TILE * Surfaces.TILE));
    }
}
