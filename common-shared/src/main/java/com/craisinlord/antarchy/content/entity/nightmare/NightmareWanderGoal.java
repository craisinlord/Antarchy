package com.craisinlord.antarchy.content.entity.nightmare;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class NightmareWanderGoal extends Goal {
    private final NightmareEntity nightmare;
    private double x;
    private double y;
    private double z;
    private int wanderTicks;

    NightmareWanderGoal(NightmareEntity nightmare) {
        this.nightmare = nightmare;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canUse() {
        if (this.nightmare.getTarget() != null || this.nightmare.isDeadOrDying() || this.nightmare.isCombatLocked() || this.nightmare.portalAttackTicks > 0) {
            return false;
        }
        if (this.nightmare.getRandom().nextInt(40) != 0) {
            return false;
        }
        double angle = this.nightmare.getRandom().nextDouble() * Math.PI * 2;
        double dist = 4 + this.nightmare.getRandom().nextDouble() * 10;
        Vec3 localOffset = new Vec3(Math.cos(angle) * dist, 0.0D, Math.sin(angle) * dist);
        Vec3 worldOffset = this.nightmare.toWorld(localOffset);
        this.x = this.nightmare.getX() + worldOffset.x;
        this.y = this.nightmare.getY() + worldOffset.y;
        this.z = this.nightmare.getZ() + worldOffset.z;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.wanderTicks > 0
                && this.nightmare.getTarget() == null
                && !this.nightmare.isDeadOrDying()
                && !this.nightmare.getNavigation().isDone()
                && this.nightmare.distanceToSqr(this.x, this.y, this.z) > 2.25D;
    }

    @Override
    public void start() {
        this.wanderTicks = 160 + this.nightmare.getRandom().nextInt(80);
        this.nightmare.getNavigation().moveTo(this.x, this.y, this.z, NightmareEntity.PATROL_SPEED);
    }

    @Override
    public void stop() {
        this.nightmare.getNavigation().stop();
    }

    @Override
    public void tick() {
        this.wanderTicks--;
    }
}
