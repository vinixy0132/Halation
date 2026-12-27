package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldTheme;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Util;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Repaints sky, land, water and light in the colours of the theme. */
public final class WorldLook {
    private static long lastMillis;

    private WorldLook() {
    }

    static void register() {
        LevelRenderEvents.END_MAIN.register(context -> finish(context.gameRenderer(), context.levelState().cloudHeight));
    }

    /** Over the finished world, before outlines and the hand. */
    public static void finish(GameRenderer renderer, float cloudHeight) {
        WorldGloss.draw();
        SkyPainter.dissolve(renderer, cloudHeight);
    }

    /** Once per frame, when the camera has moved and before anything is drawn. */
    public static void frame(GameRenderer renderer, DeltaTracker time) {
        long now = Util.getMillis();
        // The game changes its clock while it starts, so time may seem to run backwards once.
        float seconds = Math.clamp((now - lastMillis) / 1000F, 0, 0.1F);
        lastMillis = now;
        Visuals v = VistaClient.settings().visuals;
        ClientLevel level = Minecraft.getInstance().level;
        Camera camera = renderer.mainCamera();
        SkyPainter.update(level, camera, time.getGameTimeDeltaPartialTick(false), seconds);
        WorldLand.update(level, v.themeLand ? v.theme : WorldTheme.VANILLA);
        WorldLight.update(level, v.themeLight ? v.theme : WorldTheme.VANILLA, seconds);
        String mood = level == null ? null : mood(v);
        if (mood != null) {
            // First, so that the game's own effects still have the last word.
            renderer.getRequestedPostEffects().addFirst(VistaClient.id(mood));
        }
    }

    /** The effect over the finished world, or null. Themes have a glow of their own. */
    private static String mood(Visuals v) {
        if (v.themeGrade && v.theme != WorldTheme.VANILLA) {
            return "mood_" + v.theme.name().toLowerCase(Locale.ROOT);
        }
        return WorldGloss.active() && VistaClient.settings().gloss.glow ? "gloss" : null;
    }

    /** Replaces colours the game asks for at the place of the camera. */
    public static Object replace(EnvironmentAttribute<?> attribute, Object original) {
        if (attribute == EnvironmentAttributes.WATER_FOG_COLOR && original instanceof Vector3fc fog) {
            return WorldLand.waterFog(fog);
        }
        return SkyPainter.replace(attribute, original);
    }

    /** Whether a boss fills the world with fog, which must hide the sky as well. */
    static boolean bossFog() {
        return Minecraft.getInstance().gui.hud.getBossOverlay().shouldCreateWorldFog();
    }

    static Vector3f white() {
        return new Vector3f(1, 1, 1);
    }
}
