package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/** Whether Discord is linked, the code to do that with, and the button for the next step. */
final class MenuPlus extends Setting {
    /** The colour of everything that belongs to Halation Plus, and the one for writing on it. */
    static final int GOLD = 0xFFE8BE6A;
    static final int INK = 0xFF2A1B08;
    private static final int HEIGHT = 36;
    private static final int CODE = 30;
    private static final int WIDE = 46;
    private static final long COPIED = 2000;

    private double over;
    private long copied = -COPIED;

    MenuPlus() {
        super("Halation Plus");
    }

    private String button() {
        return switch (Plus.state()) {
            case ALONE -> "Link";
            case CODE -> Util.getMillis() - copied < COPIED ? "Copied" : "Copy";
            case LINKED -> "Check";
            case AWAY, REFUSED -> "Try again";
            case WAITING, MEMBER -> "";
        };
    }

    static String about() {
        return switch (Plus.state()) {
            case ALONE -> "Discord is not linked";
            case WAITING -> "One moment";
            case CODE -> "Works for " + Plus.minutes() + (Plus.minutes() == 1 ? " more minute" : " more minutes");
            case LINKED -> "Linked, but without the role so far";
            case MEMBER -> "You can wear everything here";
            case AWAY -> "The server did not answer";
            case REFUSED -> "Mojang did not confirm your account";
        };
    }

    @Override
    int height(int width) {
        return HEIGHT + (Plus.state() == Plus.State.CODE ? CODE : 0);
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
        over = ease(over, reacts(mouseX, mouseY, width) ? 1 : 0, seconds);
        boolean member = Plus.state() == Plus.State.MEMBER;
        String word = button();
        int left = x + PAD;
        int wide = width - PAD * 2;
        int high = height(width);
        int rim = Colors.mix(Colors.mix(0x14FFFFFF, 0x50FFFFFF, over), GOLD, member ? 0.8 : 0);
        canvas.panel(left - 1, y + 1, wide + 2, high - 4, 7, rim);
        canvas.panel(left, y + 2, wide, high - 6, 6, Colors.mix(theme.surface(), Colors.WHITE, 0.05 + 0.04 * over));
        int room = wide - 14 - (word.isEmpty() ? 0 : WIDE + 5);
        MenuUpdate.fitted(canvas, "Halation Plus", left + 7, y + 14, room, GOLD, true);
        MenuUpdate.fitted(canvas, about(), left + 7, y + 26, room, theme.muted(), false);
        if (!word.isEmpty()) {
            boolean first = Plus.state() == Plus.State.ALONE;
            double lit = first ? 1 : over * 0.85;
            int at = left + wide - WIDE - 6;
            canvas.panel(at, y + 10, WIDE, 14, 5, Colors.mix(0x24FFFFFF, theme.accent(), lit));
            double size = Math.min(1, (WIDE - 6.0) / canvas.textWidth(word, true));
            canvas.scaled(word, at + (WIDE - canvas.textWidth(word, true) * size) / 2, y + 20, size,
                    Colors.mix(theme.text(), theme.ink(), lit), true);
        }
        if (Plus.state() == Plus.State.CODE) {
            letters(canvas, theme, Plus.code(), left + 6, y + HEIGHT - 3, wide - 12);
        }
    }

    /** Every sign in its own box, so that none is misread or left out. */
    private static void letters(GuiCanvas canvas, MenuColors theme, String code, int x, int y, int width) {
        int gap = 3;
        int middle = 6;
        int box = Math.min(18, (width - gap * (code.length() - 1) - middle) / code.length());
        int left = x + (width - box * code.length() - gap * (code.length() - 1) - middle) / 2;
        for (int i = 0; i < code.length(); i++) {
            String sign = code.substring(i, i + 1);
            canvas.panel(left, y, box, 22, 4, Colors.fade(theme.text(), 0.1));
            canvas.scaled(sign, left + (box - canvas.textWidth(sign, true) * 1.3) / 2, y + 15.5, 1.3, theme.text(), true);
            left += box + gap + (i + 1 == code.length() / 2 ? middle : 0);
        }
    }

    @Override
    void press(double x, double y, int width) {
        if (!reacts(x, y, width)) {
            return;
        }
        switch (Plus.state()) {
            case ALONE -> Plus.link();
            case CODE -> {
                Minecraft.getInstance().keyboardHandler.setClipboard(Plus.code());
                copied = Util.getMillis();
            }
            default -> Plus.check();
        }
    }

    @Override
    boolean reacts(double x, double y, int width) {
        return !button().isEmpty() && x >= PAD && x < width - PAD && y >= 2 && y < height(width) - 4;
    }
}
