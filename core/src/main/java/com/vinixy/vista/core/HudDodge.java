package com.vinixy.vista.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Moves parts of the HUD that are in the way of the chat, and back when it is gone. They glide instead of jumping. */
public final class HudDodge {
    public record Box(int x, int y, int width, int height) {
        boolean hits(Box o, int gap) {
            return x < o.x + o.width + gap && o.x < x + width + gap && y < o.y + o.height + gap && o.y < y + height + gap;
        }

        Box at(int newX, int newY) {
            return new Box(newX, newY, width, height);
        }
    }

    private static final int GAP = 4;
    /** Hearts, hunger and the hotbar are in the middle at the bottom. */
    private static final int BARS_WIDTH = 184;
    private static final int BARS_HEIGHT = 52;
    private static final double GLIDE = 70;

    /** How far each part is away from its own place now. */
    private final Map<String, double[]> away = new HashMap<>();
    private Box chat;
    private long now;
    private long last;

    /** Where the chat is in this frame, or null. */
    public void chat(Box place, long millis) {
        chat = place;
        last = now;
        now = millis;
    }

    void move(List<HudElement> shown, List<Box> boxes, int width, int height) {
        double part = now - last > 500 || now < last ? 1 : 1 - Math.exp((last - now) / GLIDE);
        Box[] goals = boxes.toArray(Box[]::new);
        for (int i = 0; i < goals.length; i++) {
            if (chat != null && goals[i].hits(chat, 0)) {
                goals[i] = free(i, goals, width, height);
            }
        }
        for (int i = 0; i < goals.length; i++) {
            Box own = boxes.get(i);
            double[] off = away.computeIfAbsent(shown.get(i).id, id -> new double[2]);
            off[0] += (goals[i].x - own.x - off[0]) * part;
            off[1] += (goals[i].y - own.y - off[1]) * part;
            boxes.set(i, own.at((int) Math.round(own.x + off[0]), (int) Math.round(own.y + off[1])));
        }
    }

    /** Above the chat, beside it, or where it was when there is no room at all. */
    private Box free(int index, Box[] all, int width, int height) {
        Box own = all[index];
        Box bars = new Box((width - BARS_WIDTH) / 2, height - BARS_HEIGHT, BARS_WIDTH, BARS_HEIGHT);
        int beside = chat.x + chat.width + GAP;
        int low = Math.min(own.y, height - 14 - GAP - own.height);
        Box[] places = {own.at(own.x, chat.y - GAP - own.height), own.at(beside, low),
            own.at(beside, height - BARS_HEIGHT - GAP - own.height), own.at(width - own.width - 5, low),
            own.at(width - own.width - 5, height - BARS_HEIGHT - GAP - own.height)};
        for (Box place : places) {
            boolean fits = place.x >= 0 && place.y >= 0 && place.x + place.width <= width && !place.hits(chat, 0)
                    && !place.hits(bars, 0);
            for (int i = 0; i < all.length && fits; i++) {
                fits = i == index || !place.hits(all[i], 1);
            }
            if (fits) {
                return place;
            }
        }
        return own;
    }
}
