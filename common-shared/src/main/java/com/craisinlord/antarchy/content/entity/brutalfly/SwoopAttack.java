package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SwoopAttack extends BrutalflyAttack {
    static final double REACH = 40.0D;
    private static final double RADIUS = 13.0D;
    private static final double HEIGHT = 8.0D;
    private static final double TURN = 1.45D;
    private static final double STEP = 0.3D;
    private static final double SPEED = 14.0D;
    private static final double LOCK_BEFORE = 0.5D;
    private static final double CLICK_LEAD = 0.7D;
    private static final double FIRST_CLICK = 0.3D;
    private static final double JAW = 3.81D;
    private static final double JAW_UP = 0.5D;
    private static final double DIVE_SPEED = 13.0D;
    private static final double BOTTOM_SPEED = 24.0D;
    private static final double BITE_LEAD = 0.12D;
    private static final double BITE_BACK = 6.0D;
    private static final double BITE_LENGTH = 13.0D;
    private static final double BITE_HALF = 2.6D;
    private static final double BITE_HOLD = 0.45D;
    private static final double CARRY = 2.3D;
    private static final int FREE_HITS = 3;
    private static final double SETTLE = 0.1D;

    @Nullable
    private LivingEntity caught;
    private int hits;
    private double line;
    @Nullable
    private Vec3 locked;

    SwoopAttack(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.FLY;
    }

    @Override
    protected void script() {
        Vec3 target = this.quarrySpot();
        double from = BossGeometry.angleTo(target, this.boss.position());
        BrutalflyFlight circle = this.fly(this.orbit(target, RADIUS, from, this.way(target) * TURN, HEIGHT, STEP), SPEED, SPEED);
        double lock = Math.max(CLICK_LEAD, this.seconds(circle.end()) - LOCK_BEFORE);
        this.overlay(BrutalflyOverlay.CLICK, lock - CLICK_LEAD);
        this.at(lock - FIRST_CLICK, () -> this.sound(BrutalflySounds.CLICK, 3.0F, 0.6F));
        double end = Math.max(lock, this.seconds(circle.end()));
        this.at(lock, () -> {
            this.sound(BrutalflySounds.CLICK, 3.0F, 0.8F);
            this.locked = this.quarrySpot();
        });
        this.at(end, () -> this.dive(end));
        this.until(end + SETTLE);
    }

    private void dive(double lock) {
        Vec3 spot = this.locked != null ? this.locked : this.quarrySpot();
        this.line = BossGeometry.angleTo(this.boss.position(), spot);
        Vec3 bottom = BossGeometry.off(spot, this.line, -JAW);
        BrutalflyFlight dive = this.fly(List.of(
                this.air(BossGeometry.off(bottom, this.line, -6.0D), 2.6D),
                this.air(bottom, 0.4D)), DIVE_SPEED, BOTTOM_SPEED);
        double bite = this.seconds(dive.end());
        this.at(lock, () -> this.sound(BrutalflySounds.WHOOSH, 3.0F, 1.0F));
        this.overlay(BrutalflyOverlay.GRAB, bite - BITE_LEAD);
        this.at(bite, () -> this.bite(bite, spot, bottom));
        this.until(bite + SETTLE);
    }

    private void bite(double bite, Vec3 spot, Vec3 bottom) {
        GroundMark lane = this.lane(BossGeometry.off(spot, this.line, -BITE_BACK), this.line, BITE_HALF, BITE_LENGTH, bite, bite, BITE_HOLD);
        BrutalflyStrike strike = new BrutalflyStrike(lane, BrutalflyStrike.Kind.GRAB, null);
        long now = this.fight.now();
        for (LivingEntity victim : this.fight.level().getEntitiesOfClass(LivingEntity.class, strike.area(), this.boss::canTargetEntity)) {
            if (this.caught == null && lane.containsAt(victim.getX(), victim.getZ(), 0.0D, now) && this.fight.stuck(victim)) {
                this.caught = victim;
                strike.struck(victim, now);
            }
        }
        this.fight.strike(strike);
        this.sound(BrutalflySounds.SLAM, 2.0F, 1.3F);
        if (this.caught != null) {
            this.carry(bite, bottom);
        } else {
            this.climb(bottom);
        }
    }

    private void climb(Vec3 bottom) {
        BrutalflyFlight flight = this.fly(List.of(
                this.air(BossGeometry.off(bottom, this.line, 7.0D), 2.8D),
                this.inSky(BossGeometry.off(bottom, this.line, 15.0D, -2.0D), 7.0D),
                this.inSky(BossGeometry.off(bottom, this.line, 19.0D, -10.0D), 10.0D)), BOTTOM_SPEED, SPEED);
        this.until(this.seconds(flight.end()));
    }

    private void carry(double bite, Vec3 bottom) {
        this.show(BrutalflyAction.CARRY, bite);
        this.fly(List.of(
                this.air(BossGeometry.off(bottom, this.line, 3.0D), 2.4D),
                this.inSky(BossGeometry.off(bottom, this.line, 6.0D, -2.0D), 6.0D),
                this.inSky(BossGeometry.off(bottom, this.line, 7.0D, -5.0D), 9.5D)), 9.0D, 3.0D);
        double drop = bite + CARRY;
        this.at(drop, this::release);
        this.until(drop + SETTLE);
    }

    @Override
    protected void everyTick(long now) {
        if (this.caught == null) {
            return;
        }
        if (!this.boss.canTargetEntity(this.caught)) {
            this.caught = null;
            return;
        }
        Vec3 jaw = BossGeometry.off(this.boss.position(), this.boss.facingAngle(), JAW).add(0.0D, JAW_UP, 0.0D);
        BrutalflyCarry.pull(this.caught, jaw);
    }

    @Override
    void bossHurt(DamageSource source) {
        if (this.caught != null && source.getEntity() instanceof LivingEntity && ++this.hits >= FREE_HITS) {
            this.release();
        }
    }

    private void release() {
        if (this.caught == null) {
            return;
        }
        LivingEntity held = this.caught;
        this.caught = null;
        BrutalflyCarry.fling(held, Vec3.ZERO);
        double now = this.elapsed();
        this.show(BrutalflyAction.FLY, now);
        this.overlay(BrutalflyOverlay.HURT, now);
        this.sound(BrutalflySounds.HURT, 3.0F, 1.2F);
        Vec3 here = this.boss.position();
        double angle = this.boss.facingAngle();
        BrutalflyFlight flight = this.fly(List.of(
                this.inSky(BossGeometry.off(here, angle, 8.0D, 4.0D), 10.0D),
                this.inSky(BossGeometry.off(here, angle, 14.0D, 12.0D), 10.5D)), 4.0D, 10.0D);
        this.until(this.seconds(flight.end()));
    }

    @Override
    protected void stop() {
        if (this.caught != null) {
            BrutalflyCarry.fling(this.caught, Vec3.ZERO);
            this.caught = null;
        }
    }
}
