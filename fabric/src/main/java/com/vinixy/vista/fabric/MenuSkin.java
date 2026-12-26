package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Theme;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.SkinPaper.Picture;
import com.vinixy.vista.fabric.SkinSheet.Patch;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.slf4j.LoggerFactory;

/**
 * Dresses the game's own menus, hotbar and bars in the colours of the theme. The game asks for its sprites by name; this
 * answers with the part of the same name from a sheet painted for the theme. All of it runs on the render thread, only
 * the painting does not.
 */
public final class MenuSkin {
    /** Everything the look of a sheet depends on. */
    record Key(SkinColors colors, int scale, int reload) {
    }

    private record Skin(Key key, SkinSheet sheet) {
    }

    private static final Identifier SHEET = VistaClient.id("skin/sheet");
    private static final int LABEL = 0xFF404040;
    private static final ExecutorService PAINTER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Vista skin");
        t.setDaemon(true);
        return t;
    });

    private static int reload;
    private static Key wanted;
    private static Skin skin;
    private static boolean toasts;
    private static boolean panel;
    // The slider that was drawn last, for the filled part left of its handle.
    private static int sliderX;
    private static int sliderY;

    private MenuSkin() {
    }

    static void register() {
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(VistaClient.id("skin"),
                (ResourceManagerReloadListener) manager -> reload++);
    }

    /** Whether the game's interface is dressed up at all. */
    public static boolean on() {
        var visuals = VistaClient.settings().visuals;
        return visuals.theme != WorldTheme.VANILLA && visuals.themeMenus;
    }

    /** Once per frame, before anything is drawn: notices a change of the settings and keeps the right pictures. */
    public static void frame() {
        panel = false;
        if (!on()) {
            if (wanted != null) {
                wanted = null;
                skin = null;
                Minecraft.getInstance().getTextureManager().release(SHEET);
                SkinPages.forget();
            }
            return;
        }
        Theme theme = VistaClient.settings().theme;
        SkinColors colors = new SkinColors(theme.accent | 0xFF000000, theme.surface(), theme.text | 0xFF000000);
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        // Very large interfaces are painted at half their size.
        Key key = new Key(colors, Math.max(1, gui > 5 ? (gui + 1) / 2 : gui), reload);
        if (!key.equals(wanted)) {
            wanted = key;
            paint(() -> new SkinSheet(colors, key.scale, name -> picture(sprite(name)))).thenAcceptAsync(sheet -> {
                // Until here the old sheet is still in use, so nothing flashes.
                if (key.equals(wanted)) {
                    Pictures.upload(SHEET, sheet.ink.pixels, sheet.ink.width, sheet.ink.height, false);
                    skin = new Skin(key, sheet);
                    SkinPages.open(key);
                }
            }, Minecraft.getInstance());
        }
    }

    static <T> CompletableFuture<T> paint(java.util.function.Supplier<T> painter) {
        return CompletableFuture.supplyAsync(painter, PAINTER).whenComplete((done, problem) -> {
            if (problem != null) {
                LoggerFactory.getLogger("Vista").error("Could not paint the interface", problem);
            }
        });
    }

    private static Identifier sprite(String name) {
        return Identifier.withDefaultNamespace("textures/gui/sprites/" + name + ".png");
    }

    /** Goes up each time the resource packs are loaded, which can change every picture of the game. */
    static int reloads() {
        return reload;
    }

    /** Reads one of the game's pictures, as the active resource packs have it. */
    static Picture picture(Identifier id) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(id);
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            int width = image.getWidth();
            int[] pixels = new int[width * image.getHeight()];
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = image.getPixel(i % width, i / width);
            }
            return new Picture(width, image.getHeight(), pixels);
        } catch (IOException e) {
            LoggerFactory.getLogger("Vista").warn("Could not read {}", id, e);
            return null;
        }
    }

    private static Patch patch(Identifier id) {
        return skin == null || !id.getNamespace().equals("minecraft") ? null : skin.sheet.patches.get(id.getPath());
    }

    static SkinColors colors() {
        return skin == null ? null : skin.key.colors;
    }

    /** Draws a sprite of the game in the theme's look. False if it has none. */
    public static boolean sprite(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier id, int x, int y,
                                 int width, int height, int color) {
        Patch patch = patch(id);
        if (patch == null) {
            return false;
        }
        String name = id.getPath();
        if (name.startsWith("widget/slider")) {
            if (name.startsWith("widget/slider_handle")) {
                int filled = x + width / 2 + 2 - sliderX;
                if (sliderY == y && filled > 6) {
                    draw(graphics, pipeline, skin.sheet.patches.get("vista/slider_fill"), sliderX, y, filled, height, color);
                }
            } else {
                sliderX = x;
                sliderY = y;
            }
        }
        draw(graphics, pipeline, patch, x, y, width, height, color);
        return true;
    }

    /** The same for the version that shows only a part of a sprite, which the game uses for bars that fill up. */
    public static boolean region(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier id, int spriteWidth,
                                 int spriteHeight, int u, int v, int x, int y, int width, int height, int color) {
        Patch p = patch(id);
        if (p == null) {
            return false;
        }
        if (width <= 0 || height <= 0) {
            return true;
        }
        if (p.around() == 0 && p.width() == spriteWidth && p.height() == spriteHeight) {
            blit(graphics, pipeline, x, y, width, height, p.x() + u, p.y() + v, width, height, color);
        } else {
            graphics.enableScissor(x, y, x + width, y + height);
            draw(graphics, pipeline, p, x - u, y - v, spriteWidth, spriteHeight, color);
            graphics.disableScissor();
        }
        return true;
    }

    /** Draws an own part by name, for things the game has no sprite for. False if the sheet is not there. */
    static boolean own(GuiGraphicsExtractor graphics, String name, int x, int y, int width, int height) {
        if (skin == null) {
            return false;
        }
        draw(graphics, RenderPipelines.GUI_TEXTURED, skin.sheet.patches.get(name), x, y, width, height, Colors.WHITE);
        return true;
    }

    private static void draw(GuiGraphicsExtractor g, RenderPipeline pipeline, Patch p, int left, int top, int w, int h,
                             int color) {
        int x = left - p.around();
        int y = top - p.around();
        int width = w + p.around() * 2;
        int height = h + p.around() * 2;
        if (!p.stretches() || width == p.width() && height == p.height()) {
            blit(g, pipeline, x, y, width, height, p.x(), p.y(), p.width(), p.height(), color);
            return;
        }
        int[] xs = split(width, p.width(), p.left(), p.right());
        int[] ys = split(height, p.height(), p.top(), p.bottom());
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                int partWidth = xs[column * 2 + 2] - xs[column * 2];
                int partHeight = ys[row * 2 + 2] - ys[row * 2];
                if (partWidth > 0 && partHeight > 0) {
                    blit(g, pipeline, x + xs[column * 2], y + ys[row * 2], partWidth, partHeight, p.x() + xs[column * 2 + 1],
                            p.y() + ys[row * 2 + 1], piece(column, partWidth, p.width(), p.left(), p.right()),
                            piece(row, partHeight, p.height(), p.top(), p.bottom()), color);
                }
            }
        }
    }

    /** Pairs of a place on screen and one on the sheet, for the first border, the middle, the last border and the end. */
    private static int[] split(int size, int own, int first, int last) {
        int before = Math.min(first, size - size / 2);
        int after = Math.min(last, size / 2);
        return new int[] {0, 0, before, first, size - after, own - after, size, own};
    }

    private static int piece(int index, int drawn, int own, int first, int last) {
        return index == 1 ? own - first - last : drawn;
    }

    private static void blit(GuiGraphicsExtractor g, RenderPipeline pipeline, int x, int y, int width, int height, int u,
                             int v, int partWidth, int partHeight, int color) {
        g.blit(pipeline, SHEET, x, y, u, v, width, height, partWidth, partHeight, SkinSheet.WIDTH, skin.sheet.height, color);
    }

    /** The themed version of a whole picture such as a container's, or the picture itself. */
    public static Identifier page(Identifier id) {
        if (skin == null || !id.getPath().startsWith("textures/gui/")) {
            return id;
        }
        Identifier page = SkinPages.get(id, skin.key);
        if (page == null) {
            return id;
        }
        panel |= SkinPages.dark(id);
        return page;
    }

    /** Runs the part of the game that draws the messages in the corner. */
    public static void toasts(Runnable work) {
        toasts = true;
        SkinFont.in(work);
        toasts = false;
    }

    /** The colour for the first line of a message in the corner. */
    public static int toastTitle(int color) {
        return skin == null ? color : Colors.mix(skin.key.colors.accent(), Colors.WHITE, 0.25);
    }

    /** Dark writing would be lost on the dark panels, so what the game writes on its pale ones changes its colour. */
    public static int text(int color) {
        if (skin == null || !panel && !toasts) {
            return color;
        }
        SkinColors c = skin.key.colors;
        if (toasts) {
            return switch (color) {
                case 0xFF500050, 0xFFFFFF00 -> toastTitle(color);
                case 0xFF000000 -> c.text();
                default -> color;
            };
        }
        return switch (color) {
            case LABEL -> Colors.mix(c.surface(), c.text(), 0.86);
            // The names of enchantments, and the same for those one can not have.
            case 0xFF685E4A -> c.raise(0.66);
            case 0xFF342F25 -> c.raise(0.34);
            default -> color;
        };
    }

    /** The outline and the ground of the chosen row of a list. */
    public static boolean row(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean focused) {
        return own(graphics, focused ? "vista/row_focused" : "vista/row", x, y, width, height);
    }

    public static boolean bar(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float amount) {
        if (!own(graphics, "vista/bar", x, y, width, height)) {
            return false;
        }
        int filled = Math.round((width - 2) * amount);
        if (filled > 3) {
            own(graphics, "vista/bar_fill", x + 1, y + 1, filled, height - 2);
        }
        return true;
    }

    /** The colour that covers the world behind a container. Lighter than the game's, as the panels are dark. */
    public static int veil(int color) {
        return skin == null ? color : Colors.fade(skin.key.colors.sink(0.45) & 0xFFFFFF | color & 0xFF000000, 0.7);
    }

    /** The number of the player's level. */
    public static int level(int color) {
        return skin == null ? color : Colors.mix(skin.key.colors.accent(), Colors.WHITE, 0.35);
    }

    /** The ground of the loading screen, which is there before any sheet. */
    public static int loading(int color) {
        return on() ? VistaClient.settings().theme.surface() : color;
    }

    /** The landscape behind menus that have no world behind them. */
    public static boolean backdrop(GuiGraphicsExtractor graphics, int width, int height) {
        return on() && SkinBackdrop.draw(graphics, width, height);
    }

    static Screen screen() {
        return Minecraft.getInstance().gui.screen();
    }
}
