package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.compat.entity.EntityReach;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.multipart.PassableParts;
import com.craisinlord.anthology.boss.RingBreaker;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.craisinlord.anthology.boss.ground.GroundMarks;
import com.craisinlord.anthology.legs.LegPlanter;
import com.craisinlord.anthology.multipart.MultipartEntityOwner;
import com.craisinlord.anthology.multipart.MultipartLayout;
import com.craisinlord.anthology.multipart.MultipartPartDefinition;
import com.craisinlord.anthology.shake.CameraShakeSync;
import com.craisinlord.anthology.shake.client.CameraShake;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AntzillaEntity extends Monster implements GeoEntity, GroundMarkSource, MultipartEntityOwner, PassableParts {
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> ACTION_START = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<CompoundTag> MOTION = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> MARKS = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PARTS = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHUT = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3f> BEAM = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AIMED = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHARGED = SynchedEntityData.defineId(AntzillaEntity.class, EntityDataSerializers.INT);

    public static final int CLAWS = 1;
    public static final int METEORS = 2;
    public static final int CLOSE_QUARTERS = 3;
    public static final int MELTDOWN = 4;
    private static final float METEOR_FLOOR = 0.66F;
    private static final float MELTDOWN_FLOOR = 0.08F;

    public static final double COURT_RADIUS = 34.0D;
    public static final int COURT_HEIGHT = 24;
    private static final int RIBS = 8;
    private static final double RIB_RADIUS = 32.0D;

    private static final float CLOSED_PLATES = 0.3F;
    private static final float SCREAMING = 0.25F;
    private static final double RANGE_FALLOFF_MAX_RATIO = 1.6D;
    private static final float HEAD_CRACK_SHARE = 0.03F;
    private static final float BROKEN_PART_SHARE = 0.03F;
    private static final float CLOSED_PART_RATE = 0.5F;
    private static final float EYE_HEIGHT = 9.5F;
    private static final double LIMP = 0.2D;
    private static final UUID LIMP_ID = EntityReach.modifierId(Antarchy.id("antzilla_limp"));
    private static final int FEEDBACK_INTERVAL_TICKS = 10;
    private static final double RIVAL_RANGE = 72.0D;
    private static final double RIVAL_LEASH = 160.0D;
    private static final double LEASH_RADIUS = 72.0D;
    private static final double LEGS_KEEP_UP = 0.35D;
    private static final float LEG_BLEND = 0.25F;
    private static final double LEG_FADE_AHEAD = 0.2D;
    private static final double WAY_AHEAD = 7.0D;
    private static final double WAY_HALF = 4.5D;
    private static final int WAY_HEIGHT = 8;
    private static final int WAY_BLOCKS_PER_TICK = 48;
    private static final int HIVE_PATIENCE_TICKS = 100;
    private static final int KILL_CREDIT_TICKS = 100;
    private static final double LOOT_RANGE = 96.0D;
    private static final int SCALES_EACH = 8;
    private static final float CLIENT_TURN_STEP = 12.0F;
    private static final float SHAKE_RADIUS = 72.0F;
    private static final float FOOT_TREMOR = 0.1F;
    private static final int FOOT_TREMOR_TICKS = 5;
    private static final float FOOT_TREMOR_RANGE = 14.0F;
    private static final double CULL_MARGIN = 16.0D;
    private static final double CULL_HEIGHT = 12.0D;
    public static final double LASER_MOUTH_AHEAD = LaserAttack.MOUTH_AHEAD;
    public static final double LASER_MOUTH_UP = LaserAttack.MOUTH_UP;
    private static final int MOUTH_FRESH_TICKS = 5;
    private static final float NECK_RETURN = 0.75F;
    private static final float NECK_SETTLED = 0.01F;
    private static final String DIRECT_HIT = "chest";

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new EntityLinkedServerBossEvent(this, this.getDisplayName(),
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
    private final AntzillaParts parts = new AntzillaParts();
    private final Set<UUID> participants = new HashSet<>();
    private final LegPlanter legs = new LegPlanter(AntzillaLegs.RIG);
    private float legWeight = 1.0F;
    private float legWeightO = 1.0F;
    private final boolean[] footUp = new boolean[AntzillaLegs.RIG.size()];
    @Nullable
    private final AntzillaFight fight;
    @Nullable
    private Entity[] multipartParts;
    private List<GroundMark> marks = List.of();
    @Nullable
    private MotionPath path;
    @Nullable
    private RingBreaker carving;
    @Nullable
    private AntzillaHiveEntity hive;
    private boolean inHive;
    private int hiveMissed;
    private boolean offered;
    @Nullable
    private Vec3 home;
    private Arrival arrival = Arrival.SUMMONED;
    private boolean emerged;
    private boolean hitOpen;
    private boolean stuck;
    private boolean showerOver;
    private boolean meltdownStarted;
    private boolean meltdownOver;
    private Vector3f beamNow = new Vector3f();
    private Vector3f beamBefore = new Vector3f();
    private float neckTurn;
    private float neckTurnO;
    @Nullable
    private Vec3 mouthOffset;
    private int mouthSeenAt;
    private boolean beamShown;
    private int beamTicks;
    private int lastFeedbackTick = -FEEDBACK_INTERVAL_TICKS;
    private long hordeLeavesAt = Long.MAX_VALUE;
    private String hitPart = DIRECT_HIT;

    public AntzillaEntity(EntityType<? extends AntzillaEntity> type, Level level) {
        super(type, level);
        this.xpReward = AntarchySettings.antzillaXpReward();
        this.fight = level instanceof ServerLevel serverLevel ? new AntzillaFight(this, serverLevel) : null;
        this.bossEvent.setDarkenScreen(true);
        this.bossEvent.setVisible(false);
        this.setPersistenceRequired();
        this.setMaxUpStep((float) AntzillaGround.STEP_UP);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.antzillaHealth())
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.antzillaAttackDamage())
                .add(Attributes.ARMOR, AntarchySettings.antzillaArmor())
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, AntarchySettings.antzillaFollowRange());
    }

    public static AntzillaEntity summon(ServerLevel level, BlockPos at, Arrival arrival) {
        AntzillaEntity antzilla = new AntzillaEntity(AntarchyObjects.ANTZILLA.get(), level);
        Vec3 spot = Vec3.atBottomCenterOf(at);
        antzilla.moveTo(spot.x, spot.y, spot.z, level.random.nextFloat() * 360.0F, 0.0F);
        antzilla.home = spot;
        antzilla.arrival = arrival;
        antzilla.entityData.set(ACTION, AntzillaAction.BURIED.ordinal());
        antzilla.entityData.set(ACTION_START, level.getGameTime());
        antzilla.entityData.set(FACING, antzilla.getYRot());
        if (arrival == Arrival.SUMMONED && canBuildArena()) {
            antzilla.hive = CavarynHordeManager.isCavaryn(level) ? AntzillaHiveEntity.around(level, at, antzilla) : null;
            antzilla.inHive = antzilla.hive != null;
            if (!antzilla.inHive) {
                antzilla.carving = RingBreaker.court(at, COURT_RADIUS, COURT_HEIGHT);
            }
        }
        if (arrival == Arrival.HORDE) {
            antzilla.hordeLeavesAt = level.getGameTime() + AntarchySettings.antzillaHordeTimeoutTicks();
        }
        antzilla.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.TRIGGERED, null, null);
        level.addFreshEntity(antzilla);
        return antzilla;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        if (reason != MobSpawnType.TRIGGERED && !this.emerged && this.home == null) {
            this.home = this.position();
            this.entityData.set(ACTION, AntzillaAction.BURIED.ordinal());
            this.entityData.set(ACTION_START, level.getLevel().getGameTime());
            this.entityData.set(FACING, this.getYRot());
        }
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    static boolean canBreakBlocks(Level level) {
        return canBuildArena() && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    static boolean canBuildArena() {
        return AntarchySettings.antzillaBreaksBlocks();
    }

    void markStuck() {
        this.stuck = true;
    }

    boolean takeStuck() {
        boolean was = this.stuck;
        this.stuck = false;
        return was;
    }

    void clearWay(double angle) {
        this.clearWay(angle, WAY_BLOCKS_PER_TICK);
    }

    void clearWay(double angle, int budget) {
        if (!(this.level() instanceof ServerLevel level) || !canBreakBlocks(level)) {
            return;
        }
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        int floor = Mth.floor(this.getY());
        int reach = Mth.ceil(WAY_AHEAD + WAY_HALF);
        int broken = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach && broken < budget; dx++) {
            for (int dz = -reach; dz <= reach && broken < budget; dz++) {
                double ahead = dx * sin + dz * cos;
                double side = dx * cos - dz * sin;
                if (ahead < -WAY_HALF || ahead > WAY_AHEAD || Math.abs(side) > WAY_HALF) {
                    continue;
                }
                for (int dy = 0; dy < WAY_HEIGHT && broken < budget; dy++) {
                    at.set(Mth.floor(this.getX()) + dx, floor + dy, Mth.floor(this.getZ()) + dz);
                    if (!level.isLoaded(at)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(at);
                    if (state.isAir() || state.hasBlockEntity() || state.getDestroySpeed(level, at) < 0.0F || !state.getFluidState().isEmpty()
                            || state.is(AntarchyObjects.CHITIN_BLOCK.get()) || state.is(AntarchyObjects.CHITIN_SPIKE.get())) {
                        continue;
                    }
                    if (broken % 6 == 0) {
                        level.levelEvent(2001, at, Block.getId(state));
                    }
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    broken++;
                }
            }
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ACTION, AntzillaAction.NONE.ordinal());
        this.entityData.define(ACTION_START, 0L);
        this.entityData.define(MOTION, new CompoundTag());
        this.entityData.define(MARKS, new CompoundTag());
        this.entityData.define(FACING, 0.0F);
        this.entityData.define(STAGE, CLAWS);
        this.entityData.define(PARTS, 0);
        this.entityData.define(SHUT, false);
        this.entityData.define(BEAM, new Vector3f());
        this.entityData.define(HELD, -1);
        this.entityData.define(AIMED, -1);
        this.entityData.define(CHARGED, 0);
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
            this.path = MotionPath.load(this.entityData.get(MOTION));
            this.noPhysics = this.path != null;
        } else if (BEAM.equals(key) && !this.beamShown && this.beam() != null) {
            this.beamNow = this.beam();
            this.beamBefore = this.beamNow;
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new Approach(this));
        this.targetSelector.addGoal(0, new NearestAttackableTargetGoal<>(this, KingEntity.class, 10, false, false, this::seeksRival) {
            {
                this.targetConditions = TargetingConditions.forCombat().range(RIVAL_RANGE).ignoreLineOfSight().selector(AntzillaEntity.this::seeksRival);
            }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AntzillaAnimationController(this));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public MultipartLayout anthology$getMultipartLayout() {
        return AntzillaMultipartLayout.INSTANCE;
    }

    @Override
    @Nullable
    public Entity[] anthology$getMultipartParts() {
        return this.multipartParts;
    }

    @Override
    public void anthology$setMultipartParts(@Nullable Entity[] parts) {
        this.multipartParts = parts;
    }

    @Override
    public void anthology$syncMultipartParts() {
        MultipartEntityOwner.super.anthology$syncMultipartParts();
        Entity[] parts = this.multipartParts;
        if (parts == null) {
            return;
        }
        MultipartPartDefinition[] layout = AntzillaMultipartLayout.INSTANCE.parts();
        AntzillaAction action = this.action();
        double time = this.actionTime(this.level().getGameTime());
        double facing = this.facingAngle();
        for (int i = 0; i < parts.length && i < layout.length; i++) {
            MultipartPartDefinition part = layout[i];
            Vec3 shift = AntzillaPose.shift(part.name(), action, time);
            Vec3 at = AntzillaFight.local(this.position(), facing, part.lateralOffset() + shift.z, part.forwardOffset() + shift.x);
            parts[i].setPos(at.x, this.getY() + part.yOffset() + shift.y, at.z);
        }
    }

    @Override
    public boolean anthology$hurtMultipartPart(Entity part, DamageSource source, float amount) {
        Entity[] parts = this.multipartParts;
        MultipartPartDefinition[] layout = AntzillaMultipartLayout.INSTANCE.parts();
        if (parts != null) {
            for (int i = 0; i < parts.length && i < layout.length; i++) {
                if (parts[i] == part) {
                    this.hitPart = layout[i].name();
                }
            }
        }
        try {
            return this.hurt(source, amount);
        } finally {
            this.hitPart = DIRECT_HIT;
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling().inflate(CULL_MARGIN, 0.0D, CULL_MARGIN).expandTowards(0.0D, CULL_HEIGHT, 0.0D);
        Vector3f beam = this.beam();
        if (beam != null) {
            box = box.expandTowards(Math.sin(beam.x) * beam.y, 0.0D, Math.cos(beam.x) * beam.y);
        }
        return box;
    }

    public AntzillaAction action() {
        return AntzillaAction.byId(this.entityData.get(ACTION));
    }

    public float storm(float partialTick) {
        return AntzillaStorm.amount(this.action(), this.actionTime(BossClock.renderTime(partialTick)));
    }

    public double actionTime(double time) {
        return (time - this.entityData.get(ACTION_START)) / AntzillaFight.TICKS;
    }

    public AntzillaAction.Opening openingAt(double time) {
        return this.entityData.get(SHUT) ? AntzillaAction.Opening.NONE : this.action().openingAt(this.actionTime(time));
    }

    AntzillaAction.Opening openingNow() {
        return this.openingAt(this.level().getGameTime());
    }

    void startAction(AntzillaAction action, long start) {
        if (!this.isActing()) {
            this.entityData.set(FACING, this.yBodyRot);
        }
        this.entityData.set(ACTION_START, start);
        this.entityData.set(ACTION, action.ordinal());
        this.entityData.set(SHUT, false);
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
    }

    void endAction() {
        this.stopPath();
        this.hideBeam();
        if (!this.isBuried()) {
            this.entityData.set(ACTION, AntzillaAction.NONE.ordinal());
        }
    }

    void shutOpening() {
        this.entityData.set(SHUT, true);
    }

    private boolean isActing() {
        return this.action() != AntzillaAction.NONE;
    }

    public boolean isBuried() {
        return this.action() == AntzillaAction.BURIED;
    }

    public boolean legsPlanted() {
        AntzillaAction action = this.action();
        return action != AntzillaAction.BURIED && action != AntzillaAction.EMERGE;
    }

    public float legWeight(float partialTick) {
        return Mth.lerp(partialTick, this.legWeightO, this.legWeight);
    }

    private boolean running() {
        AntzillaAction action = this.action();
        if (action != AntzillaAction.CHARGE && action != AntzillaAction.CHARGE_LOOKBACK
                && action != AntzillaAction.CHARGE_LOOKBACK_LEFT) {
            return false;
        }
        double time = this.actionTime(BossClock.renderTime(0.0F));
        return time >= ChargeAttack.RUN_STARTS - LEG_FADE_AHEAD && time < ChargeAttack.RUN_ENDS;
    }

    public LegPlanter legs() {
        return this.legs;
    }

    public boolean playsTheme() {
        return this.isAlive() && this.action() != AntzillaAction.BURIED;
    }

    public boolean duels() {
        return this.awake() && !this.inHive;
    }

    private boolean seeksRival(LivingEntity entity) {
        return entity instanceof KingEntity king && king.duels() && this.duels() && this.distanceTo(entity) < RIVAL_RANGE;
    }

    boolean awake() {
        return this.emerged && this.isAlive() && !this.meltdownStarted;
    }

    void followPath(MotionPath path) {
        this.path = path;
        this.noPhysics = true;
        this.entityData.set(MOTION, path.save());
    }

    private void stopPath() {
        if (this.path == null) {
            return;
        }
        this.path = null;
        this.noPhysics = false;
        this.entityData.set(MOTION, new CompoundTag());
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
        double angle = this.facingAngle();
        return new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
    }

    public int stage() {
        return this.entityData.get(STAGE);
    }

    boolean phaseWaiting() {
        return this.stage() == METEORS && !this.showerOver && this.awake() && !this.awaitsFood();
    }

    List<GroundMark> strikesAhead() {
        return this.fight == null ? List.of() : this.fight.marksLiveAt(this.level().getGameTime());
    }

    void joinHive(AntzillaHiveEntity hive) {
        this.hive = hive;
        this.inHive = true;
    }

    boolean callFood() {
        if (this.hive == null || this.hive.isRemoved() || this.offered) {
            return false;
        }
        this.offered = true;
        this.hive.startOffering();
        return true;
    }

    boolean awaitsFood() {
        return this.hive != null && !this.hive.isRemoved() && this.hive.offering() || this.fight != null && this.fight.feeding().feasting();
    }

    AntzillaAttack shower(AntzillaFight fight) {
        return this.hive == null ? new MeteorShowerAttack(fight) : new MeteorShowerAttack(fight, this.hive.showerAim());
    }

    void fedByHive() {
        this.sound(SoundEvents.GENERIC_EAT, 4.0F, 0.4F);
        if (this.fight != null) {
            this.fight.effects().fed(this.position().add(this.facing().scale(6.0D)), 4.0D);
        }
    }

    @Nullable
    HiveFeeding feeding() {
        return this.fight == null ? null : this.fight.feeding();
    }

    @Nullable
    AntzillaHiveEntity watchedHive() {
        return this.hive != null && !this.hive.isRemoved() && this.hive.fighting() ? this.hive : null;
    }

    void showCharges(int charges) {
        this.entityData.set(CHARGED, charges);
    }

    public boolean charged(AntzillaCharge charge) {
        return charge.in(this.entityData.get(CHARGED));
    }

    void struckByUranium(@Nullable Player thrower, float share) {
        if (!this.emerged || !this.isAlive() || this.fight == null) {
            return;
        }
        if (thrower != null) {
            this.participants.add(thrower.getUUID());
        }
        this.fight.feeding().knockOff(share);
        this.loseShare(share);
        this.fight.effects().broken(this.position().add(this.facing().scale(3.0D)).add(0.0D, 6.0D, 0.0D));
        this.shake(0.4F, 8);
        this.sound(AntzillaSounds.CRACK.get(), 3.0F, 0.9F);
        this.sound(AntzillaSounds.HURT_OPEN.get(), 3.0F, 1.0F);
    }

    void showerOver() {
        this.showerOver = true;
        if (this.stage() == METEORS) {
            this.entityData.set(STAGE, CLOSE_QUARTERS);
        }
    }

    private void raiseStage() {
        int stage = this.stage();
        float health = this.getHealth();
        float max = this.getMaxHealth();
        if (stage == CLAWS && health <= max * METEOR_FLOOR) {
            stage = this.showerOver ? CLOSE_QUARTERS : METEORS;
        }
        if (stage == CLOSE_QUARTERS && health <= max * MELTDOWN_FLOOR) {
            stage = MELTDOWN;
        }
        this.entityData.set(STAGE, stage);
    }

    public int crackStage(AntzillaPart part) {
        return AntzillaParts.unpack(this.entityData.get(PARTS), part);
    }

    public boolean partBroken(AntzillaPart part) {
        return this.crackStage(part) >= AntzillaPart.BROKEN;
    }

    boolean partWhole(AntzillaPart part) {
        return !this.parts.broken(part);
    }

    boolean hasClaw(AntzillaPart claw) {
        return this.partWhole(claw);
    }

    void mendHead() {
        this.parts.mend(AntzillaPart.HEAD);
        this.syncParts();
    }

    void crackHead() {
        this.parts.hurt(AntzillaPart.HEAD, AntzillaPart.HEAD.share() * this.getMaxHealth() * 0.5F, this.getMaxHealth());
        this.syncParts();
        this.loseShare(HEAD_CRACK_SHARE);
    }

    private void breakPart(AntzillaPart part) {
        if (part != AntzillaPart.HEAD) {
            this.parts.breakOff(part);
        }
        this.syncParts();
        this.limp();
        this.loseShare(BROKEN_PART_SHARE);
        this.shake(0.6F, 10);
        this.sound(AntzillaSounds.CRACK.get(), 4.0F, 0.8F);
        if (this.fight != null) {
            this.fight.effects().broken(this.partPosition(part));
            AntzillaAttack attack = this.fight.attack();
            if (attack != null) {
                attack.partBroken(part);
            }
        }
    }

    private void limp() {
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        int legs = (this.parts.broken(AntzillaPart.RIGHT_LEG) ? 1 : 0) + (this.parts.broken(AntzillaPart.LEFT_LEG) ? 1 : 0);
        speed.removeModifier(LIMP_ID);
        if (legs > 0) {
            speed.addTransientModifier(new AttributeModifier(LIMP_ID, "antarchy:antzilla_limp", -LIMP * legs, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    private void loseShare(float share) {
        this.setHealth(Math.max(this.floor(), this.getHealth() - this.getMaxHealth() * share));
    }

    private void syncParts() {
        this.entityData.set(PARTS, this.parts.pack(this.getMaxHealth()));
    }

    public Vec3 partPosition(AntzillaPart part) {
        Entity[] parts = this.multipartParts;
        MultipartPartDefinition[] layout = AntzillaMultipartLayout.INSTANCE.parts();
        if (parts != null) {
            for (int i = 0; i < parts.length && i < layout.length; i++) {
                if (AntzillaPart.hitBy(layout[i].name()) == part) {
                    return parts[i].position();
                }
            }
        }
        return this.position().add(0.0D, 6.0D, 0.0D);
    }

    Vec3 home() {
        return this.home == null ? this.position() : this.home;
    }

    double courtRadius() {
        return COURT_RADIUS;
    }

    List<AntzillaRibEntity> ribs() {
        Vec3 center = this.home();
        AABB court = new AABB(center, center).inflate(COURT_RADIUS + 6.0D, COURT_HEIGHT, COURT_RADIUS + 6.0D);
        return this.level().getEntitiesOfClass(AntzillaRibEntity.class, court, AntzillaRibEntity::standing);
    }

    void raiseRibs() {
        if (this.fight == null || !this.ribs().isEmpty()) {
            return;
        }
        Vec3 center = this.home();
        double turn = this.random.nextDouble() * Math.PI;
        for (int i = 0; i < RIBS; i++) {
            double angle = turn + Math.PI * 2.0D * i / RIBS;
            Vec3 at = this.fight.onCourtFloor(AntzillaFight.off(center, angle, RIB_RADIUS));
            this.level().addFreshEntity(AntzillaRibEntity.rise(this.level(), at, angle + Math.PI));
        }
    }

    private void crumbleRibs() {
        this.ribs().forEach(AntzillaRibEntity::crumble);
    }

    void emerged() {
        this.emerged = true;
        this.bossEvent.setVisible(true);
    }

    void revealBossBar() {
        this.bossEvent.setVisible(true);
    }

    void showMarks(List<GroundMark> marks) {
        this.marks = List.copyOf(marks);
        this.entityData.set(MARKS, GroundMarks.save(marks));
    }

    @Override
    public List<GroundMark> groundMarks() {
        return this.marks;
    }

    void hold(@Nullable Entity victim) {
        this.entityData.set(HELD, victim == null ? -1 : victim.getId());
    }

    void aimAt(@Nullable Entity target) {
        this.entityData.set(AIMED, target == null ? -1 : target.getId());
    }

    public int aimedId() {
        return this.entityData.get(AIMED);
    }

    public int heldId() {
        return this.entityData.get(HELD);
    }

    void showBeam(float angle, float length, float pitch) {
        this.entityData.set(BEAM, new Vector3f(angle, Math.max(0.01F, length), pitch));
    }

    void hideBeam() {
        if (this.entityData.get(BEAM).y != 0.0F) {
            this.entityData.set(BEAM, new Vector3f());
        }
    }

    @Nullable
    public Vector3f beam() {
        Vector3f beam = this.entityData.get(BEAM);
        return beam.y == 0.0F ? null : beam;
    }

    private void followBeam() {
        this.neckTurnO = this.neckTurn;
        Vector3f beam = this.beam();
        if (beam == null) {
            this.beamShown = false;
            this.beamTicks = 0;
            this.neckTurn = Math.abs(this.neckTurn) < NECK_SETTLED ? 0.0F : this.neckTurn * NECK_RETURN;
            return;
        }
        this.beamTicks++;
        this.beamBefore = this.beamShown ? this.beamNow : beam;
        this.beamNow = beam;
        this.beamShown = true;
        this.neckTurn = (float) AntzillaFight.turnBetween(this.facingAngle(), beam.x);
    }

    public float beamAge(float partialTick) {
        return this.beamTicks + partialTick;
    }

    public void showMouth(Vec3 offset) {
        this.mouthOffset = offset;
        this.mouthSeenAt = this.tickCount;
    }

    @Nullable
    public Vec3 mouthOffset() {
        return this.tickCount - this.mouthSeenAt <= MOUTH_FRESH_TICKS ? this.mouthOffset : null;
    }

    public float neckTurn(float partialTick) {
        return Mth.lerp(partialTick, this.neckTurnO, this.neckTurn);
    }

    public Vec3 beamEnd(float partialTick) {
        double angle = this.beamBefore.x + AntzillaFight.turnBetween(this.beamBefore.x, this.beamNow.x) * partialTick;
        double pitch = Mth.lerp(partialTick, this.beamBefore.z, this.beamNow.z);
        double length = Mth.lerp(partialTick, this.beamBefore.y, this.beamNow.y);
        return LaserAttack.mouth(this.facingAngle(), angle).add(LaserAttack.direction(angle, pitch).scale(length));
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.getX(), this.getY() + 6.0D, this.getZ(), sound, this.getSoundSource(), volume, pitch);
    }

    void cutSound(SoundEvent sound, double range) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        ClientboundStopSoundPacket cut = new ClientboundStopSoundPacket(BuiltInRegistries.SOUND_EVENT.getKey(sound), this.getSoundSource());
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) < range * range) {
                player.connection.send(cut);
            }
        }
    }

    void shake(float strength, int ticks) {
        float scaled = strength * (float) AntarchySettings.antzillaShakeScale();
        if (scaled > 0.0F && this.level() instanceof ServerLevel serverLevel) {
            CameraShakeSync.sendNearby(serverLevel, this.position(), scaled, ticks, SHAKE_RADIUS);
        }
    }

    void dudReturned() {
        if (this.fight != null) {
            this.fight.dudReturned();
        }
    }

    void meltdownOver() {
        this.meltdownOver = true;
    }

    void meltdownCutOff() {
        this.meltdownStarted = false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            this.tickFight();
        } else {
            this.followBeam();
        }
        if (this.path != null) {
            this.setPos(this.path.at(BossClock.now(this.level())));
            this.setDeltaMovement(Vec3.ZERO);
            this.resetFallDistance();
        }
        if (this.isActing()) {
            this.holdFacing();
        }
        this.anthology$syncMultipartParts();
        if (this.level().isClientSide) {
            this.tickLegs();
            AntzillaEffects.follow(this);
            if (this.storm(0.0F) > 0.0F) {
                AntzillaStorm.seen(this);
            }
        }
        BossVfx.stunStars(this, this.openingNow() == AntzillaAction.Opening.ALL);
    }

    private void tickLegs() {
        this.legWeightO = this.legWeight;
        if (!this.legsPlanted()) {
            this.legs.reset();
            return;
        }
        double speed = Math.hypot(this.getX() - this.xo, this.getZ() - this.zo);
        float wanted = speed > LEGS_KEEP_UP || this.running() ? 0.0F : 1.0F;
        this.legWeight = Mth.approach(this.legWeight, wanted, LEG_BLEND);
        if (this.legWeight <= 0.0F) {
            this.legs.reset();
            return;
        }
        this.legs.setLocked(this.action() == AntzillaAction.MELTDOWN);
        this.legs.tick(this, this.yBodyRot);
        this.footfalls();
    }

    private void footfalls() {
        double facing = -Math.toRadians(this.yBodyRot);
        for (int leg = 0; leg < this.footUp.length; leg++) {
            boolean up = this.legs.isStepping(leg);
            if (this.footUp[leg] && !up) {
                Vec3 rest = AntzillaLegs.RIG.leg(leg).rest();
                Vec3 foot = AntzillaFight.local(this.position(), facing, rest.x, rest.z);
                if (AntzillaLegs.RIG.leg(leg).name().startsWith("front")) {
                    this.level().playLocalSound(foot.x, foot.y, foot.z, AntzillaSounds.STEP.get(), this.getSoundSource(),
                            1.6F, 0.92F + this.random.nextFloat() * 0.16F, false);
                }
                float tremor = FOOT_TREMOR * (float) AntarchySettings.antzillaShakeScale();
                if (tremor > 0.0F) {
                    CameraShake.triggerImpact(foot, tremor, FOOT_TREMOR_TICKS, FOOT_TREMOR_RANGE);
                }
            }
            this.footUp[leg] = up;
        }
    }

    private void holdFacing() {
        float facing = this.entityData.get(FACING);
        float yaw = this.level().isClientSide ? Mth.approachDegrees(this.yBodyRot, facing, CLIENT_TURN_STEP) : facing;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    private void tickFight() {
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.isDeadOrDying() || this.fight == null) {
            return;
        }
        if (this.meltdownOver) {
            this.collapse();
            return;
        }
        if (this.isBuried() && !this.fight.busy()) {
            this.tickBuried();
            return;
        }
        this.raiseStage();
        if (this.stage() == MELTDOWN && !this.meltdownStarted) {
            this.meltdownStarted = true;
            this.fight.cancel();
            this.fight.start(new FeedingMoves.Overfeed(this.fight));
        }
        if (this.emerged) {
            this.tickEncounter();
        }
        if (this.awake()) {
            this.fight.chooser().watch();
        }
        this.fight.tick();
        if (this.isActing()) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        }
    }

    private void tickBuried() {
        this.setDeltaMovement(Vec3.ZERO);
        if (this.inHive) {
            if (this.hive == null ? ++this.hiveMissed < HIVE_PATIENCE_TICKS : !this.hive.isRemoved() && !this.hive.ready()) {
                this.rumble();
                return;
            }
        }
        if (this.carving != null && !this.carving.done()) {
            this.carving.tick((ServerLevel) this.level());
            this.rumble();
            return;
        }
        this.carving = null;
        this.fight.start(new EmergeAttack(this.fight));
    }

    private void rumble() {
        if (this.tickCount % 10 != 0) {
            return;
        }
        this.shake(0.15F, 12);
        this.sound(AntzillaSounds.DIG.get(), 3.0F, 0.95F + this.random.nextFloat() * 0.1F);
        if (this.tickCount % 20 == 0) {
            this.sound(SoundEvents.WARDEN_DIG, 3.0F, 0.4F);
        }
    }

    private void tickEncounter() {
        LivingEntity target = this.getTarget();
        if (target != null && (!this.canTargetEntity(target) || target.position().distanceTo(this.home()) > (target instanceof KingEntity ? RIVAL_LEASH : LEASH_RADIUS))) {
            this.setTarget(null);
        }
        if (this.arrival == Arrival.HORDE && this.level().getGameTime() >= this.hordeLeavesAt && !this.fight.busy()) {
            this.burrowAway();
        }
    }

    private void burrowAway() {
        this.fight.cancel();
        this.crumbleRibs();
        this.fight.effects().slam(this.position(), 8.0D);
        this.sound(AntzillaSounds.DIG.get(), 5.0F, 0.9F);
        this.bossEvent.removeAllPlayers();
        AntzillaHordeVisit.leftUnbeaten(this);
        this.discard();
    }

    public boolean canTargetEntity(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == this || entity.level() != this.level() || entity instanceof AntzillaEntity) {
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
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.FALL)) {
            return false;
        }
        if (this.level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (!this.emerged) {
            this.clink();
            return false;
        }
        double fullRange = AntarchySettings.antzillaDamageRange();
        boolean rival = source.getEntity() instanceof KingEntity;
        float falloff = rival ? 1.0F : BossCombatUtil.damageRangeMultiplier(this, source, fullRange, fullRange * RANGE_FALLOFF_MAX_RATIO);
        if (falloff <= 0.0F) {
            this.clink();
            return false;
        }
        amount *= falloff;
        String part = this.hitPart;
        boolean exposed = this.openingNow().exposes(part);
        this.hitOpen = exposed;
        if (!exposed && !rival) {
            amount *= this.action() == AntzillaAction.SCREAM ? SCREAMING : CLOSED_PLATES;
            this.clink();
        }
        if (!super.hurt(source, amount)) {
            return false;
        }
        if (source.getEntity() instanceof Player player) {
            this.participants.add(player.getUUID());
        }
        AntzillaAttack attack = this.fight == null ? null : this.fight.attack();
        if (attack != null) {
            attack.partHit(part, amount);
        }
        AntzillaPart cracked = AntzillaPart.hitBy(part);
        if (cracked != null && (exposed || cracked.countsClosed())) {
            int stage = this.crackStage(cracked);
            if (this.parts.hurt(cracked, exposed ? amount : amount * CLOSED_PART_RATE, this.getMaxHealth())) {
                this.breakPart(cracked);
            } else {
                this.syncParts();
                if (this.fight != null && this.crackStage(cracked) > stage) {
                    this.fight.effects().cracked(this.partPosition(cracked));
                }
            }
        }
        return true;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        float floor = this.floor();
        if (this.getHealth() < floor) {
            this.setHealth(floor);
        }
    }

    private float floor() {
        if (!this.showerOver) {
            return this.getMaxHealth() * (METEOR_FLOOR - (this.fight == null ? 0.0F : this.fight.feeding().knocked()));
        }
        return this.meltdownOver ? 0.0F : this.getMaxHealth() * MELTDOWN_FLOOR;
    }

    private void clink() {
        if (this.tickCount - this.lastFeedbackTick < FEEDBACK_INTERVAL_TICKS) {
            return;
        }
        this.lastFeedbackTick = this.tickCount;
        this.playSound(SoundEvents.ANVIL_LAND, 0.6F, 1.6F);
        if (this.fight != null) {
            this.fight.effects().sparks(this.position().add(0.0D, 6.0D, 0.0D));
        }
    }

    private void collapse() {
        if (this.lastHurtByPlayer != null) {
            this.lastHurtByPlayerTime = KILL_CREDIT_TICKS;
        }
        this.hurt(this.damageSources().genericKill(), Float.MAX_VALUE);
    }

    @Override
    public void die(DamageSource source) {
        boolean first = !this.dead;
        super.die(source);
        if (!first || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.fight != null) {
            this.fight.cancel();
        }
        this.crumbleRibs();
        if (this.meltdownOver && canBreakBlocks(level)) {
            RingBreaker.crater(this.blockPosition(), MeltdownAttack.RADIUS * 0.3D).finish(level);
        }
        AntzillaCarcassEntity carcass = AntzillaCarcassEntity.of(level, this.position(), this.getYRot());
        if (this.meltdownOver) {
            carcass.blasted();
        }
        level.addFreshEntity(carcass);
        this.giveScales(level);
        if (this.hive != null) {
            this.hive.bossDied();
        }
        if (this.arrival == Arrival.SUMMONED) {
            CavarynHordeManager.quietAfterAntzilla(level);
        }
    }

    private void giveScales(ServerLevel level) {
        for (UUID id : this.participants) {
            Player player = level.getPlayerByUUID(id);
            if (player == null || player.distanceTo(this) > LOOT_RANGE) {
                continue;
            }
            ItemEntity drop = new ItemEntity(level, player.getX(), player.getY() + 0.5D, player.getZ(),
                    new ItemStack(AntarchyObjects.ANTZILLA_SCALE.get(), SCALES_EACH + this.random.nextInt(3)));
            drop.setTarget(id);
            drop.setNoPickUpDelay();
            level.addFreshEntity(drop);
        }
    }

    @Override
    protected void tickDeath() {
        if (!this.level().isClientSide && !this.isRemoved()) {
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
        if (reason == RemovalReason.DISCARDED && !this.level().isClientSide) {
            if (this.hive != null) {
                this.hive.end();
            }
            this.crumbleRibs();
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.path != null || this.isBuried()) {
            this.calculateEntityAnimation(false);
            return;
        }
        super.travel(this.isActing() ? Vec3.ZERO : travelVector);
    }

    @Override
    public boolean isNoGravity() {
        return this.isBuried() || super.isNoGravity();
    }

    @Override
    public boolean isInvisible() {
        return this.isBuried() || super.isInvisible();
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return EYE_HEIGHT;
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
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return this.isActing() ? null : AntzillaSounds.AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return this.hitOpen ? AntzillaSounds.HURT_OPEN.get() : AntzillaSounds.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntzillaSounds.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Stage", this.stage());
        tag.putString("Arrival", this.arrival.name());
        tag.putBoolean("Emerged", this.emerged);
        tag.putBoolean("ShowerOver", this.showerOver);
        tag.putBoolean("InHive", this.inHive);
        tag.putBoolean("Offered", this.offered);
        tag.put("Parts", this.parts.save());
        if (this.home != null) {
            tag.putDouble("HomeX", this.home.x);
            tag.putDouble("HomeY", this.home.y);
            tag.putDouble("HomeZ", this.home.z);
        }
        if (this.hordeLeavesAt != Long.MAX_VALUE) {
            tag.putLong("HordeLeavesAt", this.hordeLeavesAt);
        }
        if (this.carving != null) {
            tag.put("Carving", this.carving.save());
        }
        ListTag fighters = new ListTag();
        for (UUID id : this.participants) {
            fighters.add(NbtUtils.createUUID(id));
        }
        tag.put("Participants", fighters);
        if (this.fight != null) {
            this.fight.chooser().save(tag);
            HiveFeeding feeding = this.fight.feeding();
            tag.putInt("KeptCharges", feeding.kept());
            tag.putBoolean("Feasted", feeding.feasted());
            tag.putFloat("KnockedOff", feeding.knocked());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.arrival = Arrival.byName(tag.getString("Arrival"));
        this.emerged = tag.getBoolean("Emerged");
        this.showerOver = tag.getBoolean("ShowerOver");
        this.inHive = tag.getBoolean("InHive");
        this.offered = tag.getBoolean("Offered");
        this.parts.load(tag.getCompound("Parts"));
        this.limp();
        this.home = tag.contains("HomeX") ? new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ")) : null;
        this.hordeLeavesAt = tag.contains("HordeLeavesAt") ? tag.getLong("HordeLeavesAt") : Long.MAX_VALUE;
        this.carving = tag.contains("Carving") ? RingBreaker.load(tag.getCompound("Carving")) : null;
        this.participants.clear();
        for (Tag fighter : tag.getList("Participants", Tag.TAG_INT_ARRAY)) {
            this.participants.add(NbtUtils.loadUUID(fighter));
        }
        this.entityData.set(STAGE, Mth.clamp(tag.getInt("Stage"), CLAWS, CLOSE_QUARTERS));
        this.entityData.set(FACING, this.getYRot());
        this.entityData.set(ACTION, (this.emerged ? AntzillaAction.NONE : AntzillaAction.BURIED).ordinal());
        this.entityData.set(ACTION_START, this.level().getGameTime());
        this.syncParts();
        if (this.fight != null) {
            this.fight.chooser().load(tag);
            this.fight.feeding().load(tag.getInt("KeptCharges"), tag.getBoolean("Feasted"), tag.getFloat("KnockedOff"));
        }
        this.bossEvent.setVisible(this.emerged);
    }

    public enum Arrival {
        SUMMONED,
        HORDE;

        static Arrival byName(String name) {
            for (Arrival arrival : values()) {
                if (arrival.name().equals(name)) {
                    return arrival;
                }
            }
            return SUMMONED;
        }
    }

    private static final class Approach extends Goal {
        private static final double CLOSE_ENOUGH = 10.0D;
        private static final int REPATH_TICKS = 10;
        private static final int IDLE_REPATH_TICKS = 5;
        private static final double REPATH_DISTANCE = 2.0D;
        private static final double ROAM = 22.0D;
        private static final double RIVAL_CLOSE_ENOUGH = 15.0D;
        private static final double RIVAL_ROAM = 34.0D;
        private static final int STUCK_TICKS = 40;
        private static final double STUCK_DISTANCE = 1.0D;

        private final AntzillaEntity boss;
        private Vec3 goal = Vec3.ZERO;
        private int repathIn;
        private Vec3 sample = Vec3.ZERO;
        private int sampleIn;

        private static double closeEnough(LivingEntity target) {
            return target instanceof KingEntity ? RIVAL_CLOSE_ENOUGH : CLOSE_ENOUGH;
        }

        Approach(AntzillaEntity boss) {
            this.boss = boss;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.boss.getTarget();
            return this.boss.awake() && !this.boss.isActing() && target != null && this.boss.distanceTo(target) > closeEnough(target);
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
            double roam = target instanceof KingEntity ? RIVAL_ROAM : ROAM;
            if (toward.distanceTo(home) > roam) {
                toward = home.add(toward.subtract(home).normalize().scale(roam));
            }
            if (--this.sampleIn <= 0) {
                Vec3 here = this.boss.position();
                if (here.distanceTo(this.sample) < STUCK_DISTANCE && here.distanceTo(toward) > closeEnough(target)) {
                    this.boss.markStuck();
                }
                this.sample = here;
                this.sampleIn = STUCK_TICKS;
            }
            if (--this.repathIn <= 0 || toward.distanceTo(this.goal) > REPATH_DISTANCE
                    || this.boss.getNavigation().isDone() && this.repathIn <= REPATH_TICKS - IDLE_REPATH_TICKS) {
                this.goal = toward;
                this.repathIn = REPATH_TICKS;
                this.boss.getNavigation().moveTo(toward.x, toward.y, toward.z, 1.0D);
            }
        }

        @Override
        public void start() {
            this.sample = this.boss.position();
            this.sampleIn = STUCK_TICKS;
            this.repathIn = 0;
        }

        @Override
        public void stop() {
            this.boss.getNavigation().stop();
        }
    }
}
