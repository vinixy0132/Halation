package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SkinColorTest {
    private static final int SKIN = 0xFFC68E6B;
    private static final int GREEN = 0xFF3FAE4A;

    private static boolean onArm(int x, int y) {
        return x >= 40 && y >= 16;
    }

    @Test
    void theHandDecides() {
        assertEquals(0xC68E6B, SkinColor.of((x, y) -> onArm(x, y) ? SKIN : GREEN));
    }

    @Test
    void underAGloveTheFaceDecides() {
        assertEquals(0xC68E6B, SkinColor.of((x, y) -> onArm(x, y) ? 0xFF202024 : SKIN));
    }

    @Test
    void whoIsGreenHasAGreenArm() {
        assertEquals(0x3FAE4A, SkinColor.of((x, y) -> GREEN));
    }

    @Test
    void lightAndDarkSkinAreSkin() {
        for (int c : new int[] {0xF6D7C3, 0xC68E6B, 0x8D5A3B, 0x4F2F20, SkinColor.USUAL}) {
            assertTrue(SkinColor.natural(c), Integer.toHexString(c));
        }
        for (int c : new int[] {0x101010, 0xFFFFFF, 0x8080FF, 0xFF1010, 0x6A45CC, 0x3FAE4A}) {
            assertFalse(SkinColor.natural(c), Integer.toHexString(c));
        }
    }
}
