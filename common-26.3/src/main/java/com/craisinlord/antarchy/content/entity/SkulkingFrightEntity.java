package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.enchantment.ImplantBond;
import com.craisinlord.antarchy.content.enchantment.ImplantHatched;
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
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class SkulkingFrightEntity extends Monster implements GeoEntity, ImplantHatched {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation ATTACK_LAND_ANIM = RawAnimation.begin().thenLoop("attackland");
    private static final RawAnimation ATTACK_AIR_ANIM = RawAnimation.begin().thenLoop("attackair");
    private static final byte ATTACK_ANIM_EVENT = 5;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int attackAnimTicks = 0;
    private ImplantBond implantBond;

    public SkulkingFrightEntity(EntityType<? extends SkulkingFrightEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 10, true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.skulkingFrightHealth())
                .add(Attributes.MOVEMENT_SPEED, 0.35D)
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.skulkingFrightAttackDamage())
                .add(Attributes.FOLLOW_RANGE, 16.0D)
                .add(Attributes.FLYING_SPEED, 0.55D);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            EntitySpawnReason spawnReason, SpawnGroupData spawnData) {
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.skulkingFrightHealth());
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    public static boolean canSpawn(EntityType<SkulkingFrightEntity> entityType, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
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
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.getNodeEvaluator().setCanPassDoors(true);
        return nav;
    }

    @Override
    public ImplantBond implantBond() {
        return this.implantBond;
    }

    @Override
    public void hatch(ImplantBond bond) {
        this.implantBond = bond;
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.skulkingFrightHealth());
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
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<SkulkingFrightEntity>("main_controller", 3, this::mainAnimController)
                .receiveTriggeredAnimations()
                .triggerableAnim("attackland", ATTACK_LAND_ANIM)
                .triggerableAnim("attackair", ATTACK_AIR_ANIM));
    }

    private PlayState mainAnimController(AnimationTest<SkulkingFrightEntity> state) {
        if (state.controller().isPlayingTriggeredAnimation()) {
            return PlayState.CONTINUE;
        }
        if (attackAnimTicks > 0) {
            if (!this.onGround()) {
                return state.setAndContinue(ATTACK_AIR_ANIM);
            }
            return state.setAndContinue(ATTACK_LAND_ANIM);
        }
        if (!this.onGround()) {
            return state.setAndContinue(FLY_ANIM);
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
            this.playSound(AntarchySoundEvents.SKULKING_FRIGHT_BITE.get(), 1.0F, 0.95F + this.random.nextFloat() * 0.1F);
            this.setAttackAnimTicks(20);
            this.level().broadcastEntityEvent(this, ATTACK_ANIM_EVENT);
        }
        return result;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.SKULKING_FRIGHT_SNARL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AntarchySoundEvents.SKULKING_FRIGHT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.SKULKING_FRIGHT_HURT.get();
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
        if (!this.level().isClientSide() && !this.onGround() && this.tickCount % 80 == 0) {
            this.playSound(AntarchySoundEvents.SKULKING_FRIGHT_FLY_LOOP.get(), 0.45F, 0.95F + this.random.nextFloat() * 0.1F);
        }
        if (attackAnimTicks > 0) this.setAttackAnimTicks(attackAnimTicks - 1);
    }

    private void setAttackAnimTicks(int ticks) {
        int clamped = Math.max(0, ticks);
        if (this.attackAnimTicks <= 0 && clamped > 0) {
            this.triggerAnim("main_controller", this.onGround() ? "attackland" : "attackair");
        } else if (this.attackAnimTicks > 0 && clamped <= 0) {
            this.stopTriggeredAnim("main_controller", "attackland");
            this.stopTriggeredAnim("main_controller", "attackair");
        }
        this.attackAnimTicks = clamped;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }
}
