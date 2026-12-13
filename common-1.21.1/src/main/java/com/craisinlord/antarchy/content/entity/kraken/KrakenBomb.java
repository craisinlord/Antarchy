package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

public class KrakenBomb extends KrakenProp {
    public static final double RADIUS = 4.6D;
    static final int SWELL_TICKS = 8;
    private static final double ARC = 5.0D;
    private static final float DAMAGE = 0.9F;
    private static final double KNOCKBACK = 1.4D;
    private static final double LIFT = 0.5D;
    private static final float KRAKEN_SHARE = 0.05F;
    private static final RawAnimation HELD = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation FLYING = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation SWELLING = RawAnimation.begin().thenPlayAndHold("Hit");
    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> TO = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> THROWN = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> LANDS = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DRIFTS = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.BOOLEAN);
    private static final int SURFACE_TICKS = 12;
    private static final double SURFACE_DEPTH = 2.0D;
    private static final double BOB = 0.25D;

    @Nullable
    private KrakenFight fight;
    private boolean burst;
    private double radius = RADIUS;

    public KrakenBomb(EntityType<? extends KrakenBomb> type, Level level) {
        super(type, level);
    }

    @Nullable
    static KrakenBomb scoop(KrakenFight fight) {
        KrakenBomb bomb = AntarchyObjects.KRAKEN_BOMB.get().create(fight.level());
        if (bomb == null) {
            return null;
        }
        bomb.own(fight.boss());
        bomb.fight = fight;
        Vec3 hand = fight.boss().hand(fight.now());
        bomb.moveTo(hand.x, hand.y, hand.z);
        fight.addProp(bomb);
        return bomb;
    }

    /**
     * The whirlpool's bomb: it bobs up out of the sea at `at` and rides the current with everyone else, swells from `swells`
     * and bursts at `bursts`. Nobody throws it, so it has no hand to be shot out of.
     */
    @Nullable
    static KrakenBomb drift(KrakenFight fight, Vec3 at, long surfaces, long swells, long bursts, double radius) {
        KrakenBomb bomb = AntarchyObjects.KRAKEN_BOMB.get().create(fight.level());
        if (bomb == null) {
            return null;
        }
        bomb.own(fight.boss());
        bomb.fight = fight;
        bomb.radius = radius;
        bomb.entityData.set(DRIFTS, true);
        bomb.entityData.set(FROM, at.toVector3f());
        bomb.entityData.set(TO, at.toVector3f());
        bomb.entityData.set(THROWN, surfaces);
        bomb.entityData.set(LANDS, swells);
        bomb.entityData.set(FUSE, (int) Math.max(1L, bursts - swells));
        Vec3 start = bomb.at(surfaces);
        bomb.moveTo(start.x, start.y, start.z);
        fight.addProp(bomb);
        return bomb;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FROM, new Vector3f());
        builder.define(TO, new Vector3f());
        builder.define(THROWN, Long.MAX_VALUE);
        builder.define(LANDS, Long.MAX_VALUE);
        builder.define(FUSE, SWELL_TICKS);
        builder.define(DRIFTS, false);
    }

    void throwAt(Vec3 target, long now, int flightTicks) {
        this.entityData.set(FROM, this.position().toVector3f());
        this.entityData.set(TO, target.toVector3f());
        this.entityData.set(THROWN, now);
        this.entityData.set(LANDS, now + Math.max(1, flightTicks));
    }

    public boolean held(long now) {
        return !this.entityData.get(DRIFTS) && now < this.entityData.get(THROWN);
    }

    public boolean swelling(long now) {
        return now >= this.entityData.get(LANDS);
    }

    public Vec3 at(long now) {
        if (this.entityData.get(DRIFTS)) {
            return this.drifted(now);
        }
        if (this.held(now)) {
            KrakenEntity owner = this.owner();
            return owner == null ? this.position() : owner.hand(now);
        }
        Vec3 to = new Vec3(this.entityData.get(TO));
        long thrown = this.entityData.get(THROWN);
        long lands = this.entityData.get(LANDS);
        if (now >= lands) {
            return to;
        }
        double f = Mth.clamp((now - thrown) / (double) (lands - thrown), 0.0D, 1.0D);
        Vec3 from = new Vec3(this.entityData.get(FROM));
        return from.lerp(to, f).add(0.0D, ARC * 4.0D * f * (1.0D - f), 0.0D);
    }

    private Vec3 drifted(long now) {
        Vec3 spot = new Vec3(this.entityData.get(FROM));
        long surfaces = this.entityData.get(THROWN);
        KrakenEntity owner = this.owner();
        KrakenWater.Whirl whirl = owner == null ? null : owner.water().whirl();
        Vec3 at = whirl == null ? spot : whirl.carry(spot, surfaces, Math.max(surfaces, now));
        double up = Mth.clamp((now - surfaces) / (double) SURFACE_TICKS, 0.0D, 1.0D);
        return at.add(0.0D, -SURFACE_DEPTH * (1.0D - up * up * (3.0D - 2.0D * up)) + BOB * Math.sin(now * 0.15D), 0.0D);
    }

    @Override
    protected void move(long now) {
        this.setPos(this.at(now));
        if (this.level().isClientSide || this.burst) {
            return;
        }
        long lands = this.entityData.get(LANDS);
        if (lands != Long.MAX_VALUE && now >= lands + this.entityData.get(FUSE)) {
            this.explode(null);
        }
    }

    void burstInHand(@Nullable Entity cause) {
        if (this.burst) {
            return;
        }
        KrakenEntity owner = this.owner();
        this.explode(cause);
        if (owner != null) {
            owner.hurtByOwn(cause == null ? this : cause, owner.getMaxHealth() * KRAKEN_SHARE);
            owner.bombBurstInHand();
        }
    }

    private void explode(@Nullable Entity cause) {
        this.burst = true;
        Vec3 at = this.position();
        if (this.level() instanceof ServerLevel level) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 2.0F, 0.9F);
            level.playSound(null, at.x, at.y, at.z, AntarchySoundEvents.KRAKEN_HURT.get(), this.getSoundSource(), 1.0F, 1.49F);
            KrakenEffects.inkBurst(level, this.owner(), at, this.radius);
            if (this.fight != null) {
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(this.radius + 2.0D), this.fight::canHit)) {
                    Vec3 middle = victim.position().add(0.0D, victim.getBbHeight() * 0.5D, 0.0D);
                    if (middle.distanceTo(at) < this.radius + victim.getBbWidth() * 0.5D) {
                        this.fight.hit(victim, DAMAGE, at, KNOCKBACK, LIFT);
                    }
                }
            }
        }
        this.discard();
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved() && !this.burst;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.burst || this.isInvulnerableTo(source)) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (!(attacker instanceof Player)) {
            return false;
        }
        if (this.held(this.now())) {
            this.burstInHand(attacker);
        } else {
            this.explode(attacker);
        }
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "pose", 2, state -> {
            long now = this.now();
            if (this.swelling(now)) {
                return state.setAndContinue(SWELLING);
            }
            return state.setAndContinue(this.held(now) ? HELD : FLYING);
        }));
    }
}
