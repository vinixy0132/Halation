package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Atlas;
import com.vinixy.vista.core.Brush;
import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.Motes;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldEffects;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Feeds the local player's movement to the world effects and draws them. */
final class EffectsLayer {
    private static final Visuals NOTHING = new Visuals();
    static final WorldEffects EFFECTS = new WorldEffects();
    private final Lantern lantern = new Lantern();
    private final RealGround ground = new RealGround();
    /** How firmly the player stands on the floor, now and a tick ago. In the air an aura is flat. */
    private double stands;
    private double stood;
    private Level level;

    void register() {
        EFFECTS.ground = ground;
        EFFECTS.keepsViewClear = true;
        ClientLifecycleEvents.CLIENT_STARTED.register(minecraft -> Util.backgroundExecutor().execute(EffectsLayer::rehearse));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(this::draw);
        // The game's own cape would stick out of the one that is worn over it.
        LivingEntityFeatureRenderEvents.ALLOW_CAPE_RENDER.register(state -> {
            OutfitWear wear = OutfitWear.of(state);
            return wear == null || !wear.caped();
        });
    }

    /** Plays every kill effect to nobody, which builds its models. Otherwise the first kill would stop the game shortly. */
    private static void rehearse() {
        Brush nowhere = new Brush((x, y, z, u, v, argb) -> { }, Atlas.Sprite.SOLID);
        WorldEffects stage = new WorldEffects();
        for (KillEffect effect : KillEffect.values()) {
            if (effect != KillEffect.RANDOM) {
                stage.kill(effect, 0, 0, 0, 0.3, 1.8, 0);
            }
        }
        for (int millis = 0; stage.expire(millis); millis += 400) {
            stage.draw(new Visuals(), millis, false, 0, 0, 0, new double[] {0, 0, 3}, nowhere, nowhere);
        }
    }

    private void tick(Minecraft minecraft) {
        Plus.tick();
        OutfitWear.ME.tick(minecraft.player, VistaClient.settings().visuals);
        OutfitWear.TRIED.tick(minecraft.player, TryOn.any() ? TryOn.over(VistaClient.settings().visuals) : NOTHING);
        Guests.tick(minecraft);
        ground.nextTick();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level != level) {
            EFFECTS.clear();
            level = minecraft.level;
        } else if (!minecraft.isPaused()) {
            stood = stands;
            stands = Math.clamp(stands + (player.onGround() ? 0.34 : -0.34), 0, 1);
            EFFECTS.tick(VistaClient.settings().visuals, player.getX(), player.getY(), player.getZ(),
                    player.onGround(), player.getDeltaMovement().y, Util.getMillis());
        }
    }

    private void draw(LevelRenderContext context) {
        OutfitMesh.nextFrame();
        long now = Util.getMillis();
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        Visuals v = VistaClient.settings().visuals;
        // The trail and aura would cover the view in first person.
        boolean thirdPerson = !minecraft.options.getCameraType().isFirstPerson();
        boolean marks = EFFECTS.expire(now);
        boolean aura = thirdPerson && v.aura != Visuals.Aura.NONE && !player.isSpectator() && !player.isInvisible()
                && (!onTheGround(v.aura) || !player.isFallFlying() && !player.isVisuallySwimming() && !player.isSleeping()
                && !player.isPassenger());
        if (!marks && !aura && v.ambience == Visuals.Ambience.NONE) {
            return;
        }
        Camera view = context.gameRenderer().mainCamera();
        Vec3 camera = view.position();
        float part = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 stand = player.getPosition(part);
        Vec3 feet = stand.subtract(camera);
        lantern.move(player.level(), camera);
        OutfitMesh mesh = OutfitMesh.take(0, lantern);
        mesh.place(context.poseStack().last());
        Brush solid = mesh.matter(Atlas.Sprite.SOLID, null).facing(view.yRot(), view.xRot());
        Brush glow = mesh.light(mesh.soft, Atlas.Sprite.SOLID).facing(view.yRot(), view.xRot());
        if (marks) {
            EFFECTS.draw(v, now, thirdPerson && !player.isInvisible(), camera.x, camera.y, camera.z,
                    new double[] {feet.x, feet.y, feet.z}, solid, glow);
        }
        Motes.ambience(v.ambience, now, camera.x, camera.y, camera.z, v.effectColor(now),
                Motes.matte(v.ambience) ? solid : glow);
        if (aura) {
            EFFECTS.aura(v.aura, now, stand.x, stand.y, stand.z, stood + (stands - stood) * part, v.cosmeticColor(now),
                    (Motes.matte(v.aura) ? solid : glow).moved(feet.x, feet.y, feet.z));
        }
        mesh.submit(context.poseStack(), context.submitNodeCollector(), mesh.solid, RenderTypes.entityCutout(VistaTexture.ID));
        mesh.submit(context.poseStack(), context.submitNodeCollector(), mesh.sheer,
                RenderTypes.entityTranslucent(VistaTexture.ID));
        mesh.submit(context.poseStack(), context.submitNodeCollector(), mesh.soft, VistaTexture.light(VistaTexture.ID));
    }

    /** These look like they come out of the floor below someone standing. */
    private static boolean onTheGround(Visuals.Aura aura) {
        return aura == Visuals.Aura.SIGIL || aura == Visuals.Aura.FLAMES;
    }

    /** The world's light around the camera, looked up once per block and frame. */
    private static final class Lantern implements OutfitMesh.Lamp {
        /** Effects stay readable at night, but no brighter than next to a weak lamp. */
        private static final int LEAST = LightCoordsUtil.pack(7, 0);

        private final Long2IntOpenHashMap known = new Long2IntOpenHashMap();
        private final BlockPos.MutableBlockPos place = new BlockPos.MutableBlockPos();
        private Level level;
        private Vec3 camera = Vec3.ZERO;
        private long last;
        private int light;

        void move(Level newLevel, Vec3 newCamera) {
            level = newLevel;
            camera = newCamera;
            known.clear();
            known.defaultReturnValue(-1);
            last = Long.MIN_VALUE;
        }

        @Override
        public int at(double x, double y, double z) {
            int bx = Mth.floor(x + camera.x);
            int by = Mth.floor(y + camera.y);
            int bz = Mth.floor(z + camera.z);
            long key = BlockPos.asLong(bx, by, bz);
            if (key != last) {
                last = key;
                light = known.get(key);
                if (light == -1) {
                    light = look(bx, by, bz);
                    known.put(key, light);
                }
            }
            return light;
        }

        private int look(int x, int y, int z) {
            place.set(x, y, z);
            // Inside a block it is dark, so pieces that sink into the ground take the light above it.
            for (int i = 0; i < 2 && level.getBlockState(place).isSolidRender(); i++) {
                place.move(0, 1, 0);
            }
            return LightCoordsUtil.max(LightCoordsUtil.getLightCoords(level, place), LEAST);
        }
    }
}
