package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Daytime;
import com.vinixy.vista.core.Feel;
import com.vinixy.vista.core.Weather;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.WeatherAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** The time of day and the weather in your own sky. The game itself still knows the real ones. */
public final class AirLook {
    private static final Daytime.Clock CLOCK = new Daytime.Clock();
    private static final Weather.Fade FADE = new Weather.Fade();
    private static final double TICK = 0.05;

    /** What an attribute of the world is for. */
    public enum Kind {
        /** Colours and the places of sun, moon and stars. */
        SHOWN,
        /** Lights the ground, which must not get brighter than it is. */
        LAND,
        /** Something mobs, beds or music go by. */
        REAL;

        public static Kind of(EnvironmentAttribute<?> attribute) {
            if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR || attribute == EnvironmentAttributes.SKY_LIGHT_FACTOR) {
                return LAND;
            }
            var name = BuiltInRegistries.ENVIRONMENT_ATTRIBUTE.getKey(attribute);
            return name != null && name.getPath().startsWith("visual/") ? SHOWN : REAL;
        }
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
            CLOCK.advance(level.getOverworldClockTime(), f.daytime.ticks(f.hour), TICK);
            FADE.advance(f.weather, TICK);
        }
    }

    private static boolean sky(Level level) {
        return level instanceof ClientLevel && level.canHaveWeather();
    }

    public static boolean changes(Level level) {
        return sky(level);
    }

    public static long time(long real, Kind kind) {
        return kind == Kind.REAL ? real : CLOCK.time(real, kind == Kind.LAND);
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

    /** The weather that colours the sky. */
    public record Air(WeatherAttributes.WeatherAccess real, Kind kind) implements WeatherAttributes.WeatherAccess {
        @Override
        public float rainLevel() {
            float now = real.rainLevel();
            float shown = FADE.rain(now);
            return kind == Kind.REAL ? now : kind == Kind.LAND ? Math.max(now, shown) : shown;
        }

        @Override
        public float thunderLevel() {
            float now = real.thunderLevel();
            float shown = FADE.thunder(now);
            return kind == Kind.REAL ? now : kind == Kind.LAND ? Math.max(now, shown) : shown;
        }
    }
}
