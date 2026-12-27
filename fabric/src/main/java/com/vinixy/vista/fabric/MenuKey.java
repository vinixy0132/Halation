package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.Colors;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** One of Halation's keys. After a click it waits for the new one. */
final class MenuKey extends Setting {
    private static final String OURS = "key.vista.";
    private static final int ROW = 21;
    private static final int LINE = 11;
    private static final int WARN = 0xFFFFC46B;

    private static KeyMapping waiting;
    /** The key that was just chosen, until it is let go. Its letter must not end up in the search. */
    private static int down = Integer.MIN_VALUE;

    private final KeyMapping key;
    private double active;

    private MenuKey(KeyMapping key) {
        super(Component.translatable(key.getName()).getString());
        this.key = key;
    }

    static List<Setting> all() {
        List<Setting> rows = new ArrayList<>();
        ours().forEach(k -> rows.add(new MenuKey(k)));
        return rows;
    }

    static List<KeyMapping> ours() {
        return Arrays.stream(Minecraft.getInstance().options.keyMappings).filter(k -> k.getName().startsWith(OURS)).toList();
    }

    /** Gives every key of Halation back the place it had at first. */
    static void reset() {
        ours().forEach(k -> k.setKey(k.getDefaultKey()));
        save();
    }

    private static void save() {
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    private static void choose(InputConstants.Key to) {
        waiting.setKey(to);
        waiting = null;
        save();
    }

    static void stop() {
        waiting = null;
        down = Integer.MIN_VALUE;
    }

    /** Whether a pressed key was meant for the row that waits. */
    static boolean takes(KeyEvent event) {
        if (waiting == null) {
            if (event.key() != down) {
                down = Integer.MIN_VALUE;
            }
            return false;
        }
        down = event.key();
        if (event.key() == InputConstants.KEY_ESCAPE) {
            waiting = null;
        } else if (event.key() != InputConstants.KEY_BACKSPACE) {
            choose(InputConstants.getKey(event));
        } else if (waiting.getName().equals(OURS + "menu")) {
            // Without this key nobody would find back into the menu.
            waiting = null;
        } else {
            choose(InputConstants.UNKNOWN);
        }
        return true;
    }

    /** The left button only ends the waiting, so that a wrong click never becomes a key. */
    static boolean takes(MouseButtonEvent event) {
        if (waiting == null) {
            return false;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            waiting = null;
        } else {
            choose(InputConstants.Type.MOUSE.getOrCreate(event.button()));
        }
        return true;
    }

    static boolean typing() {
        return waiting != null || down != Integer.MIN_VALUE;
    }

    static void letGo() {
        down = Integer.MIN_VALUE;
    }

    /** What else listens to this key, or nothing. */
    private String clash() {
        if (key.isUnbound()) {
            return "";
        }
        for (KeyMapping other : Minecraft.getInstance().options.keyMappings) {
            // These only do something together with F3 or a number.
            boolean quiet = other.getName().startsWith("key.debug.") || other.getName().endsWith("ToolbarActivator");
            if (other != key && !quiet && other.same(key)) {
                return "Also used for " + Component.translatable(other.getName()).getString();
            }
        }
        return "";
    }

    @Override
    int height(int width) {
        return clash().isEmpty() ? ROW : ROW + LINE;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
        boolean wait = waiting == key;
        active = ease(active, wait ? 1 : 0, seconds);
        String clash = clash();
        int height = height(width);
        canvas.panel(x + 3, y + 1, width - 6, height - 2, 6, Colors.fade(0x16FFFFFF, Math.max(hover, active)));
        String text = wait ? "Press a key" : key.isUnbound() ? "No key" : key.getTranslatedKeyMessage().getString();
        // In a narrow menu the key gives way, so that the name stays readable.
        int room = Math.max(38, width - PAD * 2 - 8 - canvas.textWidth(name, false));
        int wide = Math.clamp(canvas.textWidth(text, true) + 12, 22, room);
        int left = x + width - PAD - wide;
        int cap = Colors.mix(Colors.mix(0xFF2C2C38, 0xFF44445A, hover), theme.accent(), active);
        canvas.panel(left, y + 4, wide, 14, 4, Colors.mix(cap, 0xFF000000, 0.55));
        canvas.panel(left, y + 3, wide, 13, 4, cap);
        int color = Colors.mix(key.isUnbound() ? theme.muted() : theme.text(), theme.ink(), active);
        int letters = Math.min(wide - 10, canvas.textWidth(text, true));
        MenuUpdate.fitted(canvas, text, left + (wide - letters) / 2, y + 13, wide - 10, color, true);
        canvas.line(name, x + PAD, y, ROW, left - x - PAD - 5, Colors.mix(theme.muted(), theme.text(), Math.max(0.6, hover)), false);
        if (!clash.isEmpty()) {
            canvas.line(clash, x + PAD, y + ROW - 3, LINE, width - PAD * 2, WARN, false);
        }
    }

    @Override
    void press(double x, double y, int width) {
        waiting = key;
    }
}
