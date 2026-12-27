package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KnifeHandTest {
    private static final double STEP = 1 / 120.0;

    @Test
    void everyKnifeHasAHandThatHoldsIt() {
        for (Knife knife : Knife.values()) {
            KnifeHand hand = KnifeHand.of(knife);
            assertEquals(hand.width * hand.height, hand.pixels(0x6A45CC, SkinColor.USUAL).length);
            for (boolean left : new boolean[] {false, true}) {
                // Its surface comes close to the wrist that the arm turns around.
                double[] wrist = KnifeHand.wrist(knife, left);
                double near = 99;
                float[] p = hand.part(left).all();
                for (int c = 0; c < p.length; c += KnifeMesh.STRIDE) {
                    near = Math.min(near, away(p, c, wrist));
                }
                assertTrue(near > 5 && near < 11, knife + " " + near);
            }
        }
    }

    private static double away(float[] p, int c, double[] from) {
        return Math.hypot(Math.hypot(p[c] - from[0], p[c + 1] - from[1]), p[c + 2] - from[2]);
    }

    /** A slash takes the hand far away from the elbow, and the end of the arm must stay beside the screen. */
    @Test
    void theArmIsLongEnough() {
        float[] p = KnifeHand.arm().part(false).all();
        double far = 0;
        double near = 99;
        for (int c = 0; c < p.length; c += KnifeMesh.STRIDE) {
            far = Math.max(far, p[c + 1]);
            near = Math.min(near, p[c + 1]);
        }
        assertTrue(far > 230, "ends at " + far);
        assertTrue(near > 2 && near < 9, "begins at " + near);
    }

    /** The end of the glove goes with the arm, the fingers stay around the handle, and nothing is left over afterwards. */
    @Test
    void theGloveBendsAtTheWrist() {
        for (Knife knife : Knife.values()) {
            for (boolean left : new boolean[] {false, true}) {
                KnifeHand hand = KnifeHand.of(knife);
                KnifeMesh.Part part = hand.part(left);
                float[] still = part.all().clone();
                double[] rest = KnifeHand.towards(knife, left);
                double[] wrist = KnifeHand.wrist(knife, left);
                assertFalse(hand.bend(left, rest.clone(), new double[5]));
                double c = Math.cos(Math.toRadians(40));
                double s = Math.sin(Math.toRadians(40));
                double[] bent = {rest[0] * c - rest[1] * s, rest[0] * s + rest[1] * c, rest[2]};
                assertTrue(hand.bend(left, bent, new double[5]));
                int moved = 0;
                for (int i : part.firsts()) {
                    double before = 0;
                    double after = 0;
                    double length = 0;
                    for (int k = 0; k < 3; k++) {
                        before += (still[i + k] - wrist[k]) * rest[k];
                        after += (part.all()[i + k] - wrist[k]) * bent[k];
                        length += part.all()[i + 3 + k] * part.all()[i + 3 + k];
                    }
                    assertEquals(away(still, i, wrist), away(part.all(), i, wrist), 1e-3);
                    assertEquals(1, length, 0.05);
                    if (before < -3) {
                        assertEquals(still[i], part.all()[i]);
                    } else if (before > 8) {
                        // The band has turned all the way and still lies around the arm.
                        assertEquals(before, after, 1e-3);
                        moved++;
                    }
                }
                assertTrue(moved > 30, knife + " " + moved);
                double[] back = KnifeHand.back(knife, left, bent);
                assertEquals(0, back[0] * bent[0] + back[1] * bent[1] + back[2] * bent[2], 0.01);
                assertEquals(1, Math.hypot(Math.hypot(back[0], back[1]), back[2]), 1e-9);
                assertTrue(hand.bend(left, rest, new double[5]));
                for (int i : part.firsts()) {
                    assertEquals(still[i], part.all()[i], 1e-3F);
                }
            }
        }
    }

    /** Every finger opens on its own, no bone gets longer, and closed it is exactly as it was made. */
    @Test
    void theFingersOpen() {
        for (Knife knife : Knife.values()) {
            for (boolean left : new boolean[] {false, true}) {
                KnifeHand hand = KnifeHand.of(knife);
                KnifeMesh.Part part = hand.part(left);
                float[] still = part.all().clone();
                double[] rest = KnifeHand.towards(knife, left);
                double[][][] joints = FingerJoints.joints(knife, left);
                int[] corners = new FingerJoints(part, knife, left, KnifeHand.wrist(knife, left)).corners();
                for (int f = 0; f < 5; f++) {
                    assertTrue(corners[f] > 80, knife + " finger " + f + " has " + corners[f]);
                    double[] open = new double[5];
                    open[f] = 1;
                    assertTrue(hand.bend(left, rest, open));
                    double tip = 0;
                    double others = 0;
                    for (int i : part.firsts()) {
                        double moved = away(part.all(), i, new double[] {still[i], still[i + 1], still[i + 2]});
                        double length = 0;
                        for (int k = 3; k < 6; k++) {
                            length += part.all()[i + k] * part.all()[i + k];
                        }
                        assertTrue(length > 0.3 && length < 1.1, knife + " " + f + " " + length);
                        if (away(still, i, joints[f][3]) < 5) {
                            tip = Math.max(tip, moved);
                        }
                        if (away(still, i, joints[(f + 2) % 4][3]) < 4 && f < 4) {
                            others = Math.max(others, moved);
                        }
                    }
                    assertTrue(tip > 9, knife + " finger " + f + " moves " + tip);
                    assertEquals(0, others, 1e-3, knife + " finger " + f + " takes another one along");
                    assertTrue(hand.bend(left, rest, new double[5]));
                    for (int i : part.firsts()) {
                        assertEquals(still[i], part.all()[i], 1e-4F);
                    }
                }
            }
        }
    }

    /** The fingers of every move take part in it, and never jerk, whatever the picture rate is. */
    @Test
    void theFingersMoveSmoothly() {
        for (Knife knife : Knife.values()) {
            for (Inspect.Style style : new Inspect.Style[] {Inspect.Style.CLASSIC, Inspect.Style.SPIN, Inspect.Style.FLIP,
                Inspect.Style.TOSS, null}) {
                if (knife == Knife.NONE) {
                    continue;
                }
                double[] ends = new double[2];
                for (int rate : new int[] {60, 240}) {
                    InspectMotion motion = new InspectMotion();
                    motion.inHand(true);
                    if (style == null) {
                        motion.draw(Weapons.Kind.SWORD, knife);
                    } else {
                        motion.press(style, Weapons.Kind.SWORD, knife, 0);
                    }
                    double[] last = motion.fingers();
                    double[] speed = new double[5];
                    double most = 0;
                    for (int n = 0; n < 6 * rate; n++) {
                        motion.advance(1.0 / rate, false, s -> { });
                        double[] now = motion.fingers();
                        for (int f = 0; f < 5; f++) {
                            double fast = (now[f] - last[f]) * rate;
                            assertTrue(now[f] > -0.01 && now[f] < 1.15, knife + " " + style + " " + now[f]);
                            assertTrue(Math.abs(fast) < 22, knife + " " + style + " finger " + f + " goes " + fast + " at " + n);
                            assertTrue(rate < 100 || n == 0 || Math.abs(fast - speed[f]) < 3.2, knife + " " + style + " jerks at " + n);
                            speed[f] = fast;
                            most = Math.max(most, now[f]);
                        }
                        last = now;
                        ends[rate / 240] += now[2] / rate;
                    }
                    assertTrue(most > 0.25, knife + " " + style + " opens only " + most);
                }
                assertEquals(ends[0], ends[1], 0.03, knife + " " + style);
            }
        }
    }

    @Test
    void glovesAndArmsHaveTheirOwnColours() {
        KnifeHand hand = KnifeHand.of(Knife.KARAMBIT);
        assertFalse(java.util.Arrays.equals(hand.pixels(0x6A45CC, 0), hand.pixels(0xCC4545, 0)));
        assertArrayEquals(hand.pixels(0x6A45CC, 0), hand.pixels(0x6A45CC, 0xFFFFFF));
        KnifeHand arm = KnifeHand.arm();
        assertFalse(java.util.Arrays.equals(arm.pixels(0, 0xE0B090), arm.pixels(0, 0x5A3825)));
        for (Brand brand : Brand.values()) {
            int c = KnifeHand.leather(brand.accent);
            int most = Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255));
            assertTrue(c >>> 24 == 0 && most > 90 && most < 219, brand + " " + Integer.toHexString(c));
        }
    }

    /** Attacks take the knife far out, and the arm must not look as if it stretches. */
    @Test
    void noArmGetsLongerThanAnArm() {
        double unit = 0.68 / 104;
        double[] elbow = {1.02, -0.67, -0.24};
        double[] last = null;
        for (double far = 0; far <= 1; far += 0.002) {
            double[] wrist = {0.54 - 0.82 * far, -0.35 - 0.20 * far, -0.76 - 0.65 * far};
            double[] arm = KnifeHand.arm(elbow, wrist);
            double[] hand = {wrist[0] + arm[3], wrist[1] + arm[4], wrist[2] + arm[5]};
            assertTrue(Math.hypot(Math.hypot(hand[0] - arm[0], hand[1] - arm[1]), hand[2] - arm[2]) / unit < 163, "at " + far);
            if (last != null) {
                assertTrue(Math.hypot(Math.hypot(hand[0] - last[0], hand[1] - last[1]), hand[2] - last[2]) < 0.004,
                        "jumps at " + far);
            }
            last = hand;
        }
        double[] still = KnifeHand.arm(elbow, new double[] {0.54, -0.35, -0.76});
        assertEquals(0, Math.abs(still[3]) + Math.abs(still[4]) + Math.abs(still[5]), 1e-9);
    }

    @Test
    void noWristBendsTooFar() {
        assertEquals(0, KnifeHand.unbent(50), 1e-9);
        double last = 0;
        for (double bend = 0; bend <= 180; bend++) {
            double left = bend - KnifeHand.unbent(bend);
            assertTrue(left <= 81 && left >= last, bend + " leaves " + left);
            last = left;
        }
    }

    @Test
    void theLeftHandMirrorsTheRight() {
        KnifeHand hand = KnifeHand.of(Knife.HUNTING);
        double[] sums = new double[6];
        for (int c = 0; c < hand.part(false).all().length; c += KnifeMesh.STRIDE) {
            for (int k = 0; k < 6; k++) {
                sums[k] += hand.part(false).all()[c + k] - (k % 3 == 2 ? -1 : 1) * hand.part(true).all()[c + k];
            }
        }
        assertArrayEquals(new double[6], sums, 0.2);
        // Seen from outside, the corners of both go around the same way.
        assertTrue(facing(hand.part(false)) > 0.95 && facing(hand.part(true)) > 0.95);
        for (int i = 0; i < hand.part(true).same().length; i++) {
            for (int k = 0; k < 6; k++) {
                assertEquals(hand.part(true).all()[i * KnifeMesh.STRIDE + k],
                        hand.part(true).all()[hand.part(true).firsts()[hand.part(true).same()[i]] + k]);
            }
        }
    }

    /** How many surfaces go around the way their direction says. */
    private static double facing(KnifeMesh.Part part) {
        float[] p = part.all();
        int good = 0;
        int all = 0;
        for (int q = 0; q < p.length; q += 4 * KnifeMesh.STRIDE) {
            double[] n = new double[3];
            for (int k = 0; k < 3; k++) {
                int a = (k + 1) % 3;
                int b = (k + 2) % 3;
                int c = q + 2 * KnifeMesh.STRIDE;
                int d = q + 3 * KnifeMesh.STRIDE;
                n[k] = (p[c + a] - p[q + a]) * (p[d + b] - p[q + KnifeMesh.STRIDE + b])
                        - (p[c + b] - p[q + b]) * (p[d + a] - p[q + KnifeMesh.STRIDE + a]);
            }
            all++;
            good += n[0] * p[q + 3] + n[1] * p[q + 4] + n[2] * p[q + 5] >= 0 ? 1 : 0;
        }
        return (double) good / all;
    }

    /** From the usual hold into a move and back, and out of it at any time, without a jump. */
    @Test
    void theHoldNeverJumps() {
        for (Knife knife : Knife.values()) {
            if (knife == Knife.NONE) {
                continue;
            }
            for (Inspect.Style style : new Inspect.Style[] {Inspect.Style.CLASSIC, Inspect.Style.SPIN, Inspect.Style.FLIP}) {
                for (double stop : new double[] {0.3, 0.9, 99}) {
                    InspectMotion motion = new InspectMotion();
                    motion.inHand(stop > 0.5);
                    motion.press(style, Weapons.Kind.SWORD, knife, 0);
                    double before = 0;
                    double loose = 0;
                    boolean stopped = false;
                    for (double t = 0; t < 12; t += STEP) {
                        if (t > stop && !stopped) {
                            motion.cancel();
                            stopped = true;
                        }
                        motion.advance(STEP, false, s -> { });
                        assertTrue(Math.abs(motion.moving() - before) < 0.16, knife + " " + style + " at " + t);
                        assertTrue(Math.abs(motion.loose() - loose) < 0.12, knife + " " + style + " at " + t);
                        before = motion.moving();
                        loose = motion.loose();
                    }
                    assertEquals(0, motion.moving(), knife + " " + style);
                    assertEquals(0, motion.loose(), knife + " " + style);
                }
            }
            for (boolean hand : new boolean[] {false, true}) {
                InspectPose still = KnifeMoves.held(knife, hand, 0);
                if (hand && knife == Knife.KARAMBIT) {
                    // Its moves are made for the reverse grip and start from it.
                    assertEquals(still, KnifeMoves.held(knife, true, 1));
                } else {
                    assertEquals(KnifeMoves.rest(knife), KnifeMoves.held(knife, hand, 1));
                    assertTrue(still.turn(KnifeMoves.rest(knife)) > 20);
                }
            }
        }
    }

    /** No move takes the hand in reverse grip further than an arm reaches, or beside the screen. */
    @Test
    void theReverseGripStaysInSight() {
        for (Inspect.Style style : Inspect.Style.values()) {
            InspectMotion motion = new InspectMotion();
            motion.inHand(true);
            motion.press(style, Weapons.Kind.SWORD, Knife.KARAMBIT, 0.1);
            InspectPose last = InspectPose.REST;
            while (motion.playing()) {
                InspectPose p = motion.advance(STEP, false, s -> { });
                assertTrue(Math.abs(p.x()) < 0.7 && Math.abs(p.y()) < 0.7 && Math.abs(p.z()) < 0.7, style + " " + p);
                assertTrue(p.shift(last) < 0.05, style + " jumps");
                last = p;
            }
        }
    }

    @Test
    void theSwitchesAreKept(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("vista.properties");
        VistaSettings settings = new VistaSettings();
        assertEquals(Weapons.Hands.TWO, settings.weapons.hands);
        assertTrue(settings.weapons.arms);
        for (Weapons.Hands hands : Weapons.Hands.values()) {
            settings.weapons.hands = hands;
            settings.weapons.arms = hands != Weapons.Hands.ONE;
            settings.save(file);
            VistaSettings back = VistaSettings.load(file);
            assertEquals(hands, back.weapons.hands);
            assertEquals(hands != Weapons.Hands.ONE, back.weapons.arms);
        }
        // Whoever switched the hand off in an older version does not get two now.
        Files.writeString(file, "weapons.hand=false\n");
        assertEquals(Weapons.Hands.NONE, VistaSettings.load(file).weapons.hands);
        Files.writeString(file, "weapons.hand=true\n");
        assertEquals(Weapons.Hands.TWO, VistaSettings.load(file).weapons.hands);
    }
}
