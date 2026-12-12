package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

final class Meal extends AlphaAttack {
    private static final float HEAL_SHARE = 0.04F;
    private static final float LOSE_SHARE = 0.05F;
    private static final int HOLD_UP = 11;
    private static final int EAT = 32;
    private static final int SOONEST_LOSS = 54;
    private static final int FINISHED = EAT + MantisAction.MEAL_LENGTH;
    private static final int LOSE_TICKS = 24;
    private static final int SCREAM_TICKS = 24;

    private final LivingEntity prey;
    private float hurtSoFar;
    private boolean over;

    Meal(AlphaFight fight, LivingEntity prey) {
        super(fight);
        this.prey = prey;
    }

    @Override
    boolean prepare() {
        this.at(0, () -> this.fight.face(this.fight.facing(), 1.0F));
        this.act(HOLD_UP, MantisAction.HOLD_UP);
        this.act(EAT, MantisAction.EAT);
        this.each(1, FINISHED, tick -> {
            if (this.over) {
                return;
            }
            if (!this.boss.isHolding(this.prey) || this.hurtSoFar >= this.boss.getMaxHealth() * LOSE_SHARE && tick >= SOONEST_LOSS) {
                this.lose();
            } else if (tick > EAT + 8 && tick % 6 == 0) {
                this.fight.effects().crumbs(this.prey.position().add(0.0D, 0.8D, 0.0D));
                this.boss.sound(SoundEvents.GENERIC_EAT, 1.3F, 0.6F + this.fight.random().nextFloat() * 0.2F);
            }
        });
        this.at(FINISHED, this::swallow);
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
        this.fight.effects().poof(this.prey.position().add(0.0D, 0.8D, 0.0D));
        if (this.prey instanceof MantisEntity mantis && this.fight.colony().owns(mantis)) {
            mantis.discard();
        } else {
            this.prey.hurt(this.boss.damageSources().mobAttack(this.boss), this.fight.damage(1.5D));
        }
        this.boss.heal(this.boss.getMaxHealth() * HEAL_SHARE);
        this.fight.effects().hearts(this.boss.position().add(0.0D, 5.0D, 0.0D));
        this.boss.sound(SoundEvents.PLAYER_BURP, 1.6F, 0.5F);
        this.scream(this.tick());
    }

    private void lose() {
        this.over = true;
        this.boss.startAction(MantisAction.LOSE_MEAL, this.time(this.tick()));
        this.boss.sound(AntarchySoundEvents.MANTIS_HURT.get(), 1.8F, 0.6F);
        this.at(this.tick() + 3, () -> {
            this.boss.letGo();
            if (this.prey instanceof MantisEntity mantis && this.fight.colony().owns(mantis)) {
                this.fight.colony().drop(mantis);
            }
        });
        this.scream(this.tick() + LOSE_TICKS);
    }

    private void scream(int at) {
        this.act(at, MantisAction.SCREAM);
        this.at(at + 2, () -> {
            this.fight.faceFoe(8.0F);
            this.boss.sound(AntarchySoundEvents.MANTIS_AMBIENT.get(), 2.6F, 0.55F);
            this.fight.shake(this.boss.position(), 0.5F, 18);
        });
        this.endAt(at + SCREAM_TICKS);
    }
}
