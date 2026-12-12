package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class QueenBeamEntity extends Entity implements GlimmerEcho {
    public static final int FADE_TICKS = 3;
    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> TO = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> HEAD = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> UNTIL = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int MAX_LIFE_TICKS = 20 * 30;
    private static final double RETARGET_TICKS = 2.0D;

    private Vec3 shownFrom = Vec3.ZERO;
    private Vec3 shownTo = Vec3.ZERO;
    private Vec3 lastFrom = Vec3.ZERO;
    private Vec3 lastTo = Vec3.ZERO;
    private double retargeted = Double.NEGATIVE_INFINITY;

    public QueenBeamEntity(EntityType<? extends QueenBeamEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    public static QueenBeamEntity fire(ServerLevel level, Vec3 from, Vec3 to, QueenHead head, long until) {
        QueenBeamEntity beam = new QueenBeamEntity(AntarchyObjects.QUEEN_BEAM.get(), level);
        beam.entityData.set(HEAD, head.ordinal());
        beam.entityData.set(START, level.getGameTime());
        beam.entityData.set(UNTIL, until);
        beam.retarget(from, to);
        level.addFreshEntity(beam);
        return beam;
    }

    public void retarget(Vec3 from, Vec3 to) {
        this.entityData.set(FROM, from.toVector3f());
        this.entityData.set(TO, to.toVector3f());
        this.setPos(from.x, from.y, from.z);
    }

    public QueenHead head() {
        return QueenHead.byId(this.entityData.get(HEAD));
    }

    public Vec3 from() {
        return new Vec3(this.entityData.get(FROM));
    }

    public Vec3 to() {
        return new Vec3(this.entityData.get(TO));
    }

    public Vec3 fromAt(double time) {
        return this.lastFrom.lerp(this.shownFrom, this.settle(time));
    }

    public Vec3 toAt(double time) {
        return this.lastTo.lerp(this.shownTo, this.settle(time));
    }

    private double settle(double time) {
        return Mth.clamp((time - this.retargeted) / RETARGET_TICKS, 0.0D, 1.0D);
    }

    public float width(double time) {
        double start = this.entityData.get(START);
        double until = this.entityData.get(UNTIL);
        float grow = (float) Mth.clamp(time - start, 0.0D, 1.0D);
        float fade = (float) Mth.clamp(1.0D - (time - until) / FADE_TICKS, 0.0D, 1.0D);
        return Math.min(grow, fade);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide) {
            return;
        }
        long now = BossClock.now(this.level());
        if (now >= this.entityData.get(UNTIL) + FADE_TICKS || this.tickCount > MAX_LIFE_TICKS) {
            this.discard();
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide || !(FROM.equals(key) || TO.equals(key))) {
            return;
        }
        double now = BossClock.renderTime(1.0F);
        boolean first = this.retargeted == Double.NEGATIVE_INFINITY;
        this.lastFrom = first ? this.from() : this.fromAt(now);
        this.lastTo = first ? this.to() : this.toAt(now);
        this.shownFrom = this.from();
        this.shownTo = this.to();
        this.retargeted = now;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(this.from(), this.to()).inflate(2.0D);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER, glimmerEcho);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FROM, new Vector3f());
        builder.define(TO, new Vector3f());
        builder.define(HEAD, 0);
        builder.define(START, 0L);
        builder.define(UNTIL, 0L);
        builder.define(GLIMMER, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
