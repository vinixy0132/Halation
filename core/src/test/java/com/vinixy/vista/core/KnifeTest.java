package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vinixy.vista.core.Weapons.Kind;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KnifeTest {
    private static final List<Knife> SHAPES = Arrays.stream(Knife.values()).filter(k -> k != Knife.NONE).toList();

    @Test
    void surfacesAreSound() {
        for (Knife knife : SHAPES) {
            for (int j = 0; j < knife.joints; j++) {
                KnifeMesh mesh = KnifeModel.of(knife);
                assertTrue(mesh.blade(j).all().length + mesh.body(j).all().length > 0);
                for (KnifeMesh.Part all : List.of(mesh.blade(j), mesh.body(j), mesh.lit(j))) {
                    float[] part = all.all();
                    for (int c = 0; c < all.same().length; c++) {
                        int first = all.firsts()[all.same()[c]];
                        for (int k = 0; k < KnifeMesh.STRIDE; k++) {
                            // u and v belong to the surface.
                            assertTrue(k == 6 || k == 7 || part[first + k] == part[c * KnifeMesh.STRIDE + k]);
                        }
                    }
                    assertEquals(0, part.length % (4 * KnifeMesh.STRIDE));
                    for (int i = 0; i < part.length; i += KnifeMesh.STRIDE) {
                        for (int k : new int[] {i + 3, i + 9}) {
                            assertEquals(1, Math.sqrt(part[k] * part[k] + part[k + 1] * part[k + 1] + part[k + 2] * part[k + 2]), 1e-3);
                        }
                        assertTrue(part[i + 6] >= 0 && part[i + 6] <= 1 && part[i + 7] >= 0 && part[i + 7] <= 1);
                        assertTrue(part[i + 8] >= 0 && part[i + 8] <= 1);
                    }
                }
            }
        }
    }

    @Test
    void steelShowsTheWorldTheRightWayUp() {
        float[] uv = new float[2];
        // A blade in front of the eye shows the middle of the picture. One that leans back shows the sky, which is at
        // the end of pictures from the graphics card.
        assertEquals(0, KnifeShine.world(0, 0, -1, 0, 0, 1, uv), 1e-6);
        assertArrayEquals(new float[] {0.5F, 0.5F}, uv, 1e-6F);
        float s = (float) Math.sin(0.3);
        float c = (float) Math.cos(0.3);
        KnifeShine.world(0, 0, -1, 0, s, c, uv);
        assertTrue(uv[1] > 0.6 && Math.abs(uv[0] - 0.5) < 1e-6, uv[0] + " " + uv[1]);
        KnifeShine.world(0, 0, -1, s, 0, c, uv);
        assertTrue(uv[0] > 0.6 && Math.abs(uv[1] - 0.5) < 1e-6, uv[0] + " " + uv[1]);
        assertTrue(KnifeShine.world(0, 0, -1, 1, 0, 0.05F, uv) > 0.8, "Seen from the side everything reflects");
    }

    @Test
    void theSunGleamsOnlyWhereItIsReflected() {
        assertEquals(1, KnifeShine.sun(0, 0, -2, 0, 0, 1, 0, 0, 1), 1e-5);
        assertEquals(0, KnifeShine.sun(0, 0, -2, 0, 0, 1, 0, 0, -1), 1e-5);
        assertTrue(KnifeShine.sun(0, 0, -2, 0, 0, 1, 0, 1, 0) < 0.01);
        int[] room = KnifeShine.pixels();
        int most = 0;
        for (int p : room) {
            most = Math.max(most, p >>> 24);
        }
        int there = room[(int) (KnifeShine.BRIGHT_V * KnifeShine.SIZE) * KnifeShine.SIZE
                + (int) (KnifeShine.BRIGHT_U * KnifeShine.SIZE)] >>> 24;
        assertTrue(there > most * 0.85, there + " of " + most);
    }

    @Test
    void aClosedButterflyKnifeHidesItsBlade() {
        double[][] closed = Knife.BUTTERFLY.placed(-180, -180);
        // The tip points down along the handle, between both handles.
        double y = closed[1][1] * 2 + closed[1][0] * 63 + closed[1][3];
        assertTrue(y < -55 && y > -70, "tip at " + y);
        assertEquals(1, closed[2][0], 1e-9);
        assertEquals(3 * KnifeModel.PIN, closed[2][2] - KnifeModel.PIN, 1e-6);
        assertArrayEquals(new double[] {1, 0, 0, 0}, Knife.BUTTERFLY.placed(0, 0)[2], 1e-9);
    }

    @Test
    void everyMoveEndsOpenAndAtRest() {
        for (Knife knife : SHAPES) {
            for (Inspect.Style style : Inspect.Style.values()) {
                double end = Inspect.seconds(style, Kind.SWORD, knife);
                InspectPose last = Inspect.pose(style, Kind.SWORD, knife, end - 1e-6);
                assertTrue(last.shift(InspectPose.REST) < 0.01 && last.turn(InspectPose.REST) < 0.5, knife + " " + style);
                for (double hinge : Inspect.hinges(style, knife, end - 1e-6)) {
                    assertEquals(0, Math.IEEEremainder(hinge, 360), 0.5);
                }
            }
        }
    }

    @Test
    void noKnifeBorrowsTheTricksOfAnother() {
        for (Inspect.Style style : List.of(Inspect.Style.CLASSIC, Inspect.Style.SPIN, Inspect.Style.FLIP)) {
            Set<Inspect.Plan> seen = new HashSet<>();
            for (Knife knife : SHAPES) {
                assertTrue(seen.add(KnifeMoves.plan(knife, style, false)), knife + " " + style);
            }
            // In a hand the karambit is turned around, so it needs moves of its own.
            assertTrue(seen.add(KnifeMoves.plan(Knife.KARAMBIT, style, true)));
        }
    }

    @Test
    void anAttackPutsTheKnifeBackAtOnce() {
        InspectMotion motion = new InspectMotion();
        motion.press(Inspect.Style.SPIN, Kind.SWORD, Knife.BUTTERFLY, 0);
        for (int i = 0; i < 60; i++) {
            motion.advance(1 / 60.0, false, s -> { });
        }
        assertTrue(Math.abs(motion.hinges()[0]) > 5);
        motion.cancel();
        motion.advance(InspectMotion.CANCEL + 0.001, false, s -> { });
        assertArrayEquals(new double[2], motion.hinges(), 1e-9);
    }

    @Test
    void finishesFillTheWholeBlade() {
        for (Knife knife : SHAPES) {
            for (Finish finish : Finish.values()) {
                KnifePicture.Paint paint = KnifePicture.Paint.of(knife, finish, 3, 0.4, false);
                for (FinishPaint.Picture p : List.of(paint.blade(), paint.body())) {
                    assertEquals(p.color().length, p.size() * p.rows());
                    for (int argb : p.color()) {
                        assertEquals(255, argb >>> 24);
                    }
                }
            }
        }
    }

    /** Otherwise a pattern would end before the blade does. */
    @Test
    void theStraightenedBladeFitsItsStrip() {
        for (Knife knife : SHAPES) {
            KnifeMesh.Sheet s = KnifeModel.of(knife).blade;
            double[] reach = KnifeModel.reach(knife);
            for (int i = 0; i < s.stuff.length; i++) {
                if (s.stuff[i] != KnifeMesh.Stuff.BLADE.ordinal()) {
                    continue;
                }
                double x = s.straight[i * 2];
                double y = s.straight[i * 2 + 1];
                double[] sides = KnifeModel.sides(knife, Math.clamp(y, reach[0], reach[1]));
                assertTrue(y > reach[0] - 1.6 && y < reach[1] + 1.6 && x > sides[0] - 1.6 && x < sides[1] + 1.6,
                        knife + " " + x + " " + y);
            }
        }
    }

    @Test
    void aSoftenedPictureStaysInsideItsSurfaces() {
        KnifeMesh.Sheet s = KnifeModel.of(Knife.KUNAI).body;
        int[] plain = new int[s.stuff.length];
        // Every surface has a colour of its own, which no neighbour may run into.
        for (int q = 0; q < s.places.length; q += 4) {
            for (int y = 0; y < s.places[q + 3]; y++) {
                Arrays.fill(plain, (s.places[q + 1] + y) * s.width + s.places[q],
                        (s.places[q + 1] + y) * s.width + s.places[q] + s.places[q + 2], 0xFF000000 | q * 977);
            }
        }
        assertArrayEquals(plain, s.softened(plain, 5));
    }

    @Test
    void aShutFlipKnifeHidesItsBlade() {
        double[] blade = Knife.FLIP.placed(180, 0)[1];
        double[] bounds = KnifeModel.bounds(Knife.FLIP);
        assertTrue(blade[1] * 6.6 + blade[0] * 62 + blade[3] > bounds[1], "the tip looks out of the handle");
    }

    @Test
    void platesLieOnTheKnife() {
        for (Knife knife : SHAPES) {
            double[] plate = knife.plate();
            double[] bounds = KnifeModel.bounds(knife);
            assertTrue(plate[1] - plate[3] / 2 > bounds[1] && plate[1] + plate[3] / 2 < bounds[4], knife.title);
        }
    }

    @Test
    void everyKnifeIsPaintedForTheMenu() {
        for (Knife knife : SHAPES) {
            KnifePicture.Paint paint = KnifePicture.Paint.of(knife, Finish.EVENGLOW, 3, 0, true);
            int[] tile = KnifePicture.tile(knife, paint, 0, 60, 60);
            long seen = Arrays.stream(tile).filter(c -> c >>> 24 > 128).count();
            assertTrue(seen > 200 && seen < 2200, knife + " covers " + seen);
            assertTrue(Arrays.stream(KnifePicture.inspect(knife, paint, Inspect.Style.CLASSIC, 1, 80, 45))
                    .anyMatch(c -> c >>> 24 > 128), knife.title);
        }
    }
}
