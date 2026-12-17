package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class AlphaMantisPartEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(AlphaMantisPartEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(AlphaMantisPartEntity.class, EntityDataSerializers.INT);

    public AlphaMantisPartEntity(EntityType<? extends AlphaMantisPartEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(KIND, Kind.FACE.ordinal());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) {
            this.refreshDimensions();
        }
    }

    public void belongTo(AlphaMantisEntity owner, Kind kind, Vec3 middle) {
        this.entityData.set(OWNER, owner.getId());
        this.entityData.set(KIND, kind.ordinal());
        this.refreshDimensions();
        this.place(kind, middle);
    }

    private void place(Kind kind, Vec3 at) {
        this.setPos(at.x, kind == Kind.FACE ? at.y - kind.height * 0.5D : at.y, at.z);
    }

    public Kind kind() {
        return this.entityData.get(KIND) == Kind.CLAW.ordinal() ? Kind.CLAW : Kind.FACE;
    }

    @Nullable
    private AlphaMantisEntity owner() {
        return this.level().getEntity(this.entityData.get(OWNER)) instanceof AlphaMantisEntity alpha ? alpha : null;
    }

    @Override
    public void tick() {
        super.tick();
        AlphaMantisEntity owner = this.owner();
        if (owner == null || !owner.isAlive()) {
            if (!this.level().isClientSide()) {
                this.discard();
            }
            return;
        }
        if (!this.level().isClientSide() && !owner.shows(this)) {
            this.discard();
            return;
        }
        if (this.kind() == Kind.FACE) {
            this.place(Kind.FACE, owner.facePoint());
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        Kind kind = this.kind();
        return EntityDimensions.fixed(kind.width, kind.height);
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        AlphaMantisEntity owner = this.owner();
        return owner != null && owner.hurtPart(this.kind(), source, amount);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isInvisible() {
        return true;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    public enum Kind {
        FACE(3.2F, 3.2F),
        CLAW(1.8F, 2.8F);

        private final float width;
        private final float height;

        Kind(float width, float height) {
            this.width = width;
            this.height = height;
        }
    }
}
