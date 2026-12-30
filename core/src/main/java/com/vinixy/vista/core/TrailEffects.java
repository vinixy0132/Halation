package com.vinixy.vista.core;

import java.util.List;

/** Paints what stays behind a moving player for a moment. */
final class TrailEffects {
    static final double SECONDS = 1.1;

    /** A place the player was. age goes from 0 (now) to 1 (about to vanish); id never changes for the same place. */
    record Step(double x, double y, double z, double age, int id) {
    }

    private TrailEffects() {
    }

    /** Steps are relative to the camera, oldest first. */
    static void draw(Visuals.Trail style, List<Step> steps, double seconds, int color, Brush solid, Brush glow) {
        switch (style) {
            case NONE -> {
            }
            case GLOW -> TrailBands.braid(new TrailPath(steps, 2), seconds, color, solid, glow);
            case FLAMES -> TrailBands.fire(new TrailPath(steps, 3), seconds, solid, glow);
            case SNOW -> TrailBands.snow(new TrailPath(steps, 2), seconds, solid);
            case RAINBOW -> TrailBands.rainbow(new TrailPath(steps, 3), seconds, solid, glow);
            case PETALS -> TrailSwarms.petals(new TrailPath(steps, 2), seconds, solid);
            case STARS -> TrailSwarms.stars(new TrailPath(steps, 2), seconds, color, solid, glow);
            case PIXELS -> TrailSwarms.pixels(new TrailPath(steps, 2), color, solid, glow);
            case HEARTS -> TrailSwarms.hearts(new TrailPath(steps, 2), seconds, solid, glow);
        }
    }
}
