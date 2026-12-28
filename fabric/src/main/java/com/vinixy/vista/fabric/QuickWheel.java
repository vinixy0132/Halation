package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.HudElement;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.Preset;
import com.vinixy.vista.core.PvpStyle;
import com.vinixy.vista.core.Quick;
import com.vinixy.vista.core.SkyPreset;
import com.vinixy.vista.core.Tools;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldTheme;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

/**
 * Favourites in a circle: hold the key, move the mouse to one and let go. A short tap leaves the wheel open for a click
 * instead. Turning the mouse wheel goes through everything a favourite can be.
 */
final class QuickWheel extends MenuBase {
    private static final long TAP = 220;
    /** The hole in the middle as a part of the whole wheel. */
    private static final double HOLE = 0.37;
    private static KeyMapping key;

    /** What a wedge does. step goes on or back by one, or switches something on and off. */
    /** Without the player's own picture as long as there is none. */
    private static Visuals.Cape[] capes(VistaSettings s) {
        return Arrays.stream(Visuals.Cape.values()).filter(c -> c != Visuals.Cape.MY_PICTURE || !s.ownCape.file.isEmpty())
                .filter(Plus::may).toArray(Visuals.Cape[]::new);
    }

    private record Act(MenuIcon icon, Supplier<String> value, Consumer<Integer> step, boolean many) {
        static Act flag(MenuIcon icon, BooleanSupplier get, Consumer<Boolean> set) {
            return new Act(icon, () -> get.getAsBoolean() ? "On" : "Off", way -> set.accept(!get.getAsBoolean()), false);
        }

        static <E extends Enum<E>> Act choice(MenuIcon icon, E[] all, Supplier<E> get, Consumer<E> set, Supplier<String> value) {
            return new Act(icon, value, way -> {
                E now = get.get();
                // Without a choice so far the first one is next.
                int at = now == null ? way > 0 ? -1 : 0 : Arrays.asList(all).indexOf(now);
                set.accept(all[Math.floorMod(at + way, all.length)]);
            }, true);
        }
    }

    private record Wedge(Quick quick, Act act) {
    }

    private final List<Wedge> wedges = VistaClient.settings().quick().stream().map(q -> new Wedge(q, act(q))).toList();
    private final long since = System.currentTimeMillis();
    private boolean holding = true;
    private boolean turned;
    private int over = -1;

    static void register(KeyMapping.Category category) {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vista.wheel", InputConstants.KEY_Z, category));
    }

    static void tick(Minecraft minecraft) {
        while (key.consumeClick()) {
            if (minecraft.gui.screen() == null && VistaClient.settings().wheel) {
                // What the last pick said would shine through the wheel.
                minecraft.gui.hud.setOverlayMessage(Component.empty(), false);
                minecraft.gui.setScreen(new QuickWheel());
            }
        }
    }

    private static Act act(Quick quick) {
        VistaSettings s = VistaClient.settings();
        Visuals v = s.visuals;
        Tools t = s.tools;
        return switch (quick) {
            case THEME -> Act.choice(MenuIcon.THEMES, WorldTheme.values(), () -> v.theme, e -> e.apply(s), () -> Setting.label(v.theme));
            case SKY -> Act.choice(MenuIcon.SKY, SkyPreset.values(), () -> v.sky, e -> v.sky = e,
                    () -> v.sky == SkyPreset.CUSTOM ? "My colours" : Setting.label(v.sky));
            case FULLBRIGHT -> Act.flag(MenuIcon.SUN, () -> t.fullbright, b -> t.fullbright = b);
            case PRESETS -> Act.choice(MenuIcon.PRESETS, Preset.values(), s::preset, MenuSlots::choose, () -> {
                Preset now = s.preset();
                return now == null ? "My own" : now.title;
            });
            case CAPE -> Act.choice(MenuIcon.CAPE, capes(s), () -> v.cape, e -> v.cape = e, () -> Setting.label(v.cape));
            case WINGS -> Act.choice(MenuIcon.WINGS,
                    Arrays.stream(Visuals.BackCosmetic.values()).filter(Plus::may).toArray(Visuals.BackCosmetic[]::new), () -> v.back, e -> v.back = e,
                    () -> Setting.label(v.back));
            case KNIFE -> Act.choice(MenuIcon.WEAPONS, Knife.values(), () -> s.weapons.knife, e -> s.weapons.knife = e,
                    () -> s.weapons.knife.title);
            case FIGHT -> Act.choice(MenuIcon.PVP, PvpStyle.values(), () -> s.pvp.style(), s::style, () -> s.pvp.style().title);
            case MUSIC -> {
                HudElement music = s.elements.stream().filter(e -> e.id.equals("music")).findFirst().orElseThrow();
                yield Act.flag(MenuIcon.MUSIC, () -> music.enabled, b -> music.enabled = b);
            }
            case INSPECT -> new Act(MenuIcon.VIEW, () -> "Look at it", way -> WeaponLook.inspectSoon(), false);
            case PARTICLES -> new Act(MenuIcon.EFFECTS, () -> t.allRemoved() ? "Removed" : "Shown",
                    way -> t.removeAll(!t.allRemoved()), false);
            case ZOOM -> Act.flag(MenuIcon.SEARCH, () -> VistaClient.zoomed, b -> VistaClient.zoomed = b);
            case HUD -> Act.flag(MenuIcon.HUD, () -> s.hudVisible, b -> s.hudVisible = b);
            case CROSSHAIR -> Act.flag(MenuIcon.CROSSHAIR, () -> s.crosshair.enabled, b -> s.crosshair.enabled = b);
            case BOXES -> Act.choice(MenuIcon.CUBE, Tools.Boxes.values(), () -> t.boxes, e -> t.boxes = e,
                    () -> t.boxes == Tools.Boxes.NONE ? "Off" : Setting.label(t.boxes));
            case RAINBOW -> Act.flag(MenuIcon.COLOUR, () -> v.rainbow, b -> v.rainbow = b);
        };
    }

    // Drawing

    private double radius() {
        return Math.min(high * 0.355, 132);
    }

    private double angle(int index) {
        return Math.TAU * index / wedges.size() - Math.PI / 2;
    }

    @Override
    void draw() {
        double in = smooth(opened * 1.6);
        double cx = wide / 2.0;
        // A little above the middle, so that hearts and hotbar stay in view.
        double cy = high * 0.48;
        double r = radius();
        canvas.fill(0, 0, wide, high, Colors.fade(theme.ground(), 0.34 * in));
        canvas.glow(cx, cy, r * 1.9, r * 1.9, Colors.fade(theme.ground(), 0.7 * in));
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        int now = -1;
        if (Math.hypot(dx, dy) > r * HOLE * 0.75) {
            now = (int) Math.floorMod(Math.round((Math.atan2(dy, dx) + Math.PI / 2) / Math.TAU * wedges.size()), (long) wedges.size());
        }
        if (now != over) {
            turned = false;
        }
        over = now;
        int side = (int) Math.round(r * 2);
        for (int i = 0; i < wedges.size(); i++) {
            double lit = glide(wedges.get(i), i == over ? 1 : 0, 1.4);
            double grow = (0.8 + 0.2 * in) * (1 + 0.035 * lit);
            wedge(cx, cy, side, i, grow, lit, in);
        }
        for (int i = 0; i < wedges.size(); i++) {
            Wedge w = wedges.get(i);
            double lit = glide(w, i == over ? 1 : 0, 1.4);
            double away = r * (HOLE + 1) / 2 * (0.8 + 0.2 * in) * (1 + 0.03 * lit);
            int x = (int) Math.round(cx + Math.cos(angle(i)) * away);
            int y = (int) Math.round(cy + Math.sin(angle(i)) * away);
            int color = Colors.fade(Colors.mix(theme.text(), theme.title(), lit), in);
            canvas.icon(w.act.icon, x - 7, y - 14, 14, color);
            int room = (int) Math.min(64, Math.TAU * away / wedges.size() - 8);
            double wideText = Math.min(room, canvas.textWidth(w.quick.title, lit > 0.5));
            canvas.line(w.quick.title, x - wideText / 2, y + 3, 12, room, color, lit > 0.5);
        }
        middle(cx, cy, r * HOLE - 5, in);
    }

    private void wedge(double cx, double cy, int side, int index, double grow, double lit, double in) {
        int pixels = side * canvas.pixels;
        int count = wedges.size();
        Identifier inside = Pictures.get(List.of("wedge", count, pixels), pixels, pixels, true, () -> paint(count, pixels, false));
        Identifier rim = Pictures.get(List.of("wedge rim", count, pixels), pixels, pixels, true, () -> paint(count, pixels, true));
        if (inside == null || rim == null) {
            return;
        }
        Matrix3x2fStack pose = canvas.graphics.pose();
        pose.pushMatrix();
        pose.translate((float) cx, (float) cy).rotate((float) (Math.TAU * index / count)).scale((float) grow, (float) grow);
        int back = Colors.mix(Colors.fade(solid(), 0.9), theme.accent(), lit);
        canvas.picture(inside, -side / 2, -side / 2, side, side, Colors.fade(back, in));
        int edge = Colors.mix(Colors.fade(theme.accent(), 0.5), Colors.mix(theme.accent(), Colors.WHITE, 0.6), lit);
        canvas.picture(rim, -side / 2, -side / 2, side, side, Colors.fade(edge, in));
        pose.popMatrix();
    }

    /** The upper wedge of a wheel in white: its area, or only its edge. The gaps between wedges are equally wide all along. */
    private static int[] paint(int count, int size, boolean rim) {
        int[] out = new int[size * size];
        double outer = size / 2.0 - 2;
        double inner = outer * HOLE;
        double half = Math.PI / count;
        double gap = size / 130.0;
        double line = Math.max(0.8, size / 420.0);
        for (int i = 0; i < out.length; i++) {
            double x = Math.abs(i % size + 0.5 - size / 2.0);
            double y = size / 2.0 - i / size - 0.5;
            double r = Math.hypot(x, y);
            // The side of the wedge is a straight line through the middle.
            double beside = x * Math.cos(half) - y * Math.sin(half) + gap;
            double away = Math.max(Math.max(inner - r, r - outer), beside);
            if (y < 0 && half < Math.PI / 2) {
                continue;
            }
            away = rim ? Math.abs(away + line) - line : away;
            out[i] = Colors.fade(Colors.WHITE, Math.clamp(0.5 - away, 0, 1));
        }
        return out;
    }

    private static int[] hub(int size, boolean rim) {
        int[] out = new int[size * size];
        double line = Math.max(0.8, size / 140.0);
        for (int i = 0; i < out.length; i++) {
            double away = Math.hypot(i % size + 0.5 - size / 2.0, i / size + 0.5 - size / 2.0) - size / 2.0 + 1;
            away = rim ? Math.abs(away + line) - line : away;
            out[i] = Colors.fade(Colors.WHITE, Math.clamp(0.5 - away, 0, 1));
        }
        return out;
    }

    private void middle(double cx, double cy, double r, double in) {
        int size = (int) Math.round(r * 2);
        int x = (int) Math.round(cx - r);
        int y = (int) Math.round(cy - r);
        int pixels = size * canvas.pixels;
        Identifier inside = Pictures.get(List.of("hub", pixels), pixels, pixels, true, () -> hub(pixels, false));
        Identifier rim = Pictures.get(List.of("hub rim", pixels), pixels, pixels, true, () -> hub(pixels, true));
        if (inside != null && rim != null) {
            canvas.picture(inside, x, y, size, size, Colors.fade(solid(), 0.94 * in));
            canvas.picture(rim, x, y, size, size, Colors.fade(theme.accent(), 0.7 * in));
        }
        int room = size - 14;
        if (over < 0) {
            canvas.mascot(VistaClient.settings().brand, (int) Math.round(cx), (int) Math.round(cy), 22, Colors.fade(Colors.WHITE, in));
            return;
        }
        Wedge w = wedges.get(over);
        int top = (int) Math.round(cy) - (w.act.many ? 20 : 13);
        centred(w.quick.title, cx, top, room, Colors.fade(theme.text(), in), true);
        centred(w.act.value.get(), cx, top + 14, room, Colors.fade(Colors.mix(theme.muted(), theme.accent(), 0.6), in), false);
        if (w.act.many) {
            canvas.fill((int) Math.round(cx) - 9, top + 29, 18, 1, Colors.fade(theme.accent(), 0.4 * in));
            centred("scroll for more", cx, top + 31, room, Colors.fade(theme.muted(), in), false);
        }
    }

    private void centred(String text, double cx, int y, int room, int argb, boolean bold) {
        double w = Math.min(room, canvas.textWidth(text, bold));
        canvas.line(text, cx - w / 2, y, 13, room, argb, bold);
    }

    // Choosing

    private void pick() {
        if (over >= 0 && !turned) {
            step(1);
        }
        onClose();
        if (over >= 0) {
            Wedge w = wedges.get(over);
            if (w.quick != Quick.INSPECT) {
                ToolKit.say(Minecraft.getInstance(), "message.vista.quick", w.quick.title, w.act.value.get());
            }
        }
    }

    private void step(int way) {
        click();
        wedges.get(over).act.step.accept(way);
    }

    private void released() {
        if (!holding) {
            return;
        }
        holding = false;
        if (over >= 0) {
            pick();
        } else if (System.currentTimeMillis() - since > TAP) {
            onClose();
        }
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (key.matches(event)) {
            released();
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (key.matches(event)) {
            // The key repeats itself while it is held.
            if (!holding) {
                onClose();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            pick();
        } else {
            onClose();
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (key.matchesMouse(event)) {
            released();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (over >= 0 && wedges.get(over).act.many && vertical != 0) {
            step(vertical < 0 ? 1 : -1);
            turned = true;
        }
        return true;
    }

    @Override
    void reveal(String group, String feature) {
        // There is nothing to open on a wheel.
    }
}
