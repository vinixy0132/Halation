package com.vinixy.vista.core;

/** One movable piece of the HUD. Its position is stored relative to a screen corner so it survives resizing. */
public abstract class HudElement {
    public record Size(int width, int height) {
    }

    public final String id;
    public final String title;
    public boolean enabled;
    /** Stays in the middle of the screen; offsetX is ignored. */
    public boolean centered;
    public boolean fromRight;
    public boolean fromBottom;
    /** offsetY counts from the middle of the screen, so that the element stays near the crosshair. */
    public boolean fromMiddle;
    public int offsetX;
    public int offsetY;

    protected HudElement(String id, String title, boolean enabled,
                         boolean fromRight, boolean fromBottom, int offsetX, int offsetY) {
        this.id = id;
        this.title = title;
        this.enabled = enabled;
        this.fromRight = fromRight;
        this.fromBottom = fromBottom;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }

    /** Size for this snapshot. Zero means there is nothing to show. */
    public abstract Size size(Canvas canvas, GameView view);

    /** Draws with the top-left corner at x, y. */
    public abstract void draw(Canvas canvas, GameView view, Theme theme, int x, int y);

    public int left(int screenWidth, int width) {
        if (centered) {
            return clamp((screenWidth - width) / 2, screenWidth - width);
        }
        return clamp(fromRight ? screenWidth - width - offsetX : offsetX, screenWidth - width);
    }

    public int top(int screenHeight, int height) {
        if (fromMiddle) {
            return clamp(screenHeight / 2 + offsetY, screenHeight - height);
        }
        return clamp(fromBottom ? screenHeight - height - offsetY : offsetY, screenHeight - height);
    }

    /** Moves the element and anchors it to whichever corner is closest, or to the middle when it is nearly there. */
    public void moveTo(int left, int top, Size size, int screenWidth, int screenHeight) {
        int x = clamp(left, screenWidth - size.width());
        int y = clamp(top, screenHeight - size.height());
        centered = Math.abs(x + size.width() / 2 - screenWidth / 2) <= 5;
        fromRight = x + size.width() / 2 > screenWidth / 2;
        fromBottom = y + size.height() / 2 > screenHeight / 2;
        offsetX = fromRight ? screenWidth - size.width() - x : x;
        fromMiddle &= Math.abs(y + size.height() / 2 - screenHeight / 2) < screenHeight / 4;
        offsetY = fromMiddle ? y - screenHeight / 2 : fromBottom ? screenHeight - size.height() - y : y;
    }

    private static int clamp(int value, int max) {
        return Math.max(0, Math.min(value, max));
    }
}
