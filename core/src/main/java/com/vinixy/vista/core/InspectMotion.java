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
    }

    /** How far the hinges of the knife are turned now, for {@link Knife#placed}. */
    public double[] hinges() {
        return hinges;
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
            if (at >= (drawing ? Inspect.drawSeconds(kind, knife) : Inspect.seconds(style, kind, knife))) {
                playing = false;
            } else {
                now = drawing ? Inspect.draw(kind, knife, at) : Inspect.pose(style, kind, knife, at);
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
            turned = new double[] {turned[0] + restHinges[0] * left, turned[1] + restHinges[1] * left};
        }
        hinges = turned;
        pose = now;
        return now;
    }
}
