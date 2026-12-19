package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Feast extends AlphaAttack {
    private static final double RANGE = 16.0D;
    private static final float HEAL_SHARE = 0.04F;
    private static final float HIGHEST_SHARE = 0.3F;
    private static final int LUNGE = 24;
    private static final int SNAP = LUNGE + 6;
    private static final int AT_MOUTH = SNAP + 16;
    private static final int GONE = SNAP + 40;
    private static final int FEAST_TICKS = 52;
    private static final int CHEW_TICKS = 6;
    private static final int[] STAMPS = {3, 7};
    private static final int SCREAM_AT = 14;
    private static final int SCREAM_TICKS = 62;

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
        this.act(0, MantisAction.GRAB);
        this.each(0, LUNGE, tick -> this.fight.face(AlphaFight.angleTo(this.boss.position(), meal.position()), 18.0F));
        this.swingSound(LUNGE + 1, MantisSounds.LUNGE.get(), 2.0F, 1.0F);
        this.at(LUNGE, () -> {
            Vec3 at = this.boss.position();
            double angle = AlphaFight.angleTo(at, meal.position());
            double wanted = AlphaFight.flatDistance(at, meal.position()) - Snatch.CLAMP_AT;
            this.fight.slide(this.fight.stepToward(at, angle, wanted), SNAP - LUNGE, MotionPath.Ease.LINEAR);
        });
        this.act(SNAP, MantisAction.FEAST);
        this.at(SNAP, () -> {
            this.boss.sound(MantisSounds.SNAP.get(), 2.0F, 1.0F);
            this.boss.take(meal);
        });
        this.each(AT_MOUTH, GONE, tick -> {
            if ((tick - AT_MOUTH) % CHEW_TICKS == 0 && this.boss.carries(meal)) {
                this.fight.effects().chew(meal);
            }
        });
        this.at(GONE, () -> {
            if (!this.boss.carries(meal)) {
                return;
            }
            this.boss.letGo();
            this.fight.effects().poof(meal);
            meal.discard();
            float most = this.boss.getMaxHealth() * HIGHEST_SHARE - this.boss.getHealth();
            this.boss.heal(Math.max(0.0F, Math.min(most, this.boss.getMaxHealth() * HEAL_SHARE)));
            this.fight.effects().hearts();
        });
        this.scream(SNAP + FEAST_TICKS);
        return true;
    }

    private void scream(int from) {
        this.act(from, MantisAction.CALL);
        this.stamps(from, STAMPS);
        this.each(from, from + 12, tick -> this.fight.faceFoe(16.0F));
        this.at(from + SCREAM_AT, () -> {
            this.boss.tearWings();
            this.fight.colony().release();
            this.boss.voice(MantisSounds.RAGE.get(), 3.5F, 44);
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
        for (MantisEntity mantis : this.fight.level().getEntitiesOfClass(MantisEntity.class,
                this.boss.getBoundingBox().inflate(RANGE), candidate -> !candidate.isRemoved() && !candidate.isPassenger() && !candidate.hasCustomName() && !(candidate instanceof AlphaMantisEntity))) {
            double distance = AlphaFight.flatDistance(at, mantis.position());
            if (distance < best && Math.abs(mantis.getY() - at.y) < 4.0D
                    && (!this.fight.colony().owns(mantis) || mantis.follower().free())
                    && this.fight.floor().reach(at, AlphaFight.angleTo(at, mantis.position()), distance) > distance - 2.5D) {
                best = distance;
                nearest = mantis;
            }
        }
        return nearest;
    }
}
