package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.entity.rolly.RollyBall;
import com.craisinlord.antarchy.content.entity.rolly.RollyCurledGoal;
import com.craisinlord.antarchy.content.entity.rolly.RollyEatGoal;
import com.craisinlord.antarchy.content.entity.rolly.RollyFarmGoal;
import com.craisinlord.antarchy.content.entity.rolly.RollyFightGoal;
import com.craisinlord.antarchy.content.entity.rolly.RollyGuardGoal;
import com.craisinlord.antarchy.content.entity.rolly.RollyJoyrideGoal;
import com.craisinlord.antarchy.content.entity.rolly.RollyRoll;
import com.craisinlord.antarchy.content.entity.rolly.RollySnuggleGoal;
import com.craisinlord.antarchy.content.entity.rolly.RollyState;
import com.craisinlord.antarchy.content.entity.rolly.RollyTailGoal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class RollyPollyEntity extends TamableAnimal implements GeoEntity, RollyBall {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ROLL_UP_ANIM = RawAnimation.begin().thenPlayAndHold("wheel_mode");
    private static final RawAnimation ROLLING_ANIM = RawAnimation.begin().thenLoop("roll");
    private static final RawAnimation UNROLL_ANIM = RawAnimation.begin().thenPlayAndHold("normal_mode");

    private static final UUID ROLLED_ARMOR_MODIFIER_ID =
            UUID.nameUUIDFromBytes((Antarchy.MODID + ":rolly_polly_rolled_armor").getBytes(StandardCharsets.UTF_8));

    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(RollyPollyEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private final RollyRoll roll = new RollyRoll(this);

    public RollyPollyEntity(EntityType<? extends RollyPollyEntity> entityType, Level level) {
        super(entityType, level);
    }

    public static boolean canSpawn(EntityType<RollyPollyEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == MobSpawnType.SPAWN_EGG || spawnReason == MobSpawnType.SPAWNER || spawnReason == MobSpawnType.COMMAND) {
            return true;
        }

        BlockPos belowPos = pos.below();
        BlockPos abovePos = pos.above();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        return level.getBlockState(pos).isAir()
                && (level.getBlockState(pos.above()).isAir() || level.getBlockState(pos.below()).isAir())
                && level.getFluidState(pos).isEmpty()
                && (level.getFluidState(pos.above()).isEmpty() || level.getFluidState(pos.below()).isEmpty())
                && (level.getBlockState(belowPos).isFaceSturdy(level, belowPos, Direction.UP)
                || level.getBlockState(abovePos).isFaceSturdy(level, abovePos, Direction.DOWN));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.rollyPollyHealth())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.rollyPollyMovementSpeed())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.rollyPollyBowlingDamage())
                .add(Attributes.ARMOR, AntarchySettings.rollyPollyArmor())
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnReason, SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.rollyPollyHealth());
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData, dataTag);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(STATE, RollyState.WALKING.ordinal());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new RollyFightGoal<>(this));
        this.goalSelector.addGoal(2, new RollyCurledGoal<>(this));
        this.goalSelector.addGoal(3, new PanicGoal(this, 1.4D) {
            @Override
            public boolean canUse() {
                return !RollyPollyEntity.this.isRolled() && !RollyPollyEntity.this.isTame() && super.canUse();
            }
        });
        this.goalSelector.addGoal(4, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(5, new RollyFarmGoal<>(this));
        this.goalSelector.addGoal(6, new RollyEatGoal<>(this));
        this.goalSelector.addGoal(7, new RollySnuggleGoal<>(this));
        this.goalSelector.addGoal(8, new TemptGoal(this, 1.1D, Ingredient.of(AntarchyTags.Items.ROLLY_POLLY_FOOD), false) {
            @Override
            public boolean canUse() {
                return !RollyPollyEntity.this.isRolled() && super.canUse();
            }
        });
        this.goalSelector.addGoal(9, new FollowOwnerGoal(this, 1.1D, 10.0F, 2.0F, false));
        this.goalSelector.addGoal(10, new RollyTailGoal<>(this));
        this.goalSelector.addGoal(11, new RollyJoyrideGoal<>(this));
        this.goalSelector.addGoal(12, new WaterAvoidingRandomStrollGoal(this, 1.0D) {
            @Override
            public boolean canUse() {
                return !RollyPollyEntity.this.isRolled() && super.canUse();
            }
        });
        this.goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(14, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new RollyGuardGoal<>(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(AntarchyTags.Items.ROLLY_POLLY_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (this.isFood(stack) && (!this.isTame() || this.getHealth() < this.getMaxHealth()
                || (this.canFallInLove() && !this.isBaby()))) {
            if (!this.level().isClientSide) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (!this.isTame()) {
                    if (this.random.nextInt(AntarchySettings.rollyPollyTameChance()) == 0) {
                        this.setTame(true);
                        this.setOwnerUUID(player.getUUID());
                        if (player instanceof ServerPlayer serverPlayer) {
                            CriteriaTriggers.TAME_ANIMAL.trigger(serverPlayer, this);
                        }
                        this.roll.settleDown();
                        this.setTarget(null);
                        this.level().broadcastEntityEvent(this, (byte) 7);
                    } else {
                        this.level().broadcastEntityEvent(this, (byte) 6);
                    }
                } else if (this.getHealth() < this.getMaxHealth()) {
                    this.heal(4.0F);
                    this.level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    this.setInLove(player);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (this.roll.isHungry() && this.isScrap(stack)) {
            if (!this.level().isClientSide) {
                ItemStack eaten = stack.copyWithCount(1);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                this.roll.setScraps(this.roll.scraps() + 1);
                this.crunch(eaten);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (this.isFood(stack)) {
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND && this.isTame() && this.isOwnedBy(player)) {
            if (!this.level().isClientSide()) {
                this.roll.togglePark();
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        return super.mobInteract(player, hand);
    }

    @Override
    @Nullable
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return AntarchyObjects.ROLLY_POLLY.get().create(level);
    }

    @Override
    public boolean isScrap(ItemStack stack) {
        return !stack.isEmpty() && ComposterBlock.COMPOSTABLES.containsKey(stack.getItem());
    }

    @Override
    public void crunch(ItemStack eaten) {
        this.playSound(this.getEatingSound(eaten), 0.9F, 1.2F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, eaten),
                    this.getX(), this.getY(0.6D), this.getZ(), 6, 0.1D, 0.1D, 0.1D, 0.05D);
        }
    }

    @Override
    public RollyRoll roll() {
        return this.roll;
    }

    @Override
    public RollyState rollState() {
        return RollyState.of(this.entityData.get(STATE));
    }

    @Override
    public void setRollState(RollyState state) {
        this.entityData.set(STATE, state.ordinal());
    }

    public boolean isRolled() {
        return this.rollState() != RollyState.WALKING;
    }

    @Override
    public boolean strike(LivingEntity target, DamageSource source, float amount) {
        return target.hurt(source, amount);
    }

    @Override
    public void slow(LivingEntity target, int ticks) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 5, false, false), this);
    }

    @Override
    public boolean canGrow(BlockPos pos) {
        BlockState state = this.level().getBlockState(pos);
        return state.getBlock() instanceof CropBlock crop && crop.isValidBonemealTarget(this.level(), pos, state, false);
    }

    @Override
    public void grow(BlockPos pos) {
        BlockState state = this.level().getBlockState(pos);
        if (this.level() instanceof ServerLevel serverLevel && state.getBlock() instanceof CropBlock crop) {
            crop.performBonemeal(serverLevel, this.random, pos, state);
            serverLevel.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
        }
    }

    @Override
    public void setShellArmor(boolean curled) {
        if (curled) {
            this.applyRolledArmorBonus();
        } else {
            this.removeRolledArmorBonus();
        }
    }

    private void applyRolledArmorBonus() {
        AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null && armor.getModifier(ROLLED_ARMOR_MODIFIER_ID) == null) {
            armor.addTransientModifier(new AttributeModifier(
                    ROLLED_ARMOR_MODIFIER_ID, "rolly_polly_rolled_armor", AntarchySettings.rollyPollyRolledArmorBonus(), AttributeModifier.Operation.ADDITION));
        }
    }

    private void removeRolledArmorBonus() {
        AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.removeModifier(ROLLED_ARMOR_MODIFIER_ID);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.ROLLY_POLLY_IDLE.get();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isRolled() && source.is(DamageTypeTags.IS_PROJECTILE)) {
            amount *= 0.25F;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide() && !this.isTame() && this.isAlive() && !this.isRolled()
                && source.getEntity() instanceof LivingEntity attacker) {
            this.roll.startle(attacker);
        }
        return hurt;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return this.roll.takesPunt(attacker) || super.skipAttackInteraction(attacker);
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return !(target instanceof RollyBall) && !(target instanceof TamableAnimal pet && pet.isTame() && pet.isOwnedBy(owner))
                && super.wantsToAttack(target, owner);
    }

    @Override
    public boolean isPushable() {
        return !(this.isRolled() && this.roll.isRollingFast()) && super.isPushable();
    }

    @Override
    public float maxUpStep() {
        return this.roll != null && this.isRolled() ? this.roll.stepHeight() : super.maxUpStep();
    }

    @Override
    public void tick() {
        super.tick();
        this.roll.tick();
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isRolled() && !this.level().isClientSide()) {
            this.roll.travel();
            return;
        }
        super.travel(travelVector);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource damageSource) {
        if (this.isRolled()) {
            return false;
        }
        return super.causeFallDamage(fallDistance, multiplier, damageSource);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Scraps", this.roll.scraps());
        tag.putBoolean("Parked", this.roll.isParked());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.roll.setScraps(tag.contains("Scraps") ? tag.getInt("Scraps") : tag.getBoolean("HasCompost") ? 1 : 0);
        this.roll.loadParked(tag.getBoolean("Parked"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 2, this::mainAnimController));
    }

    private PlayState mainAnimController(AnimationState<RollyPollyEntity> state) {
        return state.setAndContinue(switch (this.rollState()) {
            case CURLING -> ROLL_UP_ANIM;
            case BALL, WINDING, SETTLING -> ROLLING_ANIM;
            case UNCURLING -> UNROLL_ANIM;
            case WALKING -> state.isMoving() ? WALK_ANIM : IDLE_ANIM;
        });
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
