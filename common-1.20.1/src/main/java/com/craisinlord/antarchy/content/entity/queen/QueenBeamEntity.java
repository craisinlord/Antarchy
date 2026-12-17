package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class QueenBeamEntity extends QueenPropEntity implements GlimmerEcho {
    public static final int FADE_TICKS = 3;
    private static final EntityDataAccessor<Vector3f> OFFSET = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> BASE = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> HEAD = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> BEGAN = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> UNTIL = SynchedEntityData.defineId(QueenBeamEntity.class, EntityDataSerializers.LONG);
    private static final int MAX_LIFE_TICKS = 20 * 30;

    private Vec3 start = Vec3.ZERO;
    private Vec3 startBefore = Vec3.ZERO;
    private Vec3 end = Vec3.ZERO;
    private Vec3 endBefore = Vec3.ZERO;
    private boolean placed;

    public QueenBeamEntity(EntityType<? extends QueenBeamEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    public static QueenBeamEntity fire(ServerLevel level, Vec3 from, Vec3 to, QueenHead head, float radius, long until) {
        return charge(level, from, to, head, radius, level.getGameTime(), until);
    }

    public static QueenBeamEntity charge(ServerLevel level, Vec3 from, Vec3 to, QueenHead head, float radius, long fires, long until) {
        QueenBeamEntity beam = new QueenBeamEntity(AntarchyObjects.QUEEN_BEAM.get(), level);
        beam.entityData.set(HEAD, head.ordinal());
        beam.entityData.set(BEGAN, level.getGameTime());
        beam.entityData.set(START, fires);
        beam.entityData.set(UNTIL, until);
        beam.entityData.set(RADIUS, radius);
        beam.entityData.set(OFFSET, to.subtract(from).toVector3f());
        beam.setPos(from.x, from.y, from.z);
        level.addFreshEntity(beam);
        return beam;
    }

    public QueenHead head() {
        return QueenHead.byId(this.entityData.get(HEAD));
    }

    public void aim(Vec3 from, Vec3 to) {
        this.entityData.set(BASE, from.subtract(this.position()).toVector3f());
        this.entityData.set(OFFSET, to.subtract(this.position()).toVector3f());
    }

    public Vec3 start(float partialTick) {
        return this.placed ? this.startBefore.lerp(this.start, partialTick) : new Vec3(this.entityData.get(BASE));
    }

    public Vec3 end(float partialTick) {
        return this.placed ? this.endBefore.lerp(this.end, partialTick) : new Vec3(this.entityData.get(OFFSET));
    }

    public float radius() {
        return this.entityData.get(RADIUS);
    }

    public double began() {
        return this.entityData.get(BEGAN);
    }

    public double fires() {
        return this.entityData.get(START);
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
            this.startBefore = this.placed ? this.start : new Vec3(this.entityData.get(BASE));
            this.endBefore = this.placed ? this.end : new Vec3(this.entityData.get(OFFSET));
            this.start = new Vec3(this.entityData.get(BASE));
            this.end = new Vec3(this.entityData.get(OFFSET));
            this.placed = true;
            return;
        }
        long now = BossClock.now(this.level());
        if (now >= this.entityData.get(UNTIL) + FADE_TICKS || this.tickCount > MAX_LIFE_TICKS) {
            this.discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(this.position().add(this.start(1.0F)), this.position().add(this.end(1.0F))).inflate(this.radius());
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OFFSET, new Vector3f());
        this.entityData.define(BASE, new Vector3f());
        this.entityData.define(RADIUS, 1.0F);
        this.entityData.define(HEAD, 0);
        this.entityData.define(BEGAN, 0L);
        this.entityData.define(START, 0L);
        this.entityData.define(UNTIL, 0L);
    }
}
