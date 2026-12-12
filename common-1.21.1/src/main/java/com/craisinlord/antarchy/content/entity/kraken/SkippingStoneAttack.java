package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SkippingStoneAttack extends KrakenAttack {
    static final double CLIP_FROM = 2.0D;
    static final double CATCH = CLIP_FROM + 0.34D;
    static final double GLOW_FROM = CATCH - 1.375D;
    static final double RELEASE = CLIP_FROM + 2.68D;
    static final double LENGTH = RELEASE + 1.2D;
    private static final double AIM_UNTIL = GLOW_FROM;
    private static final double CATCH_WINDOW = 0.11D;
    private static final double FLYER_FROM = 0.0D;
    private static final double FLYER_TO = CATCH - CLIP_FROM + 0.3D;
    private static final double FLYER_REACH = 1.5D;
    private static final double RADIUS = 1.9D;
    private static final double PADDING = 0.4D;
    private static final double FLYER_CATCH = RADIUS + PADDING + FLYER_REACH;
    private static final double SHORTEST = 6.0D;
    private static final double LONGEST = 21.0D;
    private static final float CATCH_DAMAGE = 0.5F;
    private static final float BOUNCE_DAMAGE = 0.15F;
    private static final double[][] SKIPS = {{0.65D, 13.0D, 3.0D}, {0.5D, 9.0D, 2.6D}, {0.4D, 6.0D, 1.5D}};
    private static final double LAND_HEIGHT_SHARE = 0.6D;
    private static final double POOL_FLIGHT = 0.9D;
    private static final double POOL_ARC = 5.0D;
    private static final double SWERVE = 0.3D;
    private static final double[][] LEAN = {
            {CLIP_FROM + 0.6D, 0.0D, 0.0D}, {CLIP_FROM + 1.6D, -2.0D, 2.0D}, {RELEASE - 0.15D, -2.6D, 2.3D},
            {RELEASE + 0.2D, 3.5D, -1.5D}, {LENGTH, 0.0D, 0.0D}};

    private final LivingEntity victim;
    private final List<Hop> hops = new ArrayList<>();
    @Nullable
    private LivingEntity held;
    @Nullable
    private LivingEntity thrown;
    private long thrownAt;
    private boolean caught;

    SkippingStoneAttack(KrakenFight fight, LivingEntity victim) {
        super(fight);
        this.victim = victim;
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.SKIP;
    }

    @Override
    boolean fits() {
        if (!KrakenArms.ready()) {
            return false;
        }
        if (this.victim.isFallFlying()) {
            return this.flyerPass(0.0D).gap() <= FLYER_CATCH;
        }
        double distance = KrakenFight.flat(this.victim.position().subtract(this.boss.base())).length();
        return distance >= SHORTEST && distance <= LONGEST;
    }

    @Override
    protected void script() {
        this.boss.followPath(this.pathNow().to(1.0D, this.boss.base(), MotionPath.Ease.LINEAR).build());
        this.at(AIM_UNTIL, this::lean);
        this.at(CLIP_FROM, () -> this.sound(AntarchySoundEvents.KRAKEN_SPIN.get(), 2.0F, 1.1F));
        this.at(RELEASE, this::release);
    }

    private void lean() {
        if (this.fight.canHit(this.victim)) {
            this.boss.turnTo(this.aimYaw(AIM_UNTIL), 360.0F);
        }
        this.hold();
        Vec3 feet = this.boss.base();
        Vec3 ahead = KrakenFight.ahead(this.boss.facingYaw());
        MotionPath.Builder path = this.pathNow();
        for (double[] key : LEAN) {
            path.to(this.ticksBetween(AIM_UNTIL, key[0]), feet.add(ahead.x * key[1], key[2], ahead.z * key[1]), MotionPath.Ease.SMOOTH);
        }
        this.boss.followPath(path.build());
    }

    @Override
    protected void everyTick(long now) {
        double time = this.time();
        if (time < AIM_UNTIL && this.fight.canHit(this.victim)) {
            this.face(this.aimYaw(time));
        }
        if (!this.caught && time >= CLIP_FROM + FLYER_FROM && time <= CLIP_FROM + FLYER_TO) {
            this.tryCatch(time, true);
        }
        if (!this.caught && time >= CATCH && time <= CATCH + CATCH_WINDOW) {
            this.tryCatch(CATCH, false);
        }
        if (this.held != null && (!this.held.isAlive() || this.held.isRemoved() || this.held.getVehicle() != this.boss)) {
            this.held = null;
        }
        this.skip(now);
    }

    private float aimYaw(double time) {
        if (this.victim.isFallFlying()) {
            return this.flyerPass(time).yaw();
        }
        return KrakenArms.yawToPass(KrakenArms.Clip.GRAB, CATCH - CLIP_FROM, this.boss.base(), this.victim.position());
    }

    private KrakenArms.Pass flyerPass(double time) {
        Vec3 feet = this.boss.base();
        double ticksPerSecond = KrakenFight.TICKS / this.speed();
        return KrakenArms.pass(KrakenArms.Clip.GRAB, FLYER_FROM, FLYER_TO,
                seconds -> this.fight.lead(this.victim, (CLIP_FROM + seconds - time) * ticksPerSecond).subtract(feet));
    }

    private void tryCatch(double time, boolean flyersOnly) {
        Vec3[] arm = KrakenArms.world(KrakenArms.Clip.GRAB, time - CLIP_FROM, this.boss.position(), this.boss.facingYaw());
        double reach = flyersOnly ? FLYER_CATCH : RADIUS + PADDING;
        AABB area = new AABB(arm[1], arm[1]);
        for (Vec3 point : arm) {
            area = area.minmax(new AABB(point, point));
        }
        LivingEntity closest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity entity : this.fight.level().getEntitiesOfClass(LivingEntity.class, area.inflate(reach + 2.0D), this.fight::canHit)) {
            if (flyersOnly && !entity.isFallFlying() || !ArmLashAttack.touches(arm, entity, reach, 1)) {
                continue;
            }
            double distance = entity.position().distanceTo(arm[KrakenArms.HAND]);
            if (distance < best) {
                best = distance;
                closest = entity;
            }
        }
        if (closest == null) {
            return;
        }
        if (closest.isPassenger()) {
            closest.stopRiding();
        }
        this.caught = true;
        if (!this.fight.hit(closest, CATCH_DAMAGE, this.boss.base(), 0.0D, 0.0D)) {
            return;
        }
        if (closest.startRiding(this.boss, true)) {
            this.held = closest;
            this.sound(AntarchySoundEvents.KRAKEN_ATTACK.get(), 2.4F, 1.0F);
        }
    }

    private void release() {
        LivingEntity victim = this.held;
        this.held = null;
        if (victim == null || !victim.isAlive() || victim.isRemoved()) {
            return;
        }
        victim.stopRiding();
        this.fight.ground(victim);
        this.thrown = victim;
        this.thrownAt = this.fight.now();
        this.plan(victim.position());
        this.sound(AntarchySoundEvents.KRAKEN_ATTACK.get(), 2.4F, 0.9F);
    }

    private void plan(Vec3 from) {
        this.hops.clear();
        KrakenSky sky = this.fight.sky();
        if (this.fight.aloft() && sky.formed()) {
            int here = sky.nearestPool(this.boss.base());
            int there = (here + KrakenSky.POOLS / 2) % KrakenSky.POOLS;
            KrakenWater.Pool pool = sky.pool(there);
            if (pool != null) {
                this.hops.add(new Hop(from, pool.center, POOL_FLIGHT, POOL_ARC, false));
                this.until(Math.max(RELEASE + POOL_FLIGHT * this.fight.speed() + 0.2D, LENGTH));
                return;
            }
        }
        Vec3 away = KrakenFight.flat(from.subtract(this.boss.base()));
        away = away.lengthSqr() < 1.0E-4D ? KrakenFight.ahead(this.boss.facingYaw()) : away.normalize();
        double swerve = (this.fight.random().nextDouble() - 0.5D) * 2.0D * SWERVE;
        away = away.yRot((float) swerve);
        Vec3 at = from;
        double seconds = 0.0D;
        for (double[] skip : SKIPS) {
            Vec3 to = this.fight.site().onSea(at.add(away.scale(skip[1])));
            boolean sea = this.fight.site().water(to.x, to.z);
            double high = sea ? skip[2] : skip[2] * LAND_HEIGHT_SHARE;
            this.hops.add(new Hop(at, to.add(0.0D, sea ? -0.4D : 0.1D, 0.0D), skip[0], high, true));
            at = to;
            seconds += skip[0];
        }
        this.until(Math.max(RELEASE + seconds * this.fight.speed() + 0.2D, LENGTH));
    }

    private void skip(long now) {
        LivingEntity victim = this.thrown;
        if (victim == null || this.hops.isEmpty()) {
            return;
        }
        if (!victim.isAlive() || victim.isRemoved() || victim.level() != this.fight.level() || victim.isPassenger()) {
            this.thrown = null;
            this.hops.clear();
            return;
        }
        double seconds = (now - this.thrownAt) / KrakenFight.TICKS;
        Hop hop = this.hops.getFirst();
        if (seconds >= hop.seconds()) {
            this.hops.removeFirst();
            this.thrownAt += Math.round(hop.seconds() * KrakenFight.TICKS);
            if (hop.splash()) {
                this.bounce(victim, hop.to());
            }
            if (this.hops.isEmpty()) {
                victim.setDeltaMovement(victim.getDeltaMovement().multiply(0.2D, 0.0D, 0.2D));
                victim.hurtMarked = true;
                this.thrown = null;
                return;
            }
            hop = this.hops.getFirst();
            seconds = (now - this.thrownAt) / KrakenFight.TICKS;
        }
        Vec3 next = hop.at(Math.min(hop.seconds(), seconds + 1.0D / KrakenFight.TICKS));
        victim.setDeltaMovement(next.subtract(victim.position()));
        victim.hurtMarked = true;
        victim.resetFallDistance();
    }

    private void bounce(LivingEntity victim, Vec3 at) {
        KrakenEffects.splash(this.fight.level(), this.boss, this.fight.site().onSea(at), 2.0D);
        this.soundAt(at, SoundEvents.GENERIC_SPLASH, 2.0F, 1.0F + this.hops.size() * 0.1F);
        victim.invulnerableTime = 0;
        this.fight.hit(victim, BOUNCE_DAMAGE, at, 0.0D, 0.0D);
    }

    @Override
    protected void stop() {
        if (this.held != null && this.held.getVehicle() == this.boss) {
            this.held.stopRiding();
            this.fight.ground(this.held);
        }
        this.held = null;
        this.thrown = null;
        this.hops.clear();
    }

    private record Hop(Vec3 from, Vec3 to, double seconds, double high, boolean splash) {
        Vec3 at(double time) {
            double f = Mth.clamp(time / this.seconds, 0.0D, 1.0D);
            return this.from.lerp(this.to, f).add(0.0D, 4.0D * this.high * f * (1.0D - f), 0.0D);
        }
    }
}
