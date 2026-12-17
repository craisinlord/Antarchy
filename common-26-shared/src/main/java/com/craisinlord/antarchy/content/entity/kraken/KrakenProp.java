package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public abstract class KrakenProp extends Entity implements GeoEntity, GlimmerEcho {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(KrakenProp.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(KrakenProp.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected KrakenProp(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(GLIMMER, false);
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
        if (!this.level().isClientSide() && this.owner() == null) {
            this.discard();
            return;
        }
        this.move(this.now());
    }

    protected abstract void move(long now);

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
