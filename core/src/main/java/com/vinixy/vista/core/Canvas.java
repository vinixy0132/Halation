package com.vinixy.vista.core;

/** The only 2D drawing calls the client needs. The game side implements this on top of Minecraft's renderer. */
public interface Canvas {
    void fill(int x, int y, int width, int height, int argb);

    /** A rectangle with smooth round corners. */
    void panel(int x, int y, int width, int height, int radius, int argb);

    void text(String text, int x, int y, int argb, boolean bold);

    int textWidth(String text, boolean bold);

    /** Height of a capital letter, used to centre text. */
    int capHeight();

    /** Draws armor piece number "index" of the current snapshot in a 16 by 16 square. */
    void gearIcon(int index, int x, int y);

    /** Draws carried item number "index" of the current snapshot in a 16 by 16 square. */
    default void stockIcon(int index, int x, int y) {
    }

    /** The current song's picture with round corners. False when there is none. */
    default boolean cover(int id, int x, int y, int size) {
        return false;
    }

    default void note(int x, int y, int size, int argb) {
    }

    /** The three arcs of a wireless signal. */
    default void wifi(int x, int y, int size, int argb) {
    }

    /** Hides whatever is drawn outside this rectangle until unclip. */
    default void clip(int x, int y, int width, int height) {
    }

    default void unclip() {
    }

    default void textMiddle(String text, int x, int y, int height, int argb, boolean bold) {
        text(text, x, y + (height - capHeight()) / 2, argb, bold);
    }

    default void textCentered(String text, int x, int y, int width, int height, int argb, boolean bold) {
        textMiddle(text, x + (width - textWidth(text, bold)) / 2, y, height, argb, bold);
    }

    /** Centred text at another size, and smaller still where it would not fit. */
    default void textFitted(String text, int x, int y, int width, int height, double size, int argb, boolean bold) {
        textCentered(text, x, y, width, height, argb, bold);
    }
}
