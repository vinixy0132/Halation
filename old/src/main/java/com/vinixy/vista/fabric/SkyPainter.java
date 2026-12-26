package com.vinixy.vista.fabric;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.vinixy.vista.core.Look;
import com.vinixy.vista.core.SkyArt;
import com.vinixy.vista.core.SkyPreset;
import java.util.Locale;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.slf4j.LoggerFactory;

/** Paints the chosen sky over the game's and gives its colours to fog and clouds. A new sky fades in. */
public final class SkyPainter {
    private static final float FADE_SECONDS = 0.7F;
    /** After this many seconds all clouds are back where they started. */
    private static final long LOOP_MILLIS = 10_000_000;
    private static final long TURN_MILLIS = 900_000;
    private static final String[] PARTS = {"dome", "lights", "front"};
    private static final RenderPipeline[] SKY = pipelines();
    private static final RenderPipeline SHOWN = wholeScreen("sky_shown", Identifier.withDefaultNamespace("core/screenquad"))
            .withSampler("Sampler0").withSampler("Sampler1").build();
    private static final RenderPipeline FAR_LAND = wholeScreen("far_land", VistaClient.id("core/far_land"))
            .withSampler("Sampler0").withSampler("Sampler1").build();

    private record Textures(NativeImage[] art, NativeImage[] clouds) {
    }

    private static CompletableFuture<Textures> painting;
    private static SkyTexture art;
    private static SkyTexture clouds;
    private static CompletableFuture<SkyModel.Draft> building;
    private static SkyModel current;
    private static SkyModel previous;
    /** How much of the current sky has replaced the previous one. */
    private static float arrived;
    /** How much of the game's own sky is painted over. */
    private static float shown;
    private static boolean broken;
    private static ClientLevel world;

    private static final Vector3f fog = new Vector3f();
    private static final Vector3f cloudTint = new Vector3f();
    /** What the time of day and the weather leave of the sky's colours. */
    private static final Vector3f daylight = new Vector3f(1, 1, 1);
    private static float day = 1;
    private static float rain;
    private static float thick;
    /** How far the horizon sinks when the camera is high above the sea, so that no empty band opens below it. */
    private static float drop;
    /** This frame's sky without anything else, as large as the screen. */
    private static RenderTarget painted;
    private static boolean drawn;
    private static boolean readingOriginal;
    /** The field of view of this frame, in degrees. */
    private static float lens = 70;

    private SkyPainter() {
    }

    /** Whether a sky other than the game's is chosen. */
    public static boolean active() {
        return VistaClient.settings().visuals.sky != SkyPreset.VANILLA;
    }

    /** Once per frame, before anything is drawn. */
    static void update(ClientLevel level, Camera camera, float partialTick, float seconds) {
        drawn = false;
        boolean wanted = active() && !broken && level != null
                && level.dimensionType().skybox() == DimensionType.Skybox.OVERWORLD;
        if (wanted) {
            prepare(VistaClient.settings().visuals.look());
        }
        wanted &= current != null && art != null;
        if (level != world) {
            world = level;
            shown = wanted ? 1 : 0;
        }
        shown = Math.clamp(shown + (wanted ? 1 : -1) * seconds / FADE_SECONDS, 0, 1);
        arrived = Math.min(1, arrived + seconds / FADE_SECONDS);
        if (previous != null && arrived == 1) {
            previous.close();
            previous = null;
        }
        if (shown == 0 || level == null) {
            if (current != null && !active()) {
                current.close();
                current = null;
                if (painted != null) {
                    painted.destroyBuffers();
                    painted = null;
                }
            }
            return;
        }
        readWeather(level, camera, partialTick);
        SkyTones tones = current.tones;
        float follow = shown < 0.1F ? 1 : 1 - (float) Math.exp(-seconds * 6);
        fog.lerp(tones.fog(), follow);
        cloudTint.lerp(tones.clouds(), follow);
        float level0 = tones.nightLevel();
        Vector3f night = new Vector3f(level0 * 0.86F, level0 * 0.94F, Math.min(1, level0 * 1.3F));
        night.lerp(new Vector3f(1, 1, 1), day);
        daylight.lerp(night.mul(1 - 0.3F * rain, 1 - 0.27F * rain, 1 - 0.2F * rain), follow);
    }

    private static void readWeather(ClientLevel level, Camera camera, float partialTick) {
        readingOriginal = true;
        int sky = camera.attributeProbe().getValue(EnvironmentAttributes.SKY_COLOR, partialTick);
        readingOriginal = false;
        // Lightning and bad weather change the game's sky colour too, so they show here as well.
        day = Math.min(1, SkyTones.brightness(SkyTones.color(sky)) / 0.6F);
        rain = Math.min(1, AirLook.rain(level, level.getRainLevel(partialTick))
                + 0.5F * AirLook.thunder(level, level.getThunderLevel(partialTick)));
        float far = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
        drop = 0.6F * Math.clamp((float) (camera.position().y - level.getSeaLevel()) / far, 0, 0.36F);
        thick = camera.getFluidInCamera() == FogType.WATER || WorldLook.bossFog() ? 1 : 0;
    }

    /** Starts whatever is missing for a sky in the background and takes over what has been finished. */
    private static void prepare(Look look) {
        if (art == null) {
            if (painting == null) {
                painting = CompletableFuture.supplyAsync(() -> new Textures(SkyTexture.art(), SkyTexture.clouds()),
                        Util.backgroundExecutor());
            } else if (painting.isDone()) {
                Textures done = finished(painting);
                if (done != null) {
                    art = SkyTexture.upload(done.art, false);
                    clouds = SkyTexture.upload(done.clouds, true);
                }
            }
        }
        if (building != null && building.isDone()) {
            SkyModel.Draft draft = finished(building);
            building = null;
            if (draft != null) {
                if (previous != null) {
                    previous.close();
                }
                previous = current;
                try (draft) {
                    current = new SkyModel(draft);
                }
                arrived = previous == null ? 1 : 0;
            }
        }
        if (building == null && !broken && (current == null || !current.look.equals(look))) {
            building = CompletableFuture.supplyAsync(() -> SkyModel.Draft.of(look), Util.backgroundExecutor());
        }
    }

    private static <T> T finished(CompletableFuture<T> work) {
        try {
            return work.join();
        } catch (RuntimeException e) {
            fail(e);
            return null;
        }
    }

    private static void fail(Exception reason) {
        broken = true;
        LoggerFactory.getLogger("Vista").error("Could not paint the sky, keeping the game's own", reason);
    }

    /** Replaces the colours that belong to the sky. Distances and light levels are never touched. */
    static Object replace(EnvironmentAttribute<?> attribute, Object original) {
        if (shown == 0 || readingOriginal) {
            return original;
        }
        if (attribute == EnvironmentAttributes.SKY_COLOR && original instanceof Integer sky) {
            return packed(SkyTones.mix(SkyTones.color(sky), current.tones.top().mul(daylight, new Vector3f()), shown), 1);
        }
        if (attribute == EnvironmentAttributes.CLOUD_COLOR && original instanceof Integer cloud) {
            Vector3f lit = SkyTones.color(cloud);
            Vector3f tinted = lit.mul(cloudTint, new Vector3f());
            // Clouds stay visible against a painted sky that is brighter than the game's night.
            tinted.lerp(cloudTint.mul(daylight, new Vector3f()), 0.35F);
            lit.lerp(tinted, shown);
            // Block clouds are shaded grey from below. Letting the painted sky shine through keeps them from looking muddy.
            return packed(lit, ARGB.alphaFloat(cloud) * (1 - 0.45F * shown));
        }
        if (attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR && original instanceof Integer glow) {
            return ARGB.color(Math.round(ARGB.alpha(glow) * (1 - shown)), glow);
        }
        if (attribute == EnvironmentAttributes.STAR_BRIGHTNESS && original instanceof Float stars) {
            return current.look.stars() > 0.2 ? stars * (1 - shown) : stars;
        }
        return original;
    }

    /** The colour far land fades into. It is the painted horizon's, so that both meet without a seam. */
    public static int fog(int original) {
        return shown == 0 ? original
                : packed(SkyTones.mix(SkyTones.color(original), fog.mul(daylight, new Vector3f()), shown), 1);
    }

    static int packed(Vector3fc color, float alpha) {
        return ARGB.colorFromFloat(alpha, Math.clamp(color.x(), 0, 1), Math.clamp(color.y(), 0, 1),
                Math.clamp(color.z(), 0, 1));
    }

    /** Remembers the field of view the world is drawn with. */
    public static float seen(float fov) {
        lens = fov;
        return fov;
    }

    /** The way to the painted sun or moon, or null while the game's own are to be seen. */
    static Vector3f body() {
        return shown > 0.5F && current.look.body() != Look.Body.NONE ? new Vector3f(current.tones.toBody()) : null;
    }

    /** Whether the painted sky has a sun and not a moon. */
    static boolean sunny() {
        return shown > 0.5F && current.tones.sun() > 0;
    }

    /** How visible the game's own sun and moon are. */
    public static float bodies() {
        return shown > 0 && (current.look.body() != Look.Body.NONE || current.look.stars() > 0.5) ? 1 - shown : 1;
    }

    /** Paints the sky into a picture of its own. It is needed twice, so painting it on the spot would cost twice as much. */
    public static void paint() {
        if (shown == 0) {
            return;
        }
        RenderTarget screen = Minecraft.getInstance().getMainRenderTarget();
        if (painted == null) {
            painted = new TextureTarget("Vista sky", screen.width, screen.height, false);
        } else if (painted.width != screen.width || painted.height != screen.height) {
            painted.resize(screen.width, screen.height);
        }
        for (RenderPipeline part : SKY) {
            if (!accepted(part)) {
                return;
            }
        }
        double view = viewAngle(screen);
        // The older game wants every value written before the drawing begins.
        Sight[] now = new Sight[SKY.length];
        Sight[] before = new Sight[SKY.length];
        for (int part = 0; part < SKY.length; part++) {
            now[part] = sight(current, part, previous == null ? 1 : arrived);
            before[part] = previous == null ? null : sight(previous, part, part == 0 ? 1 : 1 - arrived);
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista sky",
                painted.getColorTextureView(), OptionalInt.empty())) {
            for (int part = 0; part < SKY.length; part++) {
                pass.setPipeline(SKY[part]);
                RenderSystem.bindDefaultUniforms(pass);
                (part == 0 ? clouds : art).bind(pass);
                if (previous != null) {
                    before[part].draw(pass, previous, part, view);
                }
                now[part].draw(pass, current, part, view);
            }
        }
        drawn = true;
    }

    /**
     * Shows the painted sky in place of the game's plain one, but only where nothing stands in front of it: mods like
     * Polydium draw the sky after the land.
     */
    public static void draw() {
        GpuTextureView depth = Minecraft.getInstance().getMainRenderTarget().getDepthTextureView();
        if (drawn && depth != null && accepted(SHOWN)) {
            cover("Vista sky shown", SHOWN, 0, depth);
        }
    }

    /**
     * Lets land at the edge of the world fade into the sky behind it. The game has already turned it into plain fog, as
     * much as it wants to, and exactly that much is painted over. So nothing can be seen that the game would hide.
     */
    static void dissolve(GameRenderer renderer, float cloudHeight) {
        GpuTextureView depth = Minecraft.getInstance().getMainRenderTarget().getDepthTextureView();
        if (drawn && depth != null && accepted(FAR_LAND)) {
            cover("Vista far land", FAR_LAND, cloudHeight - (float) renderer.getMainCamera().position().y, depth);
        }
    }

    private static void cover(String name, RenderPipeline pipeline, float cloudsAbove, GpuTextureView depth) {
        // Has to be written before the drawing begins.
        var values = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(),
                new Vector4f(1, 1, 1, shown), new Vector3f(0, cloudsAbove, 0), new Matrix4f());
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> name,
                Minecraft.getInstance().getMainRenderTarget().getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.bindTexture("Sampler0", painted.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.bindTexture("Sampler1", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.setUniform("DynamicTransforms", values);
            pass.draw(0, 3);
        }
    }

    /** Whether the graphics driver likes it. The game's own sky stays otherwise. */
    private static boolean accepted(RenderPipeline pipeline) {
        if (RenderSystem.getDevice().precompilePipeline(pipeline).isValid()) {
            return true;
        }
        fail(new IllegalStateException("The graphics driver does not accept " + pipeline.getLocation()));
        return false;
    }

    /** From the middle of the screen to its corners, in radians, with room for a swaying view and a sunken horizon. */
    private static double viewAngle(RenderTarget screen) {
        double up = Math.tan(Math.toRadians(lens) / 2);
        return Math.atan(up * Math.hypot(1, (double) screen.width / screen.height)) + Math.toRadians(10) + drop;
    }

    /** How a part of a sky is seen: its values on the graphics card, and where the middle of the screen looks to. */
    private record Sight(GpuBufferSlice values, float x, float y, float z) {
        void draw(RenderPass pass, SkyModel sky, int part, double viewAngle) {
            pass.setUniform("DynamicTransforms", values);
            sky.draw(pass, part, x, y, z, viewAngle);
        }
    }

    private static Sight sight(SkyModel sky, int part, float visible) {
        long now = Util.getMillis();
        SkyTones tones = sky.tones;
        Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix());
        if (part == 1) {
            view.rotateY((float) (now % TURN_MILLIS / (double) TURN_MILLIS * Math.TAU));
        }
        float night = 1 - day;
        float stars = Math.max(tones.dayStars(), night) * (1 - 0.85F * rain);
        // Moons are a little dimmer than white, or the mood's glow would wash out their craters.
        float body = (tones.sun() > 0 ? 1 : 0.86F) - 0.45F * night * tones.sun() - 0.35F * rain;
        Matrix4f more = new Matrix4f();
        more.m00(now % LOOP_MILLIS / 1000F).m01(tones.cover() + 0.7F * rain).m02(thick).m03(body);
        more.m10(tones.cloudLight().x).m11(tones.cloudLight().y).m12(tones.cloudLight().z).m13(stars);
        more.m20(tones.cloudShade().x).m21(tones.cloudShade().y).m22(tones.cloudShade().z).m23(drop);
        Vector3f glow = tones.glow().mul(tones.glowStrength() * (1 - 0.7F * rain), new Vector3f());
        more.m30(glow.x).m31(glow.y).m32(glow.z);
        return new Sight(RenderSystem.getDynamicUniforms().writeTransform(view, new Vector4f(daylight, visible),
                tones.toBody(), more), -view.m02(), -view.m12(), -view.m22());
    }

    private static RenderPipeline[] pipelines() {
        RenderPipeline[] all = new RenderPipeline[SkyModel.PARTS];
        for (int part = 0; part < all.length; part++) {
            all[part] = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                    .withLocation(VistaClient.id("pipeline/sky_" + PARTS[part]))
                    .withVertexShader(VistaClient.id("core/sky"))
                    .withFragmentShader(VistaClient.id("core/sky"))
                    .withShaderDefine(PARTS[part].toUpperCase(Locale.ROOT))
                    .withShaderDefine("PLAIN_U", SkyArt.SOLID.u(0.5))
                    .withShaderDefine("PLAIN_V", SkyArt.SOLID.v(0.5))
                    .withShaderDefine("STAR_U", SkyArt.STAR.u(0) - 0.001F)
                    .withShaderDefine("STAR_V", SkyArt.STAR.v(0) - 0.001F)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .withCull(false)
                    .build();
        }
        return all;
    }

    private static RenderPipeline.Builder wholeScreen(String name, Identifier corners) {
        return RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withLocation(VistaClient.id("pipeline/" + name))
                .withVertexShader(corners)
                .withFragmentShader(VistaClient.id("core/" + name))
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(false)
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withCull(false);
    }
}
