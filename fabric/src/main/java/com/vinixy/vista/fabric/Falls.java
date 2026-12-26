package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.Tumble;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.Util;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/** Dropped things that tumble while they fall and then lie on the ground. Only how they look: where they are stays the same. */
public final class Falls {
    /** As in the game: the pieces of a stack this thin lie on top of each other. */
    private static final double PILED = 0.0625;
    /** Something this much thinner one way than the others does not come to rest on its edge. */
    private static final double THIN = 0.6;
    /** How far apart the game puts the pictures of a stack, in their thickness. */
    private static final double APART = 1.5;
    /** Keeps the lowest side of a block out of the ground it lies on. */
    private static final double ABOVE = 0.004;

    /** What the picture of an item remembers, added to the game's own. */
    public interface State {
        void vista$falls(Tumble how, boolean swims);

        Tumble vista$tumble();

        boolean vista$swims();
    }

    private static final Map<ItemEntity, Tumble> ALL = new WeakHashMap<>();

    private Falls() {
    }

    /** Like the picture of a sword, or a shield: upright until it is laid down. */
    private static boolean stands(AABB box) {
        return box.getZsize() < THIN * Math.min(box.getXsize(), box.getYsize());
    }

    /** Like a slab or a carpet. */
    private static boolean low(AABB box) {
        return box.getYsize() < THIN * Math.min(box.getXsize(), box.getZsize());
    }

    public static void read(ItemEntity item, ItemEntityRenderState state) {
        State mine = (State) state;
        if (!VistaClient.settings().feel.items) {
            mine.vista$falls(null, false);
            return;
        }
        boolean swims = item.isInWater() || item.isInLava();
        Tumble how = ALL.computeIfAbsent(item, i -> {
            AABB box = state.item.getModelBoundingBox();
            return new Tumble(i.getId(), stands(box) || low(box));
        });
        how.advance(Util.getMillis() / 1000.0, item.onGround() || swims);
        mine.vista$falls(how, swims);
    }

    public static boolean falling(ItemEntityRenderState state) {
        return ((State) state).vista$tumble() != null;
    }

    /** Puts an item where it lies. False when the game should let it float and turn as always. */
    public static boolean place(PoseStack pose, ItemEntityRenderState state) {
        State mine = (State) state;
        Tumble how = mine.vista$tumble();
        if (how == null) {
            return false;
        }
        AABB box = state.item.getModelBoundingBox();
        boolean flat = stands(box);
        double thick = box.getZsize() * (box.getZsize() <= PILED ? 1 + APART * (state.count - 1) : 1);
        double high = flat ? thick : box.getYsize();
        double deep = flat ? box.getYsize() : thick;
        double rock = 0;
        double up = Tumble.below(how.pitch(), high, deep) + ABOVE;
        if (mine.vista$swims()) {
            double t = state.ageInTicks / 20.0 + state.bobOffset;
            rock = Math.toRadians(5 * Math.sin(t * 1.9));
            up += 0.02 * Math.sin(t * 2.6);
        }
        // What stands upright is laid down with a quarter turn more.
        double pitch = Math.toRadians(how.pitch() + (flat ? 90 : 0));
        pose.translate(0, up, 0);
        pose.mulPose(new Matrix4f().rotateY((float) Math.toRadians(how.yaw())).rotateZ((float) rock).rotateX((float) (pitch + rock)));
        pose.translate(-(box.minX + box.maxX) / 2, -(box.minY + box.maxY) / 2, -(box.minZ + box.maxZ) / 2);
        return true;
    }
}
