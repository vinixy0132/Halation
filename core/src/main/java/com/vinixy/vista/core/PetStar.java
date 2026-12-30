package com.vinixy.vista.core;

import com.vinixy.vista.core.Headgear.Place;

/** A star of shining foil on a string. Now and then a gust pulls at it. */
final class PetStar {
    private static final double U = PetMoves.U;
    private static final int STRING = 0xFFD9D4E6;
    private static final int GOLD = 0xFFEBAA28;

    private PetStar() {
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt star = Sculpt.of("px-pet-star", dye, paper);
        Sculpt neck = Sculpt.of("px-pet-star-neck", dye, paper);
        int light = dye.light(0xFF8148E0);
        double[][] line = new double[12][4];
        int[] white = new int[line.length];
        java.util.Arrays.fill(white, STRING);
        double[][] curl = new double[18][4];
        int[] gold = new int[curl.length];
        java.util.Arrays.fill(gold, GOLD);
        return (pose, on) -> {
            double t = pose.time;
            double s = PetMoves.since(t, 10.7, 4);
            // The gust pushes it down and aside, then it swings itself calm.
            double gust = Math.exp(-1.5 * s) * PetMoves.ease(s / 0.25) * (1 - PetMoves.ease((s - 3) / 1.5));
            double x = 0.64 + 0.035 * Math.sin(t * 0.7) + pose.swayX * 1.3 + 0.13 * gust * Math.cos(s * 5);
            double y = -1.03 + 0.028 * (Math.sin(t * 1.1) + 0.25 * Math.sin(t * 2.2 + 1)) + pose.swayY * 0.9 + 0.12 * pose.speed
                    + 0.1 * gust * Math.sin(s * 6.5);
            double z = 0.12 + 0.03 * Math.sin(t * 0.55 + 1) + Math.max(-0.05, pose.swayZ) * 2.4;
            double lean = Math.atan2(z - 0.05, 1.6) * 0.9;
            Place at = new Place(x, y, z).pitch(-lean).roll((x - 0.5) * 0.6 + 0.3 * gust * Math.sin(s * 5 + 0.6))
                    .yaw(0.5 * Math.sin(t * 0.43) + pose.swayX * 1.5 + 0.7 * gust * Math.sin(s * 4)).size(0.82);
            star.draw(on.solid(), at);
            // Two streaks of light slide over the foil, one from side to side and one with the gust.
            star.gleam(on.shine(), (argb, px, py, pz) -> Colors.fade(Colors.WHITE, Math.max(
                    streak(px * 0.8 + py * 0.6 - 1.5 * Math.sin(t * 0.43 + pz) * 0.35, 0.07) * 0.5,
                    streak(px * 0.8 + py * 0.6 + 0.5 - (t % 4.9) * 0.75, 0.13) * 0.8)));
            Place tie = new Place(0, 6.6 * U, 0);
            neck.draw(on.solid(), PetMoves.chain(tie, at));
            double[] knot = {0, 10.6 * U, 0};
            at.at(knot);
            for (int i = 0; i < line.length; i++) {
                double f = i / (line.length - 1.0);
                double sag = Math.sin(Math.PI * f) * (0.05 + 0.05 * gust);
                line[i][0] = knot[0] + (0.40 - knot[0]) * f + sag * Math.sin(t * 1.3 + f * 4);
                line[i][1] = knot[1] + (0.62 - knot[1]) * f;
                line[i][2] = knot[2] + (-0.02 - knot[2]) * f + sag;
                line[i][3] = 0.008;
            }
            on.solid().tube(Outfit.WHITE, line, white, 4);
            // The loose end of the ribbon is curled, the more the lower it hangs.
            for (int i = 0; i < curl.length; i++) {
                double f = i / (curl.length - 1.0);
                double a = f * 13 + t * 0.6;
                double wide = 0.012 + 0.03 * f;
                curl[i][0] = knot[0] + 0.05 * f + wide * Math.cos(a) + 0.05 * f * f * Math.sin(t * 1.7 - f * 2);
                curl[i][1] = knot[1] + 0.26 * f;
                curl[i][2] = knot[2] + wide * Math.sin(a) + f * f * (0.03 + pose.swayZ * 0.7);
                curl[i][3] = 0.011 * (1 - 0.6 * f);
            }
            on.solid().tube(Outfit.WHITE, curl, gold, 3);
            on.soft().billboard(Atlas.Sprite.GLOW, x, y, z, 0.52, 0, Colors.fade(light, 0.16));
        };
    }

    private static double streak(double away, double wide) {
        double d = Math.max(0, 1 - Math.abs(away) / wide);
        return d * d * (3 - 2 * d);
    }
}
