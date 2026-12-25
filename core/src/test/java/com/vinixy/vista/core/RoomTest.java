package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RoomTest {
    private final List<double[]> seen = new ArrayList<>();
    private final Brush brush = new Brush((x, y, z, u, v, argb) -> seen.add(new double[] {x, y, z, u, v}));

    /** A world made of a formula for its floor. */
    private interface Hills {
        double at(double x, double z);
    }

    private static Ground world(double free, Hills hills) {
        return new Ground() {
            @Override
            public double top(double x, double y, double z) {
                return hills.at(x, z);
            }

            @Override
            public double room(double x, double y, double z) {
                return free;
            }
        };
    }

    private static final double OPEN = Double.POSITIVE_INFINITY;

    @Test
    void levelGroundUnderTheSkyChangesNothing() {
        assertSame(brush, new Room(world(OPEN, (x, z) -> 64), 10.3, 64, -7.8, 5, true, false).fit(brush));
        assertSame(brush, new Room(Ground.LEVEL, 10.3, 64, -7.8, 5, true, false).fit(brush));
    }

    @Test
    void flatShapesLieOnEveryStep() {
        // Stairs that climb half a block every half block to the east.
        Hills stairs = (x, z) -> 64 + Math.floor((x - 10) * 2) / 2;
        Room room = new Room(world(OPEN, stairs), 10.2, 64, 5.9, 2, false, false);
        room.fit(brush).ground(Atlas.Sprite.RING, 0, 0.03, 0, 0.9, 0.4, -1);
        assertEquals(0, seen.size() % 4, "whole pieces");
        double area = 0;
        for (int i = 0; i < seen.size(); i += 4) {
            double mx = 0;
            double mz = 0;
            for (int k = 0; k < 4; k++) {
                mx += seen.get(i + k)[0] / 4;
                mz += seen.get(i + k)[2] / 4;
                assertEquals(seen.get(i)[1], seen.get(i + k)[1], 1e-9, "each piece is level");
            }
            assertEquals(stairs.at(10.2 + mx, 5.9 + mz) - 64 + 0.03, seen.get(i)[1], 1e-9, "it lies on its own step");
            for (int k = 0; k < 4; k++) {
                double[] a = seen.get(i + k);
                double[] b = seen.get(i + (k + 1) % 4);
                area += (a[0] * b[2] - b[0] * a[2]) / 2;
            }
        }
        assertEquals(1.8 * 1.8, Math.abs(area), 1e-6, "nothing is lost or doubled");
    }

    @Test
    void nothingLiesOnAirOrInWalls() {
        Room room = new Room(world(OPEN, (x, z) -> x <= 0.5 ? 0 : z > 0.5 ? Double.NaN : Double.NEGATIVE_INFINITY), 0.25, 0, 0.25, 2, false, false);
        room.fit(brush).ground(Atlas.Sprite.RING, 0, 0.03, 0, 1, 0, -1);
        assertFalse(seen.isEmpty());
        assertTrue(seen.stream().allMatch(p -> p[0] <= 0.25 + 1e-9));
    }

    @ParameterizedTest
    @EnumSource(KillEffect.class)
    void killEffectsStayBelowTheCeiling(KillEffect effect) {
        for (double free : new double[] {2, 2.5, 3, 4}) {
            seen.clear();
            WorldEffects world = new WorldEffects();
            world.ground = world(free, (x, z) -> Math.floor(x) * 0.5 % 1);
            world.kill(effect == KillEffect.RANDOM ? KillEffect.GALAXY : effect, 0.5, 0, 0.5, 0.3, 1.8, 0);
            for (int t = 50; world.expire(t); t += 100) {
                world.draw(new Visuals(), t, false, 0, 0, 0, new double[] {0, 0, 3}, brush, brush);
            }
            assertEquals(0, seen.size() % 4);
            for (double[] p : seen) {
                for (double n : p) {
                    assertTrue(Double.isFinite(n), effect + " breaks");
                }
                assertTrue(effect.falls() || p[1] < free, effect + " reaches " + p[1] + " below a ceiling at " + free);
            }
        }
    }

    @Test
    void heightsNeverSwapPlaces() {
        for (double step : new double[] {-1, -0.5, 0.5, 1}) {
            Room room = new Room(world(2.6, (x, z) -> x > 0 ? step : 0), -0.1, 0, 0.25, 3, true, false);
            double last = -1e9;
            for (double y = 0; y < 8; y += 0.01) {
                double at = room.height(0.4, y, 0);
                assertTrue(at > last, "at " + y + " beside a step of " + step);
                last = at;
            }
            assertTrue(last < 2.6);
        }
    }
}
