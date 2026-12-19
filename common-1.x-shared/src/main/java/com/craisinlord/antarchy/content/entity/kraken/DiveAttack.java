package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class DiveAttack extends KrakenAttack {
    static final double REAR = 1.65D;
    static final double AIM = REAR;
    static final double STRIKE = AIM + 2.54D;
    static final double LENGTH = STRIKE + 1.8D;
    private static final double BEHIND = 30.0D;
    private static final double PAST = 24.0D;
    private static final double THROUGH = 16.0D;
    private static final double BRAKE = 16.0D;
    private static final double BRAKE_UP = 3.0D;
    private static final double DROP = 14.0D;
    private static final double SLOPE = 0.37D;
    private static final double LEVEL = 0.93D;
    private static final double BUNDLE_AHEAD = 20.0D;
    private static final double BUNDLE_UP = 13.5D;
    private static final double RADIUS = 4.4D;
    private static final double PADDING = 0.4D;
    private static final double HOLD = 0.65D;
    private static final double LONGEST = 48.0D;
    private static final double LEAP_SHORTEST = 10.0D;
    private static final double LEAP_SINK = -22.0D;
    private static final double LEAP_HOP = 4.0D;
    private static final double LEAP_LANDING = 8.0D;
    private static final float DAMAGE = 1.4F;
    private static final double KNOCKBACK = 1.6D;
    private static final double LIFT = 0.4D;

    private final LivingEntity victim;
    private final Set<UUID> struck = new HashSet<>();
    private final boolean leap;
    @Nullable
    private Vec3 from;
    @Nullable
    private Vec3 to;
    private float yaw;

    DiveAttack(KrakenFight fight, LivingEntity victim) {
        super(fight);
        this.victim = victim;
        this.leap = !fight.aloft();
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.DIVE;
    }

    @Override
    boolean fits() {
        Vec3 me = this.victim.position();
        double distance = KrakenFight.flat(me.subtract(this.boss.base())).length();
        if (distance > LONGEST) {
            return false;
        }
        if (!this.leap) {
            return this.fight.sky().formed();
        }
        Vec3 landing = this.landing(me, this.direction(KrakenFight.yawTo(this.boss.base(), me)));
        return distance >= LEAP_SHORTEST && this.fight.site().water(landing.x, landing.z) && this.fight.site().water(me.x, me.z);
    }

    @Override
    protected void script() {
        this.yaw = KrakenFight.yawTo(this.boss.base(), this.victim.position());
        this.face(this.yaw);
        Vec3 rear = this.rearFor(this.victim.position(), this.yaw);
        this.boss.followPath(this.pathNow().to(this.ticksBetween(0.0D, REAR), rear, MotionPath.Ease.SMOOTH).build());
        this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 2.6F, 1.3F);
        this.at(AIM, this::aim);
        this.at(STRIKE - 0.3D, () -> this.sound(AntarchySoundEvents.KRAKEN_FLYING_LOOP.get(), 3.0F, 1.4F));
        this.at(STRIKE + 0.12D, this::burst);
    }

    private Vec3 direction(float yaw) {
        Vec3 ahead = KrakenFight.ahead(yaw);
        return this.leap ? ahead : new Vec3(ahead.x * LEVEL, -SLOPE, ahead.z * LEVEL).normalize();
    }

    private Vec3 landing(Vec3 me, Vec3 line) {
        return me.add(line.scale(PAST + LEAP_LANDING));
    }

    private Vec3 bundle(float yaw) {
        Vec3 ahead = KrakenFight.ahead(yaw);
        return new Vec3(ahead.x * BUNDLE_AHEAD, BUNDLE_UP, ahead.z * BUNDLE_AHEAD);
    }

    private Vec3 rearFor(Vec3 me, float yaw) {
        Vec3 line = this.direction(yaw);
        Vec3 bundle = this.bundle(yaw);
        Vec3 rear = me.subtract(line.scale(BEHIND)).subtract(bundle.x * 0.5D, DROP, bundle.z * 0.5D);
        if (this.leap) {
            return new Vec3(rear.x, this.fight.site().sunk(rear.x, rear.z, LEAP_SINK), rear.z);
        }
        return rear;
    }

    private void aim() {
        Vec3 me = this.fight.canHit(this.victim) ? this.fight.lead(this.victim, this.ticksBetween(AIM, STRIKE)) : this.boss.base().add(KrakenFight.ahead(this.yaw).scale(BEHIND));
        this.yaw = KrakenFight.yawTo(this.boss.base(), me);
        this.face(this.yaw);
        this.boss.turnTo(this.yaw, 360.0F);
        Vec3 line = this.direction(this.yaw);
        Vec3 bundle = this.bundle(this.yaw);
        this.from = me.subtract(line.scale(BEHIND));
        this.to = me.add(line.scale(PAST));
        Vec3 rear = this.boss.base();
        Vec3 through = me.subtract(line.scale(THROUGH)).subtract(bundle);
        Vec3 past = this.to.subtract(bundle);
        Vec3 slowing = past.add(line.x * BRAKE, BRAKE_UP, line.z * BRAKE);
        if (this.leap) {
            Vec3 landing = this.landing(me, line);
            through = through.add(0.0D, LEAP_HOP, 0.0D);
            past = past.add(0.0D, LEAP_HOP, 0.0D);
            slowing = new Vec3(landing.x, this.fight.site().seaFeet(landing.x, landing.z), landing.z);
        }
        this.boss.followPath(this.pathNow()
                .to(this.ticksBetween(AIM, STRIKE - 0.3D), rear, MotionPath.Ease.LINEAR)
                .to(this.ticksBetween(AIM, STRIKE + 0.06D), through, MotionPath.Ease.IN)
                .to(this.ticksBetween(AIM, STRIKE + 0.65D), past, MotionPath.Ease.LINEAR)
                .to(this.ticksBetween(AIM, STRIKE + 1.5D), slowing, MotionPath.Ease.OUT)
                .build());
    }

    @Override
    protected void everyTick(long now) {
        double time = this.time();
        if (this.from == null || this.to == null || time < STRIKE || time > STRIKE + HOLD) {
            return;
        }
        Vec3 tip = this.tip(now);
        Vec3[] rope = {this.from, tip};
        AABB area = new AABB(this.from, tip).inflate(RADIUS + PADDING + 1.0D);
        for (LivingEntity entity : this.fight.level().getEntitiesOfClass(LivingEntity.class, area, this.fight::canHit)) {
            if (this.struck.contains(entity.getUUID()) || !ArmLashAttack.touches(rope, entity, RADIUS + PADDING, 0)) {
                continue;
            }
            this.struck.add(entity.getUUID());
            this.fight.hit(entity, DAMAGE, this.from, KNOCKBACK, LIFT);
        }
    }

    private Vec3 tip(long now) {
        Vec3 body = this.boss.baseAt(now);
        Vec3 line = this.to.subtract(this.from);
        double swept = body.add(this.bundle(this.yaw)).subtract(this.from).dot(line) / line.lengthSqr();
        return this.from.lerp(this.to, Mth.clamp(swept, 0.0D, 1.0D));
    }

    private void land() {
        Vec3 water = this.fight.site().onSea(this.boss.base());
        KrakenEffects.splash(this.fight.level(), water, 8.0D);
        this.soundAt(water, SoundEvents.GENERIC_SPLASH, 3.0F, 0.5F);
        this.boss.shake(0.6F, 10);
    }

    private void burst() {
        this.boss.shake(0.8F, 10);
        if (this.from == null || this.to == null) {
            return;
        }
        if (this.leap) {
            this.at(STRIKE + 1.2D, this::land);
            return;
        }
        Vec3 me = this.from.add(this.to.subtract(this.from).scale(BEHIND / (BEHIND + PAST)));
        KrakenSky sky = this.fight.sky();
        int pool = sky.nearestPool(me);
        KrakenWater.Pool hit = sky.pool(pool);
        if (hit == null || hit.center.distanceTo(me) > KrakenSky.WIDE + RADIUS) {
            return;
        }
        KrakenEffects.splash(this.fight.level(), hit.center, 8.0D);
        KrakenEffects.rain(this.fight.level(), hit.center, KrakenSky.WIDE, 80);
        if (sky.canBurst(pool, this.fight.now())) {
            sky.burstUnseen(pool, this.fight.now());
        }
    }
}
