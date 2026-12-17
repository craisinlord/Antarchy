package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Leftovers extends AlphaAttack {
    private static final double RANGE = 16.0D;
    private static final double EAT_RANGE = 4.5D;
    private static final float HEAL_SHARE = 0.02F;
    private static final float STAGE_THREE_CAP = 0.30F;
    private static final int APPROACH_TICKS = 100;
    private static final int EAT_TICKS = 80;
    private static final int PICKS_UP = 8;
    private static final int AT_MOUTH = 34;
    private static final int GONE = 56;
    private static final int CHEW_TICKS = 7;

    private boolean eating;

    Leftovers(AlphaFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        MantisEntity corpse = this.nearest();
        if (corpse == null) {
            return false;
        }
        this.act(0, MantisAction.WALK);
        this.each(0, APPROACH_TICKS, tick -> {
            if (!this.eating && tick % 5 == 0) {
                this.approach(corpse, tick);
            }
        });
        this.endAt(APPROACH_TICKS);
        return true;
    }

    private void approach(MantisEntity corpse, int tick) {
        if (corpse.isRemoved()) {
            this.endAt(tick + 1);
            return;
        }
        double distance = AlphaFight.flatDistance(corpse.position(), this.boss.position());
        this.fight.face(AlphaFight.angleTo(this.boss.position(), corpse.position()), 18.0F);
        if (distance <= EAT_RANGE) {
            this.eating = true;
            this.boss.stay();
            this.endAt(tick + EAT_TICKS + 1);
            this.boss.startAction(MantisAction.EAT, this.time(tick));
            this.at(tick + PICKS_UP, () -> {
                if (!corpse.isRemoved()) {
                    this.boss.take(corpse);
                    this.boss.sound(MantisSounds.SNAP.get(), 1.2F, 1.1F);
                }
            });
            this.each(tick + AT_MOUTH, tick + GONE, chew -> {
                if ((chew - tick - AT_MOUTH) % CHEW_TICKS == 0 && this.boss.carries(corpse)) {
                    this.fight.effects().chew(corpse);
                }
            });
            this.at(tick + GONE, () -> this.finish(corpse));
            return;
        }
        Vec3 at = this.boss.position();
        this.fight.walkTo(AlphaFight.off(corpse.position(), AlphaFight.angleTo(corpse.position(), at), EAT_RANGE - 0.5D, 0.0D), 3.2D);
    }

    private void finish(MantisEntity corpse) {
        if (!this.boss.carries(corpse)) {
            return;
        }
        this.boss.letGo();
        this.fight.effects().poof(corpse);
        corpse.discard();
        float healing = this.boss.getMaxHealth() * HEAL_SHARE;
        if (this.boss.stage() == 3) {
            healing = Math.min(healing, Math.max(0.0F, this.boss.getMaxHealth() * STAGE_THREE_CAP - this.boss.getHealth()));
        }
        this.boss.heal(healing);
        this.fight.effects().hearts();
        this.boss.voice(MantisSounds.SWALLOW.get(), 1.8F, 20);
    }

    @Nullable
    private MantisEntity nearest() {
        MantisEntity nearest = null;
        double best = RANGE;
        for (MantisEntity mantis : this.fight.level().getEntitiesOfClass(MantisEntity.class,
                this.boss.getBoundingBox().inflate(RANGE), candidate -> candidate.isDeadOrDying() && !candidate.isRemoved() && !candidate.isPassenger() && !(candidate instanceof AlphaMantisEntity))) {
            double distance = AlphaFight.flatDistance(this.boss.position(), mantis.position());
            if (distance < best && Math.abs(mantis.getY() - this.boss.getY()) < 4.0D) {
                best = distance;
                nearest = mantis;
            }
        }
        return nearest;
    }
}
