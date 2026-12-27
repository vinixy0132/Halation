package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Daytime;
import com.vinixy.vista.core.Feel;
import com.vinixy.vista.core.Weather;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** The time of day and the weather in your own sky. The game itself still knows the real ones. */
public final class AirLook {
    private static final Daytime.Clock CLOCK = new Daytime.Clock();
    private static final Weather.Fade FADE = new Weather.Fade();
    private static final double TICK = 0.05;

    /** Who asks for time and weather. */
    public enum Kind {
        /** Colours and the places of sun, moon and stars. */
        SHOWN,
        /** Lights the ground, which must not get brighter than it is. */
        LAND
    }

    private AirLook() {
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(AirLook::tick);
    }

    private static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level != null) {
            Feel f = VistaClient.settings().feel;
            CLOCK.advance(level.getDayTime(), f.daytime.ticks(f.hour), TICK);
            FADE.advance(f.weather, TICK);
        }
    }

    private static boolean sky(Level level) {
        return level instanceof ClientLevel && level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling();
    }

    /** How far the day has gone, from 0 to 1 beginning at noon. */
    public static float day(ClientLevel level, Kind kind) {
        return level.dimensionType().timeOfDay(time(level, kind));
    }

    public static long time(ClientLevel level, Kind kind) {
        long real = level.getDayTime();
        return sky(level) ? CLOCK.time(real, kind == Kind.LAND) : real;
    }

    /** Rain and thunder for the light on the ground. */
    public static float worse(Level level, float real, boolean thunder) {
        return Math.max(real, thunder ? thunder(level, real) : rain(level, real));
    }

    public static float rain(Level level, float real) {
        return sky(level) ? FADE.rain(real) : real;
    }

    public static float thunder(Level level, float real) {
        return sky(level) ? FADE.thunder(real) : real;
    }

    /** What comes down where the player looks. Chosen weather is the same in every biome. */
    public static Biome.Precipitation falls(Level level, Biome.Precipitation real) {
        Weather w = VistaClient.settings().feel.weather;
        if (!sky(level) || w == Weather.AS_IT_IS || w == Weather.CLEAR) {
            return real;
        }
        return w == Weather.SNOW ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN;
    }
}
