package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.TexturePack;
import com.vinixy.vista.core.TexturePack.Mode;
import com.vinixy.vista.fabric.TexturePacks.State;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The texture packs for one way of fighting, each with a button that fetches it and switches it on or off. */
final class MenuPacks extends Setting {
    private static final int ROW = 47;
    private static final int WIDE = 42;
    private static final int MOST = 3;
    /** Stays while the menu is closed. */
    private static Mode mode;

    private final double[] over = new double[MOST];
    private final double[] on = new double[MOST];

    private MenuPacks() {
        super("Packs");
    }

    static List<Setting> all() {
        mode = mode == null ? Mode.of(VistaClient.settings().pvp.style()) : mode;
        List<Chips.Chip> modes = new ArrayList<>();
        for (Mode m : Mode.offered()) {
            modes.add(new Chips.Chip(m.title, () -> mode == m, () -> mode = m));
        }
        return List.of(new Chips("Popular packs for", modes), new MenuPacks(),
                new Note("\"Get\" downloads a pack from its page on Modrinth, checks it and switches it on. One is on at a time."),
                new Note("Your knife and weapon skins cover a pack's weapons. To see those, switch skins off on the Weapons page."));
    }

    @Override
    List<String> items() {
        return mode.packs().stream().map(p -> p.title).toList();
    }

    static Item item(Mode mode) {
        return switch (mode) {
            case SWORD -> Items.DIAMOND_SWORD;
            case CRYSTAL -> Items.END_CRYSTAL;
            case MACE -> Items.MACE;
            case CART -> Items.TNT_MINECART;
            case AXE -> Items.DIAMOND_AXE;
            case SPEAR -> Items.DIAMOND_SPEAR;
            case POT -> Items.SPLASH_POTION;
            case UHC -> Items.GOLDEN_APPLE;
            case SMP -> Items.TOTEM_OF_UNDYING;
            case BEDWARS -> Items.BED.red();
        };
    }

    static Mode mode() {
        return mode == null ? Mode.SWORD : mode;
    }

    @Override
    int height(int width) {
        return MOST * ROW + 3;
    }

    private static int at(double x, double y, int width) {
        int row = (int) Math.floor((y - 2) / ROW);
        return x >= PAD && x < width - PAD && row >= 0 && row < mode().packs().size() && (y - 2) % ROW < ROW - 4 ? row : -1;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
        int mouse = at(mouseX, mouseY, width);
        List<TexturePack> packs = mode().packs();
        for (int i = 0; i < packs.size(); i++) {
            TexturePack pack = packs.get(i);
            State state = TexturePacks.state(pack);
            over[i] = ease(over[i], i == mouse ? 1 : 0, seconds);
            on[i] = ease(on[i], state == State.ON ? 1 : 0, seconds * 1.2);
            int left = x + PAD;
            int top = y + 2 + i * ROW;
            int wide = width - PAD * 2;
            int high = ROW - 4;
            canvas.panel(left - 1, top - 1, wide + 2, high + 2, 7,
                    Colors.mix(Colors.mix(0x14FFFFFF, 0x50FFFFFF, over[i]), theme.accent(), on[i]));
            canvas.panel(left, top, wide, high, 6, Colors.mix(theme.surface(), Colors.WHITE, 0.05 + 0.04 * over[i]));
            int room = wide - WIDE - 19;
            fitted(canvas, pack.title, left + 7, top + 12, room, theme.text(), true);
            fitted(canvas, pack.about(), left + 7, top + 37, wide - 14, theme.muted(), false);
            fitted(canvas, pack.hint, left + 7, top + 25, wide - 14, Colors.mix(theme.muted(), theme.text(), 0.6), false);
            button(canvas, theme, pack, state, i, left + wide - WIDE - 5, top + 3);
        }
    }

    private static void fitted(GuiCanvas canvas, String text, int x, int line, int room, int argb, boolean bold) {
        canvas.scaled(text, x, line, Math.min(1, (double) room / canvas.textWidth(text, bold)), argb, bold);
    }

    private void button(GuiCanvas canvas, MenuColors theme, TexturePack pack, State state, int i, int x, int y) {
        double lit = Math.max(on[i], state == State.LOADING ? 0 : over[i] * 0.85);
        canvas.panel(x, y, WIDE, 13, 5, Colors.mix(0x24FFFFFF, theme.accent(), lit));
        String word = switch (state) {
            case MISSING -> "Get";
            case LOADING -> (int) (TexturePacks.part(pack) * 100) + "%";
            case FAILED -> "Try again";
            case READY -> "Use";
            case ON -> over[i] > 0.5 ? "Off" : "On";
        };
        if (state == State.LOADING) {
            canvas.clip(x, y, (int) Math.round(WIDE * TexturePacks.part(pack)), 13);
            canvas.panel(x, y, WIDE, 13, 5, Colors.fade(theme.accent(), 0.6));
            canvas.unclip();
        }
        double size = Math.min(1, (WIDE - 6.0) / canvas.textWidth(word, true));
        canvas.scaled(word, x + (WIDE - canvas.textWidth(word, true) * size) / 2, y + 9.5, size,
                Colors.mix(theme.text(), theme.ink(), lit), true);
    }

    @Override
    void press(double x, double y, int width) {
        int index = at(x, y, width);
        if (index >= 0) {
            TexturePacks.press(mode().packs().get(index));
        }
    }

    @Override
    boolean reacts(double x, double y, int width) {
        return at(x, y, width) >= 0;
    }
}
