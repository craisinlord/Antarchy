package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.advancement.AntarchyAdvancements;
import com.craisinlord.antarchy.content.entity.mole.MoleDrop;
import com.craisinlord.antarchy.content.entity.mole.MoleFling;
import com.craisinlord.antarchy.content.entity.mole.MoleLane;
import com.craisinlord.antarchy.content.entity.mole.MoleRoll;
import com.craisinlord.antarchy.content.entity.mole.MoleTrickle;
import com.craisinlord.antarchy.content.entity.mole.MoleTunnel;
import com.craisinlord.antarchy.content.entity.mole.PupMoves;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.util.ArrayList;
import java.util.Comparator;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class MolevoreEntity extends Monster implements GeoEntity {
    private static final ResourceKey<Biome> MOLEWORM_CAVES = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("moleworm_caves")
    );
    private static final ResourceKey<Biome> CAVARYN_MOLEWORM_CAVES = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("cavaryn_moleworm_caves")
    );
    private static final EntityDataAccessor<Integer> ACTION_STATE = SynchedEntityData.defineId(MolevoreEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SUBMERGED = SynchedEntityData.defineId(MolevoreEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ACTION_SERIAL = SynchedEntityData.defineId(MolevoreEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Vector3fc> LANE_FROM = SynchedEntityData.defineId(MolevoreEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> LANE_FORWARD = SynchedEntityData.defineId(MolevoreEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> LANE_LENGTH = SynchedEntityData.defineId(MolevoreEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> BRAKING = SynchedEntityData.defineId(MolevoreEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CALM = SynchedEntityData.defineId(MolevoreEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int ACTION_NONE = 0;
    private static final int ACTION_DIG_UP = 1;
    private static final int ACTION_CLAW_SWIPE = 2;
    private static final int ACTION_SPIN_CHARGE = 3;
    private static final int ACTION_HURT = 4;
    private static final int ACTION_DEATH = 5;
    private static final int ACTION_IDLE_DIG = 6;
    private static final int ACTION_DIG_DOWN = 7;
    private static final int ACTION_TUNNEL_DIG = 8;
    private static final int ACTION_BURIED = 9;
    private static final int ACTION_WALL_DRILL = 10;
    private static final int ACTION_CEILING_DROP = 11;
    private static final int ACTION_SURFACE = 12;
    private static final int ACTION_DIRT_FLING = 13;
    private static final int ACTION_HIRED_DIG = 14;

    private static final int DIG_UP_TICKS = 60;
    private static final int DIG_UP_SUBMERGED_TICKS = 10;
    private static final int SURFACE_TICKS = 35;
    private static final int SURFACE_SUBMERGED_TICKS = 6;
    private static final int DIG_DOWN_TICKS = 50;
    private static final int DIG_DOWN_SUBMERGE_TICK = 37;
    private static final int SWIPE_TICKS = 31;
    private static final int SWIPE_COMMIT_TICK = 12;
    private static final int SWIPE_FIRST_HIT_TICK = 18;
    private static final int SWIPE_SECOND_HIT_TICK = 25;
    private static final float SWIPE_SECOND_HIT_MULTIPLIER = 0.6F;
    private static final int SWIPE_COOLDOWN_TICKS = 20;
    private static final int HIRED_DIG_TICKS = 21;
    private static final int HIRED_FIRST_DIG_TICK = 12;
    private static final int HIRED_SECOND_DIG_TICK = 17;
    private static final int HIRED_PATIENCE_TICKS = 140;
    private static final float HIRED_FACING_DEGREES = 5.0F;
    private static final double HIRED_DIG_ANIMATION_SPEED = 1.5D;
    private static final Identifier CAN_YOU_DIG_IT = Antarchy.id("can_you_dig_it");
    private static final int SPIN_LOCK_TICK = 7;
    private static final int SPIN_LAUNCH_TICK = 19;
    private static final int SPIN_COOLDOWN_TICKS = 42;
    private static final int SPIN_RETRY_TICKS = 20;
    private static final int DRILL_COOLDOWN_TICKS = 120;
    private static final int FLOOR_WANTED_TICKS = 40;
    private static final int LIFT_TICKS = 3;
    private static final int BURIED_MIN_TICKS = 20;
    private static final int BURIED_EXTRA_TICKS = 20;
    private static final int BURIED_RETRY_TICKS = 10;
    private static final int BURIED_MAX_TRIES = 4;
    private static final int MAX_WALL_PASSES = 2;
    private static final int FLING_NO_PATH_TICKS = 60;
    private static final int FLING_COOLDOWN_TICKS = 64;
    private static final int CLODS_PER_LOAD = 3;
    private static final int FLING_CHECK_TICKS = 5;
    private static final int STANDOFF_REPATH_TICKS = 20;
    private static final int STANDOFF_FORGET_TICKS = 60;
    private static final int STANDOFF_PATH_TRIES = 3;
    private static final int STANDOFF_SPOT_TRIES = 16;
    private static final int HUNT_MEMORY_TICKS = 200;
    private static final int HURT_TICKS = 10;
    private static final int FLINCH_LOCKOUT_TICKS = 40;
    private static final int DEATH_TICKS = 44;
    private static final int NO_PATH_RESPONSE_TICKS = 100;
    private static final int TUNNEL_RETRY_NO_PATH_TICKS = 70;
    private static final int BURROW_COOLDOWN_TICKS = 300;
    private static final int BURROW_RETRY_TICKS = 100;
    private static final int BURROW_SEARCH_ATTEMPTS = 16;
    private static final int ANIMATION_TRANSITION_TICKS = 4;

    private static final float TRACKING_TURN_DEGREES = 12.0F;
    private static final float SPIN_ALIGN_TURN_DEGREES = 36.0F;
    private static final double SWIPE_MAX_TARGET_ABOVE = 2.4D;
    private static final double SWIPE_MAX_TARGET_BELOW = 2.0D;
    private static final double SPIN_MAX_TARGET_ELEVATION = 2.0D;
    private static final double BURROW_MIN_TARGET_DISTANCE = 5.0D;
    private static final double BURROW_EMERGE_MIN_RADIUS = 3.0D;
    private static final double BURROW_EMERGE_RADIUS_RANGE = 5.0D;
    private static final double IDLE_DIG_PLAYER_RANGE = 24.0D;
    private static final double CHASE_WALK_ANIMATION_SPEED = 1.6D;

    private static final double CHASE_SPEED = 1.05D;
    private static final double WANDER_SPEED = 0.8D;
    private static final double ROLL_LIFT = 0.5D;
    private static final double LANE_HIT_HALF_WIDTH = 0.98D;
    private static final double LANE_HIT_HEIGHT = 2.2D;
    private static final double LANE_HIT_BACK = 1.5D;
    private static final double BRAKE_DAMPING = 0.65D;
    private static final double DRILL_PREY_RANGE = 32.0D;
    private static final double SWIPE_RANGE = 3.6D;
    private static final double DROP_CHANCE = 0.65D;
    private static final double SURFACE_ANIMATION_SPEED = 1.7D;
    private static final double FLING_SIDESTEP = 2.3D;
    private static final double[] STANDOFF_RADII = {6.0D, 8.0D, 10.0D};
    private static final double FLING_SCATTER = 0.035D;
    private static final float FLING_DAMAGE_MULTIPLIER = 0.3F;
    private static final double SPIN_RANGE_MIN = 4.0D;
    private static final double SPIN_RANGE_MAX = 18.0D;

    private static final String SURFACE_X_KEY = "SurfaceX";
    private static final String SURFACE_Y_KEY = "SurfaceY";
    private static final String SURFACE_Z_KEY = "SurfaceZ";

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation DEATH_ANIM = RawAnimation.begin().thenPlay("death");
    private static final RawAnimation HURT_ANIM = RawAnimation.begin().thenPlay("hurt");
    private static final RawAnimation DIG_UP_ANIM = RawAnimation.begin().thenPlay("digging up");
    private static final RawAnimation DIG_DOWN_ANIM = RawAnimation.begin().thenPlay("digging down");
    private static final RawAnimation CLAW_SWIPE_ANIM = RawAnimation.begin().thenPlay("claw swiping");
    private static final RawAnimation SPINNING_ANIM = RawAnimation.begin().thenPlay("spinning");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> actionHitEntities = new HashSet<>();

    private int actionTicks;
    private int animatedActionSerial;
    private int attackCooldown;
    private int idleDigCooldown;
    private int spinCooldown;
    private int floorWantedTicks;
    private int flingCooldown;
    private boolean standsReady;
    private boolean droppedLast;
    private int flinchLockout;
    private int noPathTicks;
    private int burrowCooldown;
    private int pacifiedTicks;
    private int swipeHitsApplied;
    private float committedYaw;
    private Vec3 spinDirection = Vec3.ZERO;
    private final MoleRoll roll = new MoleRoll();
    private int actionAge;
    private int brakeAge;
    private int turnTicksLeft;
    private int wallPasses;
    private int buriedTries;
    @Nullable
    private MoleLane lane;
    @Nullable
    private MoleTrickle trickle;
    @Nullable
    private MoleLane nextLane;
    @Nullable
    private MoleDrop drop;
    @Nullable
    private MoleDrop nextDrop;
    @Nullable
    private Vec3 flingSpot;
    private final List<MoleFling> thrownDirt = new ArrayList<>();
    @Nullable
    private LivingEntity prey;
    @Nullable
    private Vec3 surfaceSpot;
    private Vec3 tunnelDirection = Vec3.ZERO;
    @Nullable
    private MoleTunnel hiredTunnel;
    @Nullable
    private ServerPlayer hiredBy;
    private int hiredWalkTicks;
    private int standoffForgetTick;
    private Vec3 noStandoffFrom = Vec3.ZERO;
    private Vec3 noStandoffTo = Vec3.ZERO;
    @Nullable
    private ClipClockController<MolevoreEntity> clip;
    @Nullable
    private Vec3 burrowEmergeSpot;
    private int nextChaseRepathTick;
    @Nullable
    private Vec3 lastChaseTargetPos;

    public MolevoreEntity(EntityType<? extends MolevoreEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 20;
        this.idleDigCooldown = 100;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.molevoreHealth())
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.molevoreAttackDamage())
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65D)
                .add(Attributes.FOLLOW_RANGE, 28.0D);
    }

    public static boolean canSpawn(EntityType<MolevoreEntity> entityType, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        return hasSpawnPocket(level, pos);
    }

    private static boolean hasSpawnPocket(LevelAccessor level, BlockPos pos) {
        if (!level.getBiome(pos).is(MOLEWORM_CAVES) && !level.getBiome(pos).is(CAVARYN_MOLEWORM_CAVES)) {
            return false;
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos airPos = pos.offset(dx, 0, dz);
                if (!level.getBlockState(airPos).isAir() || !level.getBlockState(airPos.above()).isAir()) {
                    return false;
                }
            }
        }

        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION_STATE, ACTION_NONE);
        builder.define(SUBMERGED, false);
        builder.define(ACTION_SERIAL, 0);
        builder.define(LANE_FROM, new Vector3f());
        builder.define(LANE_FORWARD, new Vector3f());
        builder.define(LANE_LENGTH, 0.0F);
        builder.define(BRAKING, false);
        builder.define(CALM, false);
    }

    @Override
    public void onSyncedDataUpdated(List<SynchedEntityData.DataValue<?>> changes) {
        super.onSyncedDataUpdated(changes);
        if (this.level().isClientSide() && this.actionAge == 0 && (this.isNoseDown() || this.getActionState() == ACTION_WALL_DRILL)) {
            this.followLaneOnClient();
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION_SERIAL.equals(key)) {
            this.actionAge = 0;
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(3, new TruffleLureGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, WANDER_SPEED) {
            @Override
            public boolean canUse() {
                return MolevoreEntity.this.canStroll() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return MolevoreEntity.this.canStroll() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (target, serverLevel) -> !MoleTruffles.lures(target)).setUnseenMemoryTicks(HUNT_MEMORY_TICKS));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        this.clip = new ClipClockController<>("main_controller", ANIMATION_TRANSITION_TICKS, this::mainAnimController);
        this.clip.retime(this::rollingClipTick);
        controllers.add(this.clip);
    }

    public double swipeTick() {
        return this.clip == null || !this.isClawSwinging() ? ClipClockController.NOT_PLAYING : this.clip.clipTick();
    }

    private double rollingClipTick(float partialTick) {
        return switch (this.getActionState()) {
            case ACTION_SPIN_CHARGE -> this.roll.clipTick(Math.max(0.0D, this.actionAge + partialTick - ANIMATION_TRANSITION_TICKS), SPIN_LAUNCH_TICK - ANIMATION_TRANSITION_TICKS, this.isBraking());
            case ACTION_WALL_DRILL, ACTION_CEILING_DROP -> this.roll.clipTick(this.actionAge + partialTick, 0.0D, this.isBraking());
            default -> ClipClockController.NOT_PLAYING;
        };
    }

    private PlayState mainAnimController(AnimationTest<MolevoreEntity> state) {
        int action = this.getActionState();
        int actionSerial = this.entityData.get(ACTION_SERIAL);
        if (actionSerial != this.animatedActionSerial) {
            this.animatedActionSerial = actionSerial;
            this.roll.reset();
            state.controller().reset();
        }
        int transitionTicks = startsHidden(action) ? 0 : ANIMATION_TRANSITION_TICKS;
        if (state.controller().getTransitionTicks() != transitionTicks) {
            state.controller().setTransitionTicks(transitionTicks);
            return state.controller().getCurrentRawAnimation() == null ? PlayState.STOP : PlayState.CONTINUE;
        }
        state.controller().setAnimationSpeed(action == ACTION_SURFACE ? SURFACE_ANIMATION_SPEED
                : action == ACTION_HIRED_DIG ? HIRED_DIG_ANIMATION_SPEED
                : action == ACTION_NONE && state.isMoving() && this.isAggressive() ? CHASE_WALK_ANIMATION_SPEED : 1.0D);
        return switch (action) {
            case ACTION_DIG_UP, ACTION_SURFACE -> state.setAndContinue(DIG_UP_ANIM);
            case ACTION_DIG_DOWN -> state.setAndContinue(DIG_DOWN_ANIM);
            case ACTION_CLAW_SWIPE, ACTION_DIRT_FLING, ACTION_IDLE_DIG, ACTION_TUNNEL_DIG, ACTION_HIRED_DIG -> state.setAndContinue(CLAW_SWIPE_ANIM);
            case ACTION_SPIN_CHARGE, ACTION_WALL_DRILL, ACTION_CEILING_DROP, ACTION_BURIED -> state.setAndContinue(SPINNING_ANIM);
            case ACTION_HURT -> state.setAndContinue(HURT_ANIM);
            case ACTION_DEATH -> state.setAndContinue(DEATH_ANIM);
            default -> state.setAndContinue(state.isMoving() ? WALK_ANIM : IDLE_ANIM);
        };
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnGroupData) {
        SpawnGroupData finalized = super.finalizeSpawn(level, difficulty, spawnReason, spawnGroupData);
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.molevoreHealth());
        if (spawnReason != EntitySpawnReason.SPAWN_ITEM_USE) {
            this.startDigUp();
        }
        return finalized;
    }

    @Override
    public void tick() {
        this.noPhysics = this.isOffTheGround();
        super.tick();
        this.actionAge++;

        if (this.level().isClientSide()) {
            this.followLaneOnClient();
            if (this.isBodyLockedToYaw()) {
                this.yBodyRot = Mth.approachDegrees(this.yBodyRot, this.getYRot(), SPIN_ALIGN_TURN_DEGREES);
            }
            return;
        }

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }
        if (this.spinCooldown > 0) {
            this.spinCooldown--;
        }
        if (this.floorWantedTicks > 0) {
            this.floorWantedTicks--;
        }
        if (this.flingCooldown > 0) {
            this.flingCooldown--;
        }
        this.tickThrownDirt();
        if (this.idleDigCooldown > 0) {
            this.idleDigCooldown--;
        }
        if (this.flinchLockout > 0) {
            this.flinchLockout--;
        }
        if (this.burrowCooldown > 0) {
            this.burrowCooldown--;
        }
        if (this.pacifiedTicks > 0) {
            this.pacifiedTicks--;
            MoleTruffles.tickCalm(this);
        }
        this.entityData.set(CALM, this.pacifiedTicks > 0);
        if (this.hiredTunnel != null && this.pacifiedTicks <= 0) {
            this.stopHiredTunnel();
        }

        if (this.getActionState() == ACTION_DEATH) {
            return;
        }

        switch (this.getActionState()) {
            case ACTION_DIG_UP, ACTION_SURFACE -> this.tickDigUp();
            case ACTION_DIG_DOWN -> this.tickDigDown();
            case ACTION_TUNNEL_DIG -> this.tickTunnelDig();
            case ACTION_CLAW_SWIPE, ACTION_DIRT_FLING -> this.tickClawSwipe();
            case ACTION_CEILING_DROP -> this.tickCeilingDrop();
            case ACTION_SPIN_CHARGE -> this.tickSpinCharge();
            case ACTION_BURIED -> this.tickBuried();
            case ACTION_WALL_DRILL -> this.tickLane();
            case ACTION_HURT -> this.tickHurtAnimation();
            case ACTION_IDLE_DIG -> this.tickIdleDig();
            case ACTION_HIRED_DIG -> this.tickHiredDig();
            default -> {
                if (this.hiredTunnel != null) {
                    this.tickHiredWalk();
                } else {
                    this.tickCombat();
                }
            }
        }
    }

    @Override
    public boolean hasLineOfSight(Entity entity) {
        Vec3 start = new Vec3(this.getX(), this.getEyeY(), this.getZ());
        Vec3 end = new Vec3(entity.getX(), entity.getEyeY(), entity.getZ());
        Vec3 delta = end.subtract(start);
        double distance = delta.length();
        if (distance < 1.0E-6D) {
            return true;
        }
        int steps = Math.max(1, Mth.ceil(distance / 0.5D));
        Vec3 step = delta.scale(1.0D / steps);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int lastX = Integer.MIN_VALUE;
        int lastY = Integer.MIN_VALUE;
        int lastZ = Integer.MIN_VALUE;

        for (int i = 0; i <= steps; i++) {
            Vec3 sample = start.add(step.scale(i));
            int bx = Mth.floor(sample.x);
            int by = Mth.floor(sample.y);
            int bz = Mth.floor(sample.z);
            if (bx == lastX && by == lastY && bz == lastZ) {
                continue;
            }
            lastX = bx;
            lastY = by;
            lastZ = bz;
            cursor.set(bx, by, bz);

            BlockState state = this.level().getBlockState(cursor);
            if (state.isAir()
                    || state.is(AntarchyTags.Blocks.MOLEVORE_SEE_THROUGH_BLOCKS)
                    || state.getCollisionShape(this.level(), cursor).isEmpty()) {
                continue;
            }

            return false;
        }

        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.isInvulnerableTo(level, source)) {
            return false;
        }

        boolean hurt = super.hurtServer(level, source, amount);
        if (!hurt || this.level().isClientSide()) {
            return hurt;
        }

        if (source.getEntity() instanceof LivingEntity) {
            this.pacifiedTicks = 0;
        }

        if (!this.isDeadOrDying()
                && this.getActionState() == ACTION_NONE
                && source.getEntity() != null
                && this.flinchLockout <= 0) {
            this.setActionState(ACTION_HURT);
            this.actionTicks = HURT_TICKS;
            this.flinchLockout = FLINCH_LOCKOUT_TICKS;
        }

        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return this.pacifiedTicks <= 0 && super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return super.isInvulnerableTo(level, source)
                || (this.isSubmerged() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
    }

    @Override
    public boolean isPickable() {
        return !this.isSubmerged() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !this.isSubmerged() && super.isPushable();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return this.pacifiedTicks <= 0 && target instanceof Player player && !player.isCreative() && !player.isSpectator() && super.canAttack(target);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(this.pacifiedTicks > 0 ? null : target);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isDeadOrDying()) {
            return super.mobInteract(player, hand);
        }
        if (!MoleTruffles.isTruffle(player.getItemInHand(hand))) {
            if (hand != InteractionHand.MAIN_HAND || !this.entityData.get(CALM) || MoleTruffles.isTruffle(player.getOffhandItem())) {
                return super.mobInteract(player, hand);
            }
            if (player instanceof ServerPlayer serverPlayer) {
                this.takeOrder(serverPlayer);
            }
            return InteractionResult.SUCCESS;
        }
        if (this.level().isClientSide()) {
            return InteractionResult.CONSUME;
        }
        if (this.getActionState() != ACTION_NONE && this.getActionState() != ACTION_HIRED_DIG) {
            return InteractionResult.CONSUME;
        }
        this.setAggressive(false);
        this.pacifiedTicks = MoleTruffles.feed(this, player, hand, this.pacifiedTicks);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt(MoleTruffles.PACIFIED_KEY, this.pacifiedTicks);
        if (this.surfaceSpot != null) {
            output.putDouble(SURFACE_X_KEY, this.surfaceSpot.x);
            output.putDouble(SURFACE_Y_KEY, this.surfaceSpot.y);
            output.putDouble(SURFACE_Z_KEY, this.surfaceSpot.z);
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.pacifiedTicks = input.getIntOr(MoleTruffles.PACIFIED_KEY, 0);
        double surfaceX = input.getDoubleOr(SURFACE_X_KEY, Double.NaN);
        if (!Double.isNaN(surfaceX)) {
            this.setPos(surfaceX, input.getDoubleOr(SURFACE_Y_KEY, this.getY()), input.getDoubleOr(SURFACE_Z_KEY, this.getZ()));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        int action = this.getActionState();
        return action == ACTION_DIG_UP || action == ACTION_SURFACE || action == ACTION_DIG_DOWN ? null : AntarchySoundEvents.MOLEVORE_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AntarchySoundEvents.MOLEVORE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.MOLEVORE_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 0.18F, 0.9F);
    }

    @Override
    protected float getSoundVolume() {
        return 0.9F;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getBlockState(pos.below()).is(AntarchyTags.Blocks.MOLEVORE_SEE_THROUGH_BLOCKS)
                ? 8.0F
                : super.getWalkTargetValue(pos, level);
    }

    @Override
    public float maxUpStep() {
        return 1.0F;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (!this.level().isClientSide() && this.isOffTheGround()) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        super.travel(travelVector);
    }

    @Override
    public boolean shouldRender(double x, double y, double z) {
        return this.getActionState() != ACTION_BURIED && super.shouldRender(x, y, z);
    }

    @Override
    public void remove(RemovalReason reason) {
        this.clearTrickle();
        super.remove(reason);
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide() && this.getActionState() != ACTION_DEATH) {
            this.endLane();
            this.setActionState(ACTION_DEATH);
            this.actionTicks = DEATH_TICKS;
            this.attackCooldown = 0;
            this.getNavigation().stop();
            this.setDeltaMovement(Vec3.ZERO);
        }
        super.die(damageSource);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime == 1 && !this.level().isClientSide()) {
            this.setActionState(ACTION_DEATH);
            this.setSubmerged(false);
        }
        if (this.deathTime >= DEATH_TICKS) {
            this.remove(RemovalReason.KILLED);
        }
    }

    private void tickCombat() {
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            this.setAggressive(false);
            this.noPathTicks = 0;
            this.dampHorizontalMovement(0.8D);
            if (this.idleDigCooldown <= 0 && this.random.nextFloat() < 0.01F) {
                this.startIdleDig();
            }
            return;
        }

        this.setAggressive(true);
        this.getLookControl().setLookAt(target, 30.0F, 20.0F);
        double distanceToTarget = this.distanceToSqr(target);

        if (this.attackCooldown <= 0) {
            if (distanceToTarget <= SWIPE_RANGE * SWIPE_RANGE && this.canSwipeTarget(target)) {
                this.startClawSwipe(ACTION_CLAW_SWIPE);
                return;
            }

            if (this.tickCount % FLING_CHECK_TICKS == 0 && this.canFlingAt(target)) {
                this.flingCooldown = FLING_COOLDOWN_TICKS;
                this.startClawSwipe(ACTION_DIRT_FLING);
                return;
            }

            if (this.spinCooldown <= 0
                    && distanceToTarget >= SPIN_RANGE_MIN * SPIN_RANGE_MIN
                    && distanceToTarget <= SPIN_RANGE_MAX * SPIN_RANGE_MAX
                    && (this.floorWantedTicks > 0 || this.random.nextFloat() < 0.05F)
                    && this.canSpinAt(target)
                    && this.laneTo(target) != null) {
                if (!PupMoves.isBusyAround(this.level(), target)) {
                    this.startSpinCharge(target);
                    return;
                }
                this.floorWantedTicks = FLOOR_WANTED_TICKS;
            }
        }

        if (this.standsOff(target)) {
            this.respondToNoPath(target);
            return;
        }

        if (this.tickCount >= this.nextChaseRepathTick
                || this.lastChaseTargetPos == null
                || target.distanceToSqr(this.lastChaseTargetPos) > 1.0D) {
            this.lastChaseTargetPos = target.position();
            this.nextChaseRepathTick = this.tickCount + (this.getNavigation().moveTo(target, CHASE_SPEED) ? 4 : 10);
        }

        if (this.horizontalCollision && this.canBreakBlocks()) {
            this.breakTaggedBlocksInFront(1.7D, 2.0D, 1.0D);
        }

        this.tickNoPathResponse(target);
    }

    private void tickNoPathResponse(LivingEntity target) {
        Path path = this.getNavigation().getPath();
        if (path != null && path.canReach()) {
            this.noPathTicks = 0;
            return;
        }
        this.respondToNoPath(target);
    }

    private boolean standsOff(LivingEntity target) {
        if (this.noPathTicks < FLING_NO_PATH_TICKS || this.gravityDirection() != GravityDirection.DOWN) {
            return false;
        }
        if (this.tickCount >= this.nextChaseRepathTick) {
            this.nextChaseRepathTick = this.tickCount + STANDOFF_REPATH_TICKS;
            Path toTarget = this.getNavigation().createPath(target, 1);
            if (toTarget != null && toTarget.canReach()) {
                this.noPathTicks = 0;
                return false;
            }
            this.standsReady = this.canFlingFrom(this.position(), target);
            Path away = this.standsReady || this.knowsNoStandoff(target) ? null : this.pathToStandoff(target);
            if (!this.standsReady && away == null) {
                this.rememberNoStandoff(target);
                return false;
            }
            this.getNavigation().moveTo(away, CHASE_SPEED);
            this.lastChaseTargetPos = null;
        }
        if (this.standsReady) {
            this.getNavigation().stop();
            this.turnBodyToward(target.position(), TRACKING_TURN_DEGREES);
        }
        return true;
    }

    private boolean knowsNoStandoff(LivingEntity target) {
        return this.tickCount < this.standoffForgetTick && this.position().equals(this.noStandoffFrom) && target.position().equals(this.noStandoffTo);
    }

    private void rememberNoStandoff(LivingEntity target) {
        if (!this.knowsNoStandoff(target)) {
            this.noStandoffFrom = this.position();
            this.noStandoffTo = target.position();
            this.standoffForgetTick = this.tickCount + STANDOFF_FORGET_TICKS;
        }
    }

    @Nullable
    private Path pathToStandoff(LivingEntity target) {
        List<Vec3> spots = new ArrayList<>();
        for (double radius : STANDOFF_RADII) {
            for (int i = 0; i < BURROW_SEARCH_ATTEMPTS; i++) {
                double angle = i * Math.PI * 2.0D / BURROW_SEARCH_ATTEMPTS;
                int blockX = Mth.floor(target.getX() + Math.cos(angle) * radius);
                int blockZ = Mth.floor(target.getZ() + Math.sin(angle) * radius);
                for (int offsetY = 2; offsetY >= -3; offsetY--) {
                    Vec3 candidate = new Vec3(blockX + 0.5D, this.getBlockY() + offsetY, blockZ + 0.5D);
                    if (this.isValidEmergeSpot(candidate)) {
                        spots.add(candidate);
                        break;
                    }
                }
            }
        }
        spots.sort(Comparator.comparingDouble(this::distanceToSqr));
        int paths = 0;
        for (int i = 0; i < Math.min(STANDOFF_SPOT_TRIES, spots.size()) && paths < STANDOFF_PATH_TRIES; i++) {
            Vec3 back = this.position().subtract(spots.get(i));
            double stopsShort = this.getBbWidth() * 0.75D;
            if (back.length() < stopsShort + 0.5D
                    || !this.canFlingFrom(spots.get(i), target)
                    || !this.canFlingFrom(spots.get(i).add(back.normalize().scale(stopsShort)), target)) {
                continue;
            }
            paths++;
            Path path = this.getNavigation().createPath(BlockPos.containing(spots.get(i)), 0);
            if (path != null && path.canReach()) {
                return path;
            }
        }
        return null;
    }

    private void respondToNoPath(LivingEntity target) {
        if (++this.noPathTicks < NO_PATH_RESPONSE_TICKS) {
            return;
        }

        Vec3 toTarget = this.toLocalPlane(target.position().subtract(this.position()));
        if (toTarget.lengthSqr() < BURROW_MIN_TARGET_DISTANCE * BURROW_MIN_TARGET_DISTANCE || this.burrowCooldown > 0) {
            return;
        }

        Vec3 direction = this.toWorld(toTarget.normalize());
        if (this.canBreakBlocks() && this.hasTaggedBlocksAhead(direction)) {
            this.noPathTicks = TUNNEL_RETRY_NO_PATH_TICKS;
            this.startTunnelDig(direction);
            return;
        }

        this.noPathTicks = 0;
        if (!this.canStartBurrow()) {
            this.burrowCooldown = BURROW_RETRY_TICKS;
            this.noPathTicks = FLING_NO_PATH_TICKS;
            return;
        }

        Vec3 emergeSpot = this.findEmergeSpot(target);
        if (emergeSpot == null) {
            this.burrowCooldown = BURROW_RETRY_TICKS;
            this.noPathTicks = FLING_NO_PATH_TICKS;
            return;
        }

        this.burrowEmergeSpot = emergeSpot;
        this.startDigDown();
    }

    private boolean canSwipeTarget(LivingEntity target) {
        double elevation = this.toLocal(target.position().subtract(this.position())).y;
        return elevation <= SWIPE_MAX_TARGET_ABOVE
                && elevation >= -SWIPE_MAX_TARGET_BELOW
                && this.hasLineOfSight(target);
    }

    private boolean canSpinAt(LivingEntity target) {
        Vec3 delta = target.position().subtract(this.position());
        if (this.isInWater()
                || Math.abs(this.toLocal(delta).y) > SPIN_MAX_TARGET_ELEVATION
                || !this.hasLineOfSight(target)) {
            return false;
        }

        return this.toLocalPlane(delta).lengthSqr() >= 1.0E-4D;
    }

    private boolean hasTaggedBlocksAhead(Vec3 worldDirection) {
        Vec3 forward = this.toLocalPlane(worldDirection).normalize();
        for (double distance = 1.5D; distance <= 2.5D; distance += 1.0D) {
            for (double height = 0.5D; height <= 1.5D; height += 1.0D) {
                Vec3 local = forward.scale(distance).add(0.0D, height, 0.0D);
                BlockState state = this.level().getBlockState(BlockPos.containing(this.position().add(this.toWorld(local))));
                if (state.is(AntarchyTags.Blocks.MOLEVORE_BREAKABLE_BLOCKS)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean canStartBurrow() {
        return this.onGround()
                && !this.isInWater()
                && !this.isInLava()
                && !this.isPassenger()
                && !this.isLeashed()
                && this.gravityDirection() == GravityDirection.DOWN;
    }

    @Nullable
    private Vec3 findEmergeSpot(LivingEntity target) {
        double angleStart = this.random.nextDouble() * Math.PI * 2.0D;
        for (int attempt = 0; attempt < BURROW_SEARCH_ATTEMPTS; attempt++) {
            double angle = angleStart + attempt * Math.PI * 2.0D / BURROW_SEARCH_ATTEMPTS;
            double radius = BURROW_EMERGE_MIN_RADIUS + this.random.nextDouble() * BURROW_EMERGE_RADIUS_RANGE;
            int blockX = Mth.floor(target.getX() + Math.cos(angle) * radius);
            int blockZ = Mth.floor(target.getZ() + Math.sin(angle) * radius);
            for (int offsetY = 2; offsetY >= -3; offsetY--) {
                Vec3 candidate = new Vec3(blockX + 0.5D, target.getBlockY() + offsetY, blockZ + 0.5D);
                if (this.isValidEmergeSpot(candidate) && this.emergeSpotSees(candidate, target)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private boolean isValidEmergeSpot(Vec3 spot) {
        BlockPos feet = BlockPos.containing(spot);
        if (!this.level().hasChunkAt(feet)) {
            return false;
        }

        BlockPos floor = feet.below();
        if (!this.level().getBlockState(floor).entityCanStandOn(this.level(), floor, this)) {
            return false;
        }

        AABB box = this.getDimensions(this.getPose()).makeBoundingBox(spot).inflate(0.25D, 0.0D, 0.25D).expandTowards(0.0D, 1.0D, 0.0D);
        if (!this.level().noCollision(this, box) || this.level().containsAnyLiquid(box)) {
            return false;
        }

        PathType pathType = WalkNodeEvaluator.getPathTypeStatic(this, feet);
        return this.getPathfindingMalus(pathType) == 0.0F;
    }

    private boolean emergeSpotSees(Vec3 spot, LivingEntity target) {
        Vec3 start = spot.add(0.0D, 1.0D, 0.0D);
        return this.level().clip(new ClipContext(start, target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private void startDigUp() {
        this.startDigUp(ACTION_DIG_UP);
    }

    private void startDigUp(int action) {
        this.setActionState(action);
        this.actionTicks = this.digUpTicks();
        this.attackCooldown = 30;
        this.setSubmerged(true);
        this.setDeltaMovement(Vec3.ZERO);
    }

    private int digUpTicks() {
        return this.getActionState() == ACTION_SURFACE ? SURFACE_TICKS : DIG_UP_TICKS;
    }

    private void tickDigUp() {
        int ticks = this.digUpTicks();
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        if (this.actionTicks == ticks) {
            this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 0.9F, 0.75F);
        }
        this.setSubmerged(ticks - this.actionTicks < (ticks == SURFACE_TICKS ? SURFACE_SUBMERGED_TICKS : DIG_UP_SUBMERGED_TICKS));
        this.spawnDigParticles();
        if (--this.actionTicks <= 0) {
            this.setSubmerged(false);
            this.setActionState(ACTION_NONE);
        }
    }

    private void startDigDown() {
        this.setActionState(ACTION_DIG_DOWN);
        this.actionTicks = DIG_DOWN_TICKS;
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 0.9F, 0.6F);
    }

    private void tickDigDown() {
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.setSubmerged(DIG_DOWN_TICKS - this.actionTicks >= DIG_DOWN_SUBMERGE_TICK);
        this.spawnDigParticles();
        if (--this.actionTicks > 0) {
            return;
        }

        Vec3 emergeSpot = this.resolveEmergeSpot();
        if (emergeSpot != null) {
            this.teleportTo(emergeSpot.x, emergeSpot.y, emergeSpot.z);
        }
        this.burrowEmergeSpot = null;
        this.noPathTicks = 0;
        this.burrowCooldown = BURROW_COOLDOWN_TICKS;
        this.startDigUp();
    }

    @Nullable
    private Vec3 resolveEmergeSpot() {
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive() && target.level() == this.level()) {
            Vec3 nearTarget = this.findEmergeSpot(target);
            if (nearTarget != null) {
                return nearTarget;
            }
        }
        return this.burrowEmergeSpot != null && this.isValidEmergeSpot(this.burrowEmergeSpot) ? this.burrowEmergeSpot : null;
    }

    private void spawnDigParticles() {
        if (this.tickCount % 4 == 0 && this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.POOF,
                    this.getX(),
                    this.getY() + 0.3D,
                    this.getZ(),
                    8,
                    this.getBbWidth() * 0.25D,
                    0.12D,
                    this.getBbWidth() * 0.25D,
                    0.02D
            );
        }
    }

    private boolean canFlingAt(LivingEntity target) {
        return this.noPathTicks >= FLING_NO_PATH_TICKS && this.flingCooldown <= 0 && this.canFlingFrom(this.position(), target);
    }

    private boolean canFlingFrom(Vec3 feet, LivingEntity target) {
        double distance = this.toLocalPlane(target.position().subtract(feet)).length();
        if (distance < SWIPE_RANGE || distance > MoleFling.RANGE || this.gravityDirection() != GravityDirection.DOWN
                || !(this.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        Vec3 eyes = feet.add(0.0D, this.getEyeHeight(), 0.0D);
        return this.level().clip(new ClipContext(eyes, target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS
                && MoleFling.handFor(serverLevel, feet, target.position()) != null;
    }

    private void throwDirt(boolean followUp) {
        if (this.flingSpot == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 spot = this.flingSpot;
        if (followUp) {
            Vec3 way = spot.subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
            spot = spot.add(new Vec3(-way.z, 0.0D, way.x).scale(this.random.nextBoolean() ? FLING_SIDESTEP : -FLING_SIDESTEP));
        }
        BlockPos hand = MoleFling.handFor(serverLevel, this.position(), spot);
        if (hand == null) {
            hand = this.blockPosition().above();
        }
        if (!serverLevel.getBlockState(hand).isAir()) {
            return;
        }
        BlockState dirt = MoleFling.dirtUnder(serverLevel, this.blockPosition().below());
        Vec3 from = Vec3.atBottomCenterOf(hand);
        Vec3 landing = MoleFling.landing(spot);
        int ticks = MoleFling.flightTicks(serverLevel, from, landing);
        Vec3 launch = MoleFling.launch(from, landing, ticks);
        List<FallingBlockEntity> clods = new ArrayList<>();
        for (int i = 0; i < CLODS_PER_LOAD; i++) {
            FallingBlockEntity clod = FallingBlockEntity.fall(serverLevel, hand, dirt);
            clod.dropItem = false;
            clod.disableDrop();
            clod.setDeltaMovement(i == 0 ? launch : launch.add(
                    this.random.nextGaussian() * FLING_SCATTER, this.random.nextGaussian() * FLING_SCATTER, this.random.nextGaussian() * FLING_SCATTER));
            clod.syncVelocity = true;
            clods.add(clod);
        }
        this.thrownDirt.add(new MoleFling(clods, dirt, ticks));
        this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 1.0F, followUp ? 1.0F : 0.85F);
    }

    private void tickThrownDirt() {
        if (!this.thrownDirt.isEmpty() && this.level() instanceof ServerLevel serverLevel) {
            this.thrownDirt.removeIf(load -> load.tick(serverLevel, this::hitWithDirt));
        }
    }

    private boolean hitWithDirt(LivingEntity entity) {
        if (!this.isValidSwipeTarget(entity)) {
            return false;
        }
        if (this.level() instanceof ServerLevel serverLevel && entity.hurtServer(serverLevel, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * FLING_DAMAGE_MULTIPLIER)) {
            entity.syncVelocity = true;
        }
        return true;
    }

    private boolean isClawSwinging() {
        int action = this.getActionState();
        return action == ACTION_CLAW_SWIPE || action == ACTION_DIRT_FLING;
    }

    private void startClawSwipe(int action) {
        this.setActionState(action);
        this.flingSpot = null;
        this.actionTicks = SWIPE_TICKS;
        this.swipeHitsApplied = 0;
        this.actionHitEntities.clear();
        this.committedYaw = this.getYRot();
        this.getNavigation().stop();
        this.dampHorizontalMovement(0.35D);
        this.playSound(AntarchySoundEvents.MOLEVORE_ATTACK.get(), 0.9F, 0.65F);
    }

    private void tickClawSwipe() {
        this.getNavigation().stop();
        this.dampHorizontalMovement(0.6D);
        int elapsed = SWIPE_TICKS - this.actionTicks;
        LivingEntity target = this.getTarget();
        if (elapsed < SWIPE_COMMIT_TICK && target != null) {
            this.turnBodyToward(target.position(), TRACKING_TURN_DEGREES);
            this.committedYaw = this.getYRot();
        } else {
            this.holdBodyYaw(this.committedYaw);
        }
        boolean fling = this.getActionState() == ACTION_DIRT_FLING;
        if (fling && this.flingSpot == null && target != null && elapsed >= SWIPE_COMMIT_TICK) {
            this.flingSpot = target.position();
        }

        if (this.swipeHitsApplied == 0 && elapsed >= SWIPE_FIRST_HIT_TICK) {
            this.performClawSwipe(1.0F, false);
            if (fling) {
                this.throwDirt(false);
            } else if (this.canBreakBlocks()) {
                this.breakTaggedBlocksInDirection(this.committedForwardWorld(), 2.8D, 2.2D, 1.15D);
            }
            this.swipeHitsApplied = 1;
        } else if (this.swipeHitsApplied == 1 && elapsed >= SWIPE_SECOND_HIT_TICK) {
            this.performClawSwipe(SWIPE_SECOND_HIT_MULTIPLIER, true);
            if (fling) {
                this.throwDirt(true);
            }
            this.swipeHitsApplied = 2;
        }

        if (--this.actionTicks <= 0) {
            this.actionHitEntities.clear();
            this.setActionState(ACTION_NONE);
            this.attackCooldown = SWIPE_COOLDOWN_TICKS;
        }
    }

    private void performClawSwipe(float damageMultiplier, boolean followUp) {
        AABB hitBox = this.getBoundingBox().inflate(3.0D, 1.3D, 3.0D);
        Vec3 forward = this.committedForwardLocal();
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, hitBox, this::isValidSwipeTarget)) {
            Vec3 toEntity = this.toLocalPlane(entity.position().subtract(this.position()));
            if (toEntity.lengthSqr() > 1.0E-4D && forward.dot(toEntity.normalize()) < 0.05D) {
                continue;
            }
            if (!this.hasLineOfSight(entity)) {
                continue;
            }

            if (followUp && this.actionHitEntities.contains(entity.getUUID())) {
                entity.damageCooldownTime = 0;
            }
            Vec3 preHitMovement = entity.getDeltaMovement();
            if (this.level() instanceof ServerLevel serverLevel && entity.hurtServer(serverLevel, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * damageMultiplier)) {
                this.actionHitEntities.add(entity.getUUID());
                if (followUp) {
                    Vec3 push = toEntity.lengthSqr() < 1.0E-4D ? forward : toEntity.normalize();
                    Vec3 worldPush = this.toWorld(push.x * 0.8D, 0.25D, push.z * 0.8D);
                    entity.push(worldPush.x, worldPush.y, worldPush.z);
                } else {
                    entity.setDeltaMovement(preHitMovement);
                }
                entity.syncVelocity = true;
            }
        }

        this.playSound(AntarchySoundEvents.MOLEVORE_ATTACK.get(), 1.0F, followUp ? 1.0F : 0.85F);
    }

    @Nullable
    private MoleLane laneTo(LivingEntity target) {
        Vec3 flat = this.toLocalPlane(target.position().subtract(this.position()));
        double distance = flat.length();
        if (distance < 1.0E-2D || !(this.level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        return MoleLane.charge(serverLevel, this.position(), this.toWorld(flat.scale(1.0D / distance)), this.up(), distance);
    }

    private void startSpinCharge(LivingEntity target) {
        Vec3 horizontal = this.toLocalPlane(target.position().subtract(this.position()));
        if (horizontal.lengthSqr() < 1.0E-4D) {
            return;
        }

        this.spinDirection = this.toWorld(horizontal.normalize());
        this.lane = null;
        this.prey = target;
        this.surfaceSpot = this.position();
        this.actionHitEntities.clear();
        this.entityData.set(BRAKING, false);
        this.setActionState(ACTION_SPIN_CHARGE);
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.playSound(AntarchySoundEvents.MOLEVORE_ATTACK.get(), 1.2F, 0.75F);
    }

    private void tickSpinCharge() {
        if (this.actionAge >= SPIN_LAUNCH_TICK) {
            this.tickLane();
            return;
        }

        this.getNavigation().stop();
        this.dampHorizontalMovement(0.2D);
        LivingEntity target = this.getTarget();
        if (this.actionAge < SPIN_LOCK_TICK && target != null) {
            Vec3 horizontal = this.toLocalPlane(target.position().subtract(this.position()));
            if (horizontal.lengthSqr() > 1.0E-4D) {
                this.spinDirection = this.toWorld(horizontal.normalize());
            }
            this.turnBodyToward(this.position().add(this.spinDirection), SPIN_ALIGN_TURN_DEGREES);
            return;
        }
        if (this.lane == null) {
            MoleLane found = target == null ? null : this.laneTo(target);
            if (found == null || this.isInWater()) {
                this.surfaceSpot = null;
                this.setActionState(ACTION_NONE);
                this.attackCooldown = SPIN_RETRY_TICKS;
                return;
            }
            this.setLane(found);
            this.wallPasses = 1 + this.random.nextInt(MAX_WALL_PASSES);
        }
        this.turnBodyToward(this.position().add(this.spinDirection), SPIN_ALIGN_TURN_DEGREES);
    }

    private void setLane(MoleLane lane) {
        this.lane = lane;
        this.spinDirection = lane.forward();
        this.entityData.set(LANE_FROM, lane.from().toVector3f());
        this.entityData.set(LANE_FORWARD, lane.forward().toVector3f());
        this.entityData.set(LANE_LENGTH, (float) lane.length());
    }

    private int laneAge() {
        return this.getActionState() == ACTION_SPIN_CHARGE ? this.actionAge - SPIN_LAUNCH_TICK : this.actionAge;
    }

    private void tickLane() {
        this.getNavigation().stop();
        if (this.lane == null || !(this.level() instanceof ServerLevel serverLevel)) {
            this.finishLane(SPIN_COOLDOWN_TICKS);
            return;
        }
        this.holdBodyYaw(this.yawOf(this.spinDirection));
        if (this.isBraking()) {
            this.tickBrake(serverLevel);
            return;
        }

        int age = this.laneAge();
        double before = Math.min(this.lane.length(), Math.max(0, age - 1) * MoleLane.SPEED);
        double travelled = Math.min(this.lane.length(), age * MoleLane.SPEED);
        if (this.canBreakBlocks()) {
            this.lane.dig(serverLevel, this, travelled);
        }
        this.setPos(this.lane.at(travelled).add(this.up().scale(ROLL_LIFT * Math.min(1.0D, (age + 1.0D) / LIFT_TICKS))));
        this.hitAlongLane(before, travelled);
        if (age % 7 == 0) {
            this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 0.8F, 0.8F);
        }
        if (travelled < this.lane.length()) {
            return;
        }

        if (this.lane.intoWall()) {
            this.startBuried();
            return;
        }
        this.entityData.set(BRAKING, true);
        this.brakeAge = 0;
        this.turnTicksLeft = MoleRoll.ticksToFinishTurn(age);
    }

    private void tickBrake(ServerLevel serverLevel) {
        this.brakeAge++;
        double slid = MoleLane.SPEED * BRAKE_DAMPING * (1.0D - Math.pow(BRAKE_DAMPING, this.brakeAge)) / (1.0D - BRAKE_DAMPING);
        Vec3 spot = this.lane.at(this.lane.length() + slid);
        if (this.brakeAge <= this.turnTicksLeft) {
            this.setPos(spot.add(this.up().scale(ROLL_LIFT)));
            if (this.canBreakBlocks()) {
                this.lane.dig(serverLevel, this, this.lane.length() + slid);
            }
            return;
        }
        this.dampHorizontalMovement(0.5D);
        if (this.brakeAge >= this.turnTicksLeft + MoleRoll.tailTicks()) {
            this.finishLane(SWIPE_COOLDOWN_TICKS / 2);
        }
    }

    private void finishLane(int cooldown) {
        this.endLane();
        this.setActionState(ACTION_NONE);
        this.attackCooldown = cooldown;
        this.spinCooldown = DRILL_COOLDOWN_TICKS;
    }

    private void endLane() {
        this.clearTrickle();
        this.actionHitEntities.clear();
        this.lane = null;
        this.nextLane = null;
        this.drop = null;
        this.nextDrop = null;
        this.surfaceSpot = null;
        this.setSubmerged(false);
        this.entityData.set(BRAKING, false);
    }

    private void hitAlongLane(double before, double travelled) {
        double start = before - LANE_HIT_BACK;
        double end = travelled + MoleLane.NOSE;
        Vec3 side = this.lane.side();
        AABB reach = new AABB(this.lane.at(start), this.lane.at(end)).inflate(LANE_HIT_HEIGHT + 1.0D);
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, reach, this::isValidSwipeTarget)) {
            Vec3 offset = entity.position().subtract(this.lane.from());
            double along = offset.dot(this.lane.forward());
            double height = offset.dot(this.lane.up());
            double face = this.lane.face();
            if (along < Math.max(start, face) || along > end
                    || Math.abs(offset.dot(side)) > LANE_HIT_HALF_WIDTH + entity.getBbWidth() * 0.5D
                    || height > LANE_HIT_HEIGHT || height + entity.getBbHeight() < 0.15D
                    || !this.actionHitEntities.add(entity.getUUID())) {
                continue;
            }
            if (this.level() instanceof ServerLevel serverLevel && entity.hurtServer(serverLevel, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.65F)) {
                Vec3 push = this.lane.forward().scale(1.15D).add(this.lane.up().scale(0.35D));
                entity.push(push.x, push.y, push.z);
                entity.syncVelocity = true;
                this.playSound(AntarchySoundEvents.MOLEVORE_ATTACK.get(), 1.0F, 0.65F + this.random.nextFloat() * 0.1F);
            }
        }
    }

    private void startBuried() {
        this.actionHitEntities.clear();
        this.lane = null;
        this.nextLane = null;
        this.wallPasses--;
        this.buriedTries = 0;
        this.actionTicks = BURIED_MIN_TICKS + this.random.nextInt(BURIED_EXTRA_TICKS);
        this.setSubmerged(true);
        this.setActionState(ACTION_BURIED);
        this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 0.9F, 0.6F);
    }

    private void tickBuried() {
        this.getNavigation().stop();
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.trickle != null) {
            int elapsed = MoleTrickle.TICKS - this.actionTicks;
            this.trickle.tick(serverLevel, elapsed);
            if (--this.actionTicks <= 0) {
                if (this.nextDrop != null) {
                    this.startCeilingDrop(this.nextDrop);
                } else if (this.nextLane != null) {
                    this.startWallDrill(this.nextLane);
                }
            }
            return;
        }
        if (--this.actionTicks > 0) {
            return;
        }

        LivingEntity target = this.huntablePrey();
        if (target != null && PupMoves.isBusyAround(serverLevel, target)) {
            return;
        }
        boolean triesDropFirst = !this.droppedLast && this.random.nextDouble() < DROP_CHANCE;
        if (triesDropFirst && this.waitAbove(serverLevel, target)) {
            return;
        }
        MoleLane found = target == null ? null : MoleLane.throughWall(serverLevel, target.position(), this.toWorld(1.0D, 0.0D, 0.0D), this.up(), this.wallPasses <= 0, this.random);
        if (found != null) {
            this.nextLane = found;
            this.trickle = new MoleTrickle(found, this.getId());
            this.setPos(found.from());
            this.actionTicks = MoleTrickle.TICKS;
            return;
        }
        if (!triesDropFirst && this.waitAbove(serverLevel, target)) {
            return;
        }
        if (target != null && ++this.buriedTries < BURIED_MAX_TRIES) {
            this.actionTicks = BURIED_RETRY_TICKS;
            return;
        }
        this.surfaceAgain(target);
    }

    private boolean waitAbove(ServerLevel serverLevel, @Nullable LivingEntity target) {
        MoleDrop found = target == null ? null : MoleDrop.above(serverLevel, target.position(), this.up());
        if (found == null) {
            return false;
        }
        this.nextDrop = found;
        this.trickle = new MoleTrickle(found, this.getId());
        this.setPos(found.from());
        this.actionTicks = MoleTrickle.TICKS;
        return true;
    }

    private void startCeilingDrop(MoleDrop found) {
        this.clearTrickle();
        this.nextDrop = null;
        this.droppedLast = true;
        this.drop = found;
        this.entityData.set(LANE_FROM, found.from().toVector3f());
        this.entityData.set(LANE_FORWARD, found.up().scale(-1.0D).toVector3f());
        this.entityData.set(LANE_LENGTH, (float) found.length());
        this.setSubmerged(false);
        this.actionHitEntities.clear();
        this.entityData.set(BRAKING, false);
        this.setActionState(ACTION_CEILING_DROP);
        this.playSound(AntarchySoundEvents.MOLEVORE_ATTACK.get(), 1.2F, 0.8F);
    }

    private void tickCeilingDrop() {
        this.getNavigation().stop();
        if (this.drop == null || !(this.level() instanceof ServerLevel serverLevel)) {
            this.surfaceAgain(this.huntablePrey());
            return;
        }
        double length = this.drop.length();
        double before = MoleDrop.travelled(Math.max(0, this.actionAge - 1), length);
        double travelled = MoleDrop.travelled(this.actionAge, length);
        if (this.canBreakBlocks()) {
            this.drop.dig(serverLevel, this, travelled);
        }
        this.setPos(this.drop.from().subtract(this.drop.up().scale(travelled)));
        this.hitUnderDrop(this.drop, before, travelled);
        if (this.drop.noseHeight(before) > 0.0D && this.drop.noseHeight(travelled) <= 0.0D) {
            Vec3 floor = this.drop.floor();
            serverLevel.sendParticles(ParticleTypes.POOF, floor.x, floor.y, floor.z, 24, 0.9D, 0.1D, 0.9D, 0.05D);
            this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 1.2F, 0.6F);
        }
        if (this.actionAge >= this.drop.ticks()) {
            this.surfaceAgain(this.huntablePrey());
        }
    }

    private void hitUnderDrop(MoleDrop falling, double before, double travelled) {
        double low = falling.noseHeight(travelled);
        double high = Math.min(falling.ceiling(), falling.noseHeight(before) + 2.0D * MoleLane.NOSE);
        AABB reach = new AABB(falling.floor(), falling.floor().add(falling.up().scale(falling.ceiling()))).inflate(MoleDrop.RADIUS + 1.0D);
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, reach, this::isValidSwipeTarget)) {
            Vec3 offset = entity.position().subtract(falling.floor());
            double height = offset.dot(falling.up());
            Vec3 aside = offset.subtract(falling.up().scale(height));
            if (aside.length() > MoleDrop.RADIUS + entity.getBbWidth() * 0.5D
                    || height > high || height + entity.getBbHeight() < low
                    || !this.actionHitEntities.add(entity.getUUID())) {
                continue;
            }
            if (this.level() instanceof ServerLevel serverLevel && entity.hurtServer(serverLevel, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.65F)) {
                Vec3 away = aside.lengthSqr() > 1.0E-4D ? aside.normalize() : this.committedForwardWorld();
                Vec3 push = away.scale(0.9D).add(falling.up().scale(0.3D));
                entity.push(push.x, push.y, push.z);
                entity.syncVelocity = true;
                this.playSound(AntarchySoundEvents.MOLEVORE_ATTACK.get(), 1.0F, 0.65F + this.random.nextFloat() * 0.1F);
            }
        }
    }

    @Nullable
    private LivingEntity huntablePrey() {
        LivingEntity target = this.getTarget() != null ? this.getTarget() : this.prey;
        return target != null && target.isAlive() && target.level() == this.level() && this.canAttack(target)
                && target.distanceToSqr(this) <= DRILL_PREY_RANGE * DRILL_PREY_RANGE ? target : null;
    }

    private void startWallDrill(MoleLane found) {
        this.droppedLast = false;
        this.clearTrickle();
        this.nextLane = null;
        this.setLane(found);
        this.setSubmerged(false);
        this.actionHitEntities.clear();
        this.entityData.set(BRAKING, false);
        this.setActionState(ACTION_WALL_DRILL);
        LivingEntity target = this.huntablePrey();
        if (target != null) {
            this.setTarget(target);
        }
        this.playSound(AntarchySoundEvents.MOLEVORE_ATTACK.get(), 1.2F, 0.75F);
    }

    private void surfaceAgain(@Nullable LivingEntity target) {
        Vec3 home = this.surfaceSpot;
        Vec3 spot = target == null || this.gravityDirection() != GravityDirection.DOWN ? null : this.findEmergeSpot(target);
        this.endLane();
        Vec3 chosen = spot != null ? spot : home;
        if (chosen != null) {
            this.teleportTo(chosen.x, chosen.y, chosen.z);
        }
        this.spinCooldown = DRILL_COOLDOWN_TICKS;
        this.startDigUp(ACTION_SURFACE);
    }

    private void clearTrickle() {
        if (this.trickle != null && this.level() instanceof ServerLevel serverLevel) {
            this.trickle.clear(serverLevel);
        }
        this.trickle = null;
    }

    private void followLaneOnClient() {
        if (!this.isRollingDownLane()) {
            return;
        }
        int age = this.laneAge();
        Vec3 from = new Vec3(this.entityData.get(LANE_FROM));
        Vec3 forward = new Vec3(this.entityData.get(LANE_FORWARD));
        boolean drops = this.isNoseDown();
        double length = this.entityData.get(LANE_LENGTH);
        double travelled = drops ? MoleDrop.travelled(age, length) : Math.min(length, age * MoleLane.SPEED);
        double lift = drops ? 0.0D : ROLL_LIFT * Math.min(1.0D, (age + 1.0D) / LIFT_TICKS);
        this.setPos(from.add(forward.scale(travelled)).add(this.up().scale(lift)));
        if (age <= 1 && this.getActionState() != ACTION_SPIN_CHARGE) {
            this.xo = this.xOld = this.getX();
            this.yo = this.yOld = this.getY();
            this.zo = this.zOld = this.getZ();
        }
        this.setYRot(drops ? this.getYRot() : this.yawOf(forward));
        this.getInterpolation().cancel();
    }

    private boolean isRollingDownLane() {
        int action = this.getActionState();
        return !this.isBraking() && (action == ACTION_WALL_DRILL || action == ACTION_CEILING_DROP || action == ACTION_SPIN_CHARGE && this.actionAge >= SPIN_LAUNCH_TICK);
    }

    public boolean isNoseDown() {
        return this.getActionState() == ACTION_CEILING_DROP;
    }

    private static boolean startsHidden(int action) {
        return action == ACTION_DIG_UP || action == ACTION_SURFACE || action == ACTION_WALL_DRILL || action == ACTION_CEILING_DROP;
    }

    private boolean isOffTheGround() {
        int action = this.getActionState();
        return action == ACTION_BURIED
                || this.isRollingDownLane()
                || this.isBraking() && !this.level().isClientSide() && this.brakeAge < this.turnTicksLeft;
    }

    private boolean isBraking() {
        return this.entityData.get(BRAKING);
    }

    private Vec3 up() {
        return this.toWorld(0.0D, 1.0D, 0.0D);
    }

    private void dampHorizontalMovement(double factor) {
        Vec3 local = this.toLocal(this.getDeltaMovement());
        this.setDeltaMovement(this.toWorld(local.x * factor, local.y, local.z * factor));
    }

    private void turnBodyToward(Vec3 worldPoint, float maxDegrees) {
        Vec3 flat = this.toLocalPlane(worldPoint.subtract(this.position()));
        if (flat.lengthSqr() < 1.0E-4D) {
            return;
        }
        float yaw = (float) (Mth.atan2(flat.z, flat.x) * Mth.RAD_TO_DEG) - 90.0F;
        this.holdBodyYaw(Mth.approachDegrees(this.getYRot(), yaw, maxDegrees));
    }

    private void holdBodyYaw(float yaw) {
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private float yawOf(Vec3 worldDirection) {
        Vec3 flat = this.toLocalPlane(worldDirection);
        return (float) (Mth.atan2(flat.z, flat.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private Vec3 committedForwardLocal() {
        float radians = this.committedYaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(radians), 0.0D, Mth.cos(radians));
    }

    private Vec3 committedForwardWorld() {
        return this.toWorld(this.committedForwardLocal());
    }

    private void startIdleDig() {
        this.setActionState(ACTION_IDLE_DIG);
        this.actionTicks = SWIPE_TICKS;
        this.swipeHitsApplied = 0;
        this.getNavigation().stop();
        this.dampHorizontalMovement(0.35D);
        this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 0.9F, 0.55F);
    }

    private void tickIdleDig() {
        this.getNavigation().stop();
        this.dampHorizontalMovement(0.6D);

        int elapsed = SWIPE_TICKS - this.actionTicks;
        if (this.swipeHitsApplied == 0 && elapsed >= SWIPE_FIRST_HIT_TICK) {
            this.performIdleDig();
            this.swipeHitsApplied = 1;
        }

        if (--this.actionTicks <= 0) {
            this.setActionState(ACTION_NONE);
            this.idleDigCooldown = 120 + this.random.nextInt(80);
        }
    }

    private void performIdleDig() {
        if (!this.canBreakBlocks()
                || !this.level().hasNearbyAlivePlayer(this.getX(), this.getY(), this.getZ(), IDLE_DIG_PLAYER_RANGE)) {
            return;
        }

        Vec3 forward = this.toLocalPlane(this.getViewVector(1.0F));
        if (forward.lengthSqr() < 1.0E-4D) {
            return;
        }

        forward = forward.normalize();
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        for (int across = -1; across <= 1; across++) {
            for (int along = 2; along <= 3; along++) {
                Vec3 local = forward.scale(along).add(side.scale(across)).add(0.0D, -0.5D, 0.0D);
                BlockPos pos = BlockPos.containing(this.position().add(this.toWorld(local)));
                BlockPos support = BlockPos.containing(Vec3.atCenterOf(pos).add(this.toWorld(0.0D, -1.0D, 0.0D)));
                if (this.level().getBlockState(pos).is(AntarchyTags.Blocks.MOLEVORE_BREAKABLE_BLOCKS)
                        && !this.level().getBlockState(support).getCollisionShape(this.level(), support).isEmpty()) {
                    this.level().destroyBlock(pos, false, this);
                }
            }
        }

        this.playSound(AntarchySoundEvents.MOLEVORE_ATTACK.get(), 1.0F, 0.8F + this.random.nextFloat() * 0.1F);
    }

    private void startTunnelDig(Vec3 direction) {
        this.tunnelDirection = direction;
        this.setActionState(ACTION_TUNNEL_DIG);
        this.actionTicks = SWIPE_TICKS;
        this.swipeHitsApplied = 0;
        this.getNavigation().stop();
        this.dampHorizontalMovement(0.35D);
        this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 0.9F, 0.55F);
    }

    private void tickTunnelDig() {
        this.getNavigation().stop();
        this.dampHorizontalMovement(0.6D);
        this.turnBodyToward(this.position().add(this.tunnelDirection), TRACKING_TURN_DEGREES);

        int elapsed = SWIPE_TICKS - this.actionTicks;
        if (this.swipeHitsApplied == 0 && elapsed >= SWIPE_FIRST_HIT_TICK) {
            if (this.canBreakBlocks()) {
                this.breakTaggedBlocksInDirection(this.tunnelDirection, 2.8D, 2.2D, 1.15D);
            }
            this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 1.0F, 0.75F);
            this.swipeHitsApplied = 1;
        }

        if (--this.actionTicks <= 0) {
            this.lastChaseTargetPos = null;
            this.setActionState(ACTION_NONE);
        }
    }

    private void takeOrder(ServerPlayer player) {
        if (this.hiredTunnel != null) {
            this.stopHiredTunnel();
            return;
        }
        int action = this.getActionState();
        if (this.pacifiedTicks <= 0 || action != ACTION_NONE && action != ACTION_IDLE_DIG) {
            return;
        }
        MoleTunnel tunnel = this.canBreakBlocks() && this.level() instanceof ServerLevel serverLevel
                ? MoleTunnel.along(serverLevel, this.position(), player.getLookAngle(), this.up())
                : null;
        if (tunnel == null) {
            this.refuseToDig();
            return;
        }
        this.setActionState(ACTION_NONE);
        this.hiredTunnel = tunnel;
        this.hiredBy = player;
        this.hiredWalkTicks = 0;
        this.getNavigation().stop();
        this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 0.9F, 0.8F);
        MoleTruffles.burst(this, ParticleTypes.HAPPY_VILLAGER, 6);
    }

    private void refuseToDig() {
        this.playSound(AntarchySoundEvents.MOLEVORE_AMBIENT.get(), 0.9F, 0.8F);
        MoleTruffles.burst(this, ParticleTypes.SMOKE, 6);
    }

    private void stopHiredTunnel() {
        this.hiredTunnel = null;
        this.hiredBy = null;
        if (this.getActionState() == ACTION_HIRED_DIG) {
            this.setActionState(ACTION_NONE);
        }
    }

    private void tickHiredWalk() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        this.getNavigation().stop();
        Vec3 forward = this.hiredTunnel.forward();
        this.turnBodyToward(this.position().add(forward), TRACKING_TURN_DEGREES);
        if (Math.abs(Mth.wrapDegrees(this.yawOf(forward) - this.getYRot())) > HIRED_FACING_DEGREES) {
            this.dampHorizontalMovement(0.6D);
            return;
        }
        MoleTunnel.Ahead ahead = this.onGround() ? this.hiredTunnel.ahead(serverLevel, this.position()) : MoleTunnel.Ahead.OPEN;
        if (ahead == MoleTunnel.Ahead.BLOCKED || !this.canBreakBlocks() || ++this.hiredWalkTicks > HIRED_PATIENCE_TICKS) {
            this.stopHiredTunnel();
            this.refuseToDig();
            return;
        }
        if (ahead == MoleTunnel.Ahead.DIRT) {
            this.setActionState(ACTION_HIRED_DIG);
            this.actionTicks = HIRED_DIG_TICKS;
            this.dampHorizontalMovement(0.35D);
            return;
        }
        Vec3 step = this.toLocal(this.hiredTunnel.walk(this.position()));
        this.setDeltaMovement(this.toWorld(step.x, this.toLocal(this.getDeltaMovement()).y, step.z));
    }

    private void tickHiredDig() {
        this.getNavigation().stop();
        this.dampHorizontalMovement(0.6D);
        if (this.hiredTunnel == null || !(this.level() instanceof ServerLevel serverLevel)) {
            this.setActionState(ACTION_NONE);
            return;
        }
        this.holdBodyYaw(this.yawOf(this.hiredTunnel.forward()));
        int elapsed = HIRED_DIG_TICKS - this.actionTicks;
        if ((elapsed == HIRED_FIRST_DIG_TICK || elapsed == HIRED_SECOND_DIG_TICK)
                && this.canBreakBlocks()
                && this.hiredTunnel.dig(serverLevel, this.position(), this)) {
            this.hiredWalkTicks = 0;
            this.playSound(AntarchySoundEvents.MOLEVORE_DIG.get(), 1.0F, 0.75F);
            if (this.hiredBy != null) {
                AntarchyAdvancements.award(this.hiredBy, CAN_YOU_DIG_IT);
                this.hiredBy = null;
            }
        }
        if (--this.actionTicks <= 0) {
            this.setActionState(ACTION_NONE);
        }
    }

    private void tickHurtAnimation() {
        this.getNavigation().stop();
        this.dampHorizontalMovement(0.5D);
        if (--this.actionTicks <= 0) {
            this.setActionState(ACTION_NONE);
        }
    }

    private boolean isValidSwipeTarget(LivingEntity entity) {
        return entity.isAlive() && entity != this && this.canAttack(entity);
    }

    private boolean breakTaggedBlocksInFront(double range, double verticalRange, double halfWidth) {
        return this.breakTaggedBlocksInDirection(this.getViewVector(1.0F).normalize(), range, verticalRange, halfWidth);
    }

    private boolean breakTaggedBlocksInDirection(Vec3 direction, double range, double verticalRange, double halfWidth) {
        if (!canMobGrief(this.level())) {
            return false;
        }

        Vec3 forward = direction.normalize();
        Vec3 center = this.position().add(forward.scale(range * 0.5D)).add(this.toWorld(0.0D, verticalRange * 0.5D + 0.05D, 0.0D));
        BlockPos min = BlockPos.containing(center.x - halfWidth, center.y - verticalRange * 0.5D, center.z - halfWidth);
        BlockPos max = BlockPos.containing(center.x + halfWidth, center.y + verticalRange * 0.5D, center.z + halfWidth);

        boolean broke = false;
        Vec3 hForward = this.toLocalPlane(forward);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = this.level().getBlockState(pos);
            if (!state.is(AntarchyTags.Blocks.MOLEVORE_BREAKABLE_BLOCKS) || state.isAir()) {
                continue;
            }

            Vec3 blockCenter = Vec3.atCenterOf(pos);
            Vec3 toBlock = this.toLocalPlane(blockCenter.subtract(this.position()));
            if (hForward.lengthSqr() > 1.0E-4D && toBlock.lengthSqr() > 1.0E-4D
                    && hForward.normalize().dot(toBlock.normalize()) < -0.15D) {
                continue;
            }

            this.level().destroyBlock(pos, false, this);
            broke = true;
        }
        return broke;
    }

    private GravityDirection gravityDirection() {
        return GravityApi.getGravityDirection(this);
    }

    private Vec3 toWorld(double x, double y, double z) {
        return GravityRotationUtil.vecPlayerToWorld(x, y, z, this.gravityDirection());
    }

    private Vec3 toWorld(Vec3 localVector) {
        return GravityRotationUtil.vecPlayerToWorld(localVector, this.gravityDirection());
    }

    private Vec3 toLocal(Vec3 worldVector) {
        return GravityRotationUtil.vecWorldToPlayer(worldVector, this.gravityDirection());
    }

    private Vec3 toLocalPlane(Vec3 worldVector) {
        Vec3 local = GravityRotationUtil.vecWorldToPlayer(worldVector, this.gravityDirection());
        return new Vec3(local.x, 0.0D, local.z);
    }

    private int getActionState() {
        return this.entityData.get(ACTION_STATE);
    }

    private void setActionState(int actionState) {
        if (this.entityData.get(ACTION_STATE) == actionState) {
            return;
        }
        this.entityData.set(ACTION_STATE, actionState);
        if (actionState != ACTION_NONE) {
            this.entityData.set(ACTION_SERIAL, this.entityData.get(ACTION_SERIAL) + 1);
        }
    }

    public boolean wantsFloor() {
        return this.floorWantedTicks > 0 || this.getActionState() == ACTION_BURIED;
    }

    public boolean isComingThrough() {
        int action = this.getActionState();
        return this.trickle != null || action == ACTION_SPIN_CHARGE || action == ACTION_WALL_DRILL || action == ACTION_CEILING_DROP;
    }

    private boolean isSubmerged() {
        return this.entityData.get(SUBMERGED);
    }

    private void setSubmerged(boolean submerged) {
        this.entityData.set(SUBMERGED, submerged);
    }

    private boolean canStroll() {
        return this.getTarget() == null && this.getActionState() == ACTION_NONE && this.hiredTunnel == null;
    }

    private boolean isBodyLockedToYaw() {
        int action = this.getActionState();
        return this.isClawSwinging() || action == ACTION_SPIN_CHARGE || action == ACTION_CEILING_DROP || action == ACTION_WALL_DRILL || action == ACTION_TUNNEL_DIG || action == ACTION_HIRED_DIG;
    }

    public boolean isHeadTrackingActive() {
        return this.getActionState() == ACTION_NONE && !this.isDeadOrDying();
    }

    private boolean canBreakBlocks() {
        return canMobGrief(this.level());
    }

    private static final class TruffleLureGoal extends Goal {
        private static final double RANGE = 16.0D;
        private static final double STOP_DISTANCE = 3.0D;
        private static final int REPATH_TICKS = 10;
        private final MolevoreEntity molevore;
        private final TargetingConditions conditions = TargetingConditions.forNonCombat().range(RANGE).ignoreLineOfSight().selector((candidate, serverLevel) -> MoleTruffles.lures(candidate));
        @Nullable
        private Player player;
        private int repathDelay;

        private TruffleLureGoal(MolevoreEntity molevore) {
            this.molevore = molevore;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!this.molevore.canStroll()) {
                return false;
            }
            this.player = this.molevore.level() instanceof ServerLevel serverLevel ? serverLevel.getNearestPlayer(this.conditions, this.molevore) : null;
            return this.player != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.player != null
                    && this.player.isAlive()
                    && !this.player.isSpectator()
                    && MoleTruffles.lures(this.player)
                    && this.molevore.canStroll()
                    && this.molevore.distanceToSqr(this.player) <= RANGE * RANGE;
        }

        @Override
        public void start() {
            this.repathDelay = 0;
        }

        @Override
        public void stop() {
            this.player = null;
            this.molevore.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.player == null) {
                return;
            }
            this.molevore.getLookControl().setLookAt(this.player, 30.0F, 20.0F);
            if (this.molevore.distanceToSqr(this.player) <= STOP_DISTANCE * STOP_DISTANCE) {
                this.molevore.getNavigation().stop();
            } else if (--this.repathDelay <= 0) {
                this.repathDelay = REPATH_TICKS;
                this.molevore.getNavigation().moveTo(this.player, WANDER_SPEED);
            }
        }
    }

    private static boolean canMobGrief(Level level) {
        return level instanceof ServerLevel serverLevel && serverLevel.getGameRules().get(GameRules.MOB_GRIEFING);
    }
}
