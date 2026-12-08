package com.craisinlord.antarchy.content.entity.nightmare;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

final class NightmareRoarGoal extends Goal {
    private final NightmareEntity nightmare;

    NightmareRoarGoal(NightmareEntity nightmare) {
        this.nightmare = nightmare;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.nightmare.getTarget();
        return target instanceof Player && this.nightmare.shouldStartRoar(target) && !this.nightmare.isCombatLocked() && !this.nightmare.isAttackBusy() && this.nightmare.portalAttackTicks <= 0;
    }

    @Override
    public boolean canContinueToUse() {
        return this.nightmare.isRoaring();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.nightmare.startRoar();
    }

    @Override
    public void tick() {
        this.nightmare.tickRoar(this.nightmare.getTarget());
    }

    @Override
    public void stop() {
        this.nightmare.roarTicks = 0;
        this.nightmare.setRoaring(false);
    }
}
