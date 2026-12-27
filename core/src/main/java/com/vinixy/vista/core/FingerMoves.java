package com.vinixy.vista.core;

import com.vinixy.vista.core.Inspect.Flight;
import com.vinixy.vista.core.Inspect.Plan;
import com.vinixy.vista.core.Weapons.Kind;

/**
 * What a hand does during a move: the fingers make way for whatever swings through them and close when it lands, and the
 * wrist goes against the weight. All of it follows from the hinges, so it fits every move.
 */
final class FingerMoves {
    /** Seconds by which a finger opens before something comes, and closes after it, more for each finger towards the last. */
    private static final double AHEAD = 0.035;
    private static final double EACH = 0.014;
    /** Degrees a second from which a knife goes around by its own swing. */
    private static final double SWINGS = 520;
    /** Blocks that the hand gives way to a swinging handle, and to a whole knife. */
    private static final double PART = 0.030;
    private static final double WHOLE = 0.020;
    /** Seconds between two times that resting fingers tap on the handle, and how long one tap takes. */
    private static final double RESTING = 7;
    private static final double SHOWING = 1.9;
    private static final double TAP = 0.34;

    private FingerMoves() {
    }

    /** For each finger how far it is open, from 0 to 1. The last one is the thumb. */
    static double[] open(Knife knife, Plan plan, Kind kind, double at) {
        double[] out = new double[FingerJoints.FINGERS];
        for (int f = 0; f < out.length; f++) {
            int place = f == FingerJoints.THUMB ? 1 : f;
            double early = at + AHEAD + place * EACH;
            double late = at - place * EACH;
            double turned = Math.max(way(knife, plan, early, f), way(knife, plan, late, f)) * share(knife, f);
            double thrown = 0;
            for (Flight flight : plan.flights()) {
                thrown = Math.max(thrown, step(flight.from() - 0.04, flight.from() + 0.05, at)
                        * (1 - step(flight.to() - 0.05, flight.to() + 0.03 + place * EACH, at)));
            }
            out[f] = 1 - (1 - turned) * (1 - thrown * (f == FingerJoints.THUMB ? 0.8 : 0.95));
        }
        return out;
    }

    /** How much of the way each finger goes. Whatever carries the knife stays closer to it. */
    private static double share(Knife knife, int finger) {
        return switch (knife) {
            // The first finger and the thumb pinch the handle that stays.
            case BUTTERFLY -> new double[] {0.42, 0.86, 1, 1.05, 0.55}[finger];
            // In the ring.
            case KARAMBIT, KUNAI -> new double[] {0.12, 0.8, 0.95, 1, 0.7}[finger];
            case FLIP -> new double[] {0.55, 0.7, 0.75, 0.75, 1}[finger];
            case BAYONET, HUNTING -> new double[] {1.05, 1.08, 1.08, 1.05, 0.9}[finger];
            case DAGGERS -> new double[] {0.7, 0.8, 0.8, 0.7, 0.6}[finger];
            case NONE -> 0;
        };
    }

    /** From 0, everything lies in the hand, to 1. */
    private static double way(Knife knife, Plan plan, double at, int finger) {
        double[] h = hinges(plan, at);
        return switch (knife) {
            case NONE -> 0;
            // The second handle comes back into the hand after every whole turn, and the blade crosses the fingers.
            case BUTTERFLY -> Math.min(1, 1.5 * apart(h[0] + h[1]) + 0.5 * Math.abs(sin(h[0])));
            // The blade needs room for its edge, a shut one goes round in the palm.
            case FLIP -> Math.max(Math.min(1, 1.3 * Math.abs(sin(h[0]))), rolling(plan, at, 1, h[1], finger));
            default -> rolling(plan, at, 0, h[0], finger);
        };
    }

    /** Fingers under something that goes round and round: open, and up and down one after another. */
    private static double rolling(Plan plan, double at, int hinge, double angle, int finger) {
        double speed = Math.abs(hinges(plan, at + 0.02)[hinge] - hinges(plan, at - 0.02)[hinge]) / 0.04;
        double free = 1 - (1 - Math.min(1, 1.6 * apart(angle))) * (1 - KnifeModel.soft(Math.min(1, speed / SWINGS)));
        return free * (0.84 + 0.16 * Math.cos(Math.toRadians(angle - 55 * finger)));
    }

    /** What the weight of the swinging parts does to a hand that is at a pose. */
    static InspectPose swing(Knife knife, Plan plan, double at, InspectPose pose) {
        double[] h = hinges(plan, at);
        // The wrist leads, the knife follows.
        double[] soon = hinges(plan, at + 0.05);
        double x = 0;
        double y = 0;
        double turn = 0;
        switch (knife) {
            case BUTTERFLY -> {
                double other = h[0] + h[1];
                x = -PART * (sin(other) - sin(h[0]));
                y = PART * (1 - cos(other)) - PART * (1 - cos(h[0]));
                turn = sin(soon[0] + soon[1]);
            }
            case FLIP -> {
                x = PART * sin(h[0]) - WHOLE * sin(h[1]);
                y = WHOLE * (1 - cos(h[1]));
                turn = 0.7 * sin(soon[0]) + 0.4 * sin(soon[1]);
            }
            case NONE -> {
                return InspectPose.REST;
            }
            default -> {
                x = WHOLE * sin(h[0]);
                y = -WHOLE * (1 - cos(h[0]));
                turn = 0.55 * sin(soon[0]);
            }
        }
        double[] m = pose.matrix();
        return new InspectPose(m[0] * x + m[1] * y, m[3] * x + m[4] * y, m[6] * x + m[7] * y, 13 * turn, -6 * Math.abs(turn),
                -11 * turn);
    }

    /** Fingers that have nothing to do tap on the handle one after another now and then. moving: from 0, held, to 1, shown. */
    static double tap(int finger, double clock, double moving) {
        int place = finger == FingerJoints.THUMB ? -1 : 3 - finger;
        double rest = bump(clock, RESTING, place) * 0.26 * (1 - moving);
        double show = bump(clock, SHOWING, place) * 0.34 * moving;
        return (finger == FingerJoints.THUMB ? 0.5 : 1) * (rest + show) + 0.012 * (1 + Math.sin(clock * 1.5 - finger * 0.6));
    }

    private static double bump(double clock, double every, int place) {
        double t = (clock % every - 0.2 - place * 0.085) / TAP;
        return t <= 0 || t >= 1 ? 0 : 16 * t * t * (1 - t) * (1 - t);
    }

    /** Before a move the hinges are as at its beginning, and after it as at its end. */
    private static double[] hinges(Plan plan, double at) {
        return Inspect.hinges(plan, Math.clamp(at, 0, plan.length() - 1e-6));
    }

    private static double step(double from, double to, double at) {
        return KnifeModel.soft(Math.clamp((at - from) / (to - from), 0, 1));
    }

    /** From 0 at whole turns to 1 half way between them. */
    private static double apart(double degrees) {
        return (1 - cos(degrees)) / 2;
    }

    private static double sin(double degrees) {
        return Math.sin(Math.toRadians(degrees));
    }

    private static double cos(double degrees) {
        return Math.cos(Math.toRadians(degrees));
    }
}
