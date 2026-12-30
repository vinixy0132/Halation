package com.vinixy.vista.core;

import java.util.Locale;
import java.util.StringJoiner;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * An outfit in a few words, for others who want to see it. By name and not by number, so that two versions of the mod
 * understand each other as far as both know a piece.
 */
public final class OutfitCode {
    static final int LONGEST = 240;
    private static final Pattern WORDS = Pattern.compile("([a-z]+(=[A-Za-z0-9_]+)?( [a-z]+(=[A-Za-z0-9_]+)?)*)?");

    private OutfitCode() {
    }

    /** Whether this could be an outfit at all. */
    static boolean fits(String words) {
        return words.length() <= LONGEST && WORDS.matcher(words).matches();
    }

    /** Empty for someone who wears nothing. A picture of one's own stays at home: nobody else gets to see it. */
    public static String write(Visuals v) {
        StringJoiner out = new StringJoiner(" ");
        put(out, "head", v.head);
        put(out, "back", v.back);
        if (v.cape != Visuals.Cape.MY_PICTURE) {
            put(out, "cape", v.cape);
        }
        put(out, "tail", v.tail);
        put(out, "suit", v.suit);
        put(out, "friend", v.companion);
        put(out, "neck", v.neck);
        put(out, "feet", v.feet);
        if (out.length() == 0) {
            return "";
        }
        if (v.rainbow) {
            out.add("rainbow");
        } else if (!v.ownColors) {
            out.add(String.format(Locale.ROOT, "color=%06x", v.cosmeticColor & 0xFFFFFF));
        }
        if (!v.wavyCape) {
            out.add("still");
        }
        return out.toString();
    }

    private static void put(StringJoiner out, String kind, Enum<?> piece) {
        if (piece.ordinal() > 0) {
            out.add(kind + "=" + piece.name());
        }
    }

    /** Pieces this version does not know are left out. */
    public static Visuals read(String words) {
        Visuals v = new Visuals();
        if (!fits(words)) {
            return v;
        }
        for (String word : words.split(" ")) {
            String value = word.substring(word.indexOf('=') + 1);
            switch (word.split("=")[0]) {
                case "head" -> piece(Visuals.HeadCosmetic.class, value, e -> v.head = e);
                case "back" -> piece(Visuals.BackCosmetic.class, value, e -> v.back = e);
                case "cape" -> piece(Visuals.Cape.class, value, e -> v.cape = e == Visuals.Cape.MY_PICTURE ? Visuals.Cape.NONE : e);
                case "tail" -> piece(Visuals.Tail.class, value, e -> v.tail = e);
                case "suit" -> piece(Visuals.Suit.class, value, e -> v.suit = e);
                case "friend" -> piece(Visuals.Companion.class, value, e -> v.companion = e);
                case "neck" -> piece(Visuals.Neck.class, value, e -> v.neck = e);
                case "feet" -> piece(Visuals.Feet.class, value, e -> v.feet = e);
                case "rainbow" -> v.rainbow = true;
                case "still" -> v.wavyCape = false;
                case "color" -> {
                    if (value.matches("[0-9a-f]{6}")) {
                        v.ownColors = false;
                        v.cosmeticColor = 0xFF000000 | Integer.parseInt(value, 16);
                    }
                }
                default -> {
                    // From a newer version.
                }
            }
        }
        return v;
    }

    private static <E extends Enum<E>> void piece(Class<E> kind, String name, Consumer<E> put) {
        for (E e : kind.getEnumConstants()) {
            if (e.name().equals(name)) {
                put.accept(e);
            }
        }
    }
}
