package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Preset;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.fabric.MenuPages.Page;
import com.vinixy.vista.fabric.MenuPages.Tab;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Vista's own menu: pages on the left, you on a podium of light in the middle, the shelf with everything on the right. */
public final class MenuScreen extends Screen {
    private static final int EDGE = 8;
    private static final int TAB = 15;

    private static int openPage;
    private static int openTab;

    private record Box(int x, int y, int width, int height) {
        boolean has(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    private final List<Page> pages = MenuPages.all();
    private final MenuStage stage = new MenuStage();
    private final MenuColors shown = new MenuColors(VistaClient.settings().brand);
    private final double[] railHover = new double[pages.size() + 1];
    private final double[] tabHover = new double[12];
    private double buttonHover;
    private double markerY = -1;
    private double tabX = -1;
    private double tabWidth;
    private double panelWidth = -1;
    private double scroll;
    private double scrollTarget;
    private double opened;
    /** How much of the landscape is there. In the black menu it only comes in where it is chosen. */
    private double land = -1;
    private double changed = 1;
    private String hint = "";
    private boolean turning;
    private Setting dragged;
    private Box draggedBox;
    private long lastNanos = System.nanoTime();

    public MenuScreen() {
        super(Component.literal(VistaClient.settings().brand.title));
    }

    /** Opens at the page where the menu is chosen. */
    static MenuScreen choosing() {
        openPage = 0;
        openTab = 2;
        return new MenuScreen();
    }

    private Page page() {
        return pages.get(openPage);
    }

    private Tab tab() {
        return page().tabs().get(Math.min(openTab, page().tabs().size() - 1));
    }

    private boolean tabbed() {
        return page().tabs().size() > 1;
    }

    // Where things are

    /** Narrow windows only have room for the pages' icons. */
    private int railWidth() {
        return width < 390 ? 27 : width < 560 ? 80 : 94;
    }

    private int step() {
        return Math.clamp((height - railTop() - 6) / (pages.size() + 1), 14, 23);
    }

    private int railTop() {
        return height < 210 ? 30 : 42;
    }

    private Box rail(int index) {
        return new Box(5, railTop() + index * step(), railWidth() - 7, step() - 2);
    }

    /** Cards of landscapes want more room than square tiles. */
    private int wantedPanel() {
        return openPage < 2 ? Math.clamp((int) (width * 0.45), 148, 330) : usualPanel();
    }

    private int usualPanel() {
        return Math.clamp((int) (width * 0.41), 148, 300);
    }

    private Box panel() {
        int w = (int) Math.round(panelWidth < 0 ? wantedPanel() : panelWidth);
        return new Box(width - w - EDGE, EDGE, w, height - EDGE * 2);
    }

    /** The free space between the pages and the shelf. */
    private Box window() {
        int left = railWidth() + 4;
        return new Box(left, EDGE, width - wantedPanel() - EDGE - left - 4, height - EDGE * 2);
    }

    private List<Box> tabs() {
        Box p = panel();
        int room = p.width - 10;
        GuiCanvas measure = new GuiCanvas(null);
        int[] words = page().tabs().stream().mapToInt(t -> measure.textWidth(t.name(), true)).toArray();
        // One row if the names fit at all, otherwise as few rows as possible.
        int total = Arrays.stream(words).sum();
        int pad = Math.clamp((room - total) / words.length - 1, 5, 11);
        int count = lines(words, pad, room).size();
        int narrow = room;
        while (count > 1 && lines(words, pad, narrow - 1).size() == count) {
            narrow--;
        }
        List<Box> all = new ArrayList<>();
        int y = p.y + 6;
        for (int[] line : lines(words, pad, narrow)) {
            int used = 0;
            for (int i = line[0]; i < line[1]; i++) {
                used += words[i] + pad + 1;
            }
            // Several rows are stretched, so they end together.
            int spare = count == 1 ? 0 : room - used;
            int x = p.x + 5;
            for (int i = line[0]; i < line[1]; i++) {
                int more = spare * (i + 1 - line[0]) / (line[1] - line[0]) - spare * (i - line[0]) / (line[1] - line[0]);
                all.add(new Box(x, y, words[i] + pad + more, TAB));
                x += words[i] + pad + more + 1;
            }
            y += TAB + 2;
        }
        return all;
    }

    /** The first tab of every row and the one after its last. */
    private static List<int[]> lines(int[] words, int pad, int room) {
        List<int[]> all = new ArrayList<>();
        int first = 0;
        int used = 0;
        for (int i = 0; i < words.length; i++) {
            if (i > first && used + words[i] + pad > room) {
                all.add(new int[] {first, i});
                first = i;
                used = 0;
            }
            used += words[i] + pad + 1;
        }
        all.add(new int[] {first, words.length});
        return all;
    }

    private Box body() {
        Box p = panel();
        int top = tabbed() ? tabs().getLast().y + TAB + 4 : p.y + 24;
        int foot = tab().foot().isEmpty() ? 4 : footHeight() + 3;
        return new Box(p.x, top, p.width, p.y + p.height - foot - top);
    }

    private int footHeight() {
        return tab().foot().stream().mapToInt(s -> s.height(panel().width)).sum() + 2;
    }

    private int content() {
        return tab().body().stream().mapToInt(s -> s.height(panel().width)).sum();
    }

    private interface Visit {
        /** Return true to stop. */
        boolean at(Setting setting, Box box, boolean inBody);
    }

    /** Goes through every row with its place on the screen. */
    private void rows(Visit visit) {
        Box b = body();
        int y = b.y - (int) Math.round(scroll);
        for (Setting s : tab().body()) {
            int h = s.height(b.width);
            if (visit.at(s, new Box(b.x, y, b.width, h), true)) {
                return;
            }
            y += h;
        }
        Box p = panel();
        y = p.y + p.height - footHeight();
        for (Setting s : tab().foot()) {
            int h = s.height(p.width);
            if (visit.at(s, new Box(p.x, y, p.width, h), false)) {
                return;
            }
            y += h;
        }
    }

    // Drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // The stage covers the whole window by itself.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        long now = System.nanoTime();
        double seconds = Math.min(0.1, (now - lastNanos) / 1e9);
        lastNanos = now;
        opened = Math.min(1, opened + seconds * 2.4);
        double in = 1 - Math.pow(1 - opened, 3);
        changed = Setting.ease(changed, 1, seconds * 0.7);
        panelWidth = panelWidth < 0 ? wantedPanel() : Setting.ease(panelWidth, wantedPanel(), seconds);
        Visuals v = VistaClient.settings().visuals;
        shown.follow(VistaClient.settings().brand, seconds);

        GuiCanvas canvas = new GuiCanvas(graphics);
        canvas.fill(0, 0, width, height, Colors.fade(shown.ground(), in));
        if (!shown.isBlack()) {
            canvas.glow(width / 5, height / 3, width * 0.6, height * 0.95, Colors.fade(shown.glow(), in));
        }
        window(canvas, v, mouseX, mouseY, seconds, in);
        canvas.graphics.nextStratum();
        rail(canvas, mouseX, mouseY, seconds, in);
        shelf(canvas, mouseX, mouseY, seconds, in);
    }

    private void window(GuiCanvas canvas, Visuals v, int mouseX, int mouseY, double seconds, double in) {
        Box w = window();
        Tab t = tab();
        double all = !shown.isBlack() || openPage == 1 || openPage == 0 && openTab < 2 ? 1 : 0;
        land = land < 0 ? all : Setting.ease(land, all, seconds * 0.6);
        if (land < 0.99) {
            canvas.glow(w.x + w.width / 2, w.y + w.height * 2 / 5, w.width * 0.75, w.height * 0.62,
                    Colors.fade(shown.glow(), in * (1 - land)));
        }
        if (land > 0.01) {
            stage.landscape(canvas, v.look(), t.preview() == null, width - wantedPanel() + 24, height, seconds, in * land);
        }
        boolean preview = t.preview() != null;
        int foot = button() == null ? 0 : 12;
        stage.draw(canvas, shown, v, t.show(), w.x, w.y + 18, w.width, w.height - 18 - foot, seconds, in);
        int centre = w.x + w.width / 2;
        String small = preview || !tabbed() ? page().name() : t.name();
        String big = title(v);
        double rise = (1 - changed) * 6;
        double size = Math.min(1.7, (w.width - 8.0) / canvas.textWidth(big, true));
        // Keeps the name readable in front of a bright sky or a moon.
        canvas.glow(centre, w.y + 14, canvas.textWidth(big, true) * size * 0.8, 24,
                Colors.fade(shown.ground(), 0.92 * in * changed));
        canvas.scaled(small, centre - canvas.textWidth(small, false) / 2.0, w.y + 11 + rise, 1,
                Colors.fade(Colors.mix(shown.second(), shown.text(), 0.35), in * changed), false);
        canvas.scaled(big, centre - canvas.textWidth(big, true) * size / 2, w.y + 14 + 7 * size + rise, size,
                Colors.fade(shown.text(), in * changed), true);
        int wide = Math.min(w.width - 6, (int) (w.height * 0.85));
        if (!preview) {
            // As wide as on the pages that have one, which leave more room than the first two.
            int there = w.width + wantedPanel() - usualPanel();
            MenuPreview.ahead(canvas, seconds, Math.min(there - 6, (int) (w.height * 0.85)));
        } else {
            t.preview().show(canvas, shown, hint, seconds, centre, w.y + 34 + (w.height - 34) * 2 / 5, wide,
                    Math.max(0.05, in * changed));
        }
        String press = button();
        if (press != null) {
            Box b = buttonBox();
            boolean over = b.has(mouseX, mouseY) && !turning;
            buttonHover = Setting.ease(buttonHover, over ? 1 : 0, seconds);
            if (over) {
                canvas.graphics.requestCursor(CursorTypes.POINTING_HAND);
            }
            canvas.panel(b.x - 1, b.y - 1, b.width + 2, b.height + 2, 8,
                    Colors.fade(shown.accent(), in * (0.45 + 0.55 * buttonHover)));
            canvas.panel(b.x, b.y, b.width, b.height, 7,
                    Colors.fade(Colors.mix(shown.surface(), shown.accent(), buttonHover), in));
            canvas.textCentered(press, b.x, b.y, b.width, b.height,
                    Colors.fade(Colors.mix(shown.text(), shown.ink(), buttonHover), in), false);
        }
    }

    /** The name of what is on show. */
    private String title(Visuals v) {
        Tab t = tab();
        if (t.name().equals("Menu")) {
            return "Your way in";
        }
        if (t.name().equals("Updates")) {
            return "Version " + Updates.installed();
        }
        if (t.name().equals("Presets")) {
            Preset preset = VistaClient.settings().preset();
            return preset == null ? "My own setup" : preset.title;
        }
        if (t.name().equals("Plus")) {
            return "Halation Plus";
        }
        if (t.name().equals("Friends")) {
            return VistaClient.settings().share.title();
        }
        Visuals worn = TryOn.over(v);
        Object item = switch (page().name()) {
            case "Themes" -> v.theme;
            case "Sky" -> v.sky;
            case "Wear" -> switch (t.name()) {
                case "Head" -> worn.head;
                case "Wings" -> worn.back;
                case "Cape" -> worn.cape;
                case "Tail" -> worn.tail;
                case "Suit" -> worn.suit;
                case "Companion" -> worn.companion;
                case "Neck" -> worn.neck;
                case "Feet" -> worn.feet;
                default -> v.aura;
            };
            case "Effects" -> switch (t.show()) {
                case HIT -> v.hit;
                case KILL -> v.kill;
                case JUMP -> v.jump;
                case TRAIL -> v.trail;
                default -> v.ambience;
            };
            default -> null;
        };
        if (item instanceof Enum<?> e) {
            return e.name().equals("CUSTOM") ? "My colours" : Setting.label(e);
        }
        return switch (page().name()) {
            case "PvP" -> "Fight clearly";
            case "Tools" -> t.name();
            case "Weapons" -> MenuWeapons.title();
            case "HUD" -> "On your screen";
            case "Crosshair" -> "Take aim";
            case "View" -> "See it your way";
            default -> "Run smoothly";
        };
    }

    /** The button on the stage, or null when there is nothing to press. */
    private String button() {
        Visuals v = VistaClient.settings().visuals;
        boolean dressed = v.head != Visuals.HeadCosmetic.NONE || v.back != Visuals.BackCosmetic.NONE
                || v.cape != Visuals.Cape.NONE || v.tail != Visuals.Tail.NONE || v.suit != Visuals.Suit.NONE
                || v.companion != Visuals.Companion.NONE || v.neck != Visuals.Neck.NONE || v.feet != Visuals.Feet.NONE || v.aura != Visuals.Aura.NONE;
        return switch (page().name()) {
            case "Wear" -> TryOn.any() && !tab().name().equals("Plus") ? "How to wear this"
                    : dressed || TryOn.any() ? "Take everything off" : null;
            case "HUD" -> "Move things around";
            default -> null;
        };
    }

    private Box buttonBox() {
        String text = button();
        Box w = window();
        int wide = new GuiCanvas(null).textWidth(text == null ? "" : text, false) + 20;
        return new Box(w.x + (w.width - wide) / 2, w.y + w.height - 17, wide, 16);
    }

    private void pressButton() {
        if (page().name().equals("HUD")) {
            minecraft.gui.setScreen(new HudEditorScreen(this));
            return;
        }
        if (TryOn.any() && !tab().name().equals("Plus")) {
            open(openPage, page().tabs().size() - 1);
            return;
        }
        MenuPages.undress();
    }

    private void rail(GuiCanvas canvas, int mouseX, int mouseY, double seconds, double in) {
        int slide = (int) Math.round((1 - in) * -30);
        boolean names = railWidth() > 40;
        Brand brand = VistaClient.settings().brand;
        int logo = slide + (names ? 21 : railWidth() / 2);
        // The new mascot pops up while the colours flow over.
        double pop = shown.done();
        canvas.glow(logo, railTop() / 2 + 2, 34, 30, Colors.fade(shown.accent(), 0.5 * in));
        canvas.mascot(brand, logo, railTop() / 2 + 2 + (int) Math.round((1 - pop) * 4), 24,
                Colors.fade(Colors.WHITE, in * pop));
        if (names) {
            double size = Math.min(1.3, (railWidth() - 40.0) / canvas.textWidth(brand.title, true));
            canvas.scaled(brand.title, slide + 35, railTop() / 2 + 2 + 3 * size, size,
                    Colors.fade(shown.text(), in * pop), true);
        }
        Box open = rail(openPage);
        markerY = markerY < 0 ? open.y : Setting.ease(markerY, open.y, seconds * 1.3);
        int at = (int) Math.round(markerY);
        canvas.panel(slide + open.x, at, open.width, open.height, 6, Colors.fade(shown.accent(), 0.2 * in));
        canvas.panel(slide + open.x, at + 3, 2, open.height - 6, 1, Colors.fade(shown.accent(), in));
        for (int i = 0; i <= pages.size(); i++) {
            Box b = rail(i);
            boolean over = b.has(mouseX, mouseY);
            railHover[i] = Setting.ease(railHover[i], over ? 1 : 0, seconds);
            boolean chosen = i == openPage;
            boolean move = i == pages.size();
            int x = slide + b.x + (int) Math.round(chosen ? 1 : railHover[i] * 2);
            if (move) {
                canvas.panel(slide + b.x, b.y, b.width, b.height, 6,
                        Colors.fade(Colors.WHITE, in * (0.05 + 0.09 * railHover[i])));
            }
            int icon = Math.min(12, b.height - 3);
            int color = chosen ? shown.accent() : Colors.mix(shown.muted(), shown.text(), railHover[i]);
            canvas.icon(move ? MenuIcon.MOVE : pages.get(i).icon(), names ? x + 7 : b.x + slide + (b.width - icon) / 2,
                    b.y + (b.height - icon) / 2, icon, Colors.fade(color, in));
            if (names) {
                canvas.textMiddle(move ? "Move HUD" : pages.get(i).name(), x + 24, b.y, b.height,
                        Colors.fade(chosen ? shown.text() : color, in), chosen);
            } else if (over) {
                String name = move ? "Move HUD" : pages.get(i).name();
                canvas.panel(b.x + b.width + 4, b.y, canvas.textWidth(name, false) + 12, b.height, 5, shown.surface());
                canvas.textMiddle(name, b.x + b.width + 10, b.y, b.height, shown.text(), false);
            }
            if (over) {
                canvas.graphics.requestCursor(CursorTypes.POINTING_HAND);
            }
        }
    }

    private void shelf(GuiCanvas canvas, int mouseX, int mouseY, double seconds, double in) {
        Box real = panel();
        int slide = (int) Math.round((1 - in) * 40);
        Box p = new Box(real.x + slide, real.y, real.width, real.height);
        canvas.panel(p.x - 1, p.y - 1, p.width + 2, p.height + 2, 11,
                Colors.fade(Colors.mix(shown.accent(), Colors.WHITE, 0.4), 0.2 * in));
        canvas.panel(p.x, p.y, p.width, p.height, 10, Colors.fade(shown.surface(), 0.93 * in));
        canvas.graphics.pose().pushMatrix();
        canvas.graphics.pose().translate(slide, 0);
        if (tabbed()) {
            tabs(canvas, mouseX, mouseY, seconds, in);
        } else {
            canvas.scaled(page().name(), p.x - slide + Setting.PAD, p.y + 17, 1.25, Colors.fade(shown.text(), in), true);
        }
        Box b = body();
        int content = content();
        int most = Math.max(0, content - b.height);
        scrollTarget = Math.clamp(scrollTarget, 0, most);
        scroll = Setting.ease(Math.min(scroll, most), scrollTarget, seconds * 1.2);
        boolean inside = b.has(mouseX, mouseY) && !turning;
        String[] under = {""};
        // Rows slide up a little when another page opens.
        int late = (int) Math.round((1 - changed) * 12);
        canvas.clip(b.x, b.y, b.width, b.height);
        boolean[] clipped = {true};
        rows((s, box, inBody) -> {
            if (!inBody && clipped[0]) {
                clipped[0] = false;
                ends(canvas, b, content);
                canvas.fill(p.x - slide + 8, box.y - 2, p.width - 16, 1, 0x16FFFFFF);
            }
            boolean free = inBody ? inside : !turning;
            boolean over = dragged == s || dragged == null && free && box.has(mouseX, mouseY);
            s.hover = Setting.ease(s.hover, over ? 1 : 0, seconds);
            int y = box.y + (inBody ? late : 0);
            double mx = over ? mouseX - box.x : -99;
            double my = over ? mouseY - box.y : -99;
            if (over) {
                under[0] = s.topic();
                if (s.reacts(mx, my, box.width)) {
                    canvas.graphics.requestCursor(CursorTypes.POINTING_HAND);
                }
            }
            if (!inBody || y + box.height > b.y && y < b.y + b.height) {
                s.draw(canvas, shown, box.x, y, box.width, mx, my, seconds);
            }
            return false;
        });
        if (clipped[0]) {
            ends(canvas, b, content);
        }
        if (!under[0].isEmpty()) {
            hint = under[0];
        }
        if (changed < 0.98) {
            canvas.fill(b.x + 2, b.y, b.width - 4, b.height, Colors.fade(shown.surface(), 1 - changed));
        }
        canvas.graphics.pose().popMatrix();
    }

    /** Lets rows fade out where the list goes on, and shows how far down it is. */
    private void ends(GuiCanvas canvas, Box b, int content) {
        canvas.unclip();
        if (content <= b.height) {
            return;
        }
        int solid = shown.surface();
        int clear = solid & 0xFFFFFF;
        canvas.fall(b.x + 2, b.y, b.width - 8, 9, Colors.fade(solid, Math.min(1, scroll / 12)), clear);
        canvas.fall(b.x + 2, b.y + b.height - 12, b.width - 8, 12, clear,
                Colors.fade(solid, Math.min(1, (content - b.height - scroll) / 12)));
        int bar = Math.max(16, b.height * b.height / content);
        int at = (int) Math.round(scroll / (content - b.height) * (b.height - bar));
        canvas.panel(b.x + b.width - 5, b.y + at, 2, bar, 1, Colors.fade(shown.accent(), 0.6));
    }

    private void tabs(GuiCanvas canvas, int mouseX, int mouseY, double seconds, double in) {
        List<Box> boxes = tabs();
        int open = Math.min(openTab, boxes.size() - 1);
        for (int i = 0; i < boxes.size(); i++) {
            Box b = boxes.get(i);
            boolean over = b.has(mouseX, mouseY);
            tabHover[i] = Setting.ease(tabHover[i], over ? 1 : 0, seconds);
            boolean chosen = i == open;
            if (chosen) {
                boolean jump = tabX < 0;
                tabX = jump ? b.x : Setting.ease(tabX, b.x, seconds * 1.4);
                tabWidth = jump ? b.width : Setting.ease(tabWidth, b.width, seconds * 1.4);
                canvas.panel((int) Math.round(tabX), b.y, (int) Math.round(tabWidth), b.height, 6,
                        Colors.fade(shown.accent(), in));
            } else {
                canvas.panel(b.x, b.y, b.width, b.height, 6, Colors.fade(Colors.WHITE, 0.1 * tabHover[i] * in));
            }
            int color = chosen ? shown.ink() : Colors.mix(shown.muted(), shown.text(), tabHover[i]);
            canvas.textCentered(page().tabs().get(i).name(), b.x, b.y, b.width, b.height, Colors.fade(color, in), chosen);
            if (over) {
                canvas.graphics.requestCursor(CursorTypes.POINTING_HAND);
            }
        }
    }

    // Mouse

    private void open(int page, int tab) {
        if (page != openPage || tab != openTab) {
            changed = 0;
            scroll = 0;
            scrollTarget = 0;
            hint = "";
            if (page != openPage) {
                tabX = -1;
            }
        }
        openPage = page;
        openTab = tab;
        // Long shelves open where the chosen item is.
        Box b = body();
        int end = tab().body().getFirst().chosenEnd(b.width);
        if (changed == 0 && end > b.height) {
            scroll = Math.clamp(end + 12 - b.height, 0, Math.max(0, content() - b.height));
            scrollTarget = scroll;
        }
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.25F, 0.12F));
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        OwnCapes.drop(files);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return MenuKey.takes(event) || super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (MenuKey.takes(event)) {
            return true;
        }
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(event, doubleClick);
        }
        for (int i = 0; i <= pages.size(); i++) {
            if (rail(i).has(event.x(), event.y())) {
                click();
                if (i == pages.size()) {
                    minecraft.gui.setScreen(new HudEditorScreen(this));
                } else {
                    open(i, 0);
                }
                return true;
            }
        }
        if (tabbed()) {
            List<Box> boxes = tabs();
            for (int i = 0; i < boxes.size(); i++) {
                if (boxes.get(i).has(event.x(), event.y())) {
                    click();
                    open(openPage, i);
                    return true;
                }
            }
        }
        if (button() != null && buttonBox().has(event.x(), event.y())) {
            click();
            pressButton();
            return true;
        }
        if (!panel().has(event.x(), event.y())) {
            turning = true;
            return true;
        }
        rows((s, box, inBody) -> {
            if (!box.has(event.x(), event.y()) || inBody && !body().has(event.x(), event.y())) {
                return false;
            }
            if (s.reacts(event.x() - box.x, event.y() - box.y, box.width)) {
                click();
            }
            dragged = s;
            draggedBox = box;
            s.press(event.x() - box.x, event.y() - box.y, box.width);
            return true;
        });
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (turning) {
            stage.turnBy(dx);
            return true;
        }
        if (dragged != null) {
            dragged.drag(event.x() - draggedBox.x, draggedBox.width);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        turning = false;
        stage.letGo();
        dragged = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scrollTarget -= vertical * 30;
        return true;
    }

    @Override
    public void removed() {
        MenuKey.stop();
        TryOn.clear();
        VistaClient.save();
        MenuArt.forget();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
