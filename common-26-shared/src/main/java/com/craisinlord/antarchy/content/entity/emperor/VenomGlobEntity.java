package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class VenomGlobEntity extends Entity {
    private static final EntityDataAccessor<String> MOTION = SynchedEntityData.defineId(VenomGlobEntity.class, EntityDataSerializers.STRING);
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
        VenomGlobEntity glob = AntarchyObjects.EMPEROR_SCORPION_VENOM.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (glob != null) {
            glob.path = path;
            glob.until = until;
            glob.entityData.set(MOTION, BossSyncTags.encode(path.save()));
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
        if (!this.level().isClientSide() && (this.path == null || this.level().getGameTime() >= this.until)) {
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
        if (MOTION.equals(key) && this.level().isClientSide()) {
            this.path = MotionPath.load(BossSyncTags.decode(this.entityData.get(MOTION)));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MOTION, "");
        builder.define(COLOR, VenomLook.COLOR);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.until = 0L;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }
}
