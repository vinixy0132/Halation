package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.fabric.Updates.State;

/** Which version is installed, whether there is a newer one, and the button that gets it. */
final class MenuUpdate extends Setting {
    private static final int HEIGHT = 36;
    private static final int WIDE = 46;

    private double over;

    MenuUpdate() {
        super("Version");
    }

    private static String button() {
        return !Updates.possible() ? "" : switch (Updates.state()) {
            case QUIET, NEWEST -> "Check";
            case FOUND -> "Update";
            case LOADING -> (int) (Updates.part() * 100) + "%";
            case FAILED -> "Try again";
            case LOOKING, READY -> "";
        };
    }

    private static String about() {
        return !Updates.possible() ? "This copy can not update itself" : switch (Updates.state()) {
            case QUIET -> "Not looking for newer versions";
            case LOOKING -> "Looking for a newer version";
            case NEWEST -> "This is the newest version";
            case FOUND -> "Version " + Updates.found() + " is out";
            case LOADING -> "Getting version " + Updates.found();
            case READY -> Updates.found() + " is put in when you close the game";
            case FAILED -> "That did not work";
        };
    }

    @Override
    int height(int width) {
        return HEIGHT;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
        boolean active = reacts(mouseX, mouseY, width);
        over = ease(over, active ? 1 : 0, seconds);
        String word = button();
        int left = x + PAD;
        int wide = width - PAD * 2;
        canvas.panel(left - 1, y + 1, wide + 2, HEIGHT - 4, 7, Colors.mix(0x14FFFFFF, 0x50FFFFFF, over));
        canvas.panel(left, y + 2, wide, HEIGHT - 6, 6, Colors.mix(theme.surface(), Colors.WHITE, 0.05 + 0.04 * over));
        int room = wide - 14 - (word.isEmpty() ? 0 : WIDE + 5);
        fitted(canvas, "Halation " + Updates.installed(), left + 7, y + 14, room, theme.text(), true);
        fitted(canvas, about(), left + 7, y + 26, room, theme.muted(), false);
        if (word.isEmpty()) {
            return;
        }
        boolean loading = Updates.state() == State.LOADING;
        double lit = loading ? 0 : Updates.state() == State.FOUND ? 1 : over * 0.85;
        int at = left + wide - WIDE - 6;
        int top = y + 10;
        canvas.panel(at, top, WIDE, 14, 5, Colors.mix(0x24FFFFFF, theme.accent(), lit));
        if (loading) {
            canvas.clip(at, top, (int) Math.round(WIDE * Updates.part()), 14);
            canvas.panel(at, top, WIDE, 14, 5, Colors.fade(theme.accent(), 0.6));
            canvas.unclip();
        }
        double size = Math.min(1, (WIDE - 6.0) / canvas.textWidth(word, true));
        canvas.scaled(word, at + (WIDE - canvas.textWidth(word, true) * size) / 2, top + 10, size,
                Colors.mix(theme.text(), theme.ink(), lit), true);
    }

    private static void fitted(GuiCanvas canvas, String text, int x, int line, int room, int argb, boolean bold) {
        canvas.scaled(text, x, line, Math.min(1, (double) room / canvas.textWidth(text, bold)), argb, bold);
    }

    @Override
    void press(double x, double y, int width) {
        if (reacts(x, y, width)) {
            Updates.press();
        }
    }

    @Override
    boolean reacts(double x, double y, int width) {
        return !button().isEmpty() && Updates.state() != State.LOADING && x >= PAD && x < width - PAD && y >= 2
                && y < HEIGHT - 4;
    }
}
