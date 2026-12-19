package com.craisinlord.antarchy.content.entity.worm;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.WormEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class WormPartEntity extends Entity {
    public static final float SIZE = 1.2F;

    @Nullable
    private WormEntity owner;

    public WormPartEntity(EntityType<? extends WormPartEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    @Nullable
    public WormEntity owner() {
        return this.owner;
    }

    @Nullable
    static WormPartEntity create(Level level) {
        return AntarchyObjects.WORM_PART.get().create(level);
    }

    void belongTo(WormEntity owner) {
        this.owner = owner;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && (this.owner == null || !this.owner.isAlive() || !this.owner.hunt().shows(this))) {
            this.discard();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !this.level().isClientSide && this.owner != null && this.owner.isAlive() && this.owner.hurt(source, amount);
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
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
