package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.Window;
import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Crosshair;
import com.vinixy.vista.core.Diorama;
import com.vinixy.vista.core.GameView;
import com.vinixy.vista.core.HandView;
import com.vinixy.vista.core.Look;
import com.vinixy.vista.core.LyricStage;
import com.vinixy.vista.core.Pvp;
import com.vinixy.vista.core.PvpStyle;
import com.vinixy.vista.core.VistaSettings;
import java.math.BigInteger;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

/** A small game screen that shows what a setting does while it is changed. */
abstract class MenuPreview {
    /** A picture of the small world behind the previews. */
    private record Scene(Look look, Diorama.Shot shot, double zoom, int reload, int width, int height) {
    }

    /** The blocks as the resource packs have them, and which loading of the packs they come from. */
    private record Tiles(int reload, Map<String, Diorama.Tile> all) {
    }

    /** The scenes that were drawn last. They stay until the next ones are painted. */
    private static final Map<Diorama.Shot, Scene> LAST = new EnumMap<>(Diorama.Shot.class);
    private static Tiles tiles = new Tiles(-1, Map.of());
    /** The sky the next scenes are painted with, and for how many seconds it has been the chosen one. */
    private static Look expected;
    private static double calm;
    private double since;
    private String topic = "";

    /**
     * Draws inside the frame, which is already clipped. hint is the name of the setting under the mouse and seconds how
     * long it has been there.
     */
    abstract void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height);

    /** Called once when the settings with this first topic are opened. */
    void open(String first) {
    }

    /** How high the frame gets at a width. */
    static int height(int width) {
        Window window = Minecraft.getInstance().getWindow();
        double ratio = (double) window.getGuiScaledHeight() / window.getGuiScaledWidth();
        return (int) Math.round(width * Math.clamp(ratio, 0.5, 0.75));
    }

    /** Draws the frame around the middle of the free space with the landscape in it. */
    final void show(GuiCanvas canvas, MenuColors theme, String hint, double step, int centre, int middle, int wide,
            double opened) {
        Minecraft minecraft = Minecraft.getInstance();
        // The game only clips at whole units of its own, so on a smaller canvas every edge has to lie on one.
        int gui = minecraft.getWindow().getGuiScale();
        int unit = gui / BigInteger.valueOf(gui).gcd(BigInteger.valueOf(canvas.pixels)).intValue();
        int width = wide - wide % unit;
        int full = height(wide);
        full -= full % unit;
        int x = centre - width / 2;
        int top = middle - full / 2;
        x -= Math.floorMod(x, unit);
        top -= Math.floorMod(top, unit);
        // Only the frame opens. What is inside keeps its size, because every other size is a picture to paint first.
        int cut = (int) Math.round(full * (1 - opened) / 2);
        cut -= cut % unit;
        int y = top + cut;
        int height = full - cut * 2;
        // Rows without an effect of their own keep what was shown last.
        if (!hint.isEmpty() && !hint.equals(topic)) {
            topic = hint;
            since = 0;
        }
        since += step;
        canvas.glow(centre, middle, width * 0.83, height, Colors.fade(theme.accent(), 0.3));
        canvas.panel(x - 2, y - 2, width + 4, height + 4, 5, theme.accent());
        canvas.panel(x - 1, y - 1, width + 2, height + 2, 4, 0xFF05060A);
        canvas.clip(x, y, width, height);
        draw(canvas, theme, topic, since, x, top, width, full);
        canvas.unclip();
        canvas.fall(x, y, width, height / 3, 0x16FFFFFF, 0x00FFFFFF);
    }

    /**
     * Paints the scenes while a page without a preview is open, so that they are there from the first moment of one that
     * has it. Someone who clicks through the skies does not get them all painted.
     */
    static void ahead(GuiCanvas canvas, double step, int wide) {
        Look look = VistaClient.settings().visuals.look();
        calm = look.equals(expected) ? calm + step : 0;
        expected = look;
        if (calm > 0.5 || LAST.isEmpty()) {
            for (Diorama.Shot shot : Diorama.Shot.values()) {
                view(canvas, shot, wide, height(wide));
            }
        }
    }

    private static Scene scene(GuiCanvas canvas, Diorama.Shot shot, double zoom, int width, int height) {
        int scale = Math.min(3, canvas.pixels);
        return new Scene(VistaClient.settings().visuals.look(), shot, zoom, MenuSkin.reloads(), width * scale, height * scale);
    }

    private static Identifier painted(Scene s) {
        return Pictures.get(s, s.width, s.height, true,
                () -> Diorama.paint(s.look, s.shot, tiles(s.reload), s.width, s.height, s.zoom));
    }

    /** The scene from its usual distance, or the last one while it is still being painted. Null when there is none yet. */
    private static Identifier view(GuiCanvas canvas, Diorama.Shot shot, int width, int height) {
        Scene s = scene(canvas, shot, 1, width, height);
        Identifier id = painted(s);
        if (id != null) {
            LAST.put(shot, s);
            return id;
        }
        return LAST.containsKey(shot) ? Pictures.ready(LAST.get(shot)) : null;
    }

    /** Reads the blocks once for each loading of the packs. */
    private static synchronized Map<String, Diorama.Tile> tiles(int reload) {
        if (tiles.reload != reload) {
            Map<String, Diorama.Tile> all = new HashMap<>();
            for (String name : Diorama.TILES) {
                SkinPaper.Picture p = MenuSkin.picture(Identifier.withDefaultNamespace("textures/block/" + name + ".png"));
                if (p != null && p.height() >= p.width()) {
                    all.put(name, new Diorama.Tile(p.width(), p.pixels()));
                }
            }
            tiles = new Tiles(reload, all);
        }
        return tiles.all;
    }

    /** A valley under the chosen sky. zoom and stretch move closer around the middle. */
    static void land(GuiCanvas canvas, int x, int y, int width, int height, double zoomX, double zoomY) {
        land(canvas, Diorama.Shot.VALLEY, x, y, width, height, zoomX, zoomY);
    }

    static void land(GuiCanvas canvas, Diorama.Shot shot, int x, int y, int width, int height, double zoomX, double zoomY) {
        Look look = VistaClient.settings().visuals.look();
        Identifier id = view(canvas, shot, width, height);
        if (id == null) {
            canvas.fall(x, y, width, height * 7 / 10, 0xFF000000 | look.top(), 0xFF000000 | look.middle());
            canvas.fall(x, y + height * 7 / 10, width, height - height * 7 / 10, 0xFF000000 | look.middle(),
                    0xFF000000 | look.horizon());
            return;
        }
        int dw = (int) Math.round(width * zoomX);
        int dh = (int) Math.round(height * zoomY);
        double[] still = Diorama.middle(shot, 1.0 * width / height, 1);
        canvas.picture(id, x - (int) ((dw - width) * still[0] * height / width), y - (int) ((dh - height) * still[1]), dw, dh,
                Colors.WHITE);
    }

    static void item(GuiCanvas canvas, Item item, double centreX, double centreY, double size) {
        Matrix3x2fStack pose = canvas.graphics.pose();
        pose.pushMatrix();
        pose.translate((float) centreX, (float) centreY).scale((float) (size / 16), (float) (size / 16));
        canvas.graphics.item(new ItemStack(item), -8, -8);
        pose.popMatrix();
    }

    static void line(GuiCanvas canvas, double x0, double y0, double x1, double y1, double wide, int argb) {
        Matrix3x2fStack pose = canvas.graphics.pose();
        pose.pushMatrix();
        pose.translate((float) x0, (float) y0).rotate((float) Math.atan2(y1 - y0, x1 - x0))
                .scale((float) (Math.hypot(x1 - x0, y1 - y0) / 64), (float) (wide / 8));
        canvas.fill(0, -4, 64, 8, argb);
        pose.popMatrix();
    }

    /** A plain figure from the front, 16 units wide and 32 high. */
    static void figure(GuiCanvas canvas, int x, int top, int unit, int skin, int dark) {
        canvas.fill(x - unit * 4, top, unit * 8, unit * 8, skin);
        canvas.fill(x - unit * 4, top + unit * 8, unit * 8, unit * 12, dark);
        canvas.fill(x - unit * 8, top + unit * 8, unit * 4, unit * 12, skin);
        canvas.fill(x + unit * 4, top + unit * 8, unit * 4, unit * 12, skin);
        canvas.fill(x - unit * 4, top + unit * 20, unit * 4, unit * 12, skin);
        canvas.fill(x, top + unit * 20, unit * 4, unit * 12, dark);
    }

    /** What a way of fighting puts on the screen, with its weapon in the hand. */
    static final class Style extends MenuPreview {
        @Override
        void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height) {
            land(canvas, x, y, width, height, 1.1, 1.1);
            PvpStyle style = VistaClient.settings().pvp.style();
            if (style != PvpStyle.OWN) {
                item(canvas, MenuStyles.item(style), x + width * 0.74, y + height * 0.62, height * 0.6);
            }
            Hud.hud(canvas, x, y, width, height);
            VistaClient.settings().crosshair.draw(canvas, x + width / 2, y + height / 2);
        }
    }

    /** The whole HUD as it is placed now. */
    static final class Hud extends MenuPreview {
        @Override
        void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height) {
            land(canvas, x, y, width, height, 1, 1);
            hud(canvas, x, y, width, height);
        }

        static void hud(GuiCanvas canvas, int x, int y, int width, int height) {
            Minecraft minecraft = Minecraft.getInstance();
            VistaSettings s = VistaClient.settings();
            int w = minecraft.getWindow().getGuiScaledWidth();
            int h = minecraft.getWindow().getGuiScaledHeight();
            Matrix3x2fStack pose = canvas.graphics.pose();
            pose.pushMatrix();
            pose.translate(x, y).scale((float) width / w, (float) height / h);
            s.drawHud(new GuiCanvas(canvas.graphics, HudEditorScreen.GEAR), GameView.sample(s.pvp), w, h);
            pose.popMatrix();
        }
    }

    /** Things that look different with a texture pack, as they look now. */
    static final class Packs extends MenuPreview {
        private static final Item[] SHOWN = {Items.NETHERITE_SWORD, Items.MACE, Items.NETHERITE_AXE, Items.NETHERITE_SPEAR,
            Items.END_CRYSTAL, Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.OBSIDIAN,
            Items.DIAMOND_ORE, Items.WOOL.red(), Items.TNT_MINECART};

        @Override
        void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height) {
            land(canvas, x, y, width, height, 1, 1);
            double step = Math.min(width / 4.4, height / 3.3);
            for (int i = 0; i < SHOWN.length; i++) {
                double cx = x + width / 2.0 + (i % 4 - 1.5) * step;
                double cy = y + height / 2.0 + (i / 4 - 1) * step;
                int size = (int) (step * 0.9);
                canvas.panel((int) (cx - size / 2.0), (int) (cy - size / 2.0), size, size, 6, 0x6607050E);
                item(canvas, SHOWN[i], cx, cy, step * 0.68);
            }
        }
    }

    /** A line of a song wherever lyrics are switched on. */
    static final class Song extends MenuPreview {
        private static final String[] WORDS = {"Lanterns", "drift", "across", "the", "bay"};

        @Override
        void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height) {
            VistaSettings s = VistaClient.settings();
            land(canvas, x, y, width, height, 1, 1);
            canvas.fall(x, y + height * 7 / 10, width, height - height * 7 / 10, 0x40000000, 0xA0000000);
            double sung = seconds % 4 / 0.55;
            double unit = height / 105.0 * s.lyricSize();
            if (s.lyricBar()) {
                int wide = width * 2 / 5;
                int high = height / 11;
                canvas.panel(x + (width - wide) / 2, y + height / 16, wide, high, high / 2, s.theme.panel());
                row(canvas, s, sung, x + width / 2.0, y + height / 16.0 + high * 0.72, high / 15.0, 1);
            }
            if (s.lyricPlaces().contains(LyricStage.Place.SKY)) {
                row(canvas, s, sung, x + width / 2.0, y + height * 0.36, unit * 1.15, 1);
            }
            if (s.lyricPlaces().contains(LyricStage.Place.AIR)) {
                row(canvas, s, sung, x + width * 0.7, y + height * 0.57, unit * 0.62, 1);
            }
            if (s.lyricPlaces().contains(LyricStage.Place.FLOOR)) {
                row(canvas, s, sung, x + width / 2.0, y + height * 0.86, unit * 1.3, 0.6);
            }
        }

        private static void row(GuiCanvas canvas, VistaSettings s, double sung, double middle, double y, double size,
                                double tall) {
            int full = -4;
            for (String word : WORDS) {
                full += canvas.textWidth(word, true) + 4;
            }
            double at = middle - full * size / 2;
            Matrix3x2fStack pose = canvas.graphics.pose();
            for (int i = 0; i < WORDS.length; i++) {
                int wide = canvas.textWidth(WORDS[i], true);
                double shown = Math.clamp((sung - i) * 2.5, 0, 1);
                if (shown > 0) {
                    pose.pushMatrix();
                    pose.translate((float) at, (float) y).scale((float) size, (float) (size * tall));
                    canvas.glow(wide / 2.0, -3, wide * 0.8, 12, Colors.fade(s.theme.accent, 0.35 * shown));
                    canvas.text(WORDS[i], 0, -canvas.capHeight(), Colors.fade(s.theme.accent, shown), true);
                    pose.popMatrix();
                }
                at += (wide + 4) * size;
            }
        }
    }

    /** The crosshair, larger than in the game. */
    static final class Aim extends MenuPreview {
        @Override
        void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height) {
            land(canvas, x, y, width, height, 1, 1);
            Crosshair c = VistaClient.settings().crosshair;
            int scale = Math.max(1, Math.min(3, height / 2 / (c.length + c.gap + 4)));
            Matrix3x2fStack pose = canvas.graphics.pose();
            pose.pushMatrix();
            pose.translate(x + width / 2F, y + height / 2F).scale(scale, scale);
            if (c.enabled) {
                c.draw(canvas, 0, 0);
            } else {
                Identifier usual = Identifier.withDefaultNamespace("hud/crosshair");
                canvas.graphics.blitSprite(RenderPipelines.CROSSHAIR, usual, -7, -7, 15, 15);
            }
            pose.popMatrix();
        }
    }

    /** A block with its outline and a tool in the hand. */
    static final class View extends MenuPreview {
        private double strength;
        private double changed;

        @Override
        void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height) {
            VistaSettings s = VistaClient.settings();
            // Shows normal and zoomed view in turn.
            double wave = Math.clamp(1.5 * Math.sin(seconds * 2.2 - 0.6), 0, 1);
            double zoom = hint.equals("Zoom") ? 1 + (s.zoomStrength - 1) * wave * wave * (3 - 2 * wave) : 1;
            double wide = s.visuals.stretch;
            land(canvas, Diorama.Shot.BLOCK, x, y, width, height, zoom * wide, zoom);
            if (s.zoomStrength != strength) {
                strength = s.zoomStrength;
                changed = seconds;
            }
            if (hint.equals("Zoom") && seconds - changed > 0.4) {
                // Painted once more from close by, because a picture that is only made larger is blurred.
                Identifier near = painted(scene(canvas, Diorama.Shot.BLOCK, s.zoomStrength, width, height));
                if (near != null && wave == 1 && wide == 1) {
                    canvas.picture(near, x, y, width, height, Colors.WHITE);
                }
            }
            if (s.outline.enabled) {
                double[] still = Diorama.middle(Diorama.Shot.BLOCK, width, height);
                double thick = Math.max(0.6, s.outline.width * 0.45);
                for (double[] e : Diorama.edges(width, height)) {
                    line(canvas, x + still[0] + (e[0] - still[0]) * zoom * wide, y + still[1] + (e[1] - still[1]) * zoom,
                            x + still[0] + (e[2] - still[0]) * zoom * wide, y + still[1] + (e[3] - still[1]) * zoom, thick,
                            s.outline.color);
                }
            }
            HandView h = s.hand;
            double scale = h.enabled ? h.scale : 1;
            double out = h.enabled ? h.x : 0;
            double up = h.enabled ? h.y : 0;
            double near = h.enabled ? h.z : 0;
            if (zoom < 1.5) {
                item(canvas, Items.DIAMOND_SWORD, x + width * (0.81 + out * 0.5), y + height * (0.67 - up * 0.9),
                        height * 0.62 * scale * (1 + near * 0.7));
            }
        }

    }

    /** A fight seen through the player's eyes. Each setting plays the moment it is about. */
    static final class Fight extends MenuPreview {
        @Override
        void draw(GuiCanvas canvas, MenuColors theme, String hint, double seconds, int x, int y, int width, int height) {
            Pvp p = VistaClient.settings().pvp;
            int accent = VistaClient.settings().visuals.effectColor(System.currentTimeMillis());
            double beat = seconds % 2;
            Matrix3x2fStack pose = canvas.graphics.pose();
            pose.pushMatrix();
            pose.translate(x + width / 2F, y + height / 2F);
            if (hint.equals("Hurt shake")) {
                double knock = Math.exp(-beat * 5) * Math.sin(Math.min(1, beat * 9) * Math.PI / 2);
                pose.rotate((float) (-0.35 * p.hurtShake * knock));
            }
            land(canvas, -width / 2, -height / 2, width, height, 1.2, 1.2);
            pose.popMatrix();
            boolean pop = hint.startsWith("Totem pop") || hint.startsWith("Sparks") || hint.startsWith("Light ring");
            boolean shield = hint.equals("Low shield") || hint.equals("Hurt shake");
            switch (hint) {
                case "My own hit colour", "Hit colour" -> target(canvas, p, x + width / 2, y + height / 2, height, beat);
                case "End crystal size" -> item(canvas, Items.END_CRYSTAL, x + width / 2.0, y + height * 0.52,
                        height * 0.7 * p.crystalSize);
                case "Explosion clouds", "Remove explosions" -> clouds(canvas, p, x + width / 2, y + height / 2, height, beat);
                default -> {
                }
            }
            if (pop) {
                pop(canvas, p, accent, x + width / 2.0, y + height / 2.0, height, beat);
            }
            if (shield) {
                item(canvas, Items.SHIELD, x + width * 0.17, y + height * (0.72 + p.lowShield), height * 0.85);
            }
            item(canvas, Items.TOTEM_OF_UNDYING, x + width * 0.87, y + height * (1.02 - 0.24 * p.heldTotem),
                    height * 0.62 * p.heldTotem);
            if (hint.equals("Low fire") || hint.isEmpty()) {
                fire(canvas, p, x, y, width, height);
            }
            if (hint.equals("Red edge at low health") && p.lowHealth) {
                canvas.sprite(Sprite.EDGE, x, y, width, height,
                        Colors.fade(0xFFFF2A3C, 0.65 + 0.35 * Math.sin(seconds * 5)));
            }
            VistaClient.settings().crosshair.draw(canvas, x + width / 2, y + height / 2);
        }

        private static void fire(GuiCanvas canvas, Pvp p, int x, int y, int width, int height) {
            TextureAtlasSprite flames = canvas.graphics.getSprite(ModelBakery.FIRE_1);
            int size = (int) (height * 0.95);
            int top = y + (int) (height * (0.32 + p.lowFire * 1.05));
            canvas.graphics.blitSprite(RenderPipelines.GUI_TEXTURED, flames, x + width / 2 - size, top, size, size,
                    0xE6FFFFFF);
            canvas.graphics.blitSprite(RenderPipelines.GUI_TEXTURED, flames, x + width / 2, top, size, size, 0xE6FFFFFF);
        }

        private static void pop(GuiCanvas canvas, Pvp p, int accent, double x, double y, int height, double beat) {
            double t = Math.min(1, beat / 1.5);
            if (p.popRing) {
                int r = (int) (height * (0.2 + 0.7 * t));
                canvas.sprite(Sprite.RING, (int) x - r, (int) (y + height * 0.34) - r / 4, r * 2, r / 2,
                        Colors.fade(accent, 1 - t));
            }
            int count = VistaClient.settings().totemSparks() * 60 / 100;
            for (int i = 0; i < count; i++) {
                double angle = i * 2.399963;
                double far = height * (0.1 + 0.75 * Math.sqrt((i + 0.5) / 60)) * Math.sqrt(t);
                int color = p.popTinted ? Colors.mix(accent, Colors.WHITE, i % 3 * 0.25) : i % 2 == 0 ? 0xFF7BE05A
                        : 0xFFF5E663;
                canvas.fill((int) (x + Math.cos(angle) * far), (int) (y + Math.sin(angle) * far + height * 0.3 * t * t),
                        2, 2, Colors.fade(color, 1 - t * t));
            }
            if (beat < 1.5) {
                double grow = Math.sin(Math.min(1, t * 1.25) * Math.PI);
                item(canvas, Items.TOTEM_OF_UNDYING, x, y, Math.max(1, height * 1.3 * p.popSize * grow));
            }
        }

        /** A plain figure that flashes in the colour of a hit. */
        private static void target(GuiCanvas canvas, Pvp p, int x, int y, int height, double beat) {
            int unit = Math.max(1, height / 40);
            int hit = p.hitTint ? p.hitColor | 0xFF000000 : 0xFFFF0000;
            double flash = beat % 1 < 0.5 ? 0.55 : 0;
            figure(canvas, x, y - unit * 15, unit, Colors.mix(0xFF9AA5AD, hit, flash), Colors.mix(0xFF6E7A83, hit, flash));
        }

        private static void clouds(GuiCanvas canvas, Pvp p, int x, int y, int height, double beat) {
            int count = VistaClient.settings().explosions() * 26 / 100;
            double t = Math.min(1, beat / 1.4);
            for (int i = 0; i < count; i++) {
                double angle = i * 2.399963;
                double far = height * 0.5 * Math.sqrt((i + 0.5) / 26) * (0.5 + 0.5 * t);
                int size = (int) (height * (0.16 + 0.13 * (i % 4) / 3) * (1 - 0.6 * t));
                int gray = Colors.mix(0xFFFFFFFF, 0xFF6B6F76, i % 5 / 5.0 + 0.2 * t);
                canvas.sprite(Sprite.DISC, (int) (x + Math.cos(angle) * far) - size / 2,
                        (int) (y + Math.sin(angle) * far) - size / 2, size, size,
                        Colors.fade(gray, 1 - t * t));
            }
        }
    }
}
