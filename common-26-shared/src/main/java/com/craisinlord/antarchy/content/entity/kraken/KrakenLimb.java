package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class KrakenLimb extends KrakenProp {
    public static final float RISEN_SCALE = 3.5F;
    private static final RawAnimation WRITHE = RawAnimation.begin().thenLoop("animation");
    private static final EntityDataAccessor<Boolean> RISING = SynchedEntityData.defineId(KrakenLimb.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3fc> SPOT = SynchedEntityData.defineId(KrakenLimb.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> SURFACE_AT = SynchedEntityData.defineId(KrakenLimb.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> STAY = SynchedEntityData.defineId(KrakenLimb.class, EntityDataSerializers.INT);
    private static final EntityDimensions RISEN = EntityDimensions.scalable(2.6F, 9.0F);
    private static final double SUNK = 9.0D;
    static final int RISE_TICKS = 5;
    private static final int SINK_TICKS = 10;

    public KrakenLimb(EntityType<? extends KrakenLimb> type, Level level) {
        super(type, level);
    }

    static void reach(KrakenFight fight, Vec3 hand, double seconds) {
        KrakenLimb limb = AntarchyObjects.KRAKEN_LIMB.get().create(fight.level(), EntitySpawnReason.MOB_SUMMONED);
        if (limb == null) {
            return;
        }
        limb.own(fight.boss());
        limb.place(hand, false, fight.now(), (int) Math.round(seconds * KrakenFight.TICKS));
        fight.addProp(limb);
    }

    static void rise(KrakenFight fight, Vec3 surface, long breaks, double seconds) {
        KrakenLimb limb = AntarchyObjects.KRAKEN_LIMB.get().create(fight.level(), EntitySpawnReason.MOB_SUMMONED);
        if (limb == null) {
            return;
        }
        limb.own(fight.boss());
        limb.place(surface, true, breaks, (int) Math.round(seconds * KrakenFight.TICKS));
        fight.addProp(limb);
    }

    private void place(Vec3 spot, boolean rising, long surfaceAt, int stay) {
        this.entityData.set(RISING, rising);
        this.entityData.set(SPOT, spot.toVector3f());
        this.entityData.set(SURFACE_AT, surfaceAt);
        this.entityData.set(STAY, stay);
        this.refreshDimensions();
        this.snapTo(spot.x, rising ? spot.y - SUNK : spot.y, spot.z, this.random.nextFloat() * 360.0F, 0.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RISING, false);
        builder.define(SPOT, new Vector3f());
        builder.define(SURFACE_AT, 0L);
        builder.define(STAY, 20);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (RISING.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.rising() ? RISEN : super.getDimensions(pose);
    }

    public boolean rising() {
        return this.entityData.get(RISING);
    }

    public double height(long now) {
        if (!this.rising()) {
            return 1.0D;
        }
        long surface = this.entityData.get(SURFACE_AT);
        int stay = this.entityData.get(STAY);
        if (now < surface - RISE_TICKS) {
            return 0.0D;
        }
        if (now < surface) {
            return 1.0D - (surface - now) / (double) RISE_TICKS;
        }
        if (now < surface + stay) {
            return 1.0D;
        }
        return Math.clamp(1.0D - (now - surface - stay) / (double) SINK_TICKS, 0.0D, 1.0D);
    }

    @Override
    protected void move(long now) {
        Vector3fc spot = this.entityData.get(SPOT);
        if (this.rising()) {
            this.setPos(spot.x(), spot.y() - SUNK * (1.0D - this.height(now)), spot.z());
        } else {
            this.setPos(spot.x(), spot.y(), spot.z());
        }
        if (this.level().isClientSide()) {
            KrakenSpray.tickLimb(this, now);
        }
        if (!this.level().isClientSide() && now > this.entityData.get(SURFACE_AT) + this.entityData.get(STAY) + (this.rising() ? SINK_TICKS : 0)) {
            this.discard();
        }
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved() && this.height(this.now()) > 0.6D;
    }

    @Override
    public boolean isInvisible() {
        return !this.rising() || super.isInvisible();
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (this.level().isClientSide() || this.isInvulnerableToBase(source) || source.getEntity() == null) {
            return false;
        }
        KrakenEntity owner = this.owner();
        if (owner == null || source.getEntity() instanceof KrakenEntity) {
            return false;
        }
        return owner.hurtThroughArm(source, amount);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<KrakenLimb>("writhe", 0, state -> state.setAndContinue(WRITHE)));
    }
}
