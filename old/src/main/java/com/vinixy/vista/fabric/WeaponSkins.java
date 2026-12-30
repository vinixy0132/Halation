package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.Finish;
import com.vinixy.vista.core.FinishPaint;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.WeaponPlate;
import com.vinixy.vista.core.Weapons;
import com.vinixy.vista.core.Weapons.Kind;
import com.vinixy.vista.fabric.mixin.WeaponSpriteAccessor;
import com.vinixy.vista.fabric.mixin.WeaponStateAccessor;
import com.vinixy.vista.fabric.mixin.WeaponTridentAccessor;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.object.projectile.TridentModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.TridentSpecialRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Util;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.slf4j.LoggerFactory;

/** Puts painted finishes on your own weapons while they are drawn. The items themselves are never touched. */
public final class WeaponSkins {
    private static final long KEEP_MILLIS = 30_000;

    /** One finish on one picture of the game. small: for icons, and for knives seen from outside. */
    private record Skin(Object picture, Kind kind, Finish finish, int seed, int wear, boolean small) {
    }

    /** The surfaces of an item, known by the first of them, with one finish. */
    private record Dress(BakedQuad first, int count, Skin skin) {
        // The game keeps the surfaces of each model; comparing hundreds of them for every picture would be slow.
        @Override
        public boolean equals(Object o) {
            return o instanceof Dress d && d.first == first && d.count == count && d.skin.equals(skin);
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(first) * 31 + skin.hashCode();
        }
    }

    /** Surfaces with a texture of their own. Here an item needs one layer for each. */
    private record Sheet(RenderType type, List<BakedQuad> quads) {
        void on(ItemStackRenderState.LayerRenderState layer) {
            List<BakedQuad> all = layer.prepareQuadList();
            all.clear();
            all.addAll(quads);
            layer.setRenderType(type);
        }
    }

    /** The surfaces with the finish, the ones that shine by themselves and those that stay as they are. */
    private record Surfaces(Sheet painted, Sheet glowing, List<BakedQuad> plain, WeaponShine shine) {
    }

    private record Picture(int[] pixels, int width) {
    }

    private record Engraving(Skin skin, String name, int kills) {
    }

    private static final Map<Skin, WeaponTexture> TEXTURES = new HashMap<>();
    private static final Map<Dress, Surfaces> SURFACES = new HashMap<>();
    private static final Map<Engraving, List<Sheet>> PLATES = new HashMap<>();
    private static final Map<Engraving, WeaponKnife.Plate> KNIFE_PLATES = new HashMap<>();
    private static final List<Identifier> PLATE_TEXTURES = new ArrayList<>();
    /** The pictures each knife was shown with last. */
    private static final Map<Knife, WeaponTexture> HANDS = new EnumMap<>(Knife.class);
    private static final Map<Knife, WeaponTexture> ICONS = new EnumMap<>(Knife.class);
    private static int plates;
    private static long cleaned;

    private WeaponSkins() {
    }

    /** What sort of weapon an item is, or null for everything else. */
    static Kind kind(ItemStack item) {
        return item.isEmpty() ? null : item.is(ItemTags.SWORDS) ? Kind.SWORD : item.is(ItemTags.AXES) ? Kind.AXE
                : item.is(Items.MACE) ? Kind.MACE : item.is(Items.TRIDENT) ? Kind.TRIDENT
                : item.is(ItemTags.SPEARS) ? Kind.SPEAR : item.is(Items.BOW) ? Kind.BOW
                : item.is(Items.CROSSBOW) ? Kind.CROSSBOW : item.is(ItemTags.PICKAXES) || item.is(ItemTags.SHOVELS)
                || item.is(ItemTags.HOES) ? Kind.TOOL : null;
    }

    /** Called for every item in the game right before it is drawn. Leaves all but your own weapons alone. */
    public static void dress(ItemStackRenderState state, ItemStack item, ItemDisplayContext context, ItemOwner owner) {
        Weapons weapons = VistaClient.settings().weapons;
        LocalPlayer player = Minecraft.getInstance().player;
        if (!weapons.enabled || player == null) {
            return;
        }
        boolean icon = context == ItemDisplayContext.GUI;
        boolean outside = context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        if (icon ? !weapons.icons : owner != player || (outside ? !weapons.outside : !context.firstPerson())) {
            return;
        }
        Kind kind = kind(item);
        if (kind == null || !changed(weapons, kind) || icon && !mine(player, item)) {
            return;
        }
        boolean small = icon && Minecraft.getInstance().getWindow().getGuiScale() < 4;
        WeaponStateAccessor layers = (WeaponStateAccessor) state;
        int count = layers.vista$count();
        if (kind == Kind.SWORD && weapons.knife != Knife.NONE && count > 0) {
            knife(state, layers.vista$layers()[0], weapons, icon ? WeaponKnife.Where.ICON
                    : !outside ? WeaponKnife.Where.HAND : context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                    ? WeaponKnife.Where.OUTSIDE_LEFT : WeaponKnife.Where.OUTSIDE);
            return;
        }
        for (int i = 0; i < count; i++) {
            // Read again each time: adding a layer can replace the list.
            ItemStackRenderState.LayerRenderState layer = layers.vista$layers()[i];
            WeaponLayer access = (WeaponLayer) layer;
            if (access.vista$special() instanceof TridentSpecialRenderer trident) {
                trident(state, layer, trident, weapons);
            } else if (access.vista$special() == null && !access.vista$quads().isEmpty()) {
                flat(state, layer, access, weapons, kind, small, icon);
            }
        }
    }

    /** Whether a weapon looks different from the game's own. */
    static boolean changed(Weapons weapons, Kind kind) {
        return weapons.finish(kind) != Finish.NONE || kind == Kind.SWORD && weapons.knife != Knife.NONE;
    }

    /** The very same stack that lies in your inventory, not one that merely looks like it. */
    private static boolean mine(LocalPlayer player, ItemStack item) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) == item) {
                return true;
            }
        }
        return player.containerMenu.getCarried() == item;
    }

    private static Skin skin(Object picture, Kind kind, Weapons w, boolean small) {
        return new Skin(picture, kind, w.finish(kind), w.seed, (int) Math.round(w.wear * 100), small);
    }

    private static WeaponTexture texture(Skin s, Supplier<FinishPaint> prepare) {
        clean();
        WeaponTexture before = TEXTURES.get(s);
        if (before != null && before.dropped()) {
            drop(s, before);
            TEXTURES.remove(s);
        }
        WeaponTexture texture = TEXTURES.computeIfAbsent(s, k -> new WeaponTexture(prepare, k.finish.loop, k.small));
        texture.show();
        return texture;
    }

    private static void flat(ItemStackRenderState state, ItemStackRenderState.LayerRenderState layer, WeaponLayer access,
                             Weapons weapons, Kind kind, boolean small, boolean icon) {
        List<BakedQuad> quads = access.vista$quads();
        TextureAtlasSprite sprite = quads.getFirst().sprite();
        Skin skin = skin(sprite, kind, weapons, small);
        WeaponTexture texture = texture(skin, () -> paint(sprite, skin));
        if (texture.paint() == null) {
            // Not painted yet. An icon has to be drawn again soon instead of staying plain.
            state.setAnimated();
            state.appendModelIdentityElement(skin.toString() + " waiting");
            return;
        }
        Surfaces surfaces = SURFACES.computeIfAbsent(new Dress(quads.getFirst(), quads.size(), skin),
                d -> surfaces(quads, sprite, texture));
        surfaces.painted.on(layer);
        if (!surfaces.plain.isEmpty()) {
            extra(state, layer, new Sheet(Sheets.translucentItemSheet(), surfaces.plain));
        }
        if (!weapons.glint) {
            layer.setFoilType(ItemStackRenderState.FoilType.NONE);
        }
        state.appendModelIdentityElement(skin);
        if (texture.fresh()) {
            state.setAnimated();
        }
        if (texture.glows()) {
            extra(state, layer, surfaces.glowing);
        }
        if (!icon) {
            access.vista$shine(weapons.shine ? surfaces.shine : null);
            plates(state, layer, weapons, skin, texture);
        }
    }

    private static void extra(ItemStackRenderState state, ItemStackRenderState.LayerRenderState layer, Sheet sheet) {
        ItemStackRenderState.LayerRenderState more = state.newLayer();
        ((WeaponLayer) more).vista$sameplace(layer);
        sheet.on(more);
    }

    private static FinishPaint paint(TextureAtlasSprite sprite, Skin skin) {
        NativeImage image = ((WeaponSpriteAccessor) sprite.contents()).vista$image();
        return new FinishPaint(pixels(image, sprite.contents().width()), sprite.contents().width(), skin.kind, skin.finish,
                skin.seed, skin.wear / 100.0);
    }

    /** The first square of a picture; the others below it are later moments of an animated one. */
    private static int[] pixels(NativeImage image, int width) {
        int[] out = new int[width * width];
        for (int i = 0; i < out.length; i++) {
            out[i] = i / width < image.getHeight() ? image.getPixel(i % width, i / width) : 0;
        }
        return out;
    }

    private static Surfaces surfaces(List<BakedQuad> quads, TextureAtlasSprite sprite, WeaponTexture texture) {
        List<BakedQuad> painted = new ArrayList<>();
        List<BakedQuad> glowing = new ArrayList<>();
        List<BakedQuad> plain = new ArrayList<>();
        for (BakedQuad q : quads) {
            if (q.sprite() == sprite) {
                painted.add(moved(q, sprite, false));
                glowing.add(moved(q, sprite, true));
            } else {
                plain.add(q);
            }
        }
        return new Surfaces(new Sheet(RenderTypes.entityCutout(texture.color), painted), glowing(texture.glow, glowing),
                plain, new WeaponShine(texture.paint()));
    }

    private static Sheet glowing(Identifier texture, List<BakedQuad> quads) {
        return new Sheet(RenderTypes.itemEntityTranslucentCull(texture), quads);
    }

    /**
     * The same surface with its picture taken from a texture of its own instead of from a corner of the shared one. What
     * shines by itself counts as facing up, or it would be shaded like a side that lies in the dark.
     */
    private static BakedQuad moved(BakedQuad q, TextureAtlasSprite s, boolean light) {
        long[] uv = new long[4];
        for (int i = 0; i < 4; i++) {
            float u = (UVPair.unpackU(q.packedUV(i)) - s.getU0()) / (s.getU1() - s.getU0());
            float v = (UVPair.unpackV(q.packedUV(i)) - s.getV0()) / (s.getV1() - s.getV0());
            uv[i] = UVPair.pack(Math.clamp(u, 0, 1), Math.clamp(v, 0, 1));
        }
        return new BakedQuad(q.position0(), q.position1(), q.position2(), q.position3(), uv[0], uv[1], uv[2], uv[3], -1,
                light ? Direction.UP : q.direction(), s, q.shade(), light ? 15 : q.lightEmission());
    }

    // ---- The plate with the number of kills and the name

    private static void plates(ItemStackRenderState state, ItemStackRenderState.LayerRenderState layer, Weapons weapons,
                               Skin skin, WeaponTexture texture) {
        String name = weapons.plateName();
        if (!weapons.counter && name.isEmpty()) {
            return;
        }
        Engraving engraving = new Engraving(skin, name, weapons.counter ? weapons.kills(skin.kind) : -1);
        List<Sheet> plate = PLATES.get(engraving);
        if (plate == null) {
            if (PLATES.size() > 40) {
                forgetPlates();
            }
            plate = plate(engraving, texture.paint());
            PLATES.put(engraving, plate);
        }
        for (Sheet sheet : plate) {
            extra(state, layer, sheet);
        }
    }

    /** The number is on the front and the name on the back. With only one of them it is on both sides. */
    private static List<Sheet> plate(Engraving e, FinishPaint paint) {
        WeaponPlate.Picture number = e.kills < 0 ? null : WeaponPlate.counter(e.kills, e.skin.finish);
        WeaponPlate.Picture name = e.name.isEmpty() ? null : WeaponPlate.name(e.name, e.skin.finish);
        List<Sheet> out = new ArrayList<>();
        TextureAtlasSprite sprite = (TextureAtlasSprite) e.skin.picture;
        for (int side = 1; side >= -1; side -= 2) {
            WeaponPlate.Picture p = side > 0 ? number != null ? number : name : name != null ? name : number;
            if (!out.isEmpty() && (number == null || name == null)) {
                plateSide(out.getFirst().quads, p, paint, side, sprite, false);
                continue;
            }
            Identifier color = VistaClient.id("weapon/plate" + plates++);
            Identifier glow = VistaClient.id("weapon/plate" + plates++);
            Pictures.upload(color, p.color(), p.width(), p.height(), false);
            Pictures.upload(glow, p.glow(), p.width(), p.height(), false);
            PLATE_TEXTURES.add(color);
            PLATE_TEXTURES.add(glow);
            Sheet metal = new Sheet(RenderTypes.entityCutout(color), new ArrayList<>());
            Sheet light = glowing(glow, new ArrayList<>());
            plateSide(metal.quads, p, paint, side, sprite, false);
            plateSide(light.quads, p, paint, side, sprite, true);
            out.add(metal);
            out.add(light);
        }
        return out;
    }

    private static void plateSide(List<BakedQuad> out, WeaponPlate.Picture p, FinishPaint paint, int side,
                                  TextureAtlasSprite sprite, boolean light) {
        // The plate's pixels are a little smaller than those of the finish, which are a 64th of the item.
        double pixel = p.width() > 34 ? 0.52 : 0.7;
        double[] at = paint.plate(p.width() * pixel, p.height() * pixel);
        if (at == null) {
            return;
        }
        double half = p.width() * pixel * at[2] / 128;
        double high = p.height() * pixel * at[2] / 128;
        if (paint.mirrored()) {
            half /= 2;
            high /= 2;
        }
        // Read from the tip towards the hand, because the tip points to the left when you look at the weapon.
        double r = Math.sqrt(0.5);
        double rx = paint.mirrored() ? r : -r;
        double ry = -r;
        double ux = side * -ry;
        double uy = side * rx;
        double low = 0.5 + side * 0.03;
        double top = 0.5 + side * (0.5 / 16 + 0.013);
        double[][] corner = new double[4][];
        for (int k = 0; k < 4; k++) {
            double a = k == 1 || k == 2 ? half : -half;
            double b = k < 2 ? -high : high;
            corner[k] = new double[] {at[0] + rx * a + ux * b, 1 - at[1] + ry * a + uy * b};
        }
        out.add(new BakedQuad(point(corner[0], top), point(corner[1], top), point(corner[2], top), point(corner[3], top),
                UVPair.pack(0, 1), UVPair.pack(1, 1), UVPair.pack(1, 0), UVPair.pack(0, 0), -1,
                light ? Direction.UP : side > 0 ? Direction.SOUTH : Direction.NORTH, sprite, true, light ? 15 : 0));
        if (light) {
            return;
        }
        // Its rim, in the colour of its frame.
        float u = 3.5F / p.width();
        float v = 1.5F / p.height();
        for (int k = 0; k < 4; k++) {
            double[] a = corner[k];
            double[] b = corner[(k + 1) % 4];
            out.add(new BakedQuad(point(a, low), point(b, low), point(b, top), point(a, top),
                    UVPair.pack(u, v), UVPair.pack(u, v), UVPair.pack(u, v), UVPair.pack(u, v), -1,
                    k % 2 == 0 ? Direction.DOWN : Direction.EAST, sprite, true, 0));
        }
    }

    private static Vector3fc point(double[] xy, double z) {
        return new Vector3f((float) xy[0], (float) xy[1], (float) z);
    }

    // ---- The knives

    private static void knife(ItemStackRenderState state, ItemStackRenderState.LayerRenderState layer, Weapons weapons,
                              WeaponKnife.Where where) {
        Knife knife = weapons.knife;
        Skin skin = skin(knife, Kind.SWORD, weapons, where != WeaponKnife.Where.HAND);
        WeaponTexture wanted = texture(skin, () -> FinishPaint.knife(knife, skin.finish, skin.seed, skin.wear / 100.0,
                skin.small));
        WeaponTexture texture = wanted;
        if (wanted.paint() != null) {
            (skin.small ? ICONS : HANDS).put(knife, wanted);
        } else {
            state.setAnimated();
            state.appendModelIdentityElement(skin + " waiting");
            // The knife keeps its last colours for that moment instead of turning into a sword.
            texture = last(knife, skin.small);
            if (texture == null) {
                return;
            }
            texture.show();
        }
        WeaponKnife.Plate number = null;
        WeaponKnife.Plate name = null;
        if (where != WeaponKnife.Where.ICON) {
            number = weapons.counter ? engraved(new Engraving(skin, "", weapons.kills(Kind.SWORD))) : null;
            String text = weapons.plateName();
            name = text.isEmpty() ? null : engraved(new Engraving(skin, text, -1));
        }
        state.appendModelIdentityElement(skin);
        if (texture.fresh()) {
            state.setAnimated();
        }
        layer.setupSpecialModel(new WeaponKnife(knife, texture, where, skin.finish == Finish.NONE, weapons.shine,
                weapons.glint, number != null ? number : name, name != null ? name : number), null);
    }

    /** What a knife looked like before, if possible at the same size, or null. */
    private static WeaponTexture last(Knife knife, boolean small) {
        WeaponTexture own = (small ? ICONS : HANDS).get(knife);
        WeaponTexture found = own != null && !own.closed() ? own : (small ? HANDS : ICONS).get(knife);
        return found == null || found.closed() ? null : found;
    }

    private static WeaponKnife.Plate engraved(Engraving e) {
        WeaponKnife.Plate known = KNIFE_PLATES.get(e);
        if (known == null) {
            if (KNIFE_PLATES.size() > 20) {
                forgetPlates();
            }
            WeaponPlate.Picture p = e.kills < 0 ? WeaponPlate.name(e.name, e.skin.finish)
                    : WeaponPlate.counter(e.kills, e.skin.finish);
            known = new WeaponKnife.Plate(VistaClient.id("weapon/plate" + plates++), VistaClient.id("weapon/plate" + plates++),
                    p.width(), p.height());
            Pictures.upload(known.color(), p.color(), p.width(), p.height(), false);
            Pictures.upload(known.glow(), p.glow(), p.width(), p.height(), false);
            PLATE_TEXTURES.add(known.color());
            PLATE_TEXTURES.add(known.glow());
            KNIFE_PLATES.put(e, known);
        }
        return known;
    }

    // ---- The trident, whose model in the hand is not flat

    private static void trident(ItemStackRenderState state, ItemStackRenderState.LayerRenderState layer,
                                TridentSpecialRenderer original, Weapons weapons) {
        Skin skin = skin("trident", Kind.TRIDENT, weapons, false);
        WeaponTexture texture = texture(skin, () -> {
            Picture item = read(TridentModel.TEXTURE);
            return FinishPaint.trident(item.pixels, item.width, skin.finish, skin.seed, skin.wear / 100.0);
        });
        if (texture.paint() == null) {
            return;
        }
        state.appendModelIdentityElement(skin);
        TridentModel model = ((WeaponTridentAccessor) original).vista$model();
        layer.setupSpecialModel(new Trident(model, original, texture, weapons.glint), null);
    }

    private record Trident(TridentModel model, TridentSpecialRenderer original, WeaponTexture texture, boolean glint)
            implements NoDataSpecialModelRenderer {
        @Override
        public void submit(ItemDisplayContext context, PoseStack pose, SubmitNodeCollector collector, int light,
                           int overlay, boolean foil, int outline) {
            pose.pushPose();
            pose.scale(1, -1, -1);
            collector.submitModelPart(model.root(), pose, model.renderType(texture.color), light, overlay, null, false,
                    foil && glint, -1, null, outline);
            if (texture.glows()) {
                collector.submitModelPart(model.root(), pose, RenderTypes.entityTranslucentEmissive(texture.glow),
                        LightTexture.FULL_BRIGHT, overlay, null, false, false, -1, null, outline);
            }
            pose.popPose();
        }

        @Override
        public void getExtents(Consumer<Vector3fc> out) {
            original.getExtents(out);
        }
    }

    // ---- Keeping house

    private static void clean() {
        long now = Util.getMillis();
        if (now - cleaned < 5000) {
            return;
        }
        cleaned = now;
        TEXTURES.entrySet().removeIf(e -> {
            if (now - e.getValue().lastUse < KEEP_MILLIS) {
                return false;
            }
            drop(e.getKey(), e.getValue());
            return true;
        });
    }

    private static void drop(Skin skin, WeaponTexture texture) {
        texture.close();
        SURFACES.keySet().removeIf(d -> d.skin.equals(skin));
    }

    private static void forgetPlates() {
        PLATE_TEXTURES.forEach(Minecraft.getInstance().getTextureManager()::release);
        PLATE_TEXTURES.clear();
        PLATES.clear();
        KNIFE_PLATES.clear();
    }

    /** Resource packs changed, so every picture may be another one. */
    static void forget() {
        TEXTURES.values().forEach(WeaponTexture::close);
        TEXTURES.clear();
        SURFACES.clear();
        forgetPlates();
    }

    // ---- For the menu

    /**
     * A finish on a typical weapon of a kind as a square picture for a tile, or null while it is still being painted. Ask
     * again every frame; finishes that move do so in the tile as well. Also works while no world is open.
     */
    static Identifier tile(Kind kind, Finish finish, int seed, double wear) {
        Skin skin = new Skin("tile", kind, finish, seed, (int) Math.round(wear * 100), false);
        WeaponTexture texture = texture(skin, () -> {
            Picture item = read(Identifier.withDefaultNamespace("textures/item/" + switch (kind) {
                case SWORD -> "diamond_sword";
                case AXE -> "diamond_axe";
                case MACE -> "mace";
                case TRIDENT -> "trident";
                case SPEAR -> "diamond_spear";
                case BOW -> "bow";
                case CROSSBOW -> "crossbow_standby";
                case TOOL -> "diamond_pickaxe";
            } + ".png"));
            return new FinishPaint(item.pixels, item.width, kind, finish, seed, skin.wear / 100.0);
        });
        return texture.paint() == null ? null : texture.color;
    }

    /** A picture from the resource packs in use. */
    private static Picture read(Identifier file) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(file);
             NativeImage image = NativeImage.read(in)) {
            return new Picture(pixels(image, image.getWidth()), image.getWidth());
        } catch (IOException e) {
            throw new IllegalStateException("No picture " + file, e);
        }
    }
}
