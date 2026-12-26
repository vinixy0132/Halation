package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class CapePictureTest {
    private static final int RED = 0xFFC02020;
    private static final int BLUE = 0xFF2040C0;

    /** The left half red, the right half blue. */
    static CapePicture.Source halves(int width, int height, int frames) {
        int[][] all = new int[frames][width * height];
        for (int f = 0; f < frames; f++) {
            for (int i = 0; i < all[f].length; i++) {
                all[f][i] = i % width < width / 2 == (f % 2 == 0) ? RED : BLUE;
            }
        }
        int[] delays = new int[frames];
        Arrays.fill(delays, 100);
        return new CapePicture.Source("halves.png", width, height, all, delays);
    }

    private static int at(CapePicture p, double x, double y) {
        return p.frames[0][(int) (y * (Posters.H - 1)) * Posters.W + (int) (x * (Posters.W - 1))];
    }

    @Test
    void fillsTheCapeFromTheMiddle() {
        CapePicture p = new CapePicture(halves(900, 300, 1), false, 1, 0, 0);
        assertEquals(RED, at(p, 0.2, 0.5));
        assertEquals(BLUE, at(p, 0.8, 0.5));
        assertEquals(RED, at(p, 0, 0));
        assertEquals(BLUE, at(p, 1, 1));
    }

    @Test
    void movesToTheSide() {
        CapePicture left = new CapePicture(halves(900, 300, 1), false, 1, -1, 0);
        CapePicture right = new CapePicture(halves(900, 300, 1), false, 1, 1, 0);
        assertEquals(RED, at(left, 0.95, 0.5));
        assertEquals(BLUE, at(right, 0.05, 0.5));
    }

    @Test
    void showsAllOfItWithAQuietColourAround() {
        CapePicture p = new CapePicture(halves(900, 300, 1), true, 1, 0, 0);
        assertEquals(RED, at(p, 0.02, 0.5));
        assertEquals(BLUE, at(p, 0.98, 0.5));
        int around = at(p, 0.5, 0.05);
        assertEquals(around, at(p, 0.1, 0.95));
        assertEquals(255, around >>> 24);
        assertFalse(around == RED || around == BLUE);
    }

    @Test
    void takesOnlyTheOutsideOfACapeForSkins() {
        int[] pixels = new int[128 * 64];
        Arrays.fill(pixels, BLUE);
        for (int y = 2; y < 34; y++) {
            for (int x = 2; x < 22; x++) {
                pixels[y * 128 + x] = RED;
            }
        }
        CapePicture p = new CapePicture(new CapePicture.Source("cape.png", 128, 64, new int[][] {pixels}, new int[1]), true, 1, 0, 0);
        for (int c : p.frames[0]) {
            assertEquals(RED, c);
        }
    }

    @Test
    void holesTakeTheColourAround() {
        CapePicture p = new CapePicture(new CapePicture.Source("empty.png", 10, 10, new int[][] {new int[100]}, new int[1]),
                false, 3, 0.4, -1);
        for (int c : p.frames[0]) {
            assertEquals(255, c >>> 24);
        }
    }

    @Test
    void showsEachFrameForItsTime() {
        CapePicture.Source two = halves(40, 64, 3);
        CapePicture p = new CapePicture(new CapePicture.Source("a.gif", 40, 64, two.frames(), new int[] {100, 300, 100}), false, 1, 0, 0);
        assertTrue(p.moves());
        assertEquals(0, p.frame(0.05));
        assertEquals(1, p.frame(0.15));
        assertEquals(1, p.frame(0.39));
        assertEquals(2, p.frame(0.45));
        assertEquals(0, p.frame(0.55));
    }

    @Test
    void becomesSmallerWithoutDarkRims() {
        int[] pixels = new int[200 * 100];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = i % 2 == 0 ? RED : 0;
        }
        CapePicture.Source small = new CapePicture.Source("a.png", 200, 100, new int[][] {pixels}, new int[1]).within(50);
        assertEquals(50, small.width());
        assertEquals(25, small.height());
        int c = small.frames()[0][30];
        assertEquals(RED & 0xFFFFFF, c & 0xFFFFFF);
        assertEquals(127, c >>> 24);
    }

    @Test
    void wornAsAMovingCapeItChanges() {
        Visuals v = new Visuals();
        v.cape = Visuals.Cape.MY_PICTURE;
        assertFalse(Outfit.caped(v));
        v.picture = new CapePicture(halves(80, 128, 2), false, 1, 0, 0);
        assertTrue(Outfit.caped(v));
        Outfit o = new Outfit(v);
        int[] first = o.repaint(0.04).clone();
        int[] next = o.repaint(0.2);
        assertNotNull(next);
        assertFalse(Arrays.equals(first, next));
        assertTrue(o.fits(v));
        v.picture = new CapePicture(halves(80, 128, 2), false, 2, 0, 0);
        assertFalse(o.fits(v), "another cut has to be worn");
    }

    @Test
    void countsThePicturesInAGif() {
        byte[] head = {'G', 'I', 'F', '8', '9', 'a', 1, 0, 1, 0, (byte) 0x80, 0, 0, 0, 0, 0, 1, 1, 1};
        byte[] wait = {0x21, (byte) 0xF9, 4, 0, 10, 0, 0, 0};
        byte[] picture = {0x2C, 0, 0, 0, 0, 1, 0, 1, 0, 0, 2, 2, 0x44, 1, 0};
        assertEquals(3, GifFrames.count(join(head, wait, picture, wait, picture, picture, new byte[] {0x3B})));
        assertEquals(1, GifFrames.count(join(head, picture, new byte[] {0x3B})));
        assertEquals(1, GifFrames.count(join(head, picture, new byte[] {0x2C, 0, 0})), "cut off");
        assertEquals(0, GifFrames.count(new byte[] {'G', 'I', 'F'}));
        assertArrayEquals(new int[] {384, 192}, CapePicture.Source.within(1000, 500, 384));
    }

    private static byte[] join(byte[]... parts) {
        int all = 0;
        for (byte[] p : parts) {
            all += p.length;
        }
        byte[] out = new byte[all];
        int at = 0;
        for (byte[] p : parts) {
            System.arraycopy(p, 0, out, at, p.length);
            at += p.length;
        }
        return out;
    }
}
