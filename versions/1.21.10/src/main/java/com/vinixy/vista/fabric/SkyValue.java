package com.vinixy.vista.fabric;

import java.util.function.BiFunction;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

/** What newer versions of the game call an attribute of the world. Here every one of them is worked out in a place of its own. */
public final class SkyValue<T> {
    public static final SkyValue<Integer> SKY_COLOR = new SkyValue<>((camera, part) ->
            level(camera).getSkyColor(camera.getPosition(), part));
    public static final SkyValue<Integer> FOG_COLOR = new SkyValue<>(SkyValue::fog);
    public static final SkyValue<Float> CLOUD_HEIGHT = new SkyValue<>((camera, part) ->
            level(camera).dimensionType().cloudHeight().orElse(192) + 0.33F);
    public static final SkyValue<Float> SUN_ANGLE = new SkyValue<>((camera, part) -> AirLook.day(level(camera), AirLook.Kind.SHOWN) * 360);
    public static final SkyValue<Float> MOON_ANGLE = new SkyValue<>((camera, part) -> AirLook.day(level(camera), AirLook.Kind.SHOWN) * 360 + 180);
    public static final SkyValue<Integer> CLOUD_COLOR = new SkyValue<>((camera, part) -> level(camera).getCloudColor(part));
    public static final SkyValue<Float> STAR_BRIGHTNESS = new SkyValue<>((camera, part) ->
            level(camera).getStarBrightness(part));
    public static final SkyValue<Integer> SUNRISE_SUNSET_COLOR = new SkyValue<>((camera, part) ->
            level(camera).effects().getSunriseOrSunsetColor(AirLook.day(level(camera), AirLook.Kind.SHOWN)));
    public static final SkyValue<Integer> WATER_FOG_COLOR = new SkyValue<>((camera, part) ->
            level(camera).getBiome(camera.getBlockPosition()).value().getWaterFogColor());

    private final BiFunction<Camera, Float, T> now;

    private SkyValue(BiFunction<Camera, Float, T> now) {
        this.now = now;
    }

    /** What the game shows at the place of the camera. */
    T at(Camera camera, float part) {
        return now.apply(camera, part);
    }

    private static ClientLevel level(Camera camera) {
        return (ClientLevel) camera.getEntity().level();
    }

    /** The fog of the biome, darker at night. */
    private static int fog(Camera camera, float part) {
        ClientLevel level = level(camera);
        float light = Math.clamp((float) Math.cos(AirLook.day(level, AirLook.Kind.SHOWN) * Math.TAU) * 2 + 0.5F, 0, 1);
        Vec3 color = level.effects().getBrightnessDependentFogColor(
                Vec3.fromRGB24(level.getBiome(camera.getBlockPosition()).value().getFogColor()), light);
        return ARGB.colorFromFloat(1, (float) color.x, (float) color.y, (float) color.z);
    }
}
