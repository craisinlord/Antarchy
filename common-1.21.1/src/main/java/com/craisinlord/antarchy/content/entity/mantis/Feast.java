package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Feast extends AlphaAttack {
    private static final double RANGE = 16.0D;
    private static final float HEAL_SHARE = 0.04F;
    private static final float HIGHEST_SHARE = 0.3F;
    private static final int LUNGE = 14;
    private static final int SNAP = 6;
    private static final int EAT = LUNGE + 14;
    private static final int EAT_TICKS = 34;
    private static final int SCREAM_TICKS = 56;

    Feast(AlphaFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        MantisEntity meal = this.nearest();
        if (meal == null) {
            this.scream(4);
            return true;
        }
        this.act(0, MantisAction.STANCE);
        this.each(0, LUNGE, tick -> this.fight.face(AlphaFight.angleTo(this.boss.position(), meal.position()), 18.0F));
        this.at(LUNGE, () -> {
            this.boss.startAction(MantisAction.LUNGE, this.time(LUNGE));
            Vec3 at = this.boss.position();
            double angle = AlphaFight.angleTo(at, meal.position());
            double wanted = AlphaFight.flatDistance(at, meal.position()) - Snatch.CLAMP_AT;
            this.fight.slide(this.fight.stepToward(at, angle, wanted), SNAP, MotionPath.Ease.LINEAR);
            this.boss.sound(AntarchySoundEvents.MANTIS_ATTACK.get(), 1.8F, 0.7F);
        });
        this.at(LUNGE + SNAP, () -> {
            this.boss.sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.8F, 0.7F);
            if (meal.isAlive() && this.fight.colony().owns(meal)) {
                this.boss.grab(meal);
            }
        });
        this.act(EAT, MantisAction.EAT);
        this.each(EAT + 6, EAT + EAT_TICKS, tick -> {
            if (tick % 5 == 0 && this.boss.isHolding(meal)) {
                this.fight.effects().crumbs(meal.position().add(0.0D, 0.8D, 0.0D));
                this.boss.sound(SoundEvents.GENERIC_EAT, 1.4F, 0.6F);
            }
        });
        this.at(EAT + EAT_TICKS, () -> {
            if (!this.boss.isHolding(meal)) {
                return;
            }
            this.boss.letGo();
            this.fight.effects().poof(meal.position().add(0.0D, 0.8D, 0.0D));
            meal.discard();
            float most = this.boss.getMaxHealth() * HIGHEST_SHARE - this.boss.getHealth();
            this.boss.heal(Math.max(0.0F, Math.min(most, this.boss.getMaxHealth() * HEAL_SHARE)));
            this.fight.effects().hearts(this.boss.position().add(0.0D, 5.0D, 0.0D));
        });
        this.scream(EAT + EAT_TICKS);
        return true;
    }

    private void scream(int from) {
        this.act(from, MantisAction.THREAT);
        this.each(from, from + 8, tick -> this.fight.faceFoe(16.0F));
        this.at(from + 11, () -> {
            this.boss.tearWings();
            this.fight.colony().release();
            this.boss.sound(AntarchySoundEvents.MANTIS_AMBIENT.get(), 3.0F, 0.42F);
            this.fight.effects().ring(this.boss.position(), 6.0D);
            this.fight.shake(this.boss.position(), 0.8F, 30);
        });
        this.endAt(from + SCREAM_TICKS);
    }

    @Nullable
    private MantisEntity nearest() {
        MantisEntity nearest = null;
        double best = RANGE;
        Vec3 at = this.boss.position();
        for (MantisEntity mantis : this.fight.colony().members()) {
            double distance = AlphaFight.flatDistance(at, mantis.position());
            if (distance < best && Math.abs(mantis.getY() - at.y) < 2.0D && mantis.follower().free()
                    && this.fight.floor().reach(at, AlphaFight.angleTo(at, mantis.position()), distance) > distance - 2.5D) {
                best = distance;
                nearest = mantis;
            }
        }
        return nearest;
    }
}
