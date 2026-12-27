package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.Colors;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

/** A keyboard on which Halation's keys are lit. The one under the mouse is brighter. */
final class MenuKeyboard extends MenuPreview {
    /** A key without anything on it that Halation could show. */
    private static final int BLANK = Integer.MIN_VALUE;
    private static final double ACROSS = 15;

    /** Which key it is and how many usual keys it is wide. */
    private record Cap(int code, double width) {
    }

    private static final Cap[][] ROWS = {
        row(1, InputConstants.KEY_GRAVE, InputConstants.KEY_1, InputConstants.KEY_2, InputConstants.KEY_3, InputConstants.KEY_4,
                InputConstants.KEY_5, InputConstants.KEY_6, InputConstants.KEY_7, InputConstants.KEY_8, InputConstants.KEY_9,
                InputConstants.KEY_0, InputConstants.KEY_MINUS, InputConstants.KEY_EQUALS, InputConstants.KEY_BACKSPACE),
        row(1.5, InputConstants.KEY_TAB, InputConstants.KEY_Q, InputConstants.KEY_W, InputConstants.KEY_E, InputConstants.KEY_R,
                InputConstants.KEY_T, InputConstants.KEY_Y, InputConstants.KEY_U, InputConstants.KEY_I, InputConstants.KEY_O,
                InputConstants.KEY_P, InputConstants.KEY_LBRACKET, InputConstants.KEY_RBRACKET, InputConstants.KEY_BACKSLASH),
        row(1.75, InputConstants.KEY_CAPSLOCK, InputConstants.KEY_A, InputConstants.KEY_S, InputConstants.KEY_D,
                InputConstants.KEY_F, InputConstants.KEY_G, InputConstants.KEY_H, InputConstants.KEY_J, InputConstants.KEY_K,
                InputConstants.KEY_L, InputConstants.KEY_SEMICOLON, InputConstants.KEY_APOSTROPHE, InputConstants.KEY_RETURN),
        row(2.25, InputConstants.KEY_LSHIFT, InputConstants.KEY_Z, InputConstants.KEY_X, InputConstants.KEY_C,
                InputConstants.KEY_V, InputConstants.KEY_B, InputConstants.KEY_N, InputConstants.KEY_M, InputConstants.KEY_COMMA,
                InputConstants.KEY_PERIOD, InputConstants.KEY_SLASH, InputConstants.KEY_RSHIFT),
        {new Cap(InputConstants.KEY_LCONTROL, 1.5), new Cap(BLANK, 1.25), new Cap(InputConstants.KEY_LALT, 1.25),
            new Cap(InputConstants.KEY_SPACE, 7), new Cap(InputConstants.KEY_RALT, 1.25), new Cap(BLANK, 1.25),
            new Cap(InputConstants.KEY_RCONTROL, 1.5)}};

    /** The first key has a width of its own and the last one fills the rest. */
    private static Cap[] row(double first, int... codes) {
        Cap[] all = new Cap[codes.length];
        for (int i = 0; i < codes.length; i++) {
            all[i] = new Cap(codes[i], i == 0 ? first : i == codes.length - 1 ? ACROSS - first - (codes.length - 2) : 1);
        }
        return all;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height) {
        land(canvas, x, y, width, height, 1.2, 1.2);
        canvas.fill(x, y, width, height, 0xD00A0A14);
        double unit = Math.min((width - 14) / ACROSS, (height - 12) / (double) ROWS.length);
        double left = x + (width - unit * ACROSS) / 2;
        double top = y + (height - unit * ROWS.length) / 2;
        int gap = unit > 14 ? 2 : 1;
        for (int r = 0; r < ROWS.length; r++) {
            double at = left;
            int from = (int) Math.round(top + r * unit);
            int tall = (int) Math.round(top + (r + 1) * unit) - from - gap;
            for (Cap cap : ROWS[r]) {
                int start = (int) Math.round(at);
                at += cap.width * unit;
                key(canvas, theme, cap.code, hint, start, from, (int) Math.round(at) - start - gap, tall);
            }
        }
    }

    private static void key(GuiCanvas canvas, MenuColors theme, int code, String hint, int x, int y, int width, int height) {
        boolean lit = false;
        boolean shown = false;
        InputConstants.Key here = code == BLANK ? InputConstants.UNKNOWN : InputConstants.Type.KEYBOARD.getOrCreate(code);
        if (code != BLANK) {
            for (KeyMapping k : MenuKey.ours()) {
                if (k.saveString().equals(here.getName())) {
                    lit = true;
                    shown |= Component.translatable(k.getName()).getString().equals(hint);
                }
            }
        }
        int face = shown ? Colors.mix(theme.accent(), Colors.WHITE, 0.35) : lit ? theme.accent() : 0xFF3B3B4E;
        int round = Math.max(2, height / 4);
        canvas.panel(x, y + 1, width, height, round, Colors.mix(face, 0xFF000000, 0.55));
        canvas.panel(x, y, width, height - 1, round, face);
        String name = code == BLANK || code == InputConstants.KEY_SPACE && !lit ? "" : here.getDisplayName().getString();
        if (name.isEmpty() || height < 9 || !lit && name.length() > 1) {
            return;
        }
        int room = name.length() == 1 ? width : width - 4;
        int letters = canvas.textWidth(name, true);
        if (letters * 0.6 > room) {
            return;
        }
        MenuUpdate.fitted(canvas, name, x + (width - Math.min(room, letters)) / 2, y + height / 2 + 3, room,
                lit ? theme.ink() : 0xFFB4B4C4, true);
    }
}
