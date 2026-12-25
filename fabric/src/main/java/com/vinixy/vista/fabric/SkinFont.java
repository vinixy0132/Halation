package com.vinixy.vista.fabric;

import com.mojang.blaze3d.font.GlyphInfo;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WinScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookSignScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.util.RandomSource;

/**
 * Writes the game's menus in the client's own letters. Only characters the font has are exchanged, everything else, such
 * as symbols of servers and resource packs, stays as it is. It works only while a menu is being laid out or drawn, so
 * chat, signs, books, the scoreboard and names in the world never change.
 */
public final class SkinFont {
    private static final FontDescription OWN = new FontDescription.Resource(VistaClient.id("skin"));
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
                LETTERS[c] = new Letter(null, null);
            }
        }
    }

    private SkinFont() {
    }

    /** A letter whose shadow is closer than the usual one, which would smear these thinner lines. */
    private record Letter(BakedGlyph glyph, GlyphInfo info) implements BakedGlyph {
        private static Letter of(BakedGlyph glyph) {
            GlyphInfo own = glyph.info();
            return new Letter(glyph, new GlyphInfo() {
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
            });
        }

        @Override
        public TextRenderable.Styled createGlyph(float x, float y, int color, int shadow, Style style, float bold,
                                                 float shadowOffset) {
            return glyph.createGlyph(x, y, color, shadow, style, bold, shadowOffset);
        }
    }

    /** The game's letters with the client's own among them. */
    private record Mixed(Font.Provider game) implements Font.Provider, GlyphSource {
        @Override
        public GlyphSource glyphs(FontDescription description) {
            return description.equals(FontDescription.DEFAULT) ? this : game.glyphs(description);
        }

        @Override
        public EffectGlyph effect() {
            return game.effect();
        }

        @Override
        public BakedGlyph getGlyph(int character) {
            if (character >= END || LETTERS[character] == null) {
                return game.glyphs(FontDescription.DEFAULT).getGlyph(character);
            }
            BakedGlyph glyph = game.glyphs(OWN).getGlyph(character);
            if (LETTERS[character].glyph != glyph) {
                LETTERS[character] = Letter.of(glyph);
            }
            return LETTERS[character];
        }

        @Override
        public BakedGlyph getRandomGlyph(RandomSource random, int width) {
            return game.glyphs(FontDescription.DEFAULT).getRandomGlyph(random, width);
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

    private static Mixed mix(Font.Provider game) {
        if (game instanceof Mixed done) {
            return done;
        }
        if (mixed == null || mixed.game != game) {
            mixed = new Mixed(game);
        }
        return mixed;
    }

    /** The letters to measure and lay out with. */
    public static GlyphSource letters(Font.Provider game, FontDescription description, GlyphSource own) {
        if (!inside || !description.equals(FontDescription.DEFAULT)) {
            return own;
        }
        return mix(game);
    }

    /** Writing is laid out after a menu is drawn, so it has to take the right letters with it. */
    public static Font carry(Font used) {
        if (!inside || used != Minecraft.getInstance().font) {
            return used;
        }
        if (font == null) {
            font = new Font(mix(((Letters) used).vista$provider()));
        }
        return font;
    }

    /** Gives access to where a font takes its letters from. */
    public interface Letters {
        Font.Provider vista$provider();
    }
}
