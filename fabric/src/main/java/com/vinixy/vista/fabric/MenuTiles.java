package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.HalationPlus;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;

/** Every choice at once as a shop shelf: a picture of each item with its name below. */
final class MenuTiles<E> extends Setting {
    private static final int GAP = 5;
    private static final int FOOT = 12;

    /** How the items are shown. Cards are wide landscapes with the name on them, shelves are square. */
    enum Kind { SHELF, CARD }

    interface Picture<E> {
        /**
         * The texture for an item in real pixels, or null while it is being painted. moving is how many seconds it has
         * been under the mouse or chosen, or -1 when it should stand still.
         */
        Identifier get(E item, int width, int height, double moving);
    }

    /** Items whose picture is square and reaches its own edges, so it needs room around it. */
    private Predicate<E> framed = item -> false;
    /** Whether an item is on. Usually that is the one that is chosen. */
    private Predicate<E> on;
    /** Whether an item is only tried on, and whether it belongs to Halation Plus. */
    private Predicate<E> tried = TryOn::has;
    private Predicate<E> marked = HalationPlus::has;
    private final Kind kind;
    private final List<E> items;
    private final Supplier<E> get;
    private final Consumer<E> set;
    private final Function<E, String> label;
    private final Function<E, MenuIcon> icon;
    private final Picture<E> picture;
    private final double[] over;
    private final double[] chosen;
    private final double[] seen;
    private final double[] moving;

    /** icon may give a drawing for items without a picture, such as "none". */
    MenuTiles(String name, Kind kind, List<E> items, Supplier<E> get, Consumer<E> set, Function<E, String> label,
              Function<E, MenuIcon> icon, Picture<E> picture) {
        super(name);
        this.kind = kind;
        this.items = items;
        this.get = get;
        this.set = set;
        this.label = label;
        this.icon = icon;
        this.picture = picture;
        on = item -> item.equals(get.get());
        over = new double[items.size()];
        chosen = new double[items.size()];
        seen = new double[items.size()];
        moving = new double[items.size()];
    }

    @Override
    List<String> items() {
        return items.stream().map(label).toList();
    }

    private int columns(int width) {
        return Math.max(kind == Kind.CARD ? 1 : 2, (width - PAD * 2 + GAP) / (kind == Kind.CARD ? 88 : 50));
    }

    private int tileWidth(int width) {
        return (width - PAD * 2 - GAP * (columns(width) - 1)) / columns(width);
    }

    private int tileHeight(int width) {
        int w = tileWidth(width);
        return kind == Kind.CARD ? Math.round(w * 0.56F) : w + FOOT - 4;
    }

    @Override
    int height(int width) {
        int rows = (items.size() + columns(width) - 1) / columns(width);
        return rows * (tileHeight(width) + GAP) + 4;
    }

    MenuTiles<E> framed(Predicate<E> which) {
        framed = which;
        return this;
    }

    /** For shelves with more than one item on. */
    MenuTiles<E> on(Predicate<E> which) {
        on = which;
        return this;
    }

    /** For a shelf with nothing but pieces of Halation Plus, where a sign on each would say nothing. */
    MenuTiles<E> tried(Predicate<E> which) {
        tried = which;
        marked = item -> false;
        return this;
    }

    @Override
    int chosenEnd(int width) {
        int index = items.indexOf(get.get());
        return index < 0 ? -1 : (index / columns(width) + 1) * (tileHeight(width) + GAP) + 4;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
        int w = tileWidth(width);
        int h = tileHeight(width);
        int mouse = at(mouseX, mouseY, width);
        for (int i = 0; i < items.size(); i++) {
            int left = x + PAD + i % columns(width) * (w + GAP);
            int top = y + 3 + i / columns(width) * (h + GAP);
            boolean selected = on.test(items.get(i));
            over[i] = ease(over[i], i == mouse ? 1 : 0, seconds);
            chosen[i] = ease(chosen[i], selected ? 1 : 0, seconds * 1.2);
            moving[i] = i == mouse || selected ? moving[i] + seconds : 0;
            if (canvas.shows(left - 2, top - 3, w + 4, h + 5)) {
                tile(canvas, theme, i, left, top - (int) Math.round(over[i] * 1.4), w, h, seconds);
            } else {
                seen[i] = 0;
            }
        }
    }

    private void tile(GuiCanvas canvas, MenuColors theme, int i, int x, int y, int w, int h, double seconds) {
        E item = items.get(i);
        canvas.sprite(Sprite.GLOW, x - 12, y - 10, w + 24, h + 24, Colors.fade(theme.accent(), 0.3 * chosen[i]));
        int rim = Colors.mix(Colors.mix(0x1CFFFFFF, 0x60FFFFFF, over[i]), theme.accent(), chosen[i]);
        canvas.panel(x - 1, y - 1, w + 2, h + 2, 7, tried.test(item) ? MenuPlus.GOLD : rim);
        int back = Colors.mix(theme.surface(), Colors.WHITE, 0.055 + 0.05 * over[i]);
        canvas.panel(x, y, w, h, 6, back);
        MenuIcon plain = icon.apply(item);
        int room = kind == Kind.CARD ? h : h - FOOT;
        if (plain != null) {
            int size = Math.min(18, room / 2);
            canvas.icon(plain, x + (w - size) / 2, y + (room - size) / 2 + 1, size,
                    Colors.mix(theme.muted(), theme.accent(), Math.max(chosen[i], over[i] * 0.5)));
        } else {
            if (kind == Kind.SHELF) {
                // A lamp behind every item, a little stronger for the one in hand.
                canvas.sprite(Sprite.GLOW, x + 1, y + 1, w - 2, room + 2,
                        Colors.fade(theme.accent(), 0.16 + 0.14 * Math.max(over[i], chosen[i])));
            }
            int scale = Math.min(canvas.pixels, Math.max(1, 200 / w));
            int inside = kind == Kind.CARD ? 0 : 1;
            int pw = w - inside * 2;
            int ph = kind == Kind.CARD ? h : room;
            Identifier id = picture.get(item, pw * scale, ph * scale, moving[i] > 0.12 ? moving[i] : -1);
            seen[i] = ease(seen[i], id == null ? 0 : 1, seconds * 0.6);
            if (id == null) {
                double pulse = 0.05 + 0.04 * Math.sin(System.currentTimeMillis() / 260.0 - i * 0.6);
                canvas.panel(x + w / 2 - 9, y + room / 2 - 2, 18, 3, 1, Colors.fade(Colors.WHITE, pulse * 2));
            } else {
                int color = Colors.fade(Colors.WHITE, seen[i]);
                if (framed.test(item)) {
                    int size = Math.min(pw, ph) - 6;
                    canvas.picture(id, x + (w - size) / 2, y + 1 + (room - size) / 2, size, size, color);
                } else {
                    canvas.picture(id, x + inside, y + inside, pw, ph, color);
                }
            }
        }
        int bright = kind == Kind.CARD ? theme.text() : theme.accent();
        int color = Colors.mix(Colors.mix(theme.muted(), theme.text(), over[i]), bright, chosen[i]);
        name(canvas, label.apply(item), x + (kind == Kind.CARD ? 7 : 2), y + h - (kind == Kind.CARD ? 7 : 4),
                w - (kind == Kind.CARD ? 20 : 4), color);
        if (marked.test(item)) {
            mark(canvas, x + 3, y + 3, Plus.member());
        }
        if (chosen[i] > 0.05) {
            int size = (int) Math.round(11 * chosen[i]);
            int cx = x + w - 9;
            int cy = y + 8;
            canvas.panel(cx - size / 2, cy - size / 2, size, size, size / 2, theme.accent());
            canvas.icon(MenuIcon.CHECK, cx - 4, cy - 4, 7, Colors.fade(theme.ink(), chosen[i]));
        }
    }

    /** A small gold sign on what belongs to Halation Plus, with a lock for everybody who cannot wear it. */
    private static void mark(GuiCanvas canvas, int x, int y, boolean open) {
        double size = 0.68;
        int lock = open ? 0 : 7;
        int wide = (int) Math.ceil(canvas.textWidth("Plus", true) * size) + 6 + lock;
        canvas.panel(x, y, wide, 9, 4, MenuPlus.GOLD);
        if (!open) {
            canvas.icon(MenuIcon.LOCK, x + 3, y + 2, 5, MenuPlus.INK);
        }
        canvas.scaled("Plus", x + 3 + lock, y + 6.8, size, MenuPlus.INK, true);
    }

    /** Long names get a little smaller, and the longest are cut. */
    private void name(GuiCanvas canvas, String text, int x, int line, int width, int argb) {
        boolean bold = kind == Kind.CARD;
        String shown = text;
        double size = Math.min(1, (double) width / canvas.textWidth(shown, bold));
        if (size < 0.66) {
            size = 0.66;
            while (canvas.textWidth(shown + "…", bold) * size > width && shown.length() > 1) {
                shown = shown.substring(0, shown.length() - 1);
            }
            shown += "…";
        }
        double left = bold ? x : x + (width - canvas.textWidth(shown, bold) * size) / 2;
        canvas.scaled(shown, left, line, size, argb, bold);
    }

    private int at(double x, double y, int width) {
        int w = tileWidth(width) + GAP;
        int h = tileHeight(width) + GAP;
        int column = (int) Math.floor((x - PAD) / w);
        int row = (int) Math.floor((y - 3) / h);
        int index = row * columns(width) + column;
        return x < 0 || y < 0 || column < 0 || column >= columns(width) || row < 0 || index >= items.size() ? -1 : index;
    }

    @Override
    void press(double x, double y, int width) {
        int index = at(x, y, width);
        if (index >= 0) {
            set.accept(items.get(index));
            moving[index] = 0;
        }
    }

    @Override
    boolean reacts(double x, double y, int width) {
        return at(x, y, width) >= 0;
    }
}
