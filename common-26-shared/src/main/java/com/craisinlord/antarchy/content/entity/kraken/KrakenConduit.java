package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.geckolib.animatable.manager.AnimatableManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class KrakenConduit extends KrakenProp {
    public static final int HITS = 5;
    public static final int RISE_TICKS = 24;
    static final int OWN_WEAPON_HITS = 3;
    static final double REACH = 1.3D;
    private static final int HIT_GAP_TICKS = 10;
    private static final int AMBIENT_TICKS = 45;
    private static final double RISES = 5.0D;
    private static final double SEAT_RADIUS = 4.4D;
    private static final double SEAT_BELOW = 2.5D;
    private static final double SEAT_TURN = 0.045D;
    private static final double BAT_RANGE = 24.0D;
    private static final EntityDataAccessor<Vector3fc> CENTER = SynchedEntityData.defineId(KrakenConduit.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> BORN = SynchedEntityData.defineId(KrakenConduit.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> STRUCK = SynchedEntityData.defineId(KrakenConduit.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> STRUCK_AT = SynchedEntityData.defineId(KrakenConduit.class, EntityDataSerializers.LONG);

    private boolean woken;

    public KrakenConduit(EntityType<? extends KrakenConduit> type, Level level) {
        super(type, level);
    }

    @Nullable
    static KrakenConduit raise(KrakenFight fight, Vec3 center, int struck) {
        KrakenConduit conduit = AntarchyObjects.KRAKEN_CONDUIT.get().create(fight.level(), EntitySpawnReason.MOB_SUMMONED);
        if (conduit == null) {
            return null;
        }
        conduit.own(fight.boss());
        conduit.entityData.set(BORN, fight.now());
        conduit.entityData.set(STRUCK, struck);
        conduit.center(center);
        conduit.move(fight.now());
        fight.addProp(conduit);
        return conduit;
    }

    static Vec3 seat(Vec3 conduit, float seat, long now) {
        double angle = seat + now * SEAT_TURN;
        return conduit.add(Math.sin(angle) * SEAT_RADIUS, 0.35D * Math.sin(now * 0.1D + seat * 3.0D) - SEAT_BELOW, Math.cos(angle) * SEAT_RADIUS);
    }

    static Vec3 heading(float seat, long now) {
        double angle = seat + now * SEAT_TURN;
        return new Vec3(Math.cos(angle), 0.0D, -Math.sin(angle));
    }

    @Nullable
    static KrakenConduit nearest(Entity to) {
        KrakenConduit best = null;
        for (KrakenConduit conduit : to.level().getEntitiesOfClass(KrakenConduit.class, to.getBoundingBox().inflate(BAT_RANGE), KrakenConduit::live)) {
            if (best == null || conduit.center().distanceToSqr(to.position()) < best.center().distanceToSqr(to.position())) {
                best = conduit;
            }
        }
        return best;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CENTER, new Vector3f());
        builder.define(BORN, 0L);
        builder.define(STRUCK, 0);
        builder.define(STRUCK_AT, Long.MIN_VALUE);
    }

    void center(Vec3 center) {
        this.entityData.set(CENTER, center.toVector3f());
    }

    public Vec3 center() {
        return new Vec3(this.entityData.get(CENTER));
    }

    public Vec3 at(double time) {
        double f = 1.0D - Math.clamp(this.age(time) / RISE_TICKS, 0.0D, 1.0D);
        return this.center().add(0.0D, -RISES * f * f * f, 0.0D);
    }

    public double age(double time) {
        return time - this.entityData.get(BORN);
    }

    public int struck() {
        return this.entityData.get(STRUCK);
    }

    public double sinceStruck(double time) {
        long at = this.entityData.get(STRUCK_AT);
        return at == Long.MIN_VALUE ? Double.MAX_VALUE : time - at;
    }

    public boolean awake(double time) {
        return this.age(time) >= RISE_TICKS;
    }

    boolean live() {
        return !this.isRemoved() && this.struck() < HITS && this.awake(this.now());
    }

    @Override
    protected void move(long now) {
        this.setPos(this.at(now).add(0.0D, -this.getBbHeight() * 0.5D, 0.0D));
        if (!this.awake(now)) {
            return;
        }
        Vec3 at = this.center();
        if (this.level().isClientSide()) {
            Vec3 off = new Vec3(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian());
            this.level().addParticle(ParticleTypes.NAUTILUS, at.x, at.y, at.z, off.x * 2.0D, off.y * 2.0D, off.z * 2.0D);
            return;
        }
        if (!this.woken) {
            this.woken = true;
            this.level().playSound(null, at.x, at.y, at.z, SoundEvents.CONDUIT_ACTIVATE, this.getSoundSource(), 3.0F, 1.0F);
        } else if (Math.round(this.age(now)) % AMBIENT_TICKS == 0L) {
            this.level().playSound(null, at.x, at.y, at.z, SoundEvents.CONDUIT_AMBIENT, this.getSoundSource(), 2.5F, 1.0F);
        }
    }

    void strike(int hits) {
        if (!this.live() || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.entityData.set(STRUCK, Math.min(HITS, this.struck() + hits));
        this.entityData.set(STRUCK_AT, this.now());
        Vec3 at = this.center();
        level.playSound(null, at.x, at.y, at.z, BlockSounds.vanilla("block.glass.hit"), this.getSoundSource(), 1.6F, 0.6F + 0.1F * this.struck());
        level.playSound(null, at.x, at.y, at.z, SoundEvents.CONDUIT_ATTACK_TARGET, this.getSoundSource(), 1.4F, 1.1F);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 14, 0.5D, 0.5D, 0.5D, 0.3D);
    }

    void shatter() {
        if (this.level() instanceof ServerLevel level) {
            Vec3 at = this.center();
            level.playSound(null, at.x, at.y, at.z, SoundEvents.CONDUIT_DEACTIVATE, this.getSoundSource(), 4.0F, 0.9F);
            level.playSound(null, at.x, at.y, at.z, BlockSounds.vanilla("block.glass.break"), this.getSoundSource(), 3.0F, 0.6F);
            KrakenEffects.squidEnd(level, at);
            level.sendParticles(ParticleTypes.NAUTILUS, at.x, at.y, at.z, 60, 0.6D, 0.6D, 0.6D, 1.5D);
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.7D, 0.7D, 0.7D, 0.0D);
        }
        this.discard();
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved() && this.struck() < HITS;
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (this.level().isClientSide() || !this.live() || !(source.getEntity() instanceof Player) || amount <= 0.0F
                || this.sinceStruck(this.now()) < HIT_GAP_TICKS) {
            return false;
        }
        this.strike(1);
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }
}
