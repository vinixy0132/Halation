package com.vinixy.vista.core;

import com.vinixy.vista.core.Headgear.Place;

/** An empty hood with two lights in it, that carries a lamp. Now and then it lifts the lamp and looks around. */
final class PetGhost {
    private static final double U = PetMoves.U;
    private static final int WARM = 0xFFFFB24A;

    private PetGhost() {
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt body = Sculpt.of("px-pet-ghost", dye, paper);
        Sculpt sleeve = Sculpt.of("px-pet-ghost-sleeve", dye, paper);
        Sculpt lamp = Sculpt.of("px-pet-ghost-lamp", dye, paper);
        Sculpt eye = Sculpt.of("px-pet-ghost-eye", dye, paper);
        int cold = dye.light(0xFF6FE8E0);
        return (pose, on) -> {
            double t = pose.time;
            // Timed for the moment in which it faces the viewer.
            double s = PetMoves.since(t, 13, 12.7);
            double search = PetMoves.hold(s, 0, 0.8, 3.4, 4.2);
            double turn = PetMoves.look(t + 5) + search * 0.55 * Math.sin((s - 0.8) * 2.4) * PetMoves.ease((s - 0.6) / 0.5);
            Place all = PetMoves.hover(pose, 0.03, 1.45, 0).pitch(-Math.max(-0.1, pose.swayZ) * 1.7 + 0.12 * search)
                    .roll(pose.swayX * 1.5 + 0.05 * Math.sin(t * 1.1)).yaw(turn).size(0.62);
            // The hem waves, more the lower it hangs, and is blown back in a run.
            Voxels.Bend cloth = p -> {
                double low = Math.max(0, p[1] / U - 2) / 13;
                double way = Math.atan2(p[0], -p[2]);
                double wave = low * low;
                p[0] += wave * (0.045 * Math.sin(t * 2.3 - low * 3) - pose.swayX * 0.4);
                p[2] += wave * (0.03 * Math.cos(t * 1.9 - low * 3) + 0.05 + pose.swayZ * 0.5);
                p[1] += wave * (0.03 * Math.sin(t * 3 + way * 3) - pose.swayY * 0.4);
                // The point of the hood nods behind every movement.
                double tip = Math.max(0, p[2] / U - 4) / 7 * (p[1] < 0 ? 1 : 0);
                p[1] += tip * tip * (0.03 * Math.sin(t * 1.45 - 0.9) + pose.swayY * 0.3);
                p[0] += tip * tip * 0.02 * Math.sin(t * 1.2);
                all.at(p);
            };
            double lift = 0.1 + 0.08 * Math.sin(t * 1.45 - 0.6) + 0.95 * search;
            double[] hook = {0, 0.8 * U, -8.6 * U};
            Voxels.Bend[] arms = new Voxels.Bend[2];
            for (int i = 0; i < 2; i++) {
                double up = i == 0 ? lift : -0.35 + 0.1 * Math.sin(t * 1.3 + 2) + 0.35 * search;
                Place shoulder = new Place((i == 0 ? -5.4 : 5.4) * U, 3.4 * U, -2.6 * U).yaw(i == 0 ? -0.45 : 0.5).pitch(-up);
                arms[i] = PetMoves.chain(shoulder, all);
            }
            arms[0].at(hook);
            // The lamp always hangs straight down from the hand, whatever the ghost does.
            Place grip = new Place(hook[0], hook[1], hook[2]).roll(0.14 * Math.sin(t * 1.9 - 0.6) + pose.swayX * 1.4)
                    .pitch(0.08 * Math.sin(t * 1.6) - pose.swayZ * 1.6).yaw(turn).size(0.5);
            double flicker = 0.8 + 0.06 * Math.sin(t * 9) + 0.05 * Math.sin(t * 14 + 1) + 0.3 * search;
            double[] flame = {(-5.4 - 3.8) * U, (5 - 8 * search) * U, -10 * U};
            Voxels.Light warmth = (argb, x, y, z) -> {
                double far = Math.sqrt(sq(x - flame[0]) + sq(y - flame[1]) + sq(z - flame[2])) / U;
                double much = Math.max(0, 1 - far / 12.5);
                return Colors.fade(WARM, Math.min(1, 1.3 * much * much * (3 - 2 * much) * flicker));
            };
            body.draw(on.solid(), cloth);
            body.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.6 + 0.4 * Math.sin(t * 1.7 + x * 12)));
            body.gleam(on.shine(), warmth);
            for (int i = 0; i < 2; i++) {
                sleeve.draw(on.solid(), arms[i]);
                if (i == 0) {
                    sleeve.gleam(on.shine(), (argb, x, y, z) -> Colors.fade(WARM, 0.5 * flicker * Math.clamp(-z / U / 9, 0, 1)));
                }
            }
            lamp.draw(on.solid(), grip);
            lamp.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, Math.min(1, flicker)));
            // The eyes go where it turns next, a moment before the hood follows.
            double ahead = Math.clamp((PetMoves.look(t + 5.25) - PetMoves.look(t + 5)) * 1.6 + 0.8 * search * Math.sin((s - 0.6) * 2.4), -1.2, 1.2);
            double open = PetMoves.open(t + 2) * (1 + 0.25 * search);
            for (int i = -1; i <= 1; i += 2) {
                Place at = new Place((i * 2.1 + ahead) * U, -2.6 * U, -4.6 * U).roll(i * 0.18).size(0.9, 0.95 * open, 1);
                eye.draw(on.solid(), PetMoves.chain(at, all));
                eye.glow(on.shine(), null);
            }
            double[] face = {ahead * U, -2.6 * U, -6 * U};
            all.at(face);
            PetMoves.glow(on.soft(), face, 0.12, Colors.fade(cold, 0.4 * open));
            double[] c = {0, 7.6 * U, 0};
            grip.at(c);
            PetMoves.glow(on.soft(), c, 0.2 + 0.1 * search, Colors.fade(WARM, 0.5 * flicker));
            // Dust that dances in the light of the lamp.
            for (int i = 0; i < 5; i++) {
                double life = (t * 0.28 + i * 0.382) % 1;
                double a = i * 2.4 + t * 0.7;
                double much = Math.sin(Math.PI * life);
                PetMoves.cube(on.soft(), c[0] + 0.1 * Math.cos(a), c[1] + 0.08 - 0.22 * life, c[2] + 0.1 * Math.sin(a), 0.007 * much, Colors.fade(WARM, 0.8 * much));
            }
        };
    }

    private static double sq(double v) {
        return v * v;
    }
}
