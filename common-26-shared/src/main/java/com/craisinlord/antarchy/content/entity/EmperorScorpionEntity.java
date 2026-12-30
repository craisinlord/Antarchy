package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.craisinlord.anthology.boss.ground.GroundMarks;
import com.craisinlord.antarchy.content.entity.emperor.ClawWallEntity;
import com.craisinlord.antarchy.content.entity.emperor.EmperorAction;
import com.craisinlord.antarchy.content.entity.emperor.EmperorAnimationController;
import com.craisinlord.antarchy.content.entity.emperor.EmperorDefeat;
import com.craisinlord.antarchy.content.entity.emperor.EmperorFight;
import com.craisinlord.antarchy.content.entity.emperor.EmperorGoals;
import com.craisinlord.antarchy.content.entity.emperor.EmperorSkin;
import com.craisinlord.antarchy.content.entity.emperor.EmptyShellEntity;
import com.craisinlord.antarchy.content.entity.emperor.SmallScorpions;
import com.craisinlord.antarchy.content.entity.emperor.VenomLook;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import com.craisinlord.anthology.shake.CameraShakeSync;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2f;
import org.joml.Vector3f;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.joml.Vector3fc;

public class EmperorScorpionEntity extends SteadfastMonster implements GeoEntity, GlimmerEcho, GroundMarkSource {
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> ACTION_START = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> ACTION_SPEED = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> MOTION = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> MARKS = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> POOLS = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3fc> TAIL_AIM = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO = SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int LAST_STAGE = 3;
    private static final float[] STAGE_FLOORS = {0.6F, 0.25F};
    private static final float OPENING_DAMAGE_MULTIPLIER = 1.25F;
    private static final float MOLTED_DAMAGE_MULTIPLIER = 1.2F;
    private static final double WAKE_RANGE = 14.0D;
    private static final double GLIMMER_WAKE_RANGE = 40.0D;
    private static final double ALOFT_RISE = 0.3D;
    private static final float CLIENT_TURN_STEP = 24.0F;
    private static final float WALKING_SPEED = 0.05F;
    private static final float TAIL_AIM_STEP = 0.3F;
    private static final double STUCK_STING_AHEAD = 7.6D;
    private static final double STARS_AHEAD = 2.0D;
    private static final double STARS_UP = 3.2D;
    private static final double POOL_FADE_SECONDS = 0.25D;
    private static final int VFX_KEYS = 1 << 29;
    private static int nextVfxKey;
    private static final float SHAKE_RADIUS = 48.0F;
    private static final int SHORTEST_REST_TICKS = 6;
    private static final int BOSS_BAR_FADE_TICKS = 60;
    private static final double[][] SEATS = {
            {-0.5D, 1.2D, 0.4D}, {0.5D, 1.2D, 0.4D}, {-0.5D, 1.2D, -0.7D}, {0.5D, 1.2D, -0.7D}, {0.0D, 1.2D, -1.7D}, {0.0D, 1.4D, -0.1D}
    };

    private static final double RANGE_FALLOFF_MAX_RATIO = 80.0D / 48.0D;
    private static final int FEEDBACK_INTERVAL_TICKS = 10;
    private static final double LEASH_RADIUS = 96.0D;
    private static final double HOME_REACHED = 3.0D;
    private static final double RESET_PARTICIPANT_RADIUS = 32.0D;
    private static final int RESET_DELAY_TICKS = 240;
    private static final int PLAYER_KILL_MEMORY_TICKS = 100;
    private static final double LOOT_CREDIT_RANGE = 64.0D;
    private static final String HELD_LOOT_KEY = "HeldLoot";

    private static final int GLIMMER_XP_MULTIPLIER = 5;
    private static final double GLIMMER_ABANDON_RANGE = 48.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE,
            Antarchy.id("entities/emperor_scorpion_glimmer"));

    private static final double NATURAL_SPAWN_SEPARATION = 128.0D;
    private static final ResourceKey<Level> THORAXIS_KEY = ResourceKey.create(Registries.DIMENSION, Antarchy.id("thoraxis"));
    private static final ResourceKey<Biome> DREAM_DUNES = ResourceKey.create(Registries.BIOME, Antarchy.id("dream_dunes"));

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new EntityLinkedServerBossEvent(this, this.getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    @Nullable
    private final EmperorFight fight;
    private List<GroundMark> marks = List.of();
    private List<GroundMark> pools = List.of();
    private final Map<GroundMark, Integer> shownPools = new HashMap<>();
    @Nullable
    private MotionPath path;
    @Nullable
    private EmperorSkin skinBefore = EmperorSkin.STONE;
    private EmperorSkin skinShown = EmperorSkin.STONE;
    private int skinChangeTick = -100;
    private Vector2f tailAimBefore = new Vector2f();
    private Vector2f tailAimNow = new Vector2f();
    private int lastFeedbackTick = -FEEDBACK_INTERVAL_TICKS;
    @Nullable
    private EmptyShellEntity shell;
    private boolean courtSeen;
    private boolean molted;
    private boolean seated;
    private boolean settled;
    private int spared;
    private boolean hasTakenDamage;
    private boolean encounterActive;
    private boolean returning;
    private int disengageTicks;
    @Nullable
    private BlockPos encounterHome;
    private int glimmerAbandonTicks;
    private boolean holdingLoot;
    private boolean killedByPlayer;
    @Nullable
    private UUID killer;
    @Nullable
    private DamageSource killingBlow;

    public EmperorScorpionEntity(EntityType<? extends EmperorScorpionEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = AntarchySettings.emperorScorpionXpReward();
        this.fight = level instanceof ServerLevel serverLevel ? new EmperorFight(this, serverLevel) : null;
        this.bossEvent.setDarkenScreen(false);
        this.bossEvent.setVisible(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.emperorScorpionHealth())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.emperorScorpionMovementSpeed())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.emperorScorpionAttackDamage())
                .add(Attributes.ARMOR, AntarchySettings.emperorScorpionArmor())
                .add(Attributes.ARMOR_TOUGHNESS, 10.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, AntarchySettings.emperorScorpionKnockbackResistance())
                .add(Attributes.FOLLOW_RANGE, AntarchySettings.emperorScorpionFollowRange());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnData) {
        double health = AntarchySettings.emperorScorpionHealth();
        if (this.isGlimmerEcho()) {
            health *= AntarchySettings.glimmerEmperorScorpionHealthMultiplier();
        }
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, health);
        if (ThoraxisUndersideManager.isUndersideCeilingSpot(level, this.blockPosition(), this.getType())) {
            ThoraxisUndersideManager.applyUndersideInversion(this);
        }
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    public static boolean canSpawn(EntityType<EmperorScorpionEntity> entityType, ServerLevelAccessor level,
                                   EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE
                || spawnReason == EntitySpawnReason.SPAWNER
                || spawnReason == EntitySpawnReason.TRIAL_SPAWNER
                || spawnReason == EntitySpawnReason.COMMAND) {
            return true;
        }
        if (!level.getLevel().dimension().equals(THORAXIS_KEY)) {
            return false;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        return isValidSpawnSpot(entityType, level, spawnReason, pos, random)
                && (spawnReason != EntitySpawnReason.NATURAL || !hasNearbyEmperor(level, pos));
    }

    private static boolean isValidSpawnSpot(EntityType<EmperorScorpionEntity> entityType, ServerLevelAccessor level,
                                            EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (ThoraxisUndersideManager.isUndersideCeilingSpawn(entityType, level, pos)) {
            return true;
        }
        if (pos.getY() < 0 && level.getBiome(pos).is(DREAM_DUNES) && level.isEmptyBlock(pos)) {
            BlockState below = level.getBlockState(pos.below());
            return !below.is(Blocks.BEDROCK) && below.isFaceSturdy(level, pos.below(), Direction.UP);
        }
        return Monster.checkMonsterSpawnRules(entityType, level, spawnReason, pos, random);
    }

    private static boolean hasNearbyEmperor(ServerLevelAccessor level, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        return !level.getLevel().getEntitiesOfClass(
                EmperorScorpionEntity.class,
                new AABB(pos).inflate(NATURAL_SPAWN_SEPARATION),
                emperor -> emperor.isAlive()
                        && !emperor.isGlimmerEcho()
                        && emperor.distanceToSqr(center) < NATURAL_SPAWN_SEPARATION * NATURAL_SPAWN_SEPARATION
        ).isEmpty();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, EmperorAction.SLEEP.ordinal());
        builder.define(ACTION_START, 0L);
        builder.define(ACTION_SPEED, 1.0F);
        builder.define(MOTION, "");
        builder.define(MARKS, "");
        builder.define(POOLS, "");
        builder.define(FACING, 0.0F);
        builder.define(STAGE, 1);
        builder.define(SKIN, EmperorSkin.STONE.ordinal());
        builder.define(TAIL_AIM, new Vector3f());
        builder.define(GLIMMER_ECHO, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide()) {
            return;
        }
        if (MARKS.equals(key)) {
            this.marks = GroundMarks.load(BossSyncTags.decode(this.entityData.get(MARKS)));
        } else if (POOLS.equals(key)) {
            this.pools = GroundMarks.load(BossSyncTags.decode(this.entityData.get(POOLS)));
        } else if (SKIN.equals(key)) {
            if (this.skin() != this.skinShown) {
                this.skinBefore = this.tickCount == 0 ? this.skin() : this.skinShown;
                this.skinShown = this.skin();
                this.skinChangeTick = this.tickCount;
            }
        } else if (MOTION.equals(key)) {
            this.path = MotionPath.load(BossSyncTags.decode(this.entityData.get(MOTION)));
            this.noPhysics = this.path != null;
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new EmperorGoals.Busy(this));
        this.goalSelector.addGoal(2, new EmperorGoals.Return(this));
        this.goalSelector.addGoal(3, new EmperorGoals.Chase(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(EmperorAnimationController.create(this));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public EmperorAction action() {
        return EmperorAction.byId(this.entityData.get(ACTION));
    }

    public double actionTime(double time) {
        return (time - this.entityData.get(ACTION_START)) / EmperorFight.TICKS * this.entityData.get(ACTION_SPEED);
    }

    public EmperorAction.Opening openingAt(double time) {
        return this.action().openingAt(this.actionTime(time));
    }

    public void startAction(EmperorAction action, long start, float speed) {
        if (!this.isActing() || this.isAsleep()) {
            this.entityData.set(FACING, this.yBodyRot);
        }
        this.entityData.set(ACTION_START, start);
        this.entityData.set(ACTION_SPEED, speed);
        this.entityData.set(ACTION, action.ordinal());
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
    }

    public void endAction() {
        this.stopPath();
        if (!this.isAsleep() && this.action() != EmperorAction.DEFEAT) {
            this.entityData.set(ACTION, EmperorAction.NONE.ordinal());
        }
    }

    public boolean isAsleep() {
        return this.action() == EmperorAction.SLEEP;
    }

    private boolean isActing() {
        return this.action() != EmperorAction.NONE;
    }

    public boolean isBusy() {
        return this.isActing() || this.fight != null && this.fight.busy();
    }

    private void fallAsleep() {
        this.entityData.set(FACING, this.yBodyRot);
        this.entityData.set(ACTION_START, this.level().getGameTime());
        this.entityData.set(ACTION_SPEED, 1.0F);
        this.entityData.set(ACTION, EmperorAction.SLEEP.ordinal());
        this.showSkin(EmperorSkin.STONE);
        this.setTarget(null);
        this.bossEvent.setVisible(false);
        this.fight.small().sleepAll();
    }

    private void wakeUp() {
        this.encounterActive = true;
        this.disengageTicks = 0;
        if (this.encounterHome == null) {
            this.encounterHome = this.blockPosition();
        }
        this.fight.wake();
    }

    public void revealBossBar() {
        this.bossEvent.setVisible(true);
    }

    public int stage() {
        return this.entityData.get(STAGE);
    }

    public boolean phaseWaiting() {
        int stage = this.stage();
        return this.isAlive() && !this.isAsleep() && (stage >= LAST_STAGE ? !this.molted : stage == 2 && !this.courtSeen);
    }

    public void courtSeen() {
        this.courtSeen = true;
    }

    public void becomeMolted() {
        this.molted = true;
        this.showSkin(EmperorSkin.MOLTED);
    }

    public EmperorSkin skin() {
        return EmperorSkin.byId(this.entityData.get(SKIN));
    }

    public void showSkin(EmperorSkin skin) {
        this.entityData.set(SKIN, (skin == EmperorSkin.NORMAL && this.molted ? EmperorSkin.MOLTED : skin).ordinal());
    }

    public EmperorSkin skinBefore() {
        return this.skinBefore;
    }

    public float skinAge(float partialTick) {
        return this.tickCount - this.skinChangeTick + partialTick;
    }

    @Nullable
    public EmptyShellEntity shell() {
        return this.shell == null || this.shell.isRemoved() ? null : this.shell;
    }

    public void setShell(@Nullable EmptyShellEntity shell) {
        this.shell = shell;
    }

    public void spare() {
        this.spared++;
    }

    public int spared() {
        return this.spared;
    }

    public void scorpionDied(ScorpionEntity scorpion) {
        this.fight.scorpionDied(scorpion);
    }

    public boolean canBeBoarded() {
        return this.isAlive() && this.stage() < LAST_STAGE && switch (this.action()) {
            case NONE, SNAP, REPLY_SNAP, TAIL_DUEL, VENOM_SPIT, HUNT, COURT -> true;
            default -> false;
        };
    }

    public void aimTail(float side, float ahead) {
        this.entityData.set(TAIL_AIM, new Vector3f(side, 0.0F, ahead));
    }

    public Vector2f tailAim(float partialTick) {
        return new Vector2f(Mth.lerp(partialTick, this.tailAimBefore.x, this.tailAimNow.x), Mth.lerp(partialTick, this.tailAimBefore.y, this.tailAimNow.y));
    }

    private void moveTail() {
        Vector3fc wanted = this.entityData.get(TAIL_AIM);
        this.tailAimBefore = this.tailAimNow;
        this.tailAimNow = new Vector2f(this.tailAimNow).lerp(new Vector2f(wanted.x(), wanted.z()), TAIL_AIM_STEP);
    }

    public void followPath(MotionPath path) {
        this.path = path;
        this.noPhysics = true;
        this.entityData.set(MOTION, BossSyncTags.encode(path.save()));
    }

    private void stopPath() {
        if (this.path == null) {
            return;
        }
        Vec3 landing = this.isAloft() ? this.path.end() : this.position();
        this.path = null;
        this.noPhysics = false;
        this.entityData.set(MOTION, "");
        this.setPos(landing);
        this.setDeltaMovement(Vec3.ZERO);
        this.setOnGround(true);
    }

    private boolean isAloft() {
        return this.path != null && this.action() == EmperorAction.CLAW_CAGE
                && this.getY() > Math.max(this.path.at(this.path.startTime()).y, this.path.end().y) + ALOFT_RISE;
    }

    public void showMarks(List<GroundMark> marks, List<GroundMark> pools) {
        this.marks = List.copyOf(marks);
        this.pools = List.copyOf(pools);
        this.entityData.set(MARKS, BossSyncTags.encode(GroundMarks.save(marks)));
        this.entityData.set(POOLS, BossSyncTags.encode(GroundMarks.save(pools)));
    }

    @Override
    public List<GroundMark> groundMarks() {
        return this.marks;
    }

    public void turnTo(double angle, float maxDegrees) {
        float desired = (float) -Math.toDegrees(angle);
        this.entityData.set(FACING, Mth.wrapDegrees(Mth.approachDegrees(this.entityData.get(FACING), desired, maxDegrees)));
    }

    public double facingAngle() {
        return -Math.toRadians(this.isActing() ? this.entityData.get(FACING) : this.yBodyRot);
    }

    public Vec3 facing() {
        double angle = this.facingAngle();
        return new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
    }

    public boolean isScuttling() {
        return this.walkAnimation.speed() > WALKING_SPEED;
    }

    public double paceMultiplier() {
        return this.fight == null ? 1.0D : this.fight.speed();
    }

    public void sound(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(), sound, this.getSoundSource(), volume, pitch);
    }

    public void creak() {
        this.sound(AntarchySoundEvents.SCORPION_AMBIENT.get(), 1.8F, 0.55F);
    }

    public void rattle() {
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_AMBIENT.get(), 1.6F, 1.6F);
    }

    public void shake(float strength, int ticks) {
        if (this.level() instanceof ServerLevel serverLevel) {
            CameraShakeSync.sendNearby(serverLevel, this.position(), strength, ticks, SHAKE_RADIUS);
        }
    }

    public int restTicks(int ticks) {
        double scaled = this.isGlimmerEcho() ? ticks * AntarchySettings.glimmerEmperorScorpionCooldownMultiplier() : ticks;
        return Math.max(SHORTEST_REST_TICKS, (int) Math.round(scaled));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.moveTail();
            this.tickVenomLook();
        } else {
            this.tickFight();
        }
        if (this.path != null) {
            this.setPos(this.path.at(BossClock.now(this.level())));
            this.setDeltaMovement(Vec3.ZERO);
            this.setOnGround(!this.isAloft());
            this.resetFallDistance();
        }
        if (this.isActing()) {
            this.holdFacing();
        }
    }

    private void tickVenomLook() {
        long now = BossClock.now(this.level());
        boolean upright = GravityApi.getGravityDirection(this) == GravityDirection.DOWN;
        for (GroundMark pool : this.pools) {
            if (pool.live(now)) {
                VenomLook.fill(this.level(), this, pool, upright);
                if (upright && !this.shownPools.containsKey(pool)) {
                    int key = VFX_KEYS | nextVfxKey++ & 0xFFFFFF;
                    this.shownPools.put(pool, key);
                    BossVfx.venomPool(this, pool.center(), pool.first(), (pool.strike() + pool.hold() - now + 1L) / 20.0D, key);
                }
            }
        }
        this.shownPools.entrySet().removeIf(shown -> {
            if (this.pools.contains(shown.getKey()) && !shown.getKey().expired(now)) {
                return false;
            }
            BossVfx.fade(this.level(), shown.getKey().center(), shown.getValue(), POOL_FADE_SECONDS);
            return true;
        });
        boolean stuck = this.action() == EmperorAction.LAST_STING && this.openingAt(now) != EmperorAction.Opening.NONE;
        BossVfx.stunStars(this, stuck, this.position().add(this.facing().scale(STARS_AHEAD)).add(0.0D, STARS_UP, 0.0D));
        if (stuck) {
            VenomLook.ooze(this.level(), this, this.position().add(this.facing().scale(STUCK_STING_AHEAD)));
        }
    }

    private void holdFacing() {
        float facing = this.entityData.get(FACING);
        float yaw = this.level().isClientSide() ? Mth.approachDegrees(this.yBodyRot, facing, CLIENT_TURN_STEP) : facing;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    private void tickFight() {
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.isDeadOrDying()) {
            return;
        }
        if (this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 3, 4);
            if (this.tickGlimmerAbandonment()) {
                return;
            }
        }
        this.settle();
        this.tickEncounter();
        this.raiseStage();
        if (this.isAsleep() && this.hasParticipantWithin(this.isGlimmerEcho() ? GLIMMER_WAKE_RANGE : WAKE_RANGE)) {
            this.wakeUp();
        }
        if (!this.isAsleep()) {
            this.fight.chooser().watch();
        }
        this.fight.tick();
        if (this.isActing()) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        }
    }

    private void settle() {
        if (this.settled) {
            return;
        }
        this.settled = true;
        this.fight.small().gather();
        if (!this.seated) {
            this.seated = true;
            this.fight.small().fillSeats();
        }
    }

    private void raiseStage() {
        int stage = this.stage();
        while (stage < LAST_STAGE && this.getHealth() <= this.getMaxHealth() * STAGE_FLOORS[stage - 1]) {
            stage++;
        }
        this.entityData.set(STAGE, stage);
    }

    private boolean hasParticipantWithin(double range) {
        double rangeSqr = range * range;
        for (Player player : this.level().players()) {
            if (this.canTargetEntity(player) && this.distanceToSqr(player) <= rangeSqr) {
                return true;
            }
        }
        return false;
    }

    private void tickEncounter() {
        if (this.isAsleep()) {
            return;
        }
        if (this.encounterHome == null) {
            this.encounterHome = this.blockPosition();
        }
        LivingEntity target = this.getTarget();
        if (target != null && (this.returning || !this.canTargetEntity(target) || !this.withinLeash(target))) {
            this.setTarget(null);
            target = null;
        }
        if (this.isBusy()) {
            return;
        }
        if (target != null) {
            this.encounterActive = true;
            this.disengageTicks = 0;
            if (!this.withinLeash(this)) {
                this.returning = true;
                this.setTarget(null);
                this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 1.5F, 0.8F);
            }
            return;
        }
        if (!this.encounterActive && this.getHealth() < this.getMaxHealth()) {
            return;
        }
        if (!this.returning && this.hasParticipantWithin(RESET_PARTICIPANT_RADIUS)) {
            this.disengageTicks = 0;
            return;
        }
        this.disengageTicks++;
        if (this.disengageTicks >= RESET_DELAY_TICKS || this.returning && this.isHome()) {
            if (this.getHealth() >= this.getMaxHealth()) {
                this.resetEncounter();
            } else {
                this.leaveEncounter();
            }
        }
    }

    private boolean withinLeash(Entity entity) {
        return this.encounterHome == null || entity.distanceToSqr(Vec3.atBottomCenterOf(this.encounterHome)) <= LEASH_RADIUS * LEASH_RADIUS;
    }

    private boolean isHome() {
        return this.encounterHome == null || this.distanceToSqr(Vec3.atBottomCenterOf(this.encounterHome)) <= HOME_REACHED * HOME_REACHED;
    }

    @Nullable
    public BlockPos encounterHome() {
        return this.encounterHome;
    }

    public boolean isReturning() {
        return this.returning;
    }

    public boolean shouldWalkHome() {
        return !this.isBusy() && this.getTarget() == null && this.disengageTicks > 0 && !this.isHome();
    }

    private void leaveEncounter() {
        this.fight.cancel();
        this.fight.venom().clear();
        this.fight.small().discardAll();
        this.encounterActive = false;
        this.returning = false;
        this.disengageTicks = 0;
        this.getNavigation().stop();
        this.goHome();
        this.fight.small().fillSeats();
    }

    private void resetEncounter() {
        this.fight.cancel();
        this.fight.chooser().reset();
        this.fight.venom().clear();
        this.fight.small().discardAll();
        EmptyShellEntity left = this.shell();
        if (left != null) {
            left.crumble();
        }
        this.shell = null;
        this.molted = false;
        this.courtSeen = false;
        this.spared = 0;
        this.entityData.set(STAGE, 1);
        this.encounterActive = false;
        this.returning = false;
        this.hasTakenDamage = false;
        this.disengageTicks = 0;
        this.getNavigation().stop();
        this.setHealth(this.getMaxHealth());
        this.goHome();
        this.fallAsleep();
        this.fight.small().fillSeats();
    }

    private void goHome() {
        this.sendReturnEffects();
        BlockPos home = this.encounterHome;
        if (home != null && !this.isHome() && this.level().hasChunkAt(home)) {
            Vec3 destination = Vec3.atBottomCenterOf(home);
            this.snapTo(destination.x, destination.y, destination.z, this.getYRot(), this.getXRot());
            this.setDeltaMovement(Vec3.ZERO);
            this.sendReturnEffects();
        }
    }

    private void sendReturnEffects() {
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.POOF), this.getX(), this.getY() + 0.5D, this.getZ(),
                    30, this.getBbWidth() * 0.4D, 0.3D, this.getBbWidth() * 0.4D, 0.03D);
        }
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 1.5F, 0.6F);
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
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        boolean wasGlimmerEcho = this.isGlimmerEcho();
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        int baseXpReward = AntarchySettings.emperorScorpionXpReward();
        this.xpReward = glimmerEcho ? baseXpReward * GLIMMER_XP_MULTIPLIER : baseXpReward;
        if (glimmerEcho || wasGlimmerEcho) {
            AttributeInstance attackDamage = this.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attackDamage != null) {
                attackDamage.setBaseValue(AntarchySettings.emperorScorpionAttackDamage() * this.glimmerEchoDamageMultiplier());
            }
        }
        this.bossEvent.setName(this.getDisplayName());
        this.bossEvent.setColor(glimmerEcho ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.PURPLE);
    }

    @Override
    public float glimmerEchoDamageMultiplier() {
        return this.isGlimmerEcho() ? (float) AntarchySettings.glimmerEmperorScorpionDamageMultiplier() : 1.0F;
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.emperor_scorpion.glimmer") : super.getTypeName();
    }

    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        if (this.isGlimmerEcho()) {
            this.dropFromLootTable(level, damageSource, causedByPlayer, GLIMMER_LOOT_TABLE);
            return;
        }
        super.dropFromLootTable(level, damageSource, causedByPlayer);
    }

    public boolean canTargetEntity(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity.level() != this.level() || entity == this || entity.getType() == this.getType() || entity instanceof ScorpionEntity) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator() && this.level().getDifficulty() != Difficulty.PEACEFUL;
        }
        return entity instanceof Mob && entity.isAttackable();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !this.isAsleep() && !this.returning && this.canTargetEntity(target) && this.withinLeash(target) && super.canAttack(target);
    }

    private boolean isSealed() {
        return this.isAsleep() || this.skin().stone() || this.action() == EmperorAction.MOLT;
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN)) {
            return false;
        }
        if (this.level().isClientSide() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurtServer(serverLevel, source, amount);
        }
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= (1.0F - (float) AntarchySettings.bossMagicWardReductionFraction());
        }
        if (this.skin().stone() && source.getEntity() instanceof LivingEntity hitter && !(hitter instanceof ScorpionEntity)) {
            double range = AntarchySettings.emperorScorpionDamageRange();
            if (this.fight.hitStone(hitter, amount * BossCombatUtil.damageRangeMultiplier(this, source, range, range * RANGE_FALLOFF_MAX_RATIO))) {
                return false;
            }
        }
        if (this.isSealed()) {
            this.clink();
            if (this.isAsleep() && this.isAlive() && source.getEntity() instanceof LivingEntity attacker && this.canTargetEntity(attacker)) {
                this.wakeUp();
            }
            return false;
        }
        double fullRange = AntarchySettings.emperorScorpionDamageRange();
        float falloff = BossCombatUtil.damageRangeMultiplier(this, source, fullRange, fullRange * RANGE_FALLOFF_MAX_RATIO);
        if (falloff < 1.0F) {
            this.clink();
            if (falloff <= 0.0F) {
                return false;
            }
            amount *= falloff;
        }
        if (this.openingAt(this.level().getGameTime()) != EmperorAction.Opening.NONE) {
            amount *= OPENING_DAMAGE_MULTIPLIER;
        }
        if (this.molted) {
            amount *= MOLTED_DAMAGE_MULTIPLIER;
        }
        boolean hurt = super.hurtServer(serverLevel, source, amount);
        this.hasTakenDamage |= hurt;
        return hurt;
    }

    @Override
    protected void actuallyHurt(ServerLevel serverLevel, DamageSource source, float amount) {
        super.actuallyHurt(serverLevel, source, amount);
        if (this.molted || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        float limit = this.getMaxHealth() * STAGE_FLOORS[Math.min(this.stage(), LAST_STAGE - 1) - 1];
        if (this.getHealth() < limit) {
            this.setHealth(limit);
        }
    }

    private void clink() {
        if (this.tickCount - this.lastFeedbackTick < FEEDBACK_INTERVAL_TICKS) {
            return;
        }
        this.lastFeedbackTick = this.tickCount;
        this.playSound(BlockSounds.vanilla("block.deepslate.hit"), 1.5F, 0.6F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.ENCHANTED_HIT), this.getX(), this.getY() + this.getBbHeight() * 0.6D, this.getZ(),
                    10, this.getBbWidth() * 0.4D, this.getBbHeight() * 0.3D, this.getBbWidth() * 0.4D, 0.1D);
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public void lavaHurt() {
    }

    @Override
    public float maxUpStep() {
        return 1.5F;
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.path != null) {
            this.calculateEntityAnimation(false);
            return;
        }
        super.travel(this.isActing() ? Vec3.ZERO : travelVector);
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
    protected void doPush(Entity entity) {
        if (!this.isActing()) {
            super.doPush(entity);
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
    public boolean canCollideWith(Entity entity) {
        return !(entity instanceof ClawWallEntity) && !(entity instanceof EmptyShellEntity) && super.canCollideWith(entity);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof ScorpionEntity scorpion && scorpion.enlisted() && this.getPassengers().size() < SmallScorpions.SEATS;
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (passenger instanceof ScorpionEntity scorpion) {
            double[] seat = SEATS[Math.clamp(scorpion.seat(), 0, SEATS.length - 1)];
            double angle = -Math.toRadians(this.yBodyRot);
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            move.accept(passenger, this.getX() - cos * seat[0] + sin * seat[2], this.getY() + seat[1], this.getZ() + sin * seat[0] + cos * seat[2]);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        if (this.isGlimmerEcho() || this.hasTakenDamage || this.tickCount < AntarchySettings.emperorScorpionMinDespawnTicks()) {
            return false;
        }
        return super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    public void die(DamageSource damageSource) {
        boolean first = !this.dead;
        if (first && this.fight != null) {
            this.fight.cancel();
            this.fight.venom().clear();
            this.startAction(EmperorAction.DEFEAT, this.level().getGameTime(), 1.0F);
            this.showSkin(EmperorSkin.NORMAL);
            this.revealBossBar();
            this.fight.defeat().begin();
        }
        super.die(damageSource);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        this.fight.defeat().tick(this.deathTime);
        if (this.deathTime == BOSS_BAR_FADE_TICKS) {
            this.bossEvent.setVisible(false);
        }
        if (this.deathTime >= EmperorDefeat.LOOT_TICK) {
            this.releaseLoot(serverLevel);
        }
        if (this.deathTime >= EmperorDefeat.LENGTH && !this.isRemoved()) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.POOF), this.getX(), this.getY() + 0.8D, this.getZ(), 60, 2.0D, 0.6D, 2.0D, 0.04D);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        this.holdingLoot = true;
        this.killingBlow = source;
        this.killedByPlayer = this.lastHurtByPlayerMemoryTime > 0;
        this.killer = this.killedByPlayer && this.lastHurtByPlayer != null ? this.lastHurtByPlayer.getUUID() : null;
    }

    private void releaseLoot(ServerLevel level) {
        if (!this.holdingLoot) {
            return;
        }
        this.holdingLoot = false;
        Player credited = this.killer == null ? null : level.getServer().getPlayerList().getPlayer(this.killer);
        if (credited == null && this.killer != null) {
            credited = level.getNearestPlayer(this, LOOT_CREDIT_RANGE);
        }
        this.lastHurtByPlayer = credited == null ? null : EntityReference.of(credited);
        this.lastHurtByPlayerMemoryTime = this.killedByPlayer ? PLAYER_KILL_MEMORY_TICKS : 0;
        DamageSource source = this.killingBlow;
        if (source == null) {
            source = credited != null ? this.damageSources().playerAttack(credited) : this.damageSources().generic();
        }
        super.dropAllDeathLoot(level, source);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.fight != null && reason.shouldDestroy() && !this.isRemoved()) {
            this.fight.cancel();
            this.fight.venom().clear();
            this.fight.defeat().end();
            EmptyShellEntity left = this.shell();
            if (left != null) {
                left.crumble();
            }
        }
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return this.isActing() ? null : AntarchySoundEvents.EMPEROR_SCORPION_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AntarchySoundEvents.EMPEROR_SCORPION_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.EMPEROR_SCORPION_HURT.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer serverPlayer) {
        super.startSeenByPlayer(serverPlayer);
        this.bossEvent.addPlayer(serverPlayer);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer serverPlayer) {
        super.stopSeenByPlayer(serverPlayer);
        this.bossEvent.removePlayer(serverPlayer);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        CompoundTag tag = new CompoundTag();
        if (this.isAloft()) {
            Vec3 landing = this.path.end();
            output.store("Pos", Vec3.CODEC, landing);
        }
        tag.putInt("Stage", this.stage());
        tag.putBoolean("Asleep", this.isAsleep());
        tag.putBoolean("CourtSeen", this.courtSeen);
        tag.putBoolean("Molted", this.molted);
        tag.putBoolean("Seated", this.seated);
        tag.putInt("Spared", this.spared);
        tag.putBoolean("HasTakenDamage", this.hasTakenDamage);
        tag.putBoolean("EncounterActive", this.encounterActive);
        tag.putBoolean("LeashReturning", this.returning);
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        if (this.encounterHome != null) {
            tag.putInt("EncounterHomeX", this.encounterHome.getX());
            tag.putInt("EncounterHomeY", this.encounterHome.getY());
            tag.putInt("EncounterHomeZ", this.encounterHome.getZ());
        }
        if (this.fight != null) {
            this.fight.chooser().save(tag);
        }
        if (this.holdingLoot) {
            CompoundTag loot = new CompoundTag();
            loot.putBoolean("KilledByPlayer", this.killedByPlayer);
            if (this.killer != null) {
                loot.store("Killer", UUIDUtil.CODEC, this.killer);
            }
            tag.put(HELD_LOOT_KEY, loot);
        }
        output.store("EmperorScorpionData", CompoundTag.CODEC, tag);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        CompoundTag tag = input.read("EmperorScorpionData", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        this.setGlimmerEcho(tag.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        this.encounterHome = tag.contains("EncounterHomeX")
                ? new BlockPos(tag.getIntOr("EncounterHomeX", 0), tag.getIntOr("EncounterHomeY", 0), tag.getIntOr("EncounterHomeZ", 0)) : null;
        this.encounterActive = tag.getBooleanOr("EncounterActive", false);
        this.returning = tag.getBooleanOr("LeashReturning", false);
        this.hasTakenDamage = tag.getBooleanOr("HasTakenDamage", false);
        this.entityData.set(STAGE, Math.clamp(tag.contains("Stage") ? tag.getIntOr("Stage", 0) : 1, 1, LAST_STAGE));
        this.raiseStage();
        this.courtSeen = tag.getBooleanOr("CourtSeen", false);
        this.molted = tag.getBooleanOr("Molted", false);
        this.seated = tag.getBooleanOr("Seated", false);
        this.spared = tag.getIntOr("Spared", 0);
        if (this.fight != null) {
            this.fight.chooser().load(tag);
        }
        boolean asleep = tag.contains("Asleep") ? tag.getBooleanOr("Asleep", false) : !this.encounterActive && this.getHealth() >= this.getMaxHealth();
        this.entityData.set(ACTION, (asleep ? EmperorAction.SLEEP : EmperorAction.NONE).ordinal());
        this.entityData.set(FACING, this.getYRot());
        this.showSkin(asleep ? EmperorSkin.STONE : EmperorSkin.NORMAL);
        this.bossEvent.setVisible(!asleep);
        if (this.isDeadOrDying()) {
            this.entityData.set(ACTION_START, this.level().getGameTime() - this.deathTime);
            this.entityData.set(ACTION, EmperorAction.DEFEAT.ordinal());
            this.bossEvent.setVisible(this.deathTime < BOSS_BAR_FADE_TICKS);
        }
        if (tag.contains(HELD_LOOT_KEY)) {
            CompoundTag loot = tag.getCompoundOrEmpty(HELD_LOOT_KEY);
            this.holdingLoot = true;
            this.killedByPlayer = loot.getBooleanOr("KilledByPlayer", false);
            this.killer = loot.read("Killer", UUIDUtil.CODEC).orElse(null);
        }
    }
}
