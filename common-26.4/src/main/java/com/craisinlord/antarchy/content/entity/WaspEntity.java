package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.block.entity.WaspNestBlockEntity;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.EnumSet;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.AirAndWaterRandomPos;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class WaspEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> TEXTURE_VARIANT =
            SynchedEntityData.defineId(WaspEntity.class, EntityDataSerializers.INT);
    private static final byte ATTACK_ANIM_EVENT = 4;
    private static final int ATTACK_ANIM_TICKS = 10;
    private static final int POISON_DURATION_TICKS = 100;
    private static final double CHASE_SPEED = 0.36D;
    private static final double WANDER_SPEED = 0.34D;
    private static final String TEXTURE_VARIANT_KEY = "TextureVariant";
    private static final int TEXTURE_VARIANT_DEFAULT = 0;
    private static final int TEXTURE_VARIANT_PANDA = 1;
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int attackAnimTicks;
    private boolean configuredAttributesSynced;
    @Nullable private BlockPos hivePos;

    public WaspEntity(EntityType<? extends WaspEntity> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FlyingMoveControl(this, 30, true);
        this.setNoGravity(true);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.waspHealth())
                .add(Attributes.FLYING_SPEED, AntarchySettings.waspMovementSpeed())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.waspMovementSpeed())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.waspAttackDamage())
                .add(Attributes.ARMOR, 1.0D);
    }

    public static boolean canSpawn(EntityType<WaspEntity> entityType, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE || spawnReason == EntitySpawnReason.SPAWNER || spawnReason == EntitySpawnReason.TRIAL_SPAWNER || spawnReason == EntitySpawnReason.COMMAND) {
            return true;
        }

        return level.getDifficulty() != Difficulty.PEACEFUL
                && level.isEmptyBlock(pos)
                && (level.isEmptyBlock(pos.above()) || level.isEmptyBlock(pos.below()));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TEXTURE_VARIANT, TEXTURE_VARIANT_DEFAULT);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, CHASE_SPEED, true));
        this.goalSelector.addGoal(3, new WaspGoToNestGoal());
        this.goalSelector.addGoal(4, new WaspWanderGoal());
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isEffectiveAi() || this.isLocalInstanceAuthoritative()) {
            if (this.isInWater()) {
                this.moveRelative(0.02F, travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.8D));
            } else if (this.isInLava()) {
                this.moveRelative(0.02F, travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.5D));
            } else {
                this.moveRelative(this.getSpeed(), travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));
            }
        }
        this.calculateEntityAnimation(false);
    }

    public void setHivePos(@Nullable BlockPos pos) {
        this.hivePos = pos;
    }

    @Nullable
    public BlockPos getHivePos() {
        return this.hivePos;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.storeNullable("HivePos", BlockPos.CODEC, this.hivePos);
        output.putInt(TEXTURE_VARIANT_KEY, this.getTextureVariant());
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.hivePos = input.read("HivePos", BlockPos.CODEC).orElse(null);
        input.getInt(TEXTURE_VARIANT_KEY).ifPresent(this::setTextureVariant);
    }

    @Override
    public void tick() {
        super.tick();
        this.realignHitbox();
        if (!this.level().isClientSide() && !this.configuredAttributesSynced) {
            this.syncConfiguredAttributes();
            this.configuredAttributesSynced = true;
        }
        this.setNoGravity(true);
        this.setOnGround(false);

        if (this.attackAnimTicks > 0) {
            this.attackAnimTicks--;
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnGroupData) {
        this.syncConfiguredAttributes();
        this.configuredAttributesSynced = true;
        this.setHealth((float) AntarchySettings.waspHealth());
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE && this.random.nextInt(20) == 0) {
            this.setPandaVariant(true);
        }
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnGroupData);
    }

    @Override
    public void refreshDimensions() {
        super.refreshDimensions();
        this.realignHitbox();
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (!(target instanceof LivingEntity livingTarget)) {
            return super.doHurtTarget(level, target);
        }

        this.beginAttackAnimation();
        boolean hurt = livingTarget.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (hurt) {
            int poisonDuration = level.getDifficulty() == Difficulty.HARD
                    ? POISON_DURATION_TICKS * 2
                    : POISON_DURATION_TICKS;
            livingTarget.addEffect(new MobEffectInstance(MobEffects.POISON, poisonDuration, 0));
            this.playSound(AntarchySoundEvents.WASP_ATTACK.get(), 0.9F, 0.9F + this.random.nextFloat() * 0.2F);
        }

        return hurt;
    }

    private void beginAttackAnimation() {
        this.attackAnimTicks = ATTACK_ANIM_TICKS;
        this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
        if (!this.level().isClientSide()) {
            this.level().broadcastEntityEvent(this, ATTACK_ANIM_EVENT);
            this.triggerAnim("main_controller", "attack");
        }
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.WASP_IDLE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 20;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AntarchySoundEvents.WASP_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.WASP_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    @Override
    public float getVoicePitch() {
        return 1.15F + this.random.nextFloat() * 0.15F;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<WaspEntity>("main_controller", 0, this::mainAnimController)
                .receiveTriggeredAnimations()
                .triggerableAnim("attack", ATTACK_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    private PlayState mainAnimController(AnimationTest<WaspEntity> state) {
        if (state.controller().isPlayingTriggeredAnimation()) {
            return PlayState.CONTINUE;
        }
        if (this.attackAnimTicks > 0) {
            return state.setAndContinue(ATTACK_ANIM);
        }

        return state.setAndContinue(IDLE_ANIM);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == ATTACK_ANIM_EVENT) {
            this.attackAnimTicks = ATTACK_ANIM_TICKS;
            return;
        }
        super.handleEntityEvent(id);
    }

    @Override
    public Vec3 getLeashOffset() {
        return this.toWorld(0.0D, 0.2D, 0.0D);
    }

    public boolean isPandaVariant() {
        return this.getTextureVariant() == TEXTURE_VARIANT_PANDA;
    }

    public int getTextureVariant() {
        return this.entityData.get(TEXTURE_VARIANT);
    }

    public void setTextureVariant(int variant) {
        this.entityData.set(TEXTURE_VARIANT, Math.clamp(variant, TEXTURE_VARIANT_DEFAULT, TEXTURE_VARIANT_PANDA));
    }

    public void setPandaVariant(boolean pandaVariant) {
        this.setTextureVariant(pandaVariant ? TEXTURE_VARIANT_PANDA : TEXTURE_VARIANT_DEFAULT);
    }

    @Override
    protected boolean omnidirectionalAirMover() {
        return true;
    }

    public boolean isFlying() {
        return !this.onGround();
    }

    private GravityDirection gravityDirection() {
        return GravityApi.getGravityDirection(this);
    }

    private Vec3 toWorld(double x, double y, double z) {
        return GravityRotationUtil.vecPlayerToWorld(x, y, z, this.gravityDirection());
    }

    private void realignHitbox() {
        double halfWidth = this.getBbWidth() * 0.5D;
        double height = this.getBbHeight();
        this.setBoundingBox(new AABB(
                this.getX() - halfWidth,
                this.getY(),
                this.getZ() - halfWidth,
                this.getX() + halfWidth,
                this.getY() + height,
                this.getZ() + halfWidth
        ));
    }

    private void syncConfiguredAttributes() {
        Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(AntarchySettings.waspHealth());
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(AntarchySettings.waspAttackDamage());
        Objects.requireNonNull(this.getAttribute(Attributes.FLYING_SPEED)).setBaseValue(AntarchySettings.waspMovementSpeed());
        Objects.requireNonNull(this.getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(AntarchySettings.waspMovementSpeed());
    }

    private boolean hasValidHive() {
        if (this.hivePos == null || !this.level().isLoaded(this.hivePos)) {
            return false;
        }

        BlockEntity blockEntity = this.level().getBlockEntity(this.hivePos);
        return blockEntity instanceof WaspNestBlockEntity;
    }

    private boolean closerThan(BlockPos pos, int distance) {
        return pos.closerThan(this.blockPosition(), distance);
    }

    private final class WaspWanderGoal extends Goal {
        private static final int WANDER_THRESHOLD = 22;

        private WaspWanderGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            boolean hasHive = WaspEntity.this.hasValidHive();
            return WaspEntity.this.getTarget() == null
                    && (!hasHive || (!WaspEntity.this.level().isDarkOutside() && !WaspEntity.this.level().isRaining()))
                    && WaspEntity.this.navigation.isDone()
                    && WaspEntity.this.random.nextInt(10) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return WaspEntity.this.navigation.isInProgress();
        }

        @Override
        public void start() {
            Vec3 targetPos = this.findPos();
            if (targetPos != null) {
                WaspEntity.this.navigation.moveTo(
                        WaspEntity.this.navigation.createPath(BlockPos.containing(targetPos), 1),
                        WANDER_SPEED
                );
            }
        }

        @Nullable
        private Vec3 findPos() {
            Vec3 bias;
            if (WaspEntity.this.hasValidHive() && !WaspEntity.this.closerThan(WaspEntity.this.hivePos, WANDER_THRESHOLD)) {
                bias = Vec3.atCenterOf(WaspEntity.this.hivePos).subtract(WaspEntity.this.position()).normalize();
            } else {
                bias = WaspEntity.this.getViewVector(0.0F);
            }

            Vec3 hover = HoverRandomPos.getPos(
                    WaspEntity.this,
                    8,
                    7,
                    bias.x,
                    bias.z,
                    (float) Math.PI / 2.0F,
                    3,
                    1
            );
            if (hover != null) {
                return hover;
            }

            return AirAndWaterRandomPos.getPos(
                    WaspEntity.this,
                    8,
                    4,
                    -2,
                    bias.x,
                    bias.z,
                    (double) ((float) Math.PI / 2.0F)
            );
        }
    }

    private class WaspGoToNestGoal extends Goal {
        private static final int TIMEOUT_TICKS = 600;
        private static final double NEST_REACH_DISTANCE_SQ = 4.0D;
        private static final double MAX_HIVE_DISTANCE_SQ = 2048;
        private int travelTicks;

        WaspGoToNestGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            BlockPos hive = WaspEntity.this.hivePos;
            return hive != null
                    && WaspEntity.this.getTarget() == null
                    && (WaspEntity.this.level().isDarkOutside() || WaspEntity.this.level().isRaining())
                    && hive.distSqr(WaspEntity.this.blockPosition()) <= MAX_HIVE_DISTANCE_SQ;
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse() && this.travelTicks < TIMEOUT_TICKS;
        }

        @Override
        public void start() {
            this.travelTicks = 0;
            BlockPos hive = WaspEntity.this.hivePos;
            WaspEntity.this.navigation.moveTo(hive.getX() + 0.5D, hive.getY() + 0.5D, hive.getZ() + 0.5D, WANDER_SPEED);
        }

        @Override
        public void tick() {
            this.travelTicks++;
            BlockPos hive = WaspEntity.this.hivePos;
            if (hive == null) {
                return;
            }

            if (WaspEntity.this.position().distanceToSqr(Vec3.atCenterOf(hive)) <= NEST_REACH_DISTANCE_SQ) {
                Level level = WaspEntity.this.level();
                if (level instanceof ServerLevel serverLevel) {
                    BlockEntity be = serverLevel.getBlockEntity(hive);
                    if (be instanceof WaspNestBlockEntity nest) {
                        nest.tryStoreWasp(WaspEntity.this);
                    } else {
                        WaspEntity.this.hivePos = null;
                    }
                }
            }
        }
    }
}
