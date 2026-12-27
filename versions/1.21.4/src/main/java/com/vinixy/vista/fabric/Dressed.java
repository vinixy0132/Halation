package com.vinixy.vista.fabric;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** A model of the game with other surfaces. Before 1.21.5 an item is drawn from a whole model. */
public record Dressed(BakedModel body, List<BakedQuad> quads) implements BakedModel {
    private static final Map<BakedModel, List<BakedQuad>> KNOWN = new WeakHashMap<>();

    static void on(ItemStackRenderState.LayerRenderState layer, List<BakedQuad> quads, RenderType type) {
        BakedModel now = ((WeaponLayer) layer).vista$model();
        layer.setupBlockModel(new Dressed(now instanceof Dressed d ? d.body : now, quads), type);
    }

    /** All surfaces of a model, which the game keeps by the side they are on. */
    public static List<BakedQuad> of(BakedModel model) {
        if (model == null) {
            return List.of();
        }
        return model instanceof Dressed d ? d.quads : KNOWN.computeIfAbsent(model, m -> {
            List<BakedQuad> all = new ArrayList<>();
            for (Direction side : Direction.values()) {
                all.addAll(m.getQuads(null, side, RandomSource.create(42)));
            }
            all.addAll(m.getQuads(null, null, RandomSource.create(42)));
            return all;
        });
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return side == null ? quads : List.of();
    }

    @Override
    public boolean useAmbientOcclusion() {
        return body.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return body.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return body.usesBlockLight();
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return body.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return body.getTransforms();
    }
}
