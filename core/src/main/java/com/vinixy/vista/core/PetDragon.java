package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Headgear.Place;
import com.vinixy.vista.core.Headgear.Spine;

/** A young dragon that beats its wings and glides in turn. Sometimes it takes a deep breath: a flame, or only a ring of smoke. */
final class PetDragon {
    private static final double U = PetMoves.U;
    /** As long as a round of looking around, so that it happens while the face is turned to the viewer. */
    private static final double EVERY = 13;
    private static final double LONG = 23;

    private PetDragon() {
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt body = Sculpt.of("px-pet-drake-body", dye, paper);
        Sculpt head = Sculpt.of("px-pet-drake-head", dye, paper);
        Sculpt eye = Sculpt.of("px-pet-drake-eye", dye, paper);
        Sculpt tail = Sculpt.of("px-pet-drake-tail", dye, paper);
        Sculpt foot = Sculpt.of("px-pet-drake-foot", dye, paper);
        Sculpt wing = Sculpt.of("px-pet-drake-wing", dye, paper);
        Spine spine = new Spine(9);
        return (pose, on) -> {
            double t = pose.time;
            double s = PetMoves.since(t, EVERY, 10);
            double breath = PetMoves.hold(s, 0, 0.9, 0.95, 1.15);
            double blow = PetMoves.hold(s, 0.95, 1.1, 1.9, 2.4);
            double beat = t * 6.2 + pose.run * 3;
            double glide = PetMoves.ease(0.5 + 1.6 * Math.sin(t * 0.55)) * (1 - 0.8 * pose.speed) * (1 - pose.air);
            double much = 1 - 0.8 * glide;
            double turn = PetMoves.look(t + 3);
            // Each downward beat lifts the body. Blowing pushes it back.
            double heave = 0.026 * much * Math.sin(beat + 0.9);
            Place all = PetMoves.hover(pose, 0.02, 1.1, 0).yaw(turn + pose.swayX * 0.8).pitch(-0.14 - pose.swayZ + 0.14 * breath)
                    .roll(pose.swayX * 1.8 + 0.12 * glide * Math.sin(t * 0.9)).size(0.47);
            Place push = new Place(0, heave, (1.5 * blow - 0.8 * breath) * U);
            Voxels.Bend trunk = PetMoves.chain(push, all);
            double chest = 1 + 0.12 * breath;
            body.draw(on.solid(), p -> {
                p[0] *= chest;
                trunk.at(p);
            });
            body.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, breath));
            double ahead = Math.clamp((PetMoves.look(t + 3.3) - turn) * 0.9, -0.7, 0.7);
            Place neck = new Place(0, -8 * U, (-6 + 1.6 * breath - 1.4 * blow) * U).yaw(ahead + 0.12 * Math.sin(t * 0.9) * (1 - blow))
                    .roll(0.08 * Math.sin(t * 0.7 + 1)).pitch(0.14 + 0.08 * Math.sin(t * 1.3) - heave * 3 - 0.42 * breath + 0.12 * blow);
            Voxels.Bend skull = PetMoves.chain(neck, trunk);
            head.draw(on.solid(), skull);
            head.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.4 + 0.6 * Math.max(breath, blow)));
            double open = PetMoves.open(t + 1) * (1 - 0.45 * blow);
            for (int i = -1; i <= 1; i += 2) {
                int side = i;
                Place socket = new Place(i * 3.7 * U, -2.9 * U, -5.9 * U).yaw(i * 0.5).size(1, open, 1);
                eye.draw(on.solid(), PetMoves.chain(socket, skull));
                eye.glow(on.shine(), null);
                double angle = 0.34 + 0.12 * glide + 0.72 * much * Math.sin(beat);
                double late = 0.1 - 0.25 * glide + 0.8 * much * Math.sin(beat - 0.95);
                Place shoulder = new Place(side * 3.4 * U, -3 * U, -1 * U).yaw(side * -0.2).size(0.96);
                wing.mirrored(side < 0).draw(on.solid(), p -> {
                    // The hand follows the arm a moment later, and the skin fills with air.
                    double hinge = 9 * U;
                    double inner = Math.min(p[0], hinge);
                    double outer = Math.max(0, p[0] - hinge);
                    double thick = p[1];
                    double fold = angle * 0.4 + late;
                    double full = Math.max(0, p[2] / U) * 0.10 * U * Math.sin(beat - 0.5) * much;
                    p[0] = side * (inner * Math.cos(angle) + outer * Math.cos(fold) - thick * Math.sin(angle) * 0.7);
                    p[1] = -inner * Math.sin(angle) - outer * Math.sin(fold) + thick - full;
                    p[2] += outer * 0.22 * Math.max(0, -late);
                    shoulder.at(p);
                    trunk.at(p);
                });
                wing.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.7));
                for (int j = 0; j < 2; j++) {
                    double kick = 0.4 + 0.16 * Math.sin(beat * 0.5 + j * 2 + i) + pose.swayZ + 0.3 * pose.fall;
                    Place hip = new Place(side * 3 * U, 3 * U, (j == 0 ? -2.6 : 4.4) * U).pitch(-kick).size(0.9);
                    foot.draw(on.solid(), PetMoves.chain(hip, trunk));
                }
            }
            for (int i = 0; i < spine.joint.length; i++) {
                double k = i / (spine.joint.length - 1.0);
                spine.joint[i][0] = 0.17 * k * Math.sin(t * 1.9 - k * 3.2) - pose.swayX * k * 0.7;
                spine.joint[i][1] = 0.02 + 0.13 * Math.sin(k * 2.8) - 0.2 * k * k + 0.035 * k * Math.sin(beat - k * 2.6);
                spine.joint[i][2] = 6 * U + k * LONG * U * 0.88;
            }
            spine.aim();
            tail.draw(on.solid(), p -> {
                spine.put(p[1] / LONG / U, p[0], p[2], p);
                trunk.at(p);
            });
            if (s > 0.9 && s < 3) {
                puff(on.soft(), skull, s - 0.95, PetMoves.round(t, EVERY, 10) % 2 == 0);
            }
        };
    }

    private static void puff(Brush soft, Voxels.Bend skull, double s, boolean fire) {
        if (!fire) {
            double life = s / 1.7;
            double[] at = {0, (0.6 - 5 * life * life) * U, (-12 - 15 * (1 - Math.pow(1 - Math.clamp(life, 0, 1), 2))) * U};
            skull.at(at);
            double much = Math.sin(Math.PI * Math.clamp(life, 0, 1));
            soft.billboard(Sprite.RING, at[0], at[1], at[2], 0.03 + 0.1 * life, life, Colors.fade(0xFFB8B4CC, 0.6 * much));
            PetMoves.glow(soft, at, 0.05 + 0.13 * life, Colors.fade(0xFF8D8AA2, 0.25 * much));
            return;
        }
        for (int i = 0; i < 22; i++) {
            double life = (s - i * 0.036) / 0.5;
            if (life <= 0 || life >= 1) {
                continue;
            }
            double spread = 0.5 + life * 2.9;
            double[] at = {spread * (Noise.at(i, 551) * 2 - 1) * U, (0.8 + spread * (Noise.at(i, 552) * 2 - 1) - life * life * 2) * U, (-11 - life * 15) * U};
            skull.at(at);
            double much = Math.sin(Math.PI * Math.sqrt(life));
            int color = Colors.mix(life < 0.3 ? 0xFFFFE9A0 : 0xFFFF9A2A, 0xFFD8321A, Math.max(0, life * 1.5 - 0.5));
            soft.billboard(Sprite.SOLID, at[0], at[1], at[2], 0.03 * much, i * 0.7 + s, Colors.fade(color, 0.8 * much));
            PetMoves.glow(soft, at, 0.075 * much, Colors.fade(color, 0.45 * much));
        }
    }
}
