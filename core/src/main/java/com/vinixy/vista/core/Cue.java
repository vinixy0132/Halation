package com.vinixy.vista.core;

/** A sound of the game played some seconds into an effect, for example "entity.lightning_bolt.impact". */
public record Cue(double at, String sound, double volume, double pitch) {
}
