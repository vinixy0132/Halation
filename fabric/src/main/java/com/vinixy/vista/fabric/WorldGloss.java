package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Gloss;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/** The high quality mode: a glassy ground, reflections, sun shadows and shine, worked out from the finished picture. */
public final class WorldGloss {
    /** After this many seconds all waves are back where they started. */
    private static final int WAVES_MILLIS = 24_000;
    private static final Vector3f SUN = new Vector3f(1, 0.90F, 0.74F);
    private static final Vector3f MOON = new Vector3f(0.42F, 0.50F, 0.66F);
    private static final BlockMap MAP = new BlockMap();
    /** How wet the rain has made everything, from 0 to 1. */
    private static float wet;
    private static long lastMillis;
    /** When something that reflects the world was drawn last. */
    private static long steelMillis = -1000;
    /** The same for polished things the player wears, and which part of the view the player covers. */
    private static long wornMillis = -1000;
    private static final Vector4f body = new Vector4f();
    private static final Vector3f light = new Vector3f(0, 1, 0);
    private static float day;
    private static boolean warm;

    private WorldGloss() {
    }

    public static boolean active() {
        return VistaClient.settings().gloss.enabled && !GlossPass.broken() && !ShaderPacks.used();
    }

    /** How strongly worn things shine, from 0 to 1. */
    static float shine() {
        return active() ? (float) VistaClient.settings().gloss.shine : 0;
    }

    /** The same at a place with this much light, so that nothing gleams in the dark. */
    static float shine(int light) {
        float sky = LightCoordsUtil.sky(light) / 15F * Math.max(0.12F, day);
        float lamp = LightCoordsUtil.block(light) / 15F * 0.7F;
        return shine() * Math.max(sky, lamp);
    }

    /** Where the strongest light in the sky comes from. */
    static Vector3fc light() {
        return light;
    }

    /** Before water and glass are drawn, which hide how far away everything behind them is. */
    public static void beforeWater() {
        if (active()) {
            GlossPass.keepDepth();
        }
    }

    /** Over the finished world, but below everything in front of it. */
    static void draw() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || !active()) {
            MAP.close();
            GlossPass.close();
            return;
        }
        long now = Util.getMillis();
        float seconds = Math.clamp((now - lastMillis) / 1000F, 0, 0.1F);
        lastMillis = now;
        Camera camera = minecraft.gameRenderer.mainCamera();
        if (camera.getFluidInCamera() != FogType.NONE) {
            mirror(now);
            return;
        }
        float part = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 place = camera.position();
        MAP.update(level, place, seconds);

        EnvironmentAttributeProbe probe = camera.attributeProbe();
        float rain = AirLook.rain(level, level.getRainLevel(part));
        boolean raining = level.getBiome(camera.blockPosition()).value().getPrecipitationAt(camera.blockPosition(),
                level.getSeaLevel()) == Biome.Precipitation.RAIN;
        float wanted = raining ? rain : 0;
        wet += Math.clamp(wanted - wet, -seconds / 20, seconds / 5);
        sky(probe, part, rain);
        Vector3f above = color(probe.getValue(EnvironmentAttributes.SKY_COLOR, part));
        Vector3f edge = color(SkyPainter.fog(probe.getValue(EnvironmentAttributes.FOG_COLOR, part)));
        Vector3f shining = new Vector3f(warm ? SUN : MOON).mul(warm ? day : day * 0.4F);

        Gloss g = VistaClient.settings().gloss;
        Matrix4f more = new Matrix4f();
        more.m00(light.x).m01(light.y).m02(light.z).m03(day);
        more.m10(shining.x).m11(shining.y).m12(shining.z).m13(now % WAVES_MILLIS / 1000F);
        more.m20(edge.x).m21(edge.y).m22(edge.z).m23(wet);
        more.m30(above.x).m31(above.y).m32(above.z).m33((float) g.shadows);
        float clouds = probe.getValue(EnvironmentAttributes.CLOUD_HEIGHT, part) - (float) place.y;
        GlossPass.draw(MAP.view(), new Vector4f((float) g.ground, (float) g.reflections, (float) g.shine, clouds),
                new Vector3f(wrapped(place.x, 128), wrapped(place.y, 64), wrapped(place.z, 128)), more);
        mirror(now);
    }

    /** How strongly steel reflects the world, from 0 to 1. Asking for it makes the next pictures include it. */
    static float mirrored() {
        steelMillis = Util.getMillis();
        return active() && GlossPass.mirrored() ? (float) VistaClient.settings().gloss.reflections : 0;
    }

    /** The same for what the player wears. covered: left, bottom, right and top of the player, one block in front of the eye. */
    static float worn(Vector4f covered) {
        wornMillis = Util.getMillis();
        body.set(covered);
        return active() && GlossPass.worn() ? (float) VistaClient.settings().gloss.reflections : 0;
    }

    private static void mirror(long now) {
        boolean wearing = now - wornMillis < 1000;
        if (wearing || now - steelMillis < 1000) {
            GlossPass.mirror();
        }
        if (wearing) {
            GlossPass.worn(body);
        }
    }

    /** Finds the brightest thing in the sky and how much light it gives. */
    private static void sky(EnvironmentAttributeProbe probe, float part, float rain) {
        double sun = Math.toRadians(probe.getValue(EnvironmentAttributes.SUN_ANGLE, part));
        double moon = Math.toRadians(probe.getValue(EnvironmentAttributes.MOON_ANGLE, part));
        boolean up = Math.cos(sun) > -0.02;
        double angle = up ? sun : moon;
        float high = SkyTones.smooth(-0.02F, 0.22F, (float) Math.cos(angle));
        day = high * (up ? 1 : 0.4F) * (1 - 0.85F * rain);
        Vector3f painted = SkyPainter.body();
        if (painted == null) {
            light.set(-Math.sin(angle), Math.max(0.05, Math.cos(angle)), 0);
            warm = up;
        } else {
            light.set(painted);
            warm = SkyPainter.sunny();
        }
        light.normalize();
    }

    private static Vector3f color(Object value) {
        return value instanceof Integer packed ? SkyTones.color(packed) : new Vector3f((Vector3fc) value);
    }

    private static float wrapped(double at, int size) {
        return (float) (at - Math.floor(at / size) * size);
    }
}
