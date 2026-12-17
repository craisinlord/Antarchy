package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class KrakenProp extends Entity implements GeoEntity, GlimmerEcho {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(KrakenProp.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(KrakenProp.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected KrakenProp(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.noCulling = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(OWNER, -1);
        this.entityData.define(GLIMMER, false);
    }

    void own(KrakenEntity kraken) {
        this.entityData.set(OWNER, kraken.getId());
        this.entityData.set(GLIMMER, kraken.isGlimmerEcho());
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER, glimmerEcho);
    }

    @Nullable
    public KrakenEntity owner() {
        Entity owner = this.level().getEntity(this.entityData.get(OWNER));
        return owner instanceof KrakenEntity kraken && !kraken.isRemoved() ? kraken : null;
    }

    protected long now() {
        return BossClock.now(this.level());
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.owner() == null) {
            this.discard();
            return;
        }
        this.move(this.now());
    }

    protected abstract void move(long now);

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
