package com.craisinlord.antarchy.content.entity.rolly;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class RollySnuggleGoal<T extends TamableAnimal & RollyBall> extends Goal {
    private static final double HEARS = 100.0D;
    private static final double ON_BED = 2.5D;
    private static final int CURLS_AFTER = 16;

    private final T mob;
    private Player owner;
    private BlockPos bed;
    private int onBed;

    public RollySnuggleGoal(T mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!this.mob.isTame() || this.mob.roll().isCurled() || !(this.mob.getOwner() instanceof Player player) || !player.isSleeping()
                || this.mob.distanceToSqr(player) > HEARS) {
            return false;
        }
        BlockPos pos = player.blockPosition();
        BlockState state = this.mob.level().getBlockState(pos);
        if (!state.is(BlockTags.BEDS)) {
            return false;
        }
        this.owner = player;
        this.bed = state.getOptionalValue(BedBlock.FACING).map(facing -> pos.relative(facing.getOpposite())).orElse(pos);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.mob.isTame() && this.owner != null && this.owner.isSleeping();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.onBed = 0;
        this.mob.roll().setBusy(true);
    }

    @Override
    public void stop() {
        this.owner = null;
        this.mob.roll().setBusy(false);
        this.mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.mob.distanceToSqr(this.owner) > ON_BED) {
            this.onBed = 0;
            if (!this.mob.roll().isCurled() && this.mob.tickCount % 10 == 0) {
                Vec3 spot = Vec3.atCenterOf(this.bed).add(RollyGround.toWorld(this.mob, new Vec3(0.0D, 0.5D, 0.0D)));
                this.mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.1D);
            }
            return;
        }
        this.mob.getNavigation().stop();
        if (++this.onBed > CURLS_AFTER) {
            this.mob.roll().curl();
        }
    }
}
