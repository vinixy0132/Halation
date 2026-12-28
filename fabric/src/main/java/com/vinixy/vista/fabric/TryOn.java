package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Visuals;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Pieces of Halation Plus on the figure in the menu, for players who cannot wear them. They are gone when it closes. */
final class TryOn {
    private record Tried(Enum<?> piece, Consumer<Visuals> put) {
    }

    /** One of a kind at a time, so that a whole outfit can be tried. */
    private static final Map<Class<?>, Tried> ALL = new HashMap<>();

    private TryOn() {
    }

    static boolean any() {
        return !ALL.isEmpty();
    }

    static boolean has(Object piece) {
        return ALL.values().stream().anyMatch(t -> t.piece == piece);
    }

    /** Wears it, or only tries it on. Trying the same one again puts it back. */
    static <E extends Enum<E>> void wear(E piece, BiConsumer<Visuals, E> put) {
        boolean back = has(piece);
        ALL.remove(piece.getDeclaringClass());
        if (Plus.may(piece)) {
            put.accept(VistaClient.settings().visuals, piece);
        } else if (!back) {
            ALL.put(piece.getDeclaringClass(), new Tried(piece, v -> put.accept(v, piece)));
        }
    }

    static void clear() {
        ALL.clear();
    }

    static void keep() {
        ALL.values().forEach(t -> t.put.accept(VistaClient.settings().visuals));
        ALL.clear();
    }

    /** What the figure in the menu wears. Only the outfit is copied, not the effects. */
    static Visuals over(Visuals v) {
        if (ALL.isEmpty()) {
            return v;
        }
        Visuals all = OutfitWear.copy(v);
        ALL.values().forEach(t -> t.put.accept(all));
        return all;
    }
}
