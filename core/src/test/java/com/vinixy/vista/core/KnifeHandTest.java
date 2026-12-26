package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KnifeHandTest {
    private static final double STEP = 1 / 120.0;

    @Test
    void everyKnifeHasAHandThatHoldsIt() {
        for (Knife knife : Knife.values()) {
            KnifeHand hand = KnifeHand.of(knife);
            assertTrue(hand.right.all().length > 0);
            assertEquals(hand.width * hand.height, hand.pixels().length);
            if (knife == Knife.NONE) {
                continue;
            }
            // Its surface comes close to the wrist that the sleeve turns around.
            double[] wrist = KnifeHand.wrist(knife, false);
            double near = 99;
            float[] p = hand.right.all();
            for (int c = 0; c < p.length; c += KnifeMesh.STRIDE) {
                near = Math.min(near, Math.hypot(Math.hypot(p[c] - wrist[0], p[c + 1] - wrist[1]), p[c + 2] - wrist[2]));
            }
            assertTrue(near > 6 && near < 11, knife + " " + near);
        }
    }

    /** A slash takes the hand far away from the elbow, and the end of the sleeve must stay beside the screen. */
    @Test
    void theSleeveIsLongEnough() {
        float[] p = KnifeHand.of(Knife.NONE).right.all();
        double far = 0;
        for (int c = 0; c < p.length; c += KnifeMesh.STRIDE) {
            far = Math.max(far, p[c + 1]);
        }
        assertTrue(far > 230, "ends at " + far);
    }

    /** Attacks take the knife far out, and the arm must not look as if it stretches. */
    @Test
    void noArmGetsLongerThanAnArm() {
        double unit = 0.68 / 104;
        double[] elbow = {0.95, -0.62, -0.25};
        double[] last = null;
        for (double far = 0; far <= 1; far += 0.002) {
            double[] wrist = {0.61 - 0.89 * far, -0.33 - 0.22 * far, -0.56 - 0.85 * far};
            double[] arm = KnifeHand.arm(elbow, wrist);
            double[] hand = {wrist[0] + arm[3], wrist[1] + arm[4], wrist[2] + arm[5]};
            assertTrue(Math.hypot(Math.hypot(hand[0] - arm[0], hand[1] - arm[1]), hand[2] - arm[2]) / unit < 146, "at " + far);
            if (last != null) {
                assertTrue(Math.hypot(Math.hypot(hand[0] - last[0], hand[1] - last[1]), hand[2] - last[2]) < 0.004,
                        "jumps at " + far);
            }
            last = hand;
        }
        double[] still = KnifeHand.arm(elbow, new double[] {0.61, -0.33, -0.56});
        assertEquals(0, Math.abs(still[3]) + Math.abs(still[4]) + Math.abs(still[5]), 1e-9);
    }

    @Test
    void noWristBendsTooFar() {
        assertEquals(0, KnifeHand.unbent(60), 1e-9);
        double last = 0;
        for (double bend = 0; bend <= 180; bend++) {
            double left = bend - KnifeHand.unbent(bend);
            assertTrue(left <= 98 && left >= last, bend + " leaves " + left);
            last = left;
        }
    }

    @Test
    void theLeftHandMirrorsTheRight() {
        KnifeHand hand = KnifeHand.of(Knife.HUNTING);
        double[] sums = new double[6];
        for (int c = 0; c < hand.right.all().length; c += KnifeMesh.STRIDE) {
            for (int k = 0; k < 6; k++) {
                sums[k] += hand.right.all()[c + k] - (k % 3 == 2 ? -1 : 1) * hand.left.all()[c + k];
            }
        }
        assertArrayEquals(new double[6], sums, 0.2);
        // Seen from outside, the corners of both go around the same way.
        assertTrue(facing(hand.right) > 0.95 && facing(hand.left) > 0.95);
        for (int i = 0; i < hand.left.same().length; i++) {
            for (int k = 0; k < 6; k++) {
                assertEquals(hand.left.all()[i * KnifeMesh.STRIDE + k],
                        hand.left.all()[hand.left.firsts()[hand.left.same()[i]] + k]);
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
            assertEquals(KnifeMoves.rest(knife), KnifeMoves.held(knife, true, 1));
            assertTrue(KnifeMoves.held(knife, true, 0).turn(KnifeMoves.rest(knife)) > 20);
        }
    }

    @Test
    void theSwitchIsKept(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("vista.properties");
        VistaSettings settings = new VistaSettings();
        assertTrue(settings.weapons.hand);
        settings.weapons.hand = false;
        settings.save(file);
        assertFalse(VistaSettings.load(file).weapons.hand);
    }
}
