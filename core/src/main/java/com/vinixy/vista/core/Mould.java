package com.vinixy.vista.core;

/**
 * A sculpted model where it is at this moment. Its quads share their corners, so whoever draws it has to place each one
 * only once. The arrays belong to the model and change with its next move.
 */
public final class Mould {
    /** x, y and z of every point, and of every direction that a surface faces at one. */
    public final double[] points;
    public final double[] normals;
    /** Every corner once: where its point begins and where its direction does. */
    public final int[] corners;
    /** The four corners of each quad. */
    public final int[] quads;
    /** For each quad left, top, right and bottom in the texture. */
    public final float[] places;
    /** The colour of what each quad reflects, or null when nothing on the model is polished. */
    public final int[] metal;
    /** A list for the colour and one for each corner, all as long as metal. */
    private final byte[] polish;
    /** 1, or -1 when the model is its mirror image and its corners go around the other way. */
    public int hand = 1;
    /** Which quads can partly be seen through, noted here by whoever draws it. */
    public boolean[] sheer;

    Mould(double[] points, double[] normals, int[] corners, int[] quads, float[] places, byte[] polish, int[] metal) {
        this.points = points;
        this.normals = normals;
        this.corners = corners;
        this.quads = quads;
        this.places = places;
        this.polish = polish;
        this.metal = metal;
    }

    /** How much of the world a corner of a quad reflects, from 0 to 1. Only for models with metal. */
    public float polished(int quad, int corner) {
        return (polish[metal.length * (corner + 1) + quad] & 255) / 255F;
    }
}
