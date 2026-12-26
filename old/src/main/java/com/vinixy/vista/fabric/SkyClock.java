package com.vinixy.vista.fabric;

import java.util.function.LongSupplier;

/** Tells the sky the chosen time instead of the real one. */
public record SkyClock(LongSupplier real, AirLook.Kind kind) implements LongSupplier {
    @Override
    public long getAsLong() {
        return AirLook.time(real.getAsLong(), kind);
    }
}
