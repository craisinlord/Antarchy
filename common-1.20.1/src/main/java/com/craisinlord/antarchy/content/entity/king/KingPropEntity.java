package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossClock;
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
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class KingPropEntity extends Entity {
    public static final int BOLT = 0;
    public static final int CROWN = 1;
    public static final int BOUND = 0;
    public static final int CRACKED = 1;
    public static final int OBEYED = 2;
    public static final int JUDGED = 3;
    public static final int FADE_TICKS = 3;
    public static final int CROWN_LEAVES_TICKS = 16;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(KingPropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(KingPropEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> TO = SynchedEntityData.defineId(KingPropEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(KingPropEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> UNTIL = SynchedEntityData.defineId(KingPropEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(KingPropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(KingPropEntity.class, EntityDataSerializers.INT);
    private static final int MAX_LIFE_TICKS = 20 * 60;

    public KingPropEntity(EntityType<? extends KingPropEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    public static KingPropEntity bolt(ServerLevel level, Vec3 from, Vec3 to, long until) {
        KingPropEntity bolt = new KingPropEntity(AntarchyObjects.KING_PROP.get(), level);
        bolt.entityData.set(KIND, BOLT);
        bolt.entityData.set(FROM, from.toVector3f());
        bolt.entityData.set(TO, to.toVector3f());
        bolt.entityData.set(START, level.getGameTime());
        bolt.entityData.set(UNTIL, until);
        bolt.setPos(from.x, from.y, from.z);
        level.addFreshEntity(bolt);
        return bolt;
    }

    public static KingPropEntity crown(ServerLevel level, Entity owner) {
        KingPropEntity crown = new KingPropEntity(AntarchyObjects.KING_PROP.get(), level);
        crown.entityData.set(KIND, CROWN);
        crown.entityData.set(OWNER, owner.getId());
        crown.entityData.set(START, level.getGameTime());
        crown.entityData.set(UNTIL, Long.MAX_VALUE / 4);
        crown.setPos(owner.getX(), owner.getY() + owner.getBbHeight(), owner.getZ());
        level.addFreshEntity(crown);
        return crown;
    }

    public int kind() {
        return this.entityData.get(KIND);
    }

    public Vec3 from() {
        return new Vec3(this.entityData.get(FROM));
    }

    public Vec3 to() {
        return new Vec3(this.entityData.get(TO));
    }

    public int state() {
        return this.entityData.get(STATE);
    }

    public double age(double time) {
        return time - this.entityData.get(START);
    }

    @Nullable
    public Entity owner() {
        return this.level().getEntity(this.entityData.get(OWNER));
    }

    public void setState(int state) {
        if (this.state() == state) {
            return;
        }
        this.entityData.set(STATE, state);
        this.entityData.set(START, this.level().getGameTime());
        if (state == OBEYED || state == JUDGED) {
            this.entityData.set(UNTIL, this.level().getGameTime() + CROWN_LEAVES_TICKS);
        }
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
        if (this.kind() == CROWN) {
            Entity owner = this.owner();
            if (owner != null) {
                this.setPos(owner.getX(), owner.getY() + owner.getBbHeight(), owner.getZ());
            }
            if (!this.level().isClientSide && (owner == null || !owner.isAlive())) {
                this.discard();
                return;
            }
        }
        if (this.level().isClientSide) {
            return;
        }
        long now = BossClock.now(this.level());
        if (now >= this.entityData.get(UNTIL) + FADE_TICKS || this.tickCount > MAX_LIFE_TICKS) {
            this.discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        if (this.kind() == CROWN) {
            return this.getBoundingBox().inflate(2.0D);
        }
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
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (this.kind() == CROWN) {
            super.lerpTo(x, y, z, yRot, xRot, steps, teleport);
        }
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(KIND, BOLT);
        this.entityData.define(FROM, new Vector3f());
        this.entityData.define(TO, new Vector3f());
        this.entityData.define(START, 0L);
        this.entityData.define(UNTIL, 0L);
        this.entityData.define(OWNER, -1);
        this.entityData.define(STATE, BOUND);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
