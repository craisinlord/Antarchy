package com.craisinlord.antarchy.content.entity.worm;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.MucusBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class WormLoam {
    private static final TagKey<Block> DIGGABLE = TagKey.create(Registries.BLOCK, Antarchy.id("worm_diggable"));
    private static final int[] STEPS = {0, 1, -1, 2, -2, 3, -3};

    private WormLoam() {
    }

    @Nullable
    public static Vec3 surface(Level level, double x, double y, double z) {
        return floor(level, x, y, z, true);
    }

    @Nullable
    public static Vec3 ground(Level level, double x, double y, double z) {
        return floor(level, x, y, z, false);
    }

    public static boolean isRoomy(Level level, Vec3 at, double height) {
        for (double up = 0.5D; up < height; up++) {
            if (!isClear(level, at.add(0.0D, up, 0.0D))) {
                return false;
            }
        }
        return isClear(level, at.add(0.0D, height, 0.0D));
    }

    public static boolean isClear(Level level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        return level.hasChunkAt(pos) && isOpen(level, pos);
    }

    @Nullable
    private static Vec3 floor(Level level, double x, double y, double z, boolean diggable) {
        int middle = Mth.floor(y + 0.3D);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int step : STEPS) {
            pos.set(Mth.floor(x), middle + step, Mth.floor(z));
            if (!level.hasChunkAt(pos) || !isOpen(level, pos) || !isOpen(level, pos.above())) {
                continue;
            }
            BlockPos below = pos.below();
            BlockState floor = level.getBlockState(below);
            if (!diggable || floor.is(DIGGABLE)) {
                VoxelShape shape = floor.getCollisionShape(level, below);
                if (!shape.isEmpty()) {
                    return new Vec3(x, below.getY() + shape.max(Direction.Axis.Y), z);
                }
            }
        }
        return null;
    }

    private static boolean isOpen(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.getFluidState().isEmpty()) {
            return false;
        }
        VoxelShape shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() || shape.max(Direction.Axis.Y) <= 0.2D;
    }

    public static BlockState floorState(Level level, Vec3 at) {
        return level.getBlockState(BlockPos.containing(at.x, at.y - 0.2D, at.z));
    }

    public static boolean isOnSlime(Entity entity) {
        BlockState state = entity.level().getBlockState(BlockPos.containing(entity.getX(), entity.getY() + 0.01D, entity.getZ()));
        return state.getBlock() instanceof MucusBlock && state.getValue(MultifaceBlock.getFaceProperty(Direction.DOWN));
    }
}
