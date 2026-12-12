package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class VenomGlobEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> MOTION = SynchedEntityData.defineId(VenomGlobEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(VenomGlobEntity.class, EntityDataSerializers.INT);

    @Nullable
    private MotionPath path;
    private long until;

    public VenomGlobEntity(EntityType<? extends VenomGlobEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Nullable
    static VenomGlobEntity launch(ServerLevel level, EmperorScorpionEntity boss, MotionPath path, long until) {
        VenomGlobEntity glob = AntarchyObjects.EMPEROR_SCORPION_VENOM.get().create(level);
        if (glob != null) {
            glob.path = path;
            glob.until = until;
            glob.entityData.set(MOTION, path.save());
            glob.entityData.set(COLOR, VenomLook.color(boss));
            glob.setPos(path.at(level.getGameTime()));
        }
        return glob;
    }

    @Nullable
    public Vec3 placeAt(double time) {
        return this.path == null ? null : this.path.at(time);
    }

    public int color() {
        return this.entityData.get(COLOR);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && (this.path == null || this.level().getGameTime() >= this.until)) {
            this.discard();
            return;
        }
        if (this.path != null) {
            this.setPos(this.path.at(BossClock.now(this.level())));
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MOTION.equals(key) && this.level().isClientSide) {
            this.path = MotionPath.load(this.entityData.get(MOTION));
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MOTION, new CompoundTag());
        builder.define(COLOR, VenomLook.COLOR);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.until = 0L;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
