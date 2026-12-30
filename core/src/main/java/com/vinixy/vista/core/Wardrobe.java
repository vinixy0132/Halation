package com.vinixy.vista.core;

/** Pictures of cosmetics and effects for the menu, made from the very shapes that are drawn in the game. */
public final class Wardrobe {
    private static final int[] FIGURE = {0xFF4B4957};
    private static final int[] GROUND = {0xFF3C3A47};
    private final int[] atlas;

    public Wardrobe(int[] atlasPixels) {
        atlas = atlasPixels;
    }

    /** What to look at: the angle, how many blocks fit in the picture, and the middle of it. */
    public enum Shot {
        FACE(24, 12, 1.62, 0, -0.56), BEHIND(180, 8, 3, 0, 0.35), CAPE(200, 6, 1.5, 0, 0.5), TAIL(238, 10, 2.4, 0.3, 0.7),
        BODY(24, 6, 2.2, 0, 0.5), SHOULDER(8, 8, 0.95, 0.66, -0.34), WHOLE(28, 8, 2.9, 0, 0.42), ROOMY(210, 8, 3.2, 0, 0.35),
        /** For companions that do not stay at one shoulder. */
        AROUND(60, 20, 1.85, 0, 0.1),
        /** For what floats above a shoulder. */
        ABOVE(12, 6, 2.1, 0.32, -0.62);

        final double yaw;
        final double pitch;
        final double reach;
        final double x;
        final double y;

        Shot(double yaw, double pitch, double reach, double x, double y) {
            this.yaw = yaw;
            this.pitch = pitch;
            this.reach = reach;
            this.x = x;
            this.y = y;
        }
    }

    public int[] picture(Visuals worn, Shot shot, int width, int height) {
        return picture(worn, shot, new Motion().pose(1, 900), width, height);
    }

    int[] picture(Visuals worn, Shot shot, Motion.Pose pose, int width, int height) {
        Thumbnail t = new Thumbnail(width, height).view(shot.yaw, shot.pitch, shot.reach, shot.x, shot.y);
        t.solid(FIGURE, 1, b -> Mannequin.draw(b, Colors.WHITE));
        if (worn.suit != Visuals.Suit.NONE) {
            t.solid(SuitArt.pixels(worn.suit, worn, 0), SuitArt.SIZE, b -> Mannequin.draw(b, Colors.WHITE));
        }
        Outfit outfit = new Outfit(worn);
        outfit.repaint(pose.time);
        Brush none = new Brush((x, y, z, u, v, argb) -> {
        });
        // Matter first, then the light on top of it.
        t.solid(outfit.pixels(), Outfit.SIZE, Outfit.HEIGHT, Outfit.WHITE, b -> all(outfit, pose, b, none, none));
        t.glow(outfit.pixels(), Outfit.SIZE, Outfit.HEIGHT, Outfit.WHITE, b -> all(outfit, pose, none, b, none));
        t.glow(atlas, Atlas.SIZE, b -> all(outfit, pose, none, none, b));
        return t.pixels();
    }

    private static void all(Outfit o, Motion.Pose pose, Brush solid, Brush shine, Brush soft) {
        o.drawHead(pose, solid, shine, soft);
        o.drawBody(pose, false, solid, shine, soft);
        o.drawCompanion(pose, solid, shine, soft);
        for (int side = -1; o.hasFeet() && side <= 1; side += 2) {
            // Where the legs hang on the body.
            o.drawFoot(pose, solid.moved(0.12 * side, 0.75, 0), shine.moved(0.12 * side, 0.75, 0), soft.moved(0.12 * side, 0.75, 0));
        }
    }

    /** An effect some seconds after it began. what is a KillEffect, a HitEffect or a JumpStyle. */
    public int[] effect(Object what, double seconds, int color, int width, int height) {
        boolean hit = what instanceof HitEffect;
        boolean jump = what instanceof Visuals.JumpStyle;
        double yaw = 30;
        double pitch = jump ? 32 : 14;
        Thumbnail t = new Thumbnail(width, height)
                .view(yaw, pitch, hit ? 2.9 : jump ? 3.1 : 6.6, 0, hit ? 0 : jump ? -0.25 : -2.4);
        if (!hit) {
            t.solid(GROUND, 1, b -> new Scene(up(b, 0, 0), up(b, 0, 0), 0.3, 1.8, new double[3], color, 7)
                    .box(0, -0.06, 0, jump ? 3 : 5, 0.1, jump ? 3 : 5, 0, 0, 0, Colors.WHITE, up(b, 0, 0)));
        }
        Brush none = new Brush((x, y, z, u, v, argb) -> {
        });
        double[] viewer = {1.7, 0, -3};
        t.solid(atlas, Atlas.SIZE, b -> WorldEffects.draw(what,
                new Scene(up(b, yaw, pitch), none, 0.3, 1.8, viewer, color, 7), seconds));
        t.glow(atlas, Atlas.SIZE, b -> WorldEffects.draw(what,
                new Scene(none, up(b, yaw, pitch), 0.3, 1.8, viewer, color, 7), seconds));
        return t.pixels();
    }

    /** The world's y points up, a picture's y points down. Half a turn does that without mirroring anything. */
    private static Brush up(Brush b, double yaw, double pitch) {
        return new Brush((x, y, z, u, v, argb) -> b.raw(-x, -y, z, u, v, argb), b.plain).facing((float) yaw, (float) pitch);
    }
}
