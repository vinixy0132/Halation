package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.vinixy.vista.core.Look;
import com.vinixy.vista.core.SkyArt;
import com.vinixy.vista.core.SkyPreset;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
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
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0).build();
    private static final RenderPipeline FAR_LAND = wholeScreen("far_land", VistaClient.id("core/far_land"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1).build();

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
    /** What the painted sky is shown with in this frame. */
    private static GpuBufferSlice covering;
    private static boolean readingOriginal;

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
        Vector3fc sky = camera.attributeProbe().getValue(EnvironmentAttributes.SKY_COLOR, partialTick);
        readingOriginal = false;
        // Lightning and bad weather change the game's sky colour too, so they show here as well.
        day = Math.min(1, SkyTones.brightness(sky) / 0.6F);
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
        if (attribute == EnvironmentAttributes.SKY_COLOR && original instanceof Vector3fc sky) {
            return SkyTones.mix(sky, current.tones.top().mul(daylight, new Vector3f()), shown);
        }
        if (attribute == EnvironmentAttributes.CLOUD_COLOR && original instanceof Vector4fc cloud) {
            Vector3f lit = new Vector3f(cloud.x(), cloud.y(), cloud.z());
            Vector3f tinted = lit.mul(cloudTint, new Vector3f());
            // Clouds stay visible against a painted sky that is brighter than the game's night.
            tinted.lerp(cloudTint.mul(daylight, new Vector3f()), 0.35F);
            lit.lerp(tinted, shown);
            // Block clouds are shaded grey from below. Letting the painted sky shine through keeps them from looking muddy.
            return new Vector4f(lit.x, lit.y, lit.z, cloud.w() * (1 - 0.45F * shown));
        }
        if (attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR && original instanceof Vector4fc glow) {
            return new Vector4f(glow.x(), glow.y(), glow.z(), glow.w() * (1 - shown));
        }
        if (attribute == EnvironmentAttributes.STAR_BRIGHTNESS && original instanceof Float stars) {
            return current.look.stars() > 0.2 ? stars * (1 - shown) : stars;
        }
        return original;
    }

    /** The colour far land fades into. It is the painted horizon's, so that both meet without a seam. */
    public static Vector3fc fog(Vector3fc original) {
        return shown == 0 ? original : SkyTones.mix(original, fog.mul(daylight, new Vector3f()), shown);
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
        RenderTarget screen = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (painted == null) {
            painted = new TextureTarget("Vista sky", screen.width, screen.height, GpuFormat.RGBA8_UNORM, null);
        } else if (painted.width != screen.width || painted.height != screen.height) {
            painted.resize(screen.width, screen.height);
        }
        CompiledRenderPipeline[] parts = new CompiledRenderPipeline[SkyModel.PARTS];
        for (int part = 0; part < parts.length; part++) {
            parts[part] = compiled(SKY[part]);
            if (parts[part] == null) {
                return;
            }
        }
        // Some versions of the game want every value written before the drawing begins.
        Sight[] now = new Sight[parts.length];
        Sight[] before = new Sight[parts.length];
        for (int part = 0; part < parts.length; part++) {
            now[part] = sight(current, part, previous == null ? 1 : arrived);
            before[part] = previous == null ? null : sight(previous, part, part == 0 ? 1 : 1 - arrived);
        }
        covering = covering(0);
        double view = viewAngle(screen);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista sky",
                painted.getColorTextureView(), Optional.empty())) {
            for (int part = 0; part < parts.length; part++) {
                pass.setPipeline(parts[part]);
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

    /** Shows the painted sky in place of the game's plain one. */
    public static void draw(RenderPass pass) {
        CompiledRenderPipeline pipeline = drawn ? compiled(SHOWN) : null;
        if (pipeline != null) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            coverScreen(pass, covering);
        }
    }

    /**
     * Lets land at the edge of the world fade into the sky behind it. The game has already turned it into plain fog, as
     * much as it wants to, and exactly that much is painted over. So nothing can be seen that the game would hide.
     */
    static void dissolve(GameRenderer renderer, float cloudHeight) {
        GpuTextureView depth = renderer.mainRenderTarget().getDepthTextureView();
        CompiledRenderPipeline pipeline = drawn && depth != null ? compiled(FAR_LAND) : null;
        if (pipeline == null) {
            return;
        }
        GpuBufferSlice values = covering(cloudHeight - (float) renderer.mainCamera().position().y);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista far land",
                renderer.mainRenderTarget().getColorTextureView(), Optional.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("Sampler1", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            coverScreen(pass, values);
        }
    }

    private static GpuBufferSlice covering(float cloudsAbove) {
        return RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(),
                new Vector4f(1, 1, 1, shown), new Vector3f(0, cloudsAbove, 0), new Matrix4f());
    }

    private static void coverScreen(RenderPass pass, GpuBufferSlice values) {
        pass.setUniform("Sampler0", painted.getColorTextureView(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        pass.setUniform("DynamicTransforms", values);
        pass.draw(3, 1, 0, 0);
    }

    /** Null if the graphics driver does not like it. The game's own sky stays then. */
    private static CompiledRenderPipeline compiled(RenderPipeline pipeline) {
        CompiledRenderPipeline compiled = RenderSystem.getCompiledPipelineNullable(pipeline);
        if (compiled == null) {
            fail(new IllegalStateException("The graphics driver does not accept " + pipeline.getLocation()));
        }
        return compiled;
    }

    /** From the middle of the screen to its corners, in radians, with room for a swaying view and a sunken horizon. */
    private static double viewAngle(RenderTarget screen) {
        double up = Math.tan(Math.toRadians(Minecraft.getInstance().gameRenderer.mainCamera().getFov()) / 2);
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
        Matrix4f view = RenderSystem.getModelViewMatrixCopy();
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
            all[part] = RenderPipeline.builder()
                    .withLocation(VistaClient.id("pipeline/sky_" + PARTS[part]))
                    .withVertexShader(VistaClient.id("core/sky"))
                    .withFragmentShader(VistaClient.id("core/sky"))
                    .withShaderDefine(PARTS[part].toUpperCase(Locale.ROOT))
                    .withShaderDefine("PLAIN_U", SkyArt.SOLID.u(0.5))
                    .withShaderDefine("PLAIN_V", SkyArt.SOLID.v(0.5))
                    .withShaderDefine("STAR_U", SkyArt.STAR.u(0) - 0.001F)
                    .withShaderDefine("STAR_V", SkyArt.STAR.v(0) - 0.001F)
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withBindGroupLayout(BindGroupLayouts.FOG)
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withCull(false)
                    .build();
        }
        return all;
    }

    private static RenderPipeline.Builder wholeScreen(String name, Identifier corners) {
        return RenderPipeline.builder()
                .withLocation(VistaClient.id("pipeline/" + name))
                .withVertexShader(corners)
                .withFragmentShader(VistaClient.id("core/" + name))
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(false);
    }
}
