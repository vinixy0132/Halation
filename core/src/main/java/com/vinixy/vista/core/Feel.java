package com.vinixy.vista.core;

/** How the game feels in your hands: swings, blows, blur and things that glide instead of jumping. All off at first. */
public final class Feel {
    public SwingStyle swing = SwingStyle.NORMAL;
    public boolean glassHands;
    /** How much of the hand is left, from 0 to 1. */
    public double glass = 0.45;
    /** Whether the picture answers to mace smashes and to totems, and how strongly, from 0 to 1. */
    public boolean smash;
    public boolean pop;
    public double impact = 0.6;
    /** From 0 to 1. */
    public double blur;
    public boolean hotbar;
    public boolean chat;
    /** Dropped things tumble and lie on the ground. */
    public boolean items;
    public Daytime daytime = Daytime.AS_IT_IS;
    /** The hour for "My own", from 0 to 24. */
    public double hour = 18.5;
    public Weather weather = Weather.AS_IT_IS;
}
