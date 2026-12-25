package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vinixy.vista.core.Weapons.Kind;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class WeaponsTest {
    private static final double FRAME = 1 / 60.0;

    /** A sword in the usual shape: blade, guard, grip and pommel on the rising diagonal. */
    private static int[] sword() {
        int[] out = new int[256];
        for (int i = 0; i < 256; i++) {
            int along = i % 16 + 15 - i / 16;
            int off = i % 16 - 15 + i / 16;
            boolean guard = along >= 9 && along <= 12 && Math.abs(off) <= 7;
            boolean blade = along > 12 && Math.abs(off) <= 2;
            boolean grip = along < 9 && Math.abs(off) <= 1;
            if (guard || blade || grip) {
                out[i] = grip ? 0xFF6B4A22 : Math.abs(off) == 2 ? 0xFF2A2A30 : off < 0 ? 0xFFF4F4F4 : 0xFFB8BCC4;
            }
        }
        return out;
    }

    private static FinishPaint paint(Finish finish, int seed, double wear) {
        return new FinishPaint(sword(), 16, Kind.SWORD, finish, seed, wear);
    }

    private static double difference(int[] a, int[] b) {
        double sum = 0;
        for (int i = 0; i < a.length; i++) {
            for (int shift = 0; shift < 24; shift += 8) {
                sum += Math.abs((a[i] >> shift & 255) - (b[i] >> shift & 255));
            }
        }
        return sum / a.length / 3;
    }

    @Test
    void thereAreManyFinishesAndNoTwoLookAlike() {
        List<int[]> seen = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (Finish f : Finish.values()) {
            int[] picture = paint(f, 7, 0).at(0).color();
            for (int[] other : seen) {
                assertTrue(difference(picture, other) > 3, f + " looks like another one");
            }
            seen.add(picture);
            assertTrue(names.add(f.title));
        }
        assertTrue(seen.size() > 16);
    }

    @ParameterizedTest
    @EnumSource(Finish.class)
    void paintingKeepsTheOutlineOfTheItem(Finish finish) {
        for (Kind kind : Kind.values()) {
            FinishPaint paint = new FinishPaint(sword(), 16, kind, finish, 123, 0.4);
            FinishPaint.Picture picture = paint.at(0.7);
            int[] item = sword();
            for (int i = 0; i < picture.color().length; i++) {
                int from = item[i / picture.size() * 16 / picture.size() * 16 + i % picture.size() * 16 / picture.size()];
                assertEquals(from >>> 24, picture.color()[i] >>> 24);
                assertTrue(from != 0 || picture.glow()[i] == 0);
            }
        }
    }

    @Test
    void noFinishLeavesTheItemAsItIs() {
        FinishPaint.Picture picture = paint(Finish.NONE, 7, 1).at(0);
        for (int i = 0; i < picture.color().length; i++) {
            assertEquals(sword()[i / 64 / 4 * 16 + i % 64 / 4], picture.color()[i]);
        }
        assertFalse(picture.glows());
    }

    @ParameterizedTest
    @EnumSource(value = Finish.class, names = "NONE", mode = EnumSource.Mode.EXCLUDE)
    void theSeedMovesThePatternButTheSameSeedStaysTheSame(Finish finish) {
        int[] one = paint(finish, 7, 0).at(0).color();
        assertArrayEquals(one, paint(finish, 7, 0).at(0).color());
        assertTrue(difference(one, paint(finish, 500, 0).at(0).color()) > 0.4, finish + " ignores the seed");
    }

    @ParameterizedTest
    @EnumSource(value = Finish.class, names = "NONE", mode = EnumSource.Mode.EXCLUDE)
    void wearOnlyEverTakesPaintAway(Finish finish) {
        int[] plain = paint(Finish.NONE, 7, 0).at(0).color();
        int all = 0;
        for (int argb : plain) {
            all += argb != 0 ? 1 : 0;
        }
        boolean[] bare = new boolean[plain.length];
        int last = 0;
        for (double wear : new double[] {0, 0.3, 0.6, 1}) {
            int[] now = paint(finish, 7, wear).at(0).color();
            int count = 0;
            for (int i = 0; i < now.length; i++) {
                boolean shows = plain[i] != 0 && now[i] == plain[i];
                assertTrue(shows || !bare[i] || wear == 0.3, "paint came back");
                bare[i] = shows;
                count += shows ? 1 : 0;
            }
            assertTrue(wear > 0 || count < all * 0.03, finish + " is not whole when it is new");
            assertTrue(count >= last || wear == 0.3);
            last = count;
        }
        assertTrue(last > all * 0.4 && last < all * 0.97, finish + " worn off: " + (double) last / all);
    }

    @ParameterizedTest
    @EnumSource(Finish.class)
    void movingFinishesRunInACircleWithoutAJump(Finish finish) {
        FinishPaint paint = paint(finish, 7, 0);
        if (!finish.moves()) {
            assertArrayEquals(paint.at(0).color(), paint.at(1.3).color());
            return;
        }
        int frames = finish.loop * 15;
        double most = 0;
        int[] before = paint.at(0).color();
        for (int i = 1; i < frames; i++) {
            int[] now = paint.at(i / 15.0).color();
            most = Math.max(most, difference(before, now));
            before = now;
        }
        assertTrue(most > 0, finish + " does not move");
        assertTrue(difference(before, paint.at(finish.loop).color()) <= most, finish + " jumps when it starts over");
        assertArrayEquals(paint.at(0).color(), paint.at(finish.loop).color());
    }

    @Test
    void theTridentModelIsPaintedOnlyWhereItHasBoxes() {
        int[] texture = new int[32 * 32];
        java.util.Arrays.fill(texture, 0xFF55AA99);
        FinishPaint paint = FinishPaint.trident(texture, 32, Finish.EVENGLOW, 7, 0);
        FinishPaint.Picture picture = paint.at(0);
        assertEquals(128, picture.size());
        assertEquals(0xFF55AA99, picture.color()[127 * 128 + 127]);
        assertTrue(picture.color()[40 * 128 + 6] != 0xFF55AA99);
    }

    @Test
    void thePlateFitsOnTheBlade() {
        double[] at = paint(Finish.EVENGLOW, 7, 0).plate(15, 8);
        assertNotNull(at);
        assertTrue(at[0] > 0.4 && at[1] < 0.6, "beyond the guard");
        WeaponPlate.Picture plate = WeaponPlate.counter(7, Finish.EVENGLOW);
        assertEquals(plate.width(), WeaponPlate.counter(128, Finish.EVENGLOW).width());
        assertTrue(difference(plate.color(), WeaponPlate.counter(8, Finish.EVENGLOW).color()) > 0);
        assertEquals(WeaponPlate.counter(2_000_000, Finish.EVENGLOW).width(),
                WeaponPlate.counter(12_345, Finish.EVENGLOW).width());
    }

    @Test
    void namesAreCleanedForThePlate() {
        Weapons w = new Weapons();
        w.name = "  Älter & kälter als Eis 99 ";
        assertTrue(w.plateName().length() <= Weapons.NAME_LENGTH);
        assertTrue(w.plateName().chars().allMatch(c -> WeaponPlate.LETTERS.indexOf(c) >= 0));
        WeaponPlate.name(w.plateName(), Finish.EVENGLOW);
    }

    @Test
    void settingsSurviveSaving(@TempDir Path folder) throws IOException {
        VistaSettings s = new VistaSettings();
        s.weapons.finish(Kind.MACE, Finish.MAGMA_VEIN);
        s.weapons.kills(Kind.BOW, 41);
        s.weapons.name = "Rook = 7";
        s.weapons.wear = 0.25;
        s.weapons.inspect = Inspect.Style.FLIP;
        Path file = folder.resolve("a.properties");
        s.save(file);
        Weapons w = VistaSettings.load(file).weapons;
        assertEquals(Finish.MAGMA_VEIN, w.mace);
        assertEquals(41, w.kills(Kind.BOW));
        assertEquals("Rook = 7", w.name);
        assertEquals(0.25, w.wear);
        assertEquals(Inspect.Style.FLIP, w.inspect);
        Files.writeString(file, "weapons.finish.sword=GONE\nweapons.wear=9\n");
        Weapons broken = VistaSettings.load(file).weapons;
        assertEquals(new Weapons().sword, broken.sword);
        assertEquals(1, broken.wear);
    }

    // ---- Inspecting

    @ParameterizedTest
    @EnumSource(value = Inspect.Style.class, names = "RANDOM", mode = EnumSource.Mode.EXCLUDE)
    void everyInspectStartsAndEndsAtRestAndMovesSmoothly(Inspect.Style style) {
        for (Kind kind : Kind.values()) {
            double end = Inspect.seconds(style, kind);
            assertEquals(InspectPose.REST, Inspect.pose(style, kind, 0));
            assertEquals(InspectPose.REST, Inspect.pose(style, kind, end));
            InspectPose before = InspectPose.REST;
            double far = 0;
            for (double t = 0; t <= end + FRAME; t += FRAME) {
                InspectPose now = Inspect.pose(style, kind, t);
                assertTrue(now.shift(before) < 0.09, style + " " + kind + " moves " + now.shift(before) + " at " + t);
                assertTrue(now.turn(before) < 26, style + " " + kind + " turns " + now.turn(before) + " at " + t);
                far = Math.max(far, now.shift(InspectPose.REST));
                before = now;
            }
            assertTrue(far > 0.3, "the weapon is hardly raised");
        }
    }

    @Test
    void heavyWeaponsTakeLonger() {
        for (Inspect.Style style : Inspect.Style.values()) {
            assertTrue(Inspect.seconds(style, Kind.MACE) > Inspect.seconds(style, Kind.AXE));
            assertTrue(Inspect.seconds(style, Kind.AXE) > Inspect.seconds(style, Kind.SWORD));
        }
    }

    @Test
    void cancelIsBackInAFewFramesFromAnywhere() {
        for (Inspect.Style style : Inspect.Style.values()) {
            for (double when = 0.1; when < 3; when += 0.13) {
                InspectMotion motion = new InspectMotion();
                motion.press(style, Kind.SWORD, 0.5);
                InspectPose before = InspectPose.REST;
                for (double t = 0; t < when; t += FRAME) {
                    before = motion.advance(FRAME, false, s -> { });
                }
                motion.cancel();
                assertFalse(motion.looking());
                InspectPose now = before;
                for (double t = 0; t < InspectMotion.CANCEL; t += FRAME) {
                    now = motion.advance(FRAME, true, s -> { });
                }
                assertEquals(InspectPose.REST, now, style + " cancelled at " + when);
            }
        }
        assertTrue(InspectMotion.CANCEL <= 0.12);
    }

    @Test
    void holdingTheKeyKeepsTheWeaponRaised() {
        InspectMotion motion = new InspectMotion();
        motion.press(Inspect.Style.CLASSIC, Kind.SWORD, 0);
        InspectPose before = InspectPose.REST;
        for (int i = 0; i < 60 * 12; i++) {
            InspectPose now = motion.advance(FRAME, true, s -> { });
            assertTrue(now.turn(before) < 26 && now.shift(before) < 0.09);
            before = now;
        }
        assertTrue(motion.looking());
        assertTrue(before.shift(InspectPose.REST) > 0.3);
        for (int i = 0; i < 60 * 4; i++) {
            InspectPose now = motion.advance(FRAME, false, s -> { });
            assertTrue(now.turn(before) < 26 && now.shift(before) < 0.09);
            before = now;
        }
        assertFalse(motion.looking());
        assertEquals(InspectPose.REST, before);
    }

    @Test
    void twoQuickPressesStartOverAndOnePressDoesNot() {
        InspectMotion motion = new InspectMotion();
        int[] sounds = new int[1];
        motion.press(Inspect.Style.CLASSIC, Kind.SWORD, 0);
        for (int i = 0; i < 36; i++) {
            motion.advance(FRAME, false, s -> sounds[0]++);
        }
        assertEquals(1, sounds[0]);
        motion.press(Inspect.Style.CLASSIC, Kind.SWORD, 0);
        InspectPose before = motion.advance(FRAME, false, s -> sounds[0]++);
        assertEquals(1, sounds[0], "one press must not start over");
        motion.press(Inspect.Style.CLASSIC, Kind.SWORD, 0);
        for (int i = 0; i < 30; i++) {
            InspectPose now = motion.advance(FRAME, false, s -> sounds[0]++);
            assertTrue(now.turn(before) < 40 && now.shift(before) < 0.12, "jumps when it starts over");
            before = now;
        }
        assertEquals(2, sounds[0]);
    }

    @Test
    void drawingComesFromBelowAndEndsAtRest() {
        InspectMotion motion = new InspectMotion();
        motion.draw(Kind.SWORD);
        assertFalse(motion.looking());
        InspectPose now = motion.advance(FRAME, false, s -> { });
        assertTrue(now.y() < -0.4);
        for (int i = 0; i < 60; i++) {
            now = motion.advance(FRAME, false, s -> { });
        }
        assertEquals(InspectPose.REST, now);
        assertEquals(0, motion.caption());
    }
}
