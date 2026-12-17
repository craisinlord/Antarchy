package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class FromBelowAttack extends KrakenAttack {
    static final double LENGTH = 11.0D;
    private static final double DEPTH = -33.0D;
    private static final double SINK = 1.2D;
    private static final double RISE_FROM = 8.6D;
    private static final double CIRCLE = 18.0D;
    private static final double LEG = 2.2D;
    private static final double TELL = 1.25D;
    private static final double FOLLOW = 0.9D;
    private static final double[] SINGLES = {2.6D, 3.75D, 4.9D, 6.0D};
    private static final double SINGLE_STAY = 1.1D;
    private static final double RING_AT = 7.7D;
    private static final double RING_TELL = 1.4D;
    private static final double RING_RADIUS = 4.3D;
    private static final double RING_STAY = 1.7D;
    private static final int RING_ARMS = 3;
    private static final double BELOW_SURFACE = 9.0D;
    private static final double ABOVE_SURFACE = 9.5D;
    private static final double RADIUS = 2.0D;
    private static final double PADDING = 0.4D;
    private static final double HOLD = 0.3D;
    private static final double SURFACING = KrakenLimb.RISE_TICKS / KrakenFight.TICKS;
    private static final double REACH = 45.0D;
    private static final float DAMAGE = 1.0F;
    private static final double KNOCKBACK = 0.6D;
    private static final double LIFT = 1.1D;

    private final LivingEntity victim;
    private final List<Rising> risings = new ArrayList<>();

    FromBelowAttack(KrakenFight fight, LivingEntity victim) {
        super(fight);
        this.victim = victim;
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.BELOW;
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    boolean fits() {
        Vec3 at = this.victim.position();
        return !this.fight.aloft()
                && this.fight.site().water(at.x, at.z)
                && KrakenFight.flat(at.subtract(this.boss.base())).length() <= REACH;
    }

    @Override
    protected void script() {
        this.swim();
        for (double strike : SINGLES) {
            this.at(strike - TELL - FOLLOW, () -> this.rising(strike, TELL, SINGLE_STAY, 0.0D, 0.0D));
        }
        double first = this.fight.random().nextDouble() * Mth.TWO_PI;
        for (int i = 0; i < RING_ARMS; i++) {
            double angle = first + i * Mth.TWO_PI / RING_ARMS;
            this.at(RING_AT - RING_TELL - FOLLOW, () -> this.rising(RING_AT, RING_TELL, RING_STAY, angle, RING_RADIUS));
        }
        this.at(RISE_FROM, () -> this.sound(AntarchySoundEvents.KRAKEN_FLYING_LOOP.get(), 2.0F, 0.8F));
    }

    private void swim() {
        Vec3 start = this.boss.base();
        Vec3 middle = this.victim.position();
        double angle = Math.atan2(start.x - middle.x, start.z - middle.z);
        double direction = this.fight.random().nextBoolean() ? 1.0D : -1.0D;
        MotionPath.Builder path = this.pathNow();
        Vec3 previous = start;
        double time = SINK;
        path.to(this.ticksBetween(0.0D, SINK), new Vec3(start.x, this.fight.site().sunk(start.x, start.z, DEPTH), start.z), MotionPath.Ease.SMOOTH);
        while (time + LEG <= RISE_FROM) {
            time += LEG;
            angle += direction * LEG * 0.45D;
            double x = middle.x + Math.sin(angle) * CIRCLE;
            double z = middle.z + Math.cos(angle) * CIRCLE;
            previous = new Vec3(x, this.fight.site().sunk(x, z, DEPTH), z);
            path.to(this.ticksBetween(0.0D, time), previous, MotionPath.Ease.SMOOTH);
        }
        path.to(this.ticksBetween(0.0D, LENGTH), new Vec3(previous.x, this.fight.site().seaFeet(previous.x, previous.z), previous.z), MotionPath.Ease.SMOOTH);
        this.boss.followPath(path.build());
    }

    private void rising(double strike, double tell, double stay, double angle, double radius) {
        Rising rising = new Rising(strike, tell, stay, angle, radius);
        this.risings.add(rising);
    }

    @Override
    protected void everyTick(long now) {
        double time = this.time();
        this.boss.turnTo(this.headingAlongPath(now), 4.0F);
        for (Rising rising : this.risings) {
            rising.tick(time);
        }
        this.risings.removeIf(Rising::done);
    }

    private float headingAlongPath(long now) {
        MotionPath path = this.boss.path();
        if (path == null) {
            return this.boss.facingYaw();
        }
        Vec3 ahead = path.at(now + 6.0D);
        Vec3 here = path.at(now);
        return KrakenFight.flat(ahead.subtract(here)).lengthSqr() < 1.0E-3D ? this.boss.facingYaw() : KrakenFight.yawTo(here, ahead);
    }

    private final class Rising {
        private final double strike;
        private final double tell;
        private final double stay;
        private final double angle;
        private final double radius;
        private final Set<UUID> struck = new HashSet<>();
        @Nullable
        private Vec3 spot;
        private boolean locked;
        private boolean surfacing;
        private boolean risen;
        private boolean done;

        private Rising(double strike, double tell, double stay, double angle, double radius) {
            this.strike = strike;
            this.tell = tell;
            this.stay = stay;
            this.angle = angle;
            this.radius = radius;
        }

        private boolean done() {
            return this.done;
        }

        private void tick(double time) {
            FromBelowAttack attack = FromBelowAttack.this;
            KrakenSite site = attack.fight.site();
            if (!this.locked) {
                if (!attack.fight.canHit(attack.victim)) {
                    this.done = true;
                    return;
                }
                Vec3 me = attack.victim.position();
                this.spot = new Vec3(me.x + Math.sin(this.angle) * this.radius, 0.0D, me.z + Math.cos(this.angle) * this.radius);
                this.spot = site.onSea(this.spot);
                if (attack.fight.now() % 3L == 0L) {
                    KrakenEffects.bubbles(attack.fight.level(), this.spot.add(0.0D, -1.0D, 0.0D), 0.4D, 3);
                }
                if (time >= this.strike - this.tell) {
                    this.lock();
                }
                return;
            }
            if (this.spot == null) {
                this.done = true;
                return;
            }
            if (!this.risen) {
                if (attack.fight.now() % 2L == 0L) {
                    KrakenEffects.bubbles(attack.fight.level(), this.spot.add(0.0D, -0.5D, 0.0D), 0.9D, 6);
                }
                if (!this.surfacing && time >= this.strike - SURFACING) {
                    this.surfacing = true;
                    KrakenLimb.rise(attack.fight, this.spot, attack.tick(this.strike), this.stay);
                }
                if (time >= this.strike) {
                    this.rise();
                }
                return;
            }
            if (time <= this.strike + HOLD) {
                this.strike();
            } else {
                this.done = true;
            }
        }

        private void lock() {
            FromBelowAttack attack = FromBelowAttack.this;
            this.locked = true;
            if (this.spot == null || !attack.fight.site().water(this.spot.x, this.spot.z)) {
                this.spot = null;
                return;
            }
            KrakenEffects.limbTell(attack.fight.level(), this.spot);
            attack.soundAt(this.spot, SoundEvents.TRIPWIRE_CLICK_ON, 1.6F, 1.1F);
            attack.soundAt(this.spot, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 2.0F, 0.8F);
        }

        private void rise() {
            FromBelowAttack attack = FromBelowAttack.this;
            this.risen = true;
            if (this.spot == null) {
                return;
            }
            KrakenEffects.limbRise(attack.fight.level(), this.spot);
            attack.soundAt(this.spot, AntarchySoundEvents.KRAKEN_ATTACK.get(), 2.2F, 1.0F);
        }

        private void strike() {
            FromBelowAttack attack = FromBelowAttack.this;
            if (this.spot == null) {
                return;
            }
            Vec3 bottom = this.spot.add(0.0D, -BELOW_SURFACE, 0.0D);
            Vec3 top = this.spot.add(0.0D, ABOVE_SURFACE, 0.0D);
            AABB area = new AABB(bottom, top).inflate(RADIUS + PADDING + 1.0D);
            for (LivingEntity entity : attack.fight.level().getEntitiesOfClass(LivingEntity.class, area, attack.fight::canHit)) {
                if (this.struck.contains(entity.getUUID()) || !ArmLashAttack.touches(new Vec3[]{bottom, top}, entity, RADIUS + PADDING, 0)) {
                    continue;
                }
                this.struck.add(entity.getUUID());
                attack.fight.hit(entity, DAMAGE, this.spot, KNOCKBACK, LIFT);
            }
        }
    }
}
