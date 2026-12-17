package com.craisinlord.antarchy.content.entity.flying_squirrel;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

class FindNutGoal extends Goal {
    private final FlyingSquirrelEntity squirrel;
    @Nullable
    private ItemEntity targetNut;
    @Nullable
    private BlockPos targetAcorn;
    @Nullable
    private BlockPos acornStandPos;
    private int repathDelay;
    private int searchCooldown;

    FindNutGoal(FlyingSquirrelEntity squirrel) {
        this.squirrel = squirrel;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.searchCooldown > 0) {
            this.searchCooldown--;
            return false;
        }

        if (this.squirrel.isIdleFarFromPlayers()) {
            return false;
        }

        if (this.squirrel.isGliding()
                || this.squirrel.isClimbingTrunk()
                || this.squirrel.isPickingUpNut()
                || this.squirrel.isOrderedToSit()) {
            this.searchCooldown = 10;
            return false;
        }

        this.squirrel.refreshNutCache();
        this.targetNut = this.squirrel.cachedNutItem;
        this.targetAcorn = null;
        this.acornStandPos = null;

        if (this.targetNut != null) {
            return true;
        }

        if (!(this.squirrel.level() instanceof ServerLevel griefLevel) || !griefLevel.getGameRules().get(GameRules.MOB_GRIEFING)) {
            this.searchCooldown = 20;
            return false;
        }

        this.targetAcorn = this.squirrel.cachedHarvestableAcorn;
        this.acornStandPos = this.targetAcorn == null ? null : this.squirrel.findAcornHarvestStandPos(this.targetAcorn);

        if (this.targetAcorn != null && this.acornStandPos != null) {
            return true;
        }

        this.searchCooldown = 20;
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.squirrel.isGliding()
                || this.squirrel.isClimbingTrunk()
                || this.squirrel.isOrderedToSit()) {
            return false;
        }

        if (this.targetNut != null) {
            return this.targetNut.isAlive();
        }

        return this.targetAcorn != null
                && this.acornStandPos != null
                && FlyingSquirrelEntity.isHarvestableAcorn(this.squirrel.level().getBlockState(this.targetAcorn));
    }

    @Override
    public void start() {
        this.repathDelay = 0;
        this.searchCooldown = 0;
    }

    @Override
    public void stop() {
        this.targetNut = null;
        this.targetAcorn = null;
        this.acornStandPos = null;
        this.repathDelay = 0;
        this.searchCooldown = 10;
        if (!this.squirrel.isGliding()) {
            this.squirrel.cancelTravel();
        }
    }

    @Override
    public void tick() {
        if (this.targetNut != null) {
            if (!this.targetNut.isAlive() || this.targetNut.getItem().isEmpty()) {
                this.targetNut = null;
                return;
            }

            this.squirrel.getLookControl().setLookAt(this.targetNut, 30.0F, 30.0F);

            if (--this.repathDelay <= 0 && !this.squirrel.isGliding()) {
                boolean moved = this.squirrel.requestTravelTo(this.targetNut.blockPosition(), 1.15D, "forage_item");
                this.repathDelay = moved ? 10 : 0;
            }

            if (this.squirrel.distanceToSqr(this.targetNut) <= 2.1D) {
                this.squirrel.collectNut(this.targetNut);
                this.targetNut = null;
            }
            return;
        }

        if (this.targetAcorn == null || this.acornStandPos == null) {
            return;
        }

        this.squirrel.getLookControl().setLookAt(
                this.targetAcorn.getX() + 0.5D,
                this.targetAcorn.getY() + 0.5D,
                this.targetAcorn.getZ() + 0.5D
        );

        if (this.squirrel.position().distanceTo(Vec3.atCenterOf(this.targetAcorn)) <= 2.2D) {
            if (this.squirrel.harvestAcorn(this.targetAcorn)) {
                this.targetAcorn = null;
                this.acornStandPos = null;
            }
            return;
        }

        if (--this.repathDelay <= 0 && !this.squirrel.isGliding()) {
            boolean moved = this.squirrel.requestTravelTo(this.acornStandPos, 1.1D, "forage_acorn");
            this.repathDelay = moved ? 10 : 0;
        }
    }
}
