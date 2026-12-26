package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.vinixy.vista.core.Surfaces;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps the picture of what the blocks around the player are made of (see Surfaces) up to date. Only a few groups of
 * blocks are read each frame: missing ones first, then those that have not been looked at for longest.
 */
final class BlockMap {
    /** Groups read at most in one frame while the picture is still being filled. */
    private static final int HURRY = 6;
    private static final int NEAR_PER_SECOND = 90;
    private static final int FAR_PER_SECOND = 40;
    private static final int OUTSIDE = Surfaces.lit(0, 15, 0);

    private final long[] held = new long[Surfaces.GROUPS];
    private final long[] read = new long[Surfaces.GROUPS];
    private final long[] wanted = new long[Surfaces.GROUPS];
    private final int[] steps = new int[Surfaces.GROUPS];
    private final Map<BlockState, Integer> known = new IdentityHashMap<>();
    private final BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos();
    private ClientLevel level;
    private NativeImage tile;
    private GpuTexture texture;
    private GpuTextureView view;
    private long count;
    private double near;
    private double far;

    GpuTextureView view() {
        return view;
    }

    /** Reads what has changed. Must not be called while something is being drawn. */
    void update(ClientLevel now, Vec3 camera, float seconds) {
        if (texture == null) {
            texture = RenderSystem.getDevice().createTexture("Vista blocks", GpuTexture.USAGE_COPY_DST
                    | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, Surfaces.SIZE, Surfaces.SIZE, 1, 1);
            view = RenderSystem.getDevice().createTextureView(texture);
            tile = new NativeImage(Surfaces.TILE, Surfaces.TILE, false);
        }
        if (now != level) {
            level = now;
            Arrays.fill(held, Long.MIN_VALUE);
        }
        int x0 = first(camera.x, Surfaces.WIDE);
        int y0 = first(camera.y, Surfaces.HIGH);
        int z0 = first(camera.z, Surfaces.WIDE);
        int cx = SectionPos.blockToSectionCoord(camera.x);
        int cy = SectionPos.blockToSectionCoord(camera.y);
        int cz = SectionPos.blockToSectionCoord(camera.z);
        for (int i = 0; i < Surfaces.GROUPS; i++) {
            int x = x0 + i % Surfaces.WIDE;
            int y = y0 + i / (Surfaces.WIDE * Surfaces.WIDE);
            int z = z0 + i / Surfaces.WIDE % Surfaces.WIDE;
            int g = Surfaces.group(x, y, z);
            wanted[g] = SectionPos.asLong(x, y, z);
            steps[g] = Math.max(Math.abs(x - cx), Math.max(Math.abs(y - cy), Math.abs(z - cz)));
        }
        int filled = 0;
        while (filled < HURRY) {
            int next = -1;
            for (int g = 0; g < Surfaces.GROUPS; g++) {
                if (held[g] != wanted[g] && (next < 0 || steps[g] < steps[next])) {
                    next = g;
                }
            }
            if (next < 0) {
                break;
            }
            fill(next);
            filled++;
        }
        if (filled > 0) {
            return;
        }
        near = Math.min(3, near + seconds * NEAR_PER_SECOND);
        far = Math.min(2, far + seconds * FAR_PER_SECOND);
        for (; near >= 1; near--) {
            fill(oldest(true));
        }
        for (; far >= 1; far--) {
            fill(oldest(false));
        }
    }

    void close() {
        if (texture != null) {
            view.close();
            texture.close();
            tile.close();
            texture = null;
            view = null;
            level = null;
        }
    }

    private static int first(double camera, int groups) {
        return (int) Math.floor((camera - groups * 8 + 8) / 16);
    }

    private int oldest(boolean close) {
        int oldest = -1;
        for (int g = 0; g < Surfaces.GROUPS; g++) {
            if (steps[g] <= 1 == close && (oldest < 0 || read[g] < read[oldest])) {
                oldest = g;
            }
        }
        return oldest;
    }

    private void fill(int g) {
        long section = wanted[g];
        held[g] = section;
        read[g] = ++count;
        int sx = SectionPos.x(section);
        int sy = SectionPos.y(section);
        int sz = SectionPos.z(section);
        ChunkAccess chunk = level.getChunk(sx, sz, ChunkStatus.FULL, false);
        int index = level.getSectionIndexFromSectionY(sy);
        LevelChunkSection blocks = chunk == null || index < 0 || index >= chunk.getSections().length ? null
                : chunk.getSection(index);
        boolean empty = blocks == null || blocks.hasOnlyAir();
        if (chunk == null) {
            for (int i = 0; i < Surfaces.TILE * Surfaces.TILE; i++) {
                tile.setPixel(i % Surfaces.TILE, i / Surfaces.TILE, OUTSIDE);
            }
        } else {
            SectionPos at = SectionPos.of(sx, sy, sz);
            LayerLightEventListener sky = level.getLightEngine().getLayerListener(LightLayer.SKY);
            LayerLightEventListener lamp = level.getLightEngine().getLayerListener(LightLayer.BLOCK);
            DataLayer skies = sky.getDataLayerData(at);
            DataLayer lamps = lamp.getDataLayerData(at);
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    // Without own values the light is the same all the way up.
                    spot.set(at.minBlockX() + x, at.minBlockY(), at.minBlockZ() + z);
                    int above = skies == null ? sky.getLightValue(spot) : 0;
                    for (int y = 0; y < 16; y++) {
                        int p = Surfaces.pixel(x, y, z);
                        tile.setPixel(p % Surfaces.TILE, p / Surfaces.TILE, Surfaces.lit(empty ? 0
                                        : known.computeIfAbsent(blocks.getBlockState(x, y, z), BlockMap::matter),
                                skies == null ? above : skies.get(x, y, z), lamps == null ? 0 : lamps.get(x, y, z)));
                    }
                }
            }
        }
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, tile, 0, 0,
                g % 16 * Surfaces.TILE, g / 16 * Surfaces.TILE);
    }

    private static int matter(BlockState state) {
        if (state.isAir()) {
            return 0;
        }
        boolean liquid = state.getBlock() instanceof LiquidBlock;
        boolean open = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
        boolean water = state.getFluidState().is(FluidTags.WATER) && (liquid || open);
        return Surfaces.block(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), water, state.isSolidRender(),
                state.is(BlockTags.LEAVES), state.getBlock() instanceof StairBlock || state.getBlock() instanceof SlabBlock,
                open && !liquid);
    }
}
