package com.craisinlord.antarchy.content.entity.mantis;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class CarryUp extends AlphaAttack {
    private static final double THROW_AHEAD = 8.4D;
    private static final double THROW_RADIUS = 2.6D;
    private static final double BITE_DAMAGE = 0.15D;
    private static final double THROW_DAMAGE = 0.85D;
    private static final double SHOWS_ROUND = 0.4D;
    private static final int GOOD_HITS = 3;
    private static final int HITS_FROM = 6;
    private static final int SHOW_FROM = 26;
    private static final int SHOW_BACK = 35;
    private static final int BITE = 55;
    private static final int THROW = 66;
    private static final int FALL_TICKS = 4;
    private static final int TELL = 26;
    private static final int SET_DOWN_TICKS = 14;
    private static final int AFTER_THROW = 34;
    private static final int LET_GO_TICKS = 36;

    private final LivingEntity prey;
    private final Vec3 ground;
    @Nullable
    private AlphaStrike landing;
    private Vec3 land;
    private int hits;
    private boolean over;

    CarryUp(AlphaFight fight, LivingEntity prey) {
        super(fight);
        this.prey = prey;
        this.ground = this.boss.position();
        this.land = this.ground;
    }

    @Override
    boolean prepare() {
        this.act(0, MantisAction.SHOW_OFF);
        this.at(0, () -> {
            this.boss.stay();
            this.fight.face(this.fight.facing(), 1.0F);
        });
        this.at(HITS_FROM, () -> {
            if (!this.over) {
                this.boss.showFace();
            }
        });
        this.at(SHOW_FROM, () -> this.showRound(SHOWS_ROUND));
        this.at(SHOW_BACK, () -> this.showRound(-SHOWS_ROUND * 1.5D));
        this.at(BITE, this::bite);
        this.at(THROW - MantisSounds.PEAK_TICKS, () -> {
            if (!this.over) {
                this.boss.sound(MantisSounds.THROW.get(), 2.2F, 1.0F);
            }
        });
        this.each(1, THROW + FALL_TICKS, tick -> {
            if (!this.over && (!this.boss.isHolding(this.prey) || this.untouchable())) {
                this.settle();
            }
        });
        this.at(THROW + FALL_TICKS - TELL, this::markLanding);
        this.at(THROW, this::throwDown);
        return true;
    }

    private void showRound(double turn) {
        if (!this.over) {
            this.fight.face(this.fight.facing() + turn, 4.0F);
            this.boss.voice(MantisSounds.CHATTER.get(), 2.2F, 16);
        }
    }

    private void bite() {
        if (!this.over && this.boss.isHolding(this.prey)) {
            this.fight.wound(this.prey, this.boss, this.fight.damage(BITE_DAMAGE));
            this.fight.effects().chew(this.prey);
        }
    }

    private void markLanding() {
        if (this.over) {
            return;
        }
        this.fight.face(this.fight.facing(), 1.0F);
        Vec3 there = this.fight.stepToward(this.ground, this.fight.facing(), THROW_AHEAD);
        this.land = this.fight.floor().onGround(there.x, there.z);
        this.landing = this.fight.circle(this.land, THROW_RADIUS, this.fight.now(), this.fight.now() + TELL, this.fight.damage(0.8D), 0.8D).unmarked();
    }

    private void throwDown() {
        if (this.over) {
            return;
        }
        this.boss.moveHeld(this.land, FALL_TICKS, true);
        this.boss.hideParts();
        this.at(THROW + FALL_TICKS, () -> {
            if (this.over) {
                return;
            }
            this.over = true;
            this.prey.setPos(this.land);
            this.boss.letGo();
            this.prey.teleportTo(this.land.x, this.land.y, this.land.z);
            this.fight.effects().boom(this.land, 2.4D);
            this.fight.shake(this.land, 1.0F, 14);
            this.fight.wound(this.prey, this.boss, this.fight.damage(THROW_DAMAGE));
            this.endAt(this.tick() + AFTER_THROW);
        });
    }

    @Override
    void hurtWhile(float amount, boolean good) {
        if (!good || this.over || this.tick() >= THROW - 1 || this.tick() < HITS_FROM) {
            return;
        }
        this.hits++;
        this.fight.effects().crit(this.boss.facePoint());
        this.boss.voice(MantisSounds.HURT_OPEN.get(), 2.0F, 0.9F + this.hits * 0.1F, 8);
        if (this.hits >= GOOD_HITS) {
            this.setFree();
        }
    }

    private void setFree() {
        this.over = true;
        this.dropLanding();
        Vec3 below = this.fight.floor().nearestOpen(this.prey.getX(), this.prey.getZ());
        this.boss.moveHeld(below == null ? this.ground : below, SET_DOWN_TICKS, false);
        int now = this.tick();
        this.at(now + SET_DOWN_TICKS, this.boss::letGo);
        this.loosen();
    }

    private boolean untouchable() {
        return this.prey instanceof Player player && (player.isCreative() || player.isSpectator());
    }

    private void settle() {
        this.over = true;
        this.dropLanding();
        this.boss.letGo();
        this.loosen();
    }

    private void dropLanding() {
        if (this.landing != null) {
            this.fight.end(this.landing);
        }
    }

    private void loosen() {
        this.boss.hideParts();
        this.boss.startAction(MantisAction.LET_GO, this.time(this.tick()));
        this.endAt(this.tick() + LET_GO_TICKS);
    }
}
