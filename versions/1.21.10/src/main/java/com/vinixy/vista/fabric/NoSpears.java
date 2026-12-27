package com.vinixy.vista.fabric;

import java.util.Arrays;

/** Spears came with 1.21.11, so the menu does not offer anything for them here. */
final class NoSpears {
    private NoSpears() {
    }

    static <E extends Enum<E>> E[] in(E[] all) {
        return Arrays.stream(all).filter(e -> !e.name().equals("SPEAR")).toArray(n -> Arrays.copyOf(all, n));
    }
}
