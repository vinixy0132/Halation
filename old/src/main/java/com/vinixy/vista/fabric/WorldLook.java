package com.vinixy.vista.fabric;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldTheme;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.util.Util;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.joml.Vector3f;

/** Repaints sky, land, water and light in the colours of the theme. */
public final class WorldLook {
    private static long lastMillis;

    private WorldLook() {
    }

    static void register() {
        WorldRenderEvents.END_MAIN.register(context ->
                SkyPainter.dissolve(context.gameRenderer(), cloudHeight(context.gameRenderer())));
    }

    private static float cloudHeight(GameRenderer renderer) {
        return renderer.getMainCamera().attributeProbe().getValue(EnvironmentAttributes.CLOUD_HEIGHT,
                Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }

    /** Once per frame, when the camera has moved and before anything is drawn. */
    public static void frame(GameRenderer renderer, DeltaTracker time) {
        long now = Util.getMillis();
        // The game changes its clock while it starts, so time may seem to run backwards once.
        float seconds = Math.clamp((now - lastMillis) / 1000F, 0, 0.1F);
        lastMillis = now;
        Visuals v = VistaClient.settings().visuals;
        ClientLevel level = Minecraft.getInstance().level;
        Camera camera = renderer.getMainCamera();
        SkyPainter.update(level, camera, time.getGameTimeDeltaPartialTick(false), seconds);
        WorldLand.update(level, v.themeLand ? v.theme : WorldTheme.VANILLA);
        WorldLight.update(level, v.themeLight ? v.theme : WorldTheme.VANILLA, seconds);
    }

    /** The mood of the theme, over the finished world. */
    public static void mood(CrossFrameResourcePool memory) {
        Visuals v = VistaClient.settings().visuals;
        if (!v.themeGrade || v.theme == WorldTheme.VANILLA) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        PostChain chain = minecraft.getShaderManager().getPostChain(
                VistaClient.id("mood_" + v.theme.name().toLowerCase(Locale.ROOT)), LevelTargetBundle.MAIN_TARGETS);
        if (chain != null) {
            chain.process(minecraft.getMainRenderTarget(), memory);
        }
    }

    /** Replaces colours the game asks for at the place of the camera. */
    public static Object replace(EnvironmentAttribute<?> attribute, Object original) {
        if (attribute == EnvironmentAttributes.WATER_FOG_COLOR && original instanceof Integer fog) {
            return SkyPainter.packed(WorldLand.waterFog(SkyTones.color(fog)), 1);
        }
        return SkyPainter.replace(attribute, original);
    }

    /** Whether a boss fills the world with fog, which must hide the sky as well. */
    static boolean bossFog() {
        return Minecraft.getInstance().gui.getBossOverlay().shouldCreateWorldFog();
    }

    static Vector3f white() {
        return new Vector3f(1, 1, 1);
    }
}
