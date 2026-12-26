package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vinixy.vista.core.Atlas;
import com.vinixy.vista.core.Brush;
import com.vinixy.vista.core.ElytraArt;
import com.vinixy.vista.core.Motion;
import com.vinixy.vista.core.Outfit;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.fabric.mixin.EquipmentAccessor;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.slf4j.LoggerFactory;

/** What the local player wears: built in the background, moved with the player and kept painted. */
public final class OutfitWear {
    private static final Identifier ID = VistaClient.id("outfit");
    private static final Identifier WINGS = VistaClient.id("elytra");
    private static final Identifier ELYTRA = Identifier.withDefaultNamespace("textures/entity/equipment/wings/elytra.png");
    private static final int SIZE = Outfit.SIZE;
    private static final int HEIGHT = Outfit.HEIGHT;
    private static final double DEGREES = Math.PI / 180;
    /** Where a chestplate has the game push capes, and how much bigger a helmet is than the head. */
    private static final float PLATE_UP = -0.053125F;
    private static final float PLATE_BACK = 0.06875F;
    private static final float HELMET = 1.2F;
    /** The height of the saddle when riding, in blocks below the shoulders. */
    private static final double SADDLE = 0.7;
    /** Dark colours would vanish at night. */
    private static final int LEAST_LIGHT = LightCoordsUtil.pack(5, 0);
    /** Nobody is looking when nothing was drawn for this long. */
    private static final long IDLE_MILLIS = 1000;

    /** A finished outfit, its pixels and where they can be seen through. */
    private record Ready(Outfit outfit, int[] pixels, OutfitMesh.Veil veil) {
    }

    /** The interface looks along z with y pointing down, and its light comes from above the left shoulder. */
    private static final Vector3fc INTO_PICTURE = new Vector3f(0, 0, 1);
    private static final Vector3fc PICTURE_LIGHT = new Vector3f(-0.45F, -0.60F, -0.66F);

    private static final Motion MOTION = new Motion();
    private static Ready worn;
    /** The outfit whose cape is on the elytra, since when, and whether there is a picture. */
    private static Ready wings;
    private static long wingsAt;
    private static boolean winged;
    private static CompletableFuture<NativeImage> wingsComing;
    private static CompletableFuture<Ready> coming;
    private static long retryAt;
    private static DynamicTexture texture;
    /** What the texture shows, to upload only the rows that changed. */
    private static final int[] SHOWN = new int[SIZE * HEIGHT];
    private static long lastTick;
    private static long lastSeen;
    /** The player's way as seen by someone standing upright, whichever way the body lies. */
    private static double wayX;
    private static double wayY;
    private static double wayZ;
    private static Vec3 before = Vec3.ZERO;
    /** Set while the game draws the player into the interface instead of the world. */
    private static boolean inPicture;

    private OutfitWear() {
    }

    /** Called around drawing an entity into the interface. */
    public static void picture(boolean on) {
        inPicture = on;
    }

    static boolean inPicture() {
        return inPicture;
    }

    private static boolean any(Visuals v) {
        return v.head != Visuals.HeadCosmetic.NONE || v.back != Visuals.BackCosmetic.NONE || v.cape != Visuals.Cape.NONE
                || v.tail != Visuals.Tail.NONE || v.companion != Visuals.Companion.NONE;
    }

    static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        Visuals v = VistaClient.settings().visuals;
        if (player == null || !any(v)) {
            worn = null;
            return;
        }
        long now = Util.getMillis();
        lastTick = now;
        follow(player);
        change(v, now);
        wings(player, v, now);
        if (worn != null && now - lastSeen < IDLE_MILLIS) {
            // The very first picture came with the outfit, so this is null until something moves in it.
            if (worn.outfit.repaint(seconds(now)) != null) {
                upload(worn.pixels);
            }
        }
    }

    private static double seconds(long now) {
        return now % 3_600_000L / 1000.0;
    }

    private static void change(Visuals v, long now) {
        if (coming != null && coming.isDone()) {
            try {
                worn = coming.join();
                upload(worn.pixels);
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("Vista").error("Could not make the outfit", e);
                retryAt = now + 10_000;
            }
            coming = null;
        }
        // The rainbow means a new outfit several times a second, which is only worth it while someone looks.
        boolean useful = worn == null || !v.rainbow || now - lastSeen < IDLE_MILLIS;
        if (coming == null && useful && now >= retryAt && (worn == null || !worn.outfit.fits(v))) {
            // The menu may change the settings while the outfit is being made.
            Visuals wanted = copy(v);
            coming = CompletableFuture.supplyAsync(() -> {
                Outfit outfit = new Outfit(wanted);
                int[] pixels = outfit.repaint(seconds(now));
                return new Ready(outfit, pixels, veil(pixels));
            }, Util.backgroundExecutor());
        }
    }

    static Visuals copy(Visuals v) {
        Visuals c = new Visuals();
        c.head = v.head;
        c.back = v.back;
        c.cape = v.cape;
        c.wavyCape = v.wavyCape;
        c.tail = v.tail;
        c.companion = v.companion;
        c.suit = v.suit;
        c.ownColors = v.ownColors;
        c.rainbow = v.rainbow;
        c.cosmeticColor = v.cosmeticColor;
        return c;
    }

    /** Counts the pixels that are neither solid nor empty, so that any rectangle can be checked at once. */
    private static OutfitMesh.Veil veil(int[] pixels) {
        int row = SIZE + 1;
        int[] sums = new int[row * (HEIGHT + 1)];
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < SIZE; x++) {
                int alpha = pixels[y * SIZE + x] >>> 24;
                int one = alpha > 24 && alpha < 250 ? 1 : 0;
                sums[(y + 1) * row + x + 1] = one + sums[y * row + x + 1] + sums[(y + 1) * row + x] - sums[y * row + x];
            }
        }
        if (sums[sums.length - 1] == 0) {
            return (u0, v0, u1, v1) -> false;
        }
        return (u0, v0, u1, v1) -> {
            int x0 = Math.clamp((int) Math.floor(u0 * SIZE + 0.01F), 0, SIZE);
            int y0 = Math.clamp((int) Math.floor(v0 * HEIGHT + 0.01F), 0, HEIGHT);
            int x1 = Math.clamp((int) Math.ceil(u1 * SIZE - 0.01F), 0, SIZE);
            int y1 = Math.clamp((int) Math.ceil(v1 * HEIGHT - 0.01F), 0, HEIGHT);
            return sums[y1 * row + x1] - sums[y0 * row + x1] - sums[y1 * row + x0] + sums[y0 * row + x0] > 0;
        };
    }

    private static void upload(int[] pixels) {
        if (texture == null) {
            texture = Pictures.upload(ID, pixels, SIZE, HEIGHT, false);
            System.arraycopy(pixels, 0, SHOWN, 0, pixels.length);
            return;
        }
        int first = Arrays.mismatch(pixels, SHOWN);
        if (first < 0) {
            return;
        }
        int top = first / SIZE;
        int bottom = top;
        for (int y = top; y < HEIGHT; y++) {
            int from = y * SIZE;
            int left = Arrays.mismatch(pixels, from, from + SIZE, SHOWN, from, from + SIZE);
            for (int x = left; left >= 0 && x < SIZE; x++) {
                texture.getPixels().setPixel(x, y, pixels[from + x]);
            }
            bottom = left >= 0 ? y : bottom;
        }
        System.arraycopy(pixels, top * SIZE, SHOWN, top * SIZE, (bottom - top + 1) * SIZE);
        int rows = bottom - top + 1;
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(),
                texture.getPixels().getPixelBytes().slice(top * SIZE * 4, rows * SIZE * 4), 0, 0, 0, top, SIZE, rows);
    }

    /**
     * Tells the motion how the player moved. Lying in the water, the way ahead is up along the body and falling is
     * towards the chest, so capes stream along the legs instead of standing up from the back.
     */
    private static void follow(LocalPlayer player) {
        Vec3 now = player.position();
        Vec3 way = now.subtract(before);
        before = now;
        double lying = player.isFallFlying() ? 1 : player.getSwimAmount(1);
        double yaw = player.yBodyRot * DEGREES;
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double ahead = -sin * way.x + cos * way.z;
        double left = cos * way.x + sin * way.z;
        double pitch = player.isFallFlying() || player.isInWater() ? player.getXRot() * DEGREES : 0;
        // Tails like to stand out from the back, so it takes a strong pull to lay them down.
        double along = Math.clamp((ahead * Math.cos(pitch) - way.y * Math.sin(pitch)) * 2.5, -0.7, 0.7);
        double chest = -(ahead * Math.sin(pitch) + way.y * Math.cos(pitch));
        double front = Mth.lerp(lying, ahead, chest);
        wayX += -sin * front + cos * left;
        wayZ += cos * front + sin * left;
        wayY += Mth.lerp(lying, way.y, along);
        // Wings stay folded in the water and in a saddle.
        boolean resting = player.onGround() || player.isPassenger() || lying > 0.5 || player.onClimbable();
        MOTION.tick(wayX, wayY, wayZ, player.yBodyRot, resting, player.isCrouching());
    }

    static void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       PlayerModel model) {
        long now = Util.getMillis();
        lastSeen = now;
        Ready w = worn;
        if (w == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        // A paused game stands still between two ticks, but what is worn keeps moving in the menus.
        double part = minecraft.isPaused() ? (now - lastTick) / 50.0
                : minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Motion.Pose moved = MOTION.pose(part, now);
        moved.look(model.head.xRot);
        OutfitMesh mesh = OutfitMesh.take(LightCoordsUtil.max(light, LEAST_LIGHT), null);
        Brush solid = mesh.matter(Outfit.WHITE, w.veil);
        Brush shine = mesh.light(mesh.shine, Outfit.WHITE);
        Brush soft = mesh.light(mesh.soft, Atlas.Sprite.SOLID);
        pose.pushPose();
        model.root().translateAndRotate(pose);
        if (w.outfit.hasHead()) {
            pose.pushPose();
            model.head.translateAndRotate(pose);
            if (!state.headEquipment.isEmpty() || state.wornHeadType != null || !state.headItem.isEmpty()) {
                pose.translate(0, -0.25F, 0);
                pose.scale(HELMET, HELMET, HELMET);
                pose.translate(0, 0.25F, 0);
            }
            mesh.place(pose.last());
            w.outfit.drawHead(moved, solid, shine, towardsViewer(soft, pose));
            pose.popPose();
        }
        // In bed there is no room behind the back, and a spin attack would turn wings into a propeller.
        boolean room = !state.hasPose(Pose.SLEEPING) && !state.isAutoSpinAttack;
        if (w.outfit.hasBody() && room) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            boolean elytra = state.chestEquipment.has(DataComponents.GLIDER);
            if (!elytra && !state.chestEquipment.isEmpty()) {
                pose.translate(0, PLATE_UP, PLATE_BACK);
            }
            mesh.place(pose.last());
            mesh.seat(state.isPassenger ? SADDLE : Double.MAX_VALUE);
            moved.sit(state.isPassenger, SADDLE);
            w.outfit.drawBody(moved, elytra, solid, shine, towardsViewer(soft, pose));
            mesh.seat(Double.MAX_VALUE);
            pose.popPose();
        }
        if (w.outfit.hasCompanion() && room) {
            pose.pushPose();
            standUp(pose, state);
            mesh.place(pose.last());
            w.outfit.drawCompanion(moved, solid, shine, towardsViewer(soft, pose));
            pose.popPose();
        }
        pose.popPose();
        if (inPicture) {
            mesh.polish(WorldGloss.shine(), PICTURE_LIGHT, INTO_PICTURE);
        } else {
            mesh.polish(WorldGloss.shine(light), WorldGloss.light(), null);
            if (mesh.polished() && WorldGloss.active()) {
                reflect(mesh, pose, light, minecraft.gameRenderer.mainCamera().rotation().conjugate(new Quaternionf()));
            }
        }
        mesh.submit(pose, collector, mesh.solid, RenderTypes.entityCutout(ID));
        mesh.submit(pose, collector, mesh.casts::solid, RenderTypes.entityCutout(ID));
        mesh.submit(pose, collector, mesh.world, VistaTexture.WORN);
        mesh.submit(pose, collector, mesh.sheer, RenderTypes.entityTranslucent(ID));
        mesh.submit(pose, collector, mesh.shine, VistaTexture.light(ID));
        mesh.submit(pose, collector, mesh.casts::shine, VistaTexture.light(ID));
        mesh.submit(pose, collector, mesh.soft, VistaTexture.light(VistaTexture.ID));
    }

    private static void reflect(OutfitMesh mesh, PoseStack pose, int light, Quaternionf turned) {
        Vector4f box = new Vector4f(9, 9, -9, -9);
        Vector3f at = new Vector3f();
        // The body from the top of the head to the feet, with the arms.
        for (int i = 0; i < 8; i++) {
            pose.last().pose().transformPosition(i % 2 - 0.5F, i / 2 % 2 * 2.05F - 0.55F, i / 4 * 0.6F - 0.3F, at);
            OutfitMesh.cover(box, turned.transform(at));
        }
        mesh.cover(box, turned);
        float world = WorldGloss.worn(box);
        if (world > 0) {
            mesh.mirror(world, 1.6F * WorldGloss.shine(light), WorldGloss.light(), turned);
        }
    }

    /** The game's elytra with the picture of the cape on them, or null when they should stay as they are. */
    public static Identifier elytra(HumanoidRenderState state) {
        boolean ready = winged && worn != null && VistaClient.settings().visuals.cape != Visuals.Cape.NONE;
        return ready && state instanceof AvatarRenderState avatar && CosmeticsLayer.isMe(avatar)
                && plain(state.chestEquipment) ? WINGS : null;
    }

    /** Whether these are the game's elytra. Servers and resource packs can have wings with other pictures. */
    private static boolean plain(ItemStack chest) {
        Equippable equippable = chest.get(DataComponents.EQUIPPABLE);
        if (equippable == null || !equippable.assetId().equals(Optional.of(EquipmentAssets.ELYTRA))) {
            return false;
        }
        return ((EquipmentAccessor) Minecraft.getInstance().getEntityRenderDispatcher()).vista$equipment()
                .get(EquipmentAssets.ELYTRA).getLayers(EquipmentClientInfo.LayerType.WINGS).stream()
                .allMatch(EquipmentClientInfo.Layer::usePlayerTexture);
    }

    /** Paints the elytra in the background once they are worn with another cape. */
    private static void wings(LocalPlayer player, Visuals v, long now) {
        if (wingsComing != null) {
            if (!wingsComing.isDone()) {
                return;
            }
            NativeImage image = wingsComing.join();
            wingsComing = null;
            winged = image != null;
            if (winged) {
                Pictures.upload(WINGS, image, false);
            }
        }
        // The rainbow brings a new outfit several times a second. Such a large picture need not follow every time.
        if (worn == null || worn == wings || !player.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.GLIDER)
                || wings != null && v.rainbow && now - wingsAt < IDLE_MILLIS) {
            return;
        }
        wings = worn;
        wingsAt = now;
        Outfit outfit = worn.outfit;
        wingsComing = CompletableFuture.supplyAsync(() -> paintWings(outfit), Util.backgroundExecutor()).exceptionally(e -> {
            LoggerFactory.getLogger("Vista").error("Could not paint the elytra", e);
            return null;
        });
    }

    private static NativeImage paintWings(Outfit outfit) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(ELYTRA);
             NativeImage image = NativeImage.read(in)) {
            int[] plain = new int[image.getWidth() * image.getHeight()];
            for (int i = 0; i < plain.length; i++) {
                plain[i] = image.getPixel(i % image.getWidth(), i / image.getWidth());
            }
            int[] pixels = outfit.elytra(plain, image.getWidth());
            return pixels == null ? null : Pictures.image(pixels, ElytraArt.W, ElytraArt.H);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Turns flat glows to the viewer, seen from the space they are drawn in. */
    private static Brush towardsViewer(Brush soft, PoseStack pose) {
        Matrix4f m = pose.last().pose();
        // The world is drawn around the camera, so the way to a thing is its place. The interface looks along z.
        double x = inPicture ? 0 : m.m30();
        double y = inPicture ? 0 : m.m31();
        double z = inPicture ? 1 : m.m32();
        double lx = m.m00() * x + m.m01() * y + m.m02() * z;
        double ly = m.m10() * x + m.m11() * y + m.m12() * z;
        double lz = m.m20() * x + m.m21() * y + m.m22() * z;
        double length = Math.sqrt(lx * lx + ly * ly + lz * lz);
        if (length < 1e-6) {
            return soft;
        }
        return soft.facing((float) (Math.atan2(-lx, lz) / DEGREES), (float) (Math.asin(-ly / length) / DEGREES));
    }

    /** Takes back how the game lays the player down for swimming and gliding, for things that float beside the body. */
    private static void standUp(PoseStack pose, AvatarRenderState state) {
        if (!state.isFallFlying && state.swimAmount <= 0) {
            return;
        }
        Matrix4f lying = new Matrix4f();
        float lower = 0.7F;
        if (state.isFallFlying) {
            lying.rotate(Axis.XP.rotationDegrees(state.fallFlyingScale() * (-90 - state.xRot)));
            if (state.shouldApplyFlyingYRot) {
                lying.rotate(Axis.YP.rotation(state.flyingYRot));
            }
            lower *= state.fallFlyingScale();
        } else {
            lying.rotate(Axis.XP.rotationDegrees(state.swimAmount * (state.isInWater ? -90 - state.xRot : -90)));
            if (state.isVisuallySwimming) {
                lying.translate(0, -1, 0.3F);
            }
            lower *= state.swimAmount;
        }
        // The game goes from there to the model's own space, which has its neck at 0 and y pointing down.
        Matrix4f model = new Matrix4f().scale(-0.9375F, -0.9375F, 0.9375F).translate(0, -1.501F, 0);
        Matrix4f back = new Matrix4f(model).invert().mul(lying.invert()).translate(0, -lower, 0).mul(model);
        pose.mulPose(back);
    }
}
