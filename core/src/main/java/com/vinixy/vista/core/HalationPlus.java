package com.vinixy.vista.core;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The pieces only members of Halation Plus can wear. Everybody can look at them in the menu and sees them on members. The
 * server has the same list (wardrobe/plus.js) and leaves them out of the outfits of everybody else.
 */
public final class HalationPlus {
    private static final Set<Enum<?>> PIECES = Set.of(Visuals.HeadCosmetic.ECLIPSE_HALO, Visuals.HeadCosmetic.ONI_MASK,
            Visuals.HeadCosmetic.AZURE_DRAGON, Visuals.HeadCosmetic.LIQUID_BLUE, Visuals.BackCosmetic.BLADE_WINGS,
            Visuals.BackCosmetic.ASTRAL_WINGS, Visuals.Cape.EVENT_HORIZON, Visuals.Cape.SPIDER_LILY, Visuals.Suit.KINTSUGI,
            Visuals.Companion.SPIRIT_KOI, Visuals.Feet.SOUL_STEPS);

    private HalationPlus() {
    }

    public static boolean has(Object piece) {
        return piece instanceof Enum<?> e && PIECES.contains(e);
    }

    /** What is worn of it right now. */
    public static List<Enum<?>> worn(Visuals v) {
        return List.<Enum<?>>of(v.head, v.back, v.cape, v.tail, v.suit, v.companion, v.neck, v.feet).stream().filter(PIECES::contains).toList();
    }

    /** Takes off everything that belongs to it. Returns whether there was something. */
    public static boolean strip(Visuals v) {
        boolean any = !worn(v).isEmpty();
        v.head = has(v.head) ? Visuals.HeadCosmetic.NONE : v.head;
        v.back = has(v.back) ? Visuals.BackCosmetic.NONE : v.back;
        v.cape = has(v.cape) ? Visuals.Cape.NONE : v.cape;
        v.tail = has(v.tail) ? Visuals.Tail.NONE : v.tail;
        v.suit = has(v.suit) ? Visuals.Suit.NONE : v.suit;
        v.companion = has(v.companion) ? Visuals.Companion.NONE : v.companion;
        v.neck = has(v.neck) ? Visuals.Neck.NONE : v.neck;
        v.feet = has(v.feet) ? Visuals.Feet.NONE : v.feet;
        return any;
    }

    /** The names the server knows, sorted by the word that stands before them in an outfit's code. */
    static Map<String, Set<String>> words() {
        return PIECES.stream().collect(Collectors.groupingBy(e -> switch (e) {
            case Visuals.HeadCosmetic h -> "head";
            case Visuals.BackCosmetic b -> "back";
            case Visuals.Cape c -> "cape";
            case Visuals.Suit s -> "suit";
            case Visuals.Companion f -> "friend";
            case Visuals.Neck n -> "neck";
            case Visuals.Feet f -> "feet";
            default -> "tail";
        }, TreeMap::new, Collectors.mapping(Enum::name, Collectors.toSet())));
    }
}
