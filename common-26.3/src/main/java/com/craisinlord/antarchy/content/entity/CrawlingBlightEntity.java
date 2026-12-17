package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.enchantment.ImplantBond;
import com.craisinlord.antarchy.content.enchantment.ImplantHatched;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class CrawlingBlightEntity extends Monster implements GeoEntity, ImplantHatched {
    private static final EntityDataAccessor<Boolean> CLIMBING =
            SynchedEntityData.defineId(CrawlingBlightEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenLoop("attack");
    private static final byte ATTACK_ANIM_EVENT = 4;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int attackAnimTicks = 0;
    private ImplantBond implantBond;

    public CrawlingBlightEntity(EntityType<? extends CrawlingBlightEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public float maxUpStep() {
        return 1.0F;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLIMBING, false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.crawlingBlightHealth())
                .add(Attributes.MOVEMENT_SPEED, 0.38D)
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.crawlingBlightAttackDamage())
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData spawnData) {
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.crawlingBlightHealth());
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    public static boolean canSpawn(EntityType<CrawlingBlightEntity> entityType, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE || spawnReason == EntitySpawnReason.SPAWNER || spawnReason == EntitySpawnReason.TRIAL_SPAWNER || spawnReason == EntitySpawnReason.COMMAND) {
            return true;
        }
        BlockPos belowPos = pos.below();
        BlockPos abovePos = pos.above();
        BlockState belowState = level.getBlockState(belowPos);
        BlockState aboveState = level.getBlockState(abovePos);
        boolean floorSupport = !belowState.is(Blocks.BEDROCK)
                && (belowState.isSolid() && !belowState.is(Blocks.COBWEB) && !belowState.is(Blocks.BAMBOO_SAPLING))
                && belowState.isFaceSturdy(level, belowPos, Direction.UP)
                && belowState.isCollisionShapeFullBlock(level, belowPos);
        boolean ceilingSupport = !aboveState.is(Blocks.BEDROCK)
                && (aboveState.isSolid() && !aboveState.is(Blocks.COBWEB) && !aboveState.is(Blocks.BAMBOO_SAPLING))
                && aboveState.isFaceSturdy(level, abovePos, Direction.DOWN)
                && aboveState.isCollisionShapeFullBlock(level, abovePos);

        return level.getDifficulty() != Difficulty.PEACEFUL
                && (floorSupport || ceilingSupport)
                && level.isEmptyBlock(pos)
                && (level.isEmptyBlock(pos.above()) || level.isEmptyBlock(pos.below()))
                && Monster.checkMonsterSpawnRules(entityType, level, spawnReason, pos, random);
    }

    @Override
    public ImplantBond implantBond() {
        return this.implantBond;
    }

    @Override
    public void hatch(ImplantBond bond) {
        this.implantBond = bond;
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.crawlingBlightHealth());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, true));
        ImplantBond.begin(this);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return this.implantBond == null ? super.canAttack(target) : this.implantBond.mayAttack(this, target);
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return this.implantBond == null && super.shouldDropLoot(level);
    }

    @Override
    public boolean shouldDropExperience() {
        return this.implantBond == null && super.shouldDropExperience();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean onClimbable() {
        return this.entityData.get(CLIMBING);
    }

    public boolean isWallClimbing() {
        return this.entityData.get(CLIMBING) && !this.onGround();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<CrawlingBlightEntity>("main_controller", 3, this::mainAnimController)
                .receiveTriggeredAnimations()
                .triggerableAnim("attack", ATTACK_ANIM));
    }

    private PlayState mainAnimController(AnimationTest<CrawlingBlightEntity> state) {
        if (state.controller().isPlayingTriggeredAnimation()) {
            return PlayState.CONTINUE;
        }
        if (attackAnimTicks > 0) {
            return state.setAndContinue(ATTACK_ANIM);
        }
        if (state.isMoving()) {
            return state.setAndContinue(WALK_ANIM);
        }
        return state.setAndContinue(IDLE_ANIM);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean result = super.doHurtTarget(level, target);
        if (result) {
            this.playSound(AntarchySoundEvents.CRAWLING_BLIGHT_BITE.get(), 1.0F, 0.95F + this.random.nextFloat() * 0.1F);
            this.setAttackAnimTicks(20);
            this.level().broadcastEntityEvent(this, ATTACK_ANIM_EVENT);
        }
        return result;
    }

    private void setAttackAnimTicks(int ticks) {
        int clamped = Math.max(0, ticks);
        boolean wasIdle = attackAnimTicks <= 0;
        attackAnimTicks = clamped;
        if (wasIdle && clamped > 0) {
            this.triggerAnim("main_controller", "attack");
        } else if (!wasIdle && clamped <= 0) {
            this.stopTriggeredAnim("main_controller", "attack");
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.CRAWLING_BLIGHT_GROWL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AntarchySoundEvents.CRAWLING_BLIGHT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.CRAWLING_BLIGHT_HURT.get();
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == ATTACK_ANIM_EVENT) {
            this.setAttackAnimTicks(20);
            return;
        }
        super.handleEntityEvent(id);
    }

    @Override
    public void tick() {
        CavarynBurrowingMobBehavior.moveOutOfBlocks(this);
        super.tick();
        ImplantBond.tick(this, this.implantBond);
        CavarynBurrowingMobBehavior.moveOutOfBlocks(this);
        if (attackAnimTicks > 0) {
            this.setAttackAnimTicks(attackAnimTicks - 1);
        }
        if (this.level().isClientSide()) {
            return;
        }

        boolean climbing = this.horizontalCollision;
        if (this.entityData.get(CLIMBING) != climbing) {
            this.entityData.set(CLIMBING, climbing);
        }

        if (climbing && this.getTarget() != null) {
            LivingEntity target = this.getTarget();
            Vec3 toTarget = this.toLocal(target.position().subtract(this.position()));
            double hDist = Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z);
            double speed = this.getAttributeValue(Attributes.MOVEMENT_SPEED) * 2.8D;
            if (hDist > 0.01D) {
                this.setDeltaMovement(this.toWorld(
                    (toTarget.x / hDist) * speed,
                    0.22D,
                    (toTarget.z / hDist) * speed
                ));
            } else {
                Vec3 mov = this.toLocal(this.getDeltaMovement());
                this.setDeltaMovement(this.toWorld(mov.x, 0.22D, mov.z));
            }
            this.getNavigation().stop();
        }
    }

    private GravityDirection gravityDirection() {
        return GravityApi.getGravityDirection(this);
    }

    private Vec3 toLocal(Vec3 worldVector) {
        return GravityRotationUtil.vecWorldToPlayer(worldVector, this.gravityDirection());
    }

    private Vec3 toWorld(double x, double y, double z) {
        return GravityRotationUtil.vecPlayerToWorld(x, y, z, this.gravityDirection());
    }

    @Override
    public boolean isInWall() {
        return false;
    }
}
