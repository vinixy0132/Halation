package com.vinixy.vista.fabric;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.SheetGlyphInfo;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WinScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookSignScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * Writes the game's menus in the client's own letters. Only characters the font has are exchanged, everything else, such
 * as symbols of servers and resource packs, stays as it is. It works only while a menu is being laid out or drawn, so
 * chat, signs, books, the scoreboard and names in the world never change.
 */
public final class SkinFont {
    private static final ResourceLocation OWN = VistaClient.id("skin");
    private static final int END = 0x2266;
    /** First and last characters the font has. */
    private static final int[] RANGES = {0x20, 0x7E, 0xA1, 0x123, 0x126, 0x131, 0x134, 0x137, 0x139, 0x13E, 0x141, 0x148,
        0x14A, 0x17E, 0x218, 0x21B, 0x1E80, 0x1E85, 0x1E9E, 0x1E9E, 0x2013, 0x2014, 0x2018, 0x201A, 0x201C, 0x201E,
        0x2020, 0x2022, 0x2026, 0x2026, 0x2030, 0x2030, 0x2039, 0x203A, 0x20AC, 0x20AC, 0x2122, 0x2122, 0x2212, 0x2212};
    /** Writing on nearly every screen. A language the font does not have shows here. */
    private static final List<String> SAMPLES = List.of("menu.singleplayer", "menu.options", "gui.done", "options.video");

    private static final Letter[] LETTERS = new Letter[END];
    private static Mixed mixed;
    private static Font font;
    private static boolean inside;
    private static Language language;
    private static boolean readable;

    static {
        for (int i = 0; i < RANGES.length; i += 2) {
            for (int c = RANGES[i]; c <= RANGES[i + 1]; c++) {
                LETTERS[c] = new Letter(null);
            }
        }
    }

    private SkinFont() {
    }

    /** A letter whose shadow is closer than the usual one, which would smear these thinner lines. */
    private record Letter(GlyphInfo own) implements GlyphInfo {
        @Override
        public float getAdvance() {
            return own.getAdvance();
        }

        @Override
        public float getBoldOffset() {
            return 0.5f;
        }

        @Override
        public float getShadowOffset() {
            return 0.5f;
        }

        @Override
        public BakedGlyph bake(Function<SheetGlyphInfo, BakedGlyph> how) {
            return own.bake(how);
        }
    }

    /** The game's letters with the client's own among them. */
    private static final class Mixed extends FontSet implements Function<ResourceLocation, FontSet> {
        private final Function<ResourceLocation, FontSet> game;

        Mixed(Function<ResourceLocation, FontSet> game) {
            super(Minecraft.getInstance().getTextureManager(), Style.DEFAULT_FONT);
            this.game = game;
        }

        @Override
        public FontSet apply(ResourceLocation name) {
            return name.equals(Style.DEFAULT_FONT) ? this : game.apply(name);
        }

        private FontSet usual() {
            return game.apply(Style.DEFAULT_FONT);
        }

        private static boolean has(int character) {
            return character < END && LETTERS[character] != null;
        }

        @Override
        public GlyphInfo getGlyphInfo(int character, boolean filter) {
            if (!has(character)) {
                return usual().getGlyphInfo(character, filter);
            }
            GlyphInfo glyph = game.apply(OWN).getGlyphInfo(character, filter);
            if (LETTERS[character].own != glyph) {
                LETTERS[character] = new Letter(glyph);
            }
            return LETTERS[character];
        }

        @Override
        public BakedGlyph getGlyph(int character) {
            return (has(character) ? game.apply(OWN) : usual()).getGlyph(character);
        }

        @Override
        public BakedGlyph getRandomGlyph(GlyphInfo like) {
            return usual().getRandomGlyph(like);
        }

        @Override
        public BakedGlyph whiteGlyph() {
            return usual().whiteGlyph();
        }
    }

    private static boolean fits(Screen screen) {
        return screen != null && usable() && !(screen instanceof ChatScreen || screen instanceof BookViewScreen
                || screen instanceof BookEditScreen || screen instanceof BookSignScreen
                || screen instanceof AbstractSignEditScreen || screen instanceof WinScreen) && !SkinPages.custom(screen);
    }

    private static boolean usable() {
        if (!MenuSkin.on() || !VistaClient.settings().visuals.themeFont
                || Minecraft.getInstance().options.forceUnicodeFont().get()) {
            return false;
        }
        if (language != Language.getInstance()) {
            language = Language.getInstance();
            readable = SAMPLES.stream().flatMapToInt(key -> language.getOrDefault(key).codePoints())
                    .allMatch(c -> c < END && LETTERS[c] != null);
        }
        return readable;
    }

    /** Runs a part of the game that lays out or draws a menu. */
    public static void in(Screen screen, Runnable work) {
        within(fits(screen), work);
    }

    /** The same for messages that are not part of a menu. */
    static void in(Runnable work) {
        within(usable(), work);
    }

    /** Runs a part that has to keep the game's letters even inside a menu. */
    public static void out(Runnable work) {
        within(false, work);
    }

    private static void within(boolean now, Runnable work) {
        boolean before = inside;
        inside = now;
        try {
            work.run();
        } finally {
            inside = before;
        }
    }

    private static Mixed mix(Function<ResourceLocation, FontSet> game) {
        if (game instanceof Mixed done) {
            return done;
        }
        if (mixed == null || mixed.game != game) {
            mixed = new Mixed(game);
        }
        return mixed;
    }

    /** The letters to measure and lay out with. */
    public static FontSet letters(Function<ResourceLocation, FontSet> game, ResourceLocation name, FontSet own) {
        return inside && name.equals(Style.DEFAULT_FONT) ? mix(game) : own;
    }

    /** Writing is laid out after a menu is drawn, so it has to take the right letters with it. */
    public static Font carry(Font used) {
        if (!inside || used != Minecraft.getInstance().font) {
            return used;
        }
        if (font == null) {
            font = new Font(mix(((Letters) used).vista$provider()), false);
        }
        return font;
    }

    /** Gives access to where a font takes its letters from. */
    public interface Letters {
        Function<ResourceLocation, FontSet> vista$provider();
    }
}
