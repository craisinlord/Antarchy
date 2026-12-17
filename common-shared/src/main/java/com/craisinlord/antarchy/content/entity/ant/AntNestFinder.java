package com.craisinlord.antarchy.content.entity.ant;

import com.craisinlord.antarchy.content.block.entity.AntNestBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

final class AntNestFinder {
    private static final int NEST_SEARCH_RADIUS_HORIZONTAL = 16;
    private static final int NEST_SEARCH_RADIUS_VERTICAL = 4;
    private static final int NEST_SEARCH_INTERVAL_TICKS = 80;
    private static final int FOOD_NEST_SEARCH_INTERVAL_TICKS = 20;
    private final BaseAntEntity entity;

    AntNestFinder(BaseAntEntity entity) {
        this.entity = entity;
    }

    void findNearestNestIfNeeded() {
        this.entity.nextNestSearchTick = this.entity.tickCount + (this.entity.isCarryingFood() ? FOOD_NEST_SEARCH_INTERVAL_TICKS : NEST_SEARCH_INTERVAL_TICKS);
        if (this.entity.hasUsableNest()) {
            return;
        }
        this.entity.nestPos = this.findNearestNestInLoadedChunks();
        this.entity.markNestCacheDirty();
    }

    @Nullable
    private BlockPos findNearestNestInLoadedChunks() {
        if (!(this.entity.level() instanceof ServerLevel serverLevel)) {
            return this.findNearestNestInArea();
        }

        BlockPos origin = this.entity.blockPosition();
        BlockPos bestPos = null;
        int bestDistance = Integer.MAX_VALUE;
        int minChunkX = (origin.getX() - NEST_SEARCH_RADIUS_HORIZONTAL) >> 4;
        int maxChunkX = (origin.getX() + NEST_SEARCH_RADIUS_HORIZONTAL) >> 4;
        int minChunkZ = (origin.getZ() - NEST_SEARCH_RADIUS_HORIZONTAL) >> 4;
        int maxChunkZ = (origin.getZ() + NEST_SEARCH_RADIUS_HORIZONTAL) >> 4;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (!serverLevel.hasChunk(chunkX, chunkZ)) {
                    continue;
                }

                LevelChunk chunk = serverLevel.getChunk(chunkX, chunkZ);
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof AntNestBlockEntity nestBlockEntity) || !this.entity.canAdoptNest(nestBlockEntity)) {
                        continue;
                    }

                    BlockPos pos = blockEntity.getBlockPos();
                    if (Math.abs(pos.getX() - origin.getX()) > NEST_SEARCH_RADIUS_HORIZONTAL
                            || Math.abs(pos.getY() - origin.getY()) > NEST_SEARCH_RADIUS_VERTICAL
                            || Math.abs(pos.getZ() - origin.getZ()) > NEST_SEARCH_RADIUS_HORIZONTAL) {
                        continue;
                    }

                    int distance = pos.distManhattan(origin);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        bestPos = pos.immutable();
                    }
                }
            }
        }

        return bestPos;
    }

    @Nullable
    private BlockPos findNearestNestInArea() {
        BlockPos origin = this.entity.blockPosition();
        BlockPos bestPos = null;
        int bestDistance = Integer.MAX_VALUE;

        for (BlockPos pos : BlockPos.betweenClosed(
                origin.offset(-NEST_SEARCH_RADIUS_HORIZONTAL, -NEST_SEARCH_RADIUS_VERTICAL, -NEST_SEARCH_RADIUS_HORIZONTAL),
                origin.offset(NEST_SEARCH_RADIUS_HORIZONTAL, NEST_SEARCH_RADIUS_VERTICAL, NEST_SEARCH_RADIUS_HORIZONTAL))) {
            BlockEntity blockEntity = this.entity.level().getBlockEntity(pos);
            if (!(blockEntity instanceof AntNestBlockEntity nestBlockEntity) || !this.entity.canAdoptNest(nestBlockEntity)) {
                continue;
            }

            int distance = pos.distManhattan(origin);
            if (distance < bestDistance) {
                bestDistance = distance;
                bestPos = pos.immutable();
            }
        }

        return bestPos;
    }
}
