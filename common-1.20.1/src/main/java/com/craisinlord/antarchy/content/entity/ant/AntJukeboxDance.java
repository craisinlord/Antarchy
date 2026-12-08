package com.craisinlord.antarchy.content.entity.ant;

import com.craisinlord.antarchy.config.AntarchySettings;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class AntJukeboxDance {
    private static final int JUKEBOX_SCAN_INTERVAL_TICKS = 40;
    private final BaseAntEntity entity;
    private double cachedDanceRadius = 1.0D;

    AntJukeboxDance(BaseAntEntity entity) {
        this.entity = entity;
    }

    void setDancing(boolean dancing) {
        if (this.entity.isDancing() != dancing) {
            this.entity.getEntityData().set(BaseAntEntity.DANCING, dancing);
            if (dancing) {
                this.entity.triggerAnim("main_controller", "dance");
            } else {
                this.entity.stopTriggeredAnimation("main_controller", "dance");
            }
        }
    }

    void tickJukeboxDanceState() {
        if (this.entity.jukeboxPos != null) {
            if (this.entity.tickCount % 20 == 0 && !this.isJukeboxActivelyPlayingAt(this.entity.jukeboxPos, this.cachedDanceRadius)) {
                this.entity.jukeboxPos = null;
                if (this.entity.isDancing()) {
                    this.setDancing(false);
                }
            }
            if (this.entity.jukeboxPos != null) {
                return;
            }
        }

        if (this.entity.tickCount < this.entity.nextJukeboxScanTick) {
            if (this.entity.isDancing()) {
                this.setDancing(false);
            }
            return;
        }

        this.cachedDanceRadius = Math.max(1.0D, AntarchySettings.antDanceRadius());
        this.entity.nextJukeboxScanTick = this.entity.tickCount + JUKEBOX_SCAN_INTERVAL_TICKS;
        BlockPos nearbyJukebox = this.findNearestPlayingJukebox(this.cachedDanceRadius);
        this.entity.jukeboxPos = nearbyJukebox;
        this.setDancing(nearbyJukebox != null);
    }

    private boolean isJukeboxActivelyPlayingAt(BlockPos jukeboxPos, double danceRadius) {
        if (!jukeboxPos.closerToCenterThan(this.entity.position(), danceRadius)) {
            return false;
        }

        return this.isJukeboxPlayingFromState(jukeboxPos);
    }

    @Nullable
    private BlockPos findNearestPlayingJukebox(double danceRadius) {
        int radius = Mth.ceil(danceRadius);
        BlockPos center = this.entity.blockPosition();
        BlockPos closest = null;
        double closestDistanceSqr = Double.MAX_VALUE;
        int minChunkX = (center.getX() - radius) >> 4;
        int maxChunkX = (center.getX() + radius) >> 4;
        int minChunkZ = (center.getZ() - radius) >> 4;
        int maxChunkZ = (center.getZ() + radius) >> 4;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (!this.entity.level().hasChunk(chunkX, chunkZ)) {
                    continue;
                }

                LevelChunk chunk = this.entity.level().getChunk(chunkX, chunkZ);
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof JukeboxBlockEntity)) {
                        continue;
                    }

                    BlockPos pos = blockEntity.getBlockPos();
                    if (!pos.closerToCenterThan(this.entity.position(), danceRadius)
                            || !this.isJukeboxPlayingFromState(pos)) {
                        continue;
                    }

                    double distanceSqr = this.entity.distanceToSqr(Vec3.atCenterOf(pos));
                    if (distanceSqr < closestDistanceSqr) {
                        closestDistanceSqr = distanceSqr;
                        closest = pos.immutable();
                    }
                }
            }
        }

        return closest;
    }

    private boolean isJukeboxPlayingFromState(BlockPos pos) {
        BlockState state = this.entity.level().getBlockState(pos);
        if (!state.is(Blocks.JUKEBOX)) {
            return false;
        }

        return state.hasProperty(BlockStateProperties.HAS_RECORD) && state.getValue(BlockStateProperties.HAS_RECORD);
    }
}
