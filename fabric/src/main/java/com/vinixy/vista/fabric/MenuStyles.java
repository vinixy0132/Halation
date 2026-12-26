package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Preset;
import com.vinixy.vista.core.PvpStyle;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** One tile with an item for each choice: ways of fighting, or presets. Above them stands what the chosen one does. */
final class MenuStyles<E extends Enum<E>> extends Setting {
    private static final int GAP = 5;
    private static final int FOOT = 13;
    private static final int LINE = 11;

    private final E[] all;
    private final Supplier<E> get;
    private final Consumer<E> set;
    private final Function<E, Item> item;
    private final Function<E, String> title;
    private final Function<E, String> hint;
    /** What stands above the tiles while none is chosen. */
    private final String none;
    private final double[] over;
    private final double[] chosen;
    private int measured = -1;
    private int lines;

    private MenuStyles(String name, Class<E> type, Supplier<E> get, Consumer<E> set, Function<E, Item> item,
                       Function<E, String> title, Function<E, String> hint, String none) {
        super(name);
        all = type.getEnumConstants();
        this.get = get;
        this.set = set;
        this.item = item;
        this.title = title;
        this.hint = hint;
        this.none = none;
        over = new double[all.length];
        chosen = new double[all.length];
    }

    @Override
    List<String> items() {
        return Arrays.stream(all).map(title).toList();
    }

    static MenuStyles<PvpStyle> fights() {
        return new MenuStyles<>("Style", PvpStyle.class, () -> VistaClient.settings().pvp.style(), style -> {
            VistaClient.settings().style(style);
            VistaClient.save();
        }, MenuStyles::item, style -> style.title, style -> style.hint, "");
    }

    static MenuStyles<Preset> presets() {
        return new MenuStyles<>("Preset", Preset.class, () -> VistaClient.settings().preset(), MenuSlots::choose,
                MenuStyles::item, preset -> preset.title, preset -> preset.hint,
                "Changes the whole look at once. You can undo it below.");
    }

    private static Item item(Preset preset) {
        return switch (preset) {
            case HALATION -> Items.AMETHYST_CLUSTER;
            case COZY -> Items.CHERRY_SAPLING;
            case INFERNO -> Items.BLAZE_POWDER;
            case FROST -> Items.SNOWBALL;
            case SHOW_OFF -> Items.NETHER_STAR;
            case CLEAN -> Items.NETHERITE_SWORD;
            case FPS -> Items.FEATHER;
            case CINEMATIC -> Items.SPYGLASS;
            case PLAIN -> Items.GRASS_BLOCK;
        };
    }

    static Item item(PvpStyle style) {
        return switch (style) {
            case OWN -> Items.PLAYER_HEAD;
            case SWORD -> Items.NETHERITE_SWORD;
            case CRYSTAL -> Items.END_CRYSTAL;
            case MACE -> Items.MACE;
            case CART -> Items.TNT_MINECART;
            case AXE -> Items.NETHERITE_AXE;
            case SPEAR -> Items.NETHERITE_SPEAR;
            case POT -> Items.SPLASH_POTION;
            case UHC -> Items.BOW;
        };
    }

    private static int columns(int width) {
        return width < 146 ? 2 : 3;
    }

    private static double step(int width) {
        return (width - PAD * 2 + GAP) / (double) columns(width);
    }

    private static int tall(int width) {
        return Math.clamp((int) step(width) - GAP - 12, 30, 40) + FOOT;
    }

    private int grid(int width) {
        return (all.length + columns(width) - 1) / columns(width) * (tall(width) + GAP);
    }

    @Override
    int height(int width) {
        return head(width) + grid(width) + 6;
    }

    /** The room for the longest description, so that nothing moves when another one is read. */
    private int head(int width) {
        if (width != measured) {
            measured = width;
            lines = new Note(none).lines(width).size();
            for (E e : all) {
                lines = Math.max(lines, new Note(hint.apply(e)).lines(width).size());
            }
        }
        return lines * LINE + 3;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
        int mouse = at(mouseX, mouseY, width);
        E now = get.get();
        E shown = mouse >= 0 ? all[mouse] : now;
        for (int i = 0; i < all.length; i++) {
            over[i] = ease(over[i], i == mouse ? 1 : 0, seconds);
            chosen[i] = ease(chosen[i], all[i] == now ? 1 : 0, seconds * 1.2);
            int column = i % columns(width);
            int left = x + PAD + (int) Math.round(column * step(width));
            int right = x + PAD + (int) Math.round((column + 1) * step(width)) - GAP;
            tile(canvas, theme, i, left, y + head(width) + 3 + i / columns(width) * (tall(width) + GAP) - (int) Math.round(over[i] * 1.4),
                    right - left, tall(width));
        }
        int line = y;
        for (String text : new Note(shown == null ? none : hint.apply(shown)).lines(width)) {
            canvas.textMiddle(text, x + PAD, line, LINE, theme.muted(), false);
            line += LINE;
        }
    }

    private void tile(GuiCanvas canvas, MenuColors theme, int i, int x, int y, int w, int h) {
        canvas.glow(x + w / 2, y + h / 2, w * 0.8, h * 0.8, Colors.fade(theme.accent(), 0.4 * chosen[i]));
        canvas.panel(x - 1, y - 1, w + 2, h + 2, 7,
                Colors.mix(Colors.mix(0x1CFFFFFF, 0x60FFFFFF, over[i]), theme.accent(), chosen[i]));
        canvas.panel(x, y, w, h, 6, Colors.mix(theme.surface(), Colors.WHITE, 0.055 + 0.05 * over[i]));
        MenuPreview.item(canvas, item.apply(all[i]), x + w / 2.0, y + (h - FOOT) / 2.0 + 2, (h - FOOT) * (0.72 + 0.08 * over[i]));
        String text = title.apply(all[i]);
        double size = Math.min(1, (w - 6.0) / canvas.textWidth(text, true));
        canvas.scaled(text, x + (w - canvas.textWidth(text, true) * size) / 2, y + h - 4, size,
                Colors.mix(theme.muted(), theme.text(), Math.max(over[i], chosen[i])), true);
    }

    private int at(double x, double y, int width) {
        double column = (x - PAD) / step(width);
        double row = (y - head(width) - 3) / (tall(width) + GAP);
        if (column < 0 || column >= columns(width) || row < 0) {
            return -1;
        }
        int index = (int) row * columns(width) + (int) column;
        return index < all.length ? index : -1;
    }

    @Override
    void press(double x, double y, int width) {
        int index = at(x, y, width);
        if (index >= 0) {
            set.accept(all[index]);
        }
    }

    @Override
    boolean reacts(double x, double y, int width) {
        return at(x, y, width) >= 0;
    }
}
