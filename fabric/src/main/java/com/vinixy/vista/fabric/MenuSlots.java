package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Preset;
import com.vinixy.vista.core.VistaSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;

/** Places for your own setups, and the way back to what was on before the last change. */
final class MenuSlots extends Setting {
    static final int SLOTS = 5;
    private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("vista-presets");
    private static final Path BEFORE = FOLDER.resolve("before.properties");
    private static final int WIDE = 44;
    private static final int GAP = 4;
    /** Below this width the buttons stand under the name. */
    private static final int NARROW = 170;
    /** How long a second click still means yes. */
    private static final long SURE = 3000;
    /** How often a setup was put aside for a preset. */
    private static int kept;

    /** What each slot holds, or null. The last one is the way back. */
    private final String[] about = new String[SLOTS + 1];
    private final double[][] over = new double[SLOTS + 1][2];
    /** What had been put aside when the last row was read. */
    private int seen = kept;
    private int asked = -1;
    private long askedAt;
    private int done = -1;
    private long doneAt;

    MenuSlots() {
        super("My presets");
        for (int i = 0; i <= SLOTS; i++) {
            look(i);
        }
    }

    /** Keeps what is on now, so that it can be brought back. */
    private static void keep() {
        write(VistaClient.settings(), BEFORE);
        kept++;
    }

    static void choose(Preset preset) {
        keep();
        VistaClient.settings().preset(preset);
        VistaClient.save();
    }

    private static boolean write(VistaSettings s, Path file) {
        try {
            s.save(file);
            return true;
        } catch (IOException e) {
            VistaClient.LOGGER.warn("Could not save {}", file, e);
            return false;
        }
    }

    private static Path file(int row) {
        return row == SLOTS ? BEFORE : FOLDER.resolve(row + 1 + ".properties");
    }

    private void look(int row) {
        about[row] = null;
        VistaSettings s = new VistaSettings();
        try {
            if (s.restore(file(row))) {
                Preset preset = s.preset();
                String world = preset == null ? label(s.visuals.theme) : preset.title;
                about[row] = s.pvp.style().ordinal() == 0 ? world : world + ", " + s.pvp.style().title;
            }
        } catch (IOException e) {
            VistaClient.LOGGER.warn("Could not read {}", file(row), e);
        }
    }

    private static int row(int width) {
        return width < NARROW ? 36 : 22;
    }

    @Override
    int height(int width) {
        return (SLOTS + 1) * row(width) + 4;
    }

    /** The left edge of a button: 0 saves, 1 loads. Saving and "Undo" are always at the end of the row. */
    private static int left(int row, int button, int width) {
        return width - PAD - WIDE - (button == 1 && row < SLOTS ? WIDE + GAP : 0);
    }

    private boolean there(int row, int button) {
        return button == 1 ? about[row] != null : row < SLOTS;
    }

    private int at(double x, double y, int width) {
        int row = (int) Math.floor((y - 2) / row(width));
        if (width < NARROW && (y - 2) % row(width) < 14) {
            return -1;
        }
        for (int button = 0; button < 2 && row >= 0 && row <= SLOTS; button++) {
            int left = left(row, button, width);
            if (x >= left && x < left + WIDE && there(row, button)) {
                return row * 2 + button;
            }
        }
        return -1;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
        // Picking a preset anywhere else gives the last row something new to bring back.
        if (seen != kept) {
            seen = kept;
            look(SLOTS);
        }
        int mouse = at(mouseX, mouseY, width);
        long now = System.currentTimeMillis();
        for (int row = 0; row <= SLOTS; row++) {
            int top = y + 2 + row * row(width);
            canvas.panel(x + PAD, top, width - PAD * 2, row(width) - 3, 6, Colors.mix(theme.surface(), Colors.WHITE, 0.05));
            String title = row == SLOTS ? about[row] == null ? "Nothing to undo yet" : "Before the last change" : about[row] == null ? "Slot " + (row + 1)
                    : row + 1 + "  " + about[row];
            boolean narrow = width < NARROW;
            int room = (narrow ? width - PAD : left(row, there(row, 1) ? 1 : 0, width)) - PAD - 12;
            int foot = top + (narrow ? 14 : 0);
            double size = Math.min(1, (double) room / canvas.textWidth(title, false));
            canvas.scaled(title, x + PAD + 7, (narrow ? top + 10 : top + 12), size, about[row] == null ? theme.muted() : theme.text(),
                    false);
            for (int button = 0; button < 2; button++) {
                boolean hit = mouse == row * 2 + button;
                over[row][button] = ease(over[row][button], hit ? 1 : 0, seconds);
                if (!there(row, button)) {
                    continue;
                }
                boolean fresh = done == row * 2 + button && now - doneAt < 1500;
                boolean sure = button == 0 && asked == row && now - askedAt < SURE;
                String word = button == 0 ? sure ? "Replace?" : fresh ? "Saved" : "Save" : fresh ? "Done" : row == SLOTS
                        ? "Undo" : "Load";
                double lit = fresh || sure ? 1 : over[row][button];
                int left = x + left(row, button, width);
                canvas.panel(left, foot + 2, WIDE, 15, 5, Colors.mix(0x24FFFFFF, theme.accent(), lit));
                canvas.textCentered(word, left, foot + 2, WIDE, 15, Colors.mix(theme.text(), theme.ink(), lit), false);
            }
        }
    }

    @Override
    void press(double x, double y, int width) {
        int hit = at(x, y, width);
        if (hit < 0) {
            return;
        }
        int row = hit / 2;
        long now = System.currentTimeMillis();
        boolean worked;
        if (hit % 2 == 0) {
            if (about[row] != null && (asked != row || now - askedAt >= SURE)) {
                asked = row;
                askedAt = now;
                return;
            }
            worked = write(VistaClient.settings(), file(row));
            look(row);
        } else {
            worked = load(row);
        }
        asked = -1;
        if (worked) {
            done = hit;
            doneAt = now;
        }
    }

    /** Takes over a slot. What was on before goes into the last row, so pressing "Undo" twice changes nothing. */
    private boolean load(int row) {
        VistaSettings s = VistaClient.settings();
        Path now = FOLDER.resolve("now.properties");
        try {
            if (!write(s, now) || !s.restore(file(row))) {
                return false;
            }
            Files.move(now, BEFORE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            VistaClient.LOGGER.warn("Could not load {}", file(row), e);
            return false;
        } finally {
            look(SLOTS);
        }
        VistaClient.save();
        return true;
    }

    @Override
    boolean reacts(double x, double y, int width) {
        return at(x, y, width) >= 0;
    }
}
