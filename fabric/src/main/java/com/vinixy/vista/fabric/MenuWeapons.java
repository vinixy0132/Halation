package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Finish;
import com.vinixy.vista.core.Inspect;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.KnifePicture;
import com.vinixy.vista.core.Weapons;
import com.vinixy.vista.core.Weapons.Kind;
import com.vinixy.vista.fabric.MenuPages.Tab;
import com.vinixy.vista.fabric.MenuStage.Show;
import com.vinixy.vista.fabric.Setting.Chips;
import com.vinixy.vista.fabric.Setting.Chips.Chip;
import com.vinixy.vista.fabric.Setting.Heading;
import com.vinixy.vista.fabric.Setting.Note;
import com.vinixy.vista.fabric.Setting.Slider;
import com.vinixy.vista.fabric.Setting.Toggle;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;

/** The Weapons page, with the chosen weapon being inspected next to it. */
final class MenuWeapons extends MenuPreview {
    /** Pictures of a second of an inspect in the preview. */
    private static final int RATE = 14;
    /** Pictures of a knife that are lower than this show it without its finest lines, which would only flicker. */
    private static final int SMALL = 200;
    /** Which weapon the skins are for. */
    private static Kind kind = Kind.SWORD;

    private record Shape(Knife knife, Finish finish, int seed, int wear, int width, int height) {
    }

    private record Moment(Shape shape, Inspect.Style style, int frame) {
    }

    /** The paint of a knife. The first of several pictures of it makes it and the others wait for that. */
    private static final class Coat {
        private KnifePicture.Paint paint;

        synchronized KnifePicture.Paint of(Shape s) {
            if (paint == null) {
                paint = KnifePicture.Paint.of(s.knife, s.finish, s.seed, s.wear / 100.0, false);
            }
            return paint;
        }
    }

    /** How many moments back the preview looks for a finished picture. */
    private static final int BACK = 90;
    /** The last few knives of the preview, so that going back to one is quick. */
    private static final Map<Shape, Coat> COATS = new LinkedHashMap<>(8, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Shape, Coat> oldest) {
            return size() > 4;
        }
    };
    /** What the preview is about now. Pictures of anything else need not be painted any more. */
    private static volatile Shape wanted;

    /** The moments the preview wanted to show, the newest first, and the last picture that was finished in time. */
    private final Deque<Moment> asked = new ArrayDeque<>();
    private Identifier shown;
    private double clock;
    private long last;

    static List<Tab> tabs(Weapons w) {
        MenuTiles<Knife> shapes = new MenuTiles<>("Shape", MenuTiles.Kind.SHELF, List.of(Knife.values()), () -> w.knife,
                k -> w.knife = k, k -> k.title, k -> null,
                (k, width, height, moving) -> k == Knife.NONE ? WeaponLook.tile(Kind.SWORD, w.sword)
                        : knife(k, w.sword, width, height)).framed(k -> k == Knife.NONE);
        MenuTiles<Finish> skins = new MenuTiles<>("Skin", MenuTiles.Kind.SHELF, List.of(Finish.values()), () -> w.finish(kind),
                f -> w.finish(kind, f), f -> f == Finish.NONE && knife(w) ? "Bare Steel" : f.title, f -> f == Finish.NONE && !knife(w) ? MenuIcon.NONE : null,
                (f, width, height, moving) -> knife(w) ? knife(w.knife, f, width, height) : WeaponLook.tile(kind, f)).framed(f -> !knife(w));
        Chips kinds = new Chips("Weapon", Arrays.stream(Kind.values())
                .map(k -> new Chip(k.title, () -> kind == k, () -> kind = k)).toList());
        Chips hands = Chips.of("Hands", Weapons.Hands.class, () -> w.hands, h -> w.hands = h);
        Chips arms = new Chips("Arms", List.of(new Chip("Arms", () -> w.arms, () -> w.arms = true),
                new Chip("Gloves only", () -> !w.arms, () -> w.arms = false)));
        List<Setting> look = List.of(
                Chips.of("Inspect", Inspect.Style.class, () -> w.inspect, x -> w.inspect = x),
                new Slider("Inspect speed", 0.5, 2, 0.05, () -> w.inspectSpeed, d -> w.inspectSpeed = d, MenuPages::percent),
                new Toggle("Flourish when drawn", () -> w.draw, b -> w.draw = b),
                new Toggle("Sounds", () -> w.inspectSounds, b -> w.inspectSounds = b),
                new Toggle("Name on the screen", () -> w.caption, b -> w.caption = b),
                new Note("Press " + ToolKit.key("inspect") + " to inspect. Hold it to keep looking. Attacking always comes first."));
        List<Setting> details = List.of(
                new Toggle("Weapon skins", () -> w.enabled, b -> w.enabled = b),
                new Slider("Wear", 0, 1, 0.01, () -> w.wear, d -> w.wear = d, Weapons::wearTitle),
                new Slider("Pattern", 0, Weapons.SEEDS - 1, 1, () -> w.seed, d -> w.seed = (int) d,
                        d -> String.valueOf((int) d)),
                new Toggle("Kill counter", () -> w.counter, b -> w.counter = b),
                new Toggle("Shine", () -> w.shine, b -> w.shine = b),
                new Toggle("Enchantment glint", () -> w.glint, b -> w.glint = b),
                new Heading("Also show it"),
                new Toggle("From outside", () -> w.outside, b -> w.outside = b),
                new Toggle("In the hotbar", () -> w.icons, b -> w.icons = b),
                new Note("Only you see your knives and skins. For the game it stays the same sword."));
        MenuWeapons preview = new MenuWeapons();
        return List.of(new Tab("Knives", Show.SCREEN, preview, List.of(shapes), List.of(hands, arms)),
                new Tab("Skins", Show.SCREEN, preview, List.of(skins), List.of(kinds)),
                new Tab("Inspect", Show.SCREEN, preview, look, List.of()),
                new Tab("Details", Show.SCREEN, preview, details, List.of()));
    }

    private static boolean knife(Weapons w) {
        return kind == Kind.SWORD && w.knife != Knife.NONE;
    }

    private static Shape shape(Knife knife, Finish finish, int width, int height) {
        Weapons w = VistaClient.settings().weapons;
        return new Shape(knife, finish, w.seed, (int) Math.round(w.wear * 100), width, height);
    }

    /** All moments of an inspect show the same paint. A small picture on a shelf needs its own only once. */
    private static KnifePicture.Paint paint(Shape s) {
        if (s.height < SMALL) {
            return KnifePicture.Paint.of(s.knife, s.finish, s.seed, s.wear / 100.0, true);
        }
        Coat coat;
        synchronized (COATS) {
            coat = COATS.computeIfAbsent(s, k -> new Coat());
        }
        return coat.of(s);
    }

    /** The skin of the weapon whose skins are on show. */
    static String skin() {
        Weapons w = VistaClient.settings().weapons;
        return w.finish(kind) == Finish.NONE ? "None" : w.finish(kind).title;
    }

    /** The name of the weapon on show. */
    static String title() {
        Weapons w = VistaClient.settings().weapons;
        return knife(w) ? w.knife.title : kind.title;
    }

    private static Identifier knife(Knife knife, Finish finish, int width, int height) {
        Shape s = shape(knife, finish, width, height);
        return Pictures.get(s, width, height, true, () -> KnifePicture.tile(knife, paint(s), 0, width, height));
    }

    /** Knives and their inspects are always about the sword. */
    @Override
    void open(String first) {
        if (first.equals("Shape") || first.equals("Inspect")) {
            kind = Kind.SWORD;
        }
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height) {
        Weapons w = VistaClient.settings().weapons;
        open(hint);
        land(canvas, x, y, width, height, 1.1, 1.1);
        long now = System.nanoTime();
        clock += Math.min(0.1, (now - last) / 1e9) * w.inspectSpeed;
        last = now;
        Finish finish = w.finish(kind);
        if (knife(w)) {
            inspected(canvas, w, x, y, width, height);
        } else {
            Identifier flat = finish == Finish.NONE ? null : WeaponLook.tile(kind, finish);
            int size = height * 3 / 4;
            if (flat != null) {
                canvas.picture(flat, x + (width - size) / 2, y + (height - size) / 2 - height / 20, size, size, Colors.WHITE);
            }
        }
        String name = finish == Finish.NONE ? knife(w) ? "Bare Steel" : "The game's own look" : finish.title;
        canvas.panel(x + 5, y + height - 20, canvas.textWidth(name, true) + 16, 15, 4, 0xB40B0B14);
        canvas.panel(x + 9, y + height - 16, 2, 7, 1, finish.tier.color);
        canvas.text(name, x + 15, y + height - 16, Colors.WHITE, true);
    }

    private void inspected(GuiCanvas canvas, Weapons w, int x, int y, int width, int height) {
        // Twice the size of the menu's own pixels is sharp enough for something that moves.
        Shape s = shape(w.knife, w.sword, width * 2, height * 2);
        Inspect.Style style = w.inspect == Inspect.Style.RANDOM ? Inspect.Style.CLASSIC : w.inspect;
        int frames = (int) (Inspect.seconds(style, Kind.SWORD, w.knife) * RATE);
        int now = (int) (clock * RATE) % (frames + RATE / 2);
        wanted = s;
        Moment current = new Moment(s, style, Math.min(now, frames - 1));
        Identifier picture = moment(current);
        if (!current.equals(asked.peekFirst())) {
            asked.addFirst(current);
        }
        // The next ones are painted ahead. Until they are there the last finished one stays.
        for (int i = 1; i < 6; i++) {
            moment(new Moment(s, style, (now + i) % frames));
        }
        if (picture == null) {
            clock -= 1.0 / RATE / 2;
        }
        // While a slider is dragged the newest picture is never there yet, but one from a moment ago is.
        int back = 0;
        for (Moment m : asked) {
            Identifier done = Pictures.ready(m);
            back++;
            if (done != null) {
                shown = done;
                break;
            }
        }
        while (asked.size() > Math.min(back, BACK)) {
            asked.removeLast();
        }
        if (shown != null) {
            canvas.picture(shown, x, y, width, height, Colors.WHITE);
        }
    }

    private static Identifier moment(Moment m) {
        Shape s = m.shape;
        return Pictures.urgent(m, s.width, s.height, true, () -> KnifePicture.inspect(s.knife, paint(s), m.style,
                (double) m.frame / RATE, s.width, s.height), () -> s.equals(wanted));
    }
}
