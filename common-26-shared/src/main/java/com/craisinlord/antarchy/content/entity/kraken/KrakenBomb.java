package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.effect.InkedMobEffect;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class KrakenBomb extends KrakenProp {
    public static final double RADIUS = 4.6D;
    public static final double LOB_RADIUS = 3.1D;
    static final int SWELL_TICKS = 30;
    private static final int NO_LIMB = -1;
    private static final int LOB_SWELL_TICKS = 10;
    private static final int LOB_STRAIGHT_DOWN_TICKS = 11;
    private static final float LOB_DAMAGE = 0.6F;
    private static final float LOB_KRAKEN_SHARE = 0.015F;
    private static final int GUARD_FLIGHT_TICKS = 20;
    private static final int BAT_TICKS = 11;
    private static final double BAT_ARC = 2.0D;
    private static final double TICK_FIRST = 6.0D;
    private static final double TICK_SHRINK = 0.85D;
    private static final double TICK_FASTEST = 1.6D;
    private static final double ARC = 5.0D;
    private static final float DAMAGE = 0.9F;
    private static final double KNOCKBACK = 1.4D;
    private static final double LIFT = 0.5D;
    private static final float KRAKEN_SHARE = 0.05F;
    private static final RawAnimation HELD = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation FLYING = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation SWELLING = RawAnimation.begin().thenPlayAndHold("Hit");
    private static final EntityDataAccessor<Vector3fc> FROM = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> TO = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> THROWN = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> LANDS = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DRIFTS = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> BATTED = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Vector3fc> BAT_FROM = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> LIMB = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> MARKED = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> APEX = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> GUARDS = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3fc> POST = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> SEAT = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> BAT_AT = SynchedEntityData.defineId(KrakenBomb.class, EntityDataSerializers.INT);
    private static final int SURFACE_TICKS = 12;
    private static final double SURFACE_DEPTH = 2.0D;
    private static final double BOB = 0.25D;

    @Nullable
    private KrakenFight fight;
    private boolean burst;
    private double radius = RADIUS;
    @Nullable
    private Entity batter;
    private double nextTick = -1.0D;
    private double tickGap = TICK_FIRST;

    public KrakenBomb(EntityType<? extends KrakenBomb> type, Level level) {
        super(type, level);
    }

    @Nullable
    static KrakenBomb scoop(KrakenFight fight) {
        KrakenBomb bomb = AntarchyObjects.KRAKEN_BOMB.get().create(fight.level(), EntitySpawnReason.MOB_SUMMONED);
        if (bomb == null) {
            return null;
        }
        bomb.own(fight.boss());
        bomb.fight = fight;
        Vec3 hand = fight.boss().hand(fight.now());
        bomb.snapTo(hand.x, hand.y, hand.z);
        fight.addProp(bomb);
        return bomb;
    }

    @Nullable
    static KrakenBomb drift(KrakenFight fight, Vec3 at, long surfaces, long swells, long bursts, double radius) {
        KrakenBomb bomb = AntarchyObjects.KRAKEN_BOMB.get().create(fight.level(), EntitySpawnReason.MOB_SUMMONED);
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
        bomb.snapTo(start.x, start.y, start.z);
        fight.addProp(bomb);
        return bomb;
    }

    @Nullable
    static KrakenBomb onTip(KrakenFight fight, int limb) {
        KrakenBomb bomb = AntarchyObjects.KRAKEN_BOMB.get().create(fight.level(), EntitySpawnReason.MOB_SUMMONED);
        if (bomb == null) {
            return null;
        }
        bomb.own(fight.boss());
        bomb.fight = fight;
        bomb.radius = LOB_RADIUS;
        bomb.entityData.set(LIMB, limb);
        Vec3 tip = fight.boss().limbTip(limb);
        bomb.snapTo(tip.x, tip.y, tip.z);
        fight.addProp(bomb);
        return bomb;
    }

    @Nullable
    static KrakenBomb guard(KrakenFight fight, Vec3 conduit, float seat) {
        KrakenBomb bomb = AntarchyObjects.KRAKEN_BOMB.get().create(fight.level(), EntitySpawnReason.MOB_SUMMONED);
        if (bomb == null) {
            return null;
        }
        bomb.own(fight.boss());
        bomb.fight = fight;
        bomb.entityData.set(GUARDS, true);
        bomb.entityData.set(SEAT, seat);
        bomb.post(conduit);
        Vec3 at = bomb.at(fight.now());
        bomb.snapTo(at.x, at.y, at.z);
        fight.addProp(bomb);
        return bomb;
    }

    void post(Vec3 conduit) {
        this.entityData.set(POST, conduit.toVector3f());
    }

    void leavePost(Vec3 target, long now) {
        this.throwAt(target, now, GUARD_FLIGHT_TICKS);
    }

    boolean onPost(long now) {
        return this.entityData.get(GUARDS) && now < this.entityData.get(THROWN);
    }

    void lob(long now, int flightTicks, double apex, double ground) {
        this.entityData.set(FROM, this.position().toVector3f());
        this.entityData.set(TO, new Vector3f((float) this.getX(), (float) ground, (float) this.getZ()));
        this.entityData.set(APEX, (float) apex);
        this.entityData.set(THROWN, now);
        this.entityData.set(LANDS, now + Math.max(1, flightTicks));
    }

    void mark(Vec3 spot, long now) {
        this.entityData.set(TO, spot.toVector3f());
        this.entityData.set(MARKED, now);
        this.level().playSound(null, spot.x, spot.y, spot.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, this.getSoundSource(), 1.6F, 0.55F);
    }

    private boolean lobbed() {
        return this.entityData.get(LIMB) != NO_LIMB;
    }

    public double markFill(double time) {
        long marked = this.entityData.get(MARKED);
        return marked == Long.MAX_VALUE || time < marked ? -1.0D : Math.min(1.0D, (time - marked) / Math.max(1.0D, this.entityData.get(LANDS) - marked));
    }

    public double markAge(double time) {
        return time - this.entityData.get(MARKED);
    }

    public Vec3 markSpot() {
        return new Vec3(this.entityData.get(TO));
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
        builder.define(BATTED, Long.MAX_VALUE);
        builder.define(BAT_FROM, new Vector3f());
        builder.define(LIMB, NO_LIMB);
        builder.define(MARKED, Long.MAX_VALUE);
        builder.define(APEX, 0.0F);
        builder.define(GUARDS, false);
        builder.define(POST, new Vector3f());
        builder.define(SEAT, 0.0F);
        builder.define(BAT_AT, -1);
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
        long lands = this.entityData.get(LANDS);
        return lands != Long.MAX_VALUE && now >= (this.lobbed() ? lands - LOB_SWELL_TICKS : lands);
    }

    public boolean batted() {
        return this.entityData.get(BATTED) != Long.MAX_VALUE;
    }

    public Vec3 at(long now) {
        if (this.batted()) {
            return this.flyingBack(now);
        }
        if (this.entityData.get(DRIFTS)) {
            return this.drifted(now);
        }
        if (this.onPost(now)) {
            return KrakenConduit.seat(new Vec3(this.entityData.get(POST)), this.entityData.get(SEAT), now);
        }
        if (this.held(now)) {
            KrakenEntity owner = this.owner();
            return owner == null ? this.position() : this.lobbed() ? owner.limbTip(this.entityData.get(LIMB)) : owner.hand(now);
        }
        if (this.lobbed()) {
            return this.falling(now);
        }
        Vec3 to = new Vec3(this.entityData.get(TO));
        long thrown = this.entityData.get(THROWN);
        long lands = this.entityData.get(LANDS);
        if (now >= lands) {
            return to;
        }
        double f = Math.clamp((now - thrown) / (double) (lands - thrown), 0.0D, 1.0D);
        Vec3 from = new Vec3(this.entityData.get(FROM));
        return from.lerp(to, f).add(0.0D, ARC * 4.0D * f * (1.0D - f), 0.0D);
    }

    private Vec3 falling(long now) {
        Vec3 from = new Vec3(this.entityData.get(FROM));
        Vec3 to = new Vec3(this.entityData.get(TO));
        long thrown = this.entityData.get(THROWN);
        long lands = this.entityData.get(LANDS);
        long marked = this.entityData.get(MARKED);
        double flight = Math.max(1L, lands - thrown);
        double time = Math.clamp(now - thrown, 0.0D, flight);
        double apex = this.entityData.get(APEX);
        double climb = Math.max(1.0D, apex - from.y);
        double drop = Math.max(1.0D, apex - to.y);
        double top = flight * Math.sqrt(climb) / (Math.sqrt(climb) + Math.sqrt(drop));
        double y = time < top ? apex - climb * Mth.square(1.0D - time / top) : apex - drop * Mth.square((time - top) / (flight - top));
        double across = marked == Long.MAX_VALUE ? 0.0D : Math.clamp((now - marked) / (double) Math.max(1L, lands - marked - LOB_STRAIGHT_DOWN_TICKS), 0.0D, 1.0D);
        across = across * across * (3.0D - 2.0D * across);
        return new Vec3(Mth.lerp(across, from.x, to.x), y, Mth.lerp(across, from.z, to.z));
    }

    @Nullable
    private KrakenConduit battedAt() {
        return this.level().getEntity(this.entityData.get(BAT_AT)) instanceof KrakenConduit conduit ? conduit : null;
    }

    private Vec3 flyingBack(long now) {
        Vec3 from = new Vec3(this.entityData.get(BAT_FROM));
        KrakenEntity owner = this.owner();
        KrakenConduit conduit = this.battedAt();
        Vec3 to = conduit != null ? conduit.center() : owner == null || this.entityData.get(BAT_AT) >= 0 ? from : owner.getBoundingBox().getCenter();
        double f = Math.clamp((now - this.entityData.get(BATTED)) / (double) BAT_TICKS, 0.0D, 1.0D);
        return from.lerp(to, f).add(0.0D, BAT_ARC * 4.0D * f * (1.0D - f), 0.0D);
    }

    private Vec3 drifted(long now) {
        Vec3 spot = new Vec3(this.entityData.get(FROM));
        long surfaces = this.entityData.get(THROWN);
        KrakenEntity owner = this.owner();
        KrakenWater.Whirl whirl = owner == null ? null : owner.water().whirl();
        Vec3 at = whirl == null ? spot : whirl.carry(spot, surfaces, Math.max(surfaces, now));
        double up = Math.clamp((now - surfaces) / (double) SURFACE_TICKS, 0.0D, 1.0D);
        return at.add(0.0D, -SURFACE_DEPTH * (1.0D - up * up * (3.0D - 2.0D * up)) + BOB * Math.sin(now * 0.15D), 0.0D);
    }

    @Override
    protected void move(long now) {
        this.setPos(this.at(now));
        if (this.level().isClientSide() || this.burst) {
            return;
        }
        if (this.batted()) {
            if (now >= this.entityData.get(BATTED) + BAT_TICKS) {
                if (this.entityData.get(BAT_AT) >= 0) {
                    this.burstOnConduit();
                } else {
                    this.burstOnKraken();
                }
            }
            return;
        }
        long lands = this.entityData.get(LANDS);
        if (lands == Long.MAX_VALUE || now < lands) {
            return;
        }
        if (this.lobbed()) {
            this.explode(null, false);
            return;
        }
        int fuse = this.entityData.get(FUSE);
        if (now >= lands + fuse) {
            this.explode(null, false);
            return;
        }
        this.tickWhileSwelling(now - lands, fuse);
    }

    private void tickWhileSwelling(long since, int fuse) {
        if (this.nextTick < 0.0D) {
            this.nextTick = 0.0D;
            this.tickGap = TICK_FIRST * fuse / SWELL_TICKS;
        }
        if (since >= this.nextTick) {
            float pitch = 1.5F + 0.5F * (float) since / fuse;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.NOTE_BLOCK_BIT.value(), this.getSoundSource(), 1.4F, pitch);
            this.nextTick += this.tickGap;
            this.tickGap = Math.max(TICK_FASTEST, this.tickGap * TICK_SHRINK);
        }
    }

    private boolean bat(Entity batter, long now) {
        KrakenEntity owner = this.owner();
        if (owner == null || this.lobbed() || this.entityData.get(DRIFTS) || !this.swelling(now) && !this.onPost(now)) {
            return false;
        }
        KrakenConduit conduit = owner.stage() == KrakenStage.CONDUITS ? KrakenConduit.nearest(this) : null;
        if (conduit == null && !owner.stage().fighting()) {
            return false;
        }
        this.entityData.set(BAT_AT, conduit == null ? -1 : conduit.getId());
        this.batter = batter;
        this.entityData.set(BAT_FROM, this.position().toVector3f());
        this.entityData.set(BATTED, now);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, this.getSoundSource(), 1.6F, 0.8F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TRIDENT_THROW.value(), this.getSoundSource(), 1.4F, 0.7F);
        if (this.level() instanceof ServerLevel level) {
            BossVfx.play(level, BossVfx.CANNON_SPLASH, this.position(), 0.8F);
        }
        return true;
    }

    private void burstOnConduit() {
        this.burst = true;
        Vec3 at = this.position();
        if (this.level() instanceof ServerLevel level) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 2.4F, 0.9F);
            KrakenEffects.inkBurst(level, this.owner(), at, LOB_RADIUS, false);
        }
        KrakenConduit conduit = this.battedAt();
        if (conduit != null) {
            conduit.strike(KrakenConduit.OWN_WEAPON_HITS);
        }
        this.discard();
    }

    private void burstOnKraken() {
        KrakenEntity owner = this.owner();
        Entity cause = this.batter;
        this.burst = true;
        Vec3 at = this.position();
        if (this.level() instanceof ServerLevel level) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 2.4F, 0.9F);
            KrakenEffects.inkBurst(level, owner, at, this.radius, true);
        }
        if (owner != null) {
            owner.hurtByOwn(cause == null ? this : cause, owner.getMaxHealth() * KRAKEN_SHARE);
            owner.shake(0.6F, 12);
            owner.playSound(AntarchySoundEvents.KRAKEN_HURT.get(), 3.0F, 0.8F);
        }
        this.discard();
    }

    void burstInHand(@Nullable Entity cause) {
        if (this.burst) {
            return;
        }
        KrakenEntity owner = this.owner();
        this.explode(cause, true);
        if (owner != null) {
            owner.hurtByOwn(cause == null ? this : cause, owner.getMaxHealth() * (this.lobbed() ? LOB_KRAKEN_SHARE : KRAKEN_SHARE));
            owner.bombBurstInHand();
        }
    }

    private void explode(@Nullable Entity cause, boolean inHand) {
        this.burst = true;
        Vec3 at = this.position();
        if (this.level() instanceof ServerLevel level) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), this.getSoundSource(), 2.0F, 0.9F);
            level.playSound(null, at.x, at.y, at.z, AntarchySoundEvents.KRAKEN_HURT.get(), this.getSoundSource(), 1.0F, 1.49F);
            KrakenEffects.inkBurst(level, this.owner(), at, this.radius, inHand);
            if (this.fight != null) {
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(this.radius + 2.0D), this.fight::canHit)) {
                    Vec3 middle = victim.position().add(0.0D, victim.getBbHeight() * 0.5D, 0.0D);
                    if (middle.distanceTo(at) < this.radius + victim.getBbWidth() * 0.5D) {
                        if (this.fight.hit(victim, this.lobbed() ? LOB_DAMAGE : DAMAGE, at, KNOCKBACK, LIFT)) {
                            InkedMobEffect.splatter(victim);
                        }
                    }
                }
            }
        }
        this.discard();
    }

    void leave() {
        if (!this.burst && !this.isRemoved() && this.level() instanceof ServerLevel level) {
            this.burst = true;
            KrakenEffects.ink(level, this.owner(), this.position(), 24);
            this.discard();
        }
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved() && !this.burst && !this.batted();
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (this.level().isClientSide() || this.burst || this.batted() || this.isInvulnerableToBase(source)) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (!(attacker instanceof Player)) {
            return false;
        }
        long now = this.now();
        if (this.onPost(now)) {
            if (source.getDirectEntity() != attacker || !this.bat(attacker, now)) {
                this.explode(attacker, false);
            }
        } else if (this.held(now)) {
            this.burstInHand(attacker);
        } else if (source.getDirectEntity() == attacker && this.bat(attacker, now)) {
            return true;
        } else {
            this.explode(attacker, false);
        }
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<KrakenBomb>("pose", 2, state -> {
            long now = this.now();
            if (this.swelling(now) && !this.batted()) {
                return state.setAndContinue(SWELLING);
            }
            return state.setAndContinue(this.held(now) ? HELD : FLYING);
        }));
    }
}
