package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class KrakenMissile extends KrakenProp {
    public static final double SPEED = 42.0D / KrakenFight.TICKS;
    static final double RADIUS = 0.9D;
    private static final double PADDING = 0.4D;
    static final double OVERSHOOT = 8.0D;
    private static final double RECOIL = 0.8D;
    private static final int DAZED_TICKS = 60;
    private static final int LEAD_ROUNDS = 3;
    private static final float DAMAGE = 0.6F;
    private static final double KNOCKBACK = 0.9D;
    static final double BODY_MARGIN = 1.5D;
    private static final double BOMB_REACH = 1.6D;
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("swim");
    private static final EntityDataAccessor<Vector3fc> START = SynchedEntityData.defineId(KrakenMissile.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> HANG = SynchedEntityData.defineId(KrakenMissile.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> AIM = SynchedEntityData.defineId(KrakenMissile.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> LEAVES = SynchedEntityData.defineId(KrakenMissile.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> HANGS = SynchedEntityData.defineId(KrakenMissile.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FIRES = SynchedEntityData.defineId(KrakenMissile.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> RANGE = SynchedEntityData.defineId(KrakenMissile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> STOPPED = SynchedEntityData.defineId(KrakenMissile.class, EntityDataSerializers.LONG);

    @Nullable
    private LivingEntity victim;
    @Nullable
    private KrakenFight fight;
    private boolean locked;
    private boolean fired;
    private boolean leads;

    public KrakenMissile(EntityType<? extends KrakenMissile> type, Level level) {
        super(type, level);
    }

    static void launch(KrakenFight fight, LivingEntity victim, Vec3 start, Vec3 hang, long leaves, long hangs, long fires) {
        launch(fight, victim, start, hang, leaves, hangs, fires, false);
    }

    static void launch(KrakenFight fight, LivingEntity victim, Vec3 start, Vec3 hang, long leaves, long hangs, long fires, boolean leads) {
        KrakenMissile missile = AntarchyObjects.KRAKEN_MISSILE.get().create(fight.level(), EntitySpawnReason.MOB_SUMMONED);
        if (missile == null) {
            return;
        }
        missile.own(fight.boss());
        missile.fight = fight;
        missile.victim = victim;
        missile.leads = leads;
        missile.entityData.set(START, start.toVector3f());
        missile.entityData.set(HANG, hang.toVector3f());
        missile.entityData.set(LEAVES, leaves);
        missile.entityData.set(HANGS, hangs);
        missile.entityData.set(FIRES, fires);
        missile.point(victim.position().subtract(hang));
        missile.snapTo(start.x, start.y, start.z);
        fight.addProp(missile);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(START, new Vector3f());
        builder.define(HANG, new Vector3f());
        builder.define(AIM, new Vector3f(0.0F, 0.0F, 1.0F));
        builder.define(LEAVES, 0L);
        builder.define(HANGS, 0L);
        builder.define(FIRES, 0L);
        builder.define(RANGE, 0.0F);
        builder.define(STOPPED, Long.MAX_VALUE);
    }

    public Vec3 aim() {
        return new Vec3(this.entityData.get(AIM));
    }

    public boolean flying(long now) {
        return now >= this.entityData.get(FIRES) && now < this.entityData.get(STOPPED) && this.travelled(now) < this.entityData.get(RANGE);
    }

    public boolean hanging(long now) {
        return now >= this.entityData.get(HANGS) && now < this.entityData.get(FIRES);
    }

    private double travelled(long now) {
        return Math.max(0.0D, now - this.entityData.get(FIRES)) * SPEED;
    }

    private void point(Vec3 direction) {
        if (direction.lengthSqr() > 1.0E-6D) {
            this.entityData.set(AIM, direction.normalize().toVector3f());
        }
    }

    public Vec3 at(long now) {
        Vec3 start = new Vec3(this.entityData.get(START));
        Vec3 hang = new Vec3(this.entityData.get(HANG));
        long leaves = this.entityData.get(LEAVES);
        long hangs = this.entityData.get(HANGS);
        long fires = this.entityData.get(FIRES);
        if (now < hangs) {
            double f = Math.clamp((now - leaves) / (double) Math.max(1L, hangs - leaves), 0.0D, 1.0D);
            return start.lerp(hang, f * f * (3.0D - 2.0D * f));
        }
        Vec3 aim = this.aim();
        if (now < fires) {
            return hang;
        }
        double range = this.entityData.get(RANGE);
        long stopped = this.entityData.get(STOPPED);
        double flown = Math.min(range, Math.max(0.0D, Math.min(now, stopped) - fires) * SPEED);
        Vec3 end = hang.subtract(aim.scale(RECOIL)).add(aim.scale(flown));
        long rest = Math.min(stopped, fires + (long) Math.ceil(range / SPEED));
        if (now > rest) {
            double seconds = (now - rest) / KrakenFight.TICKS;
            end = end.add(0.0D, Math.sin(seconds * 3.0D) * 0.15D - seconds * 0.2D, 0.0D);
        }
        return end;
    }

    @Override
    protected void move(long now) {
        Vec3 before = this.position();
        Vec3 here = this.at(now);
        this.setPos(here);
        Vec3 aim = this.aim();
        this.setYRot((float) (Mth.atan2(-aim.x, aim.z) * Mth.RAD_TO_DEG));
        this.setXRot((float) (-Math.asin(Math.clamp(aim.y, -1.0D, 1.0D)) * Mth.RAD_TO_DEG));
        if (this.level().isClientSide()) {
            if (this.flying(now)) {
                this.level().addParticle(ParticleTypes.BUBBLE, here.x, here.y, here.z, -aim.x * 0.1D, -aim.y * 0.1D, -aim.z * 0.1D);
            }
            return;
        }
        this.steer(now);
        if (this.flying(now) && this.fired) {
            this.strike(before, here);
        }
        long fires = this.entityData.get(FIRES);
        long ends = Math.min(this.entityData.get(STOPPED), fires + (long) Math.ceil(this.entityData.get(RANGE) / SPEED));
        if (this.locked && now > ends + DAZED_TICKS) {
            this.poof();
        }
    }

    private void steer(long now) {
        Vec3 hang = new Vec3(this.entityData.get(HANG));
        if (!this.locked) {
            if (this.victim != null && this.victim.isAlive() && !this.victim.isRemoved()) {
                this.point(this.victim.position().add(0.0D, this.victim.getBbHeight() * 0.5D, 0.0D).subtract(hang));
            }
            if (now >= this.entityData.get(HANGS)) {
                this.lock(hang, now);
            }
        }
        if (!this.fired && now >= this.entityData.get(FIRES)) {
            this.fired = true;
            this.level().playSound(null, hang.x, hang.y, hang.z, AntarchySoundEvents.MISSILE_SQUID_ATTACK.get(), this.getSoundSource(), 2.2F, 1.0F);
        }
    }

    private void lock(Vec3 hang, long now) {
        this.locked = true;
        Vec3 target = hang.add(this.aim().scale(16.0D));
        if (this.victim != null && this.victim.isAlive() && !this.victim.isRemoved()) {
            target = this.victim.position().add(0.0D, this.victim.getBbHeight() * 0.5D, 0.0D);
            if (this.leads || this.victim.isFallFlying()) {
                Vec3 velocity = this.fight != null ? this.fight.motionOf(this.victim) : this.victim.getDeltaMovement();
                Vec3 ahead = target;
                long untilFire = this.entityData.get(FIRES) - now;
                for (int i = 0; i < LEAD_ROUNDS; i++) {
                    ahead = target.add(velocity.scale(untilFire + ahead.distanceTo(hang) / SPEED));
                }
                target = ahead;
            }
        }
        this.point(target.subtract(hang));
        double range = target.distanceTo(hang) + OVERSHOOT;
        KrakenEntity owner = this.owner();
        if (owner != null) {
            range = Math.min(range, owner.bodyAlong(hang, hang.add(this.aim().scale(range)), BODY_MARGIN) - BODY_MARGIN);
        }
        this.entityData.set(RANGE, (float) Math.max(0.0D, range));
    }

    private void strike(Vec3 from, Vec3 to) {
        if (this.fight == null || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() == HitResult.Type.BLOCK) {
            to = wall.getLocation();
        }
        AABB sweep = new AABB(from, to).inflate(RADIUS + PADDING + 1.0D);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, sweep, this.fight::canHit);
        for (LivingEntity entity : victims) {
            double half = entity.getBbWidth() * 0.5D;
            Vec3 middle = entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
            if (KrakenWater.distanceToSegment(middle.x, middle.y, middle.z, from, to) < RADIUS + PADDING + half) {
                this.fight.hit(entity, DAMAGE, from, KNOCKBACK, 0.3D);
                this.stop(to);
                return;
            }
        }
        for (KrakenBomb bomb : level.getEntitiesOfClass(KrakenBomb.class, sweep, bomb -> bomb.held(this.now()))) {
            Vec3 at = bomb.position();
            if (KrakenWater.distanceToSegment(at.x, at.y, at.z, from, to) < BOMB_REACH) {
                bomb.burstInHand(null);
                this.stop(to);
                return;
            }
        }
        if (wall.getType() == HitResult.Type.BLOCK) {
            this.stop(to);
        }
    }

    private void stop(Vec3 at) {
        this.entityData.set(STOPPED, this.now());
        this.poofAt(at);
        this.discard();
    }

    private void poof() {
        this.poofAt(this.position());
        this.discard();
    }

    private void poofAt(Vec3 at) {
        if (this.level() instanceof ServerLevel level) {
            KrakenEffects.ink(level, this.owner(), at, 18);
            KrakenEffects.squidEnd(level, at);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SQUID_SQUIRT, this.getSoundSource(), 1.4F, 0.9F);
        }
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (this.level().isClientSide() || this.isInvulnerableToBase(source) || source.getEntity() instanceof KrakenEntity) {
            return false;
        }
        this.poof();
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<KrakenMissile>("swim", 0, state -> state.setAndContinue(SWIM)));
    }
}
