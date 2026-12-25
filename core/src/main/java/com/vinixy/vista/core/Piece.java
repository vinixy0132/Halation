package com.vinixy.vista.core;

/** Something worn. It is built once for its colours and then drawn every frame in the player's current pose. */
interface Piece {
    /**
     * The brushes for one frame. solid and shine use the outfit's own pixel texture; solid is lit like the player,
     * shine adds light. soft also adds light but uses the smooth sprites of the atlas.
     */
    record Layers(Brush solid, Brush shine, Brush soft) {
    }

    void draw(Motion.Pose pose, Layers on);

    /** The flat picture of a cape, for elytra. Null for everything else. */
    default Pix picture() {
        return null;
    }

    /** Repaints moving pictures for this moment on the paper they came from. */
    default void repaint(double time, Paper paper) {
    }
}
