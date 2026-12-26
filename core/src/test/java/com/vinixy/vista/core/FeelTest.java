package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class FeelTest {
    @ParameterizedTest
    @EnumSource(SwingStyle.class)
    void swingsWithoutJumping(SwingStyle style) {
        for (double end : new double[] {0, 1}) {
            for (double part : parts(style.pose(end))) {
                // A full turn looks the same as none.
                assertEquals(0, Math.IEEEremainder(part, 360), 1e-6, style + " does not rest at " + end);
            }
        }
        double most = 0;
        double[] before = parts(style.pose(0));
        for (int i = 1; i <= 240; i++) {
            double[] now = parts(style.pose(i / 240.0));
            for (int k = 0; k < now.length; k++) {
                double step = Math.abs(k < 3 ? now[k] - before[k] : Math.IEEEremainder(now[k] - before[k], 360) / 100);
                // The game's own begins like a root, which is steep.
                assertTrue(step < (style == SwingStyle.NORMAL ? 0.2 : 0.12), style + " jumps at " + i + " in " + k + " by " + step);
                most = Math.max(most, Math.abs(now[k]));
            }
            before = now;
        }
        assertTrue(most > 0.05, style + " does not move");
    }

    private static double[] parts(SwingStyle.Pose p) {
        return new double[] {p.x(), p.y(), p.z(), p.yaw(), p.roll(), p.pitch()};
    }

    @Test
    void knowsTheHours() {
        assertEquals(6000, Daytime.NOON.ticks(0), 1e-6);
        assertEquals(18000, Daytime.NIGHT.ticks(0), 1e-6);
        assertEquals(23000, Daytime.MY_OWN.ticks(5), 1e-6);
        assertEquals(-1, Daytime.AS_IT_IS.ticks(5));
    }

    @Test
    void neverLightsTheLandMoreThanItIs() {
        Daytime.Clock clock = new Daytime.Clock();
        for (long real = 0; real < 48000; real += 500) {
            for (Daytime shown : Daytime.values()) {
                for (int i = 0; i < 60; i++) {
                    clock.advance(real, shown.ticks(3), 0.05);
                }
                double away = away(clock.time(real, true) % 24000);
                assertTrue(away >= away(real % 24000) - 1e-6, shown + " is brighter than " + real);
                if (shown.ticks(3) >= 0) {
                    double off = Math.IEEEremainder(clock.time(real, false) - shown.ticks(3), 24000);
                    assertEquals(0, off, 1.01, shown + " at " + real);
                }
            }
        }
    }

    private static double away(double ticks) {
        double d = Math.abs(ticks - 6000);
        return Math.min(d, 24000 - d);
    }

    @Test
    void theSunTravelsAndTheWorldGoesOn() {
        Daytime.Clock clock = new Daytime.Clock();
        long real = 5000;
        long before = real;
        for (int i = 0; i < 400; i++) {
            real++;
            clock.advance(real, i < 200 ? Daytime.NIGHT.ticks(0) : -1, 0.05);
            long now = clock.time(real, false);
            // A day later is the same place in the sky.
            assertTrue(Math.abs(Math.IEEEremainder(now - before, 24000)) < 1400, "jumped by " + (now - before) + " at " + i);
            before = now;
        }
        assertFalse(clock.moved());
        assertEquals(real, before);
    }

    @Test
    void weatherFadesInAndOut() {
        Weather.Fade fade = new Weather.Fade();
        fade.advance(Weather.STORM, 0.1);
        assertTrue(fade.rain(0) > 0 && fade.rain(0) < 0.2);
        for (int i = 0; i < 40; i++) {
            fade.advance(Weather.STORM, 0.1);
        }
        assertEquals(1, fade.rain(0));
        assertEquals(1, fade.thunder(0));
        for (int i = 0; i < 40; i++) {
            fade.advance(Weather.CLEAR, 0.1);
        }
        assertEquals(0, fade.rain(1));
        for (int i = 0; i < 40; i++) {
            fade.advance(Weather.AS_IT_IS, 0.1);
        }
        assertEquals(1, fade.rain(1));
        assertEquals(0.4F, fade.thunder(0.4F));
    }

    @Test
    void aBlowPushesAndCalmsDown() {
        Impact impact = new Impact();
        assertFalse(impact.active(1000));
        assertEquals(1, impact.fov(1000));
        impact.hit(1, 1000);
        assertTrue(impact.fov(1010) < 0.9);
        assertTrue(impact.glow(1060) > 0.6);
        impact.hit(0.2, 1100);
        assertTrue(impact.glow(1110) > 0.4, "a weak one took over");
        assertEquals(1, impact.fov(1000 + Impact.LASTS));
        assertEquals(0, impact.roll(1000 + Impact.LASTS), 1e-9);
        assertFalse(impact.active(1000 + Impact.LASTS));
    }

    @Test
    void droppedThingsComeToLieFlat() {
        for (int seed = 0; seed < 40; seed++) {
            boolean flat = seed % 2 == 0;
            Tumble t = new Tumble(seed, flat);
            double seconds = 5;
            t.advance(seconds, false);
            double before = t.pitch();
            for (int i = 0; i < 30; i++) {
                t.advance(seconds += 0.02, false);
            }
            assertTrue(Math.abs(t.pitch() - before) > 100);
            for (int i = 0; i < 30; i++) {
                double from = t.pitch();
                t.advance(seconds += 0.02, true);
                assertTrue(Math.abs(t.pitch() - from) < 40, "jumped");
            }
            assertEquals(0, Math.IEEEremainder(t.pitch(), flat ? 180 : 90), 1e-6);
            Tumble there = new Tumble(seed, flat);
            there.advance(3, true);
            assertEquals(0, Math.IEEEremainder(there.pitch(), flat ? 180 : 90), 1e-6, "lies there from the start");
        }
        assertEquals(0.5, Tumble.below(0, 1, 0.2), 1e-9);
        assertEquals(0.1, Tumble.below(90, 1, 0.2), 1e-9);
    }

    @Test
    void glidesTheSameAtEveryFrameRate() {
        double[] ends = new double[2];
        for (int way = 0; way < 2; way++) {
            Glide g = new Glide(18);
            int step = way == 0 ? 4 : 20;
            g.follow(0, 0);
            for (int t = step; t <= 80; t += step) {
                ends[way] = g.follow(100, t);
            }
        }
        assertEquals(ends[0], ends[1], 1e-6);
        assertTrue(ends[0] > 60 && ends[0] < 95);
        Glide g = new Glide(18);
        g.follow(20, 0);
        assertEquals(100, g.follow(100, 5000), "after a pause it is simply there");
    }
}
