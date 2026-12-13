package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchyGameRules;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class HerculesTerrain {
    private static final double LEVEL_TOLERANCE = 1.6D;
    private static final int LANE_HEIGHT = 4;
    private static final int LOUD_BREAKS = 10;

    private final HerculesBeetleEntity boss;
    private final ServerLevel level;
    private final LongSet dug = new LongOpenHashSet();

    HerculesTerrain(HerculesBeetleEntity boss, ServerLevel level) {
        this.boss = boss;
        this.level = level;
    }

    void forgetDug() {
        this.dug.clear();
    }

    private static boolean allowed(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && level.getGameRules().getBoolean(AntarchyGameRules.RULE_DO_HERCULES_BEETLE_GREIFING);
    }

    boolean breaking() {
        return !this.boss.isGlimmerEcho() && allowed(this.level);
    }

    static double ragged(int x, int z) {
        return Mth.frac(Math.sin(x * 12.9898D + z * 78.233D) * 43758.5453D) - 0.5D;
    }

    void hole(Vec3 at, double radius) {
        if (!this.breaking()) {
            return;
        }
        for (int x = Mth.floor(at.x - radius) - 1; x <= Mth.floor(at.x + radius) + 1; x++) {
            for (int z = Mth.floor(at.z - radius) - 1; z <= Mth.floor(at.z + radius) + 1; z++) {
                if (Math.hypot(x + 0.5D - at.x, z + 0.5D - at.z) < radius + 0.6D * ragged(x, z)) {
                    this.dig(x, z, at.y);
                }
            }
        }
    }

    void shred(Vec3 at, double radius, int height) {
        if (!this.breaking()) {
            return;
        }
        this.hole(at, radius);
        int low = Mth.floor(at.y + 0.51D);
        int loud = 0;
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(at.x - radius) - 1, low, Mth.floor(at.z - radius) - 1,
                Mth.floor(at.x + radius) + 1, low + height - 1, Mth.floor(at.z + radius) + 1)) {
            if (Math.hypot(pos.getX() + 0.5D - at.x, pos.getZ() + 0.5D - at.z) >= radius + 0.6D * ragged(pos.getX(), pos.getZ())) {
                continue;
            }
            BlockState state = this.level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() || !this.breakable(state, pos)) {
                continue;
            }
            if (loud < LOUD_BREAKS) {
                this.level.destroyBlock(pos, true, this.boss);
                loud++;
            } else {
                Block.dropResources(state, this.level, pos, null, this.boss, ItemStack.EMPTY);
                this.level.removeBlock(pos, false);
            }
        }
    }

    private void dig(int x, int z, double floorY) {
        long column = ChunkPos.asLong(x, z);
        int y = GroundSurface.topBlock(this.level, x, z, floorY);
        if (y == GroundSurface.NONE || Math.abs(y + 1.0D - floorY) > LEVEL_TOLERANCE || this.dug.contains(column)) {
            return;
        }
        BlockPos pos = new BlockPos(x, y, z);
        BlockPos below = pos.below();
        BlockState state = this.level.getBlockState(pos);
        if (!this.diggable(state, pos) || !this.level.getBlockState(below).isCollisionShapeFullBlock(this.level, below) || !this.clearPlants(pos.above())) {
            return;
        }
        Block.dropResources(state, this.level, pos, null, this.boss, ItemStack.EMPTY);
        this.level.removeBlock(pos, false);
        this.dug.add(column);
    }

    private boolean diggable(BlockState state, BlockPos pos) {
        return state.isCollisionShapeFullBlock(this.level, pos)
                && state.getFluidState().isEmpty()
                && this.breakable(state, pos);
    }

    private boolean breakable(BlockState state, BlockPos pos) {
        return !state.is(AntarchyTags.Blocks.HERCULES_BEETLE_CHARGE_IMMUNE_BLOCKS)
                && !state.hasBlockEntity()
                && state.getDestroySpeed(this.level, pos) >= 0.0F;
    }

    private boolean clearPlants(BlockPos above) {
        BlockState state = this.level.getBlockState(above);
        if (state.isAir()) {
            return true;
        }
        if (!state.getFluidState().isEmpty() || !this.breakable(state, above) || !state.getCollisionShape(this.level, above).isEmpty()) {
            return false;
        }
        BlockPos top = above;
        while (top.getY() < above.getY() + 3 && this.isLoosePlant(top.above())) {
            top = top.above();
        }
        for (BlockPos pos = top; pos.getY() >= above.getY(); pos = pos.below()) {
            BlockState plant = this.level.getBlockState(pos);
            if (plant.isAir()) {
                continue;
            }
            this.level.destroyBlock(pos, true, this.boss);
        }
        return true;
    }

    private boolean isLoosePlant(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        return !state.isAir() && state.getFluidState().isEmpty() && this.breakable(state, pos)
                && state.getCollisionShape(this.level, pos).isEmpty();
    }

    BlockState[] slice(Vec3 center, double angle, int width, int depth) {
        BlockState[] taken = new BlockState[width * depth];
        for (int row = 0; row < depth; row++) {
            for (int column = 0; column < width; column++) {
                double side = column + 0.5D - width * 0.5D;
                double along = row + 0.5D - depth * 0.5D;
                taken[row * width + column] = this.groundAt(
                        center.x + Math.cos(angle) * side + Math.sin(angle) * along,
                        center.z - Math.sin(angle) * side + Math.cos(angle) * along, center.y, 0);
            }
        }
        return taken;
    }

    BlockState[] plate(Vec3 center) {
        List<Vec3> cells = HerculesRockShape.PLATE.cells();
        BlockState[] taken = new BlockState[cells.size()];
        for (int i = 0; i < taken.length; i++) {
            Vec3 cell = cells.get(i);
            taken[i] = this.groundAt(center.x + cell.x + 0.5D, center.z + cell.z + 0.5D, center.y, cell.y < 0.0D ? 1 : 0);
        }
        return taken;
    }

    private BlockState groundAt(double x, double z, double floorY, int under) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int y = GroundSurface.topBlock(this.level, bx, bz, floorY);
        if (y != GroundSurface.NONE) {
            for (int down = under; down <= under + 2; down++) {
                BlockPos pos = new BlockPos(bx, y - down, bz);
                BlockState state = this.level.getBlockState(pos);
                if (this.solidCube(state, pos)) {
                    return state;
                }
            }
        }
        return Blocks.COARSE_DIRT.defaultBlockState();
    }

    private boolean solidCube(BlockState state, BlockPos pos) {
        return !state.hasBlockEntity() && state.isCollisionShapeFullBlock(this.level, pos) && state.getRenderShape() == RenderShape.MODEL;
    }

    BlockState groundState(Vec3 at) {
        return this.groundAt(at.x, at.z, at.y, 0);
    }

    Obstacle obstacleAt(double x, double z, double ground) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int from = Mth.floor(ground + 0.51D);
        boolean solid = false;
        for (int y = from; y < from + LANE_HEIGHT; y++) {
            BlockState state = this.level.getBlockState(pos.set(Mth.floor(x), y, Mth.floor(z)));
            if (state.isAir() || state.getCollisionShape(this.level, pos).isEmpty()) {
                continue;
            }
            if (y == from && this.isStep(pos)) {
                continue;
            }
            if (!this.breaking() || !this.breakable(state, pos)) {
                return Obstacle.WALL;
            }
            solid = true;
        }
        return solid ? Obstacle.BREAKABLE : Obstacle.NONE;
    }

    private boolean isStep(BlockPos pos) {
        return GroundSurface.shape(this.level, pos).max(Direction.Axis.Y) <= 1.0D
                && GroundSurface.shape(this.level, pos.above()).isEmpty()
                && GroundSurface.shape(this.level, pos.above(2)).isEmpty();
    }

    List<Vec3> smash(Vec3 from, double angle, double start, double end, double half, double ground, int height) {
        List<Vec3> broken = new ArrayList<>();
        if (!this.breaking()) {
            return broken;
        }
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        int low = Mth.floor(ground + 0.51D);
        int loud = 0;
        double middle = (start + end) * 0.5D;
        double reach = (end - start) * 0.5D + half + 1.0D;
        for (BlockPos pos : BlockPos.betweenClosed(
                Mth.floor(from.x + sin * middle - reach), low, Mth.floor(from.z + cos * middle - reach),
                Mth.floor(from.x + sin * middle + reach), low + height - 1, Mth.floor(from.z + cos * middle + reach))) {
            double dx = pos.getX() + 0.5D - from.x;
            double dz = pos.getZ() + 0.5D - from.z;
            double along = dx * sin + dz * cos;
            if (along < start || along >= end || Math.abs(dx * cos - dz * sin) > half + 0.3D) {
                continue;
            }
            BlockState state = this.level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() || !this.breakable(state, pos)) {
                continue;
            }
            boolean hard = !state.getCollisionShape(this.level, pos).isEmpty();
            if (hard && pos.getY() == low && this.isStep(pos)) {
                continue;
            }
            if (loud < LOUD_BREAKS) {
                this.level.destroyBlock(pos, true, this.boss);
                loud++;
            } else {
                Block.dropResources(state, this.level, pos, null, this.boss, ItemStack.EMPTY);
                this.level.removeBlock(pos, false);
            }
            if (hard) {
                this.dug.add(ChunkPos.asLong(pos.getX(), pos.getZ()));
                broken.add(Vec3.atCenterOf(pos));
            }
        }
        return broken;
    }

    double headroom(double x, double z, double ground, double limit) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int from = Mth.floor(ground + 0.51D);
        for (int rise = 0; rise < limit; rise++) {
            if (!GroundSurface.shape(this.level, pos.set(Mth.floor(x), from + rise, Mth.floor(z))).isEmpty()) {
                return rise;
            }
        }
        return limit;
    }

    enum Obstacle {
        NONE,
        BREAKABLE,
        WALL
    }
}
