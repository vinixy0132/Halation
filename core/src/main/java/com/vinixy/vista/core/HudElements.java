package com.vinixy.vista.core;

import java.time.chrono.IsoChronology;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/** Every built-in HUD element with its default position. */
public final class HudElements {
    /** From one small part to the next in a column. */
    static final int ROW = 18;
    private static final int HEIGHT = 15;
    private static final int PAD = 6;
    private static final int RADIUS = 5;
    /** Whether the computer's region counts twelve hours twice, as in the United States. */
    private static final boolean TWELVE = twelve(Locale.getDefault(Locale.Category.FORMAT));
    private static final DateTimeFormatter CLOCK = clock(TWELVE);

    private HudElements() {
    }

    static boolean twelve(Locale region) {
        return DateTimeFormatterBuilder.getLocalizedDateTimePattern(null, FormatStyle.SHORT, IsoChronology.INSTANCE, region)
                .indexOf('h') >= 0;
    }

    static DateTimeFormatter clock(boolean twelve) {
        return DateTimeFormatter.ofPattern(twelve ? "h:mm" : "HH:mm", Locale.ROOT);
    }

    public static List<HudElement> defaults() {
        return List.of(
                new Pill("fps", "FPS", true, false, 5, 5, v -> new Text(String.valueOf(v.fps()), "fps")),
                new Pill("ping", "Ping", true, false, 5, 23,
                        v -> v.pingMillis() < 0 ? null : new Text(String.valueOf(v.pingMillis()), "ms")),
                new Pill("coords", "Coordinates", true, false, 5, 41, v -> new Text(
                        floor(v.x()) + "  " + floor(v.y()) + "  " + floor(v.z()), "xyz")),
                new Pill("clock", "Clock", false, true, 5, 5, v -> new Text(CLOCK.format(v.time()), !TWELVE ? "time" : v.time().getHour() < 12 ? "am" : "pm")),
                new Pill("session", "Session time", false, true, 5, 23,
                        v -> new Text(duration(v.sessionMillis() / 1000), "played")),
                new Compass(), new Verse(), new Effects(), new Armor(), new Keystrokes(), new Player(), new Stock(), new Charge(),
                new Pill("combo", "Combo", false, false, 5, 59,
                        v -> v.combat().combo() < 2 ? null : new Text(String.valueOf(v.combat().combo()), "hits in a row")),
                new Pill("reach", "Reach of your last hit", false, false, 5, 77, v -> v.combat().reach() < 0 ? null
                        : new Text(String.format(Locale.ROOT, "%.2f", v.combat().reach()), "blocks")),
                new Cooldowns(), new ArmorWarning(), new Smash(), new Draw(),
                new Pill("movement", "Sprint and sneak lock", true, false, 5, 95,
                        v -> v.body().movement().isEmpty() ? null : new Text(v.body().movement(), "")),
                new Pill("speed", "Speed", false, false, 5, 113,
                        v -> new Text(String.format(Locale.ROOT, "%.1f", v.body().speed()), "blocks/s")),
                new Pill("saturation", "Saturation", false, false, 5, 131,
                        v -> new Text(String.format(Locale.ROOT, "%.1f", v.body().saturation()), "saturation")),
                new Pill("day", "Day", false, false, 5, 149, v -> new Text(String.valueOf(v.body().day()), "day")),
                new Pill("server", "Server", false, false, 5, 167,
                        v -> v.body().server().isEmpty() ? null : new Text(v.body().server(), "")),
                new Pill("memory", "Memory", false, false, 5, 185,
                        v -> new Text(v.body().memoryPercent() + "%", "memory")));
    }

    private record Text(String value, String unit) {
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }

    static String duration(long seconds) {
        return seconds >= 3600
                ? String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
                : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** A value in bold with a quiet unit after it. */
    private static final class Pill extends HudElement {
        private final Function<GameView, Text> text;

        Pill(String id, String title, boolean enabled, boolean right, int x, int y, Function<GameView, Text> text) {
            super(id, title, enabled, right, false, x, y);
            this.text = text;
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            Text t = text.apply(view);
            return t == null ? new Size(0, 0)
                    : new Size(canvas.textWidth(t.value(), true) + (t.unit().isEmpty() ? 0 : 4)
                            + canvas.textWidth(t.unit(), false) + PAD * 2, HEIGHT);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            Text t = text.apply(view);
            if (t == null) {
                return;
            }
            Size size = size(canvas, view);
            canvas.panel(x, y, size.width(), HEIGHT, RADIUS, theme.panel());
            canvas.textMiddle(t.value(), x + PAD, y, HEIGHT, theme.text, true);
            canvas.textMiddle(t.unit(), x + PAD + canvas.textWidth(t.value(), true) + 4, y, HEIGHT, theme.muted(), false);
        }
    }

    /** A strip of the horizon that slides as you turn. */
    static final class Compass extends HudElement {
        private static final int WIDTH = 132;
        /** Next to the time and the battery the strip is shorter. */
        private static final int SHORT = 108;
        private static final int SIDE = 56;
        private static final int BATTERY = 23;
        private static final double DEGREES = 150;
        /** Minecraft yaw: 0 is south and it grows clockwise. */
        private static final String[] NAMES = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

        /** The time on the left and signal, wifi and battery on the right, like at the top of a phone. */
        boolean phone = true;

        Compass() {
            super("compass", "Compass", true, false, false, 0, 5);
            centered = true;
        }

        /**
         * The battery is only for looks: it loses a percent every two minutes, and at 15 it is charged again.
         */
        static int battery(long sessionMillis) {
            long step = sessionMillis / 24_000 % 450;
            return step < 425 ? 100 - (int) (step / 5) : (int) (15 + (step - 425) * 85 / 25);
        }

        /** Full bars alone and with a quick answer from the server, one bar with a slow one. */
        static int bars(int ping) {
            return ping < 80 ? 4 : ping < 150 ? 3 : ping < 250 ? 2 : 1;
        }

        private static void status(Canvas canvas, GameView view, Theme theme, int x, int y) {
            String time = CLOCK.format(view.time());
            canvas.textCentered(time, x, y, SIDE, HEIGHT + 2, theme.text, true);
            int low = y + 12;
            int at = x + SIDE + SHORT + 1;
            for (int bar = 0; bar < 4; bar++) {
                int high = 3 + bar * 2 - bar / 3;
                canvas.panel(at + bar * 3, low - high, 2, high, 1,
                        Colors.fade(theme.accent, bar < bars(view.pingMillis()) ? 1 : 0.35));
            }
            canvas.wifi(at + 13, low - 9, 10, theme.accent);

            int left = at + 25;
            int level = battery(view.sessionMillis());
            int fill = (int) Math.round(level / 100.0 * BATTERY);
            // One colour for the whole number, which can be read on both parts.
            boolean dark = Colors.light(theme.accent) > 0.33;
            int number = dark ? Colors.mix(theme.surface(), 0xFF000000, 0.5) : Colors.WHITE;
            int empty = Colors.mix(theme.surface(), theme.accent, dark ? 0.6 : 0.4);
            canvas.panel(left, low - 9, BATTERY, 10, 3, empty);
            canvas.panel(left + BATTERY + 1, low - 6, 1, 4, 0, empty);
            canvas.clip(left, low - 9, fill, 10);
            canvas.panel(left, low - 9, BATTERY, 10, 3, theme.accent);
            canvas.unclip();
            canvas.textCentered(String.valueOf(level), left, low - 9, BATTERY, 10, number, true);
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            return new Size(phone ? SHORT + SIDE * 2 : WIDTH, HEIGHT + 2);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            int wide = size(canvas, view).width();
            int strip = phone ? SHORT : WIDTH;
            canvas.panel(x, y, wide, HEIGHT + 2, phone ? 8 : RADIUS, theme.panel());
            if (phone) {
                status(canvas, view, theme, x, y);
            }
            for (int mark = 0; mark < 24; mark++) {
                double away = turn(mark * 15 - view.yaw());
                if (Math.abs(away) > DEGREES / 2) {
                    continue;
                }
                int at = x + wide / 2 + (int) Math.round(away / DEGREES * (strip - 14));
                double fade = 1 - Math.pow(Math.abs(away) / (DEGREES / 2), 2);
                if (mark % 3 == 0) {
                    String name = NAMES[mark / 3];
                    boolean main = name.length() == 1;
                    canvas.textMiddle(name, at - canvas.textWidth(name, main) / 2, y, HEIGHT + 1,
                            Colors.fade(name.equals("N") ? theme.accent : main ? theme.text : theme.muted(), fade), main);
                } else {
                    canvas.fill(at, y + 7, 1, 3, Colors.fade(theme.muted(), fade * 0.6));
                }
            }
            canvas.panel(x + wide / 2 - 4, y + HEIGHT, 8, 2, 1, theme.accent);
        }

        static double turn(double degrees) {
            return degrees - Math.floor((degrees + 180) / 360) * 360;
        }
    }

    /** The line that is being sung. Each word takes the theme's colour when its turn comes. */
    static final class Verse extends HudElement {
        private static final int WIDEST = 230;
        private static final int EDGE = 9;
        private static final double FADE = 180;

        /** Moves the words to later or earlier, in seconds. */
        double late;
        /** Where else the words come up, and how large they are there. */
        final Set<LyricStage.Place> places = EnumSet.noneOf(LyricStage.Place.class);
        double zoom = 1;

        Verse() {
            super("lyrics", "Lyrics (looked up at LRCLIB)", false, false, false, 0, 25);
            centered = true;
        }

        long moment(Music m) {
            return m.position(System.currentTimeMillis()) - Math.round(late * 1000);
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            Lyrics.Line line = view.music() == null ? null : view.music().lyrics().at(moment(view.music()));
            return line == null ? new Size(0, 0)
                    : new Size(Math.min(WIDEST, canvas.textWidth(line.text(), true) + EDGE * 2), HEIGHT + 2);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            Music m = view.music();
            long at = m == null ? 0 : moment(m);
            Lyrics.Line line = m == null ? null : m.lyrics().at(at);
            if (line == null) {
                return;
            }
            String text = line.text();
            int full = canvas.textWidth(text, true);
            int room = Math.min(WIDEST - EDGE * 2, full);
            double sung = line.sung(at);
            int whole = (int) sung;
            int done = canvas.textWidth(text.substring(0, whole), true);
            if (whole < text.length()) {
                done += (int) Math.round((canvas.textWidth(text.substring(0, whole + 1), true) - done) * (sung - whole));
            }
            // A long line slides along with the singer.
            int left = x + EDGE - Math.clamp(done - room / 2, 0, full - room);
            canvas.panel(x, y, room + EDGE * 2, HEIGHT + 2, 8, theme.panel());
            double shown = Math.clamp((at - line.start()) / FADE + 1, 0.55, 1);
            int split = Math.clamp(left + done, x + EDGE, x + EDGE + room);
            canvas.clip(split, y, x + EDGE + room - split + 1, HEIGHT + 2);
            canvas.textMiddle(text, left, y, HEIGHT + 2, Colors.fade(theme.text, 0.62 * shown), true);
            canvas.unclip();
            canvas.clip(x + EDGE, y, split - x - EDGE, HEIGHT + 2);
            canvas.textMiddle(text, left, y, HEIGHT + 2, theme.accent, true);
            canvas.unclip();
        }
    }

    private static final class Effects extends HudElement {
        private static final int ROW = 13;

        Effects() {
            super("effects", "Potion effects", true, false, true, 5, 5);
        }

        private static String name(GameView.Effect e) {
            return e.level() > 1 ? e.name() + " " + e.level() : e.name();
        }

        private static String left(GameView.Effect e) {
            return e.ticksLeft() < 0 ? "∞" : duration(e.ticksLeft() / 20);
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            if (view.effects().isEmpty()) {
                return new Size(0, 0);
            }
            int width = 0;
            for (GameView.Effect e : view.effects()) {
                width = Math.max(width, canvas.textWidth(name(e), false) + canvas.textWidth(left(e), true));
            }
            return new Size(width + 12 + 7 + PAD * 2, view.effects().size() * ROW + 4);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            Size size = size(canvas, view);
            canvas.panel(x, y, size.width(), size.height(), RADIUS, theme.panel());
            int row = y + 2;
            for (GameView.Effect e : view.effects()) {
                canvas.panel(x + PAD, row + ROW / 2 - 2, 4, 4, 2, e.color() | 0xFF000000);
                canvas.textMiddle(name(e), x + PAD + 8, row, ROW, theme.text, false);
                String left = left(e);
                boolean ending = e.ticksLeft() >= 0 && e.ticksLeft() < 200;
                canvas.textMiddle(left, x + size.width() - PAD - canvas.textWidth(left, true), row, ROW,
                        ending ? theme.accent : theme.muted(), true);
                row += ROW;
            }
        }
    }

    /** Armor icons in a row, each over a thin durability bar. */
    private static final class Armor extends HudElement {
        private static final int CELL = 20;

        Armor() {
            super("armor", "Armour durability", true, true, true, 5, 5);
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            return view.gear().isEmpty() ? new Size(0, 0) : new Size(view.gear().size() * CELL + 6, 26);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            Size size = size(canvas, view);
            canvas.panel(x, y, size.width(), size.height(), RADIUS, theme.panel());
            for (int i = 0; i < view.gear().size(); i++) {
                GameView.Gear gear = view.gear().get(i);
                int left = x + 3 + i * CELL;
                canvas.gearIcon(i, left + 2, y + 3);
                if (gear.maxDurability() > 0) {
                    double part = (double) gear.durabilityLeft() / gear.maxDurability();
                    canvas.panel(left + 2, y + 21, 16, 2, 1, 0x50FFFFFF);
                    canvas.panel(left + 2, y + 21, Math.max(2, (int) Math.round(16 * part)), 2, 1,
                            Colors.durability(part));
                }
            }
        }
    }

    private static final class Keystrokes extends HudElement {
        private static final int KEY = 19;
        /** The mouse buttons have two lines. */
        private static final int BUTTON = 24;
        private static final int GAP = 2;
        private static final int WIDTH = KEY * 3 + GAP * 2;
        private final double[] pressed = new double[7];
        private long last;

        Keystrokes() {
            super("keystrokes", "Keystrokes and CPS", true, true, false, 5, 41);
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            return new Size(WIDTH, KEY * 2 + BUTTON + GAP * 3 + 10);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            GameView.Keys k = view.keys();
            boolean[] down = {k.forward(), k.left(), k.back(), k.right(), k.attack(), k.use(), k.jump()};
            double seconds = Math.clamp((view.sessionMillis() - last) / 1000.0, 0, 0.1);
            last = view.sessionMillis();
            for (int i = 0; i < down.length; i++) {
                // Quick to light up, slower to fade.
                pressed[i] += ((down[i] ? 1 : 0) - pressed[i]) * (1 - Math.exp(-seconds * (down[i] ? 40 : 11)));
            }
            int step = KEY + GAP;
            int half = (WIDTH - GAP) / 2;
            key(canvas, theme, "W", 0, x + step, y, KEY, KEY);
            key(canvas, theme, "A", 1, x, y + step, KEY, KEY);
            key(canvas, theme, "S", 2, x + step, y + step, KEY, KEY);
            key(canvas, theme, "D", 3, x + step * 2, y + step, KEY, KEY);
            mouse(canvas, theme, view.leftCps(), 4, x, y + step * 2, half);
            mouse(canvas, theme, view.rightCps(), 5, x + half + 1 + GAP, y + step * 2, WIDTH - half - 1 - GAP);
            int space = y + step * 2 + BUTTON + GAP;
            key(canvas, theme, "", 6, x, space, WIDTH, 10);
            canvas.panel(x + WIDTH / 2 - 9, space + 4, 18, 2, 1, ink(theme, 6));
        }

        private int ink(Theme theme, int index) {
            return Colors.mix(theme.text, 0xFF111A18, pressed[index]);
        }

        private void key(Canvas canvas, Theme theme, String label, int index, int x, int y, int width, int height) {
            canvas.panel(x, y, width, height, 4, Colors.mix(theme.panel(), theme.accent, pressed[index]));
            canvas.textCentered(label, x, y, width, height, ink(theme, index), true);
        }

        private void mouse(Canvas canvas, Theme theme, int cps, int index, int x, int y, int width) {
            canvas.panel(x, y, width, BUTTON, 4, Colors.mix(theme.panel(), theme.accent, pressed[index]));
            canvas.textFitted(index == 4 ? "LMB" : "RMB", x + 3, y + 3, width - 6, 9, 0.95, ink(theme, index), true);
            canvas.textFitted(cps + " CPS", x + 3, y + 13, width - 6, 8, 0.75,
                    Colors.mix(theme.muted(), ink(theme, index), Math.max(pressed[index], cps > 0 ? 0.6 : 0)), true);
        }
    }

    /** The song that is playing on this computer, with its picture, service and progress. */
    private static final class Player extends HudElement {
        private static final int WIDTH = 156;
        private static final int TALL = 36;
        private static final int COVER = 28;

        Player() {
            super("music", "Music (Spotify, YouTube and more)", true, true, true, 5, 67);
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            return view.music() == null ? new Size(0, 0) : new Size(WIDTH, TALL);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            Music m = view.music();
            if (m == null) {
                return;
            }
            long now = System.currentTimeMillis();
            int color = m.service().color == 0 ? theme.accent : 0xFF000000 | m.service().color;
            canvas.panel(x, y, WIDTH, TALL, 6, theme.panel());
            if (m.cover() == 0 || !canvas.cover(m.cover(), x + 4, y + 4, COVER)) {
                canvas.panel(x + 4, y + 4, COVER, COVER, 4, Colors.mix(theme.surface(), color, 0.35));
                canvas.note(x + 9, y + 9, COVER - 10, color);
            }
            int left = x + COVER + 10;
            int width = WIDTH - COVER - 16;
            scrolling(canvas, m.title(), left, y + 3, width - 14, theme.text, true, now);
            for (int i = 0; i < 3; i++) {
                int bar = m.playing() ? 2 + (int) Math.round(5 * Noise.smooth(now / 160.0 + i * 9.7, 64, 30 + i)) : 2;
                canvas.fill(x + WIDTH - 15 + i * 3, y + 12 - bar, 2, bar, color);
            }
            String from = m.artist().isBlank() ? m.service().title : m.artist();
            canvas.panel(left, y + 17, 4, 4, 2, color);
            scrolling(canvas, from, left + 7, y + 13, width - 7, theme.muted(), false, now);
            long at = m.position(now);
            String time = duration(at / 1000);
            if (m.lengthMillis() > 0) {
                String total = duration(m.lengthMillis() / 1000);
                int side = Math.max(canvas.textWidth(total, false), canvas.textWidth(time, false));
                int track = width - side * 2 - 8;
                canvas.textMiddle(time, left, y + 23, 11, theme.muted(), false);
                canvas.textMiddle(total, left + width - canvas.textWidth(total, false), y + 23, 11, theme.muted(), false);
                canvas.panel(left + side + 4, y + 28, track, 2, 1, Colors.fade(theme.text, 0.22));
                canvas.panel(left + side + 4, y + 28, Math.max(2, (int) (track * at / m.lengthMillis())), 2, 1, color);
            } else {
                canvas.textMiddle(m.artist().isBlank() ? time : m.service().title, left, y + 23, 11, theme.muted(), false);
            }
        }

        /** Long names slide to the left, wait, and start again. */
        private static void scrolling(Canvas canvas, String text, int x, int y, int width, int argb, boolean bold, long now) {
            int full = canvas.textWidth(text, bold);
            if (full <= width) {
                canvas.textMiddle(text, x, y, 12, argb, bold);
                return;
            }
            int loop = full + 24;
            double wait = 2500;
            double slide = loop * 45.0;
            int shift = (int) Math.max(0, (now % (long) (wait + slide) - wait) / 45);
            canvas.clip(x, y, width, 12);
            canvas.textMiddle(text, x - shift, y, 12, argb, bold);
            canvas.textMiddle(text, x - shift + loop, y, 12, argb, bold);
            canvas.unclip();
        }
    }

    /** What you carry for a fight, counted. Kinds you have none of take no room. */
    private static final class Stock extends HudElement {
        private static final int CELL = 19;

        Stock() {
            super("stock", "Supplies for the fight", true, true, true, 5, 36);
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            long kinds = view.combat().stock().stream().filter(n -> n > 0).count();
            return kinds == 0 ? new Size(0, 0) : new Size((int) kinds * CELL + 5, 26);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            canvas.panel(x, y, size(canvas, view).width(), 26, RADIUS, theme.panel());
            int left = x + 3;
            for (int i = 0; i < view.combat().stock().size(); i++) {
                int count = view.combat().stock().get(i);
                if (count > 0) {
                    canvas.stockIcon(i, left + 1, y + 1);
                    canvas.textCentered(String.valueOf(count), left, y + 16, CELL - 1, 10, theme.text, true);
                    left += CELL;
                }
            }
        }
    }

    /** Fills up until the next hit is at full strength, then disappears. */
    private static final class Charge extends HudElement {
        private static final int WIDTH = 54;

        Charge() {
            super("charge", "Hit strength bar", false, false, false, 0, 20);
            centered = true;
            fromMiddle = true;
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            return view.combat().charge() >= 1 ? new Size(0, 0) : new Size(WIDTH, 5);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            double charge = Math.clamp(view.combat().charge(), 0, 1);
            canvas.panel(x, y, WIDTH, 5, 2, theme.panel());
            canvas.panel(x + 1, y + 1, Math.max(3, (int) Math.round((WIDTH - 2) * charge)), 3, 1,
                    Colors.mix(theme.text, theme.accent, charge));
        }
    }

    /** How far you have fallen with a mace, and what that adds to the hit. It lights up once the smash counts. */
    private static final class Smash extends HudElement {
        Smash() {
            super("smash", "Mace: fall height and smash damage", true, false, false, 0, -34);
            centered = true;
            fromMiddle = true;
        }

        private static String number(double value) {
            return String.format(Locale.ROOT, "%.1f", value);
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            GameView.Combat c = view.combat();
            if (c.fall() < 0.6) {
                return new Size(0, 0);
            }
            int width = canvas.textWidth(number(c.fall()), true) + 4 + canvas.textWidth("blocks", false) + PAD * 2;
            return new Size(c.smash() <= 0 ? width : width + 17 + canvas.textWidth("+" + number(c.smash()), true)
                    + canvas.textWidth("damage", false), HEIGHT + 1);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            GameView.Combat c = view.combat();
            Size size = size(canvas, view);
            if (size.width() == 0) {
                return;
            }
            boolean ready = c.smash() > 0;
            canvas.panel(x, y, size.width(), size.height(), RADIUS, theme.panel());
            int at = part(canvas, theme, number(c.fall()), "blocks", x + PAD, y, ready ? theme.text : theme.muted());
            if (ready) {
                canvas.fill(at + 6, y + 4, 1, size.height() - 8, Colors.fade(theme.text, 0.25));
                part(canvas, theme, "+" + number(c.smash()), "damage", at + 13, y, theme.accent);
            }
        }

        private static int part(Canvas canvas, Theme theme, String value, String unit, int x, int y, int color) {
            canvas.textMiddle(value, x, y, HEIGHT + 1, color, true);
            int after = x + canvas.textWidth(value, true) + 4;
            canvas.textMiddle(unit, after, y, HEIGHT + 1, theme.muted(), false);
            return after + canvas.textWidth(unit, false);
        }
    }

    /** Fills up while a bow, crossbow or trident is drawn. Full strength shows in the accent colour. */
    private static final class Draw extends HudElement {
        private static final int WIDTH = 42;

        Draw() {
            super("draw", "Bow, crossbow and trident draw", false, false, false, 0, 14);
            centered = true;
            fromMiddle = true;
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            return view.combat().draw() < 0 ? new Size(0, 0) : new Size(WIDTH, 5);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            double drawn = Math.clamp(view.combat().draw(), 0, 1);
            canvas.panel(x, y, WIDTH, 5, 2, theme.panel());
            canvas.panel(x + 1, y + 1, Math.max(3, (int) Math.round((WIDTH - 2) * drawn)), 3, 1,
                    drawn >= 1 ? theme.accent : theme.text);
        }
    }

    /** Pearls, shields and everything else that has to recover, each with a bar that runs out. */
    private static final class Cooldowns extends HudElement {
        private static final int ROW = 16;
        private static final int LEAST = 78;

        Cooldowns() {
            super("cooldowns", "Item cooldowns", true, false, false, 0, 28);
            centered = true;
            fromMiddle = true;
        }

        private static String left(GameView.Cooldown c) {
            return String.format(Locale.ROOT, "%.1f", c.seconds());
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            List<GameView.Cooldown> all = view.body().cooldowns();
            if (all.isEmpty()) {
                return new Size(0, 0);
            }
            int width = LEAST;
            for (GameView.Cooldown c : all) {
                width = Math.max(width, canvas.textWidth(c.name(), false) + 10 + canvas.textWidth("00.0", true) + PAD * 2);
            }
            return new Size(width, all.size() * ROW + 3);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            Size size = size(canvas, view);
            canvas.panel(x, y, size.width(), size.height(), RADIUS, theme.panel());
            int row = y + 1;
            for (GameView.Cooldown c : view.body().cooldowns()) {
                canvas.textMiddle(c.name(), x + PAD, row, ROW - 3, theme.text, false);
                String left = left(c);
                canvas.textMiddle(left, x + size.width() - PAD - canvas.textWidth(left, true), row, ROW - 3, theme.accent, true);
                int full = size.width() - PAD * 2;
                canvas.panel(x + PAD, row + ROW - 3, full, 2, 1, 0x40FFFFFF);
                canvas.panel(x + PAD, row + ROW - 3, Math.max(2, (int) Math.round(full * Math.clamp(c.part(), 0, 1))), 2, 1,
                        theme.accent);
                row += ROW;
            }
        }
    }

    /** Names each piece of armour that is about to break. */
    private static final class ArmorWarning extends HudElement {
        private static final String[] PIECES = {"Helmet", "Chestplate", "Leggings", "Boots"};
        private static final int RED = 0xFFFF5A5F;

        ArmorWarning() {
            super("armorWarning", "Armour about to break", true, false, false, 0, 34);
            centered = true;
        }

        private static List<String> worn(GameView view) {
            List<String> out = new ArrayList<>();
            for (int i = 0; i < Math.min(PIECES.length, view.gear().size()); i++) {
                GameView.Gear g = view.gear().get(i);
                int percent = g.maxDurability() == 0 ? 100 : (int) Math.ceil(100.0 * g.durabilityLeft() / g.maxDurability());
                if (percent < view.body().armorWarning()) {
                    out.add(PIECES[i] + "  " + percent + "%");
                }
            }
            return out;
        }

        @Override
        public Size size(Canvas canvas, GameView view) {
            List<String> all = worn(view);
            int width = 0;
            for (String s : all) {
                width = Math.max(width, canvas.textWidth(s, true));
            }
            return all.isEmpty() ? new Size(0, 0) : new Size(width + 4 + PAD * 2, all.size() * 13 + 4);
        }

        @Override
        public void draw(Canvas canvas, GameView view, Theme theme, int x, int y) {
            List<String> all = worn(view);
            if (all.isEmpty()) {
                return;
            }
            Size size = size(canvas, view);
            canvas.panel(x, y, size.width(), size.height(), RADIUS, theme.panel());
            canvas.panel(x + 3, y + 4, 2, size.height() - 8, 1, RED);
            for (int i = 0; i < all.size(); i++) {
                canvas.textMiddle(all.get(i), x + PAD + 4, y + 2 + i * 13, 13, RED, true);
            }
        }
    }
}
