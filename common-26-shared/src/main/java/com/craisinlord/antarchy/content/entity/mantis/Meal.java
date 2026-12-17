package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.entity.MantisEntity;
import net.minecraft.world.entity.LivingEntity;

final class Meal extends AlphaAttack {
    private static final float HEAL_SHARE = 0.04F;
    private static final float LOSE_SHARE = 0.05F;
    private static final int AT_MOUTH = 28;
    private static final int SOONEST_LOSS = 24;
    private static final int FINISHED = 88;
    private static final int CHEW_TICKS = 9;
    private static final int LENGTH = 104;
    private static final int OPENS_CLAW = 5;
    private static final int[] STAMPS = {19, 23};
    private static final int LOSE_TICKS = 46;

    private final LivingEntity prey;
    private float hurtSoFar;
    private boolean over;

    Meal(AlphaFight fight, LivingEntity prey) {
        super(fight);
        this.prey = prey;
    }

    @Override
    boolean prepare() {
        this.act(0, MantisAction.MEAL);
        this.at(0, () -> this.fight.face(this.fight.facing(), 1.0F));
        this.each(1, FINISHED, tick -> {
            if (this.over) {
                return;
            }
            if (!this.boss.isHolding(this.prey) || this.hurtSoFar >= this.boss.getMaxHealth() * LOSE_SHARE && tick >= SOONEST_LOSS) {
                this.lose();
            } else if (tick >= AT_MOUTH && (tick - AT_MOUTH) % CHEW_TICKS == 0) {
                this.fight.effects().chew(this.prey);
            }
        });
        this.at(FINISHED, this::swallow);
        this.endAt(LENGTH);
        return true;
    }

    @Override
    void hurtWhile(float amount, boolean good) {
        this.hurtSoFar += amount;
    }

    private void swallow() {
        if (this.over) {
            return;
        }
        this.over = true;
        this.boss.letGo();
        this.fight.effects().poof(this.prey);
        if (this.prey instanceof MantisEntity mantis && this.fight.colony().owns(mantis)) {
            mantis.discard();
        } else {
            this.fight.wound(this.prey, this.boss, this.fight.damage(1.5D));
        }
        this.boss.heal(this.boss.getMaxHealth() * HEAL_SHARE);
        this.fight.effects().hearts();
        this.boss.voice(MantisSounds.SWALLOW.get(), 1.8F, 20);
    }

    private void lose() {
        this.over = true;
        int now = this.tick();
        this.boss.startAction(MantisAction.LOSE_MEAL, this.time(now));
        this.boss.voice(MantisSounds.HURT_OPEN.get(), 2.2F, 12);
        this.at(now + OPENS_CLAW, () -> {
            this.boss.letGo();
            if (this.prey instanceof MantisEntity mantis && this.fight.colony().owns(mantis)) {
                this.fight.colony().drop(mantis);
            }
        });
        this.stamps(now, STAMPS);
        this.endAt(now + LOSE_TICKS);
    }
}
