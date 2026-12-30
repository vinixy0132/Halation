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
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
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

/** What one player wears: built in the background, moved with the player and kept painted. */
public final class OutfitWear {
    private static final Identifier ELYTRA = Identifier.withDefaultNamespace("textures/entity/equipment/wings/elytra.png");
    private static final int SIZE = Outfit.SIZE;
    private static final int HEIGHT = Outfit.HEIGHT;
    private static final double DEGREES = Math.PI / 180;
    /** Where a chestplate has the game push capes, and how much bigger a helmet is than the head. */
    private static final float PLATE_UP = -0.053125F;
    private static final float PLATE_BACK = 0.06875F;
    private static final float HELMET = 1.2F;
    /** What the game leaves free between a head and its name. */
    private static final double NAME_ROOM = 0.12;
    /** The height of the saddle when riding, in blocks below the shoulders. */
    private static final double SADDLE = 0.7;
    /** Dark colours would vanish at night. */
    private static final int LEAST_LIGHT = LightCoordsUtil.pack(5, 0);
    /** Nobody is looking when nothing was drawn for this long. */
    private static final long IDLE_MILLIS = 1000;

    /** A finished outfit, its pixels and where they can be seen through. */
    /** hat is how far the head piece stands above the head, in blocks. */
    private record Ready(Outfit outfit, int[] pixels, OutfitMesh.Veil veil, double hat) {
    }

    /** The interface looks along z with y pointing down, and its light comes from above the left shoulder. */
    private static final Vector3fc INTO_PICTURE = new Vector3f(0, 0, 1);
    private static final Vector3fc PICTURE_LIGHT = new Vector3f(-0.45F, -0.60F, -0.66F);

    /** The local player. */
    static final OutfitWear ME = new OutfitWear(-1, "");
    /** The local player in the menu, with pieces that are only tried on. */
    static final OutfitWear TRIED = new OutfitWear(-1, "_tried");
    /** Set while the game draws the player into the interface instead of the world. */
    private static boolean inPicture;

    private enum Part { HEAD, BODY, COMPANION, LEFT_FOOT, RIGHT_FOOT }

    /** How often the things on other players move by themselves, near and further away, and up to where they shine. */
    private static final double NEAR = 10;
    private static final long NEAR_MILLIS = 25;
    private static final long FAR_MILLIS = 50;
    private static final double SHINE_FAR = 24;

    private final Map<Part, Kept> kept = new EnumMap<>(Part.class);

    /** Which of the places for other players this is. */
    final int place;
    private final Identifier id;
    private final Identifier wingsId;
    final SuitShell suit = new SuitShell();
    private final Motion motion = new Motion();
    /** The choice that is worn. */
    private Visuals visuals = new Visuals();
    private Ready worn;
    /** The outfit whose cape is on the elytra, since when, and whether there is a picture. */
    private Ready wings;
    private long wingsAt;
    private boolean winged;
    private CompletableFuture<NativeImage> wingsComing;
    private CompletableFuture<Ready> coming;
    private long retryAt;
    private DynamicTexture texture;
    /** What the texture shows, to upload only the rows that changed. */
    private int[] shown = new int[0];
    private long lastTick;
    private long lastSeen;
    /** The player's way as seen by someone standing upright, whichever way the body lies. */
    private double wayX;
    private double wayY;
    private double wayZ;
    private Vec3 before = Vec3.ZERO;

    OutfitWear(int place) {
        this(place, "_" + place);
    }

    private OutfitWear(int place, String name) {
        this.place = place;
        id = VistaClient.id("outfit" + name);
        wingsId = VistaClient.id("elytra" + name);
    }

    /** What the player in this picture wears, or null when that is not known. */
    static OutfitWear of(AvatarRenderState state) {
        if (CosmeticsLayer.isMe(state)) {
            // Until the pieces are made, the figure keeps on what it had.
            return inPicture && TryOn.any() && (TRIED.worn != null || !any(TRIED.visuals)) ? TRIED : ME;
        }
        return Guests.of(state.id);
    }

    /** Gives back everything that is on the graphics card. */
    void close() {
        worn = null;
        kept.clear();
        var textures = Minecraft.getInstance().getTextureManager();
        if (texture != null) {
            textures.release(id);
            texture = null;
        }
        if (winged) {
            textures.release(wingsId);
            winged = false;
        }
        if (wingsComing != null) {
            wingsComing.thenAccept(image -> {
                if (image != null) {
                    image.close();
                }
            });
        }
    }

    /** Whether a cape hangs there in place of the game's own. */
    boolean caped() {
        return Outfit.caped(visuals);
    }

    Visuals visuals() {
        return visuals;
    }

    /** Called around drawing an entity into the interface. */
    public static void picture(boolean on) {
        inPicture = on;
    }

    static boolean inPicture() {
        return inPicture;
    }

    private static boolean any(Visuals v) {
        return v.head != Visuals.HeadCosmetic.NONE || v.back != Visuals.BackCosmetic.NONE || Outfit.caped(v)
                || v.tail != Visuals.Tail.NONE || v.companion != Visuals.Companion.NONE
                || v.neck != Visuals.Neck.NONE || v.feet != Visuals.Feet.NONE;
    }

    /** player may be null when there is none yet. */
    void tick(AbstractClientPlayer player, Visuals v) {
        visuals = v;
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
            int[] pixels = worn.outfit.repaint(seconds(now));
            if (pixels != null) {
                upload(pixels);
            }
        }
    }

    private static double seconds(long now) {
        return now % 3_600_000L / 1000.0;
    }

    private void change(Visuals v, long now) {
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
                return new Ready(outfit, pixels, veil(pixels), hat(outfit));
            }, Util.backgroundExecutor());
        }
    }

    private static double hat(Outfit outfit) {
        double[] top = {-0.5};
        Brush solid = new Brush((x, y, z, u, v, argb) -> top[0] = Math.min(top[0], y));
        Brush none = new Brush((x, y, z, u, v, argb) -> {
        });
        outfit.drawHead(new Motion().pose(1, 0), solid, none, none);
        return -0.5 - top[0];
    }

    /** Moves the name of a player up, so that a hat does not hide it. */
    public static void liftName(AvatarRenderState state) {
        OutfitWear wear = of(state);
        if (wear != null && wear.worn != null && state.nameTagAttachment != null) {
            double hat = wear.worn.hat * (state.headEquipment.isEmpty() ? 1 : HELMET);
            state.nameTagAttachment = state.nameTagAttachment.add(0, Math.max(0, hat - NAME_ROOM), 0);
        }
    }

    static Visuals copy(Visuals v) {
        Visuals c = new Visuals();
        c.head = v.head;
        c.back = v.back;
        c.cape = v.cape;
        c.picture = v.picture;
        c.wavyCape = v.wavyCape;
        c.tail = v.tail;
        c.companion = v.companion;
        c.neck = v.neck;
        c.feet = v.feet;
        c.suit = v.suit;
        c.ownColors = v.ownColors;
        c.rainbow = v.rainbow;
        c.cosmeticColor = v.cosmeticColor;
        return c;
    }

    /** Counts the pixels that are neither solid nor empty, so that any rectangle can be checked at once. */
    private static OutfitMesh.Veil veil(int[] pixels) {
        int row = SIZE + 1;
        int rows = pixels.length / SIZE;
        int[] sums = new int[row * (rows + 1)];
        for (int y = 0; y < rows; y++) {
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
            int y0 = Math.clamp((int) Math.floor(v0 * HEIGHT + 0.01F), 0, rows);
            int x1 = Math.clamp((int) Math.ceil(u1 * SIZE - 0.01F), 0, SIZE);
            int y1 = Math.clamp((int) Math.ceil(v1 * HEIGHT - 0.01F), 0, rows);
            return sums[y1 * row + x1] - sums[y0 * row + x1] - sums[y1 * row + x0] + sums[y0 * row + x0] > 0;
        };
    }

    private void upload(int[] pixels) {
        if (shown.length < pixels.length) {
            // Rows that were never written are empty in the texture too.
            shown = Arrays.copyOf(shown, pixels.length);
        }
        if (texture == null) {
            NativeImage image = new NativeImage(SIZE, HEIGHT, true);
            Pictures.fill(image, pixels);
            texture = Pictures.upload(id, image, false);
            System.arraycopy(pixels, 0, shown, 0, pixels.length);
            return;
        }
        int first = Arrays.mismatch(pixels, 0, pixels.length, shown, 0, pixels.length);
        if (first < 0) {
            return;
        }
        int top = first / SIZE;
        int bottom = top;
        for (int y = top; y < pixels.length / SIZE; y++) {
            int from = y * SIZE;
            int left = Arrays.mismatch(pixels, from, from + SIZE, shown, from, from + SIZE);
            for (int x = left; left >= 0 && x < SIZE; x++) {
                texture.getPixels().setPixel(x, y, pixels[from + x]);
            }
            bottom = left >= 0 ? y : bottom;
        }
        System.arraycopy(pixels, top * SIZE, shown, top * SIZE, (bottom - top + 1) * SIZE);
        int rows = bottom - top + 1;
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(),
                texture.getPixels().getPixelBytes().slice(top * SIZE * 4, rows * SIZE * 4), 0, 0, 0, top, SIZE, rows);
    }

    /**
     * Tells the motion how the player moved. Lying in the water, the way ahead is up along the body and falling is
     * towards the chest, so capes stream along the legs instead of standing up from the back.
     */
    private void follow(AbstractClientPlayer player) {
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
        motion.tick(wayX, wayY, wayZ, player.yBodyRot, resting, player.isCrouching());
    }

    void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, PlayerModel model) {
        long now = Util.getMillis();
        lastSeen = now;
        if (worn == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        // A paused game stands still between two ticks, but what is worn keeps moving in the menus.
        double part = minecraft.isPaused() ? (now - lastTick) / 50.0
                : minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Motion.Pose moved = motion.pose(part, now);
        moved.look(model.head.xRot);
        boolean whole = this == ME || inPicture;
        OutfitMesh mesh = whole ? OutfitMesh.take(LightCoordsUtil.max(light, LEAST_LIGHT), null) : null;
        pose.pushPose();
        model.root().translateAndRotate(pose);
        for (Part p : Part.values()) {
            pose.pushPose();
            if (enter(p, pose, state, model)) {
                if (whole) {
                    draw(p, mesh, moved, pose, state);
                } else {
                    kept.computeIfAbsent(p, k -> new Kept()).submit(p, pose, collector, light, state, moved, now);
                }
            }
            pose.popPose();
        }
        pose.popPose();
        if (!whole) {
            return;
        }
        if (inPicture) {
            mesh.polish(WorldGloss.shine(), PICTURE_LIGHT, INTO_PICTURE);
        } else {
            mesh.polish(WorldGloss.shine(light), WorldGloss.light(), null);
            if (mesh.polished() && WorldGloss.active()) {
                reflect(mesh, pose, light, minecraft.gameRenderer.mainCamera().rotation().conjugate(new Quaternionf()));
            }
        }
        send(mesh, pose, collector);
    }

    private void send(OutfitMesh mesh, PoseStack pose, SubmitNodeCollector collector) {
        mesh.submit(pose, collector, mesh.solid, RenderTypes.entityCutout(id));
        mesh.submit(pose, collector, mesh.casts::solid, RenderTypes.entityCutout(id));
        mesh.submit(pose, collector, mesh.world, VistaTexture.WORN);
        mesh.submit(pose, collector, mesh.sheer, RenderTypes.entityTranslucent(id));
        mesh.submit(pose, collector, mesh.shine, VistaTexture.light(id));
        mesh.submit(pose, collector, mesh.casts::shine, VistaTexture.light(id));
        mesh.submit(pose, collector, mesh.soft, VistaTexture.light(VistaTexture.ID));
    }

    private static boolean helmet(AvatarRenderState state) {
        return !state.headEquipment.isEmpty() || state.wornHeadType != null || !state.headItem.isEmpty();
    }

    /** Goes to where a part hangs. False when there is nothing to see of it now. */
    private boolean enter(Part part, PoseStack pose, AvatarRenderState state, PlayerModel model) {
        Outfit o = worn.outfit;
        if (part == Part.HEAD) {
            if (o.hasHead()) {
                model.head.translateAndRotate(pose);
                if (helmet(state)) {
                    pose.translate(0, -0.25F, 0);
                    pose.scale(HELMET, HELMET, HELMET);
                    pose.translate(0, 0.25F, 0);
                }
            }
            return o.hasHead();
        }
        // In bed there is no room behind the back, and a spin attack would turn wings into a propeller.
        if (state.hasPose(Pose.SLEEPING) || state.isAutoSpinAttack) {
            return false;
        }
        if (part == Part.LEFT_FOOT || part == Part.RIGHT_FOOT) {
            if (o.hasFeet()) {
                (part == Part.LEFT_FOOT ? model.leftLeg : model.rightLeg).translateAndRotate(pose);
            }
            return o.hasFeet();
        }
        if (part == Part.COMPANION) {
            if (o.hasCompanion()) {
                standUp(pose, state);
            }
            return o.hasCompanion();
        }
        if (o.hasBody()) {
            model.body.translateAndRotate(pose);
            if (!state.chestEquipment.isEmpty() && !state.chestEquipment.has(DataComponents.GLIDER)) {
                pose.translate(0, PLATE_UP, PLATE_BACK);
            }
        }
        return o.hasBody();
    }

    private void draw(Part part, OutfitMesh mesh, Motion.Pose moved, PoseStack pose, AvatarRenderState state) {
        Brush solid = mesh.matter(Outfit.WHITE, worn.veil);
        Brush shine = mesh.light(mesh.shine, Outfit.WHITE);
        Brush soft = towardsViewer(mesh.light(mesh.soft, Atlas.Sprite.SOLID), pose);
        mesh.place(pose.last());
        switch (part) {
            case HEAD -> worn.outfit.drawHead(moved, solid, shine, soft);
            case BODY -> {
                mesh.seat(state.isPassenger ? SADDLE : Double.MAX_VALUE);
                moved.sit(state.isPassenger, SADDLE);
                worn.outfit.drawBody(moved, state.chestEquipment.has(DataComponents.GLIDER), solid, shine, soft);
                mesh.seat(Double.MAX_VALUE);
            }
            case COMPANION -> worn.outfit.drawCompanion(moved, solid, shine, soft);
            case LEFT_FOOT, RIGHT_FOOT -> worn.outfit.drawFoot(moved, solid, shine, soft);
        }
    }

    /**
     * A part of what somebody else wears. It is made anew some times a second and only taken along with them in between,
     * because making it takes longer than drawing it, and there can be six of them.
     */
    private final class Kept {
        private OutfitMesh mesh = new OutfitMesh();
        /** What was sent last may still be waiting, so the two take turns. */
        private OutfitMesh other = new OutfitMesh();
        private final Matrix4f there = new Matrix4f();
        private Ready made;
        private long turn;
        private int looks;

        void submit(Part part, PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                    Motion.Pose moved, long now) {
            Matrix4f here = pose.last().pose();
            double away = here.getTranslation(new Vector3f()).length();
            // Not all of them in the same frame.
            long next = (now + place * 5L + part.ordinal() * 2L) / (away < NEAR ? NEAR_MILLIS : FAR_MILLIS);
            int seen = (helmet(state) ? 1 : 0) + (state.isPassenger ? 2 : 0) + (state.chestEquipment.isEmpty() ? 0 : 4)
                    + (state.chestEquipment.has(DataComponents.GLIDER) ? 8 : 0);
            if (made != worn || turn != next || looks != seen) {
                made = worn;
                turn = next;
                looks = seen;
                OutfitMesh free = other;
                other = mesh;
                mesh = free;
                mesh.clear(LightCoordsUtil.max(light, LEAST_LIGHT), null);
                draw(part, mesh, moved, pose, state);
                if (away < SHINE_FAR) {
                    mesh.polish(WorldGloss.shine(light), WorldGloss.light(), null);
                }
            } else {
                mesh.move(here.mul(there.invert(), new Matrix4f()));
            }
            there.set(here);
            send(mesh, pose, collector);
        }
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
        OutfitWear wear = state instanceof AvatarRenderState avatar ? of(avatar) : null;
        return wear != null && wear.winged && wear.worn != null && wear.caped() && plain(state.chestEquipment)
                ? wear.wingsId : null;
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
    private void wings(AbstractClientPlayer player, Visuals v, long now) {
        if (wingsComing != null) {
            if (!wingsComing.isDone()) {
                return;
            }
            NativeImage image = wingsComing.join();
            wingsComing = null;
            winged = image != null;
            if (winged) {
                Pictures.upload(wingsId, image, false);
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
