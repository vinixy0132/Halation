package com.vinixy.vista.core;

import com.vinixy.vista.core.Inspect.Style;
import com.vinixy.vista.core.Inspect.Swish;
import com.vinixy.vista.core.Weapons.Kind;
import java.util.List;
import java.util.function.Consumer;

/** Plays an inspect: starts, holds, starts over and gives way at once when something more important happens. */
public final class InspectMotion {
    /** Seconds until the weapon is back in its resting place after a cancel. */
    public static final double CANCEL = 0.1;
    /** Seconds within which a second press starts over. */
    private static final double QUICK = 0.4;
    private static final double BLEND = 0.16;
    /** Seconds in which a move takes over from the usual hold, and in which it gives way to it again. */
    private static final double LEAVE = 0.22;
    private static final double RETURN = 0.32;
    /** Seconds in which the hand lets go, and the degrees and degrees a second from which it does. */
    private static final double LET_GO = 0.12;
    private static final double TURNED = 20;
    private static final double TURNING = 200;

    private Style style;
    private Kind kind = Kind.SWORD;
    private Knife knife = Knife.NONE;
    private boolean drawing;
    private boolean playing;
    private double at;
    private double sincePress = 10;
    /** How long the look has been held, and how strongly the weapon sways because of it. */
    private double held;
    private double sway;
    /** What is left of an earlier pose, fading away. */
    private InspectPose rest = InspectPose.REST;
    private double restAge = 10;
    private double restLength = BLEND;
    private List<Swish> swishes = List.of();
    private int nextSwish;
    private InspectPose pose = InspectPose.REST;
    private double[] hinges = new double[2];
    private double[] restHinges = new double[2];
    /** How far the weapon has left the way it is usually held, now and when the earlier pose began to fade. */
    private double moving;
    private double restMoving;
    /** How far the hand has let go of the handle because the knife turns in it. */
    private double loose;
    /** What a thrown weapon is away from the hand, now and when the earlier pose began to fade. */
    private InspectPose air = InspectPose.REST;
    private InspectPose restAir = InspectPose.REST;
    /** Whether a hand holds the weapon, which can not turn in circles like a weapon alone. */
    private boolean heldInHand;

    /** The key was pressed. random is a number from 0 to 1 for the style RANDOM. */
    public void press(Style wanted, Kind weapon, double random) {
        press(wanted, weapon, Knife.NONE, random);
    }

    public void press(Style wanted, Kind weapon, Knife shape, double random) {
        boolean quick = sincePress < QUICK;
        sincePress = 0;
        if (playing && !drawing && !quick && at <= Inspect.hold(style, kind, knife) + 0.05) {
            return;
        }
        Style next = wanted == Style.RANDOM ? Inspect.pick(random) : wanted;
        begin(weapon, shape, Inspect.swishes(next, weapon, shape));
        style = next;
        drawing = false;
    }

    /** A weapon was taken into the hand. */
    public void draw(Kind weapon) {
        draw(weapon, Knife.NONE);
    }

    public void draw(Kind weapon, Knife shape) {
        begin(weapon, shape, Inspect.drawSwishes(weapon, shape));
        drawing = true;
        // It comes from below the screen, so there is nothing to blend with.
        restAge = 10;
        rest = InspectPose.REST;
        restMoving = 0;
        moving = 1;
        pose = Inspect.draw(weapon, shape, 0);
        hinges = Inspect.drawHinges(shape, 0);
    }

    private void begin(Kind weapon, Knife shape, List<Swish> sounds) {
        leave(BLEND);
        kind = weapon;
        knife = shape;
        playing = true;
        at = 0;
        held = 0;
        sway = 0;
        swishes = sounds;
        nextSwish = 0;
    }

    private void leave(double seconds) {
        rest = pose.unwound();
        restHinges = new double[] {Math.IEEEremainder(hinges[0], 360), Math.IEEEremainder(hinges[1], 360)};
        restMoving = moving;
        restAir = air.unwound();
        restAge = 0;
        restLength = seconds;
    }

    /** Puts the weapon back in a few frames. Safe to call at any time. */
    public void cancel() {
        if (playing) {
            leave(CANCEL);
            playing = false;
        }
    }

    /** Forgets everything, for a new item in the hand. */
    public void clear() {
        playing = false;
        restAge = 10;
        rest = InspectPose.REST;
        pose = InspectPose.REST;
        hinges = new double[2];
        moving = 0;
        loose = 0;
        air = InspectPose.REST;
    }

    public void inHand(boolean hand) {
        heldInHand = hand;
    }

    /** How far the weapon is from the hand that threw it. All zeros while it is held. */
    public InspectPose air() {
        return air;
    }

    /** How far the hinges of the knife are turned now, for {@link Knife#placed}. */
    public double[] hinges() {
        return hinges;
    }

    /** From 0, held as usual, to 1, in the middle of a move. For {@link KnifeMoves#held}. */
    public double moving() {
        return moving;
    }

    /** From 0, all fingers around the handle, to 1, the knife turns freely. */
    public double loose() {
        return KnifeModel.soft(loose);
    }

    public boolean playing() {
        return playing;
    }

    /** Playing and not just being drawn, so there is something to read about the weapon. */
    public boolean looking() {
        return playing && !drawing;
    }

    /** Fades the caption in and out, from 0 to 1. */
    public double caption() {
        if (!looking()) {
            return 0;
        }
        double end = Inspect.seconds(style, kind, knife) - at;
        return Math.clamp(Math.min((at - 0.25) / 0.25, (end - 0.3) / 0.3), 0, 1);
    }

    /** Moves on by some seconds. keyDown holds the look. */
    public InspectPose advance(double seconds, boolean keyDown, Consumer<Swish> sound) {
        sincePress += seconds;
        restAge += seconds;
        InspectPose now = InspectPose.REST;
        double[] turned = new double[2];
        InspectPose thrown = InspectPose.REST;
        double busy = 0;
        if (playing) {
            double hold = drawing ? -1 : Inspect.hold(style, kind, knife);
            boolean holding = keyDown && hold >= 0 && at <= hold;
            at += seconds;
            if (holding && at >= hold) {
                at = hold;
                held += seconds;
                sway = Math.min(1, sway + seconds / 0.8);
            } else {
                sway = Math.max(0, sway - seconds / 0.35);
                held += sway > 0 ? seconds : 0;
            }
            while (nextSwish < swishes.size() && swishes.get(nextSwish).at() <= at) {
                sound.accept(swishes.get(nextSwish++));
            }
            double end = drawing ? Inspect.drawSeconds(kind, knife) : Inspect.seconds(style, kind, knife);
            if (at >= end) {
                playing = false;
            } else {
                busy = KnifeModel.soft(Math.min(drawing ? 1 : at / LEAVE, (end - at) / RETURN));
                now = drawing ? Inspect.draw(kind, knife, at) : Inspect.pose(style, kind, knife, at);
                thrown = drawing ? thrown : Inspect.air(style, kind, knife, at);
                if (heldInHand && !drawing) {
                    now = KnifeMoves.wrist(knife, style, now);
                }
                turned = drawing ? Inspect.drawHinges(knife, at) : Inspect.hinges(style, knife, at);
                if (sway > 0) {
                    double s = sway * sway * (3 - 2 * sway);
                    now = now.plus(new InspectPose(0.012 * Math.sin(held * 0.9), 0.012 * Math.sin(held * 1.7), 0,
                            26 * Math.sin(held * 1.15), 5 * Math.sin(held * 0.8), 7 * Math.sin(held * 0.62)), s);
                }
            }
        }
        if (restAge < restLength) {
            double t = restAge / restLength;
            double left = (1 - t) * (1 - t) * (1 + 2 * t);
            now = now.plus(rest, left);
            thrown = thrown.plus(restAir, left);
            busy = Math.max(busy, restMoving * left);
            turned = new double[] {turned[0] + restHinges[0] * left, turned[1] + restHinges[1] * left};
        }
        boolean turns = Math.abs(Math.IEEEremainder(turned[0], 360)) > TURNED
                || Math.abs(Math.IEEEremainder(turned[0] - hinges[0], 360)) > TURNING * seconds;
        loose = Math.clamp(loose + (turns ? seconds : -seconds) / LET_GO, 0, 1);
        hinges = turned;
        pose = now;
        air = thrown;
        moving = busy;
        return now;
    }
}
