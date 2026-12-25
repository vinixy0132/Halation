package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vinixy.vista.core.Weapons.Kind;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class KnifeTest {
    private static final List<Knife> SHAPES = Arrays.stream(Knife.values()).filter(k -> k != Knife.NONE).toList();

    @Test
    void surfacesAreSound() {
        for (Knife knife : SHAPES) {
            for (int j = 0; j < knife.joints; j++) {
                float[] part = KnifeModel.of(knife).part(j);
                assertTrue(part.length > 0 && part.length % (4 * KnifeMesh.STRIDE) == 0);
                for (int i = 0; i < part.length; i += KnifeMesh.STRIDE) {
                    assertEquals(1, Math.sqrt(part[i + 3] * part[i + 3] + part[i + 4] * part[i + 4] + part[i + 5] * part[i + 5]),
                            1e-3);
                    assertTrue(part[i + 6] >= 0 && part[i + 6] <= 1 && part[i + 7] >= 0 && part[i + 7] <= 1);
                }
            }
        }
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
                FinishPaint.Picture p = FinishPaint.knife(knife, finish, 3, 0.4).at(0);
                assertEquals(FinishKnife.SIZE, p.size());
                for (int argb : p.color()) {
                    assertEquals(255, argb >>> 24);
                }
            }
        }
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
            FinishPaint.Picture paint = FinishPaint.knife(knife, Finish.EVENGLOW, 3, 0).at(0);
            int[] tile = KnifePicture.tile(knife, paint, 0, 60, 60);
            long seen = Arrays.stream(tile).filter(c -> c >>> 24 > 128).count();
            assertTrue(seen > 200 && seen < 2200, knife + " covers " + seen);
            assertTrue(Arrays.stream(KnifePicture.inspect(knife, paint, Inspect.Style.CLASSIC, 1, 80, 45))
                    .anyMatch(c -> c >>> 24 > 128), knife.title);
        }
    }
}
