package com.craisinlord.antarchy.content.entity.rolly;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class RollyEatGoal<T extends TamableAnimal & RollyBall> extends Goal {
    private static final int REACH = 8;
    private static final int LONGEST_WALK = 160;
    private static final double EATS_FROM = 2.0D;
    private static final double COMPOSTER_FROM = 3.2D;

    private final T mob;
    private ItemEntity item;
    private BlockPos composter;
    private int wait;
    private int ticks;

    public RollyEatGoal(T mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        RollyRoll roll = this.mob.roll();
        if (!roll.isHungry() || roll.isCurled() || --this.wait > 0) {
            return false;
        }
        this.wait = 20;
        this.item = this.nearestItem();
        this.composter = this.item == null && roll.scraps() == 0 && this.mob.isTame() && RollyRow.anyPlant(this.mob) ? this.fullComposter() : null;
        return this.item != null || this.composter != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.mob.roll().isCurled() || !this.mob.roll().isHungry() || this.ticks > LONGEST_WALK) {
            return false;
        }
        return this.item != null ? this.item.isAlive() && this.mob.isScrap(this.item.getItem()) : this.composter != null && this.isFull(this.composter);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.ticks = 0;
    }

    @Override
    public void stop() {
        this.item = null;
        this.composter = null;
        this.mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.item == null && this.composter == null) {
            return;
        }
        Vec3 spot = this.item != null ? this.item.position() : Vec3.atCenterOf(this.composter);
        this.mob.getLookControl().setLookAt(spot.x, spot.y, spot.z);
        if (this.ticks++ % 10 == 0) {
            this.mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.1D);
        }
        double distance = this.mob.distanceToSqr(spot);
        if (this.item != null && distance < EATS_FROM) {
            this.eatItem();
        } else if (this.composter != null && distance < COMPOSTER_FROM) {
            this.emptyComposter();
        }
    }

    private void eatItem() {
        RollyRoll roll = this.mob.roll();
        ItemStack stack = this.item.getItem().copy();
        int eaten = Math.min(stack.getCount(), RollyRoll.MOST_SCRAPS - roll.scraps());
        this.mob.crunch(stack.copyWithCount(1));
        roll.setScraps(roll.scraps() + eaten);
        stack.shrink(eaten);
        if (stack.isEmpty()) {
            this.item.discard();
        } else {
            this.item.setItem(stack);
        }
        this.item = null;
    }

    private void emptyComposter() {
        BlockState state = this.mob.level().getBlockState(this.composter);
        this.mob.level().setBlock(this.composter, state.setValue(ComposterBlock.LEVEL, 0), 3);
        this.mob.level().playSound(null, this.composter, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        this.mob.roll().setScraps(RollyRoll.MOST_SCRAPS);
        this.composter = null;
    }

    private boolean isFull(BlockPos pos) {
        BlockState state = this.mob.level().getBlockState(pos);
        return state.getBlock() instanceof ComposterBlock && state.getValue(ComposterBlock.LEVEL) == ComposterBlock.READY;
    }

    private BlockPos fullComposter() {
        BlockPos from = this.mob.blockPosition();
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-REACH, -2, -REACH), from.offset(REACH, 2, REACH))) {
            if (this.isFull(pos) && (best == null || pos.distSqr(from) < best.distSqr(from))) {
                best = pos.immutable();
            }
        }
        return best;
    }

    private ItemEntity nearestItem() {
        ItemEntity nearest = null;
        for (ItemEntity one : this.mob.level().getEntitiesOfClass(ItemEntity.class, this.mob.getBoundingBox().inflate(REACH, 4.0D, REACH),
                one -> one.isAlive() && this.mob.isScrap(one.getItem()))) {
            if (nearest == null || this.mob.distanceToSqr(one) < this.mob.distanceToSqr(nearest)) {
                nearest = one;
            }
        }
        return nearest;
    }
}
