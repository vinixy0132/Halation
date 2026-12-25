package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Ground;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Looks up the blocks that effects lie on and the ones above them. */
final class RealGround implements Ground {
    private static final double HIGHEST = 14;
    /** Beside the middle, a ceiling also counts this far away. */
    private static final double BESIDE = 0.8;

    /** What was found this tick, because auras ask again every frame. */
    private final Long2DoubleOpenHashMap known = new Long2DoubleOpenHashMap();
    private double height = Double.NaN;

    void nextTick() {
        known.clear();
    }

    @Override
    public double top(double x, double y, double z) {
        if (y != height) {
            known.clear();
            height = y;
        }
        long key = BlockPos.asLong(Mth.floor(x * 2), 0, Mth.floor(z * 2));
        if (known.containsKey(key)) {
            return known.get(key);
        }
        double found = look(x, y, z);
        known.put(key, found);
        return found;
    }

    private static double look(double x, double y, double z) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return y;
        }
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(Mth.floor(x), 0, Mth.floor(z));
        int last = Mth.floor(y - BELOW);
        for (int by = Mth.floor(y + ABOVE); by >= last; by--) {
            double top = by + top(level, at.setY(by), x - at.getX(), z - at.getZ());
            if (top > y + ABOVE) {
                return Double.NaN;
            }
            if (top > by) {
                return top < y - BELOW ? Double.NEGATIVE_INFINITY : top;
            }
        }
        return Double.NEGATIVE_INFINITY;
    }

    /** How high a block is at this place within it, 0 when there is nothing. */
    private static double top(Level level, BlockPos at, double x, double z) {
        BlockState state = level.getBlockState(at);
        if (state.isAir()) {
            return 0;
        }
        // Feet sink into thin snow, but nobody would see an effect in there.
        VoxelShape shape = state.getBlock() instanceof SnowLayerBlock ? state.getShape(level, at, CollisionContext.empty())
                : state.getCollisionShape(level, at);
        double top = 0;
        if (!shape.isEmpty()) {
            for (AABB box : shape.toAabbs()) {
                if (x >= box.minX && x <= box.maxX && z >= box.minZ && z <= box.maxZ) {
                    top = Math.max(top, box.maxY);
                }
            }
        }
        FluidState fluid = state.getFluidState();
        return fluid.isEmpty() ? top : Math.max(top, fluid.getHeight(level, at));
    }

    @Override
    public double room(double x, double y, double z) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return Double.POSITIVE_INFINITY;
        }
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i < 5; i++) {
            Vec3 from = new Vec3(x + (i == 1 ? BESIDE : i == 2 ? -BESIDE : 0), y + 1.2, z + (i == 3 ? BESIDE : i == 4 ? -BESIDE : 0));
            BlockHitResult hit = level.clip(new ClipContext(from, from.add(0, HIGHEST, 0), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() != HitResult.Type.MISS && !hit.isInside()) {
                least = Math.min(least, hit.getLocation().y - y);
            }
        }
        return least;
    }
}
