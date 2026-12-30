package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

/** Every worn thing in every kind of movement. */
@Execution(ExecutionMode.CONCURRENT)
class WornTest {
    private static final String BANDS = ".*_HEADBAND|BLACK_PAISLEY|AZURE_DRAGON|BLUE_STEEL|LIQUID_BLUE|NIGHT_BLOSSOM|FOXFIRE|KINTSUGI|MOON_TIDE|INK_STROKE";
    private static final int QUADS = 12_000;

    /** Counts corners and keeps the outermost ones. */
    private static final class Probe implements Brush.Sink {
        final double limit;
        int vertices;
        double reach;
        /** Corners outside the limit. */
        int far;
        /** Corners in front of the eyes. */
        int blocking;
        /** Where the part of the face starts that has to stay free. */
        double brow = -0.36;
        private final double[][] quad = new double[4][];
        /** Whether a corner of this quad has no direction. */
        private boolean lost;

        Probe(double limit) {
            this.limit = limit;
        }

        @Override
        public void vertex(double x, double y, double z, float u, float v, int argb) {
            assertTrue(Double.isFinite(x + y + z), "not a number");
            assertTrue(u >= 0 && u <= 1 && v >= 0 && v <= 1, "outside the texture");
            vertices++;
            double out = Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
            reach = Math.max(reach, out);
            if (out > limit) {
                far++;
            }
            if (Math.abs(x) < 0.2 && y > brow && y < -0.05 && z < -0.24 && argb >>> 24 > 40) {
                blocking++;
            }
        }

        @Override
        public void vertex(double x, double y, double z, float u, float v, int argb, double nx, double ny, double nz) {
            int corner = vertices % 4;
            lost = corner > 0 && lost || !(nx * nx + ny * ny + nz * nz > 0.99);
            quad[corner] = new double[] {x, y, z};
            vertex(x, y, z, u, v, argb);
            if (corner == 3 && lost) {
                assertTrue(area(0, 1, 2) + area(0, 2, 3) < 3e-6, "a visible face that the game cannot light");
            }
        }

        private double area(int a, int b, int c) {
            double[] p = new double[3];
            for (int i = 0; i < 3; i++) {
                int j = (i + 1) % 3;
                p[i] = (quad[b][i] - quad[a][i]) * (quad[c][j] - quad[a][j]) - (quad[b][j] - quad[a][j]) * (quad[c][i] - quad[a][i]);
            }
            return Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]) / 2;
        }
    }

    static Stream<String> items() {
        List<String> all = new ArrayList<>();
        Stream.of(Visuals.HeadCosmetic.values()).skip(1).forEach(e -> all.add("head " + e));
        Stream.of(Visuals.BackCosmetic.values()).skip(1).forEach(e -> all.add("back " + e));
        Stream.of(Visuals.Cape.values()).skip(1).forEach(e -> all.add("cape " + e));
        Stream.of(Visuals.Tail.values()).skip(1).forEach(e -> all.add("tail " + e));
        Stream.of(Visuals.Companion.values()).skip(1).forEach(e -> all.add("companion " + e));
        Stream.of(Visuals.Neck.values()).skip(1).forEach(e -> all.add("neck " + e));
        Stream.of(Visuals.Feet.values()).skip(1).forEach(e -> all.add("feet " + e));
        return all.stream();
    }

    private static Visuals wear(String item) {
        String[] p = item.split(" ");
        Visuals v = new Visuals();
        switch (p[0]) {
            case "head" -> v.head = Visuals.HeadCosmetic.valueOf(p[1]);
            case "back" -> v.back = Visuals.BackCosmetic.valueOf(p[1]);
            case "cape" -> {
                v.cape = Visuals.Cape.valueOf(p[1]);
                v.picture = new CapePicture(CapePictureTest.halves(300, 300, 1), false, 1, 0, 0);
            }
            case "tail" -> v.tail = Visuals.Tail.valueOf(p[1]);
            case "neck" -> v.neck = Visuals.Neck.valueOf(p[1]);
            case "feet" -> v.feet = Visuals.Feet.valueOf(p[1]);
            default -> v.companion = Visuals.Companion.valueOf(p[1]);
        }
        return v;
    }

    @ParameterizedTest
    @MethodSource("items")
    void staysInShapeWhateverThePlayerDoes(String item) {
        Outfit outfit = new Outfit(wear(item));
        Motion motion = new Motion();
        double y = 0;
        double z = 0;
        double yaw = 0;
        double limit = item.startsWith("back") ? 2.4 : item.startsWith("companion") ? 1.7 : 1.9;
        for (int tick = 0; tick < 300; tick++) {
            boolean air = tick > 120 && tick < 180;
            z += tick > 40 && tick < 200 ? 0.28 : 0;
            y += air ? 0.4 - (tick - 120) * 0.02 : 0;
            yaw += tick > 200 && tick < 230 ? 45 : 0;
            motion.tick(0, y, z, yaw, !air, tick > 260);
            if (tick % 6 != 0) {
                continue;
            }
            Motion.Pose pose = motion.pose(0.5, tick * 50L);
            outfit.repaint(pose.time);
            Probe solid = new Probe(limit);
            // A headband lies on the forehead, but it must not slip over the eyes.
            solid.brow = item.matches("head (" + BANDS + ")") ? -0.27 : solid.brow;
            Probe light = new Probe(limit);
            draw(outfit, pose, solid, light);
            String at = item + " at tick " + tick;
            assertTrue(solid.vertices > 0, at + " shows nothing solid");
            assertEquals(0, solid.vertices % 4, at);
            assertEquals(0, light.vertices % 4, at);
            // Single feathers and sparks may drift a little further than the piece they came off.
            assertTrue(solid.far + light.far <= (solid.vertices + light.vertices) / 50, at + " is too big");
            assertTrue(Math.max(solid.reach, light.reach) < limit + 0.5,
                    at + " reaches " + Math.max(solid.reach, light.reach));
            assertTrue(solid.vertices + light.vertices <= QUADS * 4, at + " has " + (solid.vertices + light.vertices) / 4);
            if (!item.contains("MASK") && !item.contains("BANDANA") && !item.contains("VISOR")) {
                assertEquals(0, solid.blocking, at + " hides the face");
            }
        }
    }

    @Test
    void aCapeStaysCloseToTheBackUnderWings() {
        Motion motion = new Motion();
        double y = 0;
        double z = 0;
        for (int tick = 0; tick < 200; tick++) {
            boolean air = tick > 120;
            z += 0.28;
            y += air ? 0.4 - (tick - 120) * 0.02 : 0;
            motion.tick(0, y, z, 0, !air, false);
            double[][] free = motion.pose(1, 0).cape;
            double[][] under = Outfit.under(free);
            for (int i = 1; i < under.length; i++) {
                assertEquals(length(free[i - 1], free[i]), length(under[i - 1], under[i]), 1e-6, "keeps its length");
                assertTrue(under[i][1] > 0.7 || under[i][2] < 0.24, "tick " + tick + " stands off " + under[i][2]);
                assertTrue(under[i][2] > 0.14, "tick " + tick + " goes into the back");
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = Visuals.Tail.class, names = {"FOX", "CAT", "DRAGON"})
    void aCapeLiesOverTheTail(Visuals.Tail tail) {
        Visuals v = new Visuals();
        v.cape = Visuals.Cape.MOON;
        v.tail = tail;
        Outfit o = new Outfit(v);
        Brush none = new Brush((x, y, z, s, t, argb) -> { });
        Motion motion = new Motion();
        double y = 0;
        double z = 0;
        double yaw = 0;
        double[][] last = null;
        double[][] loose = null;
        int brushes = 0;
        for (int tick = 0; tick < 260; tick++) {
            boolean air = tick > 60 && tick < 74;
            z += tick < 20 || tick > 150 ? 0 : tick < 40 ? 0.21 : 0.28;
            y += air ? 0.42 - (tick - 60) * 0.065 : 0;
            yaw += tick > 110 && tick < 118 || tick > 180 && tick < 186 ? 25 : 0;
            motion.tick(0, y, z, yaw, !air, tick > 220);
            Motion.Pose pose = motion.pose(1, tick * 50);
            double[][] free = pose.cape;
            o.drawBody(pose, false, none, none, none);
            assertSame(free, pose.cape, "others get the free cape");
            double[][] over = Outfit.over(free, pose.bulk);
            for (int i = 1; i < over.length; i++) {
                assertEquals(length(free[i - 1], free[i]), length(over[i - 1], over[i]), 1e-6, "keeps its length");
                double deep = 0;
                for (double[] q : pose.bulk) {
                    if (Math.abs(q[0] - over[i][0]) <= 0.3) {
                        deep = Math.max(deep, q[3] - Math.hypot(q[1] - over[i][1], q[2] - over[i][2]));
                    }
                }
                if (i < over.length - 2) {
                    assertTrue(deep < 0.01, tail + " pokes through at tick " + tick + ", part " + i);
                } else if (deep > 0.01) {
                    // For a moment after a wild turn the curled end may brush the hem.
                    brushes++;
                    assertTrue(deep < 0.13, tail + " goes " + deep + " into the hem at tick " + tick);
                }
                double more = last == null ? 0 : length(last[i], over[i]) - length(loose[i], free[i]);
                assertTrue(more < 0.3, tail + " makes it jump by " + more + " at tick " + tick + ", part " + i);
            }
            last = over;
            loose = Arrays.stream(free).map(double[]::clone).toArray(double[][]::new);
        }
        assertTrue(brushes <= 12, tail + " touches the hem " + brushes + " times");
    }

    private static double length(double[] a, double[] b) {
        return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
    }

    private static void draw(Outfit o, Motion.Pose pose, Probe solid, Probe light) {
        Brush matter = new Brush(solid, Outfit.WHITE);
        Brush shine = new Brush(light, Outfit.WHITE);
        Brush soft = new Brush(light);
        o.drawHead(pose, matter, shine, soft);
        o.drawBody(pose, false, matter, shine, soft);
        o.drawCompanion(pose, matter, shine, soft);
        if (o.hasFeet()) {
            o.drawFoot(pose, matter, shine, soft);
        }
    }

    @ParameterizedTest
    @MethodSource("items")
    void takesThePickedColourAndKeepsItsOutline(String item) {
        Visuals v = wear(item);
        Outfit own = new Outfit(v);
        assertTrue(own.fits(v));
        v.ownColors = false;
        v.cosmeticColor = 0xFF10C040;
        assertFalse(own.fits(v));
        Outfit picked = new Outfit(v);
        Motion.Pose pose = new Motion().pose(1, 1000);
        List<Integer> a = colours(own, pose);
        List<Integer> b = colours(picked, pose);
        assertEquals(a.size(), b.size());
        assertNotEquals(a, b, item + " ignores the picked colour");
    }

    /** The largest pieces of every kind are worn together too. */
    @Test
    void everythingFitsOnOneTexture() {
        Visuals.Companion widest = Arrays.stream(Visuals.Companion.values()).max(Comparator.comparingInt(c -> {
            Visuals alone = new Visuals();
            alone.companion = c;
            return new Outfit(alone).used();
        })).orElseThrow();
        for (Visuals.HeadCosmetic head : Visuals.HeadCosmetic.values()) {
            for (Visuals.BackCosmetic back : Visuals.BackCosmetic.values()) {
                for (Visuals.Tail tail : Visuals.Tail.values()) {
                    Visuals v = new Visuals();
                    v.head = head;
                    v.back = back;
                    v.tail = tail;
                    v.companion = widest;
                    v.cape = Visuals.Cape.PINES;
                    v.neck = Visuals.Neck.GOLD_CHAIN;
                    v.feet = Visuals.Feet.FIRE_STEPS;
                    assertTrue(new Outfit(v).used() < Outfit.HEIGHT, head + " " + back + " " + tail);
                }
            }
        }
    }

    /** Every corner's colour, multiplied with the texture it points at. */
    private static List<Integer> colours(Outfit o, Motion.Pose pose) {
        o.repaint(pose.time);
        List<Integer> out = new ArrayList<>();
        Brush.Sink sink = (x, y, z, u, v, argb) -> {
            int at = Math.min(Outfit.HEIGHT - 1, (int) (v * Outfit.HEIGHT)) * Outfit.SIZE + Math.min(Outfit.SIZE - 1, (int) (u * Outfit.SIZE));
            out.add(argb * 31 + o.pixels()[at]);
        };
        Brush b = new Brush(sink, Outfit.WHITE);
        Brush soft = new Brush((x, y, z, u, v, argb) -> { });
        o.drawHead(pose, b, b, soft);
        o.drawBody(pose, false, b, b, soft);
        o.drawCompanion(pose, b, b, soft);
        o.drawFoot(pose, b, b, soft);
        return out;
    }

    @Test
    void aFlatCapeOnlyBendsWhenItIsWavy() {
        Visuals v = new Visuals();
        v.cape = Visuals.Cape.MIDNIGHT;
        Outfit wavy = new Outfit(v);
        v.wavyCape = false;
        assertFalse(wavy.fits(v));
        Outfit straight = new Outfit(v);
        Motion motion = new Motion();
        double z = 0;
        double most = 0;
        for (int tick = 0; tick < 60; tick++) {
            z += tick < 10 ? 0 : 0.28;
            motion.tick(0, 0, z, 0, true, false);
            assertEquals(0, bend(straight, motion.pose(1, tick * 50L)), 1e-6, "straight at tick " + tick);
            most = Math.max(most, bend(wavy, motion.pose(1, tick * 50L)));
        }
        assertTrue(most > 0.04, "bends by " + most);
    }

    @Test
    void aCapeLiesOnTheSaddle() {
        Motion motion = new Motion();
        for (int tick = 0; tick < 120; tick++) {
            motion.tick(0.2 * Math.sin(tick * 0.4), 0, tick * 0.1 * (tick / 40), tick * 9 % 90, true, false);
            double[][] free = motion.pose(1, 0).cape;
            double[][] seated = Outfit.seated(free, 0.7);
            for (int i = 1; i < seated.length; i++) {
                assertEquals(length(free[i - 1], free[i]), length(seated[i - 1], seated[i]), 1e-6, "keeps its length");
                assertTrue(seated[i][1] < 0.7, "tick " + tick + " goes through the saddle: " + seated[i][1]);
                assertTrue(seated[i][2] >= seated[i - 1][2] - 0.1 && seated[i][2] > 0.14, "goes into the back");
            }
        }
    }

    @Test
    void everyCapeShowsOnElytra() {
        // Wings that fill the right half of the game's picture, with a line across them.
        int[] wing = new int[64 * 32];
        for (int i = 0; i < wing.length; i++) {
            wing[i] = i % 64 < 34 ? 0 : i / 64 == 10 ? 0xFF303030 : 0xFF808080;
        }
        for (Visuals.Cape cape : Visuals.Cape.values()) {
            Visuals v = new Visuals();
            v.cape = cape;
            v.picture = new CapePicture(CapePictureTest.halves(300, 300, 1), false, 1, 0, 0);
            int[] out = new Outfit(v).elytra(wing, 64);
            if (cape == Visuals.Cape.NONE) {
                assertNull(out);
                continue;
            }
            assertEquals(ElytraArt.W * ElytraArt.H, out.length);
            assertEquals(0, out[0], "stays empty where the game's is");
            for (int y = 40; y < 340; y += 20) {
                assertEquals(255, out[y * ElytraArt.W + 650] >>> 24, cape + " has a hole");
                assertEquals(255, out[(y + ElytraArt.H / 2) * ElytraArt.W + 650] >>> 24, cape + " has a hole on the right");
            }
        }
    }

    /** How far the corners of the picture stand off the plane through its first, last and one more corner. */
    private static double bend(Outfit o, Motion.Pose pose) {
        List<double[]> all = new ArrayList<>();
        Brush none = new Brush((x, y, z, u, v, argb) -> { });
        o.drawBody(pose, false, none, new Brush((x, y, z, u, v, argb) -> all.add(new double[] {x, y, z})), none);
        double[] a = all.getFirst();
        double[] b = all.get(all.size() - 2);
        double[] c = all.getLast();
        double[] n = new double[3];
        for (int k = 0; k < 3; k++) {
            int i = (k + 1) % 3;
            int j = (k + 2) % 3;
            n[k] = (b[i] - a[i]) * (c[j] - a[j]) - (b[j] - a[j]) * (c[i] - a[i]);
        }
        double size = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
        return all.stream().mapToDouble(p -> Math.abs((p[0] - a[0]) * n[0] + (p[1] - a[1]) * n[1] + (p[2] - a[2]) * n[2]) / size)
                .max().orElseThrow();
    }

    static Stream<WorldTheme> themes() {
        return Stream.of(WorldTheme.values());
    }

    @ParameterizedTest
    @MethodSource("themes")
    void wholeOutfitsFitOnOneTexture(WorldTheme theme) {
        Visuals v = new Visuals();
        theme.wear(v);
        Outfit o = new Outfit(v);
        assertNotNull(o.repaint(1));
        assertNull(o.repaint(1), "nothing changed, so nothing to upload");
    }

    @ParameterizedTest
    @MethodSource("suits")
    void suitsLeaveTheFaceFreeAndMove(Visuals.Suit suit) {
        Visuals v = new Visuals();
        int[] first = SuitArt.pixels(suit, v, 0);
        assertTrue(SuitArt.frames(suit) > 1);
        assertFalse(Arrays.equals(first, SuitArt.pixels(suit, v, SuitArt.frames(suit) / 2)));
        // The face is the 8 x 8 square at 8, 8 of a skin. Eyes sit in its lower half.
        int scale = SuitArt.SIZE / 64;
        for (int y = 12 * scale; y < 14 * scale; y++) {
            for (int x = 9 * scale; x < 15 * scale; x++) {
                assertTrue(first[y * SuitArt.SIZE + x] >>> 24 < 60, suit + " covers the eyes");
            }
        }
    }

    static Stream<Visuals.Suit> suits() {
        return Stream.of(Visuals.Suit.values()).skip(1);
    }

    /** Every corner in the order it was drawn. */
    private static final class Path implements Brush.Sink {
        double[] at = new double[120_000];
        int count;

        @Override
        public void vertex(double x, double y, double z, float u, float v, int argb) {
            if (count + 3 > at.length) {
                at = Arrays.copyOf(at, at.length * 2);
            }
            at[count++] = x;
            at[count++] = y;
            at[count++] = z;
        }

        /** How much of it is further away than a trail gets in one picture. */
        double jumped(Path before) {
            int far = 0;
            for (int i = 0; i < count; i += 3) {
                far += Math.hypot(Math.hypot(at[i] - before.at[i], at[i + 1] - before.at[i + 1]), at[i + 2] - before.at[i + 2]) > 0.06 ? 1 : 0;
            }
            return far * 3.0 / count;
        }
    }

    /** A wave that is only as fast as the player would be thrown somewhere else whenever that speed changes. */
    @ParameterizedTest
    @EnumSource(value = Visuals.HeadCosmetic.class, mode = EnumSource.Mode.MATCH_ANY,
            names = {BANDS, "BRIM_HAT", "PIRATE_HAT"})
    void trailsNeverJumpWhenThePlayerStartsOrStopsRunning(Visuals.HeadCosmetic hat) {
        Visuals v = new Visuals();
        v.head = hat;
        Outfit outfit = new Outfit(v);
        Motion motion = new Motion();
        // The longer the game runs, the further a wrong wave jumps.
        long millis = 2_900_000;
        double z = 0;
        Path before = null;
        for (int tick = 0; tick < 100; tick++) {
            z += tick < 10 ? 0 : tick < 25 ? 0.216 : tick < 60 ? 0.28 : tick < 75 ? 0.12 : 0;
            motion.tick(0, 0, z, 0, true, false);
            for (int part = 0; part < 3; part++) {
                Path now = new Path();
                outfit.drawHead(motion.pose((part + 0.5) / 3, millis += 16), new Brush(now, Outfit.WHITE),
                        new Brush(new Probe(9), Outfit.WHITE), new Brush(new Probe(9), Outfit.WHITE));
                if (before != null && tick > 10) {
                    assertEquals(before.count, now.count);
                    assertTrue(now.jumped(before) < 0.01, hat + " jumps in tick " + tick);
                }
                before = now;
            }
        }
    }
}
