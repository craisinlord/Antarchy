package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.entity.mantis.MantisAction;
import com.craisinlord.antarchy.content.entity.mantis.MantisAnimationController;
import com.craisinlord.antarchy.content.entity.mantis.MantisFollower;
import com.craisinlord.antarchy.content.entity.mantis.MantisMotion;
import com.craisinlord.antarchy.content.entity.mantis.MantisPath;
import com.craisinlord.antarchy.content.entity.mantis.MantisSounds;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class MantisEntity extends SteadfastMonster implements GeoEntity, GlimmerEcho {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("extra.strike");
    private static final RawAnimation ATTACK_ALT_ANIM = RawAnimation.begin().thenPlay("extra.strike2");
    private static final RawAnimation FLY_ATTACK_ANIM = RawAnimation.begin().thenPlay("extra.fly_strike");
    private static final RawAnimation FLY_ATTACK_ALT_ANIM = RawAnimation.begin().thenPlay("extra.fly_strike2");

    protected static final int ANIM_IDLE = 0;
    protected static final int ANIM_WALK = 1;
    protected static final int ANIM_FLY = 2;
    protected static final int ANIM_ATTACK = 3;
    protected static final int ANIM_FLY_ATTACK = 4;
    private static final int AIRBORNE_FLY_ANIM_TICKS = 8;
    private static final int CORPSE_TICKS = 199;
    private static final int DEATH_TICKS = 40;
    private static final double CORPSE_ALPHA_RANGE = 32.0D;
    private static final double OWNED_MINION_COMBAT_SPEED = 0.94D;
    private static final int OWNED_MINION_SLOWNESS_TICKS = 30;
    private static final double MINION_RING_RADIUS = 7.0D;
    private static final String ALPHA_OWNER_KEY = "AlphaOwner";
    private static final int DEFAULT_UNSEEN_MEMORY_TICKS = 60;
    private static final int ALPHA_OWNER_CHECK_INTERVAL_TICKS = 20;
    private static final int ALPHA_OWNER_MISSING_LIMIT_TICKS = 600;
    private static final double ALPHA_OWNER_MAX_DISTANCE = 96.0D;
    private static final double WANDER_SPEED = 0.48D;
    private static final double COMBAT_SPEED = 0.75D;
    private static final int ATTACK_ANIM_TICKS = 20;
    private static final int ATTACK_COMMIT_REMAINING_TICKS = 14;
    private static final int ATTACK_HIT_REMAINING_TICKS = 10;
    private static final int ATTACK_COOLDOWN_TICKS = 8;
    private static final double STEADY_FLIGHT_SQR = 1.0E-3D;
    private static final double ATTACK_START_RANGE = 4.25D;
    private static final double ATTACK_HIT_REACH = 5.25D;
    private static final double ATTACK_HALF_WIDTH = 2.6D;
    private static final double ATTACK_VERTICAL_TOLERANCE = 3.0D;
    private static final float WINDUP_TURN_RATE = 18.0F;
    private static final double DRAWN_PAST_SIDES = 3.5D;
    private static final double DRAWN_PAST_ENDS = 2.5D;

    private static final EntityDataAccessor<Integer> ANIMATION_STATE =
            SynchedEntityData.defineId(MantisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK_SERIAL =
            SynchedEntityData.defineId(MantisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO =
            SynchedEntityData.defineId(MantisEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> FACING =
            SynchedEntityData.defineId(MantisEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> ACTION_START =
            SynchedEntityData.defineId(MantisEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(MantisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> MOTION =
            SynchedEntityData.defineId(MantisEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> HAS_ALPHA =
            SynchedEntityData.defineId(MantisEntity.class, EntityDataSerializers.BOOLEAN);
    private static final float CLIENT_TURN_STEP = 18.0F;
    private static final double STRIDE_TICKS_PER_BLOCK = 20.0D / 4.25D;
    private static final int STRIKE_SOUND_TICKS = ATTACK_HIT_REMAINING_TICKS + 2;
    private static final String RECRUITED_KEY = "AlphaRecruited";
    private static final int BASE_XP_REWARD = 12;
    private static final String GLIMMER_ECHO_OWNER_KEY = "GlimmerEchoOwner";

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    protected int attackAnimationTicks;
    protected int attackCooldownTicks;
    protected int flyBurstTicks;
    protected int flyCooldownTicks;
    @Nullable
    protected LivingEntity committedAttackTarget;
    protected float committedAttackYaw;
    protected boolean attackStartedInFlight;
    private int configSyncTicks;
    @Nullable
    private UUID glimmerEchoOwner;
    @Nullable
    private MantisAnimationController clips;
    @Nullable
    private UUID alphaOwner;
    @Nullable
    private AlphaMantisEntity cachedAlpha;
    private int airborneTicks;
    private int lastAttackSerial;
    private boolean attackAnimSettled;
    private int missingOwnerTicks;
    private boolean recruited;
    private boolean leavesCorpse;
    private final MantisMotion motion = new MantisMotion(this);
    private final MantisFollower follower = new MantisFollower(this);

    public MantisEntity(EntityType<? extends MantisEntity> entityType, Level level) {
        super(entityType, level);
        this.setPathfindingMalus(PathType.WATER, -1.0F);
        this.setPathfindingMalus(PathType.WATER_BORDER, 16.0F);
        this.setPathfindingMalus(PathType.LEAVES, -1.0F);
        this.setPathfindingMalus(PathType.FENCE, -1.0F);
        this.xpReward = BASE_XP_REWARD;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.mantisHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.mantisAttackDamage())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.mantisMovementSpeed())
                .add(Attributes.FLYING_SPEED, AntarchySettings.mantisFlyingSpeed())
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ARMOR, 4.0D);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnData) {
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, this.configuredMaxHealth());
        this.syncConfiguredAttributes(false);
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    public static boolean canSpawn(EntityType<MantisEntity> entityType, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE
                || spawnReason == EntitySpawnReason.SPAWNER
                || spawnReason == EntitySpawnReason.TRIAL_SPAWNER
                || spawnReason == EntitySpawnReason.COMMAND) {
            return true;
        }

        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }

        if (spawnReason != EntitySpawnReason.NATURAL) {
            return false;
        }

        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) > pos.getY()
                || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) {
            return false;
        }
        BlockState floor = level.getBlockState(pos.below());
        if (floor.getBlock() instanceof LeavesBlock || !floor.isFaceSturdy(level, pos.below(), Direction.UP)) {
            return false;
        }

        if (level.getLevel().isBrightOutside() && level.getBiome(pos).is(AntarchyTags.Biomes.MANTIS_OVERWORLD_SPAWN_BIOMES)) {
            return level.canSeeSky(pos) && hasNearbyMantisCapacity(level, pos);
        }
        return level.getLevel().isDarkOutside() && level.getBiome(pos).is(AntarchyTags.Biomes.MANTIS_SPAWN_BIOMES)
                && (AntarchySettings.mantisIgnoreLightLevel() || Monster.checkMonsterSpawnRules(entityType, level, spawnReason, pos, random))
                && hasNearbyMantisCapacity(level, pos);
    }

    private static boolean hasNearbyMantisCapacity(ServerLevelAccessor level, BlockPos pos) {
        return level.getLevel().getEntitiesOfClass(
                MantisEntity.class,
                new AABB(pos).inflate(64.0D),
                Entity::isAlive
        ).size() < 4;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIMATION_STATE, ANIM_IDLE);
        builder.define(ATTACK_SERIAL, 0);
        builder.define(GLIMMER_ECHO, false);
        builder.define(FACING, 0.0F);
        builder.define(ACTION_START, 0L);
        builder.define(ACTION, MantisAction.NONE.ordinal());
        builder.define(MOTION, "");
        builder.define(HAS_ALPHA, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (this.level().isClientSide() && MOTION.equals(key)) {
            this.motion.receive(MantisPath.load(BossSyncTags.decode(this.entityData.get(MOTION))));
        }
    }

    public MantisAction action() {
        return MantisAction.byId(this.entityData.get(ACTION));
    }

    public long actionStart() {
        return this.entityData.get(ACTION_START);
    }

    public double actionTick(float partialTick) {
        return BossClock.renderTime(partialTick) - this.actionStart();
    }

    public boolean isActing() {
        return this.entityData.get(ACTION) != MantisAction.NONE.ordinal();
    }

    public MantisMotion motion() {
        return this.motion;
    }

    public MantisFollower follower() {
        return this.follower;
    }

    public double strideTicksPerBlock() {
        return STRIDE_TICKS_PER_BLOCK;
    }

    public boolean walks() {
        return this.getAnimationState() == ANIM_WALK;
    }

    public boolean fallsDead() {
        return this.isDeadOrDying();
    }

    public boolean beatsWings(float partialTick) {
        if (this.isDeadOrDying()) {
            return false;
        }
        if (this.isActing()) {
            return this.action().beatsWings(this.actionTick(partialTick));
        }
        int state = this.getAnimationState();
        return state == ANIM_FLY || state == ANIM_FLY_ATTACK;
    }

    public boolean walksUpright() {
        return false;
    }

    public void startAction(MantisAction action, long start) {
        if (!this.isActing()) {
            this.entityData.set(FACING, Mth.wrapDegrees(this.yBodyRot));
            this.finishCommittedAttack();
            this.stopFlightBurst();
        }
        this.entityData.set(ACTION_START, start);
        this.entityData.set(ACTION, action.ordinal());
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
    }

    public void endAction() {
        this.motion.stop();
        this.entityData.set(ACTION, MantisAction.NONE.ordinal());
    }

    public void follow(MantisPath path) {
        this.motion.follow(path);
        this.entityData.set(MOTION, BossSyncTags.encode(path.save()));
    }

    public void stay() {
        this.motion.catchUp();
        this.follow(MantisMotion.standing(this.level().getGameTime(), this.position()));
    }

    public void clearPath() {
        this.entityData.set(MOTION, "");
    }

    public void turnTo(double angle, float maxDegrees) {
        float desired = (float) -Math.toDegrees(angle);
        this.entityData.set(FACING, Mth.wrapDegrees(Mth.approachDegrees(this.entityData.get(FACING), desired, maxDegrees)));
    }

    public void faceNow(double angle) {
        this.entityData.set(FACING, Mth.wrapDegrees((float) -Math.toDegrees(angle)));
    }

    public double facingAngle() {
        return -Math.toRadians(this.isActing() ? this.entityData.get(FACING) : this.yBodyRot);
    }

    private void holdFacing() {
        double swing = this.motion.swingFacing();
        float yaw;
        if (!Double.isNaN(swing)) {
            yaw = Mth.wrapDegrees((float) -Math.toDegrees(swing));
            if (!this.level().isClientSide()) {
                this.entityData.set(FACING, yaw);
            }
        } else {
            float facing = this.entityData.get(FACING);
            yaw = this.level().isClientSide() ? Mth.approachDegrees(this.yBodyRot, facing, CLIENT_TURN_STEP) : facing;
        }
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    protected void tickFight() {
        if (this.alphaOwner != null || this.isActing()) {
            this.follower.tick(this.cachedAlpha);
        }
    }

    @Override
    protected boolean takesKnockback() {
        return !this.isActing();
    }

    @Override
    public void push(double x, double y, double z) {
        if (!this.isActing()) {
            super.push(x, y, z);
        }
    }

    @Override
    public boolean isPushable() {
        return !this.isActing() && super.isPushable();
    }

    @Override
    public boolean isPushedByFluid() {
        return !this.isActing() && super.isPushedByFluid();
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide() && !this.diesSlowly()) {
            if (this.action() == MantisAction.KNOCKED) {
                this.motion.stop();
            } else {
                this.endAction();
            }
        }
        super.die(source);
    }

    public AABB drawnBox() {
        return this.getBoundingBox().inflate(DRAWN_PAST_SIDES, DRAWN_PAST_ENDS, DRAWN_PAST_SIDES);
    }

    @Override
    public boolean isPickable() {
        return super.isPickable() && !this.isDeadOrDying();
    }

    @Override
    protected void tickDeath() {
        if (this.deathTime == 0) {
            this.leavesCorpse = this.alphaNearby();
        }
        if (this.deathTime < (this.leavesCorpse ? CORPSE_TICKS : DEATH_TICKS)) {
            this.deathTime++;
            return;
        }
        if (this.getVehicle() instanceof AlphaMantisEntity) {
            return;
        }
        super.tickDeath();
    }

    private boolean alphaNearby() {
        return this.hasAlpha() || !this.level().getEntitiesOfClass(AlphaMantisEntity.class, this.getBoundingBox().inflate(CORPSE_ALPHA_RANGE),
                alpha -> alpha != this && alpha.isAlive()).isEmpty();
    }

    protected boolean diesSlowly() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel serverLevel, DamageSource source) {
        return super.isInvulnerableTo(serverLevel, source)
                || this.getVehicle() instanceof AlphaMantisEntity && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, this.createCombatGoal());
        this.goalSelector.addGoal(3, this.createIdleStrollGoal());

        HurtByTargetGoal hurtByTargetGoal = new HurtByTargetGoal(this);
        hurtByTargetGoal.setUnseenMemoryTicks(this.targetUnseenMemoryTicks());
        this.targetSelector.addGoal(1, hurtByTargetGoal);
        NearestAttackableTargetGoal<Player> playerTargetGoal = new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false, null);
        playerTargetGoal.setUnseenMemoryTicks(this.targetUnseenMemoryTicks());
        this.targetSelector.addGoal(2, playerTargetGoal);
    }

    protected Goal createCombatGoal() {
        return new MantisCombatGoal();
    }

    protected int targetUnseenMemoryTicks() {
        return DEFAULT_UNSEEN_MEMORY_TICKS;
    }

    protected WaterAvoidingRandomStrollGoal createIdleStrollGoal() {
        return new WaterAvoidingRandomStrollGoal(this, WANDER_SPEED);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation navigation = new GroundPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.getNodeEvaluator().setCanPassDoors(true);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        this.clips = new MantisAnimationController(this, this::mainAnimController);
        controllers.add(this.clips.controller());
    }

    public double clipTick(String clip) {
        return this.clips == null ? -1.0D : this.clips.clipTick(clip);
    }

    private PlayState mainAnimController(AnimationTest<MantisEntity> state) {
        int animationState = this.getAnimationState();
        boolean flying = animationState == ANIM_FLY_ATTACK;
        if (animationState != ANIM_ATTACK && !flying) {
            return state.setAndContinue(switch (animationState) {
                case ANIM_WALK -> WALK_ANIM;
                case ANIM_FLY -> FLY_ANIM;
                default -> IDLE_ANIM;
            });
        }
        AnimationController<MantisEntity> controller = state.controller();
        int attackSerial = this.entityData.get(ATTACK_SERIAL);
        if (attackSerial != this.lastAttackSerial) {
            this.lastAttackSerial = attackSerial;
            this.attackAnimSettled = false;
            controller.reset();
        } else if (!flying && controller.hasAnimationFinished()) {
            this.attackAnimSettled = true;
        }
        return state.setAndContinue(this.attackAnimSettled ? IDLE_ANIM : this.attackClip(flying, (attackSerial & 1) != 0));
    }

    protected RawAnimation attackClip(boolean flying, boolean second) {
        if (flying) {
            return second ? FLY_ATTACK_ALT_ANIM : FLY_ATTACK_ANIM;
        }
        return second ? ATTACK_ALT_ANIM : ATTACK_ANIM;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        this.xpReward = glimmerEcho ? 0 : BASE_XP_REWARD;
    }

    @Override
    public void setGlimmerEchoOwner(@Nullable UUID owner) {
        this.glimmerEchoOwner = owner;
    }

    public void setAlphaOwner(AlphaMantisEntity owner) {
        this.setAlphaOwnerId(owner.getUUID());
        this.cachedAlpha = owner;
        this.xpReward = 0;
    }

    public void recruit(AlphaMantisEntity owner) {
        int xp = this.xpReward;
        this.setAlphaOwner(owner);
        this.xpReward = xp;
        this.recruited = true;
    }

    public boolean hasAlpha() {
        return this.level().isClientSide() ? this.entityData.get(HAS_ALPHA) : this.alphaOwner != null;
    }

    public boolean sinksIntoSlopes() {
        return this.hasAlpha();
    }

    private void setAlphaOwnerId(@Nullable UUID owner) {
        this.alphaOwner = owner;
        this.entityData.set(HAS_ALPHA, owner != null);
    }

    public void releaseFromAlpha() {
        if (!this.recruited) {
            this.dismissFromAlpha();
            return;
        }
        this.setAlphaOwnerId(null);
        this.cachedAlpha = null;
        this.recruited = false;
        this.follower.forget();
    }

    public boolean isOwnedBy(UUID owner) {
        return owner.equals(this.alphaOwner);
    }

    public void dieWhereItLies() {
        this.setHealth(0.0F);
        this.die(this.damageSources().generic());
    }

    public void dismissFromAlpha() {
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.POOF), this.getX(), this.getY() + this.getBbHeight() * 0.5D, this.getZ(),
                    10, this.getBbWidth() * 0.4D, this.getBbHeight() * 0.3D, this.getBbWidth() * 0.4D, 0.02D);
        }
        this.discard();
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.mantis.glimmer") : super.getTypeName();
    }

    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        if (!this.isGlimmerEcho() && (this.alphaOwner == null || this.recruited)) {
            super.dropFromLootTable(level, damageSource, causedByPlayer);
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        if (this.glimmerEchoOwner != null) {
            output.putString(GLIMMER_ECHO_OWNER_KEY, this.glimmerEchoOwner.toString());
        }
        if (this.alphaOwner != null) {
            output.putString(ALPHA_OWNER_KEY, this.alphaOwner.toString());
            output.putBoolean(RECRUITED_KEY, this.recruited);
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setGlimmerEcho(input.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        this.glimmerEchoOwner = readUuid(input, GLIMMER_ECHO_OWNER_KEY);
        this.setAlphaOwnerId(readUuid(input, ALPHA_OWNER_KEY));
        this.recruited = this.alphaOwner != null && input.getBooleanOr(RECRUITED_KEY, false);
        if (this.alphaOwner != null && !this.recruited) {
            this.xpReward = 0;
        }
    }

    @Nullable
    private static UUID readUuid(ValueInput input, String key) {
        return input.getString(key).flatMap(value -> {
            try {
                return Optional.of(UUID.fromString(value));
            } catch (IllegalArgumentException exception) {
                return Optional.<UUID>empty();
            }
        }).orElse(null);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide()) {
            this.motion.skipServerPosition();
        }
        super.tick();
        if (!this.level().isClientSide() && !this.isDeadOrDying()) {
            this.tickFight();
        }
        if (!this.isPassenger()) {
            this.motion.tick();
        }
        if (this.isActing()) {
            this.holdFacing();
        }
        if (this.level().isClientSide()) {
            int state = this.getAnimationState();
            if (!this.isActing() && (state == ANIM_ATTACK || state == ANIM_FLY_ATTACK)) {
                this.yBodyRot = Mth.approachDegrees(this.yBodyRot, this.getYRot(), CLIENT_TURN_STEP);
            }
        } else {
            if (this.isDeadOrDying()) {
                this.finishCommittedAttack();
                this.flyBurstTicks = 0;
                this.setNoGravity(false);
                this.updateAnimationState();
                return;
            }
            if (this.isGlimmerEcho()) {
                GlimmerEchoes.tickAmbient(this, 8, 2);
                if (GlimmerEchoes.tickOwnedSummon(this, this.glimmerEchoOwner)) {
                    return;
                }
            }
            if (this.alphaOwner != null && this.tickCount % ALPHA_OWNER_CHECK_INTERVAL_TICKS == 0 && this.tickAlphaOwner()) {
                return;
            }
            if (this.configSyncTicks-- <= 0) {
                this.configSyncTicks = 20;
                this.syncConfiguredAttributes(true);
            }

            if (this.attackAnimationTicks > 0) {
                this.tickCommittedAttack();
                if (this.attackAnimationTicks > 0 && --this.attackAnimationTicks == 0) {
                    this.finishCommittedAttack();
                    this.attackCooldownTicks = this.committedAttackCooldownTicks();
                }
            }

            if (this.attackCooldownTicks > 0) {
                this.attackCooldownTicks--;
            }

            if (this.flyBurstTicks > 0) {
                this.flyBurstTicks--;
            }

            if (this.flyCooldownTicks > 0) {
                this.flyCooldownTicks--;
            }

            if (this.isActing()) {
                this.setNoGravity(false);
                this.fallDistance = 0.0F;
                this.updateAnimationState();
                return;
            }

            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
                this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            } else if (this.shouldStartFlightBurst()) {
                this.startFlightBurst();
            }

            this.airborneTicks = this.onGround() ? 0 : this.airborneTicks + 1;
            this.setNoGravity(this.isFlyingNow());
            this.updateAnimationState();
            this.faceFlight();
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (target instanceof LivingEntity livingTarget && this.canBeginCommittedAttack(livingTarget)) {
            this.beginCommittedAttack(livingTarget);
            return true;
        }
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.MANTIS_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return MantisSounds.SMALL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return MantisSounds.SMALL_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.1F;
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public void setYBodyRot(float yBodyRot) {
        if (this.isFlyingNow()) {
            this.setYRot(yBodyRot);
        }
        super.setYBodyRot(yBodyRot);
    }

    protected double getCombatSpeed() {
        return this.alphaOwner != null ? OWNED_MINION_COMBAT_SPEED : COMBAT_SPEED;
    }

    private boolean tickAlphaOwner() {
        Entity owner = ((ServerLevel) this.level()).getEntity(this.alphaOwner);
        if (owner == null) {
            this.cachedAlpha = null;
            this.missingOwnerTicks += ALPHA_OWNER_CHECK_INTERVAL_TICKS;
            if (this.missingOwnerTicks < ALPHA_OWNER_MISSING_LIMIT_TICKS) {
                return false;
            }
            this.releaseFromAlpha();
            return this.isRemoved();
        }
        this.missingOwnerTicks = 0;
        if (owner instanceof AlphaMantisEntity alpha && alpha.isAlive() && alpha.isEncounterActive()
                && this.distanceToSqr(alpha) <= ALPHA_OWNER_MAX_DISTANCE * ALPHA_OWNER_MAX_DISTANCE) {
            this.cachedAlpha = alpha;
            return false;
        }
        if (owner instanceof AlphaMantisEntity alpha && alpha.isFalling()) {
            return false;
        }
        this.releaseFromAlpha();
        return this.isRemoved();
    }

    private boolean mayPressAttack() {
        return this.cachedAlpha == null || this.cachedAlpha.allowsMinionAttack(this);
    }

    protected double configuredMaxHealth() {
        return AntarchySettings.mantisHealth();
    }

    protected double configuredAttackDamage() {
        return AntarchySettings.mantisAttackDamage() * GlimmerEchoes.ownerDamageMultiplier(this, this.glimmerEchoOwner);
    }

    protected double configuredMovementSpeed() {
        return AntarchySettings.mantisMovementSpeed();
    }

    protected double configuredFlyingSpeed() {
        return AntarchySettings.mantisFlyingSpeed();
    }

    protected boolean shouldStartFlightBurst() {
        return this.flyBurstTicks <= 0
                && this.flyCooldownTicks <= 0
                && !this.isAttackLocked()
                && !this.isNoAi()
                && this.onGround()
                && this.random.nextInt(180) == 0;
    }

    protected void stopFlightBurst() {
        this.flyBurstTicks = 0;
        this.flyCooldownTicks = 0;
        this.setNoGravity(false);
    }

    protected boolean isAttackLocked() {
        return this.attackAnimationTicks > 0;
    }

    protected boolean canBeginCommittedAttack(LivingEntity target) {
        return !this.isAttackLocked()
                && this.attackCooldownTicks <= 0
                && target.isAlive()
                && this.distanceToSqr(target) <= this.getAttackStartRange() * this.getAttackStartRange()
                && this.hasLineOfSight(target);
    }

    protected void beginCommittedAttack(LivingEntity target) {
        this.committedAttackTarget = target;
        this.committedAttackYaw = this.yBodyRot;
        this.attackAnimationTicks = ATTACK_ANIM_TICKS;
        this.attackStartedInFlight = this.isAloft();
        this.getNavigation().stop();
        this.setAggressive(true);
        this.entityData.set(ATTACK_SERIAL, this.entityData.get(ATTACK_SERIAL) + 1);
    }

    protected int committedAttackCooldownTicks() {
        if (!this.isGlimmerEcho()) {
            return ATTACK_COOLDOWN_TICKS;
        }
        return Math.max(1, (int) Math.round(ATTACK_COOLDOWN_TICKS * AntarchySettings.glimmerAlphaMantisCooldownMultiplier()));
    }

    protected void tickCommittedAttack() {
        this.getNavigation().stop();
        LivingEntity target = this.committedAttackTarget;
        if (target == null || !target.isAlive() || !target.level().equals(this.level())) {
            this.finishCommittedAttack();
            return;
        }

        if (this.attackAnimationTicks > ATTACK_COMMIT_REMAINING_TICKS) {
            this.faceTargetForAttack(target, WINDUP_TURN_RATE);
            this.committedAttackYaw = this.yBodyRot;
        } else {
            this.lockAttackYaw();
        }

        if (this.attackAnimationTicks == STRIKE_SOUND_TICKS) {
            this.playSound(this.strikeSound(), 1.0F, 0.95F + this.random.nextFloat() * 0.1F);
        }
        if (this.attackAnimationTicks == ATTACK_HIT_REMAINING_TICKS && this.canHitCommittedAttackTarget(target)) {
            this.applyCommittedAttackDamage(target);
        }
    }

    protected SoundEvent strikeSound() {
        return MantisSounds.SMALL_STRIKE.get();
    }

    protected void finishCommittedAttack() {
        this.attackAnimationTicks = 0;
        this.attackStartedInFlight = false;
        this.committedAttackTarget = null;
    }

    protected boolean canHitCommittedAttackTarget(LivingEntity target) {
        if (!target.isAlive() || !this.hasLineOfSight(target)) {
            return false;
        }

        Vec3 forward = Vec3.directionFromRotation(0.0F, this.committedAttackYaw).normalize();
        Vec3 toTarget = target.position().subtract(this.position());
        double forwardDistance = toTarget.x * forward.x + toTarget.z * forward.z;
        if (forwardDistance < 0.0D || forwardDistance > this.getAttackHitReach()) {
            return false;
        }

        double sideDistance = Math.abs(toTarget.x * forward.z - toTarget.z * forward.x);
        if (sideDistance > this.getAttackHalfWidth()) {
            return false;
        }

        double verticalDistance = Math.abs((target.getY() + target.getBbHeight() * 0.5D) - (this.getY() + this.getBbHeight() * 0.5D));
        return verticalDistance <= this.getAttackVerticalTolerance();
    }

    protected boolean applyCommittedAttackDamage(LivingEntity target) {
        boolean hit = this.level() instanceof ServerLevel serverLevel && super.doHurtTarget(serverLevel, target);
        if (hit && this.alphaOwner != null) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, OWNED_MINION_SLOWNESS_TICKS, 0), this);
        }
        return hit;
    }

    protected void faceTargetForAttack(LivingEntity target, float maxTurnDegrees) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        if (dx * dx + dz * dz < 1.0E-4D) {
            return;
        }
        float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float yaw = this.approachYaw(this.getYRot(), targetYaw, maxTurnDegrees);
        this.setYRot(yaw);
        this.setYHeadRot(yaw);
        this.yBodyRot = yaw;
    }

    protected float approachYaw(float currentYaw, float targetYaw, float maxTurnDegrees) {
        float delta = Mth.wrapDegrees(targetYaw - currentYaw);
        delta = Math.max(-maxTurnDegrees, Math.min(maxTurnDegrees, delta));
        return currentYaw + delta;
    }

    protected void lockAttackYaw() {
        this.setYRot(this.committedAttackYaw);
        this.setYHeadRot(this.committedAttackYaw);
        this.yBodyRot = this.committedAttackYaw;
    }

    private void startFlightBurst() {
        this.flyBurstTicks = 40 + this.random.nextInt(30);
        this.flyCooldownTicks = 160 + this.random.nextInt(80);
        Vec3 lift = Vec3.directionFromRotation(0.0F, this.random.nextFloat() * 360.0F).scale(0.18D);
        this.setNoGravity(true);
        this.setDeltaMovement(this.getDeltaMovement().add(lift.x, 0.28D, lift.z));
        this.navigation.stop();
    }

    protected int getAnimationState() {
        return this.entityData.get(ANIMATION_STATE);
    }

    private void updateAnimationState() {
        int state;
        if (this.attackAnimationTicks > 0) {
            state = this.attackStartedInFlight ? ANIM_FLY_ATTACK : ANIM_ATTACK;
        } else if (this.isAloft()) {
            state = ANIM_FLY;
        } else {
            state = this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4D ? ANIM_WALK : ANIM_IDLE;
        }
        this.entityData.set(ANIMATION_STATE, state);
    }

    private void faceFlight() {
        Vec3 motion = this.getDeltaMovement();
        if (!this.isFlyingNow() || this.isAttackLocked() || motion.horizontalDistanceSqr() < STEADY_FLIGHT_SQR) {
            return;
        }
        this.setYRot((float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90.0F);
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
    }

    private boolean isAloft() {
        return this.isFlyingNow() || this.airborneTicks >= AIRBORNE_FLY_ANIM_TICKS && !this.isPassenger();
    }

    private boolean isFlyingNow() {
        return this.flyBurstTicks > 0;
    }

    protected double getAttackStartRange() {
        return ATTACK_START_RANGE;
    }

    protected double getAttackHitReach() {
        return ATTACK_HIT_REACH;
    }

    protected double getAttackHalfWidth() {
        return ATTACK_HALF_WIDTH;
    }

    protected double getAttackVerticalTolerance() {
        return ATTACK_VERTICAL_TOLERANCE;
    }

    private void syncConfiguredAttributes(boolean rescaleCurrentHealth) {
        this.syncMaxHealth(this.configuredMaxHealth(), rescaleCurrentHealth);
        syncAttribute(this.getAttribute(Attributes.ATTACK_DAMAGE), this.configuredAttackDamage());
        syncAttribute(this.getAttribute(Attributes.MOVEMENT_SPEED), this.configuredMovementSpeed());
        syncAttribute(this.getAttribute(Attributes.FLYING_SPEED), this.configuredFlyingSpeed());
    }

    private static void syncAttribute(@Nullable AttributeInstance attributeInstance, double desiredValue) {
        if (attributeInstance == null || Math.abs(attributeInstance.getBaseValue() - desiredValue) < 1.0E-6D) {
            return;
        }
        attributeInstance.setBaseValue(desiredValue);
    }

    private void syncMaxHealth(double desiredValue, boolean rescaleCurrentHealth) {
        AttributeInstance attributeInstance = this.getAttribute(Attributes.MAX_HEALTH);
        if (attributeInstance == null) {
            return;
        }

        double previousValue = attributeInstance.getBaseValue();
        if (Math.abs(previousValue - desiredValue) < 1.0E-6D) {
            return;
        }

        attributeInstance.setBaseValue(desiredValue);
        if (!rescaleCurrentHealth) {
            this.setHealth((float) this.getMaxHealth());
            return;
        }

        float currentHealth = this.getHealth();
        float syncedHealth = previousValue > 0.0D
                ? (float) Math.clamp((currentHealth / (float) previousValue) * desiredValue, 0.0D, desiredValue)
                : (float) desiredValue;
        this.setHealth(syncedHealth);
    }

    private final class MantisCombatGoal extends Goal {
        private int repathTicks;

        private MantisCombatGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = MantisEntity.this.getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = MantisEntity.this.getTarget();
            return MantisEntity.this.isAttackLocked() || (target != null && target.isAlive());
        }

        @Override
        public void start() {
            MantisEntity.this.setAggressive(true);
            this.repathTicks = 0;
        }

        @Override
        public void stop() {
            if (!MantisEntity.this.isAttackLocked()) {
                MantisEntity.this.setAggressive(false);
                MantisEntity.this.getNavigation().stop();
            }
        }

        @Override
        public void tick() {
            if (MantisEntity.this.isAttackLocked() || MantisEntity.this.isActing()) {
                return;
            }

            LivingEntity target = MantisEntity.this.getTarget();
            if (target == null || !target.isAlive()) {
                return;
            }

            if (MantisEntity.this.mayPressAttack() && MantisEntity.this.canBeginCommittedAttack(target)) {
                MantisEntity.this.beginCommittedAttack(target);
                return;
            }

            MantisEntity.this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (--this.repathTicks <= 0) {
                this.repathTicks = 4 + MantisEntity.this.random.nextInt(5);
                if (MantisEntity.this.mayPressAttack()) {
                    MantisEntity.this.getNavigation().moveTo(target, MantisEntity.this.getCombatSpeed());
                } else {
                    double angle = MantisEntity.this.getId() * 2.399D + MantisEntity.this.tickCount * 0.01D;
                    MantisEntity.this.getNavigation().moveTo(
                            target.getX() + Math.cos(angle) * MINION_RING_RADIUS,
                            target.getY(),
                            target.getZ() + Math.sin(angle) * MINION_RING_RADIUS,
                            MantisEntity.this.getCombatSpeed());
                }
            }
        }
    }

}
