package com.craisinlord.antarchy.content.boss;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class RingBreaker {
    private static final int BLOCKS_PER_TICK = 600;
    private static final int COLUMNS_PER_TICK = 512;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int LOWEST_EDGE = 6;

    private final Shape shape;
    private final BlockPos center;
    private final double radius;
    private final int height;
    private int ring;
    private int column;
    private List<int[]> ringColumns = List.of();
    private int ringColumnsFor = -1;

    private RingBreaker(Shape shape, BlockPos center, double radius, int height) {
        this.shape = shape;
        this.center = center;
        this.radius = radius;
        this.height = height;
    }

    public static RingBreaker court(BlockPos center, double radius, int height) {
        return new RingBreaker(Shape.DOME, center, radius, height);
    }

    public static RingBreaker crater(BlockPos center, double radius) {
        return new RingBreaker(Shape.BOWL, center, radius, Math.max(2, Mth.floor(radius * 0.4D)));
    }

    public boolean done() {
        return this.ring > Mth.ceil(this.radius);
    }

    public void tick(ServerLevel level) {
        int budget = BLOCKS_PER_TICK;
        int columnsLeft = COLUMNS_PER_TICK;
        while (budget > 0 && columnsLeft-- > 0 && !this.done()) {
            List<int[]> columns = this.currentRing();
            if (this.column >= columns.size()) {
                this.ring++;
                this.column = 0;
                continue;
            }
            int[] offset = columns.get(this.column++);
            budget -= this.clearColumn(level, offset[0], offset[1]);
        }
    }

    public void finish(ServerLevel level) {
        while (!this.done()) {
            this.tick(level);
        }
    }

    private int clearColumn(ServerLevel level, int dx, int dz) {
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance > this.radius) {
            return 1;
        }
        double edge = Math.sqrt(Math.max(0.0D, 1.0D - distance * distance / (this.radius * this.radius)));
        int bottom;
        int top;
        if (this.shape == Shape.DOME) {
            bottom = this.center.getY();
            top = bottom + Math.max(LOWEST_EDGE, Mth.ceil(this.height * edge));
        } else {
            bottom = this.center.getY() - Mth.ceil(this.height * edge);
            top = this.center.getY() + 2;
        }
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(this.center.getX() + dx, top, this.center.getZ() + dz);
        if (!level.isLoaded(at)) {
            return 1;
        }
        int lowest = bottom;
        for (int y = top; y >= bottom; y--) {
            at.setY(y);
            if (this.protectedBlock(level, at)) {
                lowest = y + 1;
                break;
            }
        }
        int cleared = 0;
        for (int y = lowest; y <= top; y++) {
            at.setY(y);
            BlockState state = level.getBlockState(at);
            if (!state.isAir() || !state.getFluidState().isEmpty()) {
                level.setBlock(at, Blocks.AIR.defaultBlockState(), FLAGS);
                cleared++;
            }
        }
        return Math.max(1, cleared);
    }

    private boolean protectedBlock(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        return state.hasBlockEntity() || state.getDestroySpeed(level, at) < 0.0F;
    }

    private List<int[]> currentRing() {
        if (this.ringColumnsFor != this.ring) {
            this.ringColumns = columns(this.ring);
            this.ringColumnsFor = this.ring;
        }
        return this.ringColumns;
    }

    private static List<int[]> columns(int ring) {
        List<int[]> columns = new ArrayList<>();
        for (int dx = -ring; dx <= ring; dx++) {
            for (int dz = -ring; dz <= ring; dz++) {
                if (Mth.floor(Math.sqrt(dx * dx + dz * dz)) == ring) {
                    columns.add(new int[]{dx, dz});
                }
            }
        }
        return columns;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Shape", this.shape.name());
        tag.putLong("Center", this.center.asLong());
        tag.putDouble("Radius", this.radius);
        tag.putInt("Height", this.height);
        tag.putInt("Ring", this.ring);
        tag.putInt("Column", this.column);
        return tag;
    }

    public static RingBreaker load(CompoundTag tag) {
        Shape shape = "BOWL".equals(tag.getString("Shape")) ? Shape.BOWL : Shape.DOME;
        RingBreaker breaker = new RingBreaker(shape, BlockPos.of(tag.getLong("Center")), tag.getDouble("Radius"), tag.getInt("Height"));
        breaker.ring = tag.getInt("Ring");
        breaker.column = tag.getInt("Column");
        return breaker;
    }

    private enum Shape {
        DOME,
        BOWL
    }
}
