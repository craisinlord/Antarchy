package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.worm.WormPartEntity;
import com.craisinlord.antarchy.content.item.WormHookTetherManager;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class WormHookProjectileEntity extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Integer> WORM = SynchedEntityData.defineId(WormHookProjectileEntity.class, EntityDataSerializers.INT);

    private boolean stuck = false;

    public WormHookProjectileEntity(EntityType<? extends WormHookProjectileEntity> entityType, Level level) {
        super(entityType, level);
    }

    public WormHookProjectileEntity(EntityType<? extends WormHookProjectileEntity> entityType, LivingEntity owner, Level level) {
        super(entityType, level);
        this.setPos(owner.getX(), owner.getEyeY() - 0.1F, owner.getZ());
        this.setOwner(owner);
    }

    @Override
    protected Item getDefaultItem() {
        return AntarchyObjects.WORM_HOOK.get();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(WORM, 0);
    }

    @Nullable
    public WormEntity worm() {
        int id = this.entityData.get(WORM);
        return id != 0 && this.level().getEntity(id) instanceof WormEntity worm ? worm : null;
    }

    public boolean isInWorm() {
        return this.entityData.get(WORM) != 0;
    }

    @Nullable
    private static WormEntity wormIn(Entity entity) {
        if (entity instanceof WormPartEntity part) {
            return part.owner();
        }
        return entity instanceof WormEntity worm ? worm : null;
    }

    private boolean catchWorm(Entity entity) {
        WormEntity worm = wormIn(entity);
        if (worm == null || !(this.getOwner() instanceof ServerPlayer player)
                || !WormHookTetherManager.holds(player, this) || !worm.hunt().ride().hook(this)) {
            return false;
        }
        this.stuck = true;
        this.entityData.set(WORM, worm.getId());
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(worm.hunt().ride().knot());
        this.level().playSound(null, this.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.8F, 1.4F);
        return true;
    }

    private boolean isHeld() {
        return this.getOwner() instanceof ServerPlayer player && player.level() == this.level() && WormHookTetherManager.holds(player, this);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide() && !this.isHeld()) {
            this.discard();
            return;
        }
        if (this.isInWorm()) {
            this.baseTick();
            WormEntity worm = this.worm();
            if (worm != null && worm.isAlive()) {
                this.setPos(worm.hunt().ride().knot());
            } else if (!this.level().isClientSide()) {
                this.discard();
            }
            return;
        }
        if (this.stuck) {
            this.setDeltaMovement(Vec3.ZERO);
        }
        super.tick();

        if (!this.level().isClientSide() && !this.stuck && this.tickCount > 200) {
            this.discard();
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        if (this.level().isClientSide() || this.stuck) {
            return;
        }

        if (hitResult instanceof EntityHitResult entityHit) {
            if (!this.catchWorm(entityHit.getEntity())) {
                this.discard();
            }
            return;
        }

        if (!(hitResult instanceof BlockHitResult blockHit)) {
            return;
        }

        if (!(this.getOwner() instanceof ServerPlayer player)) {
            this.discard();
            return;
        }

        this.stuck = true;
        this.setDeltaMovement(Vec3.ZERO);
        this.setNoGravity(true);
        this.setPos(blockHit.getLocation());

        boolean attached = WormHookTetherManager.attach(player, this);
        if (!attached) {
            this.discard();
            return;
        }

        this.level().playSound(null, this.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    public void removeHook() {
        this.discard();
    }
}
