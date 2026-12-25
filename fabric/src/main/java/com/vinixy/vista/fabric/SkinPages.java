package com.vinixy.vista.fabric;

import com.vinixy.vista.fabric.MenuSkin.Key;
import com.vinixy.vista.fabric.SkinPaper.Picture;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** The themed versions of the pictures the game draws whole: containers, and the grounds and lines of menus. */
final class SkinPages {
    /** More are not kept at the same time; each may take some megabytes. */
    private static final int MOST = 12;
    private static final int WAIT_MILLIS = 60;
    /** Painted before they are needed, because they are opened all the time. */
    private static final List<String> COMMON = List.of("container/inventory", "container/generic_54",
            "container/crafting_table", "container/creative_inventory/tab_items");

    private static final Map<Identifier, Page> PAGES = new HashMap<>();
    private static int next;

    private static final class Page {
        private final CompletableFuture<Picture> picture;
        /** Grounds are cheap and always there. */
        private final boolean ground;
        private Identifier texture;
        private long lastUse = Util.getMillis();

        private Page(CompletableFuture<Picture> picture, boolean ground) {
            this.picture = picture;
            this.ground = ground;
        }
    }

    private SkinPages() {
    }

    static void open(Key key) {
        forget();
        SkinColors c = key.colors();
        ground("menu_background", c.sink(0.3) & 0x66FFFFFF);
        ground("inworld_menu_background", c.sink(0.3) & 0x73FFFFFF);
        ground("menu_list_background", c.sink(0.5) & 0x73FFFFFF);
        ground("inworld_menu_list_background", c.sink(0.5) & 0x73FFFFFF);
        ground("tab_header_background", c.sink(0.5) & 0x99FFFFFF);
        for (String place : new String[] {"", "inworld_"}) {
            ground(place + "header_separator", c.sink(0.6) & 0xA0FFFFFF, c.raise(0.42) & 0xC0FFFFFF);
            ground(place + "footer_separator", c.raise(0.42) & 0xC0FFFFFF, c.sink(0.6) & 0xA0FFFFFF);
        }
        for (String name : COMMON) {
            page(id(name), key);
        }
    }

    /** A plain picture of one colour for each row. */
    private static void ground(String name, int... rows) {
        PAGES.put(id(name), new Page(CompletableFuture.completedFuture(new Picture(1, rows.length, rows)), true));
    }

    private static Identifier id(String name) {
        return Identifier.withDefaultNamespace("textures/gui/" + name + ".png");
    }

    static void forget() {
        for (Page page : PAGES.values()) {
            release(page);
        }
        PAGES.clear();
    }

    private static void release(Page page) {
        if (page.texture != null) {
            Minecraft.getInstance().getTextureManager().release(page.texture);
        }
    }

    /** Whether a picture is a window with writing on it. */
    static boolean dark(Identifier id) {
        String path = id.getPath();
        return path.startsWith("textures/gui/container/") || path.equals("textures/gui/advancements/window.png")
                || path.equals("textures/gui/recipe_book.png");
    }

    /** The texture to use instead of one of the game's, or null. */
    static Identifier get(Identifier id, Key key) {
        Page page = PAGES.get(id);
        if (page == null) {
            if (!dark(id)) {
                return null;
            }
            page = page(id, key);
        }
        if (!page.ground && custom(MenuSkin.screen())) {
            return null;
        }
        page.lastUse = Util.getMillis();
        if (page.texture == null) {
            Picture picture = picture(page);
            if (picture == null) {
                return null;
            }
            page.texture = VistaClient.id("skin/page/" + next++);
            Pictures.upload(page.texture, picture.pixels(), picture.width(), picture.height(), false);
        }
        return page.texture;
    }

    /** Waits a moment for a picture that is asked for the first time, so that the game's own does not flash up. */
    private static Picture picture(Page page) {
        try {
            return page.picture.get(WAIT_MILLIS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException | ExecutionException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    private static Page page(Identifier id, Key key) {
        List<Map.Entry<Identifier, Page>> kept = PAGES.entrySet().stream().filter(e -> !e.getValue().ground)
                .sorted(Comparator.comparingLong(e -> e.getValue().lastUse)).toList();
        if (kept.size() >= MOST) {
            release(kept.getFirst().getValue());
            PAGES.remove(kept.getFirst().getKey());
        }
        Page page = new Page(MenuSkin.paint(() -> {
            Picture own = MenuSkin.picture(id);
            // Pictures of a higher resolution come from resource packs with a look of their own.
            if (own == null || own.width() > 512 || own.height() > 256) {
                return null;
            }
            return new Picture(own.width() * key.scale(), own.height() * key.scale(),
                    SkinPaper.paint(own, key.colors(), key.scale()));
        }), false);
        PAGES.put(id, page);
        return page;
    }

    /** Servers draw whole menus with letters of their own in the title. Those fit only the game's picture. */
    static boolean custom(Screen screen) {
        return screen instanceof AbstractContainerScreen<?> && screen.getTitle().getString().codePoints()
                .anyMatch(c -> Character.getType(c) == Character.PRIVATE_USE);
    }
}
