package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Every effect over its whole life. */
@Execution(ExecutionMode.CONCURRENT)
class EffectsTest {
    private static final class Probe implements Brush.Sink {
        private final double[][] corner = new double[4][];
        int vertices;
        double reach;
        /** How much of the view is covered: the size of each quad times how opaque it is. */
        double ink;

        @Override
        public void vertex(double x, double y, double z, float u, float v, int argb) {
            assertTrue(Double.isFinite(x + y + z), "not a number");
            assertTrue(u >= 0 && u <= 1 && v >= 0 && v <= 1, "outside the texture");
            corner[vertices++ % 4] = new double[] {x, y, z};
            reach = Math.max(reach, Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))));
            if (vertices % 4 == 0) {
                ink += distance(corner[0], corner[2]) * distance(corner[1], corner[3]) / 2 * (argb >>> 24) / 255.0;
            }
        }

        private static double distance(double[] a, double[] b) {
            return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
        }
    }

    static Stream<Object> all() {
        List<Object> all = new ArrayList<>();
        Stream.of(KillEffect.values()).skip(2).forEach(all::add);
        Stream.of(HitEffect.values()).skip(2).forEach(all::add);
        Stream.of(Visuals.JumpStyle.values()).skip(1).forEach(all::add);
        return all.stream();
    }

    private static Probe at(Object what, double t, long seed) {
        Probe p = new Probe();
        Brush b = new Brush(p).facing(30, 15);
        WorldEffects.draw(what, new Scene(b, b, 0.3, 1.8, new double[] {2, 0, -3}, 0xFFF2B155, seed), t);
        return p;
    }

    @ParameterizedTest
    @MethodSource("all")
    void appearsStaysCloseAndEndsSoftly(Object what) {
        boolean kill = what instanceof KillEffect;
        double seconds = what instanceof KillEffect k ? k.seconds : what instanceof HitEffect h ? h.seconds : JumpEffects.SECONDS;
        for (long seed : new long[] {1, 77_777}) {
            double most = 0;
            for (int i = 0; i <= 100; i++) {
                double t = seconds * i / 100;
                Probe p = at(what, t, seed);
                assertEquals(0, p.vertices % 4);
                assertTrue(p.reach < (kill ? 16 : 3), what + " reaches " + p.reach + " at " + t);
                assertTrue(p.vertices <= (kill ? 1500 : 700) * 24, what + " has " + p.vertices / 4 + " quads at " + t);
                most = Math.max(most, p.ink);
            }
            assertTrue(most > 0.05, what + " cannot be seen");
            double last = at(what, seconds - 0.001, seed).ink;
            assertTrue(last < Math.max(0.02, most * 0.03), what + " vanishes with " + last + " of " + most + " left");
        }
    }

    @ParameterizedTest
    @MethodSource("all")
    void soundsFitTheEffect(Object what) {
        List<Cue> cues = what instanceof KillEffect k ? KillEffects.cues(k)
                : what instanceof HitEffect h ? HitEffects.cues(h) : List.of();
        double seconds = what instanceof KillEffect k ? k.seconds : what instanceof HitEffect h ? h.seconds : 0;
        for (Cue c : cues) {
            assertTrue(c.at() >= 0 && c.at() < seconds, what + " plays " + c);
            assertTrue(c.volume() > 0 && c.volume() <= 0.8 && c.pitch() >= 0.5 && c.pitch() <= 2, what + " plays " + c);
            assertTrue(c.sound().matches("[a-z0-9_.]+"), c.sound());
        }
        if (what instanceof KillEffect) {
            assertFalse(cues.isEmpty(), what + " is silent");
        }
    }

    @Test
    void randomPicksARealEffectAndNoneStaysAway() {
        WorldEffects e = new WorldEffects();
        for (int i = 0; i < 200; i++) {
            assertTrue(e.kill(KillEffect.RANDOM, 0, 0, 0, 0.3, 1.8, 0).seconds > 0);
            assertTrue(e.hit(HitEffect.RANDOM, 0, 0, 0, 0.3, 1.8, 0).seconds > 0);
        }
        e.clear();
        assertEquals(KillEffect.NONE, e.kill(KillEffect.NONE, 0, 0, 0, 0.3, 1.8, 0));
        assertEquals(HitEffect.NONE, e.hit(HitEffect.NONE, 0, 0, 0, 0.3, 1.8, 0));
        assertFalse(e.expire(0));
        e.pop(0, 0, 0, 0);
        assertTrue(e.expire(1000));
        assertFalse(e.expire(1200));
    }

    static Stream<Visuals.Trail> trails() {
        return Stream.of(Visuals.Trail.values()).skip(1);
    }

    @ParameterizedTest
    @MethodSource("trails")
    void trailsAreWholeQuadsNearThePath(Visuals.Trail style) {
        List<TrailEffects.Step> steps = new ArrayList<>();
        for (int i = 0; i < 22; i++) {
            steps.add(new TrailEffects.Step(i * 0.28 - 6, 0, 0, 1 - i / 22.0, i));
        }
        Probe p = new Probe();
        Brush b = new Brush(p).facing(30, 15);
        TrailEffects.draw(style, steps, 5, 0xFFF2B155, b, b);
        assertTrue(p.vertices > 0 && p.vertices % 4 == 0 && p.vertices <= 700 * 4, style + " " + p.vertices / 4);
        assertTrue(p.reach < 9);
    }
}
