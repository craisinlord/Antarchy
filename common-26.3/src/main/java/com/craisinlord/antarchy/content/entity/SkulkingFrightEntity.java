package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.enchantment.ImplantBond;
import com.craisinlord.antarchy.content.enchantment.ImplantHatched;
import com.craisinlord.antarchy.content.entity.cavaryn.BugBody;
import com.craisinlord.antarchy.content.entity.cavaryn.BugLegs;
import com.craisinlord.antarchy.content.entity.cavaryn.BugMove;
import com.craisinlord.antarchy.content.entity.cavaryn.FrightHuntGoal;
import com.craisinlord.antarchy.content.entity.cavaryn.PackBug;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.EnumMap;
import java.util.Map;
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
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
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

public class SkulkingFrightEntity extends Monster implements GeoEntity, ImplantHatched, PackBug {
    private static final EntityDataAccessor<Integer> MOVE =
            SynchedEntityData.defineId(SkulkingFrightEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("fly");
    private static final Map<BugMove, RawAnimation> MOVE_ANIMS = new EnumMap<>(BugMove.class);

    static {
        for (BugMove move : BugMove.values()) {
            if (move.clip() != null) {
                MOVE_ANIMS.put(move, RawAnimation.begin().thenLoop(move.clip()));
            }
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final BugBody body = new BugBody(BugLegs.SIX);
    private ImplantBond implantBond;

    public SkulkingFrightEntity(EntityType<? extends SkulkingFrightEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 10, true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, 0);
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
    public BugMove move() {
        return BugMove.of(this.entityData.get(MOVE));
    }

    @Override
    public void setMove(BugMove move) {
        this.entityData.set(MOVE, move.ordinal());
    }

    @Override
    public boolean bite(LivingEntity target) {
        return this.doHurtTarget((ServerLevel) this.level(), target);
    }

    @Override
    public BugBody body() {
        return this.body;
    }

    @Override
    public boolean servesPlayer() {
        return this.implantBond != null;
    }

    public boolean beatsWings() {
        return this.isAlive() && !this.onGround() && !this.move().silencesWings();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FrightHuntGoal<>(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<SkulkingFrightEntity>("main_controller", 3, this::mainAnimController));
    }

    private PlayState mainAnimController(AnimationTest<SkulkingFrightEntity> state) {
        BugMove move = this.move();
        RawAnimation clip = MOVE_ANIMS.get(move);
        if (clip != null) {
            state.controller().setAnimationSpeed(move.speed());
            return state.setAndContinue(clip);
        }
        if (!this.onGround()) {
            state.controller().setAnimationSpeed(1.0D);
            return state.setAndContinue(FLY_ANIM);
        }
        boolean walking = this.body.isMoving();
        state.controller().setAnimationSpeed(walking ? this.body.walkRate() : 1.0D);
        return state.setAndContinue(walking ? WALK_ANIM : IDLE_ANIM);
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
        }
        return result;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.move().silencesWings() ? null : AntarchySoundEvents.SKULKING_FRIGHT_SNARL.get();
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
    public void tick() {
        super.tick();
        ImplantBond.tick(this, this.implantBond);
        CavarynBurrowingMobBehavior.moveOutOfBlocks(this);
        if (this.level().isClientSide()) {
            this.body.tick(this, this.move(), this.onGround() && this.move().standsOnGround());
        }
    }

    @Override
    public float maxUpStep() {
        return 1.0F;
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
