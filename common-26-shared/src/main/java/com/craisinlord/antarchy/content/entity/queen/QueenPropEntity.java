package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public abstract class QueenPropEntity extends Entity {
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(QueenPropEntity.class, EntityDataSerializers.BOOLEAN);

    protected QueenPropEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER);
    }

    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER, glimmerEcho);
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return EntityMotionSync.UNPUSHED;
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
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(GLIMMER, false);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
