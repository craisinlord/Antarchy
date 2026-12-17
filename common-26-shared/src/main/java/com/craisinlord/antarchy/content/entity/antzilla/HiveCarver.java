package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.block.MoltingVinesBlock;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.block.entity.CrystallizedAmberBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.TagValueInput;
import org.jetbrains.annotations.Nullable;

final class HiveCarver {
    private static final int BLOCKS_PER_TICK = 2400;
    private static final int COLUMNS_PER_TICK = 900;
    private static final long NANOS_PER_TICK = 12_000_000L;
    private static final int PATIENCE_TICKS = 60;
    private static final int EDGE_COST = 3;
    private static final int LOOSE_DEPTH = 24;
    private static final int CRUST = 3;
    private static final int SEAL = 4;
    private static final int INSIDE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

    private final BlockPos center;
    private final int height;
    private final int[] exits;
    private final int lastRing;
    private final BlockState stone;
    private boolean drying;
    private int ring;
    private int column;
    private int waited;
    private int listedRing = -1;
    private List<int[]> listed = List.of();

    private HiveCarver(BlockPos center, int height, int[] exits) {
        this.center = center;
        this.height = height;
        this.exits = exits;
        int last = HiveShape.TUNNEL;
        for (int exit : exits) {
            last = Math.max(last, exit);
        }
        this.lastRing = last;
        this.stone = stone();
    }

    private static BlockState stone() {
        Block block = BuiltInRegistries.BLOCK.getValue(Antarchy.id("myrmite"));
        return block == Blocks.AIR ? Blocks.STONE.defaultBlockState() : block.defaultBlockState();
    }

    static int heightAt(ServerLevel level, BlockPos center) {
        return Math.min(HiveShape.FULL_HEIGHT, level.getMaxY() - 7 - center.getY());
    }

    static boolean fits(ServerLevel level, BlockPos center) {
        return heightAt(level, center) >= HiveShape.LOWEST_HEIGHT && center.getY() > level.getMinY() + CRUST + 1;
    }

    static HiveCarver at(ServerLevel level, BlockPos center) {
        int[] exits = new int[HiveShape.MOUTHS / 2];
        for (int i = 0; i < exits.length; i++) {
            exits[i] = findTunnelExit(level, center, HiveShape.mouthAngle(i * 2));
        }
        return new HiveCarver(center, heightAt(level, center), exits);
    }

    private static int findTunnelExit(ServerLevel level, BlockPos center, double angle) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int open = 0;
        for (int r = HiveShape.TUNNEL; r <= HiveShape.LONGEST_EXIT; r++) {
            at.set(center.getX() + Mth.floor(Math.sin(angle) * r + 0.5D), center.getY() + HiveShape.SHELF_HEIGHT + 1,
                    center.getZ() + Mth.floor(Math.cos(angle) * r + 0.5D));
            open = level.isLoaded(at) && level.getBlockState(at).isAir() ? open + 1 : 0;
            if (open >= 2) {
                return r;
            }
        }
        return HiveShape.TUNNEL;
    }

    int height() {
        return this.height;
    }

    boolean done() {
        return this.drying && this.ring > HiveShape.RIM;
    }

    void tick(ServerLevel level) {
        long until = System.nanoTime() + NANOS_PER_TICK;
        int blocks = BLOCKS_PER_TICK;
        int columns = COLUMNS_PER_TICK;
        while (blocks > 0 && columns-- > 0 && !this.done()) {
            List<int[]> ring = this.columns();
            if (this.column >= ring.size()) {
                this.ring++;
                this.column = 0;
                if (this.ring > this.lastRing && !this.drying) {
                    this.drying = true;
                    this.ring = 0;
                }
                continue;
            }
            int[] at = ring.get(this.column);
            if (!level.isLoaded(this.center.offset(at[0], 0, at[1])) && this.waited++ < PATIENCE_TICKS) {
                return;
            }
            this.column++;
            blocks -= this.carve(level, at[0], at[1]);
            if (System.nanoTime() > until) {
                return;
            }
        }
    }

    private List<int[]> columns() {
        if (this.listedRing == this.ring) {
            return this.listed;
        }
        List<int[]> columns = new ArrayList<>();
        for (int dx = -this.ring; dx <= this.ring; dx++) {
            for (int dz = -this.ring; dz <= this.ring; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (Mth.floor(r) == this.ring && HiveShape.inArena(dx, dz, r, this.exits)) {
                    columns.add(new int[]{dx, dz});
                }
            }
        }
        this.listed = columns;
        this.listedRing = this.ring;
        return columns;
    }

    private int carve(ServerLevel level, int dx, int dz) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(this.center.getX() + dx, this.center.getY(), this.center.getZ() + dz);
        if (!level.isLoaded(at)) {
            return 1;
        }
        double r = Math.sqrt(dx * dx + dz * dz);
        if (this.drying) {
            return r <= HiveShape.RIM ? this.removeFluids(level, at, dx, dz, r) : 1;
        }
        return r <= HiveShape.RIM ? this.carvePit(level, at, dx, dz, r) : this.carveWall(level, at, dx, dz, r);
    }

    private int removeFluids(ServerLevel level, BlockPos.MutableBlockPos at, int dx, int dz, double r) {
        int cost = 1;
        for (int y = HiveShape.floor(dx, dz); y <= HiveShape.ceiling(r, this.height); y++) {
            if (!level.getBlockState(at.setY(this.center.getY() + y)).getFluidState().isEmpty()) {
                cost += this.clearBlock(level, at, true);
            }
        }
        int ceiling = HiveShape.ceiling(r, this.height);
        for (int y = ceiling + 1; y <= ceiling + SEAL; y++) {
            cost += this.replaceFluid(level, at.setY(this.center.getY() + y));
        }
        return cost;
    }

    private int carvePit(ServerLevel level, BlockPos.MutableBlockPos at, int dx, int dz, double r) {
        int base = this.center.getY();
        int floor = HiveShape.floor(dx, dz);
        int ceiling = HiveShape.ceiling(r, this.height);
        int cost = 1;
        for (int y = floor; y <= ceiling; y++) {
            if (y > floor && this.moveContainerToFloor(level, at.setY(base + y), base + floor)) {
                cost += EDGE_COST;
                continue;
            }
            boolean edge = y == floor || y == ceiling || r > HiveShape.RIM - 1.0D;
            cost += this.clearBlock(level, at.setY(base + y), edge);
        }
        for (int y = ceiling + 1; y <= ceiling + SEAL; y++) {
            cost += this.replaceFluid(level, at.setY(base + y));
        }
        for (int y = -CRUST; y < floor - 1; y++) {
            cost += this.fillGap(level, at.setY(base + y));
        }
        return cost + this.setSurface(level, at.setY(base + floor - 1), AntarchyObjects.CHITIN_BLOCK.get().defaultBlockState());
    }

    private int carveWall(ServerLevel level, BlockPos.MutableBlockPos at, int dx, int dz, double r) {
        int base = this.center.getY();
        boolean wall = r <= HiveShape.WALL;
        int top = wall ? HiveShape.ceiling(HiveShape.RIM, this.height) + 3 : HiveShape.SHELF_HEIGHT + HiveShape.MOUTH_HEIGHT;
        int cost = 1;
        for (int y = wall ? 0 : HiveShape.SHELF_HEIGHT - 1; y <= top; y++) {
            at.setY(base + y);
            if (HiveShape.inTunnel(dx, dz, r, y, this.exits)) {
                cost += this.clearBlock(level, at, true);
            } else if (HiveShape.onTunnelFrame(dx, dz, r, y)) {
                cost += this.setSurface(level, at, AntarchyObjects.CHITIN_BLOCK.get().defaultBlockState());
            } else if (wall && y <= HiveShape.WALL_HEIGHT || HiveShape.inTunnel(dx, dz, r, y + 1, this.exits)) {
                cost += this.fillGap(level, at);
            } else {
                cost += this.replaceFluid(level, at);
            }
        }
        return cost;
    }

    private boolean moveContainerToFloor(ServerLevel level, BlockPos at, int floor) {
        BlockState state = level.getBlockState(at);
        BlockEntity holder = state.hasBlockEntity() ? level.getBlockEntity(at) : null;
        if (!holdsItems(holder) || state.is(AntarchyObjects.BROOD_WOMB.get())) {
            return false;
        }
        BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos(at.getX(), floor, at.getZ());
        while (spot.getY() < at.getY() && !level.getBlockState(spot).isAir()) {
            spot.move(Direction.UP);
        }
        if (spot.getY() >= at.getY()) {
            return false;
        }
        CompoundTag things = holder.saveWithoutMetadata(level.registryAccess());
        replace(level, at, state, Blocks.AIR.defaultBlockState());
        level.setBlock(spot, state, INSIDE);
        BlockEntity moved = level.getBlockEntity(spot);
        if (moved != null) {
            moved.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), things));
            moved.setChanged();
        }
        return true;
    }

    private static boolean holdsItems(@Nullable BlockEntity holder) {
        return holder instanceof Container || holder instanceof Clearable;
    }

    private int clearBlock(ServerLevel level, BlockPos at, boolean edge) {
        BlockState state = level.getBlockState(at);
        if (state.isAir() || mustKeep(level, at, state)) {
            return 0;
        }
        replace(level, at, state, Blocks.AIR.defaultBlockState());
        if (!edge) {
            return 1;
        }
        removeUnsupported(level, at, LOOSE_DEPTH);
        return EDGE_COST;
    }

    private int fillGap(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (state.isCollisionShapeFullBlock(level, at) || mustKeep(level, at, state)) {
            return 0;
        }
        replace(level, at, state, this.stone);
        return 1;
    }

    private int replaceFluid(ServerLevel level, BlockPos at) {
        return level.getBlockState(at).getFluidState().isEmpty() ? 0 : this.fillGap(level, at);
    }

    private int setSurface(ServerLevel level, BlockPos at, BlockState with) {
        BlockState state = level.getBlockState(at);
        if (state == with || mustKeep(level, at, state)) {
            return 0;
        }
        replace(level, at, state, with);
        removeUnsupported(level, at, LOOSE_DEPTH);
        return EDGE_COST;
    }

    private static void replace(ServerLevel level, BlockPos at, BlockState state, BlockState with) {
        BlockEntity holder = state.hasBlockEntity() ? level.getBlockEntity(at) : null;
        if (holder instanceof CrystallizedAmberBlockEntity amber && amber.isSpecimen()) {
            removeSpecimen(level, amber);
        } else if (holder instanceof BroodWombBlockEntity womb) {
            womb.cancelEncounter(level);
        }
        if (state.is(AntarchyObjects.BROOD_WOMB.get())) {
            BlockPos half = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? at.above() : at.below();
            BlockState other = level.getBlockState(half);
            if (other.is(state.getBlock()) && other.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) != state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                if (level.getBlockEntity(half) instanceof BroodWombBlockEntity womb) {
                    womb.cancelEncounter(level);
                }
                level.removeBlockEntity(half);
                level.setBlock(half, Blocks.AIR.defaultBlockState(), INSIDE);
                removeUnsupported(level, half, LOOSE_DEPTH);
            }
        }
        level.removeBlockEntity(at);
        setWithoutDrops(level, at, state, with);
    }

    private static void setWithoutDrops(ServerLevel level, BlockPos at, BlockState state, BlockState with) {
        if (state.hasProperty(MoltingVinesBlock.BROODFRUIT) && state.getValue(MoltingVinesBlock.BROODFRUIT)) {
            level.setBlock(at, state.setValue(MoltingVinesBlock.BROODFRUIT, false), INSIDE);
        }
        level.setBlock(at, with, INSIDE);
    }

    private static void removeSpecimen(ServerLevel level, CrystallizedAmberBlockEntity amber) {
        BlockPos origin = amber.specimenOrigin();
        for (BlockPos at : BlockPos.betweenClosed(origin, origin.offset(amber.specimenSize()).offset(-1, -1, -1))) {
            if (level.getBlockEntity(at) instanceof CrystallizedAmberBlockEntity member && amber.sameSpecimen(member)) {
                level.removeBlockEntity(at);
                level.setBlock(at, Blocks.AIR.defaultBlockState(), INSIDE);
                removeUnsupported(level, at.immutable(), LOOSE_DEPTH);
            }
        }
    }

    private static void removeUnsupported(ServerLevel level, BlockPos gone, int depth) {
        for (Direction side : Direction.values()) {
            BlockPos at = gone.relative(side);
            BlockState state = level.isLoaded(at) ? level.getBlockState(at) : Blocks.AIR.defaultBlockState();
            if (state.isAir() || state.hasBlockEntity() || state.getBlock() instanceof LiquidBlock) {
                continue;
            }
            BlockState left = state.canSurvive(level, at) ? state.updateShape(level, level, at, side.getOpposite(), gone, level.getBlockState(gone), level.getRandom())
                    : Blocks.AIR.defaultBlockState();
            if (left != state) {
                setWithoutDrops(level, at, state, left);
                if (left.isAir() && depth > 0) {
                    removeUnsupported(level, at, depth - 1);
                }
            }
        }
    }

    private static boolean mustKeep(ServerLevel level, BlockPos at, BlockState state) {
        if (state.is(AntarchyObjects.BROOD_WOMB.get())) {
            return false;
        }
        if (state.hasBlockEntity() && holdsItems(level.getBlockEntity(at))) {
            return true;
        }
        return state.getDestroySpeed(level, at) < 0.0F;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Center", this.center.asLong());
        tag.putInt("Height", this.height);
        tag.putIntArray("Exits", this.exits);
        tag.putInt("Ring", this.ring);
        tag.putBoolean("Drying", this.drying);
        tag.putInt("Column", this.column);
        return tag;
    }

    static HiveCarver load(CompoundTag tag) {
        int[] exits = tag.getIntArray("Exits").filter(found -> found.length == HiveShape.MOUTHS / 2).orElseGet(() -> new int[HiveShape.MOUTHS / 2]);
        HiveCarver carver = new HiveCarver(BlockPos.of(tag.getLongOr("Center", 0L)), tag.getIntOr("Height", HiveShape.FULL_HEIGHT), exits);
        carver.ring = tag.getIntOr("Ring", 0);
        carver.drying = tag.getBooleanOr("Drying", false);
        carver.column = tag.getIntOr("Column", 0);
        return carver;
    }
}
