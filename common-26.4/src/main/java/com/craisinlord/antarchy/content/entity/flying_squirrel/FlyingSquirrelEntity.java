package com.craisinlord.antarchy.content.entity.flying_squirrel;

import net.minecraft.core.Holder;
import net.minecraft.world.level.block.sounds.BlockSoundSet;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.block.OuranwoodAcornBlock;
import com.craisinlord.antarchy.content.block.OuranwoodLeavesBlock;
import com.craisinlord.antarchy.content.entity.ConfiguredMobSpawnUtil;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class FlyingSquirrelEntity extends TamableAnimal implements GeoEntity {
    private static final ResourceKey<Level> ELYTHIA_DIMENSION = ResourceKey.create(
            Registries.DIMENSION,
            Antarchy.id("elythia")
    );

    private static final EntityDataAccessor<Boolean> GLIDING =
            SynchedEntityData.defineId(FlyingSquirrelEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CLIMBING =
            SynchedEntityData.defineId(FlyingSquirrelEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PICKING_UP_NUT =
            SynchedEntityData.defineId(FlyingSquirrelEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> TEXTURE_VARIANT =
            SynchedEntityData.defineId(FlyingSquirrelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> QUIRK_TICKS =
            SynchedEntityData.defineId(FlyingSquirrelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> QUIRK_VARIANT =
            SynchedEntityData.defineId(FlyingSquirrelEntity.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> SHOULDER_PLAYER_DATA =
            SynchedEntityData.defineId(FlyingSquirrelEntity.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);

    private static final String PICKUP_ANIM_TICKS_KEY = "PickupAnimTicks";
    private static final String QUIRK_TICKS_KEY = "QuirkTicks";
    private static final String QUIRK_VARIANT_KEY = "QuirkVariant";
    private static final String TEXTURE_VARIANT_KEY = "TextureVariant";
    private static final String GLIDE_DIR_X_KEY = "GlideDirX";
    private static final String GLIDE_DIR_Y_KEY = "GlideDirY";
    private static final String GLIDE_DIR_Z_KEY = "GlideDirZ";
    private static final int MAX_GLIDE_TICKS = 160;
    private static final int PICKUP_ANIM_TICKS = 60;
    static final double MIN_GLIDE_DISTANCE = 10.0D;
    static final double MAX_GLIDE_DISTANCE = 64.0D;
    private static final double NUT_SEARCH_RANGE = 16.0D;
    private static final float FALL_GLIDE_TRIGGER_DISTANCE = 0.75F;
    private static final double FALL_GLIDE_TRIGGER_SPEED = -0.08D;
    private static final int EMERGENCY_GLIDE_REPEAT_COOLDOWN = 60;
    private static final int RECENT_GLIDE_REPEAT_COOLDOWN = 80;
    static final double CLIMB_START_DISTANCE_SQR = 4.0D;
    static final int CLIMB_APPROACH_TIMEOUT_TICKS = 120;
    static final int CLIMB_NO_PROGRESS_LIMIT = 25;
    private static final int FAILED_CLIMB_TARGET_COOLDOWN = 80;
    private static final int UNREACHABLE_NUT_TICKS = 1200;
    private static final double UNREACHABLE_NUT_RANGE = 3.0D;
    private static final int GROUND_STALL_FORCE_WANDER_TICKS = 100;
    private static final int QUIRK_1_DURATION_TICKS = 40;
    private static final int QUIRK_2_DURATION_TICKS = 30;
    private static final int MIN_QUIRK_COOLDOWN_TICKS = 260;
    private static final int MAX_QUIRK_COOLDOWN_TICKS = 420;
    private static final int QUIRK_NONE = 0;
    private static final int QUIRK_1 = 1;
    private static final int QUIRK_2 = 2;
    private static final int TEXTURE_VARIANT_REGULAR = 0;
    private static final int TEXTURE_VARIANT_BROWN = 1;
    private static final int TEXTURE_VARIANT_ALBINO = 2;
    private static final String[] TEXTURE_VARIANT_NAMES = {
            "regular",
            "brown",
            "albino"
    };
    private static final Predicate<BlockState> ACORN_BLOCK_PREDICATE = state -> state.getBlock() instanceof OuranwoodAcornBlock;
    private static final int MAX_CLIMB_SCAN_CANDIDATES = 49 * 49 * 3;
    static final int FAILED_CLIMB_SCAN_MEMORY_TICKS = 100;
    static final int MAX_CLIMB_SEARCH_COOLDOWN = 40;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation CLIMB_ANIM = RawAnimation.begin().thenLoop("climbing");
    private static final RawAnimation GLIDE_ANIM = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation PICKUP_ANIM = RawAnimation.begin().thenPlay("item_pickup");
    private static final RawAnimation SHOULDER_ANIM = RawAnimation.begin().thenLoop("shoulder");
    private static final RawAnimation SHOULDER_EAT_ANIM = RawAnimation.begin().thenPlay("shoulder_eat");
    private static final String QUIRK_CONTROLLER = "quirk_controller";
    private static final String QUIRK_1_TRIGGER = "quirk1";
    private static final String QUIRK_2_TRIGGER = "quirk2";
    private static final RawAnimation QUIRK_1_ANIM = RawAnimation.begin().thenPlay("quirk1");
    private static final RawAnimation QUIRK_2_ANIM = RawAnimation.begin().thenPlay("quirk2");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private TemptGoal temptGoal;
    int wanderCooldown;
    private int glideTicks;
    private int pickupAnimTicks;
    private int glideRecoveryTicks;
    private int glideLoopSoundCooldown;
    @Nullable
    private BlockPos glideTarget;
    @Nullable
    private Vec3 glideDirection;
    @Nullable
    private BlockPos recentEmergencyGlideTarget;
    @Nullable
    private BlockPos currentGlideLaunch;
    @Nullable
    BlockPos recentGlideLaunch;
    @Nullable
    BlockPos recentGlideTarget;
    @Nullable
    private String currentGlideReason;
    private int recentEmergencyGlideCooldown;
    int recentGlideCooldown;
    private int idleStallTicks;
    @Nullable
    BlockPos recentFailedClimbTarget;
    int recentFailedClimbCooldown;
    @Nullable
    UUID shoulderPlayerId;
    @Nullable
    Vec3 shoulderClimbStartPos;
    int climbingToShoulderTicks;
    int shoulderSneakGraceTicks;
    int shoulderInteractCooldownTicks;
    private int nextFallGlideScanTick;
    @Nullable
    private BlockPos cachedFallGlideTarget;
    private int nextBestGlideScanTick;
    @Nullable
    private BlockPos cachedBestGlideTarget;
    private int nextForcedLandingScanTick;
    private int nextNutScanTick;
    @Nullable
    ItemEntity cachedNutItem;
    @Nullable
    BlockPos cachedHarvestableAcorn;
    @Nullable
    private BlockPos unreachableNut;
    private int unreachableNutUntil;
    private int quirkCooldownTicks;
    private int lastTriggeredQuirkVariant = QUIRK_NONE;
    final SquirrelGlideTargets glideTargets = new SquirrelGlideTargets(this);
    final SquirrelClimbSearch climbSearch = new SquirrelClimbSearch(this);
    final SquirrelShoulderRide shoulderRide = new SquirrelShoulderRide(this);

    public FlyingSquirrelEntity(EntityType<? extends FlyingSquirrelEntity> entityType, Level level) {
        super(entityType, level);
        this.setPathfindingMalus(PathType.LEAVES, -2.0F);
        this.quirkCooldownTicks = this.nextQuirkCooldown();
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingSquirrelNavigation(this, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.flyingSquirrelHealth())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.flyingSquirrelMovementSpeed())
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    public static boolean canSpawn(EntityType<FlyingSquirrelEntity> entityType, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE || spawnReason == EntitySpawnReason.SPAWNER || spawnReason == EntitySpawnReason.TRIAL_SPAWNER || spawnReason == EntitySpawnReason.COMMAND) {
            return true;
        }

        return level.getLevel().dimension().equals(ELYTHIA_DIMENSION)
                && pos.getY() >= 120
                && !level.isEmptyBlock(pos)
                && level.isEmptyBlock(pos.above())
                && hasSpawnCanopy(level, pos);
    }

    private static boolean hasSpawnCanopy(ServerLevelAccessor level, BlockPos pos) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (!level.hasChunk(SectionPos.blockToSectionCoord(pos.getX() + dx), SectionPos.blockToSectionCoord(pos.getZ() + dz))) {
                    continue;
                }
                for (int dy = -2; dy <= 2; dy++) {
                    if (isCanopySupport(level.getBlockState(pos.offset(dx, dy, dz)))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected void registerGoals() {
        this.temptGoal = new TemptGoal(this, 1.05D, Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(AntarchyTags.Items.FLYING_SQUIRREL_NUTS)), false);

        this.goalSelector.addGoal(0, new ShoulderMountGoal(this));
        this.goalSelector.addGoal(1, this.temptGoal);
        this.goalSelector.addGoal(2, new FloatGoal(this));
        this.goalSelector.addGoal(3, new TamableAnimal.TamableAnimalPanicGoal(1.5D));
        this.goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.0D, 10.0F, 5.0F));
        this.goalSelector.addGoal(6, new BreedGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new FindNutGoal(this));
        this.goalSelector.addGoal(8, new ClimbGoal(this));
        this.goalSelector.addGoal(9, new AvoidEntityGoal<>(this, Player.class, 5.0F, 1.0D, 1.2D) {
            @Override
            public boolean canUse() {
                return !FlyingSquirrelEntity.this.isTame() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !FlyingSquirrelEntity.this.isTame() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(10, new ArborealRandomStrollGoal(this));
        this.goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GLIDING, false);
        builder.define(CLIMBING, false);
        builder.define(PICKING_UP_NUT, false);
        builder.define(TEXTURE_VARIANT, TEXTURE_VARIANT_REGULAR);
        builder.define(QUIRK_TICKS, 0);
        builder.define(QUIRK_VARIANT, QUIRK_NONE);
        builder.define(SHOULDER_PLAYER_DATA, Optional.empty());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<FlyingSquirrelEntity>("main_controller", 5, this::mainAnimController));
        controllers.add(new AnimationController<FlyingSquirrelEntity>(QUIRK_CONTROLLER, 0, state -> PlayState.STOP)
                .triggerableAnim(QUIRK_1_TRIGGER, QUIRK_1_ANIM)
                .triggerableAnim(QUIRK_2_TRIGGER, QUIRK_2_ANIM));
        controllers.add(new AnimationController<FlyingSquirrelEntity>("shoulder_controller", 0, this::shoulderAnimController));
    }

    private PlayState shoulderAnimController(AnimationTest<FlyingSquirrelEntity> state) {
        if (!this.isOnShoulder()) {
            state.controller().reset();
            return PlayState.STOP;
        }
        return state.setAndContinue(SHOULDER_ANIM);
    }

    private PlayState mainAnimController(AnimationTest<FlyingSquirrelEntity> state) {
        if (this.hasActiveQuirkAnimation()) {
            return PlayState.STOP;
        }

        if (this.isOnShoulder()) {
            return state.setAndContinue(SHOULDER_EAT_ANIM);
        }

        if (this.isPickingUpNut()) {
            return state.setAndContinue(PICKUP_ANIM);
        }

        if (this.isGliding()) {
            state.controller().setAnimationSpeed(1.1D);
            return state.setAndContinue(GLIDE_ANIM);
        }

        if (this.isClimbingToShoulder() || this.isClimbingTrunk()) {
            return state.setAndContinue(CLIMB_ANIM);
        }

        Vec3 motion = this.getDeltaMovement();
        double horizontalSpeed = motion.horizontalDistanceSqr();
        if (!this.isGliding() && !this.isClimbingTrunk() && motion.horizontalDistanceSqr() > 1.0E-4D) {
            float moveYaw = (float)(Mth.atan2(motion.z, motion.x) * (180.0D / Math.PI)) - 90.0F;
            this.setYRot(Mth.approachDegrees(this.getYRot(), moveYaw, 10.0F));
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();
        }
        if (horizontalSpeed > 0.001D && this.onGround() && !this.isClimbingTrunk()) {
            state.controller().setAnimationSpeed(1.35D);
            return state.setAndContinue(WALK_ANIM);
        }
        state.controller().setAnimationSpeed(1.0D);
        return state.setAndContinue(IDLE_ANIM);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt(PICKUP_ANIM_TICKS_KEY, this.pickupAnimTicks);
        output.putInt(QUIRK_TICKS_KEY, this.getQuirkTicks());
        output.putInt(QUIRK_VARIANT_KEY, this.getQuirkVariant());
        output.putInt(TEXTURE_VARIANT_KEY, this.getTextureVariant());
        if (this.glideDirection != null) {
            output.putDouble(GLIDE_DIR_X_KEY, this.glideDirection.x);
            output.putDouble(GLIDE_DIR_Y_KEY, this.glideDirection.y);
            output.putDouble(GLIDE_DIR_Z_KEY, this.glideDirection.z);
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.pickupAnimTicks = Math.max(0, input.getIntOr(PICKUP_ANIM_TICKS_KEY, 0));
        this.setPickingUpNut(this.pickupAnimTicks > 0);
        this.setQuirkTicks(Math.max(0, input.getIntOr(QUIRK_TICKS_KEY, 0)));
        this.setQuirkVariant(input.getIntOr(QUIRK_VARIANT_KEY, QUIRK_NONE));
        Optional<Integer> textureVariant = input.getInt(TEXTURE_VARIANT_KEY);
        if (textureVariant.isPresent()) {
            this.setTextureVariant(textureVariant.get());
        } else {
            this.assignRandomTextureVariant();
        }
        this.stopGliding("loaded_from_nbt");
        Optional<Double> glideX = input.read(GLIDE_DIR_X_KEY, Codec.DOUBLE);
        Optional<Double> glideY = input.read(GLIDE_DIR_Y_KEY, Codec.DOUBLE);
        Optional<Double> glideZ = input.read(GLIDE_DIR_Z_KEY, Codec.DOUBLE);
        if (glideX.isPresent() && glideY.isPresent() && glideZ.isPresent()) {
            this.glideDirection = new Vec3(glideX.get(), glideY.get(), glideZ.get());
        } else {
            this.glideDirection = null;
        }
        this.shoulderPlayerId = null;
        this.shoulderClimbStartPos = null;
        this.climbingToShoulderTicks = 0;
        this.shoulderSneakGraceTicks = 0;
        this.shoulderInteractCooldownTicks = 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.temptGoal != null && this.temptGoal.isRunning() && !this.isTame() && this.tickCount % 100 == 0) {
            this.playSound(AntarchySoundEvents.FLYING_SQUIRREL_BEG.get(), 1.0F, 1.0F);
        }
        if (this.wanderCooldown > 0) {
            this.wanderCooldown--;
        }
        if (this.glideRecoveryTicks > 0) {
            this.glideRecoveryTicks--;
        }
        if (this.recentEmergencyGlideCooldown > 0) {
            this.recentEmergencyGlideCooldown--;
            if (this.recentEmergencyGlideCooldown == 0) {
                this.recentEmergencyGlideTarget = null;
            }
        }
        if (this.recentGlideCooldown > 0) {
            this.recentGlideCooldown--;
            if (this.recentGlideCooldown == 0) {
                this.recentGlideLaunch = null;
                this.recentGlideTarget = null;
            }
        }
        if (this.recentFailedClimbCooldown > 0) {
            this.recentFailedClimbCooldown--;
            if (this.recentFailedClimbCooldown == 0) {
                this.recentFailedClimbTarget = null;
            }
        }
        if (this.shoulderSneakGraceTicks > 0) {
            this.shoulderSneakGraceTicks--;
        }
        if (this.shoulderInteractCooldownTicks > 0) {
            this.shoulderInteractCooldownTicks--;
        }
        Vec3 motion = this.getDeltaMovement();
        double horizontalSpeed = motion.horizontalDistanceSqr();

        if (!this.isGliding() && !this.isClimbingTrunk() && !this.isClimbingToShoulder() && horizontalSpeed > 1.0E-4D) {
            float moveYaw = (float)(Mth.atan2(motion.z, motion.x) * (180.0D / Math.PI)) - 90.0F;
            this.setYRot(Mth.approachDegrees(this.getYRot(), moveYaw, 10.0F));
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();
        }

        if (!this.level().isClientSide()) {
            this.tickPickupAnimation();
            this.tickQuirkAnimation();
            this.syncQuirkAnimationTrigger();
            if (this.hasActiveQuirkAnimation()) {
                this.cancelTravel();
                this.setDeltaMovement(Vec3.ZERO);
            }

            if (this.isClimbingToShoulder()) {
                Player shoulderPlayer = this.shoulderPlayerId != null
                        ? this.level().getPlayerByUUID(this.shoulderPlayerId)
                        : null;
                if (shoulderPlayer == null || !shoulderPlayer.isAlive() || shoulderPlayer.isSpectator()) {
                    this.shoulderRide.dismountShoulder();
                } else {
                    this.shoulderRide.tickClimbingToShoulder(shoulderPlayer);
                }
                this.setNoGravity(true);
                return;
            }

            if (this.isOnShoulder()) {
                Player shoulderPlayer = this.getShoulderPlayer();
                if (shoulderPlayer == null || !shoulderPlayer.isAlive() || shoulderPlayer.isSpectator()) {
                    this.shoulderRide.dismountShoulder();
                } else if (this.shoulderSneakGraceTicks <= 0 && shoulderPlayer.isShiftKeyDown()) {
                    this.shoulderRide.glideOffShoulder();
                } else {
                    Vec3 shoulderPos = this.shoulderRide.getShoulderRidePos(shoulderPlayer);
                    this.setPos(shoulderPos.x, shoulderPos.y, shoulderPos.z);
                    this.setDeltaMovement(Vec3.ZERO);
                    this.setYRot(shoulderPlayer.getYHeadRot());
                    this.setXRot(shoulderPlayer.getXRot());
                    this.yBodyRot = shoulderPlayer.getYHeadRot();
                    this.yHeadRot = shoulderPlayer.getYHeadRot();
                    this.fallDistance = 0.0F;
                }
                this.setNoGravity(true);
                return;
            }

            if (!this.isGliding()
                    && !this.onGround()
                    && !this.isInWater()
                    && !this.isClimbingTrunk()
                    && this.glideRecoveryTicks <= 0
                    && this.fallDistance > FALL_GLIDE_TRIGGER_DISTANCE
                    && this.getDeltaMovement().y < FALL_GLIDE_TRIGGER_SPEED) {
                if (this.tickCount >= this.nextFallGlideScanTick) {
                    this.nextFallGlideScanTick = this.tickCount + 10;
                    this.cachedFallGlideTarget = this.glideTargets.findFallGlideTarget();
                }
                BlockPos rescueTarget = this.cachedFallGlideTarget;
                if (rescueTarget == null) {
                    if (this.tickCount >= this.nextBestGlideScanTick) {
                        this.nextBestGlideScanTick = this.tickCount + 10;
                        this.cachedBestGlideTarget = this.glideTargets.findBestGlideTarget();
                    }
                    rescueTarget = this.cachedBestGlideTarget;
                }
                if (rescueTarget == null && this.tickCount >= this.nextForcedLandingScanTick) {
                    this.nextForcedLandingScanTick = this.tickCount + 5;
                    rescueTarget = this.glideTargets.findForcedFallLanding();
                }
                if (rescueTarget != null && this.isRecentEmergencyGlideTarget(rescueTarget)) {
                    rescueTarget = null;
                }
                if (rescueTarget != null) {
                    this.cachedFallGlideTarget = null;
                    this.cachedBestGlideTarget = null;
                    this.startGliding(rescueTarget, "emergency_fall_glide");
                }
            }

            if (this.isGliding()) {
                this.tickGliding();
                this.fallDistance = 0.0F;
            } else {
                this.glideTicks = 0;
                this.glideTarget = null;
                if (this.isClimbingTrunk()) {
                    this.fallDistance = 0.0F;
                }
            }

            this.tickIdleStallLogging(horizontalSpeed);
        }
        if (this.level().isClientSide()) {
            this.syncQuirkAnimationTrigger();
        }
        if (this.isOnShoulder() && this.level().isClientSide()) {
            Player shoulderPlayer = this.getShoulderPlayer();
            if (shoulderPlayer != null) {
                Vec3 shoulderPos = this.shoulderRide.getShoulderRidePos(shoulderPlayer);
                this.setPos(shoulderPos.x, shoulderPos.y, shoulderPos.z);
                this.setDeltaMovement(Vec3.ZERO);
                this.setYRot(shoulderPlayer.getYHeadRot());
                this.setXRot(shoulderPlayer.getXRot());
                this.yBodyRot = shoulderPlayer.getYHeadRot();
                this.yHeadRot = shoulderPlayer.getYHeadRot();
                this.fallDistance = 0.0F;
            }
        }
        this.setNoGravity(this.isGliding() || this.isClimbingTrunk() || this.isClimbingToShoulder() || this.isOnShoulder());
    }

    @Override
    public void rideTick() {
        super.rideTick();
    }

    @Override
    public boolean onClimbable() {
        return this.isClimbingTrunk();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.isClimbingTrunk() && source.is(DamageTypes.IN_WALL)) {
            return false;
        }

        if ((this.isOnShoulder() || this.isClimbingToShoulder()) && !this.level().isClientSide()) {
            this.shoulderRide.dismountShoulder();
        }

        return super.hurtServer(level, source, amount);
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (this.isTame() && this.isOwnedBy(player) && stack.isEmpty()) {
            if (!this.level().isClientSide()) {
                if (player.isShiftKeyDown()) {
                    this.handleOwnerShoulderInteract(player);
                } else {
                    this.toggleFollowState(player);
                }
            }
            return InteractionResult.SUCCESS;
        }

        if (!this.isFood(stack)) {
            return InteractionResult.PASS;
        }

        if (this.level().isClientSide()) {
            boolean canUseFood = !this.isTame() || this.isBaby() || this.canFallInLove() || this.getHealth() < this.getMaxHealth();
            return canUseFood ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }

        if (!this.isTame()) {
            this.usePlayerItem(player, hand, stack);
            if (this.random.nextInt(3) == 0) {
                this.tame(player);
                this.wanderCooldown = 0;
                this.setOrderedToSit(false);
                this.cancelTravel();
                this.setTarget(null);
                this.level().broadcastEntityEvent(this, (byte) 7);
            } else {
                this.level().broadcastEntityEvent(this, (byte) 6);
            }
            return InteractionResult.CONSUME;
        }

        if (this.isBaby()) {
            this.usePlayerItem(player, hand, stack);
            this.ageUp((int) ((float) (-this.getAge() / 20) * 0.1F), true);
            this.playSound(AntarchySoundEvents.FLYING_SQUIRREL_NUT.get(), 0.35F, 1.0F + this.random.nextFloat() * 0.2F);
            return InteractionResult.CONSUME;
        }

        if (this.canFallInLove()) {
            this.usePlayerItem(player, hand, stack);
            this.setInLove(player);
            this.playSound(AntarchySoundEvents.FLYING_SQUIRREL_NUT.get(), 0.35F, 1.0F + this.random.nextFloat() * 0.2F);
            return InteractionResult.CONSUME;
        }

        if (this.getHealth() < this.getMaxHealth()) {
            this.usePlayerItem(player, hand, stack);
            this.heal(2.0F);
            this.playSound(AntarchySoundEvents.FLYING_SQUIRREL_NUT.get(), 0.35F, 1.0F + this.random.nextFloat() * 0.2F);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    public boolean handleOwnerShoulderInteract(Player player) {
        if (!this.isTame() || !this.isOwnedBy(player)) {
            return false;
        }

        if (player.isSpectator()) {
            return true;
        }

        if (this.isOnShoulder()) {
            if (!this.level().isClientSide()) {
                this.shoulderRide.glideOffShoulder();
            }
            player.sendOverlayMessage(Component.translatable("message.antarchy.flying_squirrel.glided_off"));
            return true;
        }

        if (this.isClimbingToShoulder()) {
            this.shoulderRide.dismountShoulder();
            player.sendOverlayMessage(Component.translatable("message.antarchy.flying_squirrel.left"));
            return true;
        }

        if (this.shoulderInteractCooldownTicks > 0) {
            return true;
        }

        this.shoulderRide.startShoulderMountSequence(player);
        player.sendOverlayMessage(Component.translatable("message.antarchy.flying_squirrel.climbing"));
        return true;
    }

    private void toggleFollowState(Player player) {
        boolean shouldSit = !this.isOrderedToSit();
        this.setOrderedToSit(shouldSit);
        this.setTarget(null);
        this.cancelTravel();
        if (shouldSit) {
            this.setDeltaMovement(Vec3.ZERO);
        } else {
            this.wanderCooldown = 0;
        }
        player.sendOverlayMessage(Component.literal(shouldSit ? "Flying squirrel set to sit." : "Flying squirrel set to follow."));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(AntarchyTags.Items.FLYING_SQUIRREL_NUTS);
    }

    @Override
    public boolean canMate(Animal otherAnimal) {
        return otherAnimal instanceof FlyingSquirrelEntity
                && otherAnimal != this
                && this.isTame()
                && ((FlyingSquirrelEntity) otherAnimal).isTame()
                && this.isInLove()
                && otherAnimal.isInLove();
    }

    @Override
    @Nullable
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(this.getType().create(level, EntitySpawnReason.BREEDING) instanceof FlyingSquirrelEntity flyingSquirrel)) {
            return null;
        }
        flyingSquirrel.setTextureVariant(this.getTextureVariant());
        return flyingSquirrel;
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnGroupData) {
        SpawnGroupData finalized = super.finalizeSpawn(level, difficulty, spawnReason, spawnGroupData);
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.flyingSquirrelHealth());
        this.assignRandomTextureVariant();
        this.stopGliding("spawn_initialized");
        this.wanderCooldown = 40 + this.random.nextInt(60);
        this.glideRecoveryTicks = 0;
        this.setClimbingTrunk(false);
        this.setPickingUpNut(false);
        this.pickupAnimTicks = 0;
        return finalized;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.FLYING_SQUIRREL_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AntarchySoundEvents.FLYING_SQUIRREL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.FLYING_SQUIRREL_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.35F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        BlockSoundSet soundType = state.getSounds(this.level());
        this.playSound(soundType.stepSound().map(Holder::value).orElse(null), 0.12F, 1.15F);
    }

    public boolean isGliding() {
        return this.entityData.get(GLIDING);
    }

    public boolean isClimbingTrunk() {
        return this.entityData.get(CLIMBING);
    }

    public boolean isPickingUpNut() {
        return this.entityData.get(PICKING_UP_NUT);
    }

    public int getQuirkTicks() {
        return this.entityData.get(QUIRK_TICKS);
    }

    public String getTextureVariantName() {
        int variant = this.getTextureVariant();
        return TEXTURE_VARIANT_NAMES[Math.clamp(variant, 0, TEXTURE_VARIANT_NAMES.length - 1)];
    }

    public boolean shouldMirrorIdleAnimation() {
        return false;
    }

    public int getWanderCooldown() {
        return this.wanderCooldown;
    }

    public void setWanderCooldown(int wanderCooldown) {
        this.wanderCooldown = wanderCooldown;
    }

    public void setGliding(boolean gliding) {
        this.entityData.set(GLIDING, gliding);
    }

    public void setClimbingTrunk(boolean climbing) {
        this.entityData.set(CLIMBING, climbing);
    }

    public void setPickingUpNut(boolean pickingUpNut) {
        this.entityData.set(PICKING_UP_NUT, pickingUpNut);
    }

    private int getQuirkVariant() {
        return this.entityData.get(QUIRK_VARIANT);
    }

    private void setQuirkTicks(int ticks) {
        this.entityData.set(QUIRK_TICKS, Math.max(0, ticks));
    }

    private void setQuirkVariant(int variant) {
        this.entityData.set(QUIRK_VARIANT, Math.clamp(variant, QUIRK_NONE, QUIRK_2));
    }

    private void assignRandomTextureVariant() {
        double roll = this.random.nextDouble();
        if (roll < 0.005D) {
            this.setTextureVariant(TEXTURE_VARIANT_ALBINO);
        } else if (roll < 0.205D) {
            this.setTextureVariant(TEXTURE_VARIANT_BROWN);
        } else {
            this.setTextureVariant(TEXTURE_VARIANT_REGULAR);
        }
    }

    private int getTextureVariant() {
        return this.entityData.get(TEXTURE_VARIANT);
    }

    private void setTextureVariant(int variant) {
        this.entityData.set(TEXTURE_VARIANT, Math.clamp(variant, 0, TEXTURE_VARIANT_NAMES.length - 1));
    }

    private void tickQuirkAnimation() {
        if (this.getQuirkTicks() > 0) {
            if (this.canUseQuirkAnimation()) {
                this.setQuirkTicks(this.getQuirkTicks() - 1);
            } else {
                this.stopQuirkAnimation();
                this.quirkCooldownTicks = this.nextQuirkCooldown();
            }
            return;
        }

        if (this.getQuirkVariant() != QUIRK_NONE) {
            this.setQuirkVariant(QUIRK_NONE);
        }

        if (this.quirkCooldownTicks > 0) {
            this.quirkCooldownTicks--;
            return;
        }

        if (!this.canUseQuirkAnimation()) {
            return;
        }

        int variant = this.random.nextBoolean() ? QUIRK_1 : QUIRK_2;
        this.setQuirkVariant(variant);
        this.setQuirkTicks(variant == QUIRK_1 ? QUIRK_1_DURATION_TICKS : QUIRK_2_DURATION_TICKS);
        this.quirkCooldownTicks = this.nextQuirkCooldown();
    }

    private void stopQuirkAnimation() {
        this.setQuirkTicks(0);
        this.setQuirkVariant(QUIRK_NONE);
    }

    private void syncQuirkAnimationTrigger() {
        int quirkVariant = this.getQuirkVariant();
        if (quirkVariant != QUIRK_NONE && this.getQuirkTicks() > 0 && this.lastTriggeredQuirkVariant != quirkVariant) {
            String triggerName = quirkVariant == QUIRK_2 ? QUIRK_2_TRIGGER : QUIRK_1_TRIGGER;
            this.triggerAnim(QUIRK_CONTROLLER, triggerName);
            this.lastTriggeredQuirkVariant = quirkVariant;
            return;
        }
        if (quirkVariant == QUIRK_NONE) {
            this.lastTriggeredQuirkVariant = QUIRK_NONE;
        }
    }

    private boolean hasActiveQuirkAnimation() {
        return this.getQuirkVariant() != QUIRK_NONE && this.getQuirkTicks() > 0;
    }

    private int nextQuirkCooldown() {
        return MIN_QUIRK_COOLDOWN_TICKS + this.random.nextInt(MAX_QUIRK_COOLDOWN_TICKS - MIN_QUIRK_COOLDOWN_TICKS + 1);
    }

    private boolean canUseQuirkAnimation() {
        return this.onGround()
                && !this.isInWater()
                && !this.isOrderedToSit()
                && !this.isPickingUpNut()
                && !this.isGliding()
                && !this.isClimbingTrunk()
                && !this.isClimbingToShoulder()
                && !this.isOnShoulder()
                && this.getTarget() == null
                && this.getNavigation().isDone()
                && this.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4D;
    }

    public boolean isOnShoulder() {
        return this.entityData.get(SHOULDER_PLAYER_DATA).isPresent();
    }

    @Nullable
    Player getShoulderPlayer() {
        return this.entityData.get(SHOULDER_PLAYER_DATA)
                .map(reference -> this.level().getPlayerByUUID(reference.getUUID()))
                .orElse(null);
    }

    public boolean isClimbingToShoulder() {
        return this.climbingToShoulderTicks > 0 && this.shoulderPlayerId != null;
    }

    private void startPickupAnimation() {
        this.setPickingUpNut(true);
        this.pickupAnimTicks = PICKUP_ANIM_TICKS;
        this.cancelTravel();
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void tickPickupAnimation() {
        if (this.pickupAnimTicks <= 0) {
            return;
        }

        this.pickupAnimTicks--;
        this.cancelTravel();
        this.setDeltaMovement(Vec3.ZERO);

        if (this.pickupAnimTicks <= 0) {
            this.pickupAnimTicks = 0;
            this.setPickingUpNut(false);
        }
    }

    private void tickGlideLoopSound() {
        if (this.level().isClientSide() || !this.isGliding()) {
            return;
        }

        if (this.glideLoopSoundCooldown > 0) {
            this.glideLoopSoundCooldown--;
            return;
        }

        this.playSound(AntarchySoundEvents.FLYING_SQUIRREL_GLIDE_LOOP.get(), 0.2F, 0.92F + this.random.nextFloat() * 0.10F);
        this.glideLoopSoundCooldown = 8 + this.random.nextInt(6);
    }

    void startGliding(BlockPos targetStandPos, String reason) {
        this.currentGlideLaunch = this.blockPosition().immutable();
        this.glideTarget = targetStandPos.immutable();
        this.currentGlideReason = reason;
        this.glideTicks = 0;
        this.glideLoopSoundCooldown = 0;
        this.setGliding(true);
        this.setClimbingTrunk(false);
        this.cancelTravel();
        this.setNoGravity(true);

        Vec3 launch = Vec3.atBottomCenterOf(targetStandPos).subtract(this.position());
        Vec3 horizontal = new Vec3(launch.x, 0.0D, launch.z);

        if (horizontal.lengthSqr() > 1.0E-4D) {
            this.glideDirection = horizontal.normalize();
        } else {
            float yawRad = this.getYRot() * ((float)Math.PI / 180.0F);
            this.glideDirection = new Vec3(-Mth.sin(yawRad), 0.0D, Mth.cos(yawRad)).normalize();
        }

        this.setDeltaMovement(
                this.glideDirection.x * 0.38D,
                -0.06D,
                this.glideDirection.z * 0.38D
        );

        float targetYaw = (float)(Mth.atan2(this.glideDirection.z, this.glideDirection.x) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(targetYaw);
        this.yBodyRot = targetYaw;
        this.yHeadRot = targetYaw;

        this.needsSync = true;
    }

    void stopGliding(String reason) {
        if (this.isGliding()) {
            if (this.currentGlideLaunch != null && this.glideTarget != null) {
                this.recentGlideLaunch = this.currentGlideLaunch.immutable();
                this.recentGlideTarget = this.glideTarget.immutable();
                this.recentGlideCooldown = RECENT_GLIDE_REPEAT_COOLDOWN;
            }
            if ("emergency_fall_glide".equals(this.currentGlideReason) && this.glideTarget != null) {
                this.recentEmergencyGlideTarget = this.glideTarget.immutable();
                this.recentEmergencyGlideCooldown = EMERGENCY_GLIDE_REPEAT_COOLDOWN;
            }
        }
        this.setGliding(false);
        this.glideTarget = null;
        this.glideTicks = 0;
        this.glideDirection = null;
        this.currentGlideLaunch = null;
        this.currentGlideReason = null;
        this.glideLoopSoundCooldown = 0;
        this.glideRecoveryTicks = 16;
    }

    private void tickGliding() {
        this.tickGlideLoopSound();

        if (this.glideTarget == null || this.isInWater()) {
            this.stopGliding(
                    "hit_ground_or_collision"
                            + ", onGround=" + this.onGround()
                            + ", inWater=" + this.isInWater()
            );
            return;
        }

        if (this.onGround() && this.glideTicks > 1) {
            this.stopGliding("hit_ground_or_collision, onGround=true, inWater=false");
            return;
        }

        if (this.glideDirection == null) {
            this.stopGliding("missing_glide_direction");
            return;
        }

        if (++this.glideTicks > MAX_GLIDE_TICKS) {
            this.stopGliding("glide_timeout");
            return;
        }

        Vec3 targetCenter = Vec3.atBottomCenterOf(this.glideTarget).add(0.0D, 0.08D, 0.0D);
        Vec3 toTarget = targetCenter.subtract(this.position());

        double horizontalDistance = Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z);
        if (horizontalDistance < 0.85D && Math.abs(toTarget.y) <= 1.0D) {
            this.stopGliding("reached_glide_target");
            return;
        }

        Vec3 targetDirection = new Vec3(toTarget.x, 0.0D, toTarget.z);
        if (targetDirection.lengthSqr() > 1.0E-4D) {
            targetDirection = targetDirection.normalize();
            this.glideDirection = this.glideDirection.scale(0.92D)
                    .add(targetDirection.scale(0.08D))
                    .normalize();
        }

        Vec3 motion = this.getDeltaMovement();

        double horizontalSpeed = Math.clamp(horizontalDistance * 0.05D, 0.30D, 0.48D);
        double verticalSpeed = Math.clamp(toTarget.y * 0.04D, -0.20D, -0.02D);

        this.setDeltaMovement(
                this.glideDirection.x * horizontalSpeed,
                verticalSpeed,
                this.glideDirection.z * horizontalSpeed
        );

        this.needsSync = true;

        float targetYaw = (float)(Mth.atan2(this.glideDirection.z, this.glideDirection.x) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), targetYaw, 4.0F));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
    }

    boolean requestTravelTo(BlockPos targetPos, double speed, String purpose) {
        if (this.getNavigation() instanceof FlyingSquirrelNavigation squirrelNavigation) {
            return squirrelNavigation.requestTravelTo(targetPos, speed, purpose);
        }

        double x = targetPos.getX() + 0.5D;
        double y = targetPos.getY();
        double z = targetPos.getZ() + 0.5D;
        boolean moved = this.getNavigation().moveTo(x, y, z, speed);
        this.getNavigation().setSpeedModifier(speed);
        return moved;
    }

    void cancelTravel() {
        if (this.getNavigation() instanceof FlyingSquirrelNavigation squirrelNavigation) {
            squirrelNavigation.cancelTraversal();
            return;
        }

        this.getNavigation().stop();
    }

    private boolean isRecentEmergencyGlideTarget(BlockPos targetStandPos) {
        return this.recentEmergencyGlideTarget != null
                && this.recentEmergencyGlideCooldown > 0
                && this.recentEmergencyGlideTarget.closerThan(targetStandPos, 4.0D);
    }

    boolean isRecentGlidePath(Vec3 launchFrom, BlockPos targetStandPos) {
        if (this.recentGlideCooldown <= 0 || this.recentGlideLaunch == null || this.recentGlideTarget == null) {
            return false;
        }

        BlockPos launchPos = BlockPos.containing(launchFrom);
        return this.recentGlideLaunch.closerThan(launchPos, 4.0D)
                && this.recentGlideTarget.closerThan(targetStandPos, 4.0D);
    }

    boolean isAtStandPos(BlockPos standPos) {
        return Vec3.atBottomCenterOf(standPos).distanceToSqr(this.position()) <= 1.45D;
    }

    boolean isAtStandPos(int x, int y, int z) {
        double dx = this.getX() - (x + 0.5D);
        double dy = this.getY() - y;
        double dz = this.getZ() - (z + 0.5D);
        return dx * dx + dy * dy + dz * dz <= 1.45D;
    }

    @Nullable BlockPos findClosestHarvestableAcorn() {
        BlockPos origin = this.blockPosition();
        int minX = origin.getX() - 16;
        int minY = origin.getY() - 6;
        int minZ = origin.getZ() - 16;
        int maxX = origin.getX() + 16;
        int maxY = origin.getY() + 8;
        int maxZ = origin.getZ() + 16;
        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        SquirrelBlockReader reader = new SquirrelBlockReader(this.level());
        int bestX = 0;
        int bestY = 0;
        int bestZ = 0;
        int bestIndex = -1;
        double bestDistance = Double.MAX_VALUE;

        for (int sectionZ = minZ >> 4; sectionZ <= maxZ >> 4; sectionZ++) {
            int fromZ = Math.max(minZ, sectionZ << 4);
            int toZ = Math.min(maxZ, (sectionZ << 4) + 15);
            for (int sectionY = minY >> 4; sectionY <= maxY >> 4; sectionY++) {
                int fromY = Math.max(minY, sectionY << 4);
                int toY = Math.min(maxY, (sectionY << 4) + 15);
                for (int sectionX = minX >> 4; sectionX <= maxX >> 4; sectionX++) {
                    int fromX = Math.max(minX, sectionX << 4);
                    int toX = Math.min(maxX, (sectionX << 4) + 15);
                    if (!reader.sectionMayContain(fromX, fromY, fromZ, ACORN_BLOCK_PREDICATE)) {
                        continue;
                    }

                    for (int z = fromZ; z <= toZ; z++) {
                        for (int y = fromY; y <= toY; y++) {
                            for (int x = fromX; x <= toX; x++) {
                                if (!isHarvestableAcorn(reader.getBlockState(x, y, z)) || this.isUnreachableNut(new BlockPos(x, y, z))) {
                                    continue;
                                }

                                double dx = origin.getX() - x;
                                double dy = origin.getY() - y;
                                double dz = origin.getZ() - z;
                                double distance = dx * dx + dy * dy + dz * dz;
                                int index = ((z - minZ) * height + (y - minY)) * width + (x - minX);
                                if (distance < bestDistance || (distance == bestDistance && index < bestIndex)) {
                                    bestDistance = distance;
                                    bestIndex = index;
                                    bestX = x;
                                    bestY = y;
                                    bestZ = z;
                                }
                            }
                        }
                    }
                }
            }
        }

        return bestIndex < 0 ? null : new BlockPos(bestX, bestY, bestZ);
    }

    @Nullable ItemEntity findClosestNutItem() {
        ItemEntity bestMatch = null;
        double bestDistance = Double.MAX_VALUE;
        for (ItemEntity itemEntity : this.level().getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(NUT_SEARCH_RANGE))) {
            if (!itemEntity.isAlive() || !itemEntity.getItem().is(AntarchyTags.Items.FLYING_SQUIRREL_NUTS)
                    || this.isUnreachableNut(itemEntity.blockPosition())) {
                continue;
            }

            double distance = this.distanceToSqr(itemEntity);
            if (distance > NUT_SEARCH_RANGE * NUT_SEARCH_RANGE || distance >= bestDistance) {
                continue;
            }

            bestDistance = distance;
            bestMatch = itemEntity;
        }

        return bestMatch;
    }

    @Nullable BlockPos findAcornHarvestStandPos(BlockPos acornPos) {
        BlockPos bestPos = null;
        double bestScore = Double.MAX_VALUE;
        Vec3 acornCenter = Vec3.atCenterOf(acornPos);
        SquirrelBlockReader reader = new SquirrelBlockReader(this.level());

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -3; dy <= 3; dy++) {
                    BlockPos standPos = acornPos.offset(dx, dy, dz);
                    double distanceToAcorn = Vec3.atBottomCenterOf(standPos).distanceToSqr(acornCenter);
                    if (distanceToAcorn > 9.0D || !(distanceToAcorn - 1.0D < bestScore)) {
                        continue;
                    }

                    if (!isOpenStandPos(reader, standPos.getX(), standPos.getY(), standPos.getZ())) {
                        continue;
                    }

                    double score = distanceToAcorn;
                    if (isAdjacentToLog(reader, standPos.getX(), standPos.getY(), standPos.getZ())) {
                        score -= 1.0D;
                    }
                    if (score < bestScore) {
                        bestScore = score;
                        bestPos = standPos.immutable();
                    }
                }
            }
        }

        return bestPos;
    }

    public void collectNut(ItemEntity itemEntity) {
        ItemStack itemStack = itemEntity.getItem().copy();
        if (itemStack.isEmpty()) {
            itemEntity.discard();
            return;
        }

        this.startPickupAnimation();

        ItemStack particleStack = itemStack.copy();
        particleStack.setCount(1);
        itemStack.shrink(1);
        if (itemStack.isEmpty()) {
            itemEntity.discard();
        } else {
            itemEntity.setItem(itemStack);
        }
        this.wanderCooldown = 30 + this.random.nextInt(80);
        this.playSound(AntarchySoundEvents.FLYING_SQUIRREL_NUT.get(), 0.35F, 0.95F + this.random.nextFloat() * 0.2F);

        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(particleStack)),
                    this.getX(),
                    this.getEyeY() - 0.15D,
                    this.getZ(),
                    6,
                    0.18D,
                    0.08D,
                    0.18D,
                    0.01D
            );
        }
    }

    boolean harvestAcorn(BlockPos acornPos) {
        if (!(this.level() instanceof ServerLevel griefLevel) || !griefLevel.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return false;
        }

        BlockState state = this.level().getBlockState(acornPos);
        if (!isHarvestableAcorn(state)) {
            return false;
        }

        BlockSoundSet soundType = state.getSounds(this.level());
        boolean destroyed = this.level().destroyBlock(acornPos, true, this);
        if (destroyed) {
            this.wanderCooldown = 10 + this.random.nextInt(15);
            this.playSound(soundType.breakSound().map(Holder::value).orElse(null), 0.25F, 1.1F);
        }
        return destroyed;
    }

    static boolean hasNearbyCanopy(BlockGetter level, BlockPos pos) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -2; dy <= 2; dy++) {
                    if (isCanopySupport(level.getBlockState(pos.offset(dx, dy, dz)))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isCanopySupport(BlockState state) {
        return state.getBlock() instanceof OuranwoodLeavesBlock || state.is(BlockTags.LOGS);
    }

    static boolean isStandableSurface(BlockState state) {
        return (state.isSolid() && !state.is(Blocks.COBWEB) && !state.is(Blocks.BAMBOO_SAPLING)) || isCanopySupport(state);
    }

    static boolean isClimbPassable(BlockState state) {
        return state.isAir() || state.is(BlockTags.LEAVES);
    }

    static boolean isOpenStandPos(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).isAir()
                && level.getBlockState(pos.above()).isAir()
                && isStandableSurface(level.getBlockState(pos.below()));
    }

    static boolean isOpenAir(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).isAir()
                && level.getBlockState(pos.above()).isAir();
    }

    static boolean isOpenClimbPos(BlockGetter level, BlockPos pos) {
        return isClimbPassable(level.getBlockState(pos))
                && isClimbPassable(level.getBlockState(pos.above()));
    }

    static boolean hasNearbyCanopy(SquirrelBlockReader reader, int x, int y, int z) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -2; dy <= 2; dy++) {
                    if (isCanopySupport(reader.getBlockState(x + dx, y + dy, z + dz))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    static boolean isOpenStandPos(SquirrelBlockReader reader, int x, int y, int z) {
        return isStandableSurface(reader.getBlockState(x, y - 1, z))
                && reader.isAir(x, y, z)
                && reader.isAir(x, y + 1, z);
    }

    static boolean isOpenAir(SquirrelBlockReader reader, int x, int y, int z) {
        return reader.isAir(x, y, z)
                && reader.isAir(x, y + 1, z);
    }

    static boolean isOpenClimbPos(SquirrelBlockReader reader, int x, int y, int z) {
        return isClimbPassable(reader.getBlockState(x, y, z))
                && isClimbPassable(reader.getBlockState(x, y + 1, z));
    }

    static boolean isAdjacentToLog(SquirrelBlockReader reader, int x, int y, int z) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int sx = x + direction.getStepX();
            int sz = z + direction.getStepZ();
            if (reader.getBlockState(sx, y, sz).is(BlockTags.LOGS)
                    || reader.getBlockState(sx, y + 1, sz).is(BlockTags.LOGS)) {
                return true;
            }
        }
        return false;
    }

    static boolean isHarvestableAcorn(BlockState state) {
        return state.getBlock() instanceof OuranwoodAcornBlock
                && state.hasProperty(OuranwoodAcornBlock.HANGING)
                && state.getValue(OuranwoodAcornBlock.HANGING);
    }

    static boolean isGroundEscapeSurface(BlockState state) {
        return state.is(BlockTags.DIRT)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.MOSS_CARPET);
    }

    private void tickIdleStallLogging(double horizontalSpeed) {
        if (this.isOrderedToSit() || this.isGliding() || this.isClimbingTrunk() || this.isClimbingToShoulder() || this.isPickingUpNut() || this.isOnShoulder()) {
            this.idleStallTicks = 0;
            return;
        }

        boolean mostlyStill = horizontalSpeed < 1.0E-4D && Math.abs(this.getDeltaMovement().y) < 0.02D;
        if (!this.onGround() || !mostlyStill || !this.getNavigation().isDone()) {
            this.idleStallTicks = 0;
            return;
        }

        this.idleStallTicks++;

        if (this.idleStallTicks == GROUND_STALL_FORCE_WANDER_TICKS) {
            this.forceGroundStallWander();
        }
    }

    private void forceGroundStallWander() {
        BlockPos origin = this.blockPosition();
        for (int attempt = 0; attempt < 16; attempt++) {
            int dx = this.random.nextIntBetweenInclusive(-8, 8);
            int dz = this.random.nextIntBetweenInclusive(-8, 8);
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos candidate = origin.offset(dx, dy, dz);
                if (isOpenStandPos(this.level(), candidate)) {
                    this.wanderCooldown = 0;
                    this.requestTravelTo(candidate, 1.0D, "stall_recovery");
                    this.idleStallTicks = 0;
                    return;
                }
            }
        }
        BlockPos glideTarget = this.glideTargets.findBestGlideTarget();
        if (glideTarget == null) {
            glideTarget = this.glideTargets.findFallGlideTarget();
        }
        if (glideTarget != null && !this.isRecentEmergencyGlideTarget(glideTarget)) {
            this.startGliding(glideTarget, "stall_recovery_glide");
            this.idleStallTicks = 0;
            return;
        }
        BlockPos edge = this.findNearestEdge();
        if (edge != null) {
            this.setDeltaMovement(
                    (edge.getX() + 0.5D - this.getX()) * 0.15D,
                    0.12D,
                    (edge.getZ() + 0.5D - this.getZ()) * 0.15D
            );
            this.needsSync = true;
            this.idleStallTicks = 0;
            return;
        }
        this.idleStallTicks = GROUND_STALL_FORCE_WANDER_TICKS - 40;
    }

    @Nullable
    private BlockPos findNearestEdge() {
        BlockPos origin = this.blockPosition();
        for (int r = 1; r <= 5; r++) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos candidate = origin.relative(dir, r);
                if (this.level().getBlockState(candidate).isAir()
                        && this.level().getBlockState(candidate.below()).isAir()) {
                    return candidate.immutable();
                }
            }
        }
        return null;
    }

    void rememberUnreachableNut(BlockPos pos) {
        this.unreachableNut = pos.immutable();
        this.unreachableNutUntil = this.tickCount + UNREACHABLE_NUT_TICKS;
        this.nextNutScanTick = 0;
    }

    private boolean isUnreachableNut(BlockPos pos) {
        return this.unreachableNut != null
                && this.tickCount < this.unreachableNutUntil
                && this.unreachableNut.closerThan(pos, UNREACHABLE_NUT_RANGE);
    }

    void refreshNutCache() {
        if (this.tickCount < this.nextNutScanTick) {
            return;
        }
        this.nextNutScanTick = this.tickCount + 30;
        this.cachedNutItem = this.findClosestNutItem();
        this.cachedHarvestableAcorn = this.cachedNutItem == null ? this.findClosestHarvestableAcorn() : null;
    }

    double scoreGlideTarget(BlockPos standPos) {
        return this.scoreGlideTargetFrom(this.position(), standPos);
    }

    double scoreGlideTargetFrom(Vec3 from, BlockPos standPos) {
        return scoreGlideTargetFrom(from, standPos.getX(), standPos.getY(), standPos.getZ());
    }

    static double scoreGlideTargetFrom(Vec3 from, int x, int y, int z) {
        double dx = x + 0.5D - from.x;
        double dz = z + 0.5D - from.z;
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        double verticalDrop = from.y - y;

        if (horizontalDistance < MIN_GLIDE_DISTANCE || horizontalDistance > MAX_GLIDE_DISTANCE) {
            return Double.NEGATIVE_INFINITY;
        }

        if (verticalDrop <= MIN_GLIDE_DISTANCE || verticalDrop > 32.0D) {
            return Double.NEGATIVE_INFINITY;
        }

        return horizontalDistance * 1.5D + verticalDrop * 2.0D;
    }

    boolean isIdleFarFromPlayers() {
        return !this.isTame() && this.getNoActionTime() >= 100;
    }

    private double getClimbBias() {
        if (!this.onGround()) {
            return 0.0D;
        }

        BlockState groundState = this.level().getBlockState(this.blockPosition().below());
        if (!isGroundEscapeSurface(groundState)) {
            return 0.0D;
        }

        if (this.getY() >= 240.0D) {
            return 0.0D;
        }

        double yBias = Mth.clampedMap(this.getY(), 120.0D, 220.0D, 1.0D, 0.0D);
        return Math.min(1.0D, yBias + 0.20D);
    }

    boolean shouldFavorClimbingFromGround() {
        return this.getClimbBias() > 0.08D;
    }

    void rememberFailedClimbTarget(BlockPos topStandPos) {
        this.recentFailedClimbTarget = topStandPos.immutable();
        this.recentFailedClimbCooldown = FAILED_CLIMB_TARGET_COOLDOWN;
    }

    static final class ClimbScanBuffers {
        final int[] order = new int[MAX_CLIMB_SCAN_CANDIDATES];
        final double[] walkDistances = new double[MAX_CLIMB_SCAN_CANDIDATES];
        final double[] upperBounds = new double[MAX_CLIMB_SCAN_CANDIDATES];
    }

    static final class ClimbTarget {
        final BlockPos baseStandPos;
        final BlockPos topStandPos;
        @Nullable
        final Direction preferredAttachDirection;

        ClimbTarget(BlockPos baseStandPos, BlockPos topStandPos, @Nullable Direction preferredAttachDirection) {
            this.baseStandPos = baseStandPos;
            this.topStandPos = topStandPos;
            this.preferredAttachDirection = preferredAttachDirection;
        }
    }

    @Override
    public boolean isPushable() {
        return !this.isOnShoulder() && super.isPushable();
    }

    @Override
    public void push(Entity entity) {
        if (!this.isOnShoulder()) {
            super.push(entity);
        }
    }
}
