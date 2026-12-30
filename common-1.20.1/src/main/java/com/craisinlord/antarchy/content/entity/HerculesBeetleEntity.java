package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.block.entity.UndertrialSpawnContext;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.anthology.boss.BossArmor;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.craisinlord.anthology.boss.ground.GroundMarks;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.hercules.HerculesAction;
import com.craisinlord.antarchy.content.entity.hercules.HerculesAnimationController;
import com.craisinlord.antarchy.content.entity.hercules.HerculesFight;
import com.craisinlord.antarchy.content.entity.hercules.HerculesLegs;
import com.craisinlord.antarchy.content.entity.hercules.HerculesMotion;
import com.craisinlord.antarchy.content.entity.hercules.HerculesPath;
import com.craisinlord.antarchy.content.entity.hercules.HerculesRockEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.HerculesBeetleImpactShakePayload;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.craisinlord.anthology.legs.LegPlanter;
import com.craisinlord.anthology.shake.CameraShakeSync;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.AABB;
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

public class HerculesBeetleEntity extends TamableAnimal implements GeoEntity, FlyingAnimal, GlimmerEcho, GroundMarkSource {
    private static final double HORN_CULL_MARGIN = 6.0D;
    private static final double ACTING_CULL_MARGIN = 12.0D;
    private static final EntityDataAccessor<Integer> ANIMATION_STATE =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SADDLED =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLYING =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> KNOCKED_DOWN =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MOUNTED_CHARGE =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> FACING =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> ACTION_START =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> MOTION =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> MARKS =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> STAGE =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HELD_ROCK =
            SynchedEntityData.defineId(HerculesBeetleEntity.class, EntityDataSerializers.INT);

    private static final int LAST_STAGE = 3;
    private static final float[] STAGE_FLOORS = {0.6F, 0.25F};
    private static final float OPENING_DAMAGE_MULTIPLIER = 1.25F;
    private static final float DEFEATED_SHARE = 0.05F;
    private static final float SHAKE_RADIUS = 48.0F;
    private static final float CLIENT_TURN_STEP = 18.0F;
    private static final int DEFEAT_THUD_TICK = 50;
    private static final double SUDDEN_RESET_TICKS = 0.001D;
    private static final int ROCKS_FORGOTTEN_TICKS = 400;

    private static final int ANIM_IDLE = 0;
    private static final int ANIM_WALK = 1;
    private static final int ANIM_FLY = 2;
    private static final int ANIM_CRY = 3;
    private static final int ANIM_ATTACK = 4;
    private static final int ANIM_FLY_ATTACK = 5;
    private static final int ANIM_CHARGE_START = 6;
    private static final int ANIM_CHARGE = 7;
    private static final int ANIM_KNOCKED_DOWN = 8;
    private static final int ANIM_KNOCKED_DOWN_IDLE = 9;
    private static final int ANIM_GET_UP = 10;
    static final int ANIM_OPEN_WINGS = 11;
    private static final int ANIM_CLOSE_WINGS = 12;
    private static final int ANIM_DEATH = 13;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation CRY_ANIM = RawAnimation.begin().thenPlay("cry");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation FLY_ATTACK_ANIM = RawAnimation.begin().thenPlay("fly_attack");
    private static final RawAnimation CHARGE_START_ANIM = RawAnimation.begin().thenPlay("charge_start");
    private static final RawAnimation CHARGE_ANIM = RawAnimation.begin().thenLoop("charge");
    private static final RawAnimation KNOCKED_DOWN_ANIM = RawAnimation.begin().thenPlay("knocked_down");
    private static final RawAnimation KNOCKED_DOWN_IDLE_ANIM = RawAnimation.begin().thenLoop("knocked_down_idle");
    private static final RawAnimation GET_UP_ANIM = RawAnimation.begin().thenPlay("get_up");
    private static final RawAnimation OPEN_WINGS_ANIM = RawAnimation.begin().thenPlay("open_wings");
    private static final RawAnimation CLOSE_WINGS_ANIM = RawAnimation.begin().thenPlay("close_wings");
    private static final RawAnimation QUIRK_ANIM = RawAnimation.begin().thenPlay("quirk");
    private static final RawAnimation DEATH_ANIM = RawAnimation.begin().thenPlayAndHold("death");

    private static final int CRY_TICKS = 40;
    private static final int ATTACK_TICKS = 28;
    private static final int ATTACK_HIT_TICK = 4;
    private static final int FLY_ATTACK_TICKS = 10;
    private static final int FLYING_JAB_COOLDOWN_TICKS = 44;
    private static final int FLY_ATTACK_HIT_TICK = 5;
    private static final int OPEN_WINGS_TICKS = 10;
    private static final int CLOSE_WINGS_TICKS = 5;
    private static final int CHARGE_START_TICKS = 16;
    private static final float FOOD_HEAL_SHARE = 0.15F;
    private static final int KNOCKED_DOWN_TICKS = 30;
    private static final int GET_UP_TICKS = 25;
    private static final int DEATH_TICKS = 30;
    private static final int FLY_SOUND_TICKS = 34;
    private static final int QUIRK_CHANCE = 260;
    private static final int QUIRK_COOLDOWN_TICKS = 100;
    private static final float LEG_BLEND = 0.2F;
    private static final double LEGS_KEEP_UP = 0.45D;
    private static final double RIDER_ATTACHMENT = 0.6D;
    private static final double SEAT_HEIGHT = 1.87D;
    private static final double SEAT_AHEAD = 1.76D;
    private static final double FLYING_SEAT_HEIGHT = 2.25D;
    private static final double FLYING_SEAT_AHEAD = 1.8D;
    private static final int MAX_PLAYER_CHARGE_TICKS = 40;
    private static final int MIN_MOUNTED_CHARGE_TICKS = 40;
    static final int MAX_CHARGE_TICKS = 200;
    private static final int CHARGE_COOLDOWN_TICKS = 200;
    private static final int REGULAR_ATTACK_COOLDOWN_TICKS = 18;
    private static final int CRY_COOLDOWN_TICKS = 120;
    private static final int COMBAT_RESET_TICKS = 60;
    private static final int IMPACT_SHAKE_TICKS = 25;
    private static final int AIRBORNE_ANIMATION_HYSTERESIS_TICKS = 4;
    private static final double FLIGHT_SPEED = 1.38D;
    private static final double GROUND_SPEED = 0.55D;
    private static final int TARGET_MEMORY_TICKS = 600;
    private static final double CHARGE_SPEED = 1.5D;
    private static final double CHARGE_DISTANCE = 10.0D;
    static final double ATTACK_RANGE = 4.5D;
    static final double FLY_ATTACK_RANGE = 5.5D;
    static final double CHARGE_TRIGGER_RANGE = 12.0D;
    private static final EntityDimensions DEFAULT_DIMENSIONS = EntityDimensions.scalable(3.0F, 4.0F);
    private static final double MOUNTED_FLYING_SPEED_MULTIPLIER = 0.052D;
    private static final double MOUNTED_GROUND_BRAKE = 0.6D;
    private static final double MOUNTED_FLIGHT_LIFT = 0.36D;
    private static final int BASE_XP_REWARD = 50;
    private static final int GLIMMER_XP_REWARD = 250;
    private static final double GLIMMER_ABANDON_RANGE = 48.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final int GLIMMER_TRAIL_RECORD_INTERVAL = 2;
    private static final ResourceLocation GLIMMER_LOOT_TABLE = Antarchy.id("entities/hercules_beetle_glimmer");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent =
            new EntityLinkedServerBossEvent(this, Component.translatable("entity.antarchy.hercules_beetle"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);

    private int actionTicks;
    private int actionHitTick;
    int chargeTicksRemaining;
    private double chargeDistanceTravelled;
    private double chargeDistanceTarget;
    int chargeCooldown;
    int attackCooldown;
    int cryCooldown;
    private int flightCooldown;
    private int targetlessTicks;
    private int groundedTicks;
    private int airborneTicks;
    private int mountedChargeTicks;
    private boolean attackDamageApplied;
    private boolean riderJumpPressed;
    private boolean mountedChargeActive;
    boolean combatCryDone;
    private boolean pendingChargeStart;
    private boolean pendingMountedCharge;
    private boolean groundedMountedCharge;
    private int pendingChargeDuration;
    @Nullable
    private UUID attackTargetId;
    private Vec3 chargeDirection = Vec3.ZERO;
    private int glimmerAbandonTicks;
    boolean glimmerFollowUpCharge;
    private final HerculesChargeBlockBreaker chargeBlockBreaker = new HerculesChargeBlockBreaker(this);
    private final HerculesGlimmerTrail glimmerTrailing = new HerculesGlimmerTrail(this);
    private final HerculesMotion motion = new HerculesMotion(this);
    @Nullable
    private final HerculesFight fight;
    private List<GroundMark> marks = List.of();
    private boolean woken;
    private boolean fighting;
    private int quirkCooldown;
    private final LegPlanter legs = new LegPlanter(HerculesLegs.RIG);
    private final boolean[] footUp = new boolean[HerculesLegs.RIG.size()];
    private float legWeight;
    private float legWeightO;

    public HerculesBeetleEntity(EntityType<? extends HerculesBeetleEntity> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FlyingMoveControl(this, 20, true) {
            @Override
            public void tick() {
                super.tick();
                if (!HerculesBeetleEntity.this.isFlying() && HerculesBeetleEntity.this.fightsForReal()) {
                    this.mob.setNoGravity(false);
                    if (!this.mob.horizontalCollision) {
                        this.mob.setYya(0.0F);
                    }
                }
            }
        };
        this.setPathfindingMalus(BlockPathTypes.WATER, -1.0F);
        this.setPathfindingMalus(BlockPathTypes.LAVA, -1.0F);
        this.xpReward = BASE_XP_REWARD;
        this.fight = level instanceof ServerLevel serverLevel ? new HerculesFight(this, serverLevel) : null;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.herculesBeetleHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.herculesBeetleAttackDamage())
                .add(Attributes.MOVEMENT_SPEED, GROUND_SPEED)
                .add(Attributes.FLYING_SPEED, FLIGHT_SPEED)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9D)
                .add(Attributes.ARMOR, 20.0D)
                .add(Attributes.ARMOR_TOUGHNESS, AntarchySettings.herculesBeetleArmorToughness());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            MobSpawnType spawnReason, SpawnGroupData spawnData, @Nullable CompoundTag tag) {
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, this.configuredHealth());
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(this.configuredAttackDamage());
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData, tag);
    }

    public static boolean canSpawn(EntityType<HerculesBeetleEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == MobSpawnType.SPAWN_EGG || spawnReason == MobSpawnType.SPAWNER || UndertrialSpawnContext.isTrialSpawn(spawnReason) || spawnReason == MobSpawnType.COMMAND) {
            return true;
        }
        boolean floorSpawn = level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                && level.isEmptyBlock(pos)
                && level.isEmptyBlock(pos.above());
        boolean ceilingSpawn = level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN)
                && level.isEmptyBlock(pos)
                && level.isEmptyBlock(pos.below());
        return level.getDifficulty() != Difficulty.PEACEFUL && (floorSpawn || ceilingSpawn);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        navigation.setCanOpenDoors(false);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new HerculesCombatGoal(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.75D) {
            @Override
            public boolean canUse() {
                return !HerculesBeetleEntity.this.isKnockedDown()
                        && !HerculesBeetleEntity.this.isLeashed()
                        && !HerculesBeetleEntity.this.isVehicle()
                        && !HerculesBeetleEntity.this.isInBusyAnimation()
                        && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !HerculesBeetleEntity.this.isLeashed()
                        && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16.0F) {
            @Override
            public boolean canUse() {
                return !HerculesBeetleEntity.this.isKnockedDown() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !HerculesBeetleEntity.this.isKnockedDown() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return !HerculesBeetleEntity.this.isKnockedDown() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !HerculesBeetleEntity.this.isKnockedDown() && super.canContinueToUse();
            }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setUnseenMemoryTicks(TARGET_MEMORY_TICKS));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, entity ->
                entity instanceof Player player
                        && !this.isTame()
                        && !this.isKnockedDown()
                        && !player.isCreative()
                        && !player.isSpectator()).setUnseenMemoryTicks(TARGET_MEMORY_TICKS));
        this.targetSelector.addGoal(3, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(4, new OwnerHurtTargetGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ANIMATION_STATE, ANIM_IDLE);
        this.entityData.define(SADDLED, false);
        this.entityData.define(FLYING, false);
        this.entityData.define(KNOCKED_DOWN, false);
        this.entityData.define(MOUNTED_CHARGE, 0);
        this.entityData.define(GLIMMER_ECHO, false);
        this.entityData.define(FACING, 0.0F);
        this.entityData.define(ACTION_START, 0L);
        this.entityData.define(ACTION, HerculesAction.NONE.ordinal());
        this.entityData.define(MOTION, new CompoundTag());
        this.entityData.define(MARKS, new CompoundTag());
        this.entityData.define(STAGE, 1);
        this.entityData.define(HELD_ROCK, -1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide) {
            return;
        }
        if (MARKS.equals(key)) {
            this.marks = GroundMarks.load(this.entityData.get(MARKS));
        } else if (MOTION.equals(key)) {
            this.motion.receive(HerculesPath.load(this.entityData.get(MOTION)));
        } else if (ACTION.equals(key) && this.action().appears()) {
            this.setYawNow(this.entityData.get(FACING));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new HerculesAnimationController(this, this::mainAnimController)
                .triggerableAnim("cry", CRY_ANIM)
                .triggerableAnim("attack", ATTACK_ANIM)
                .triggerableAnim("charge_start", CHARGE_START_ANIM));
        controllers.add(new AnimationController<>(this, "flying_charge_controller", 0, this::flyingChargeAnimController));
        controllers.add(new AnimationController<>(this, "quirk_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("quirk", QUIRK_ANIM));
    }

    public LegPlanter legs() {
        return this.legs;
    }

    public float legWeight(float partialTick) {
        return Mth.lerp(partialTick, this.legWeightO, this.legWeight);
    }

    private boolean legsWanted() {
        if (this.isUnderground() || this.isFlying() || this.gravityDirection() != GravityDirection.DOWN) {
            return false;
        }
        if (this.isActing()) {
            return switch (this.action()) {
                case STANCE, RISEN, SLAM, JAB, WINDUP, SKID, HEAVE, STUCK, HAMMER, THROW -> true;
                default -> false;
            };
        }
        int state = this.getAnimationState();
        return state != ANIM_FLY && state != ANIM_FLY_ATTACK && state != ANIM_CHARGE && state != ANIM_CLOSE_WINGS;
    }

    private void tickLegs() {
        this.legWeightO = this.legWeight;
        double speed = Math.hypot(this.getX() - this.xo, this.getZ() - this.zo);
        float wanted = this.legsWanted() && speed < LEGS_KEEP_UP ? 1.0F : 0.0F;
        this.legWeight = Mth.approach(this.legWeight, wanted, LEG_BLEND);
        if (this.legWeight <= 0.0F) {
            this.legs.reset();
            return;
        }
        this.legs.tick(this, this.yBodyRot);
        this.footfalls();
    }

    private void footfalls() {
        double yaw = Math.toRadians(this.yBodyRot);
        for (int leg = 0; leg < this.footUp.length; leg++) {
            boolean up = this.legs.isStepping(leg);
            if (this.footUp[leg] && !up && this.legWeight >= 1.0F) {
                Vec3 rest = HerculesLegs.RIG.leg(leg).rest();
                double x = this.getX() - rest.x * Math.cos(yaw) - rest.z * Math.sin(yaw);
                double z = this.getZ() - rest.x * Math.sin(yaw) + rest.z * Math.cos(yaw);
                this.level().playLocalSound(x, this.getY(), z, AntarchySoundEvents.HERCULES_BEETLE_STEP.get(), this.getSoundSource(),
                        0.45F, 0.9F + this.random.nextFloat() * 0.2F, false);
            }
            this.footUp[leg] = up;
        }
    }

    private void tickQuirk() {
        if (this.quirkCooldown > 0) {
            this.quirkCooldown--;
            return;
        }
        boolean resting = this.isActing() ? this.action() == HerculesAction.STANCE : this.getAnimationState() == ANIM_IDLE;
        if (!resting || this.isFlying() || this.isKnockedDown() || this.random.nextInt(QUIRK_CHANCE) != 0) {
            return;
        }
        this.quirkCooldown = QUIRK_COOLDOWN_TICKS;
        this.triggerAnim("quirk_controller", "quirk");
        this.playSound(AntarchySoundEvents.HERCULES_BEETLE_WING_QUIRK.get(), 0.8F, 0.95F + this.random.nextFloat() * 0.1F);
    }

    private PlayState mainAnimController(AnimationState<HerculesBeetleEntity> state) {
        if (this.isFlying() && (this.getAnimationState() == ANIM_CHARGE_START || this.getAnimationState() == ANIM_CHARGE)) {
            return state.setAndContinue(FLY_ANIM);
        }
        return switch (this.getAnimationState()) {
            case ANIM_WALK -> state.setAndContinue(WALK_ANIM);
            case ANIM_FLY -> state.setAndContinue(FLY_ANIM);
            case ANIM_CRY -> state.setAndContinue(CRY_ANIM);
            case ANIM_ATTACK -> state.setAndContinue(ATTACK_ANIM);
            case ANIM_FLY_ATTACK -> state.setAndContinue(FLY_ATTACK_ANIM);
            case ANIM_CHARGE_START -> state.setAndContinue(CHARGE_START_ANIM);
            case ANIM_CHARGE -> state.setAndContinue(CHARGE_ANIM);
            case ANIM_KNOCKED_DOWN -> state.setAndContinue(KNOCKED_DOWN_ANIM);
            case ANIM_KNOCKED_DOWN_IDLE -> state.setAndContinue(KNOCKED_DOWN_IDLE_ANIM);
            case ANIM_GET_UP -> state.setAndContinue(GET_UP_ANIM);
            case ANIM_OPEN_WINGS -> state.setAndContinue(OPEN_WINGS_ANIM);
            case ANIM_CLOSE_WINGS -> state.setAndContinue(CLOSE_WINGS_ANIM);
            case ANIM_DEATH -> state.setAndContinue(DEATH_ANIM);
            default -> state.setAndContinue(IDLE_ANIM);
        };
    }

    private PlayState flyingChargeAnimController(AnimationState<HerculesBeetleEntity> state) {
        if (!this.isFlying()) {
            state.resetCurrentAnimation();
            return PlayState.STOP;
        }

        return switch (this.getAnimationState()) {
            case ANIM_CHARGE_START -> state.setAndContinue(CHARGE_START_ANIM);
            case ANIM_CHARGE -> state.setAndContinue(CHARGE_ANIM);
            default -> {
                state.resetCurrentAnimation();
                yield PlayState.STOP;
            }
        };
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void tick() {
        if (!this.isActing()) {
            CavarynBurrowingMobBehavior.moveOutOfBlocks(this);
        }
        super.tick();
        if (!this.level().isClientSide) {
            this.tickFight();
        }
        this.motion.tick();
        if (this.isActing()) {
            this.holdFacing();
        } else {
            if (!this.level().isClientSide && this.fightsForReal() && this.getNavigation().isDone()) {
                this.setYRot(this.yBodyRot);
            }
            CavarynBurrowingMobBehavior.moveOutOfBlocks(this);
        }

        if (this.level().isClientSide) {
            HerculesAction action = this.action();
            boolean stunned = action == HerculesAction.STUCK || action == HerculesAction.FLIP;
            BossVfx.stunStars(this, stunned && action.openingAt(BossClock.now(this.level()) - this.actionStart()) != HerculesAction.Opening.NONE,
                    this.dazedHead(action == HerculesAction.FLIP));
            this.tickLegs();
            return;
        }

        this.syncConfiguredAttributes();

        if (this.isGlimmerEcho()) {
            if (this.isEmpoweredGlimmer()) {
                GlimmerEchoes.tickAmbient(this, 3, 4);
                if (this.isKnockedDown()) {
                    this.glimmerAbandonTicks = 0;
                } else if (this.tickGlimmerAbandonment()) {
                    return;
                }
            } else {
                GlimmerEchoes.tickAmbient(this, 10, 2);
                this.glimmerAbandonTicks = 0;
            }
        }

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }
        if (this.chargeCooldown > 0) {
            this.chargeCooldown--;
        }
        if (this.cryCooldown > 0) {
            this.cryCooldown--;
        }
        if (this.isAlive()) {
            this.tickQuirk();
        }

        if (this.getTarget() == null) {
            if (this.targetlessTicks++ >= COMBAT_RESET_TICKS) {
                this.combatCryDone = false;
            }
        } else {
            this.targetlessTicks = 0;
        }

        if (this.onGround()) {
            this.groundedTicks++;
            this.airborneTicks = 0;
        } else {
            this.groundedTicks = 0;
            this.airborneTicks++;
        }

        this.tickMountedCharge();

        if (this.isDeadOrDying()) {
            this.noPhysics = false;
            this.setAnimationState(ANIM_DEATH);
            this.bossEvent.setProgress(0.0F);
            return;
        }

        this.glimmerTrailing.tickGlimmerTrail();

        if (this.isActing()) {
            if (this.action() == HerculesAction.CHARGE && this.isEmpoweredGlimmer() && this.tickCount % GLIMMER_TRAIL_RECORD_INTERVAL == 0) {
                this.glimmerTrailing.recordGlimmerTrailPoint();
            }
            this.setNoGravity(false);
            this.fallDistance = 0.0F;
            this.tickBossBar();
            return;
        }

        if (this.flightCooldown > 0) {
            this.flightCooldown--;
        }

        if (this.isFlying() && this.tickCount % FLY_SOUND_TICKS == 0) {
            this.playSound(AntarchySoundEvents.HERCULES_BEETLE_FLY.get(), 0.5F, 1.0F);
        }

        if (this.isKnockedDown()) {
            this.tickKnockedDown();
        } else if (this.isLeashed()) {
            if (this.chargeTicksRemaining > 0 || this.isChargeAnimationActive()) {
                this.endChargeState();
                this.glimmerFollowUpCharge = false;
            }
            this.getNavigation().stop();
            this.setTarget(null);
            this.updateAmbientAnimation();
        } else if (this.chargeTicksRemaining > 0 || this.getAnimationState() == ANIM_CHARGE) {
            this.tickCharge();
        } else if (this.isInBusyAnimation()) {
            this.tickBusyAnimation();
        } else {
            this.tickFlightState();
            if (!this.isInBusyAnimation()) {
                this.updateAmbientAnimation();
            }
        }

        if (this.isVehicle()) {
            this.tickMountedMotion();
        }

        boolean airborneCharge = this.chargeTicksRemaining > 0 && !this.groundedMountedCharge;
        this.setNoGravity(this.isFlying() || airborneCharge);
        if (this.isFlying() || airborneCharge) {
            this.fallDistance = 0.0F;
        }

        this.tickBossBar();
    }

    private void tickBossBar() {
        if (this.shouldShowBossBar()) {
            this.bossEvent.setVisible(this.woken || !this.fightsForReal());
            this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        } else {
            this.bossEvent.removeAllPlayers();
        }
    }

    boolean fightsForReal() {
        return !this.isTame()
                && !this.isVehicle()
                && !this.isLeashed()
                && !this.isKnockedDown()
                && !this.isDeadOrDying()
                && !this.isNoAi()
                && this.gravityDirection() == GravityDirection.DOWN;
    }

    private void tickFight() {
        if (!this.fightsForReal()) {
            if (this.fighting && !this.isDeadOrDying()) {
                this.stopFight();
            }
            return;
        }
        this.fighting = true;
        this.raiseStage();
        if (this.getTarget() == null && this.targetlessTicks >= ROCKS_FORGOTTEN_TICKS && !this.isActing() && this.fight.active()) {
            this.fight.cancel();
        }
        this.fight.tick(this.getTarget() != null);
        if (this.isActing()) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, this.motion.following() ? 0.0D : this.getDeltaMovement().y, 0.0D);
        }
    }

    private void stopFight() {
        this.fighting = false;
        this.fight.cancel();
    }

    private void raiseStage() {
        int stage = this.stage();
        while (stage < LAST_STAGE && this.getHealth() <= this.getMaxHealth() * STAGE_FLOORS[stage - 1]) {
            stage++;
        }
        this.entityData.set(STAGE, stage);
    }

    public int stage() {
        return this.entityData.get(STAGE);
    }

    public HerculesAction action() {
        return HerculesAction.byId(this.entityData.get(ACTION));
    }

    public long actionStart() {
        return this.entityData.get(ACTION_START);
    }

    public double actionTick(float partialTick) {
        return BossClock.renderTime(partialTick) - this.actionStart();
    }

    public boolean isActing() {
        return this.action() != HerculesAction.NONE;
    }

    public boolean isUnderground() {
        return this.action() == HerculesAction.UNDER;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(this.isActing() ? ACTING_CULL_MARGIN : HORN_CULL_MARGIN);
    }

    public HerculesMotion motion() {
        return this.motion;
    }

    public void startAction(HerculesAction action, long start) {
        if (!this.isActing()) {
            this.entityData.set(FACING, this.yBodyRot);
            this.setAnimationState(ANIM_IDLE);
        }
        this.entityData.set(ACTION_START, start);
        this.entityData.set(ACTION, action.ordinal());
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
    }

    public void endAction() {
        this.motion.stop();
        this.entityData.set(HELD_ROCK, -1);
        this.entityData.set(ACTION, HerculesAction.NONE.ordinal());
    }

    public void follow(HerculesPath path) {
        this.motion.follow(path);
        this.entityData.set(MOTION, path.save());
    }

    public void stay() {
        this.follow(HerculesMotion.standing(this.level().getGameTime(), this.position()));
    }

    public Vec3 pathEnd() {
        return this.motion.end();
    }

    public Vec3 pathVelocity() {
        return this.motion.velocity();
    }

    public void arriveAt(Vec3 spot, double angle) {
        this.motion.appearAt(spot);
        this.faceNow(angle);
    }

    public void turnRound() {
        this.faceNow(this.facingAngle() + Math.PI);
    }

    public void clearPath() {
        this.entityData.set(MOTION, new CompoundTag());
    }

    public void hold(@Nullable HerculesRockEntity rock) {
        this.entityData.set(HELD_ROCK, rock == null ? -1 : rock.getId());
    }

    @Nullable
    public HerculesRockEntity heldRock() {
        int id = this.entityData.get(HELD_ROCK);
        return id >= 0 && this.level().getEntity(id) instanceof HerculesRockEntity rock ? rock : null;
    }

    public void showMarks(List<GroundMark> shown) {
        this.marks = List.copyOf(shown);
        this.entityData.set(MARKS, GroundMarks.save(shown));
    }

    @Override
    public List<GroundMark> groundMarks() {
        return this.marks;
    }

    public void turnTo(double angle, float maxDegrees) {
        float desired = (float) -Math.toDegrees(angle);
        this.entityData.set(FACING, Mth.wrapDegrees(Mth.approachDegrees(this.entityData.get(FACING), desired, maxDegrees)));
    }

    public void faceNow(double angle) {
        float yaw = Mth.wrapDegrees((float) -Math.toDegrees(angle));
        this.entityData.set(FACING, yaw);
        this.setYawNow(yaw);
    }

    public double facingAngle() {
        return -Math.toRadians(this.isActing() ? this.entityData.get(FACING) : this.yBodyRot);
    }

    private void holdFacing() {
        float facing = this.entityData.get(FACING);
        float yaw = this.level().isClientSide ? Mth.approachDegrees(this.yBodyRot, facing, CLIENT_TURN_STEP) : facing;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    private void setYawNow(float yaw) {
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
    }

    public void sound(SoundEvent sound, float volume, float pitch) {
        this.soundAt(this.position().add(0.0D, 1.0D, 0.0D), sound, volume, pitch);
    }

    public void soundAt(Vec3 at, SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, at.x, at.y, at.z, sound, this.getSoundSource(), volume, pitch);
    }

    public void soundAlong(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this, sound, this.getSoundSource(), volume, pitch);
    }

    private Vec3 dazedHead(boolean onBack) {
        double angle = this.facingAngle();
        double ahead = onBack ? -3.0D : 2.0D;
        return this.position().add(Math.sin(angle) * ahead, onBack ? 3.4D : 3.6D, Math.cos(angle) * ahead);
    }

    public void shake(Vec3 at, float strength, int ticks) {
        if (this.level() instanceof ServerLevel serverLevel) {
            CameraShakeSync.sendNearby(serverLevel, at, strength, ticks, SHAKE_RADIUS);
        }
    }

    public boolean hasWoken() {
        return this.woken;
    }

    public void wake() {
        this.woken = true;
        this.bossEvent.setVisible(true);
    }

    public boolean readyToFight() {
        return this.onGround() && !this.isFlying() && !this.isInBusyAnimation() && !this.isInWater() && !this.isInLava();
    }

    public boolean canRegroup() {
        return !this.isInBusyAnimation();
    }

    public void foldWings() {
        this.setFlying(false);
    }

    public boolean frenzied() {
        return this.isEmpoweredGlimmer() && this.getHealth() <= this.getMaxHealth() * 0.5F;
    }

    public double fightPace() {
        return this.isEmpoweredGlimmer() ? Mth.clamp(AntarchySettings.glimmerHerculesBeetleCooldownMultiplier(), 0.25D, 1.0D) : 1.0D;
    }

    public boolean isSpent() {
        return this.getHealth() <= Math.max(1.0F, this.getMaxHealth() * DEFEATED_SHARE) + 0.5F;
    }

    public void crush() {
        float left = Math.max(1.0F, this.getMaxHealth() * DEFEATED_SHARE);
        if (this.getHealth() > left) {
            this.setHealth(left);
        }
        this.enterKnockedDown();
        this.actionTicks = 0;
        this.setAnimationState(ANIM_KNOCKED_DOWN_IDLE);
    }

    private void tickKnockedDown() {
        this.getNavigation().stop();
        Vec3 motion = this.toLocal(this.getDeltaMovement());
        this.setDeltaMovement(this.toWorld(0.0D, Math.min(motion.y, 0.0D), 0.0D));
        if (this.getAnimationState() == ANIM_KNOCKED_DOWN && this.actionTicks > 0) {
            this.actionTicks--;
            if (this.actionTicks <= 0) {
                this.setAnimationState(ANIM_KNOCKED_DOWN_IDLE);
            }
        } else if (this.getAnimationState() != ANIM_KNOCKED_DOWN_IDLE) {
            this.setAnimationState(ANIM_KNOCKED_DOWN_IDLE);
        }
    }

    private void tickBusyAnimation() {
        this.getNavigation().stop();
        if (this.getTarget() != null) {
            this.getLookControl().setLookAt(this.getTarget(), 25.0F, 20.0F);
        }

        int state = this.getAnimationState();
        if (state == ANIM_ATTACK || state == ANIM_FLY_ATTACK) {
            int elapsed = (state == ANIM_ATTACK ? ATTACK_TICKS : FLY_ATTACK_TICKS) - this.actionTicks;
            if (!this.attackDamageApplied && elapsed >= this.actionHitTick) {
                this.attackDamageApplied = true;
                this.performRegularAttack(state == ANIM_FLY_ATTACK);
            }
        }

        if (this.actionTicks > 0) {
            this.actionTicks--;
        }
        if (this.actionTicks > 0) {
            return;
        }

        switch (state) {
            case ANIM_OPEN_WINGS -> {
                this.setFlying(true);
                if (this.getControllingPassenger() instanceof Player) {
                    Vec3 motion = this.toLocal(this.getDeltaMovement());
                    this.setDeltaMovement(this.toWorld(motion.x, Math.max(motion.y, MOUNTED_FLIGHT_LIFT), motion.z));
                    this.hasImpulse = true;
                }
                if (this.pendingChargeStart) {
                    this.pendingChargeStart = false;
                    this.beginChargeStart();
                    return;
                }
            }
            case ANIM_CLOSE_WINGS -> this.setFlying(false);
            case ANIM_CHARGE_START -> this.beginChargeLoop();
            case ANIM_GET_UP -> this.setAnimationState(this.isFlying() ? ANIM_FLY : ANIM_IDLE);
            default -> {
            }
        }

        this.updateAmbientAnimation();
    }

    private void tickCharge() {
        if (this.chargeTicksRemaining <= 0) {
            this.endChargeState();
            this.glimmerFollowUpCharge = false;
            return;
        }
        if (this.getAnimationState() != ANIM_CHARGE) {
            this.setAnimationState(ANIM_CHARGE);
        }
        if (!this.groundedMountedCharge) {
            this.setFlying(true);
            this.setNoGravity(true);
        }
        this.noPhysics = this.chargeBlockBreaker.breaksBlocks();
        this.fallDistance = 0.0F;

        double remainingDistance = Math.max(0.0D, this.chargeDistanceTarget - this.chargeDistanceTravelled);
        if (remainingDistance <= 0.0D) {
            this.finishChargeImpact();
            return;
        }

        Vec3 move = this.chargeDirection.scale(Math.min(CHARGE_SPEED, remainingDistance));
        Vec3 nextPosition = this.position().add(move);
        if (this.chargeBlockBreaker.blocksChargePath(nextPosition)) {
            this.finishChargeImpact();
            return;
        }

        this.chargeBlockBreaker.breakBlocksForChargePath(nextPosition);
        this.setDeltaMovement(move);
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.lookInDirection(this.chargeDirection);

        this.chargeDistanceTravelled += move.length();
        this.chargeTicksRemaining--;
        if (this.isEmpoweredGlimmer() && this.chargeTicksRemaining % GLIMMER_TRAIL_RECORD_INTERVAL == 0) {
            this.glimmerTrailing.recordGlimmerTrailPoint();
        }
        if (this.chargeDistanceTravelled >= this.chargeDistanceTarget || this.chargeTicksRemaining <= 0) {
            this.finishChargeImpact();
        }
    }

    private void tickFlightState() {
        if (this.isVehicle() || !this.isFlying() || this.getTarget() != null) {
            return;
        }
        boolean landed = this.onGround() && this.groundedTicks > 10;
        boolean leftHovering = this.isTame() && !this.onGround() && this.tickCount % 5 == 0 && this.hoversOverGround();
        if (landed || leftHovering) {
            this.requestFlightStop();
        }
    }

    private void tickMountedMotion() {
        if (!(this.getControllingPassenger() instanceof Player rider) || this.isKnockedDown()) {
            return;
        }
        if (this.chargeTicksRemaining > 0 || this.getAnimationState() == ANIM_CHARGE_START || this.getAnimationState() == ANIM_OPEN_WINGS) {
            return;
        }

        this.setYRot(rider.getYHeadRot());
        this.yHeadRot = this.getYRot();
        this.yBodyRot = this.getYRot();
        if (this.isFlying()) {
            this.setNoGravity(true);
            this.noPhysics = false;
            this.fallDistance = 0.0F;
            Vec3 motion = this.toLocal(this.getDeltaMovement());
            if (this.onGround() && motion.y <= 0.0D) {
                this.setDeltaMovement(this.toWorld(motion.x, MOUNTED_FLIGHT_LIFT, motion.z));
                this.hasImpulse = true;
            }
        } else {
            this.setNoGravity(false);
            this.noPhysics = false;
        }
    }

    private void updateAmbientAnimation() {
        if (this.isKnockedDown()) {
            this.setAnimationState(ANIM_KNOCKED_DOWN_IDLE);
            return;
        }
        if (this.isFlying() || this.airborneTicks > AIRBORNE_ANIMATION_HYSTERESIS_TICKS) {
            this.setAnimationState(ANIM_FLY);
            return;
        }
        if (!this.onGround()) {
            return;
        }
        if (this.getControllingPassenger() instanceof Player rider) {
            boolean riderMoving = Math.abs(rider.zza) > 0.05F || Math.abs(rider.xxa) > 0.05F;
            if (riderMoving) {
                this.setAnimationState(ANIM_WALK);
                return;
            }
        }
        Vec3 motion = this.getDeltaMovement();
        boolean moving = motion.horizontalDistanceSqr() > 0.0025D;
        this.setAnimationState(moving ? ANIM_WALK : ANIM_IDLE);
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        if (!this.isFlying()) {
            return new Vec3(player.xxa * 0.22D, 0.0D, player.zza);
        }

        double vertical = 0.0D;
        if (this.riderJumpPressed) {
            vertical += 0.18D;
        }
        if (player.zza > 0.0F && player.getXRot() < -5.0F) {
            vertical += 0.16D;
        } else if (player.zza > 0.0F && player.getXRot() > 20.0F) {
            vertical -= 0.16D;
        }

        return new Vec3(player.xxa * 0.22D, vertical, player.zza);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        if (this.isFlying()) {
            return (float) (this.getAttributeValue(Attributes.FLYING_SPEED) * MOUNTED_FLYING_SPEED_MULTIPLIER);
        }
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    private void syncConfiguredAttributes() {
        float previousMaxHealth = this.getMaxHealth();
        Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(this.configuredHealth());
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(this.configuredAttackDamage());
        float maxHealth = this.getMaxHealth();
        if (this.isGlimmerEcho() && previousMaxHealth > 0.0F && maxHealth != previousMaxHealth && this.isAlive()) {
            this.setHealth(Math.min(maxHealth, this.getHealth() * (maxHealth / previousMaxHealth)));
        } else if (this.getHealth() > maxHealth) {
            this.setHealth(maxHealth);
        }
    }

    private double configuredHealth() {
        double health = AntarchySettings.herculesBeetleHealth();
        return this.isEmpoweredGlimmer() ? health * AntarchySettings.glimmerHerculesBeetleHealthMultiplier() : health;
    }

    private double configuredAttackDamage() {
        return AntarchySettings.herculesBeetleAttackDamage() * this.glimmerEchoDamageMultiplier();
    }

    boolean isEmpoweredGlimmer() {
        return this.isGlimmerEcho() && !this.isTame();
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        this.xpReward = glimmerEcho && !this.isTame() ? GLIMMER_XP_REWARD : BASE_XP_REWARD;
        this.bossEvent.setName(this.getDisplayName());
        this.bossEvent.setColor(glimmerEcho ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.RED);
    }

    @Override
    public float glimmerEchoDamageMultiplier() {
        return this.isEmpoweredGlimmer() ? (float) AntarchySettings.glimmerHerculesBeetleDamageMultiplier() : 1.0F;
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.hercules_beetle.glimmer") : super.getTypeName();
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return this.isEmpoweredGlimmer() ? GLIMMER_LOOT_TABLE : super.getDefaultLootTable();
    }

    float chargeRollChance() {
        if (!this.isEmpoweredGlimmer()) {
            return 0.015F;
        }
        double multiplier = Math.max(0.1D, AntarchySettings.glimmerHerculesBeetleCooldownMultiplier());
        return (float) (0.015D / multiplier);
    }

    private int scaledCooldown(int ticks) {
        if (!this.isEmpoweredGlimmer()) {
            return ticks;
        }
        return Math.max(10, (int) Math.round(ticks * AntarchySettings.glimmerHerculesBeetleCooldownMultiplier()));
    }

    private boolean tickGlimmerAbandonment() {
        if (this.tickCount % 20 != 0) {
            return false;
        }
        if (GlimmerEchoes.hasPlayerWithin(this, GLIMMER_ABANDON_RANGE)) {
            this.glimmerAbandonTicks = 0;
            return false;
        }
        this.glimmerAbandonTicks += 20;
        if (this.glimmerAbandonTicks < GLIMMER_ABANDON_TICKS) {
            return false;
        }
        GlimmerEchoes.fadeAway(this);
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= (1.0F - (float) AntarchySettings.bossMagicWardReductionFraction());
        }
        if (source.is(DamageTypeTags.IS_FALL)) {
            return false;
        }
        boolean bypasses = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!bypasses && this.isUnderground()) {
            return false;
        }
        if (this.isActing() && this.action().openingAt(BossClock.now(this.level()) - this.actionStart()) != HerculesAction.Opening.NONE) {
            amount *= OPENING_DAMAGE_MULTIPLIER;
        }

        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            amount *= 0.5F;
        }

        boolean lastLegs = !source.is(DamageTypes.GENERIC_KILL) && (bypasses || !this.fightsForReal() || this.stage() >= LAST_STAGE);
        if (!this.level().isClientSide && !this.isTame() && !this.isKnockedDown() && !this.isDeadOrDying() && lastLegs) {
            float knockThreshold = Math.max(1.0F, this.getMaxHealth() * DEFEATED_SHARE);
            if (this.getHealth() - amount <= knockThreshold) {
                float allowedDamage = Math.max(0.0F, this.getHealth() - knockThreshold);
                if (!bypasses && this.action().holdsFloor()) {
                    return allowedDamage > 0.0F && super.hurt(source, allowedDamage);
                }
                boolean hurt = allowedDamage <= 0.0F || super.hurt(source, allowedDamage);
                if (hurt && this.isAlive()) {
                    this.enterKnockedDown();
                }
                return hurt;
            }
        }

        return super.hurt(source, amount);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float preHealth = this.getHealth();
        super.actuallyHurt(source, amount);
        if (!this.fightsForReal()) {
            BossCombatUtil.clampHalfHealthCrossing(this, preHealth, source);
            return;
        }
        int stage = this.stage();
        if (stage < LAST_STAGE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            float limit = this.getMaxHealth() * STAGE_FLOORS[stage - 1];
            if (preHealth > limit && this.getHealth() < limit) {
                this.setHealth(limit);
            }
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (super.isInvulnerableTo(source)) {
            return true;
        }
        if (this.isTame()) {
            return false;
        }
        return BossCombatUtil.isOutOfDamageRange(this, AntarchySettings.herculesBeetleDamageRange());
    }

    private void enterKnockedDown() {
        if (this.isKnockedDown()) {
            return;
        }
        if (this.fight != null) {
            this.stopFight();
        }
        this.setKnockedDown(true);
        this.setFlying(false);
        this.setNoGravity(false);
        this.noPhysics = false;
        this.pendingChargeStart = false;
        this.groundedMountedCharge = false;
        this.glimmerFollowUpCharge = false;
        this.chargeTicksRemaining = 0;
        this.attackCooldown = 0;
        this.getNavigation().stop();
        this.setTarget(null);
        this.setDeltaMovement(Vec3.ZERO);
        this.actionTicks = KNOCKED_DOWN_TICKS;
        this.setAnimationState(ANIM_KNOCKED_DOWN);
        this.playSound(AntarchySoundEvents.HERCULES_BEETLE_KNOCKED_DOWN.get(), 1.2F, 0.9F);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (this.isKnockedDown() && this.isFood(stack)) {
            if (!this.level().isClientSide) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (this.random.nextInt(3) == 0) {
                    this.setTame(true);
                    this.setOwnerUUID(player.getUUID());
                    this.xpReward = BASE_XP_REWARD;
                    if (player instanceof ServerPlayer serverPlayer) {
                        CriteriaTriggers.TAME_ANIMAL.trigger(serverPlayer, this);
                    }
                    this.setKnockedDown(false);
                    this.heal(this.getMaxHealth());
                    this.setTarget(null);
                    this.actionTicks = GET_UP_TICKS;
                    this.setAnimationState(ANIM_GET_UP);
                    this.level().broadcastEntityEvent(this, (byte) 7);
                    this.bossEvent.removeAllPlayers();
                } else {
                    this.level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (this.isTame()) {
            if (this.isFood(stack) && this.getHealth() < this.getMaxHealth()) {
                if (!this.level().isClientSide) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    this.heal(this.getMaxHealth() * FOOD_HEAL_SHARE);
                    this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.7F);
                    this.level().broadcastEntityEvent(this, (byte) 7);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            if (!this.hasSaddle() && stack.is(Items.SADDLE) && this.isOwnedBy(player)) {
                if (!this.level().isClientSide) {
                    this.setSaddled(true);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    this.playSound(SoundEvents.HORSE_SADDLE, 1.0F, 1.0F);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            if (this.hasSaddle() && stack.isEmpty() && player.isShiftKeyDown() && this.isOwnedBy(player) && !player.isPassengerOfSameVehicle(this)) {
                if (!this.level().isClientSide) {
                    this.setSaddled(false);
                    this.spawnAtLocation(new ItemStack(Items.SADDLE));
                    this.playSound(SoundEvents.HORSE_SADDLE, 1.0F, 0.8F);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            if (this.hasSaddle() && stack.isEmpty() && this.isOwnedBy(player) && !player.isPassengerOfSameVehicle(this) && !this.isKnockedDown()) {
                if (!this.level().isClientSide) {
                    player.startRiding(this);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
        }

        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(AntarchyTags.Items.HERCULES_BEETLE_FOOD);
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    public boolean hasSaddle() {
        return this.entityData.get(SADDLED);
    }

    public void setSaddled(boolean saddled) {
        this.entityData.set(SADDLED, saddled);
    }

    private void setFlying(boolean flying) {
        if (this.entityData.get(FLYING) != flying) {
            this.entityData.set(FLYING, flying);
            this.refreshDimensions();
        }
    }

    private void startMountedFlight() {
        this.pendingChargeStart = false;
        this.setFlying(true);
        this.setNoGravity(true);
        this.noPhysics = false;
        this.fallDistance = 0.0F;
        this.groundedTicks = 0;
        Vec3 motion = this.toLocal(this.getDeltaMovement());
        this.setDeltaMovement(this.toWorld(motion.x, Math.max(motion.y, MOUNTED_FLIGHT_LIFT), motion.z));
        this.hasImpulse = true;
        this.setAnimationState(ANIM_FLY);
    }

    private void stopMountedFlight() {
        this.setFlying(false);
        this.setNoGravity(false);
        this.noPhysics = false;
        this.fallDistance = 0.0F;
        this.flightCooldown = 8;
        this.updateAmbientAnimation();
    }

    public boolean isKnockedDown() {
        return this.entityData.get(KNOCKED_DOWN);
    }

    private void setKnockedDown(boolean knockedDown) {
        this.entityData.set(KNOCKED_DOWN, knockedDown);
    }

    @Override
    public double getBoneResetTime() {
        return this.action().appears() ? SUDDEN_RESET_TICKS : GeoEntity.super.getBoneResetTime();
    }

    public int getAnimationState() {
        return this.entityData.get(ANIMATION_STATE);
    }

    private void setAnimationState(int animationState) {
        if (this.entityData.get(ANIMATION_STATE) != animationState) {
            this.entityData.set(ANIMATION_STATE, animationState);
            String trigger = switch (animationState) {
                case ANIM_CRY -> "cry";
                case ANIM_ATTACK -> "attack";
                case ANIM_CHARGE_START -> "charge_start";
                default -> null;
            };
            if (trigger != null) {
                this.triggerAnim("main_controller", trigger);
            }
        }
    }

    boolean isInBusyAnimation() {
        int state = this.getAnimationState();
        return this.isActing()
                || state == ANIM_CRY
                || state == ANIM_ATTACK
                || state == ANIM_FLY_ATTACK
                || state == ANIM_CHARGE_START
                || state == ANIM_CHARGE
                || state == ANIM_OPEN_WINGS
                || state == ANIM_CLOSE_WINGS
                || state == ANIM_GET_UP
                || state == ANIM_KNOCKED_DOWN;
    }

    void requestFlightStart() {
        if (this.isFlying()
                || this.isKnockedDown()
                || this.getAnimationState() == ANIM_OPEN_WINGS
                || this.getAnimationState() == ANIM_CHARGE
                || this.getAnimationState() == ANIM_CHARGE_START
                || !this.onGround() && !(this.isInWater() && this.fightsForReal())
                || this.flightCooldown > 0) {
            return;
        }
        this.setAnimationState(ANIM_OPEN_WINGS);
        this.actionTicks = OPEN_WINGS_TICKS;
    }

    void requestFlightStop() {
        if (!this.isFlying() || this.getAnimationState() == ANIM_CLOSE_WINGS || this.isInBusyAnimation()) {
            return;
        }
        this.setAnimationState(ANIM_CLOSE_WINGS);
        this.actionTicks = CLOSE_WINGS_TICKS;
        this.flightCooldown = 8;
    }

    void startCry() {
        this.setAnimationState(ANIM_CRY);
        this.actionTicks = CRY_TICKS;
        this.cryCooldown = this.scaledCooldown(CRY_COOLDOWN_TICKS);
        this.combatCryDone = true;
        this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, this.isEmpoweredGlimmer() ? 2 : 1));
        this.playSound(AntarchySoundEvents.HERCULES_BEETLE_CRY.get(), 1.5F, 0.7F);
    }

    void startRegularAttack(boolean flyingAttack, @Nullable LivingEntity target) {
        this.setAnimationState(flyingAttack ? ANIM_FLY_ATTACK : ANIM_ATTACK);
        this.actionTicks = flyingAttack ? FLY_ATTACK_TICKS : ATTACK_TICKS;
        this.actionHitTick = flyingAttack ? FLY_ATTACK_HIT_TICK : ATTACK_HIT_TICK;
        this.attackDamageApplied = false;
        this.attackTargetId = target == null ? null : target.getUUID();
        this.attackCooldown = this.scaledCooldown(REGULAR_ATTACK_COOLDOWN_TICKS);
    }

    void startFlyingJab(LivingEntity target) {
        this.attackCooldown = this.scaledCooldown(FLYING_JAB_COOLDOWN_TICKS);
        this.setAnimationState(ANIM_FLY_ATTACK);
        this.actionTicks = FLY_ATTACK_TICKS;
        this.attackDamageApplied = true;
        this.fight.jab(target, FLY_ATTACK_HIT_TICK);
    }

    private void performRegularAttack(boolean flyingAttack) {
        LivingEntity target = this.attackTargetId == null ? null : this.findNearbyLivingEntity(this.attackTargetId);
        double knockback = flyingAttack ? 1.0D : 0.7D;
        boolean hit = target != null && this.distanceToSqr(target) <= 49.0D && this.hurtAndLaunchTarget(target, knockback);
        if (!hit) {
            for (LivingEntity candidate : this.getFrontTargets(flyingAttack ? 6.0D : 5.0D, 2.5D)) {
                if (this.hurtAndLaunchTarget(candidate, knockback)) {
                    break;
                }
            }
        }
        this.playSound(AntarchySoundEvents.HERCULES_BEETLE_ATTACK.get(), 1.2F, flyingAttack ? 1.1F : 0.9F);
    }

    public float pierce(LivingEntity victim, DamageSource source, float damage) {
        if (this.isTame() || !(this.level() instanceof ServerLevel serverLevel)) {
            return damage;
        }
        return BossArmor.soften(serverLevel, victim, source, damage, 1.0D - AntarchySettings.herculesBeetleArmorPierce(), AntarchySettings.herculesBeetleMostHealthPerHit());
    }

    private boolean hurtAndLaunchTarget(LivingEntity target, double knockback) {
        if (!(this.level() instanceof ServerLevel serverLevel) || !this.canHarm(target)) {
            return false;
        }
        DamageSource source = AntarchyDamageSources.herculesBeetleObliteration(serverLevel, this);
        float damage = this.pierce(target, source, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (!target.hurt(source, damage)) {
            return false;
        }
        this.launch(target, this.getLookAngle(), knockback, 1.25D);
        return true;
    }

    private void launch(LivingEntity target, Vec3 fallbackDirection, double strength, double lift) {
        Vec3 push = this.toLocalPlane(target.position().subtract(this.position()));
        if (push.lengthSqr() < 1.0E-4D) {
            push = this.toLocalPlane(fallbackDirection);
        }
        push = push.normalize().scale(strength);
        target.setDeltaMovement(target.getDeltaMovement().add(this.toWorld(push.x, lift, push.z)));
        target.hurtMarked = true;
    }

    void startCharge(Vec3 direction, int durationTicks, boolean mountedCharge) {
        Vec3 horizontal = this.toLocalPlane(direction);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = this.toLocalPlane(this.getLookAngle());
        }
        this.chargeDirection = this.toWorld(horizontal.normalize());
        this.pendingChargeDuration = Mth.clamp(durationTicks, MIN_MOUNTED_CHARGE_TICKS, MAX_CHARGE_TICKS);
        this.pendingMountedCharge = mountedCharge;

        if (!this.isFlying() && !mountedCharge) {
            this.pendingChargeStart = true;
            this.requestFlightStart();
            if (this.getAnimationState() != ANIM_OPEN_WINGS) {
                this.pendingChargeStart = false;
            }
            return;
        }
        this.beginChargeStart();
    }

    private void beginChargeStart() {
        this.setAnimationState(ANIM_CHARGE_START);
        this.actionTicks = CHARGE_START_TICKS;
        this.playSound(AntarchySoundEvents.HERCULES_BEETLE_CHARGE_START.get(), 1.3F, 0.7F);
    }

    private void beginChargeLoop() {
        this.setAnimationState(ANIM_CHARGE);
        this.chargeTicksRemaining = this.pendingChargeDuration;
        this.chargeDistanceTravelled = 0.0D;
        this.chargeDistanceTarget = CHARGE_DISTANCE;
        this.chargeCooldown = this.scaledCooldown(CHARGE_COOLDOWN_TICKS);
        this.pendingChargeDuration = 0;
        this.groundedMountedCharge = this.pendingMountedCharge && !this.isFlying();
        this.pendingMountedCharge = false;
        if (!this.groundedMountedCharge) {
            this.setFlying(true);
        }
    }

    private void finishChargeImpact() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        this.setDeltaMovement(Vec3.ZERO);

        AABB impactBox = this.getBoundingBox().inflate(3.0D, 2.0D, 3.0D);
        float damage = (float) AntarchySettings.herculesBeetleChargeDamage() * this.glimmerEchoDamageMultiplier();
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, impactBox, this::canHarm)) {
            DamageSource source = AntarchyDamageSources.herculesBeetleObliteration(serverLevel, this);
            if (victim.hurt(source, this.pierce(victim, source, damage))) {
                this.launch(victim, this.chargeDirection, 1.25D, 0.9D);
            }
        }

        this.chargeBlockBreaker.breakBlocksForChargeImpact();
        if (this.isEmpoweredGlimmer()) {
            this.glimmerTrailing.recordGlimmerTrailPoint();
        }
        this.playSound(SoundEvents.GENERIC_EXPLODE, 1.6F, 0.75F);
        serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.EXPLOSION), this.getX(), this.getY() + 0.8D, this.getZ(), 4, 1.5D, 0.5D, 1.5D, 0.0D);
        serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.CRIT), this.getX(), this.getY() + 0.8D, this.getZ(), 20, 2.0D, 0.6D, 2.0D, 0.08D);
        this.broadcastImpactShake(serverLevel);

        this.endChargeState();
        this.glimmerTrailing.tryGlimmerFollowUpCharge();
    }

    private void endChargeState() {
        this.chargeTicksRemaining = 0;
        this.groundedMountedCharge = false;
        this.noPhysics = false;
        this.setAnimationState(this.isFlying() ? ANIM_FLY : ANIM_IDLE);
        if (!this.isVehicle() && this.isFlying() && this.hasGroundBelow()) {
            this.requestFlightStop();
        }
    }

    private boolean hasGroundBelow() {
        return !this.level().noCollision(this, this.getBoundingBox().move(this.toWorld(0.0D, -0.2D, 0.0D)));
    }

    boolean overGround() {
        return this.isDryFloor(GroundSurface.height(this.level(), this.getBlockX(), this.getBlockZ(), this.getY()));
    }

    private boolean hoversOverGround() {
        double ground = Double.NaN;
        // the search only reaches a few blocks down and he can hover higher than that
        for (double y = this.getY(); Double.isNaN(ground) && y > this.level().getMinBuildHeight(); y -= GroundSurface.REACH_DOWN) {
            ground = GroundSurface.height(this.level(), this.getBlockX(), this.getBlockZ(), y);
        }
        return this.isDryFloor(ground);
    }

    private boolean isDryFloor(double ground) {
        return !Double.isNaN(ground) && this.level().getFluidState(BlockPos.containing(this.getX(), ground + 0.01D, this.getZ())).isEmpty();
    }

    private void broadcastImpactShake(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) <= SHAKE_RADIUS * SHAKE_RADIUS) {
                AntarchyNetwork.sendToPlayer(player, new HerculesBeetleImpactShakePayload(IMPACT_SHAKE_TICKS));
            }
        }
    }

    public void setRiderJumpPressed(boolean riderJumpPressed) {
        this.riderJumpPressed = riderJumpPressed;
    }

    public int getMountedCharge() {
        return this.entityData.get(MOUNTED_CHARGE);
    }

    public void handleMountedRegularAttack(ServerPlayer player) {
        if (!this.canPlayerControl(player) || this.attackCooldown > 0 || this.isKnockedDown() || this.isInBusyAnimation() || this.chargeTicksRemaining > 0) {
            return;
        }
        LivingEntity target = this.findFrontTarget(6.0D, 3.0D);
        this.startRegularAttack(this.isFlying(), target);
    }

    public void toggleMountedFlight(ServerPlayer player) {
        if (!this.canPlayerControl(player) || this.isKnockedDown() || this.chargeTicksRemaining > 0 || this.isInBusyAnimation()) {
            return;
        }
        if (this.isFlying()) {
            this.stopMountedFlight();
            return;
        }
        this.startMountedFlight();
    }

    public void startMountedCharge(ServerPlayer player) {
        if (!this.canPlayerControl(player) || this.chargeCooldown > 0 || this.isKnockedDown() || this.isInBusyAnimation() || this.chargeTicksRemaining > 0) {
            this.resetMountedChargeState();
            return;
        }
        this.mountedChargeActive = true;
    }

    public void cancelMountedCharge(ServerPlayer player) {
        if (this.canPlayerControl(player)) {
            this.resetMountedChargeState();
        }
    }

    public void releaseMountedCharge(ServerPlayer player) {
        if (!this.canPlayerControl(player)) {
            this.resetMountedChargeState();
            return;
        }
        if (!this.mountedChargeActive) {
            return;
        }

        int clamped = Mth.clamp(this.mountedChargeTicks, 0, MAX_PLAYER_CHARGE_TICKS);
        this.resetMountedChargeState();
        if (this.chargeCooldown > 0 || this.isKnockedDown() || this.isInBusyAnimation() || this.chargeTicksRemaining > 0 || clamped <= 0) {
            return;
        }

        int duration = MIN_MOUNTED_CHARGE_TICKS + Mth.floor((MAX_CHARGE_TICKS - MIN_MOUNTED_CHARGE_TICKS) * (clamped / (float) MAX_PLAYER_CHARGE_TICKS));
        this.startCharge(player.getLookAngle(), duration, true);
    }

    private boolean canPlayerControl(ServerPlayer player) {
        return this.isTame()
                && this.hasSaddle()
                && player.getVehicle() == this
                && this.getControllingPassenger() == player;
    }

    @Override
    public boolean isControlledByLocalInstance() {
        if (this.level().isClientSide && this.isChargeAnimationActive()) {
            return false;
        }
        return super.isControlledByLocalInstance();
    }

    boolean isChargeAnimationActive() {
        int state = this.getAnimationState();
        return state == ANIM_CHARGE_START || state == ANIM_CHARGE;
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        if (!this.isTame() || !this.hasSaddle()) {
            return null;
        }
        Entity passenger = this.getFirstPassenger();
        return passenger instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (this.hasPassenger(passenger)) {
            Vec3 localForward = this.toLocalPlane(this.getLookAngle());
            Vec3 forward = localForward.lengthSqr() > 1.0E-4D ? this.toWorld(localForward.normalize()) : this.toWorld(0.0D, 0.0D, 1.0D);
            boolean flying = this.isFlying();
            double yOffset = (flying ? FLYING_SEAT_HEIGHT : SEAT_HEIGHT) - RIDER_ATTACHMENT;
            double forwardOffset = flying ? FLYING_SEAT_AHEAD : SEAT_AHEAD;
            Vec3 seatOffset = forward.scale(forwardOffset).add(this.toWorld(0.0D, yOffset, 0.0D));
            moveFunction.accept(
                    passenger,
                    this.getX() + seatOffset.x,
                    this.getY() + seatOffset.y,
                    this.getZ() + seatOffset.z
            );
        }
    }

    @Override
    public boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty();
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.motion.following()) {
            this.calculateEntityAnimation(false);
            return;
        }
        if (this.isActing()) {
            super.travel(Vec3.ZERO);
            return;
        }
        if (!(this.getControllingPassenger() instanceof Player rider) || !this.isVehicle() || this.isKnockedDown()) {
            super.travel(travelVector);
            return;
        }

        this.setYRot(rider.getYHeadRot());
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();

        Vec3 riddenInput = this.getRiddenInput(rider, travelVector);
        this.setSpeed(this.getRiddenSpeed(rider));

        if (!this.isFlying()) {
            super.travel(new Vec3(riddenInput.x, travelVector.y, riddenInput.z));

            if (Math.abs(rider.zza) < 0.05F && Math.abs(rider.xxa) < 0.05F && this.onGround()) {
                Vec3 dampedMotion = this.toLocal(this.getDeltaMovement());
                this.setDeltaMovement(this.toWorld(dampedMotion.x * MOUNTED_GROUND_BRAKE, dampedMotion.y, dampedMotion.z * MOUNTED_GROUND_BRAKE));
            }
        } else {
            Vec3 motion = this.toLocal(this.getDeltaMovement());
            this.moveRelative(this.getSpeed(), new Vec3(riddenInput.x, 0.0D, riddenInput.z));
            Vec3 moved = this.toLocal(this.getDeltaMovement());
            motion = new Vec3(moved.x, motion.y + riddenInput.y, moved.z);
            this.setDeltaMovement(this.toWorld(motion));
            this.move(MoverType.SELF, this.getDeltaMovement());
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (!this.motion.skipServerPosition(x, y, z)) {
            super.lerpTo(x, y, z, yRot, xRot, steps, teleport);
        }
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!this.isActing()) {
            super.knockback(strength, x, z);
        }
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
    public boolean isPickable() {
        return !this.isUnderground() && super.isPickable();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return !this.isUnderground() && super.canBeHitByProjectile();
    }

    @Override
    public void die(DamageSource source) {
        if (this.fight != null && this.fighting) {
            this.stopFight();
        }
        super.die(source);
        if (this.level().isClientSide || !this.dead) {
            return;
        }
        if (this.hasSaddle()) {
            this.setSaddled(false);
            this.spawnAtLocation(new ItemStack(Items.SADDLE));
        }
        this.setFlying(false);
        this.setNoGravity(false);
        this.noPhysics = false;
        if (this.diesSlowly()) {
            this.startAction(HerculesAction.DEFEAT, this.level().getGameTime());
            this.sound(AntarchySoundEvents.HERCULES_BEETLE_DEATH.get(), 2.4F, 0.75F);
        }
    }

    private boolean diesSlowly() {
        return !this.isTame() && this.gravityDirection() == GravityDirection.DOWN;
    }

    @Override
    protected void tickDeath() {
        if (!this.diesSlowly()) {
            this.deathTime++;
            if (this.deathTime >= DEATH_TICKS && !this.level().isClientSide && !this.isRemoved()) {
                this.level().broadcastEntityEvent(this, (byte) 60);
                this.remove(RemovalReason.KILLED);
            }
            return;
        }
        this.deathTime++;
        if (this.level().isClientSide) {
            return;
        }
        if (this.deathTime == DEFEAT_THUD_TICK) {
            this.fight.thud();
        }
        if (this.deathTime >= HerculesAction.DEFEAT_LENGTH) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (this.attackCooldown > 0 || this.isKnockedDown()) {
            return false;
        }
        if (target instanceof LivingEntity livingTarget) {
            this.startRegularAttack(this.isFlying(), livingTarget);
            return true;
        }
        return super.doHurtTarget(target);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean isFlying() {
        return this.entityData.get(FLYING);
    }

    @Override
    public float maxUpStep() {
        return this.isFlying() ? 0.6F : 1.5F;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return DEFAULT_DIMENSIONS;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (this.isPackmate(target)) {
            return false;
        }
        if (target instanceof Player player) {
            return !player.isCreative() && !player.isSpectator() && super.canAttack(target);
        }
        return super.canAttack(target);
    }

    public boolean canHarm(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive() || target == this || target == this.getControllingPassenger()) {
            return false;
        }
        if (this.isPackmate(target) || this.isBystander(target)) {
            return false;
        }
        if (target instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return target.canBeSeenAsEnemy();
    }

    private boolean isPackmate(LivingEntity target) {
        if (!this.isTame()) {
            return false;
        }
        if (this.hasPassenger(target) || this.isOwnedBy(target) || this.isAlliedTo(target)) {
            return true;
        }
        if (target instanceof Player player && this.getOwner() instanceof Player owner && !owner.canHarmPlayer(player)) {
            return true;
        }
        return this.getOwnerUUID() != null
                && target instanceof OwnableEntity pet
                && this.getOwnerUUID().equals(pet.getOwnerUUID());
    }

    private boolean isBystander(LivingEntity target) {
        if (!this.isTame() || !(target instanceof Player) && !(target instanceof OwnableEntity pet && pet.getOwnerUUID() != null)) {
            return false;
        }
        LivingEntity owner = this.getOwner();
        return target != this.getTarget()
                && (owner == null || target != owner.getLastHurtByMob() && target != owner.getLastHurtMob());
    }

    private void lookInDirection(Vec3 direction) {
        Vec3 localDirection = this.toLocalPlane(direction);
        if (localDirection.lengthSqr() <= 1.0E-4D) {
            return;
        }
        float yaw = (float) (Mth.atan2(localDirection.z, localDirection.x) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    @Nullable
    private LivingEntity findNearbyLivingEntity(UUID uuid) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        Entity entity = serverLevel.getEntity(uuid);
        return entity instanceof LivingEntity living ? living : null;
    }

    private List<LivingEntity> getFrontTargets(double range, double inflation) {
        AABB box = this.getBoundingBox().expandTowards(this.getLookAngle().scale(range)).inflate(inflation);
        Vec3 forward = this.toLocalPlane(this.getLookAngle());
        return this.level().getEntitiesOfClass(LivingEntity.class, box, this::canHarm).stream()
                .filter(entity -> {
                    Vec3 toTarget = this.toLocalPlane(entity.position().subtract(this.position()));
                    if (forward.lengthSqr() < 1.0E-4D || toTarget.lengthSqr() < 1.0E-4D) {
                        return true;
                    }
                    return forward.normalize().dot(toTarget.normalize()) >= 0.15D;
                })
                .toList();
    }

    private GravityDirection gravityDirection() {
        return GravityApi.getGravityDirection(this);
    }

    private Vec3 toLocal(Vec3 worldVector) {
        return GravityRotationUtil.vecWorldToPlayer(worldVector, this.gravityDirection());
    }

    Vec3 toWorld(Vec3 localVector) {
        return GravityRotationUtil.vecPlayerToWorld(localVector, this.gravityDirection());
    }

    Vec3 toWorld(double x, double y, double z) {
        return GravityRotationUtil.vecPlayerToWorld(x, y, z, this.gravityDirection());
    }

    private Vec3 toLocalPlane(Vec3 worldVector) {
        Vec3 local = this.toLocal(worldVector);
        return new Vec3(local.x, 0.0D, local.z);
    }

    @Nullable
    private LivingEntity findFrontTarget(double range, double inflation) {
        List<LivingEntity> targets = this.getFrontTargets(range, inflation);
        return targets.isEmpty() ? null : targets.get(0);
    }

    private boolean shouldShowBossBar() {
        return !this.isTame();
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (this.shouldShowBossBar()) {
            this.bossEvent.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Saddled", this.hasSaddle());
        tag.putBoolean("KnockedDown", this.isKnockedDown());
        tag.putBoolean("Flying", this.isFlying());
        tag.putInt("AnimationState", this.getAnimationState());
        tag.putInt("ChargeCooldown", this.chargeCooldown);
        tag.putInt("AttackCooldown", this.attackCooldown);
        tag.putBoolean("CombatCryDone", this.combatCryDone);
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        tag.putInt("Stage", this.stage());
        tag.putBoolean("Woken", this.woken);
        if (this.fight != null) {
            this.fight.chooser().save(tag);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setSaddled(tag.getBoolean("Saddled"));
        this.setKnockedDown(tag.getBoolean("KnockedDown"));
        this.setFlying(tag.getBoolean("Flying"));
        this.setAnimationState(tag.contains("AnimationState") ? tag.getInt("AnimationState") : ANIM_IDLE);
        this.chargeCooldown = tag.getInt("ChargeCooldown");
        this.attackCooldown = tag.getInt("AttackCooldown");
        this.combatCryDone = tag.getBoolean("CombatCryDone");
        this.setGlimmerEcho(tag.getBoolean(GlimmerEchoes.SAVE_KEY));
        this.entityData.set(STAGE, Mth.clamp(tag.getInt("Stage"), 1, LAST_STAGE));
        this.woken = tag.getBoolean("Woken");
        if (this.fight != null) {
            this.fight.chooser().load(tag);
        }
        if (this.isInBusyAnimation()) {
            this.setAnimationState(this.isFlying() ? ANIM_FLY : ANIM_IDLE);
        }
        if (this.isKnockedDown() && this.getAnimationState() != ANIM_KNOCKED_DOWN_IDLE) {
            this.setAnimationState(ANIM_KNOCKED_DOWN_IDLE);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isKnockedDown() ? null : AntarchySoundEvents.HERCULES_BEETLE_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AntarchySoundEvents.HERCULES_BEETLE_HURT.get();
    }

    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return this.diesSlowly() ? null : AntarchySoundEvents.HERCULES_BEETLE_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.3F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (this.legsWanted()) {
            return;
        }
        this.playSound(AntarchySoundEvents.HERCULES_BEETLE_STEP.get(), 0.4F, 0.95F + this.random.nextFloat() * 0.1F);
    }

    private void tickMountedCharge() {
        if (!(this.getControllingPassenger() instanceof ServerPlayer player) || !this.canPlayerControl(player)) {
            this.resetMountedChargeState();
            this.riderJumpPressed = false;
            return;
        }
        if (!this.mountedChargeActive) {
            if (this.getMountedCharge() != 0) {
                this.entityData.set(MOUNTED_CHARGE, 0);
            }
            return;
        }
        if (this.chargeCooldown > 0 || this.isKnockedDown() || this.isInBusyAnimation() || this.chargeTicksRemaining > 0) {
            this.resetMountedChargeState();
            return;
        }

        this.mountedChargeTicks = Math.min(this.mountedChargeTicks + 1, MAX_PLAYER_CHARGE_TICKS);
        this.entityData.set(MOUNTED_CHARGE, Mth.floor((this.mountedChargeTicks / (float) MAX_PLAYER_CHARGE_TICKS) * 100.0F));
    }

    private void resetMountedChargeState() {
        this.mountedChargeActive = false;
        this.mountedChargeTicks = 0;
        if (this.getMountedCharge() != 0) {
            this.entityData.set(MOUNTED_CHARGE, 0);
        }
    }

    @Override
    @Nullable
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return this.isTame() && super.canBeLeashed(player);
    }
}
