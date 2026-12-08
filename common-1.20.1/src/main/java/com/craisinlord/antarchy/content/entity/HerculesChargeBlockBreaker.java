package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.AntarchyGameRules;
import com.craisinlord.antarchy.content.AntarchyTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class HerculesChargeBlockBreaker {
    private static final int MAX_BROKEN_BLOCKS = 32;
    private static final int MAX_SUFFOCATION_BLOCKS = 12;
    private final HerculesBeetleEntity beetle;

    HerculesChargeBlockBreaker(HerculesBeetleEntity beetle) {
        this.beetle = beetle;
    }

    void breakBlocksForChargeImpact(ServerLevel level) {
        if (!this.isHerculesBeetleGriefingEnabled(level)) {
            return;
        }

        AABB impactBox = this.beetle.getBoundingBox().inflate(3.0D, 2.0D, 3.0D);
        int broken = 0;
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(impactBox.minX, impactBox.minY, impactBox.minZ),
                BlockPos.containing(impactBox.maxX, impactBox.maxY, impactBox.maxZ)
        )) {
            if (broken >= MAX_BROKEN_BLOCKS) {
                break;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir()
                    || state.is(AntarchyTags.Blocks.HERCULES_BEETLE_CHARGE_IMMUNE_BLOCKS)
                    || level.getBlockEntity(pos) != null
                    || state.getDestroySpeed(level, pos) < 0.0F) {
                continue;
            }
            if (level.destroyBlock(pos, true, this.beetle)) {
                broken++;
            }
        }
    }

    void breakBlocksForChargePath(Vec3 nextPosition) {
        if (!(this.beetle.level() instanceof ServerLevel serverLevel) || !this.isHerculesBeetleGriefingEnabled(serverLevel)) {
            return;
        }

        AABB pathBox = this.beetle.getBoundingBox().expandTowards(nextPosition.subtract(this.beetle.position())).inflate(1.25D, 1.25D, 1.25D);
        int broken = 0;
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(pathBox.minX, pathBox.minY, pathBox.minZ),
                BlockPos.containing(pathBox.maxX, pathBox.maxY, pathBox.maxZ)
        )) {
            if (broken >= MAX_BROKEN_BLOCKS) {
                break;
            }
            BlockState state = serverLevel.getBlockState(pos);
            if (state.isAir()
                    || state.is(AntarchyTags.Blocks.HERCULES_BEETLE_CHARGE_IMMUNE_BLOCKS)
                    || serverLevel.getBlockEntity(pos) != null
                    || state.getDestroySpeed(serverLevel, pos) < 0.0F) {
                continue;
            }
            if (serverLevel.destroyBlock(pos, true, this.beetle)) {
                broken++;
            }
        }
    }

    private void breakBlocksForSuffocation() {
        if (!(this.beetle.level() instanceof ServerLevel serverLevel) || !this.isHerculesBeetleGriefingEnabled(serverLevel)) {
            return;
        }

        AABB box = this.beetle.getBoundingBox().inflate(0.15D, 0.15D, 0.15D);
        int broken = 0;
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ)
        )) {
            if (broken >= MAX_SUFFOCATION_BLOCKS) {
                break;
            }
            BlockState state = serverLevel.getBlockState(pos);
            if (state.isAir()
                    || state.is(AntarchyTags.Blocks.HERCULES_BEETLE_CHARGE_IMMUNE_BLOCKS)
                    || serverLevel.getBlockEntity(pos) != null
                    || state.getDestroySpeed(serverLevel, pos) < 0.0F) {
                continue;
            }
            if (serverLevel.destroyBlock(pos, true, this.beetle)) {
                broken++;
            }
        }
    }

    boolean blocksChargePath(Vec3 nextPosition) {
        if (!(this.beetle.level() instanceof ServerLevel serverLevel)) {
            return false;
        }

        AABB pathBox = this.beetle.getBoundingBox().expandTowards(nextPosition.subtract(this.beetle.position())).inflate(1.25D, 1.25D, 1.25D);
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(pathBox.minX, pathBox.minY, pathBox.minZ),
                BlockPos.containing(pathBox.maxX, pathBox.maxY, pathBox.maxZ)
        )) {
            BlockState state = serverLevel.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (state.is(AntarchyTags.Blocks.HERCULES_BEETLE_CHARGE_IMMUNE_BLOCKS) || serverLevel.getBlockEntity(pos) != null || state.getDestroySpeed(serverLevel, pos) < 0.0F) {
                return true;
            }
        }
        return false;
    }

    private boolean isHerculesBeetleGriefingEnabled(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && level.getGameRules().getBoolean(AntarchyGameRules.RULE_DO_HERCULES_BEETLE_GREIFING);
    }
}
