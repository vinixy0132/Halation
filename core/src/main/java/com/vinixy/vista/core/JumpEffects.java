package com.vinixy.vista.core;

/** The mark left on the floor by a jump. Everything stays low, so it never hides where you land. */
final class JumpEffects {
    static final double SECONDS = 1.05;

    private JumpEffects() {
    }

    static void draw(Visuals.JumpStyle style, Scene s, double t) {
        switch (style) {
            case NONE -> {
            }
            case RING -> JumpMarks.ring(s, t);
            case DOUBLE_RING -> JumpMarks.doubleRing(s, t);
            case SQUARE -> JumpMarks.square(s, t);
            case STAR -> JumpMarks.star(s, t);
            case SHOCKWAVE -> JumpForces.shockwave(s, t);
            case PETALS -> JumpForces.petals(s, t);
            case FLAMES -> JumpForces.flames(s, t);
            case SNOW -> JumpForces.snow(s, t);
            case RUNES -> JumpMarks.runes(s, t);
            case PIXELS -> JumpMarks.pixels(s, t);
        }
    }
}
