package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.item.KrakensGraspItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class KrakensGraspThrownTrident extends AbstractArrow implements ItemSupplier {
    private boolean dealtDamage;
    private boolean returning;

    private static final double DEFAULT_BASE_DAMAGE = 2.0D;
    private double trackedBaseDamage = DEFAULT_BASE_DAMAGE;

    public KrakensGraspThrownTrident(EntityType<? extends KrakensGraspThrownTrident> entityType, Level level) {
        super(entityType, level);
    }

    public KrakensGraspThrownTrident(EntityType<? extends KrakensGraspThrownTrident> entityType, LivingEntity owner, Level level, ItemStack stack) {
        super(entityType, owner, level, stack, null);
        this.setBaseDamage(AntarchySettings.krakensGraspThrownDamage());
    }

    @Override
    public void setBaseDamage(double baseDamage) {
        super.setBaseDamage(baseDamage);
        this.trackedBaseDamage = baseDamage;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.trackedBaseDamage = input.getDoubleOr("damage", DEFAULT_BASE_DAMAGE);
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(AntarchyObjects.KRAKENS_GRASP.get());
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(AntarchyObjects.KRAKENS_GRASP.get());
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05D;
    }

    @Override
    public void tick() {
        if (this.inGroundTime > 4) {
            this.dealtDamage = true;
        }

        Entity owner = this.getOwner();
        if (this.isNoPhysics() && owner != null && (!owner.isAlive() || owner.isSpectator()) && this.level() instanceof ServerLevel level) {
            if (this.pickup == Pickup.ALLOWED) {
                this.spawnAtLocation(level, this.getPickupItem(), 0.1F);
            }
            this.discard();
            return;
        }
        int loyalty = this.effectiveLoyaltyLevel();
        if (loyalty > 0 && (this.dealtDamage || this.isNoPhysics()) && owner instanceof LivingEntity livingOwner && livingOwner.isAlive()) {
            this.setNoPhysics(true);
            Vec3 toOwner = owner.getEyePosition().subtract(this.position());
            this.setPosRaw(this.getX(), this.getY() + toOwner.y * 0.015D * loyalty, this.getZ());
            if (this.level().isClientSide()) {
                this.yOld = this.getY();
            }

            double speed = 0.05D * loyalty;
            this.setDeltaMovement(this.getDeltaMovement().scale(0.95D).add(toOwner.normalize().scale(speed)));
            if (!this.returning) {
                this.returning = true;
                this.playSound(SoundEvents.TRIDENT_RETURN, 10.0F, 1.0F);
            }
        }

        super.tick();
    }

    private int effectiveLoyaltyLevel() {
        return AntarchySettings.krakensGraspInnateLoyalty() ? Math.clamp(AntarchySettings.krakensGraspInnateLoyaltyLevel(), 1, 3) : 0;
    }

    @Override
    public ItemStack getWeaponItem() {
        return this.getPickupItemStackOrigin();
    }

    @Override
    protected EntityHitResult findHitEntity(Vec3 startVec, Vec3 endVec) {
        return this.dealtDamage ? null : super.findHitEntity(startVec, endVec);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        float damage = (float) this.trackedBaseDamage;
        Entity owner = this.getOwner();
        DamageSource damageSource = this.damageSources().trident(this, owner != null ? owner : this);
        if (this.level() instanceof ServerLevel serverLevel) {
            damage = EnchantmentHelper.modifyDamage(serverLevel, this.getWeaponItem(), target, damageSource, damage);
        }

        this.dealtDamage = true;

        if (target.hurtOrSimulate(damageSource, damage) && target.getType() != EntityTypes.ENDERMAN) {
            if (this.level() instanceof ServerLevel serverLevel) {
                EnchantmentHelper.doPostAttackEffectsWithItemSource(serverLevel, target, damageSource, this.getWeaponItem());
            }
            if (target instanceof LivingEntity livingTarget) {
                this.doKnockback(livingTarget, damageSource);
                this.doPostHurtEffects(livingTarget);
            }
        }

        this.setDeltaMovement(this.getDeltaMovement().multiply(-0.01D, -0.1D, -0.01D));
        this.playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);

        if (target instanceof LivingEntity livingTarget && this.level() instanceof ServerLevel serverLevel) {
            KrakensGraspItem.strikeLightning(livingTarget, serverLevel);
            TentacleEntity.spawnAt(serverLevel, new Vec3(target.getX(), target.getY(), target.getZ()),
                    owner instanceof LivingEntity livingOwner ? livingOwner : null);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (this.level() instanceof ServerLevel serverLevel) {
            Vec3 pos = result.getLocation();
            KrakensGraspItem.strikeLightningAt(serverLevel, pos.x, pos.y, pos.z);
            TentacleEntity.spawnAt(serverLevel, pos, this.getOwner() instanceof LivingEntity livingOwner ? livingOwner : null);
        }
    }
}
