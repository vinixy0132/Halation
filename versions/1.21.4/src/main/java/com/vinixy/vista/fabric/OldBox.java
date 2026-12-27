package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.fabric.mixin.WeaponStateAccessor;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** How large an item on the ground is. The game works this out itself since 1.21.5. */
final class OldBox {
    private static final AABB SMALL = new AABB(-0.125, -0.125, -0.125, 0.125, 0.125, 0.125);
    private static final Map<BakedModel, AABB> KNOWN = new WeakHashMap<>();

    private OldBox() {
    }

    static AABB of(ItemStackRenderState item) {
        WeaponStateAccessor all = (WeaponStateAccessor) item;
        AABB box = null;
        for (int i = 0; i < all.vista$count(); i++) {
            BakedModel model = ((WeaponLayer) all.vista$layers()[i]).vista$model();
            if (model != null) {
                AABB one = KNOWN.computeIfAbsent(model, OldBox::measure);
                box = box == null ? one : box.minmax(one);
            }
        }
        return box == null ? SMALL : box;
    }

    private static AABB measure(BakedModel model) {
        PoseStack pose = new PoseStack();
        model.getTransforms().getTransform(ItemDisplayContext.GROUND).apply(false, pose);
        pose.translate(-0.5F, -0.5F, -0.5F);
        List<BakedQuad> quads = Dressed.of(model);
        AABB box = null;
        for (int i = 0; i < Math.max(8, quads.size() * 4); i++) {
            // Chests and the like have no surfaces here, so they count as a whole block.
            Vector3f at = quads.isEmpty() ? new Vector3f(i & 1, i >> 1 & 1, i >> 2 & 1)
                    : Quads.position(quads.get(i / 4 % quads.size()), i % 4);
            pose.last().pose().transformPosition(at);
            AABB point = new AABB(at.x, at.y, at.z, at.x, at.y, at.z);
            box = box == null ? point : box.minmax(point);
        }
        return box;
    }
}
