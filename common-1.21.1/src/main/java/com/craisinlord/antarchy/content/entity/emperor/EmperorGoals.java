package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public final class EmperorGoals {
    private EmperorGoals() {
    }

    public static final class Busy extends Goal {
        private final EmperorScorpionEntity emperor;

        public Busy(EmperorScorpionEntity emperor) {
            this.emperor = emperor;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.emperor.isBusy();
        }

        @Override
        public void start() {
            this.emperor.getNavigation().stop();
        }
    }

    public static final class Return extends Goal {
        private static final double SPEED = 1.0D;
        private static final int REPATH_TICKS = 10;

        private final EmperorScorpionEntity emperor;
        private int repathTicks;

        public Return(EmperorScorpionEntity emperor) {
            this.emperor = emperor;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return this.emperor.shouldWalkHome();
        }

        @Override
        public void start() {
            this.repathTicks = 0;
        }

        @Override
        public void tick() {
            BlockPos home = this.emperor.encounterHome();
            if (home != null && --this.repathTicks <= 0) {
                this.emperor.getNavigation().moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D, SPEED);
                this.repathTicks = REPATH_TICKS;
            }
        }

        @Override
        public void stop() {
            this.emperor.getNavigation().stop();
        }
    }

    public static final class Chase extends Goal {
        private static final double SPEED = 1.15D;
        private static final double STOP_RANGE = 4.5D;
        private static final double DIRECT_RANGE = 14.0D;
        private static final double DIRECT_SPEED_SCALE = 0.77D;
        private static final float TURN_RATE = 8.0F;
        private static final float ALIGNED_DEGREES = 45.0F;
        private static final int BLOCKED_TICKS = 20;
        private static final int REPATH_TICKS = 6;
        private static final int REPATH_FAIL_TICKS = 16;

        private final EmperorScorpionEntity emperor;
        private int repathTicks;
        private int blockedTicks;

        public Chase(EmperorScorpionEntity emperor) {
            this.emperor = emperor;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public boolean canUse() {
            return !this.emperor.isBusy() && !this.emperor.isReturning() && this.emperor.canTargetEntity(this.emperor.getTarget());
        }

        @Override
        public void start() {
            this.emperor.setAggressive(true);
            this.repathTicks = 0;
            this.blockedTicks = 0;
        }

        @Override
        public void stop() {
            this.emperor.setAggressive(false);
            this.emperor.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = this.emperor.getTarget();
            if (target == null) {
                return;
            }
            double speed = SPEED * this.emperor.paceMultiplier();
            double distance = this.emperor.distanceTo(target);
            if (this.blockedTicks > 0) {
                this.blockedTicks--;
            } else if (distance <= DIRECT_RANGE && this.emperor.hasLineOfSight(target)) {
                if (!this.emperor.horizontalCollision) {
                    this.emperor.getNavigation().stop();
                    this.approach(target, distance > STOP_RANGE ? speed : 0.0D);
                    return;
                }
                this.blockedTicks = BLOCKED_TICKS;
                this.repathTicks = 0;
            }
            if (--this.repathTicks <= 0) {
                this.repathTicks = this.emperor.getNavigation().moveTo(target, speed) ? REPATH_TICKS : REPATH_FAIL_TICKS;
            }
        }

        private void approach(LivingEntity target, double speed) {
            GravityDirection direction = GravityApi.getGravityDirection(this.emperor);
            Vec3 to = GravityRotationUtil.vecWorldToPlayer(target.position().subtract(this.emperor.position()), direction);
            if (to.horizontalDistanceSqr() < 1.0D) {
                return;
            }
            float wanted = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
            float yaw = Mth.approachDegrees(this.emperor.getYRot(), wanted, TURN_RATE);
            this.emperor.setYRot(yaw);
            this.emperor.setYHeadRot(yaw);
            this.emperor.yBodyRot = yaw;
            double fall = GravityRotationUtil.vecWorldToPlayer(this.emperor.getDeltaMovement(), direction).y;
            boolean aligned = Math.abs(Mth.wrapDegrees(wanted - yaw)) <= ALIGNED_DEGREES;
            Vec3 forward = Vec3.directionFromRotation(0.0F, yaw)
                    .scale(aligned ? this.emperor.getAttributeValue(Attributes.MOVEMENT_SPEED) * speed * DIRECT_SPEED_SCALE : 0.0D);
            this.emperor.setDeltaMovement(GravityRotationUtil.vecPlayerToWorld(forward.x, fall, forward.z, direction));
        }
    }
}
