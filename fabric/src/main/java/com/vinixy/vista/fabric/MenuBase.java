package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.vinixy.vista.core.Colors;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2fStack;

/**
 * What the menus have in common that lie over the world. They are drawn at a size of their own, so that everything fits
 * at any GUI scale. While drawing, whatever can be used says where it is; the mouse then works with those places.
 */
abstract class MenuBase extends Screen {
    /** The least room the menus are made for, as long as the letters stay readable. */
    private static final int WIDE = 600;
    private static final int HIGH = 340;
    static final int FIELD = 19;

    /** Something at a place that can be used with the mouse. */
    interface Press {
        void at(double x, double y);
    }

    /** What key means is up to the menu; it stays the same from frame to frame. */
    record Place(Object key, int x, int y, int width, int height, int left, int top, int right, int bottom, Press press,
                 Press drag, Press other) {
        boolean has(double px, double py) {
            return px >= left && px < right && py >= top && py < bottom;
        }
    }

    /** A list that may be longer than its room. */
    static final class Scroll {
        void top() {
            at = 0;
            target = 0;
        }

        double at;
        double target;
        private int most;
        private int left;
        private int top;
        private int right;
        private int bottom;

        private boolean has(double x, double y) {
            return x >= left && x < right && y >= top && y < bottom;
        }
    }

    final MenuColors theme = new MenuColors(VistaClient.settings().brand);
    /** Shows the player while something to wear is chosen. */
    final MenuStage stage = new MenuStage();
    String search = "";
    /** From 0 to 1 while the menu opens. */
    double opened;
    double seconds;
    int wide;
    int high;
    double mouseX;
    double mouseY;
    GuiCanvas canvas;

    /** Each value and the frame in which it moved last. */
    private final Map<Object, double[]> eased = new HashMap<>();
    private double frame;
    private final List<int[]> clips = new ArrayList<>();
    private List<Place> places = List.of();
    private List<Place> coming = new ArrayList<>();
    private List<Scroll> scrolls = List.of();
    private List<Scroll> scrolling = new ArrayList<>();
    private Object hot;
    private Place held;
    private double factor = 1;
    private long lastNanos = System.nanoTime();
    private double blink;
    private final Map<MenuFeatures.Feature, String> found = new IdentityHashMap<>();
    /** The search in the last picture. */
    private String before = "";

    MenuBase() {
        super(Component.literal(VistaClient.settings().brand.title));
        measure();
    }

    /** Draws the menu into the space "wide" by "high". */
    abstract void draw();

    /** Whether the HUD stays in view behind the menu. */
    boolean live() {
        return true;
    }

    /** Opens the place of one feature. */
    abstract void reveal(String group, String feature);

    /** Escape closes what is open inside first. Returns false when there was nothing. */
    boolean back() {
        return false;
    }

    // Size

    private void measure() {
        Window window = Minecraft.getInstance().getWindow();
        int gui = window.getGuiScale();
        int fits = Math.min(window.getWidth() / WIDE, window.getHeight() / HIGH);
        int pixels = Math.clamp(fits, Math.min(2, gui), gui);
        factor = (double) pixels / gui;
        wide = window.getWidth() / pixels;
        high = window.getHeight() / pixels;
    }

    // Drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        // The world stays in view. Each menu decides how much it is dimmed.
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        super.extractRenderState(graphics, x, y, delta);
        measure();
        long now = System.nanoTime();
        seconds = Math.min(0.1, (now - lastNanos) / 1e9);
        lastNanos = now;
        blink += seconds;
        frame++;
        opened = Math.min(1, opened + seconds * 3.4);
        theme.white = true;
        theme.follow(VistaClient.settings().brand, seconds);
        // Not the numbers handed over, because those are cut to the game's own units.
        Window window = minecraft.getWindow();
        mouseX = minecraft.mouseHandler.getScaledXPos(window) / factor;
        mouseY = minecraft.mouseHandler.getScaledYPos(window) / factor;
        canvas = new GuiCanvas(graphics, List.of(), (int) Math.round(window.getGuiScale() * factor));
        hot = held != null ? held.key : under();
        if (!search.equals(before)) {
            before = search;
            found.clear();
            searched();
        }
        coming = new ArrayList<>();
        scrolling = new ArrayList<>();
        clips.clear();
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.scale((float) factor, (float) factor);
        draw();
        pose.popMatrix();
        places = coming;
        scrolls = scrolling;
        if (hot != null && hot != Boolean.FALSE) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }
    }

    private Object under() {
        for (Place p : places.reversed()) {
            if (p.has(mouseX, mouseY)) {
                return p.press == null ? null : p.key;
            }
        }
        return null;
    }

    static double smooth(double t) {
        return 1 - Math.pow(1 - Math.clamp(t, 0, 1), 3);
    }

    // Places

    void clip(int x, int y, int width, int height) {
        int[] now = {x, y, x + width, y + height};
        if (!clips.isEmpty()) {
            int[] around = clips.getLast();
            now = new int[] {Math.max(x, around[0]), Math.max(y, around[1]), Math.min(now[2], around[2]), Math.min(now[3], around[3])};
        }
        clips.add(now);
        canvas.clip(x, y, width, height);
    }

    void unclip() {
        clips.removeLast();
        canvas.unclip();
    }

    /** Nothing below this rectangle can be reached with the mouse. */
    void cover(int x, int y, int width, int height) {
        place("cover", x, y, width, height, null, null, null);
    }

    void place(Object key, int x, int y, int width, int height, Runnable press) {
        place(key, x, y, width, height, (px, py) -> press.run(), null, null);
    }

    void place(Object key, int x, int y, int width, int height, Press press, Press drag, Press other) {
        int[] c = clips.isEmpty() ? new int[] {0, 0, wide, high} : clips.getLast();
        coming.add(new Place(key, x, y, width, height, Math.max(x, c[0]), Math.max(y, c[1]), Math.min(x + width, c[2]),
                Math.min(y + height, c[3]), press, drag, other));
    }

    /** Whether the mouse is over a place, and nothing lies on top of it. */
    boolean hot(Object key) {
        return key.equals(hot);
    }

    /** 1 while the mouse is over a place and 0 otherwise, gliding in between. */
    double hover(Object key) {
        return glide(key, hot(key) ? 1 : 0, 1);
    }

    /** Follows a value under some name. The first time it is there at once. */
    double glide(Object key, double to, double speed) {
        double[] now = eased.computeIfAbsent(key, k -> new double[] {to, frame});
        if (now[1] != frame) {
            now[0] = Setting.ease(now[0], to, seconds * speed);
            now[0] = Math.abs(now[0] - to) < 0.002 ? to : now[0];
            now[1] = frame;
        }
        return now[0];
    }

    /** Where a gliding value is from now on. */
    void set(Object key, double value) {
        eased.put(key, new double[] {value, frame});
    }

    // Settings

    /** Draws a setting and makes it work. */
    private void setting(Setting s, int x, int y, int width) {
        int height = s.height(width);
        place(s, x, y, width, height, (px, py) -> s.press(px - x, py - y, width), (px, py) -> s.drag(px - x, width), null);
        boolean over = hot(s);
        s.hover = Setting.ease(s.hover, over ? 1 : 0, seconds);
        double mx = over ? mouseX - x : -99;
        double my = over ? mouseY - y : -99;
        if (over && held == null && !s.reacts(mx, my, width)) {
            hot = Boolean.FALSE;
        }
        s.draw(canvas, theme, x, y, width, mx, my, seconds);
    }

    static int height(List<Setting> rows, int width) {
        return rows.stream().mapToInt(s -> s.height(width)).sum();
    }

    /** A list of settings that scrolls when it is longer than its room. */
    void settings(Scroll scroll, List<Setting> rows, int x, int y, int width, int height, int behind) {
        int full = height(rows, width);
        begin(scroll, x, y, width, height, full);
        int at = y - (int) Math.round(scroll.at);
        for (Setting s : rows) {
            int h = s.height(width);
            if (at + h > y && at < y + height) {
                setting(s, x, at, width);
            }
            at += h;
        }
        end(scroll, x, y, width, height, full, behind);
    }

    /** Between begin and end, whatever is drawn is cut off at the edges and moves with the mouse wheel. */
    void begin(Scroll scroll, int x, int y, int width, int height, int full) {
        scroll.most = Math.max(0, full - height);
        scroll.target = Math.clamp(scroll.target, 0, scroll.most);
        scroll.at = Setting.ease(Math.min(scroll.at, scroll.most), scroll.target, seconds * 1.2);
        int[] c = clips.isEmpty() ? new int[] {0, 0, wide, high} : clips.getLast();
        scroll.left = Math.max(x, c[0]);
        scroll.top = Math.max(y, c[1]);
        scroll.right = Math.min(x + width, c[2]);
        scroll.bottom = Math.min(y + height, c[3]);
        scrolling.add(scroll);
        clip(x, y, width, height);
    }

    void end(Scroll scroll, int x, int y, int width, int height, int full, int behind) {
        unclip();
        if (full <= height || height < 12) {
            return;
        }
        int clear = behind & 0xFFFFFF;
        canvas.fall(x, y, width - 4, 7, Colors.fade(behind, Math.min(1, scroll.at / 10)), clear);
        canvas.fall(x, y + height - 9, width - 4, 9, clear, Colors.fade(behind, Math.min(1, (scroll.most - scroll.at) / 10)));
        int bar = Math.max(12, height * height / full);
        int at = (int) Math.round(scroll.at / scroll.most * (height - bar));
        canvas.panel(x + width - 4, y + at, 2, bar, 1, Colors.fade(theme.accent(), 0.7));
    }

    // Pieces every menu uses

    /** A switch as wide as the ones in the lists. */
    void toggle(Object key, int x, int y, MenuFeatures.Feature f) {
        double on = glide(List.of(key, "on"), f.on().getAsBoolean() ? 1 : 0, 1);
        place(key, x - 4, y - 5, 30, 21, f::flip);
        double over = hover(key);
        canvas.panel(x, y, 22, 11, 5, Colors.mix(Colors.mix(0x30FFFFFF, 0x4CFFFFFF, over), theme.accent(), on));
        canvas.panel(x + 2 + (int) Math.round(on * 11), y + 2, 7, 7, 3, Colors.mix(0xFFD8DCD6, theme.knob(), on));
    }

    /** Whatever is typed goes here, so it never has to be clicked first. */
    void field(int x, int y, int width, String empty, int behind) {
        double full = glide("field", search.isEmpty() ? 0 : 1, 1);
        canvas.panel(x - 1, y - 1, width + 2, FIELD + 2, 10,
                Colors.mix(Colors.fade(theme.accent(), 0.4), theme.accent(), full));
        canvas.panel(x, y, width, FIELD, 9, behind);
        canvas.icon(MenuIcon.SEARCH, x + 7, y + 5, 9, Colors.mix(theme.muted(), theme.accent(), full));
        if (search.isEmpty()) {
            canvas.line(empty, x + 22, y, FIELD, width - 30, theme.muted(), false);
        } else {
            canvas.line(search, x + 22, y, FIELD, width - 44, theme.text(), false);
            int at = x + 23 + Math.min(width - 44, canvas.textWidth(search, false));
            canvas.fill(at, y + 5, 1, 9, Colors.fade(theme.text(), blink % 1 < 0.55 ? 1 : 0));
            place("clear", x + width - 18, y + 2, 16, FIELD - 4, () -> search = "");
            canvas.icon(MenuIcon.CLOSE, x + width - 14, y + 6, 7, Colors.mix(theme.muted(), theme.text(), hover("clear")));
        }
    }

    /** The client's mascot and name. */
    void logo(int x, int y) {
        var brand = VistaClient.settings().brand;
        canvas.glow(x + 9, y + 9, 24, 20, Colors.fade(theme.accent(), 0.4));
        canvas.mascot(brand, x + 9, y + 9, 20, Colors.fade(Colors.WHITE, theme.done()));
        canvas.scaled(brand.title, x + 25, y + 13, 1.2, theme.text(), true);
    }

    /** A little arrow that points down, or up when something is open. */
    void arrow(int x, int y, int size, double open, int argb) {
        Matrix3x2fStack pose = canvas.graphics.pose();
        pose.pushMatrix();
        pose.translate(x + size / 2F, y + size / 2F).rotate((float) (Math.PI * open)).translate(-size / 2F, -size / 2F);
        canvas.icon(MenuIcon.DOWN, 0, 0, size, argb);
        pose.popMatrix();
    }

    /** A dark glass panel with a rim of the accent. */
    void glass(int x, int y, int width, int height, int radius, double rim) {
        canvas.panel(x - 1, y - 1, width + 2, height + 2, radius + 1, Colors.fade(theme.accent(), rim));
        canvas.panel(x, y, width, height, radius, solid());
    }

    int solid() {
        return Colors.mix(theme.surface(), theme.ground(), 0.45);
    }

    boolean matches(MenuFeatures.Feature f) {
        return found(f) != null;
    }

    /**
     * What the search found in a feature, see Feature.find. It stays the same until something else is typed, so that
     * nothing vanishes from the list because it was used.
     */
    private String found(MenuFeatures.Feature f) {
        if (search.isBlank()) {
            return "";
        }
        if (!found.containsKey(f)) {
            found.put(f, f.find(search.strip().toLowerCase(Locale.ROOT)));
        }
        return found.get(f);
    }

    /** The value next to a feature. While searching it is the item that was found. */
    String value(MenuFeatures.Feature f) {
        String item = found(f);
        return item == null || item.isEmpty() ? f.value() == null ? "" : f.value().get() : item;
    }

    /** Something else was typed. */
    void searched() {
    }

    void nothing(int x, int y, int width, int height) {
        canvas.textCentered("Nothing is called that", x, y, width, height, theme.muted(), false);
    }

    // Mouse and keys

    void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.25F, 0.12F));
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        OwnCapes.drop(files);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (MenuKey.takes(event)) {
            return true;
        }
        double x = event.x() / factor;
        double y = event.y() / factor;
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        for (Place p : places.reversed()) {
            if (!p.has(x, y)) {
                continue;
            }
            Press press = left ? p.press : event.button() == InputConstants.MOUSE_BUTTON_RIGHT ? p.other : null;
            if (press != null) {
                if (!(p.key instanceof Setting s) || s.reacts(x - p.x, y - p.y, p.width)) {
                    click();
                }
                held = left && p.drag != null ? p : null;
                press.at(x, y);
            }
            return true;
        }
        if (left && search.isEmpty()) {
            outside();
        }
        return true;
    }

    /** A click where nothing of the menu is. */
    void outside() {
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (held != null) {
            held.drag.at(event.x() / factor, event.y() / factor);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        held = null;
        stage.letGo();
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        for (Scroll s : scrolls.reversed()) {
            // A list at its end hands the wheel on to the one around it.
            if (s.has(x / factor, y / factor) && (vertical > 0 ? s.target > 0 : s.target < s.most)) {
                s.target = Math.clamp(s.target - vertical * 30, 0, s.most);
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (MenuKey.typing()) {
            return true;
        }
        String letter = Character.toString(event.codepoint());
        if (!event.isAllowedChatCharacter() || search.length() > 30 || search.isEmpty() && letter.isBlank()) {
            return false;
        }
        search += letter;
        blink = 0;
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        MenuKey.letGo();
        return super.keyReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (MenuKey.takes(event)) {
            return true;
        }
        if (event.key() == InputConstants.KEY_ESCAPE && !search.isEmpty()) {
            search = "";
            return true;
        }
        if (event.key() == InputConstants.KEY_ESCAPE && back()) {
            return true;
        }
        if (event.key() == InputConstants.KEY_BACKSPACE && !search.isEmpty()) {
            search = event.hasControlDown() ? "" : search.substring(0, search.offsetByCodePoints(search.length(), -1));
            blink = 0;
            return true;
        }
        return super.keyPressed(event);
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
