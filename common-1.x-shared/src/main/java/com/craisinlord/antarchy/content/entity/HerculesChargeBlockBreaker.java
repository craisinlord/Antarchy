package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.AntarchyGameRules;
import com.craisinlord.antarchy.content.AntarchyTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class HerculesChargeBlockBreaker {
    private static final int MAX_BROKEN_BLOCKS = 32;
    private static final double PATH_MARGIN = 1.25D;

    private final HerculesBeetleEntity beetle;

    HerculesChargeBlockBreaker(HerculesBeetleEntity beetle) {
        this.beetle = beetle;
    }

    boolean breaksBlocks() {
        return !this.beetle.isEmpoweredGlimmer() && this.beetle.level() instanceof ServerLevel level
                && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && level.getGameRules().getBoolean(AntarchyGameRules.RULE_DO_HERCULES_BEETLE_GREIFING);
    }

    void breakBlocksForChargeImpact() {
        this.breakBlocks(this.beetle.getBoundingBox().inflate(3.0D, 2.0D, 3.0D));
    }

    void breakBlocksForChargePath(Vec3 nextPosition) {
        this.breakBlocks(this.pathBox(nextPosition));
    }

    boolean blocksChargePath(Vec3 nextPosition) {
        for (BlockPos pos : blocksIn(this.pathBox(nextPosition))) {
            BlockState state = this.beetle.level().getBlockState(pos);
            if (!state.isAir() && this.unbreakable(state, pos)) {
                return true;
            }
        }
        return false;
    }

    private void breakBlocks(AABB box) {
        if (!this.breaksBlocks()) {
            return;
        }
        Level level = this.beetle.level();
        int broken = 0;
        for (BlockPos pos : blocksIn(box)) {
            if (broken >= MAX_BROKEN_BLOCKS) {
                return;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && !this.unbreakable(state, pos) && level.destroyBlock(pos, true, this.beetle)) {
                broken++;
            }
        }
    }

    private AABB pathBox(Vec3 nextPosition) {
        return this.beetle.getBoundingBox().expandTowards(nextPosition.subtract(this.beetle.position())).inflate(PATH_MARGIN);
    }

    private static Iterable<BlockPos> blocksIn(AABB box) {
        return BlockPos.betweenClosed(
                BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ));
    }

    private boolean unbreakable(BlockState state, BlockPos pos) {
        Level level = this.beetle.level();
        return state.is(AntarchyTags.Blocks.HERCULES_BEETLE_CHARGE_IMMUNE_BLOCKS)
                || level.getBlockEntity(pos) != null
                || state.getDestroySpeed(level, pos) < 0.0F;
    }
}
