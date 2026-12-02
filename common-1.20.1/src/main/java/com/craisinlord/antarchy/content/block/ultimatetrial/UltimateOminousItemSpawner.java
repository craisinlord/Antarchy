package com.craisinlord.antarchy.content.block.ultimatetrial;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.SpectralArrowItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class UltimateOminousItemSpawner extends Entity {
    private static final int SPAWN_ITEM_DELAY_MIN = 60;
    private static final int SPAWN_ITEM_DELAY_MAX = 120;
    private static final String TAG_SPAWN_ITEM_AFTER_TICKS = "spawn_item_after_ticks";
    private static final String TAG_ITEM = "item";
    private static final EntityDataAccessor<ItemStack> DATA_ITEM = SynchedEntityData.defineId(UltimateOminousItemSpawner.class, EntityDataSerializers.ITEM_STACK);
    public static final int TICKS_BEFORE_ABOUT_TO_SPAWN_SOUND = 36;
    private static final float DEFAULT_POWER = 1.1F;
    private static final float DEFAULT_UNCERTAINTY = 6.0F;
    private long spawnItemAfterTicks;

    public UltimateOminousItemSpawner(EntityType<? extends UltimateOminousItemSpawner> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static UltimateOminousItemSpawner create(Level level, ItemStack stack) {
        UltimateOminousItemSpawner spawner = new UltimateOminousItemSpawner(UltimateTrialRegistry.OMINOUS_ITEM_SPAWNER.get(), level);
        spawner.spawnItemAfterTicks = level.random.nextIntBetweenInclusive(SPAWN_ITEM_DELAY_MIN, SPAWN_ITEM_DELAY_MAX);
        spawner.setItem(stack);
        return spawner;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.tickClient();
        } else {
            this.tickServer();
        }
    }

    private void tickServer() {
        if (this.tickCount == this.spawnItemAfterTicks - TICKS_BEFORE_ABOUT_TO_SPAWN_SOUND) {
            this.level().playSound(null, this.blockPosition(), UltimateTrialRegistry.TRIAL_SPAWNER_ABOUT_TO_SPAWN_ITEM.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        if (this.tickCount >= this.spawnItemAfterTicks) {
            this.spawnItem();
            this.kill();
        }
    }

    private void tickClient() {
        if (this.level().getGameTime() % 5L == 0L) {
            this.addParticles();
        }
    }

    private void spawnItem() {
        Level level = this.level();
        ItemStack stack = this.getItem();
        if (stack.isEmpty()) {
            return;
        }
        Entity entity;
        Projectile projectile = this.asProjectile(level, this.position(), stack);
        if (projectile != null) {
            projectile.setOwner(this);
            float power = DEFAULT_POWER;
            float uncertainty = DEFAULT_UNCERTAINTY;
            if (stack.getItem() instanceof ThrowablePotionItem || stack.getItem() instanceof ExperienceBottleItem) {
                power = DEFAULT_POWER * 1.25F;
                uncertainty = DEFAULT_UNCERTAINTY * 0.5F;
            } else if (stack.getItem() instanceof FireworkRocketItem) {
                power = 0.5F;
                uncertainty = 1.0F;
            }
            if (!(projectile instanceof SmallFireball)) {
                projectile.shoot(0.0D, -1.0D, 0.0D, power, uncertainty);
            }
            if (stack.getItem() instanceof FireChargeItem) {
                level.levelEvent(1018, this.blockPosition(), 0);
            } else if (stack.getItem() instanceof FireworkRocketItem) {
                level.levelEvent(1004, this.blockPosition(), 0);
            }
            entity = projectile;
        } else {
            entity = new ItemEntity(level, this.getX(), this.getY(), this.getZ(), stack);
        }
        level.addFreshEntity(entity);
        if (level instanceof ServerLevel serverLevel) {
            UltimateTrialEvents.send(serverLevel, UltimateTrialEvents.TRIAL_SPAWNER_SPAWN_ITEM, this.blockPosition(), 1);
        }
        level.gameEvent(entity, GameEvent.ENTITY_PLACE, this.position());
        this.setItem(ItemStack.EMPTY);
    }

    @Nullable
    private Projectile asProjectile(Level level, Vec3 pos, ItemStack stack) {
        if (stack.getItem() instanceof SpectralArrowItem) {
            SpectralArrow arrow = new SpectralArrow(level, pos.x, pos.y, pos.z);
            arrow.pickup = AbstractArrow.Pickup.ALLOWED;
            return arrow;
        }
        if (stack.getItem() instanceof ArrowItem) {
            Arrow arrow = new Arrow(level, pos.x, pos.y, pos.z);
            arrow.setEffectsFromItem(stack);
            arrow.pickup = AbstractArrow.Pickup.ALLOWED;
            return arrow;
        }
        if (stack.getItem() instanceof ThrowablePotionItem) {
            ThrownPotion potion = new ThrownPotion(level, pos.x, pos.y, pos.z);
            potion.setItem(stack);
            return potion;
        }
        if (stack.getItem() instanceof SnowballItem) {
            Snowball snowball = new Snowball(level, pos.x, pos.y, pos.z);
            snowball.setItem(stack);
            return snowball;
        }
        if (stack.getItem() instanceof EggItem) {
            ThrownEgg egg = new ThrownEgg(level, pos.x, pos.y, pos.z);
            egg.setItem(stack);
            return egg;
        }
        if (stack.getItem() instanceof ExperienceBottleItem) {
            ThrownExperienceBottle bottle = new ThrownExperienceBottle(level, pos.x, pos.y, pos.z);
            bottle.setItem(stack);
            return bottle;
        }
        if (stack.getItem() instanceof FireChargeItem) {
            SmallFireball fireball = new SmallFireball(level, pos.x, pos.y, pos.z, 0.0D, -1.0D, 0.0D);
            fireball.setItem(stack);
            return fireball;
        }
        if (stack.getItem() instanceof FireworkRocketItem) {
            return new FireworkRocketEntity(level, stack, pos.x, pos.y, pos.z, true);
        }
        return null;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ITEM, ItemStack.EMPTY);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ItemStack stack = tag.contains(TAG_ITEM, 10) ? ItemStack.of(tag.getCompound(TAG_ITEM)) : ItemStack.EMPTY;
        this.setItem(stack);
        this.spawnItemAfterTicks = tag.getLong(TAG_SPAWN_ITEM_AFTER_TICKS);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (!this.getItem().isEmpty()) {
            tag.put(TAG_ITEM, this.getItem().save(new CompoundTag()));
        }
        tag.putLong(TAG_SPAWN_ITEM_AFTER_TICKS, this.spawnItemAfterTicks);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }

    @Override
    protected boolean couldAcceptPassenger() {
        return false;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        throw new IllegalStateException("Should never addPassenger without checking couldAcceptPassenger()");
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    public void addParticles() {
        Vec3 origin = this.position();
        int count = this.random.nextIntBetweenInclusive(1, 3);
        for (int i = 0; i < count; i++) {
            Vec3 target = new Vec3(
                    this.getX() + 0.4D * (this.random.nextGaussian() - this.random.nextGaussian()),
                    this.getY() + 0.4D * (this.random.nextGaussian() - this.random.nextGaussian()),
                    this.getZ() + 0.4D * (this.random.nextGaussian() - this.random.nextGaussian()));
            Vec3 delta = origin.vectorTo(target);
            this.level().addParticle(UltimateTrialRegistry.OMINOUS_SPAWNING.get(), origin.x(), origin.y(), origin.z(), delta.x(), delta.y(), delta.z());
        }
    }

    public ItemStack getItem() {
        return this.getEntityData().get(DATA_ITEM);
    }

    private void setItem(ItemStack stack) {
        this.getEntityData().set(DATA_ITEM, stack);
    }
}
