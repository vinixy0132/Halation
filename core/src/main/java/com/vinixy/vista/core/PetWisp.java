package com.vinixy.vista.core;

import com.vinixy.vista.core.Headgear.Place;

/** A blue flame with calm eyes. Every now and then it burns down to an ember and lights itself again. */
final class PetWisp {
    private static final double U = PetMoves.U;
    /** As long as a round of looking around, so that it happens while the face is turned to the viewer. */
    private static final double EVERY = 13;

    private PetWisp() {
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt fire = Sculpt.of("px-pet-wisp", dye, paper);
        Sculpt eye = Sculpt.of("px-pet-wisp-eye", dye, paper);
        int light = dye.light(0xFF3BB9FA);
        int pale = Colors.mix(light, Colors.WHITE, 0.6);
        return (pose, on) -> {
            double t = pose.time;
            double s = PetMoves.since(t, EVERY, 6.7);
            double low = PetMoves.hold(s, 0.1, 0.7, 1.35, 1.7);
            double flare = PetMoves.ease((s - 1.35) / 0.25) * Math.exp(-2.2 * Math.max(0, s - 1.6)) * (1 - PetMoves.ease((s - 3) / 1.5));
            double tall = 1 - 0.72 * low + 0.45 * flare;
            double big = 1 - 0.5 * low + 0.12 * flare;
            double bright = 1 - 0.55 * low;
            Place body = PetMoves.hover(pose, 0.024, 1.9, 0.05 * flare - 0.05 * low).pitch(-Math.max(-0.1, pose.swayZ) * 1.6)
                    .roll(pose.swayX * 1.5).yaw(PetMoves.look(t)).size(0.6 * big);
            Voxels.Bend burn = p -> {
                double up = Math.max(0, -p[1]) / (23 * U);
                double way = Math.atan2(p[0], -p[2]);
                // The tongues rise and fall in turn, and the long one follows every turn late.
                p[1] *= p[1] < 0 ? tall * (1 + 0.16 * Math.sin(way * 3 + t * 5.3) * Math.min(1, up * 2)) : 1;
                double wave = 1 + 0.09 * Math.min(1, up * 3) * Math.sin(way * 2 + up * 8 - t * 6.4);
                p[0] = p[0] * wave + up * up * (0.10 * Math.sin(t * 2.9 - up * 3.6) + pose.swayX * 1.1);
                p[2] = p[2] * wave + up * up * (0.06 * Math.sin(t * 2.3 - up * 3 + 1) + 0.04);
                body.at(p);
            };
            int dim = Colors.mix(0xFF3A3A66, Colors.WHITE, bright);
            fire.draw(on.solid(), burn, (argb, x, y, z) -> dim);
            fire.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                    bright * (0.5 + 0.3 * flare + 0.3 * Math.sin(-y * 14 - t * 5 + 1.4 * Math.sin(Math.atan2(x, -z) * 2)))));
            double wide = 1 + 0.25 * flare;
            double open = PetMoves.open(t) * (1 - 0.9 * PetMoves.hold(s, 0, 0.35, 1.4, 1.55)) * wide;
            double ahead = Math.clamp((PetMoves.look(t + 0.22) - PetMoves.look(t)) * 1.5, -1, 1);
            for (int i = -1; i <= 1; i += 2) {
                // Tilted a little towards each other, which gives them their calm look.
                Place at = new Place((i * 2.9 + ahead) * U, 0.2 * U, -8.0 * U).yaw(i * 0.33).roll(i * -0.12).size(wide, open, 1);
                eye.draw(on.solid(), PetMoves.chain(at, body));
                eye.glow(on.shine(), null);
            }
            double[] c = {0, 0, 0};
            body.at(c);
            PetMoves.glow(on.soft(), c, 0.4 + 0.12 * flare, Colors.fade(light, (0.26 + 0.04 * Math.sin(t * 7)) * bright + 0.25 * flare));
            for (int i = 0; i < 8; i++) {
                double life = (t * 0.55 + i * 0.382) % 1;
                double a = i * 2.4;
                double much = Math.min(1, life * 7) * (1 - life) * bright;
                PetMoves.cube(on.soft(), c[0] + Math.sin(a) * 0.12 + 0.04 * Math.sin(life * 6 + i) - pose.swayX * life * 0.8,
                        c[1] - 0.1 - life * 0.42 - pose.swayY * life, c[2] + Math.cos(a) * 0.11 + pose.swayZ * life * 2.2,
                        0.013 * much, Colors.fade(i % 2 == 0 ? light : pale, 0.9 * much));
            }
            double burst = (s - 1.4) / 0.8;
            for (int i = 0; i < 12 && burst > 0 && burst < 1; i++) {
                double far = 0.36 * (1 - Math.pow(1 - burst, 3)) * (0.75 + 0.5 * Noise.at(i, 561));
                double a = Math.TAU * (i + 0.6 * Noise.at(i, 562)) / 12;
                PetMoves.cube(on.soft(), c[0] + Math.cos(a) * far, c[1] - 0.05 + 0.1 * burst * burst - 0.12 * Noise.at(i, 563),
                        c[2] + Math.sin(a) * far, 0.017 * (1 - burst), Colors.fade(i % 3 == 0 ? pale : light, 1 - burst));
            }
        };
    }
}
