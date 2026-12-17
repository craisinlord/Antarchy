package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.craisinlord.anthology.boss.ground.GroundMarks;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

public class BrutalflyEntity extends Monster implements GeoEntity, GlimmerEcho, GroundMarkSource {
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> ACTION_START = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> MOTION = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> MARKS = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OVERLAY = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> OVERLAY_START = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> LEAN = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SLICING = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LANDED = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> MOLTED = SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int GROUND = 1;
    public static final int AIR = 2;
    public static final int STORM = 3;
    private static final float AIR_AT = 0.85F;
    private static final float MOLT_AT = 0.35F;
    private static final float WRAPPED_FLOOR = 0.05F;

    public static final double COURT_RADIUS = 40.0D;
    public static final double HANG = 10.56D;
    private static final EntityDimensions COCOON_SIZE = EntityDimensions.scalable(3.8F, 8.4F);
    private static final double HEAD_AHEAD = 3.6D;
    private static final float LEAF_MALUS = 4.0F;
    private static final long CLEAR_AHEAD_TICKS = 4L;
    private static final double HEAD_UP = 3.0D;
    private static final int COCOON_HITS = 2;
    private static final int COCOON_HIT_GAP_TICKS = 10;
    private static final int BRANCH_CHECK_TICKS = 20;
    private static final double RANGE_FALLOFF_MAX_RATIO = 1.67D;
    private static final double LEASH_RADIUS = 72.0D;
    private static final double RESET_PARTICIPANT_RADIUS = 48.0D;
    private static final int RESET_DELAY_TICKS = 600;
    private static final int DEATH_TICKS = 64;
    private static final int DEATH_DUST_TICKS = 26;
    private static final double DEATH_DUST_UP = 2.0D;
    private static final int BUTTERFLIES_BEFORE_END = 10;
    private static final float CLIENT_TURN_STEP = 14.0F;
    private static final int BASE_XP_REWARD = 80;
    private static final int GLIMMER_XP_REWARD = BASE_XP_REWARD * 5;
    private static final double GLIMMER_ABANDON_RANGE = 48.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final int WINGBEAT_TICKS = 16;
    private static final double MAX_ROLL = 1.15D;
    private static final double MOST_NOSE_DOWN = 0.6D;
    private static final double MOST_NOSE_UP = 0.75D;
    private static final double PITCH_SHARE = 0.6D;
    private static final double GRAVITY = 9.8D;
    private static final double TILT_EASE = 0.3D;
    private static final int TILT_SPAN_TICKS = 2;
    private static final double SNAP_DISTANCE = 3.0D;
    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE,
            Antarchy.id("entities/brutalfly_glimmer"));

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new EntityLinkedServerBossEvent(this, this.getDisplayName(),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
    @Nullable
    private final BrutalflyFight fight;

    private List<GroundMark> marks = List.of();
    @Nullable
    private MotionPath path;
    @Nullable
    private Vec3 home;
    @Nullable
    private BlockPos anchor;
    private final BrutalflyClearing clearing = new BrutalflyClearing(this);
    private boolean hatched;
    private int cocoonHits;
    private long lastCocoonHit;
    private int disengageTicks;
    private int glimmerAbandonTicks;
    private boolean butterfliesOut;
    private Vec3 lastVelocity = Vec3.ZERO;
    private float pitch;
    private float pitchO;
    private float roll;
    private float rollO;
    private double bank;

    public BrutalflyEntity(EntityType<? extends BrutalflyEntity> type, Level level) {
        super(type, level);
        this.xpReward = BASE_XP_REWARD;
        this.setPathfindingMalus(PathType.LEAVES, LEAF_MALUS);
        this.fight = level instanceof ServerLevel serverLevel ? new BrutalflyFight(this, serverLevel) : null;
        this.bossEvent.setVisible(false);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.brutalflyHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.brutalflySwipeDamage())
                .add(Attributes.ARMOR, AntarchySettings.brutalflyArmor())
                .add(Attributes.ARMOR_TOUGHNESS, AntarchySettings.brutalflyArmorToughness())
                .add(Attributes.KNOCKBACK_RESISTANCE, AntarchySettings.brutalflyKnockbackResistance())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.brutalflyMovementSpeed())
                .add(Attributes.FLYING_SPEED, AntarchySettings.brutalflyFlyingSpeed())
                .add(Attributes.STEP_HEIGHT, 1.5D)
                .add(Attributes.FOLLOW_RANGE, 72.0D);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                        @Nullable SpawnGroupData data) {
        this.applyStrength();
        if (this.anchor == null) {
            this.hatched = true;
            this.home = this.position();
            this.bossEvent.setVisible(true);
        }
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    private void applyStrength() {
        double health = AntarchySettings.brutalflyHealth();
        double damage = AntarchySettings.brutalflySwipeDamage();
        if (this.isGlimmerEcho()) {
            health *= AntarchySettings.glimmerBrutalflyHealthMultiplier();
        }
        Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(health);
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(damage);
        this.setHealth((float) health);
    }

    public void setCocooned(boolean cocooned, @Nullable BlockPos anchor) {
        this.anchor = cocooned ? anchor : null;
        this.hatched = !cocooned;
        this.cocoonHits = 0;
        this.bossEvent.setVisible(!cocooned);
        if (cocooned) {
            this.entityData.set(ACTION, BrutalflyAction.COCOON.ordinal());
            this.entityData.set(ACTION_START, this.level().getGameTime());
            this.entityData.set(FACING, this.getYRot());
            this.hang();
        } else {
            this.entityData.set(ACTION, BrutalflyAction.NONE.ordinal());
        }
        this.refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, BrutalflyAction.NONE.ordinal());
        builder.define(ACTION_START, 0L);
        builder.define(MOTION, "");
        builder.define(MARKS, "");
        builder.define(FACING, 0.0F);
        builder.define(GLIMMER_ECHO, false);
        builder.define(STAGE, GROUND);
        builder.define(OVERLAY, BrutalflyOverlay.NONE.ordinal());
        builder.define(OVERLAY_START, 0L);
        builder.define(LEAN, 0.0F);
        builder.define(SLICING, false);
        builder.define(LANDED, false);
        builder.define(MOLTED, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            this.refreshDimensions();
        }
        if (!this.level().isClientSide()) {
            return;
        }
        if (MARKS.equals(key)) {
            this.marks = GroundMarks.load(BossSyncTags.decode(this.entityData.get(MARKS)));
        } else if (MOTION.equals(key)) {
            this.path = MotionPath.load(BossSyncTags.decode(this.entityData.get(MOTION)));
            this.noPhysics = this.path != null;
            this.snapToPath();
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new Approach(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(BrutalflyAnimationController.main(this));
        controllers.add(BrutalflyAnimationController.overlay(this));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return this.inCocoon() ? COCOON_SIZE : super.getDefaultDimensions(pose);
    }

    public BrutalflyAction action() {
        return BrutalflyAction.byId(this.entityData.get(ACTION));
    }

    public double actionTime(double time) {
        return (time - this.entityData.get(ACTION_START)) / BrutalflyFight.TICKS;
    }

    private double actionTimeNow() {
        return this.actionTime(this.level().getGameTime());
    }

    public boolean inCocoon() {
        return this.action().inCocoon();
    }

    public boolean sealed() {
        return this.action().sealed();
    }

    public boolean shut() {
        return this.action().shut();
    }

    public boolean molted() {
        return this.entityData.get(MOLTED);
    }

    void setMolted(boolean molted) {
        this.entityData.set(MOLTED, molted);
    }

    private boolean isActing() {
        return this.action() != BrutalflyAction.NONE;
    }

    public boolean playsTheme() {
        return this.isAlive() && this.action() != BrutalflyAction.NONE && !this.action().sealed();
    }

    boolean awake() {
        return this.hatched && this.isAlive() && !this.inCocoon();
    }

    public int stage() {
        return this.entityData.get(STAGE);
    }

    void setStage(int stage) {
        this.entityData.set(STAGE, stage);
    }

    public boolean airborne() {
        return this.stage() >= AIR && !this.landed() && !this.isDeadOrDying();
    }

    void setSlicing(boolean slicing) {
        this.entityData.set(SLICING, slicing);
    }

    public boolean isSlicing() {
        return this.action() == BrutalflyAction.DASH && this.entityData.get(SLICING);
    }

    public boolean landed() {
        return this.entityData.get(LANDED);
    }

    void setLanded(boolean landed) {
        this.entityData.set(LANDED, landed);
    }

    boolean phaseWaiting() {
        if (!this.awake()) {
            return false;
        }
        float health = this.getHealth() / this.getMaxHealth();
        return this.stage() == GROUND && health <= AIR_AT || this.stage() == AIR && health <= MOLT_AT;
    }

    public BrutalflyOverlay overlay() {
        return BrutalflyOverlay.byId(this.entityData.get(OVERLAY));
    }

    public double overlayTime(double time) {
        return (time - this.entityData.get(OVERLAY_START)) / BrutalflyFight.TICKS;
    }

    void showOverlay(BrutalflyOverlay overlay, long start) {
        this.entityData.set(OVERLAY_START, start);
        this.entityData.set(OVERLAY, overlay.ordinal());
    }

    void lean(double roll) {
        this.entityData.set(LEAN, (float) roll);
    }

    public float flightPitch(float partialTick) {
        return Mth.lerp(partialTick, this.pitchO, this.pitch);
    }

    public float flightRoll(float partialTick) {
        return Mth.lerp(partialTick, this.rollO, this.roll);
    }

    void startAction(BrutalflyAction action, long start) {
        if (!this.isActing()) {
            this.entityData.set(FACING, this.yBodyRot);
        }
        this.entityData.set(ACTION_START, start);
        this.entityData.set(ACTION, action.ordinal());
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
    }

    void endAction() {
        this.stopPath();
        if ((!this.inCocoon() || this.hatched) && !this.isDeadOrDying()) {
            this.entityData.set(ACTION, BrutalflyAction.NONE.ordinal());
        }
    }

    void placeAt(Vec3 at) {
        this.followPath(MotionPath.from(this.level().getGameTime(), at).build());
        this.setPos(at);
    }

    private void snapToPath() {
        Vec3 at = this.path == null ? this.position() : this.path.at(BossClock.now(this.level()));
        if (this.distanceToSqr(at) > SNAP_DISTANCE * SNAP_DISTANCE) {
            this.setPos(at);
            this.setOldPosAndRot();
        }
    }

    void followPath(MotionPath path) {
        this.path = path;
        this.noPhysics = true;
        this.entityData.set(MOTION, BossSyncTags.encode(path.save()));
    }

    Vec3 pathVelocity() {
        if (this.path == null) {
            return this.lastVelocity;
        }
        double now = this.level().getGameTime();
        return this.path.at(now + 1.0D).subtract(this.path.at(now));
    }

    private void stopPath() {
        if (this.path == null) {
            return;
        }
        this.lastVelocity = this.airborne() ? this.pathVelocity() : Vec3.ZERO;
        this.path = null;
        this.noPhysics = false;
        this.entityData.set(MOTION, "");
        this.setDeltaMovement(Vec3.ZERO);
    }

    void turnTo(double angle, float maxDegrees) {
        float desired = (float) -Math.toDegrees(angle);
        this.entityData.set(FACING, Mth.wrapDegrees(Mth.approachDegrees(this.entityData.get(FACING), desired, maxDegrees)));
    }

    public double facingAngle() {
        return -Math.toRadians(this.isActing() ? this.entityData.get(FACING) : this.yBodyRot);
    }

    Vec3 facing() {
        return BossGeometry.direction(this.facingAngle());
    }

    Vec3 head() {
        return BossGeometry.off(this.position(), this.facingAngle(), HEAD_AHEAD).add(0.0D, HEAD_UP, 0.0D);
    }

    Vec3 home() {
        return this.home == null ? this.position() : this.home;
    }

    Vec3 hatchSpot() {
        Vec3 out = BossGeometry.off(this.position(), this.facingAngle(), HatchSequence.OUT_AHEAD);
        return this.fight == null ? out : this.fight.onFloor(out);
    }

    void emerge() {
        if (this.hatched) {
            return;
        }
        Vec3 out = this.hatchSpot();
        this.hatched = true;
        this.anchor = null;
        this.entityData.set(ACTION, BrutalflyAction.NONE.ordinal());
        this.refreshDimensions();
        this.setPos(out);
        this.home = out;
        this.setYRot(this.entityData.get(FACING));
        this.yBodyRot = this.getYRot();
        this.bossEvent.setVisible(true);
    }

    void showMarks(List<GroundMark> shown) {
        this.entityData.set(MARKS, BossSyncTags.encode(GroundMarks.save(shown)));
    }

    @Override
    public List<GroundMark> groundMarks() {
        return this.marks;
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, this.getSoundSource(), volume, pitch);
    }

    static double turnBetween(double from, double to) {
        double turn = (to - from) % (Math.PI * 2.0D);
        if (turn > Math.PI) {
            turn -= Math.PI * 2.0D;
        } else if (turn < -Math.PI) {
            turn += Math.PI * 2.0D;
        }
        return turn;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            this.tickServer();
        }
        if (this.path != null) {
            this.setPos(this.path.at(BossClock.now(this.level())));
            this.setDeltaMovement(Vec3.ZERO);
            this.resetFallDistance();
        }
        if (this.isActing()) {
            this.holdFacing();
        }
        if (this.level().isClientSide()) {
            this.tilt();
        }
    }

    private void tilt() {
        this.pitchO = this.pitch;
        this.rollO = this.roll;
        double pitchTo = 0.0D;
        double rollTo = this.airborne() ? this.entityData.get(LEAN) : 0.0D;
        if (this.airborne() && this.path != null) {
            double now = BossClock.now(this.level());
            Vec3 before = this.path.at(now).subtract(this.path.at(now - TILT_SPAN_TICKS));
            Vec3 after = this.path.at(now + TILT_SPAN_TICKS).subtract(this.path.at(now));
            double span = TILT_SPAN_TICKS / BrutalflyFight.TICKS;
            double flat = (before.horizontalDistance() + after.horizontalDistance()) * 0.5D;
            if (flat > 1.0E-3D) {
                boolean steered = before.horizontalDistance() > 1.0E-3D && after.horizontalDistance() > 1.0E-3D;
                if (steered) {
                    double turn = turnBetween(Math.atan2(before.x, before.z), Math.atan2(after.x, after.z)) / span;
                    this.bank = Math.clamp(Math.atan(flat / span * turn / GRAVITY), -MAX_ROLL, MAX_ROLL);
                }
                rollTo += this.bank;
                double climb = (before.y + after.y) * 0.5D;
                pitchTo = Math.clamp(Math.atan2(-climb, flat) * PITCH_SHARE, -MOST_NOSE_DOWN, MOST_NOSE_UP);
            } else {
                this.bank = 0.0D;
            }
        } else {
            this.bank = 0.0D;
        }
        this.pitch += (float) ((pitchTo - this.pitch) * TILT_EASE);
        this.roll += (float) ((rollTo - this.roll) * TILT_EASE);
    }

    private void holdFacing() {
        float facing = this.entityData.get(FACING);
        float yaw = this.level().isClientSide() ? Mth.approachDegrees(this.yBodyRot, facing, CLIENT_TURN_STEP) : facing;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    private void tickServer() {
        if (this.home == null && this.hatched) {
            this.home = this.position();
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.isDeadOrDying() || this.fight == null) {
            return;
        }
        if (this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 3, 4);
            if (this.hatched && this.tickGlimmerAbandonment()) {
                return;
            }
        }
        if (this.sealed() && !this.hatched) {
            this.tickCocoon();
        }
        if (this.awake()) {
            this.clearing.tick((ServerLevel) this.level(), this.ahead(), this.path != null);
            this.tickEncounter();
            this.fight.chooser().watch();
            if (this.flapping() && this.tickCount % WINGBEAT_TICKS == 0) {
                this.sound(BrutalflySounds.WINGS, 1.2F, 0.7F + this.random.nextFloat() * 0.15F);
            }
        }
        this.fight.tick();
        if (this.isActing() && this.awake()) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        }
    }

    private boolean flapping() {
        return this.airborne() && this.action() != BrutalflyAction.REST && this.action() != BrutalflyAction.WING_SLAM;
    }

    private Vec3 ahead() {
        if (this.path != null) {
            return this.path.at(BossClock.now(this.level()) + CLEAR_AHEAD_TICKS).subtract(this.position());
        }
        return this.getDeltaMovement().multiply(CLEAR_AHEAD_TICKS, 0.0D, CLEAR_AHEAD_TICKS);
    }

    private void tickCocoon() {
        this.hang();
        if (this.action() == BrutalflyAction.COCOON_HIT && this.actionTimeNow() >= BrutalflyAction.COCOON_HIT.length()) {
            this.startAction(BrutalflyAction.COCOON, this.level().getGameTime());
        }
        if (this.cocoonHits >= COCOON_HITS || this.tickCount % BRANCH_CHECK_TICKS == 0 && !this.branchHolds()) {
            this.startHatch();
        }
    }

    private void hang() {
        if (this.anchor != null) {
            this.setPos(this.anchor.getX() + 0.5D, this.anchor.getY() - HANG, this.anchor.getZ() + 0.5D);
        }
        this.setDeltaMovement(Vec3.ZERO);
    }

    private boolean branchHolds() {
        return this.anchor == null || !this.level().isLoaded(this.anchor) || this.level().getBlockState(this.anchor).is(BlockTags.LOGS);
    }

    private void startHatch() {
        if (this.fight != null && this.sealed()) {
            this.fight.cancel();
            this.fight.start(new HatchSequence(this.fight));
        }
    }

    private void tickEncounter() {
        LivingEntity target = this.getTarget();
        if (target != null && (!this.canTargetEntity(target) || target.position().distanceTo(this.home()) > LEASH_RADIUS)) {
            this.setTarget(null);
        }
        if (this.level().getNearestPlayer(this.getX(), this.getY(), this.getZ(), RESET_PARTICIPANT_RADIUS,
                entity -> entity instanceof LivingEntity living && this.canTargetEntity(living)) != null) {
            this.disengageTicks = 0;
            return;
        }
        if (++this.disengageTicks >= RESET_DELAY_TICKS && this.getHealth() < this.getMaxHealth()) {
            this.resetEncounter();
        }
    }

    private void resetEncounter() {
        if (this.fight == null) {
            return;
        }
        this.fight.cancel();
        this.fight.dropClutches();
        this.fight.dropBrood();
        this.fight.chooser().reset();
        this.disengageTicks = 0;
        this.setStage(GROUND);
        this.setLanded(false);
        this.setMolted(false);
        this.lean(0.0D);
        this.showOverlay(BrutalflyOverlay.NONE, 0L);
        this.setHealth(this.getMaxHealth());
        Vec3 back = this.home();
        this.teleportTo(back.x, back.y, back.z);
    }

    public boolean canTargetEntity(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == this || entity.level() != this.level()
                || entity instanceof BrutalflyEntity || entity instanceof CaterkillerEntity) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator() && this.level().getDifficulty() != Difficulty.PEACEFUL;
        }
        return entity instanceof Mob && entity.isAttackable();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return this.awake() && this.canTargetEntity(target) && super.canAttack(target);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL) || source.is(DamageTypes.CRAMMING)) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurtServer(level, source, amount);
        }
        if (this.inCocoon() && !this.action().wrapped()) {
            if (this.sealed()) {
                this.cocoonStruck(source);
            }
            return false;
        }
        if (this.action() == BrutalflyAction.TAKE_OFF) {
            return false;
        }
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= 1.0F - (float) AntarchySettings.bossMagicWardReductionFraction();
        }
        double fullRange = AntarchySettings.brutalflyDamageRange();
        float falloff = BossCombatUtil.damageRangeMultiplier(this, source, fullRange, fullRange * RANGE_FALLOFF_MAX_RATIO);
        if (falloff <= 0.0F || !super.hurtServer(level, source, amount * falloff)) {
            return false;
        }
        if (this.fight != null) {
            this.fight.bossHurt(source);
        }
        return true;
    }

    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(level, source, amount);
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        float floor = Math.min(before, this.getMaxHealth() * this.floor());
        if (this.getHealth() < floor) {
            this.setHealth(floor);
        }
    }

    private float floor() {
        if (this.inCocoon()) {
            return WRAPPED_FLOOR;
        }
        return switch (this.stage()) {
            case GROUND -> AIR_AT;
            case AIR -> MOLT_AT;
            default -> 0.0F;
        };
    }

    private void cocoonStruck(DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity attacker) || !this.canTargetEntity(attacker)
                || this.level().getGameTime() - this.lastCocoonHit < COCOON_HIT_GAP_TICKS) {
            return;
        }
        this.lastCocoonHit = this.level().getGameTime();
        if (this.cocoonHits == 0) {
            this.entityData.set(FACING, (float) -Math.toDegrees(BossGeometry.angleTo(this.position(), attacker.position())));
        }
        this.cocoonHits++;
        this.setTarget(attacker);
        this.startAction(BrutalflyAction.COCOON_HIT, this.lastCocoonHit);
        this.sound(BrutalflySounds.TEAR, 2.0F, 0.8F + this.random.nextFloat() * 0.3F);
        if (this.fight != null) {
            this.fight.effects().silk(this.position().add(0.0D, 3.0D, 0.0D), 10);
        }
    }

    @Override
    public void die(DamageSource source) {
        boolean first = !this.dead;
        super.die(source);
        if (!first || this.level().isClientSide()) {
            return;
        }
        if (this.fight != null) {
            this.fight.cancel();
            this.fight.dropClutches();
        }
        this.lean(0.0D);
        this.showOverlay(BrutalflyOverlay.NONE, 0L);
        this.entityData.set(ACTION_START, this.level().getGameTime());
        this.entityData.set(ACTION, BrutalflyAction.DEATH.ordinal());
        this.bossEvent.setVisible(false);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        if (this.level().isClientSide()) {
            return;
        }
        if (this.deathTime == DEATH_DUST_TICKS && this.fight != null) {
            this.fight.effects().dust(this.position().add(0.0D, DEATH_DUST_UP, 0.0D));
        }
        if (!this.butterfliesOut && this.deathTime >= DEATH_TICKS - BUTTERFLIES_BEFORE_END) {
            this.butterfliesOut = true;
            this.releaseButterflies();
        }
        if (this.deathTime >= DEATH_TICKS && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(Entity.RemovalReason.KILLED);
            this.gameEvent(GameEvent.ENTITY_DIE);
        }
    }

    private void releaseButterflies() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        int count = 5 + this.random.nextInt(6);
        for (int i = 0; i < count; i++) {
            var butterfly = AntarchyObjects.BUTTERFLY.get().create(level, EntitySpawnReason.CONVERSION);
            if (butterfly == null) {
                continue;
            }
            butterfly.setPos(this.getX() + (this.random.nextDouble() - 0.5D) * 4.0D, this.getY() + 1.5D + this.random.nextDouble() * 2.0D,
                    this.getZ() + (this.random.nextDouble() - 0.5D) * 4.0D);
            butterfly.setYRot(this.random.nextFloat() * 360.0F);
            butterfly.setDeltaMovement((this.random.nextDouble() - 0.5D) * 0.35D, 0.12D + this.random.nextDouble() * 0.15D,
                    (this.random.nextDouble() - 0.5D) * 0.35D);
            GlimmerEchoes.markSummon(this, butterfly);
            level.addFreshEntity(butterfly);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
        if (this.fight != null && reason.shouldDestroy()) {
            this.fight.cancel();
            this.fight.dropClutches();
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.path != null || this.inCocoon() || this.airborne()) {
            this.calculateEntityAnimation(false);
            return;
        }
        super.travel(this.isActing() ? Vec3.ZERO : travelVector);
    }

    @Override
    public boolean isNoGravity() {
        return this.inCocoon() || this.airborne() || super.isNoGravity();
    }

    @Override
    public void knockback(double strength, double x, double z, DamageSource source, float damage, boolean comesFromEffect) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean canTeleport(Level from, Level to) {
        return false;
    }

    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource source, boolean causedByPlayer) {
        if (this.isGlimmerEcho()) {
            this.dropFromLootTable(level, source, causedByPlayer, GLIMMER_LOOT_TABLE);
            return;
        }
        super.dropFromLootTable(level, source, causedByPlayer);
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return this.isActing() ? null : AntarchySoundEvents.BRUTALFLY_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BrutalflySounds.HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.BRUTALFLY_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        this.xpReward = glimmerEcho ? GLIMMER_XP_REWARD : BASE_XP_REWARD;
        this.bossEvent.setName(this.getDisplayName());
        this.bossEvent.setColor(glimmerEcho ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.YELLOW);
    }

    @Override
    public float glimmerEchoDamageMultiplier() {
        return this.isGlimmerEcho() ? (float) AntarchySettings.glimmerBrutalflyDamageMultiplier() : 1.0F;
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.brutalfly.glimmer") : super.getTypeName();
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
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        tag.putBoolean("IsCocooned", !this.hatched);
        tag.putBoolean("IsHatching", !this.hatched && this.action() == BrutalflyAction.HATCH);
        tag.putInt("CocoonHits", this.cocoonHits);
        tag.putInt("Stage", this.stage());
        tag.putBoolean("Landed", this.landed());
        tag.putBoolean("Molted", this.molted());
        if (this.anchor != null) {
            tag.putInt("AnchorX", this.anchor.getX());
            tag.putInt("AnchorY", this.anchor.getY());
            tag.putInt("AnchorZ", this.anchor.getZ());
        }
        if (this.home != null) {
            tag.putDouble("HomeX", this.home.x);
            tag.putDouble("HomeY", this.home.y);
            tag.putDouble("HomeZ", this.home.z);
        }
        if (this.fight != null) {
            this.fight.chooser().save(tag);
            this.fight.save(tag);
        }
        output.store("BrutalflyData", CompoundTag.CODEC, tag);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        CompoundTag tag = input.read("BrutalflyData", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        this.setGlimmerEcho(tag.getBoolean(GlimmerEchoes.SAVE_KEY).orElse(false));
        BlockPos savedAnchor = tag.contains("AnchorX") ? new BlockPos(tag.getInt("AnchorX").orElse(0), tag.getInt("AnchorY").orElse(0), tag.getInt("AnchorZ").orElse(0)) : null;
        this.setCocooned(tag.getBoolean("IsCocooned").orElse(false), savedAnchor);
        this.cocoonHits = this.hatched ? 0 : Math.clamp(tag.getInt("CocoonHits").orElse(0), 0, COCOON_HITS);
        if (!this.hatched && (tag.getBooleanOr("IsHatching", false) || tag.getBooleanOr("AutoHatch", false))) {
            this.cocoonHits = COCOON_HITS;
        }
        var stage = tag.getInt("Stage");
        var phase = tag.getInt("PhaseStage");
        boolean legacyStage = stage.isEmpty() && phase.isPresent();
        int savedStage = legacyStage ? GROUND + Math.clamp(phase.get(), 0, STORM - GROUND)
                : Math.clamp(stage.orElse(GROUND), GROUND, STORM);
        this.setStage(this.hatched ? savedStage : GROUND);
        this.setMolted(this.stage() >= STORM && (legacyStage || tag.getBooleanOr("Molted", false)));
        this.setLanded(this.stage() >= AIR && tag.getBoolean("Landed").orElse(false));
        this.home = tag.contains("HomeX") ? new Vec3(tag.getDouble("HomeX").orElse(0.0D), tag.getDouble("HomeY").orElse(0.0D), tag.getDouble("HomeZ").orElse(0.0D)) : null;
        this.entityData.set(FACING, this.getYRot());
        if (this.fight != null) {
            this.fight.chooser().load(tag);
            this.fight.load(tag);
        }
    }

    private static final class Approach extends Goal {
        private static final double CLOSE_ENOUGH = 12.0D;
        private static final int REPATH_TICKS = 10;
        private static final int SOONEST_REPATH = 5;
        private static final double REPATH_DISTANCE = 2.0D;

        private final BrutalflyEntity boss;
        private Vec3 goal = Vec3.ZERO;
        private int repathIn;

        Approach(BrutalflyEntity boss) {
            this.boss = boss;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.boss.getTarget();
            return this.boss.awake() && !this.boss.airborne() && !this.boss.isActing() && target != null && this.boss.distanceTo(target) > CLOSE_ENOUGH;
        }

        @Override
        public void start() {
            this.repathIn = 0;
        }

        @Override
        public void tick() {
            LivingEntity target = this.boss.getTarget();
            if (target == null) {
                return;
            }
            this.boss.getLookControl().setLookAt(target, 10.0F, 10.0F);
            Vec3 toward = target.position();
            Vec3 home = this.boss.home();
            if (toward.distanceTo(home) > COURT_RADIUS) {
                toward = home.add(toward.subtract(home).normalize().scale(COURT_RADIUS - 2.0D));
            }
            if (--this.repathIn <= 0 || this.repathIn <= SOONEST_REPATH && this.boss.getNavigation().isDone() || toward.distanceTo(this.goal) > REPATH_DISTANCE) {
                this.goal = toward;
                this.repathIn = REPATH_TICKS;
                this.boss.getNavigation().moveTo(toward.x, toward.y, toward.z, 1.0D);
            }
        }

        @Override
        public void stop() {
            this.boss.getNavigation().stop();
        }
    }
}
