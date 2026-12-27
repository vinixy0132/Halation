package com.vinixy.vista.fabric;

import net.minecraft.core.Holder;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.clock.WorldClock;

/** Tells the sky the chosen time instead of the real one. */
public record SkyClock(ClockManager real, AirLook.Kind kind) implements ClockManager {
    @Override
    public long getTotalTicks(Holder<WorldClock> clock) {
        return AirLook.time(real.getTotalTicks(clock), kind);
    }
}
