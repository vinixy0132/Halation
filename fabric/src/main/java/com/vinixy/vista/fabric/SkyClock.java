package com.vinixy.vista.fabric;

import net.minecraft.core.Holder;
import net.minecraft.world.clock.ClockInstance;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.clock.WorldClock;

/** Tells the sky the chosen time instead of the real one. */
public record SkyClock(ClockManager real, AirLook.Kind kind) implements ClockManager {
    @Override
    public ClockInstance getInstance(Holder<WorldClock> clock) {
        return new Shifted(real.getInstance(clock), kind);
    }

    private record Shifted(ClockInstance real, AirLook.Kind kind) implements ClockInstance {
        @Override
        public long totalTicks() {
            return AirLook.time(real.totalTicks(), kind);
        }

        @Override
        public float partialTick() {
            return real.partialTick();
        }

        @Override
        public float rate() {
            return real.rate();
        }

        @Override
        public boolean isPaused() {
            return real.isPaused();
        }
    }
}
