package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Clutter;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Tools;
import com.vinixy.vista.core.Tools.Kind;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

/** Shows what each helper on the Tools page does. */
final class MenuTools extends MenuPreview {
    static final String REMOVED = "Remove completely";
    private static final String[] TEXTURES = {"particle/critical_hit", "particle/enchanted_hit", "particle/sweep_3",
        "particle/damage", "particle/effect_4", "particle/generic_5", "block/dirt",
        "particle/gust_8", "block/stone", "particle/spark_3"};
    private static final int[] COLORS = {0xFFE8D2A0, 0xFF5FD0E6, 0xFFF2F2F2, 0xFFFFFFFF, 0xFFB06BE8, 0xFF55585E, 0xFFFFFFFF,
        0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFE9B0};
    /** One picture for each thing that can be removed, with its colour. */
    private static final String[] CLUTTER = {"particle/explosion_4", "particle/glitter_7", "particle/critical_hit",
        "particle/enchanted_hit", "particle/sweep_3", "particle/damage", "particle/effect_4", "particle/generic_5",
        "particle/flame", "block/dirt", "particle/gust_8", "block/stone", "particle/spark_3", "particle/generic_6",
        "particle/generic_3", "item/cooked_beef", "particle/bubble_white", "particle/note"};
    private static final int[] CLUTTER_COLORS = {0xFFD8D8D8, 0xFFB7E04A, 0xFFE8D2A0, 0xFF5FD0E6, 0xFFF2F2F2, 0xFFFFFFFF,
        0xFFB06BE8, 0xFF55585E, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFE9B0, 0xFFF4F4F4, 0xFFC04BE0,
        0xFFFFFFFF, 0xFF4C7DFF, 0xFF6BE86B};
    /** How many of each kind the pictures show at 100 percent. */
    private static final int[] USUAL = {8, 8, 1, 4, 8, 7, 12, 4, 12, 10};

    /** What to show until a setting is under the mouse. */
    private final String first;

    MenuTools(String first) {
        this.first = first;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height) {
        Tools t = VistaClient.settings().tools;
        String topic = hint.isEmpty() ? first : hint;
        switch (topic) {
            case REMOVED, "Preset" -> clutter(canvas, t, seconds, x, y, width, height);
            case "Free look", "How the key works" -> freeLook(canvas, theme, t, seconds, x, y, width, height);
            case "Show around", "Box colour", "Aimed at", "Line width" -> boxes(canvas, t, seconds, x, y, width, height);
            case "Sprint", "Sneak stays on" -> keys(canvas, theme, t, topic, seconds, x, y, width, height);
            case "Sound", "Volume" -> sound(canvas, theme, t, seconds, x, y, width, height);
            case "Sword block", "Swing while using", "Steady hand", "Swing speed" ->
                    hand(canvas, t, topic, seconds, x, y, width, height);
            case "TNT timer" -> tnt(canvas, t, seconds, x, y, width, height);
            case "Low armour warning" -> armour(canvas, t, seconds, x, y, width, height);
            case "Pumpkin frame", "Scoreboard", "Boss bars", "My own name" -> screen(canvas, t, topic, x, y, width, height);
            case "Fullbright", "Brightness" -> light(canvas, t, x, y, width, height);
            default -> particles(canvas, t, topic, seconds, x, y, width, height);
        }
    }

    /** The same dark place without it on the left and with it on the right. */
    private static void light(GuiCanvas canvas, Tools t, int x, int y, int width, int height) {
        land(canvas, x, y, width, height, 1, 1);
        int half = width / 2;
        int night = 0xFF020208;
        canvas.fill(x, y, half, height, Colors.fade(night, 0.86));
        canvas.fill(x + half, y, width - half, height, Colors.fade(night, 0.86 * (1 - t.brightness)));
        canvas.fill(x + half, y, 1, height, 0xB4FFFFFF);
        canvas.fill(x, y + height - 15, width, 12, 0x78020208);
        canvas.textCentered("Normal", x, y + height - 15, half, 12, 0xC8FFFFFF, !t.fullbright);
        canvas.textCentered("Fullbright", x + half, y + height - 15, width - half, 12, Colors.WHITE, t.fullbright);
    }

    /** The view turns while the arrow, which is you seen from above, keeps its direction. */
    private static void freeLook(GuiCanvas canvas, MenuColors theme, Tools t, double seconds, int x, int y, int width,
                                 int height) {
        double turn = t.freeLook ? Math.sin(seconds * 1.6) : 0;
        land(canvas, x - (int) (turn * width * 0.28), y, width, height, 1.6, 1.6);
        double cx = x + width / 2.0;
        double cy = y + height * 0.52;
        double r = height * 0.24;
        canvas.panel((int) (cx - r), (int) (cy - r), (int) (r * 2), (int) (r * 2), (int) r, 0x96101018);
        for (int i = -2; i <= 2; i++) {
            double angle = turn * 1.9 + i * 0.16;
            line(canvas, cx, cy, cx + Math.sin(angle) * r * 1.5, cy - Math.cos(angle) * r * 1.5, r * 0.22,
                    Colors.fade(theme.accent(), 0.4));
        }
        line(canvas, cx, cy + r * 0.5, cx, cy - r * 0.6, r * 0.16, Colors.WHITE);
        line(canvas, cx, cy - r * 0.62, cx - r * 0.32, cy - r * 0.2, r * 0.16, Colors.WHITE);
        line(canvas, cx, cy - r * 0.62, cx + r * 0.32, cy - r * 0.2, r * 0.16, Colors.WHITE);
        key(canvas, theme, KeyMapping.get("key.vista.freelook").getTranslatedKeyMessage().getString(), x + width / 2, y + height - 19, t.freeLook);
    }

    private static void key(GuiCanvas canvas, MenuColors theme, String name, int centre, int y, boolean down) {
        int wide = canvas.textWidth(name, true) + 12;
        int sink = down ? 1 : 0;
        canvas.panel(centre - wide / 2, y + 2, wide, 14, 4, 0xFF0B0B12);
        canvas.panel(centre - wide / 2, y + sink, wide, 14, 4, down ? theme.accent() : 0xFF3A3A48);
        canvas.textCentered(name, centre - wide / 2, y + sink, wide, 14, down ? theme.ink() : Colors.WHITE, true);
    }

    /** Everything that still flies around. What is removed leaves its place empty. */
    private static void clutter(GuiCanvas canvas, Tools t, double seconds, int x, int y, int width, int height) {
        land(canvas, x, y, width, height, 1.2, 1.2);
        int columns = 6;
        int size = Math.min(width / columns, height / 3) * 11 / 20;
        for (Clutter c : Clutter.values()) {
            int i = c.ordinal();
            if (!t.removed(c)) {
                double px = x + width * (i % columns + 0.5) / columns;
                double py = y + height * (i / columns + 0.5) / 3 + Math.sin(seconds * 2 + i * 1.7) * height * 0.02;
                canvas.picture(Identifier.withDefaultNamespace("textures/" + CLUTTER[i] + ".png"), (int) px - size / 2,
                        (int) py - size / 2, size, size, CLUTTER_COLORS[i]);
            }
        }
    }

    private static void particles(GuiCanvas canvas, Tools t, String topic, double seconds, int x, int y, int width,
                                  int height) {
        land(canvas, x, y, width, height, 1.2, 1.2);
        int kind = 0;
        for (Kind k : Kind.values()) {
            kind = Clutter.of(k).title.equals(topic) ? k.ordinal() : kind;
        }
        int unit = Math.max(1, height / 40);
        int cx = x + width / 2;
        int cy = y + height / 2;
        figure(canvas, cx, cy - unit * 15, unit, 0xFF9AA5AD, 0xFF6E7A83);
        double beat = seconds % 1.4 / 1.4;
        boolean sweep = kind == Kind.SWEEP.ordinal();
        boolean crit = kind <= Kind.SHARPNESS.ordinal();
        int color = crit && t.tintCrits ? VistaClient.settings().visuals.effectColor(System.currentTimeMillis())
                : COLORS[kind];
        Identifier texture = Identifier.withDefaultNamespace("textures/" + TEXTURES[kind] + ".png");
        int count = (int) Math.round(USUAL[kind] * t.shown(Kind.values()[kind]) / 100.0);
        for (int i = 0; i < count; i++) {
            double angle = i * 2.399963;
            double far = height * (0.12 + 0.42 * Math.sqrt((i * 0.7549 + 0.3) % 1)) * (0.5 + 0.7 * Math.sqrt(beat));
            int size = sweep ? height / 2 : Math.max(4, (int) (height * (0.07 + 0.03 * (i % 3))));
            double px = sweep ? (i + 1) / 2 * (i % 2 * 2 - 1) * height * 0.16 : Math.cos(angle) * far;
            double py = sweep ? i * height * 0.03 : Math.sin(angle) * far * 0.8 + height * 0.12 * beat * beat;
            canvas.picture(texture, (int) (cx + px) - size / 2, (int) (cy + py) - size / 2, size, size,
                    Colors.fade(color, 1 - beat * beat * beat));
        }
    }

    private static void boxes(GuiCanvas canvas, Tools t, double seconds, int x, int y, int width, int height) {
        land(canvas, x, y, width, height, 1.2, 1.2);
        int unit = Math.max(1, height / 42);
        int top = y + height / 2 - unit * 13;
        int foot = top + unit * 32;
        int left = x + width * 27 / 100;
        int mob = x + width * 56 / 100;
        int thing = x + width * 82 / 100;
        figure(canvas, left, top, unit, 0xFFC79A7B, 0xFF4F6FB5);
        figure(canvas, mob, top, unit, 0xFF6F9A5B, 0xFF3F7F86);
        item(canvas, Items.APPLE, thing, foot - unit * 5, unit * 10);
        int people = t.boxes.ordinal();
        // Aiming at the first one every other second shows both colours.
        boolean aimed = seconds % 2 >= 1;
        if (people >= Tools.Boxes.PLAYERS.ordinal()) {
            box(canvas, t, left, top, foot, unit * 9, aimed);
        }
        if (people >= Tools.Boxes.LIVING.ordinal()) {
            box(canvas, t, mob, top, foot, unit * 9, false);
        }
        if (people >= Tools.Boxes.EVERYTHING.ordinal()) {
            box(canvas, t, thing, foot - unit * 11, foot, unit * 6, false);
        }
        VistaClient.settings().crosshair.draw(canvas, aimed ? left : x + width * 42 / 100, y + height / 2);
    }

    private static void box(GuiCanvas canvas, Tools t, double centre, double top, double foot, double half, boolean aimed) {
        int color = (aimed ? t.boxAimColor : t.boxColor) | 0xFF000000;
        double wide = Math.max(0.5, t.boxWidth * 0.4);
        double deep = half * 0.45;
        double[] xs = {centre - half, centre + half};
        for (double px : xs) {
            line(canvas, px, top, px, foot, wide, color);
            line(canvas, px + deep, top - deep, px + deep, foot - deep, wide, color);
            line(canvas, px, top, px + deep, top - deep, wide, color);
            line(canvas, px, foot, px + deep, foot - deep, wide, color);
        }
        for (double[] end : new double[][] {{0, top}, {0, foot}, {deep, top - deep}, {deep, foot - deep}}) {
            line(canvas, xs[0] + end[0], end[1], xs[1] + end[0], end[1], wide, color);
        }
    }

    /** The key goes down once a round. What happens after it is let go is the difference between the choices. */
    private static void keys(GuiCanvas canvas, MenuColors theme, Tools t, String topic, double seconds, int x, int y,
                             int width, int height) {
        boolean sneak = topic.startsWith("Sneak");
        double beat = seconds % 4;
        boolean always = !sneak && t.sprint == Tools.Sprint.ALWAYS;
        boolean stays = sneak ? t.sneakToggle : t.sprint == Tools.Sprint.TOGGLE;
        boolean pressed = !always && beat > 0.6 && beat < (stays ? 0.9 : 2.6);
        boolean active = always || (stays ? beat > 0.6 : pressed);
        double run = active && !sneak ? 1.25 + 0.03 * Math.sin(seconds * 11) : 1.1;
        land(canvas, x, y + (active && sneak ? -height / 12 : 0), width, height + height / 6, run, run);
        String state = (sneak ? "Sneaking" : "Sprinting") + (active ? "" : " off");
        canvas.textCentered(state, x, y + height / 4, width, 14, Colors.fade(Colors.WHITE, active ? 1 : 0.55), true);
        if (always) {
            canvas.textCentered("No key needed", x, y + height / 4 + 13, width, 12, 0xC8FFFFFF, false);
        } else {
            key(canvas, theme, sneak ? "Shift" : "Ctrl", x + width / 2, y + height * 3 / 5, pressed);
        }
    }

    private static void sound(GuiCanvas canvas, MenuColors theme, Tools t, double seconds, int x, int y, int width,
                              int height) {
        land(canvas, x, y, width, height, 1.2, 1.2);
        double beat = seconds % 1;
        int unit = Math.max(1, height / 40);
        double flash = beat < 0.25 ? 0.5 : 0;
        figure(canvas, x + width / 3, y + height / 2 - unit * 15, unit, Colors.mix(0xFF9AA5AD, 0xFFFF0000, flash),
                Colors.mix(0xFF6E7A83, 0xFFFF0000, flash));
        double loud = t.hitSound == Tools.HitSound.NONE ? 0 : t.hitVolume;
        int size = height / 4;
        canvas.note(x + width * 2 / 3 - size / 2, y + height / 2 - size / 2, size, loud > 0 ? theme.accent() : 0x66FFFFFF);
        for (int i = 1; i <= 3; i++) {
            int bar = (int) (height * 0.1 * i * loud * (1 - beat));
            canvas.panel(x + width * 2 / 3 + size / 2 + i * 6, y + height / 2 - bar, 3, bar * 2 + 1, 1,
                    loud > 0 ? theme.accent() : 0x66FFFFFF);
        }
    }

    private static void hand(GuiCanvas canvas, Tools t, String topic, double seconds, int x, int y, int width, int height) {
        land(canvas, x, y, width, height, 1.2, 1.2);
        boolean using = topic.equals("Swing while using");
        boolean block = topic.equals("Sword block");
        double beat = seconds % 1.6;
        // A usual swing takes 0.3 seconds. Here it is slowed down enough to follow it.
        double swing = Math.min(1, beat / 0.55 * t.swingSpeed);
        double push = block || using && !t.swingWhileUsing ? 0 : Math.sin(Math.PI * Math.sqrt(swing));
        double after = Math.clamp((beat - 0.55) / 0.7, 0, 1);
        double sink = topic.equals("Steady hand") && !t.steadyHand && beat > 0.45 ? 0.5 * (1 - after) : 0;
        boolean up = block && t.swordBlock;
        Item item = using ? Items.GOLDEN_APPLE : Items.DIAMOND_SWORD;
        if (block) {
            item(canvas, Items.SHIELD, x + width * 0.16, y + height * 0.85, height * 0.7);
        }
        double nibble = using ? 0.03 * Math.sin(seconds * 22) : 0;
        Matrix3x2fStack pose = canvas.graphics.pose();
        pose.pushMatrix();
        pose.translate((float) (x + width * ((up ? 0.68 : using ? 0.62 : 0.84) - 0.24 * push)),
                (float) (y + height * ((up ? 0.62 : 0.78) - 0.16 * push + sink + nibble)));
        pose.rotate((float) (up ? -1.15 : -1.1 * push));
        item(canvas, item, 0, 0, height * 0.66);
        pose.popMatrix();
        VistaClient.settings().crosshair.draw(canvas, x + width / 2, y + height / 2);
    }

    private static void tnt(GuiCanvas canvas, Tools t, double seconds, int x, int y, int width, int height) {
        land(canvas, x, y, width, height, 1.2, 1.2);
        double left = 4 - seconds % 4;
        double size = height * (0.42 + (left < 0.4 ? 0.12 * (0.4 - left) / 0.4 : 0));
        item(canvas, Items.TNT, x + width / 2.0, y + height * 0.62, size);
        if (t.tntTimer) {
            int color = left > 2 ? 0xFF7BE07A : left > 1 ? 0xFFFFC46B : 0xFFFF5C5C;
            tag(canvas, String.format(Locale.ROOT, "%.1f", left), x + width / 2, y + height / 5, color);
        }
    }

    private static void tag(GuiCanvas canvas, String text, int centre, int y, int color) {
        int wide = canvas.textWidth(text, true) + 8;
        canvas.panel(centre - wide / 2, y, wide, 13, 3, 0x96101018);
        canvas.textCentered(text, centre - wide / 2, y, wide, 13, color, true);
    }

    private static void armour(GuiCanvas canvas, Tools t, double seconds, int x, int y, int width, int height) {
        land(canvas, x, y, width, height, 1.2, 1.2);
        item(canvas, Items.IRON_CHESTPLATE, x + width / 2.0, y + height * 0.42, height * 0.45);
        int percent = 60 - (int) (seconds * 14 % 60);
        int bar = height / 2;
        int from = x + width / 2 - bar / 2;
        boolean low = percent < t.armorWarning;
        canvas.fill(from, y + height * 7 / 10, bar, 3, 0xFF0B0B12);
        canvas.fill(from, y + height * 7 / 10, bar * percent / 100, 3, low ? 0xFFFF5C5C : 0xFF7BE07A);
        if (low) {
            tag(canvas, percent + "% left", x + width / 2, y + height * 7 / 10 + 6,
                    Colors.fade(0xFFFF5C5C, 0.75 + 0.25 * Math.sin(seconds * 9)));
        }
    }

    private static void screen(GuiCanvas canvas, Tools t, String topic, int x, int y, int width, int height) {
        land(canvas, x, y, width, height, 1.2, 1.2);
        if (topic.equals("Pumpkin frame")) {
            canvas.picture(Identifier.withDefaultNamespace("textures/misc/pumpkinblur.png"), x, y, width, height,
                    Colors.fade(Colors.WHITE, t.pumpkin));
            return;
        }
        if (topic.equals("My own name")) {
            int unit = Math.max(1, height / 44);
            figure(canvas, x + width / 2, y + height / 2 - unit * 10, unit, 0xFFC79A7B, 0xFF4F6FB5);
            if (t.ownName) {
                tag(canvas, "You", x + width / 2, y + height / 2 - unit * 10 - 16, Colors.WHITE);
            }
            return;
        }
        if (t.bossBars) {
            int wide = width * 6 / 10;
            int left = x + (width - wide) / 2;
            canvas.textCentered("Ender Dragon", left, y + 4, wide, 10, Colors.WHITE, true);
            bar(canvas, "boss_bar/purple_background", left, y + 16, wide);
            canvas.clip(left, y + 16, wide * 7 / 10, 5);
            bar(canvas, "boss_bar/purple_progress", left, y + 16, wide);
            canvas.unclip();
        }
        if (t.scoreboard) {
            String[] names = {"Scores", "Red", "Blue", "Green"};
            int wide = 48;
            int left = x + width - wide;
            int top = y + height / 2 - 20;
            for (int i = 0; i < names.length; i++) {
                canvas.fill(left, top + i * 11, wide, 11, i == 0 ? 0x82000000 : 0x5A000000);
                if (i == 0) {
                    canvas.textCentered(names[i], left, top, wide, 11, Colors.WHITE, true);
                } else {
                    canvas.textMiddle(names[i], left + 4, top + i * 11, 11, Colors.WHITE, false);
                    canvas.textMiddle(String.valueOf(12 - i * 3), left + wide - 9, top + i * 11, 11, 0xFFFF5C5C, false);
                }
            }
        }
    }

    private static void bar(GuiCanvas canvas, String sprite, int x, int y, int width) {
        canvas.graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace(sprite), x, y, width, 5);
    }
}
