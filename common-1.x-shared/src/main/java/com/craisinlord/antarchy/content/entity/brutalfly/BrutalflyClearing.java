package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.block.CaterkillerEggBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class BrutalflyClearing {
    private static final int EVERY = 2;
    private static final int MOST_PER_SWEEP = 24;
    private static final int MOST_WHEN_STUCK = 12;
    private static final int STUCK_TICKS = 10;
    private static final double REACH = 0.6D;
    private static final double LOOK_AHEAD = 4.0D;
    private static final float STUCK_HARDNESS = 3.0F;
    private static final double ABOVE_FEET = 0.5D;

    private final BrutalflyEntity boss;
    private int embedded;
    private int broken;

    BrutalflyClearing(BrutalflyEntity boss) {
        this.boss = boss;
    }

    int broken() {
        return this.broken;
    }

    void tick(ServerLevel level, Vec3 ahead, boolean onPath) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            this.embedded = 0;
            return;
        }
        AABB body = this.boss.getBoundingBox();
        boolean inside = !onPath && !level.noCollision(this.boss, body.deflate(0.05D));
        this.embedded = inside ? this.embedded + 1 : 0;
        if (this.embedded >= STUCK_TICKS) {
            this.sweep(level, body.inflate(0.15D), MOST_WHEN_STUCK, true);
            this.embedded = 0;
        }
        if (this.boss.tickCount % EVERY != 0) {
            return;
        }
        Vec3 reach = ahead.lengthSqr() > LOOK_AHEAD * LOOK_AHEAD ? ahead.normalize().scale(LOOK_AHEAD) : ahead;
        AABB sweep = body.expandTowards(reach).inflate(REACH, 0.0D, REACH);
        if (this.boss.horizontalCollision) {
            sweep = sweep.inflate(REACH, 0.0D, REACH);
        }
        this.sweep(level, sweep, MOST_PER_SWEEP, false);
    }

    private void sweep(ServerLevel level, AABB box, int most, boolean stuck) {
        int count = 0;
        double bottom = Math.max(box.minY, this.boss.getY() + ABOVE_FEET);
        if (bottom > box.maxY) {
            return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(box.minX, bottom, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (count >= most) {
                return;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() || state.getBlock() instanceof CaterkillerEggBlock) {
                continue;
            }
            boolean soft = soft(state);
            if (!soft && !state.is(BlockTags.LOGS) && !(stuck && solidButWeak(level, pos, state))) {
                continue;
            }
            if (level.getBlockEntity(pos) != null || state.is(BlockTags.WITHER_IMMUNE)) {
                continue;
            }
            if (level.destroyBlock(pos, !soft, this.boss)) {
                count++;
                this.broken++;
            }
        }
    }

    private static boolean soft(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(Blocks.COBWEB)
                || state.canBeReplaced() && !state.is(BlockTags.CROPS);
    }

    private static boolean solidButWeak(ServerLevel level, BlockPos pos, BlockState state) {
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0.0F && hardness <= STUCK_HARDNESS;
    }
}
