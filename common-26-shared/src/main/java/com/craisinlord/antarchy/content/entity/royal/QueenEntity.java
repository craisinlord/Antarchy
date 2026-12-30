package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.PendingSteps;
import com.craisinlord.antarchy.content.entity.SteadfastMonster;
import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenAnimationController;
import com.craisinlord.antarchy.content.entity.queen.QueenCut;
import com.craisinlord.antarchy.content.entity.queen.QueenDefeat;
import com.craisinlord.antarchy.content.entity.queen.QueenFight;
import com.craisinlord.antarchy.content.entity.queen.QueenGaze;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenHeads;
import com.craisinlord.antarchy.content.entity.queen.QueenMove;
import com.craisinlord.antarchy.content.entity.queen.QueenOpening;
import com.craisinlord.antarchy.content.entity.queen.QueenPose;
import com.craisinlord.antarchy.content.entity.queen.QueenTrack;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerSite;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCages;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.craisinlord.anthology.boss.ground.GroundMarks;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.craisinlord.anthology.gravity.GravityTransition;
import com.craisinlord.anthology.multipart.MultipartEntityOwner;
import com.craisinlord.anthology.multipart.MultipartLayout;
import com.craisinlord.anthology.multipart.MultipartPartDefinition;
import com.craisinlord.anthology.multipart.PassableParts;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.MapCodec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class QueenEntity extends SteadfastMonster implements GeoEntity, GlimmerEcho, GroundMarkSource, MultipartEntityOwner, PassableParts {
    private static final EntityDataAccessor<Integer> BODY_MOVE = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RIGHT_MOVE = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LEFT_MOVE = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CENTER_MOVE = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> BODY_START = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> RIGHT_START = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> LEFT_START = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> CENTER_START = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> BODY_SPEED = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RIGHT_SPEED = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LEFT_SPEED = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CENTER_SPEED = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> MOTION = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> MARKS = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> CUT = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BROKEN = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DANGLING = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OPENING = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> OPENING_UNTIL = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> CAGE_SIZE = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STRIDING = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> QUEEN_MUSIC_ACTIVE = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> LEAN = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Vector3fc> LOOK_YAW = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> LOOK_PITCH = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> GAZE = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);

    public static final int LAST_STAGE = 3;
    private static final int SCALING_CHECK_TICKS = 20;
    private static final float CAGE_SCALE = 0.7F;
    private static final float CAGE_WIDTH = 10.0F;
    private static final float CAGE_HEIGHT = 9.5F;
    public static final float GAMEPLAY_WIDTH = 28.0F;
    public static final float GAMEPLAY_HEIGHT = 15.0F;
    public static final float UNBOUND_FLOOR = 0.35F;
    static final double TIME_FIELD_RADIUS_SCALE = 3.0D;
    private static final float[] STAGE_FLOORS = {0.7F, UNBOUND_FLOOR};
    private static final float OPENING_DAMAGE_MULTIPLIER = 2.0F;
    private static final double STAR_HEIGHT = 4.0D;
    private static final int FLINCH_COOLDOWN_TICKS = 20;
    private static final float CLIENT_TURN_STEP = 12.0F;
    private static final int FEEDBACK_INTERVAL_TICKS = 10;
    private static final int GLIMMER_MANTICORE_CAP_BONUS = 2;
    private static final int MOST_MANTICORES = 4;
    private static final int BASE_XP_REWARD = 500;
    private static final int GLIMMER_XP_REWARD = BASE_XP_REWARD * 5;
    private static final double LEASH_RADIUS = 96.0D;
    private static final double HOME_REACHED = 4.0D;
    private static final int STRUCK_MEMORY_TICKS = 200;
    private static final double RESET_PARTICIPANT_RADIUS = 48.0D;
    private static final int RESET_DELAY_TICKS = 240;
    private static final int CAGE_RESET_TICKS = 1200;
    private static final int LEFT_TICKS = 100;
    private static final int STRANDED_TICKS = 40;
    private static final double GLIMMER_ABANDON_RANGE = 64.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final int BOSS_BAR_FADE_TICKS = 60;
    private static final int PLAYER_KILL_MEMORY_TICKS = 100;
    private static final int SETTLE_REACH = 48;
    private static final double SETTLE_GAP = 0.02D;
    private static final int CLIMB_OUT_REACH = 32;
    private static final double GLIDE_FROM = 3.0D;
    private static final double GLIDE_SPEED = 0.9D;
    private static final int DEEP_FLUID = 6;
    private static final double ABOVE_FLUID = 1.0D;
    private static final int SHORE_STEP = 8;
    private static final int SHORE_REACH = 96;
    private static final int SHORE_SEARCH_TICKS = 40;
    private static final int LONGEST_SHORE_WAIT = 160;
    private static final double SHORE_MISS_MOVED = 4.0D;
    private static final int SETTLE_MISS_TICKS = 10;
    private static final double FALL_ACCELERATION = 0.08D;
    private static final double LOOT_CREDIT_RANGE = 96.0D;
    private static final double LOOT_REACH = 4.0D;
    private static final String HELD_LOOT_KEY = "HeldLoot";
    private static final MapCodec<CompoundTag> SAVED = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);
    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, Antarchy.id("entities/queen_glimmer"));

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new EntityLinkedServerBossEvent(this, this.getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final QueenHeads heads = new QueenHeads(this);
    private final QueenGaze gaze = new QueenGaze();
    private final long[] flinchedAt = new long[QueenHead.values().length];
    @Nullable
    private final QueenFight fight;
    @Nullable
    private Entity[] multipartParts;
    private List<GroundMark> marks = List.of();
    @Nullable
    private QueenCut cut;
    @Nullable
    private QueenPose.Lean lean;
    private final Map<UUID, Long> doorHolds = new HashMap<>();
    @Nullable
    private MotionPath path;
    @Nullable
    private Vec3 skippedPosition;
    private double standingY = Double.NaN;
    @Nullable
    private QueenCageLayout lastCage;
    @Nullable
    private Vec3 settleMissAt;
    private long settleMissTick;
    private boolean settling;
    private boolean grounded;
    private long landsAt = Long.MAX_VALUE;
    private long shoreSearchAt;
    @Nullable
    private Vec3 shoreMissAt;
    private int shoreWait;
    @Nullable
    private QueenHead struckHead;
    private int lastFeedbackTick = -FEEDBACK_INTERVAL_TICKS;
    private long naturalTrailSiteId = Long.MIN_VALUE;
    @Nullable
    private BlockPos naturalTrailHome;
    @Nullable
    private BlockPos encounterHome;
    private boolean engaged;
    private boolean onTop;
    private boolean facedUnder;
    private int disengageTicks;
    private long emptySince = -1L;
    private boolean justLoaded;
    private int stranded;
    private int glimmerAbandonTicks;
    private boolean glimmerHealthApplied;
    private boolean holdingLoot;
    private boolean killedByPlayer;
    @Nullable
    private UUID killer;
    @Nullable
    private DamageSource killingBlow;

    public QueenEntity(EntityType<? extends QueenEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = BASE_XP_REWARD;
        this.fight = level instanceof ServerLevel serverLevel ? new QueenFight(this, serverLevel) : null;
        this.bossEvent.setDarkenScreen(false);
        this.bossEvent.setVisible(false);
        this.setPersistenceRequired();
        this.applyConfiguredStats();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.queenHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.queenAttackDamage())
                .add(Attributes.ARMOR, AntarchySettings.royalBossArmor())
                .add(Attributes.FOLLOW_RANGE, AntarchySettings.royalBossFollowRange())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.royalBossMovementSpeed())
                .add(Attributes.FLYING_SPEED, AntarchySettings.royalBossMovementSpeed())
                .add(Attributes.KNOCKBACK_RESISTANCE, AntarchySettings.royalBossKnockbackResistance())
                .add(Attributes.STEP_HEIGHT, AntarchySettings.royalBossStepHeight());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BODY_MOVE, 0);
        builder.define(RIGHT_MOVE, 0);
        builder.define(LEFT_MOVE, 0);
        builder.define(CENTER_MOVE, 0);
        builder.define(BODY_START, 0L);
        builder.define(RIGHT_START, 0L);
        builder.define(LEFT_START, 0L);
        builder.define(CENTER_START, 0L);
        builder.define(BODY_SPEED, 1.0F);
        builder.define(RIGHT_SPEED, 1.0F);
        builder.define(LEFT_SPEED, 1.0F);
        builder.define(CENTER_SPEED, 1.0F);
        builder.define(MOTION, "");
        builder.define(MARKS, "");
        builder.define(CUT, "");
        builder.define(FACING, 0.0F);
        builder.define(STAGE, 1);
        builder.define(BROKEN, 0);
        builder.define(DANGLING, 0);
        builder.define(OPENING, QueenOpening.NONE.ordinal());
        builder.define(OPENING_UNTIL, 0L);
        builder.define(CAGE_SIZE, false);
        builder.define(FLYING, false);
        builder.define(STRIDING, false);
        builder.define(GLIMMER_ECHO, false);
        builder.define(QUEEN_MUSIC_ACTIVE, false);
        builder.define(LOOK_YAW, new Vector3f());
        builder.define(LOOK_PITCH, new Vector3f());
        builder.define(GAZE, -1);
        builder.define(LEAN, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (CAGE_SIZE.equals(key)) {
            this.refreshDimensions();
        }
        if (!this.level().isClientSide()) {
            return;
        }
        if (MARKS.equals(key)) {
            this.marks = GroundMarks.load(BossSyncTags.decode(this.entityData.get(MARKS)));
        } else if (LEAN.equals(key)) {
            this.lean = QueenPose.Lean.load(BossSyncTags.decode(this.entityData.get(LEAN)));
        } else if (CUT.equals(key)) {
            this.cut = QueenCut.load(BossSyncTags.decode(this.entityData.get(CUT)));
        } else if (MOTION.equals(key)) {
            this.path = MotionPath.load(BossSyncTags.decode(this.entityData.get(MOTION)));
            this.noPhysics = this.path != null;
            this.skipSteps();
            if (this.path == null && this.skippedPosition != null) {
                this.setPos(this.skippedPosition);
                this.setOldPosAndRot();
                this.skippedPosition = null;
            }
        }
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (entity, level) -> this.canTargetEntity(entity)));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(QueenAnimationController.create(this, null));
        for (QueenTrack track : QueenTrack.ALL) {
            controllers.add(QueenAnimationController.create(this, track));
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public MultipartLayout anthology$getMultipartLayout() {
        return QueenMultipartLayout.INSTANCE;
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

    public float cageScale() {
        return this.entityData.get(CAGE_SIZE) ? CAGE_SCALE : 1.0F;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions full = super.getDefaultDimensions(pose);
        return this.entityData.get(CAGE_SIZE) ? full.scale(CAGE_WIDTH / GAMEPLAY_WIDTH, CAGE_HEIGHT / GAMEPLAY_HEIGHT) : full;
    }

    @Override
    public void anthology$syncMultipartParts() {
        MultipartEntityOwner.super.anthology$syncMultipartParts();
        Entity[] parts = this.multipartParts;
        if (parts == null) {
            return;
        }
        double time = BossClock.now(this.level());
        Vec3 forward = this.front(1.0F);
        double up = this.upsideDown() ? -1.0D : 1.0D;
        MultipartPartDefinition[] definitions = QueenMultipartLayout.INSTANCE.parts();
        float scale = this.cageScale();
        for (int i = 0; i < parts.length && i < definitions.length; i++) {
            MultipartPartDefinition part = definitions[i];
            double half = part.height() * 0.5D;
            QueenHead head = QueenMultipartLayout.head(i);
            Vec3 local;
            if (head == null) {
                local = QueenPose.lean(this, new Vec3(part.lateralOffset(), part.yOffset() + half, part.forwardOffset()), time).scale(scale);
            } else {
                Vec3 neck = QueenPose.lean(this, new Vec3(head.neckOut(), head.neckUp(), head.neckAhead()), time);
                Vec3 seen = QueenMultipartLayout.skull(i) ? QueenPose.skull(this, head, time) : QueenPose.risenNeck(this, head, time);
                local = (seen == null ? neck.lerp(QueenPose.mouth(this, head, time), QueenMultipartLayout.along(i)) : seen).scale(scale);
            }
            Vec3 center = this.position().add(forward.scale(local.z)).add(new Vec3(-forward.z, 0.0D, forward.x).scale(local.x * up))
                    .add(0.0D, local.y * up, 0.0D);
            double width = part.width() * 0.5D * scale;
            double height = half * scale;
            parts[i].setPos(center.x, center.y - height * up, center.z);
            parts[i].setBoundingBox(new AABB(center.x - width, center.y - height, center.z - width,
                    center.x + width, center.y + height, center.z + width));
        }
    }

    @Override
    public boolean anthology$hurtMultipartPart(Entity part, DamageSource source, float amount) {
        QueenHead head = null;
        Entity[] parts = this.multipartParts;
        if (parts != null) {
            for (int i = 0; i < parts.length; i++) {
                if (parts[i] == part) {
                    head = QueenMultipartLayout.head(i);
                }
            }
        }
        if (head != null && this.broken(head)) {
            return false;
        }
        this.struckHead = head;
        try {
            return this.level() instanceof ServerLevel level && this.hurtServer(level, source, amount);
        } finally {
            this.struckHead = null;
        }
    }

    public QueenMove move(QueenTrack track) {
        return QueenMove.byId(this.entityData.get(moveKey(track)));
    }

    public double moveTime(QueenTrack track, double time) {
        return (time - this.entityData.get(startKey(track))) / QueenFight.TICKS * this.entityData.get(speedKey(track));
    }

    public long moveStart(QueenTrack track) {
        return this.entityData.get(startKey(track));
    }

    public void startMove(QueenTrack track, QueenMove move, long start, float speed) {
        this.entityData.set(moveKey(track), move.ordinal());
        this.entityData.set(startKey(track), start);
        this.entityData.set(speedKey(track), speed);
    }

    public void endMove(QueenTrack track) {
        this.entityData.set(moveKey(track), QueenMove.NONE.ordinal());
    }

    private static EntityDataAccessor<Integer> moveKey(QueenTrack track) {
        return switch (track) {
            case BODY -> BODY_MOVE;
            case RIGHT -> RIGHT_MOVE;
            case LEFT -> LEFT_MOVE;
            case CENTER -> CENTER_MOVE;
        };
    }

    private static EntityDataAccessor<Long> startKey(QueenTrack track) {
        return switch (track) {
            case BODY -> BODY_START;
            case RIGHT -> RIGHT_START;
            case LEFT -> LEFT_START;
            case CENTER -> CENTER_START;
        };
    }

    private static EntityDataAccessor<Float> speedKey(QueenTrack track) {
        return switch (track) {
            case BODY -> BODY_SPEED;
            case RIGHT -> RIGHT_SPEED;
            case LEFT -> LEFT_SPEED;
            case CENTER -> CENTER_SPEED;
        };
    }

    @Nullable
    public Entity gazeTarget() {
        int id = this.entityData.get(GAZE);
        return id < 0 ? null : this.level().getEntity(id);
    }

    public Vec3 lookThrough(QueenHead head) {
        return new Vec3(this.entityData.get(LOOK_YAW).get(head.ordinal()), this.entityData.get(LOOK_PITCH).get(head.ordinal()), 0.0D);
    }

    public void lookThrough(QueenHead head, double yaw, double pitch) {
        this.entityData.set(LOOK_YAW, new Vector3f(this.entityData.get(LOOK_YAW)).setComponent(head.ordinal(), (float) yaw));
        this.entityData.set(LOOK_PITCH, new Vector3f(this.entityData.get(LOOK_PITCH)).setComponent(head.ordinal(), (float) pitch));
    }

    public void lookAhead() {
        this.entityData.set(LOOK_YAW, new Vector3f());
        this.entityData.set(LOOK_PITCH, new Vector3f());
    }

    public QueenGaze gaze() {
        return this.gaze;
    }

    public boolean isFlying() {
        return this.entityData.get(FLYING);
    }

    public void setFlying(boolean flying) {
        this.entityData.set(FLYING, flying);
    }

    public boolean isStriding() {
        return this.entityData.get(STRIDING);
    }

    public void setStriding(boolean striding) {
        this.entityData.set(STRIDING, striding);
    }

    public boolean upsideDown() {
        return GravityApi.isGravityInverted(this);
    }

    private double heightAbove(double height) {
        return this.getY() + (this.upsideDown() ? -height : height);
    }

    public int brokenHeads() {
        return this.entityData.get(BROKEN);
    }

    public boolean broken(QueenHead head) {
        return (this.brokenHeads() & head.bit()) != 0;
    }

    public void breakHead(QueenHead head) {
        this.entityData.set(BROKEN, this.brokenHeads() | head.bit());
    }

    public int goneHeads() {
        return this.brokenHeads() & ~this.entityData.get(DANGLING);
    }

    public boolean gone(QueenHead head) {
        return (this.goneHeads() & head.bit()) != 0;
    }

    public void holdOn(QueenHead head) {
        this.entityData.set(DANGLING, this.entityData.get(DANGLING) | head.bit());
    }

    public void letGo(QueenHead head) {
        this.entityData.set(DANGLING, this.entityData.get(DANGLING) & ~head.bit());
    }

    public QueenHeads heads() {
        return this.heads;
    }

    @Nullable
    public QueenCut cut() {
        return this.cut;
    }

    @Nullable
    public QueenPose.Lean lean() {
        return this.carriedOver() ? null : this.lean;
    }

    public void leanTo(double pitch, long from, long until) {
        double current = this.lean == null ? 0.0D : this.lean.pitch(from);
        this.lean = new QueenPose.Lean((float) current, (float) pitch, from, until, this.upsideDown());
        this.entityData.set(LEAN, BossSyncTags.encode(this.lean.save()));
    }

    public void standStraight() {
        if (this.lean != null) {
            this.lean = null;
            this.entityData.set(LEAN, "");
        }
    }

    public double sideAt(double y) {
        return this.cage() == null ? this.upsideDown() ? -1.0D : 1.0D : y >= 0.0D ? 1.0D : -1.0D;
    }

    @Override
    protected boolean shrugsOff(MobEffectInstance effect) {
        return effect.is(AntarchyObjects.INVERTED_EFFECT.get())
                && (this.onTop || this.cage() == null && !ThoraxisUndersideManager.isInUnderside(this));
    }

    @Nullable
    public QueenCageLayout cage() {
        QueenCageLayout around = QueenCageLayout.flownIn(this.level(), this.getX(), this.getY(), this.getZ());
        if (around != null) {
            this.lastCage = around;
        } else if (this.lastCage != null && !this.lastCage.stillHolds(this.getX(), this.getY(), this.getZ())) {
            this.lastCage = null;
        }
        return this.lastCage;
    }

    public long doorReady(Player player) {
        return this.doorHolds.getOrDefault(player.getUUID(), 0L);
    }

    public void holdDoor(Player player, long until) {
        this.doorHolds.put(player.getUUID(), until);
    }

    private boolean carriedOver() {
        return this.lean != null && this.lean.under() != this.upsideDown();
    }

    private float heading() {
        return this.carriedOver() ? this.worldYaw() + 180.0F : this.worldYaw();
    }

    public void landAcross(Vec3 at, boolean under, Vec3 front) {
        this.onTop = !under;
        GravityApi.setAirborneGravityDirection(this, under ? GravityDirection.UP : GravityDirection.DOWN, under, GravityTransition.INSTANT);
        if (under) {
            ThoraxisUndersideManager.applyUndersideInversion(this);
        } else {
            this.removeEffect(AntarchyObjects.INVERTED_EFFECT.get());
        }
        this.setPos(at);
        this.setOldPosAndRot();
        this.setDeltaMovement(Vec3.ZERO);
        this.setOnGround(true);
        this.resetFallDistance();
        this.standStraight();
        this.turnTo(Math.atan2(front.x, front.z), 360.0F);
        this.fight.redrawMarks();
    }

    public void showCut(@Nullable QueenCut cut) {
        this.cut = cut;
        this.entityData.set(CUT, cut == null ? "" : BossSyncTags.encode(cut.save()));
    }

    public QueenOpening openingAt(double time) {
        return time < this.entityData.get(OPENING_UNTIL) ? QueenOpening.byId(this.entityData.get(OPENING)) : QueenOpening.NONE;
    }

    public void open(QueenOpening opening, long until) {
        this.entityData.set(OPENING, opening.ordinal());
        this.entityData.set(OPENING_UNTIL, until);
    }

    public int stage() {
        return this.entityData.get(STAGE);
    }

    public boolean hasted() {
        return this.stage() == LAST_STAGE && !this.broken(QueenHead.RIGHT) && !this.isDeadOrDying();
    }

    public boolean engaged() {
        return this.engaged;
    }

    public void followPath(MotionPath path) {
        this.settling = false;
        this.landsAt = Long.MAX_VALUE;
        this.path = path;
        this.noPhysics = true;
        this.entityData.set(MOTION, BossSyncTags.encode(path.save()));
    }

    public void stopPath() {
        if (this.path == null) {
            return;
        }
        this.path = null;
        this.noPhysics = false;
        this.entityData.set(MOTION, "");
        this.setDeltaMovement(Vec3.ZERO);
    }

    public boolean gliding() {
        return this.settling && this.path != null && this.isFlying();
    }

    public double standingY() {
        return Double.isNaN(this.standingY) ? this.getY() : this.standingY;
    }

    public void stoodAt(double y) {
        this.standingY = y;
    }

    @Nullable
    public BlockPos encounterHome() {
        return this.encounterHome;
    }

    private void settle() {
        if (this.isDeadOrDying()) {
            return;
        }
        long now = this.level().getGameTime();
        if (this.settling && this.path != null) {
            if (now >= this.landsAt - Math.round(QueenMove.SLAM * 20.0D) && this.isFlying()) {
                this.setFlying(false);
                this.startMove(QueenTrack.BODY, QueenMove.LAND, now, 1.0F);
            }
            if (now < this.path.endTime()) {
                return;
            }
            this.setPos(this.path.at(this.path.endTime()));
            this.stopPath();
        }
        this.settling = false;
        if (this.path != null) {
            return;
        }
        if (this.cage() == null) {
            this.settleInTheOpen(now);
            return;
        }
        if (this.settleMissAt != null && this.settleMissAt.equals(this.position()) && now - this.settleMissTick < SETTLE_MISS_TICKS) {
            return;
        }
        double floor = this.floorUnder(this.position());
        if (Double.isNaN(floor)) {
            this.settleMissAt = this.position();
            this.settleMissTick = now;
            return;
        }
        this.settleMissAt = null;
        double drop = Math.abs(this.getY() - floor);
        if (drop < SETTLE_GAP) {
            this.setPos(this.getX(), floor, this.getZ());
            this.setOnGround(true);
            this.standingY = floor;
            return;
        }
        long ticks = Math.max(1L, Math.round(Math.sqrt(2.0D * drop / FALL_ACCELERATION)));
        this.followPath(MotionPath.from(BossClock.now(this.level()), this.position())
                .to(ticks, new Vec3(this.getX(), floor, this.getZ()), MotionPath.Ease.IN).build());
    }

    private void settleInTheOpen(long now) {
        Vec3 here = this.position();
        if (!this.level().hasChunk(Mth.floor(here.x) >> 4, Mth.floor(here.z) >> 4)) {
            return;
        }
        double up = this.upsideDown() ? -1.0D : 1.0D;
        double floor = this.floorUnder(here, this.level().getHeight());
        boolean hovers = Double.isNaN(floor);
        Vec3 spot = here;
        if (!hovers) {
            double surface = this.fluidAbove(here, floor, up);
            hovers = !Double.isNaN(surface);
            spot = new Vec3(here.x, hovers ? surface + ABOVE_FLUID * up : floor, here.z);
        } else if (now >= this.shoreSearchAt + this.shoreWait(here) && !this.fight.busy()) {
            this.shoreSearchAt = now + SHORE_SEARCH_TICKS;
            Vec3 shore = this.nearestShore(here);
            if (shore != null) {
                this.shoreMissAt = null;
                hovers = false;
                spot = shore;
            } else {
                this.shoreWait = this.missedShoreNear(here) ? Math.min(LONGEST_SHORE_WAIT, this.shoreWait + SHORE_SEARCH_TICKS) : 0;
                this.shoreMissAt = here;
            }
        }
        double way = spot.distanceTo(here);
        if (way < SETTLE_GAP) {
            this.setPos(spot);
            this.setOnGround(!hovers);
            this.standingY = spot.y;
            this.grounded = true;
            if (hovers != this.isFlying() && !this.fight.busy(QueenTrack.BODY)) {
                this.setFlying(hovers);
            }
            return;
        }
        boolean drops = (here.y - spot.y) * up > 0.0D;
        boolean glides = (hovers || way > GLIDE_FROM) && !this.fight.busy(QueenTrack.BODY);
        long ticks = Math.max(1L, glides || !drops ? Mth.ceil(way / GLIDE_SPEED) : Math.round(Math.sqrt(2.0D * way / FALL_ACCELERATION)));
        this.followPath(MotionPath.from(now, here).to(ticks, spot, glides || !drops ? MotionPath.Ease.LINEAR : MotionPath.Ease.IN).build());
        this.settling = true;
        if (glides) {
            this.setFlying(true);
            this.landsAt = hovers || !drops ? Long.MAX_VALUE : now + ticks;
        }
    }

    private int shoreWait(Vec3 here) {
        return this.engaged || !this.missedShoreNear(here) ? 0 : this.shoreWait;
    }

    private boolean missedShoreNear(Vec3 here) {
        return this.shoreMissAt != null && this.shoreMissAt.distanceToSqr(here) < SHORE_MISS_MOVED * SHORE_MISS_MOVED;
    }

    private double fluidAbove(Vec3 at, double floor, double up) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(at.x), Mth.floor(floor + 0.5D * up), Mth.floor(at.z));
        int deep = 0;
        while (!this.level().isOutsideBuildHeight(pos) && !this.level().getFluidState(pos).isEmpty()) {
            deep++;
            pos.move(0, up > 0.0D ? 1 : -1, 0);
        }
        return deep < DEEP_FLUID ? Double.NaN : up > 0.0D ? pos.getY() : pos.getY() + 1.0D;
    }

    @Nullable
    private Vec3 nearestShore(Vec3 from) {
        for (int out = SHORE_STEP; out <= SHORE_REACH; out += SHORE_STEP) {
            Vec3 best = null;
            for (int x = -out; x <= out; x += SHORE_STEP) {
                for (int z = -out; z <= out; z += SHORE_STEP) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != out) {
                        continue;
                    }
                    Vec3 at = from.add(x, 0.0D, z);
                    double floor = this.floorUnder(at, this.level().getHeight());
                    Vec3 spot = new Vec3(at.x, floor, at.z);
                    if (!Double.isNaN(floor) && (best == null || spot.distanceToSqr(from) < best.distanceToSqr(from))) {
                        best = spot;
                    }
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }

    private double floorUnder(Vec3 at) {
        return this.floorUnder(at, SETTLE_REACH);
    }

    private double floorUnder(Vec3 at, int reach) {
        boolean upsideDown = this.upsideDown();
        int x = Mth.floor(at.x);
        int z = Mth.floor(at.z);
        QueenCageLayout cage = this.cage();
        if (cage != null && cage.onGrid(x, z)) {
            return upsideDown ? -1.0D : 1.0D;
        }
        double near = GroundSurface.height(this.level(), x, z, at.y, upsideDown);
        if (!Double.isNaN(near) || !this.level().hasChunk(x >> 4, z >> 4)) {
            return near;
        }
        int down = upsideDown ? 1 : -1;
        int from = Mth.floor(at.y);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        if (cage == null && !GroundSurface.shape(this.level(), pos.set(x, Mth.floor(at.y - 0.01D * down), z)).isEmpty()) {
            for (int rise = GroundSurface.REACH_UP; rise <= CLIMB_OUT_REACH; rise++) {
                if (GroundSurface.shape(this.level(), pos.set(x, from - rise * down, z)).isEmpty()) {
                    VoxelShape shape = GroundSurface.shape(this.level(), pos.move(0, down, 0));
                    return shape.isEmpty() ? Double.NaN : pos.getY() + (upsideDown ? shape.min(Direction.Axis.Y) : shape.max(Direction.Axis.Y));
                }
            }
        }
        boolean open = cage != null || GroundSurface.shape(this.level(), pos.set(x, from + GroundSurface.REACH_DOWN * down, z)).isEmpty();
        for (int drop = GroundSurface.REACH_DOWN + 1; drop <= reach; drop++) {
            pos.set(x, from + drop * down, z);
            if (this.level().isOutsideBuildHeight(pos) && (pos.getY() < this.level().getMinY()) == (down < 0)) {
                break;
            }
            VoxelShape shape = GroundSurface.shape(this.level(), pos);
            boolean solid = !shape.isEmpty() && (cage != null || !this.isCanopy(this.level().getBlockState(pos)));
            if (solid && open) {
                return pos.getY() + (upsideDown ? shape.min(Direction.Axis.Y) : shape.max(Direction.Axis.Y));
            }
            open = !solid;
        }
        return Double.NaN;
    }

    private boolean isCanopy(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS);
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    public void showMarks(List<GroundMark> marks) {
        this.marks = List.copyOf(marks);
        this.entityData.set(MARKS, BossSyncTags.encode(GroundMarks.save(marks)));
    }

    @Override
    public List<GroundMark> groundMarks() {
        return this.marks;
    }

    public void turnTo(double angle, float maxDegrees) {
        float desired = (float) -Math.toDegrees(angle);
        this.entityData.set(FACING, Mth.wrapDegrees(Mth.approachDegrees(this.entityData.get(FACING) + 0.0F, desired, maxDegrees)));
    }

    public Vec3 facing() {
        double angle = -Math.toRadians(this.entityData.get(FACING));
        return new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
    }

    public Vec3 footing(Vec3 at) {
        double floor = this.floorUnder(at);
        if (Double.isNaN(floor)) {
            floor = Double.isNaN(this.standingY) ? this.getY() : this.standingY;
        }
        return new Vec3(at.x, floor, at.z);
    }

    public void shove(LivingEntity victim, Vec3 away, double lift) {
        double resist = 1.0D - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (resist <= 0.0D) {
            return;
        }
        Vec3 up = GravityRotationUtil.vecPlayerToWorld(new Vec3(0.0D, lift, 0.0D), GravityApi.getGravityDirection(victim));
        Vec3 push = new Vec3(away.x, 0.0D, away.z).add(up);
        GravityApi.setWorldVelocity(victim, GravityApi.getWorldVelocity(victim).add(push.scale(resist)));
        EntityMotionSync.mark(victim);
    }

    public int manticoreCap() {
        int cap = Math.min(MOST_MANTICORES, AntarchySettings.queenManticoreCap());
        return this.isGlimmerEcho() ? cap + GLIMMER_MANTICORE_CAP_BONUS : cap;
    }

    public boolean shouldPlayQueenMusic() {
        LivingEntity target = this.getTarget();
        return !this.isDeadOrDying() && target != null && target.isAlive() && this.canAttack(target);
    }

    public boolean isQueenMusicActive() {
        return this.entityData.get(QUEEN_MUSIC_ACTIVE);
    }

    public boolean canTargetEntity(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == this || entity.level() != this.level() || entity.is(AntarchyTags.Entities.QUEEN_DOES_NOT_ATTACK)) {
            return false;
        }
        if (entity instanceof ManticoreEntity || entity instanceof QueenEntity) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator() && this.level().getDifficulty() != Difficulty.PEACEFUL;
        }
        return entity instanceof Mob && entity.isAttackable() && !this.isAlliedTo(entity);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return this.canTargetEntity(target) && this.withinLeash(target) && super.canAttack(target);
    }

    public boolean withinLeash(Entity entity) {
        QueenCageLayout cage = this.cage();
        if (cage != null) {
            return cage.inCage(entity.getX(), entity.getY(), entity.getZ());
        }
        if (ThoraxisUndersideManager.isThoraxis(this.level()) && GravityApi.isGravityInverted(entity) != this.upsideDown()) {
            return false;
        }
        if (this.encounterHome == null || entity == this.getLastHurtByMob() && this.tickCount - this.getLastHurtByMobTimestamp() < STRUCK_MEMORY_TICKS) {
            return true;
        }
        return entity.distanceToSqr(Vec3.atBottomCenterOf(this.encounterHome)) <= LEASH_RADIUS * LEASH_RADIUS;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide()) {
            this.entityData.set(CAGE_SIZE, this.cage() != null || this.naturalTrailSiteId != Long.MIN_VALUE);
        }
        super.tick();
        if (!this.level().isClientSide()) {
            this.entityData.set(QUEEN_MUSIC_ACTIVE, this.shouldPlayQueenMusic());
            this.tickFight();
            this.settle();
        }
        if (this.path != null) {
            this.skipSteps();
            this.setPos(this.path.at(BossClock.now(this.level())));
            this.setDeltaMovement(Vec3.ZERO);
            this.setOnGround(!this.isFlying());
            this.resetFallDistance();
        }
        this.holdFacing();
        if (this.level().isClientSide()) {
            this.showStars();
        }
    }

    private void skipSteps() {
        Vec3 stepped = this.level().isClientSide() ? PendingSteps.take(this) : null;
        if (stepped != null) {
            this.skippedPosition = stepped;
        }
    }

    private void showStars() {
        double time = BossClock.now(this.level());
        QueenOpening opening = this.openingAt(time);
        QueenHead head = opening.head() == null ? QueenHead.CENTER : opening.head();
        Vec3 local = QueenPose.mouth(this, head, time).add(0.0D, QueenPose.peeking(this, head, time) ? -STAR_HEIGHT : STAR_HEIGHT, 0.0D).scale(this.cageScale());
        double up = this.upsideDown() ? -1.0D : 1.0D;
        Vec3 forward = this.front(1.0F);
        BossVfx.stunStars(this, opening != QueenOpening.NONE, this.position().add(forward.scale(local.z))
                .add(new Vec3(-forward.z, 0.0D, forward.x).scale(local.x * up)).add(0.0D, local.y * up, 0.0D));
    }

    public float worldYaw() {
        return this.entityData.get(FACING);
    }

    public Vec3 front(float partialTick) {
        double local = Mth.rotLerp(partialTick, this.yBodyRotO, this.yBodyRot);
        double radians = Math.toRadians(this.upsideDown() ? -local : local);
        return new Vec3(-Math.sin(radians), 0.0D, Math.cos(radians));
    }

    public void snapFacing() {
        if (this.facedUnder == this.upsideDown() || this.isDeadOrDying()) {
            return;
        }
        this.facedUnder = this.upsideDown();
        float yaw = this.facedUnder ? -this.heading() : this.heading();
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.setYHeadRot(yaw);
        this.yHeadRotO = yaw;
    }

    private void holdFacing() {
        if (this.isDeadOrDying()) {
            return;
        }
        this.snapFacing();
        float facing = this.upsideDown() ? -this.heading() : this.heading();
        float yaw = this.level().isClientSide() ? Mth.approachDegrees(this.yBodyRot + 0.0F, facing, CLIENT_TURN_STEP) : facing;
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
            GlimmerEchoes.tickAmbient(this, 3, 6);
            if (this.tickGlimmerAbandonment()) {
                return;
            }
        }
        this.keepSide();
        if (this.cage() == null && !this.upsideDown() && ThoraxisUndersideManager.isInUnderside(this)) {
            hangFromCeiling(this);
        }
        this.tickAbsence();
        if (this.tickCageEntrance()) {
            this.setTarget(null);
            this.entityData.set(GAZE, -1);
            this.getNavigation().stop();
            return;
        }
        this.tickEncounter();
        this.raiseStage();
        this.fight.tick();
        LivingEntity gaze = this.getTarget();
        this.entityData.set(GAZE, gaze != null && this.canTargetEntity(gaze) ? gaze.getId() : -1);
        this.getNavigation().stop();
    }

    private void keepSide() {
        if (this.onTop || this.cage() == null) {
            return;
        }
        if (this.upsideDown()) {
            ThoraxisUndersideManager.applyUndersideInversion(this);
        } else {
            hangFromCeiling(this);
        }
    }

    private void raiseStage() {
        int stage = this.stage();
        while (stage < LAST_STAGE && this.getHealth() <= this.getMaxHealth() * STAGE_FLOORS[stage - 1] + 0.01F) {
            stage++;
        }
        if (stage != this.stage()) {
            this.entityData.set(STAGE, stage);
            if (stage == LAST_STAGE) {
                this.heads.split(this.getHealth());
            }
        }
    }

    private void tickAbsence() {
        QueenCageLayout cage = this.cage();
        if (cage == null || this.isGlimmerEcho() || !(this.level() instanceof ServerLevel level) || this.naturalTrailSiteId != cage.id()) {
            return;
        }
        boolean loaded = this.justLoaded;
        this.justLoaded = false;
        if (this.hasParticipantIn(cage)) {
            this.emptySince = -1L;
            return;
        }
        long now = level.getGameTime();
        if (this.emptySince < 0L) {
            this.emptySince = loaded ? now - LEFT_TICKS : now;
        }
        long away = now - this.emptySince;
        QueenCages cages = QueenCages.get(level);
        if (away >= LEFT_TICKS && (this.engaged || cages.entranceTiles(cage.id()) >= 0) && !QueenCagePlates.of(level, cage).entranceWaiting()) {
            this.standDown();
        }
    }

    private boolean tickCageEntrance() {
        QueenCageLayout cage = this.cage();
        if (cage == null || this.isGlimmerEcho() || !(this.level() instanceof ServerLevel level)
                || this.naturalTrailSiteId != cage.id()) {
            return false;
        }
        QueenCages cages = QueenCages.get(level);
        QueenCagePlates plates = QueenCagePlates.of(level, cage);
        if (cages.entranceTiles(cage.id()) < 0) {
            if (this.engaged) {
                cages.setEntranceTiles(cage.id(), 0);
                return false;
            }
            boolean topside = false;
            boolean underside = false;
            for (ServerPlayer player : level.players()) {
                if (!this.canTargetEntity(player) || !cage.inCage(player.getX(), player.getY(), player.getZ())) {
                    continue;
                }
                if (player.getY() >= 0.0D) {
                    topside = true;
                } else {
                    underside = true;
                }
            }
            if (!topside && !underside) {
                return true;
            }
            this.stranded = 0;
            plates.startEntrance(topside);
            this.playSound(AntarchySoundEvents.QUEEN_ROAR.get(), RoyalTuning.loud(5.0F), 0.8F);
            return true;
        }
        if (plates.entranceWaiting()) {
            return true;
        }
        if (!this.engaged && this.upsideDown()) {
            ServerPlayer participant = null;
            double nearest = Double.MAX_VALUE;
            boolean above = false;
            for (ServerPlayer player : level.players()) {
                above |= this.canTargetEntity(player) && player.getY() >= 0.0D && cage.inCage(player.getX(), player.getY(), player.getZ());
                if (!this.canTargetEntity(player) || player.isPassenger() || player.getY() >= 0.0D
                        || !GravityApi.isGravityInverted(player) || !cage.inCage(player.getX(), player.getY(), player.getZ())) {
                    continue;
                }
                double distance = player.distanceToSqr(this);
                if (distance < nearest) {
                    participant = player;
                    nearest = distance;
                }
            }
            this.setTarget(participant);
            this.stranded = participant == null && above && !plates.moving() ? this.stranded + 1 : 0;
            if (this.stranded >= STRANDED_TICKS) {
                this.stranded = 0;
                plates.startEntrance(true);
                this.playSound(AntarchySoundEvents.QUEEN_ROAR.get(), RoyalTuning.loud(5.0F), 0.8F);
            }
            return participant == null;
        }
        return false;
    }

    private void tickEncounter() {
        if (this.encounterHome == null && (this.grounded || this.naturalTrailHome != null || this.cage() != null)) {
            this.encounterHome = this.naturalTrailHome != null ? this.naturalTrailHome : this.blockPosition();
        }
        LivingEntity target = this.getTarget();
        if (target != null && (!this.canTargetEntity(target) || !this.withinLeash(target))) {
            this.setTarget(null);
            target = null;
        }
        if (target != null) {
            if (!this.engaged) {
                this.engaged = true;
                RoyalTuning.join(this);
                this.bossEvent.setVisible(true);
                this.playSound(AntarchySoundEvents.QUEEN_ROAR.get(), RoyalTuning.loud(4.0F), 1.0F);
            } else if (this.tickCount % SCALING_CHECK_TICKS == 0) {
                float before = this.getMaxHealth();
                if (RoyalTuning.grow(this)) {
                    this.heads.scale(this.getMaxHealth() / before);
                }
            }
            this.disengageTicks = 0;
            return;
        }
        if (!this.engaged) {
            return;
        }
        QueenCageLayout cage = this.cage();
        if (cage != null ? this.hasParticipantIn(cage) : this.hasParticipantWithin(RESET_PARTICIPANT_RADIUS)) {
            this.disengageTicks = 0;
            return;
        }
        if (cage != null && this.disengageTicks == LEFT_TICKS) {
            this.fight.cancel();
        }
        if (++this.disengageTicks >= (cage != null ? CAGE_RESET_TICKS : RESET_DELAY_TICKS)) {
            if (this.getHealth() >= this.getMaxHealth()) {
                this.resetEncounter();
            } else {
                this.standDown();
            }
        }
    }

    private boolean hasParticipantIn(QueenCageLayout cage) {
        for (Player player : this.level().players()) {
            if (this.canTargetEntity(player) && cage.inCage(player.getX(), player.getY(), player.getZ())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasParticipantWithin(double range) {
        for (Player player : this.level().players()) {
            if (this.canTargetEntity(player) && this.distanceToSqr(player) <= range * range && this.withinLeash(player)) {
                return true;
            }
        }
        return false;
    }

    public void resetFight() {
        this.resetEncounter();
    }

    private void resetEncounter() {
        this.fight.chooser().reset();
        this.entityData.set(BROKEN, 0);
        this.entityData.set(STAGE, 1);
        this.heads.join();
        this.setHealth(this.getMaxHealth());
        this.standDown();
    }

    private void standDown() {
        QueenCageLayout cage = this.cage();
        if (cage != null && this.naturalTrailSiteId == cage.id() && this.level() instanceof ServerLevel level) {
            QueenCages.get(level).resetEntrance(cage.id());
        }
        this.stranded = 0;
        this.setTarget(null);
        this.fight.cancel();
        this.fight.clearLeftovers();
        if (this.level() instanceof ServerLevel level) {
            DimensionalTearEntity.discardQueenOwnedTears(level, this.getUUID());
            ManticoreEntity.discardSummonedBy(level, this.getUUID());
        }
        for (QueenTrack track : QueenTrack.ALL) {
            this.endMove(track);
        }
        this.open(QueenOpening.NONE, 0L);
        this.showCut(null);
        this.setFlying(false);
        this.settling = false;
        this.stopPath();
        this.engaged = false;
        this.disengageTicks = 0;
        this.bossEvent.setVisible(false);
        BlockPos home = this.encounterHome;
        if (home != null && this.level().hasChunkAt(home)
                && this.distanceToSqr(Vec3.atBottomCenterOf(home)) > HOME_REACHED * HOME_REACHED) {
            this.puff();
            Vec3 destination = Vec3.atBottomCenterOf(home);
            this.snapTo(destination.x, destination.y, destination.z, this.getYRot(), this.getXRot());
            this.setDeltaMovement(Vec3.ZERO);
        }
        this.standStraight();
        if (this.cage() != null && (this.onTop || !this.upsideDown())) {
            this.onTop = false;
            this.snapTo(this.getX(), -QueenCageLayout.HOME_DEPTH, this.getZ(), this.getYRot(), this.getXRot());
            hangFromCeiling(this);
        }
        this.puff();
    }

    private void puff() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.POOF), this.getX(), this.heightAbove(2.0D), this.getZ(),
                    60, 6.0D, 2.0D, 6.0D, 0.05D);
        }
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
        this.fight.cancel();
        this.fight.clearLeftovers();
        if (this.level() instanceof ServerLevel level) {
            DimensionalTearEntity.discardQueenOwnedTears(level, this.getUUID());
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
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        this.xpReward = glimmerEcho ? GLIMMER_XP_REWARD : BASE_XP_REWARD;
        this.bossEvent.setName(this.getDisplayName());
        this.bossEvent.setColor(glimmerEcho ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.PURPLE);
    }

    @Override
    public float glimmerEchoDamageMultiplier() {
        return this.isGlimmerEcho() ? (float) AntarchySettings.glimmerQueenDamageMultiplier() : 1.0F;
    }

    @Override
    public void onGlimmerSummoned(ServerLevel level, GlimmerSite.Match site, ServerPlayer summoner) {
        if (site.is(QueenCageLayout.GLIMMER_KIND)) {
            BlockPos spawn = site.spawnCenter();
            this.snapTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, this.getYRot(), 0.0F);
            this.naturalTrailHome = new BlockPos(spawn.getX(), -QueenCageLayout.HOME_DEPTH, spawn.getZ());
            this.encounterHome = this.naturalTrailHome;
            hangFromCeiling(this);
            return;
        }
        if (!site.is(GlimmerSite.UNDERSIDE)) {
            return;
        }
        this.naturalTrailHome = this.blockPosition().immutable();
        this.encounterHome = this.naturalTrailHome;
        hangFromCeiling(this);
    }

    public static void hangFromCeiling(LivingEntity living) {
        ThoraxisUndersideManager.applyUndersideInversion(living);
        GravityApi.setAirborneGravityDirection(living, GravityDirection.UP, true, new GravityTransition(12));
        living.resetFallDistance();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
        this.entityData.set(FACING, this.getYRot());
        this.applyGlimmerHealth();
        return data;
    }

    private void applyConfiguredStats() {
        float before = this.getMaxHealth();
        double glimmer = this.glimmerHealthApplied ? Math.max(0.1D, AntarchySettings.glimmerQueenHealthMultiplier()) : 1.0D;
        RoyalTuning.configure(this, AntarchySettings.queenHealth() * glimmer,
                AntarchySettings.queenAttackDamage(), AntarchySettings.royalBossArmor());
        if (before > 0.0F) {
            this.heads.scale(this.getMaxHealth() / before);
        }
    }

    private void applyGlimmerHealth() {
        if (!this.isGlimmerEcho() || this.glimmerHealthApplied) {
            return;
        }
        this.glimmerHealthApplied = true;
        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(maxHealth.getBaseValue() * Math.max(0.1D, AntarchySettings.glimmerQueenHealthMultiplier()));
            this.setHealth(this.getMaxHealth());
        }
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.queen.glimmer") : super.getTypeName();
    }

    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        if (this.isGlimmerEcho()) {
            this.dropFromLootTable(level, damageSource, causedByPlayer, GLIMMER_LOOT_TABLE);
            return;
        }
        super.dropFromLootTable(level, damageSource, causedByPlayer);
    }

    @Nullable
    public static QueenEntity spawnInCage(ServerLevel level, BlockPos spawnPos, BlockPos homePos, long siteId, float yaw) {
        if (!ThoraxisUndersideManager.isThoraxis(level) || spawnPos.getY() >= 0) {
            return null;
        }
        AABB siteBounds = new AABB(homePos).inflate(160.0D);
        List<QueenEntity> existing = level.getEntitiesOfClass(QueenEntity.class, siteBounds,
                queen -> queen.naturalTrailSiteId == siteId && queen.isAlive());
        if (!existing.isEmpty()) {
            return existing.getFirst();
        }
        if (!level.hasChunksAt(spawnPos.offset(-16, -2, -16), spawnPos.offset(16, 18, 16))) {
            return null;
        }
        QueenEntity queen = AntarchyObjects.QUEEN.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (queen == null) {
            return null;
        }
        queen.snapTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, yaw, 0.0F);
        queen.entityData.set(CAGE_SIZE, queen.cage() != null);
        if (!level.noCollision(queen, queen.getBoundingBox())) {
            return null;
        }
        queen.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.CHUNK_GENERATION, null);
        queen.naturalTrailSiteId = siteId;
        queen.naturalTrailHome = homePos.immutable();
        hangFromCeiling(queen);
        return level.addFreshEntity(queen) ? queen : null;
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.FALL)) {
            return false;
        }
        if (this.level().isClientSide() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurtServer(serverLevel, source, amount);
        }
        QueenCageLayout cage = this.cage();
        if (cage != null && this.naturalTrailSiteId == cage.id() && this.level() instanceof ServerLevel level
                && QueenCagePlates.of(level, cage).entranceWaiting()) {
            return false;
        }
        if (source.getEntity() instanceof QueenEntity || source.getEntity() instanceof ManticoreEntity) {
            return false;
        }
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= 1.0F - (float) AntarchySettings.bossMagicWardReductionFraction();
        }
        if (this.fight.storesHits()) {
            this.fight.storeHit(source, amount);
            return false;
        }
        QueenHead head = this.struckHead;
        QueenOpening opening = this.openingAt(this.level().getGameTime());
        if (opening == QueenOpening.BODY || opening != QueenOpening.NONE && opening.head() == head) {
            amount *= OPENING_DAMAGE_MULTIPLIER;
        }
        if (this.heads.split()) {
            if (head == null) {
                head = this.heads.bodyShare();
            }
            if (head == null || this.broken(head) || this.heads.shielded(head)) {
                this.glance();
                return false;
            }
        }
        QueenHead struck = this.struckHead;
        this.struckHead = head;
        boolean hurt;
        try {
            hurt = super.hurtServer(serverLevel, source, amount);
        } finally {
            this.struckHead = struck;
        }
        if (hurt) {
            this.flinch(opening != QueenOpening.NONE && opening != QueenOpening.BODY ? opening.head() : this.heads.split() ? head : null);
        }
        if (hurt && source.getEntity() instanceof LivingEntity attacker && this.getTarget() == null && this.canTargetEntity(attacker)) {
            this.setTarget(attacker);
        }
        return hurt;
    }

    private void flinch(@Nullable QueenHead head) {
        if (head == null || this.broken(head)) {
            return;
        }
        long now = BossClock.now(this.level());
        QueenTrack track = QueenTrack.of(head);
        if (now - this.flinchedAt[head.ordinal()] < FLINCH_COOLDOWN_TICKS || this.move(track).playing(this.moveTime(track, now))) {
            return;
        }
        this.flinchedAt[head.ordinal()] = now;
        this.startMove(track, QueenMove.FLINCH, now, 1.0F);
    }

    @Override
    protected void actuallyHurt(ServerLevel serverLevel, DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(serverLevel, source, amount);
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.heads.matchTotal(this.getHealth());
            return;
        }
        QueenHead head = this.struckHead;
        if (this.heads.split() && head != null) {
            float lost = before - this.getHealth();
            if (this.heads.wound(head, lost)) {
                this.fight.breakHead(head);
            }
            this.setHealth(this.heads.total());
            return;
        }
        if (this.stage() < LAST_STAGE) {
            float limit = this.getMaxHealth() * STAGE_FLOORS[this.stage() - 1];
            if (this.getHealth() < limit) {
                this.setHealth(limit);
            }
        }
    }

    private void glance() {
        if (this.tickCount - this.lastFeedbackTick < FEEDBACK_INTERVAL_TICKS) {
            return;
        }
        this.lastFeedbackTick = this.tickCount;
        this.playSound(SoundEvents.SHIELD_BLOCK.value(), 2.0F, 0.6F);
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
    public void travel(Vec3 travelVector) {
        if (this.path != null) {
            this.calculateEntityAnimation(false);
            return;
        }
        super.travel(Vec3.ZERO);
    }

    @Override
    protected boolean takesKnockback() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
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
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.dead && this.fight != null) {
            this.fight.cancel();
            this.fight.releaseLaws();
            if (this.level() instanceof ServerLevel level) {
                DimensionalTearEntity.discardQueenOwnedTears(level, this.getUUID());
                ManticoreEntity.discardSummonedBy(level, this.getUUID());
                this.openCage(level);
            }
            this.fight.defeat().begin();
        }
        super.die(damageSource);
    }

    private void openCage(ServerLevel level) {
        QueenCageLayout cage = QueenCageLayout.containing(level, this.getX(), this.getY(), this.getZ());
        if (cage != null || this.naturalTrailSiteId != Long.MIN_VALUE) {
            QueenCages.get(level).setOpened(cage != null ? cage.id() : this.naturalTrailSiteId, true);
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.upsideDown()) {
            ThoraxisUndersideManager.applyUndersideInversion(this);
        }
        this.fight.defeat().tick(this.deathTime);
        if (this.deathTime == BOSS_BAR_FADE_TICKS) {
            this.bossEvent.setVisible(false);
        }
        if (this.deathTime >= QueenDefeat.LOOT_TICK) {
            this.releaseLoot(level);
        }
        if (this.deathTime >= QueenDefeat.LENGTH && !this.isRemoved()) {
            level.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.POOF), this.getX(), this.heightAbove(2.0D), this.getZ(), 80, 6.0D, 1.5D, 6.0D, 0.04D);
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
        Vec3 at = this.position();
        Vec3 spot = this.fight.defeat().lootSpot();
        this.setPos(spot);
        super.dropAllDeathLoot(level, source);
        this.setPos(at);
        if (!this.upsideDown()) {
            return;
        }
        for (Entity dropped : level.getEntities(this, new AABB(spot, spot).inflate(LOOT_REACH),
                entity -> entity.tickCount == 0 && (entity instanceof ItemEntity || entity instanceof ExperienceOrb))) {
            GravityApi.setForcedGravityDirection(dropped, GravityDirection.UP, GravityTransition.INSTANT);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.fight != null && reason.shouldDestroy() && !this.isRemoved()) {
            this.fight.cancel();
            this.fight.clearLeftovers();
        }
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
    }

    @Override
    public void setLevelCallback(EntityInLevelCallback callback) {
        super.setLevelCallback(new EntityInLevelCallback() {
            @Override
            public void onMove() {
                callback.onMove();
            }

            @Override
            public void onRemove(RemovalReason reason) {
                if (QueenEntity.this.fight != null) {
                    QueenEntity.this.fight.thaw();
                }
                callback.onRemove(reason);
            }
        });
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return this.engaged ? null : AntarchySoundEvents.QUEEN_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AntarchySoundEvents.QUEEN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.QUEEN_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return RoyalTuning.loud(4.0F);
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
        if (this.path != null) {
            Vec3 landing = this.path.end();
            output.store("Pos", Vec3.CODEC, landing);
        }
        tag.putInt("Stage", this.stage());
        tag.putInt("BrokenHeads", this.brokenHeads());
        tag.putBoolean("CageSize", this.entityData.get(CAGE_SIZE));
        tag.putBoolean("Engaged", this.engaged);
        tag.putBoolean("OnTop", this.onTop);
        tag.putLong("EmptySince", this.emptySince);
        tag.putBoolean("GlimmerHealthApplied", this.glimmerHealthApplied);
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        tag.putFloat("Facing", this.entityData.get(FACING));
        if (this.encounterHome != null) {
            tag.putLong("EncounterHome", this.encounterHome.asLong());
        }
        if (this.naturalTrailHome != null) {
            tag.putLong("NaturalTrailSiteId", this.naturalTrailSiteId);
            tag.putLong("NaturalTrailHome", this.naturalTrailHome.asLong());
        }
        this.heads.save(tag);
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
        output.store(SAVED, tag);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        CompoundTag tag = input.read(SAVED).orElseGet(CompoundTag::new);
        this.glimmerHealthApplied = tag.getBooleanOr("GlimmerHealthApplied", false);
        RoyalTuning.undoOldScaling(this, tag.getIntOr("RoyalScalingParticipants", 0));
        this.setGlimmerEcho(tag.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        this.entityData.set(STAGE, Math.clamp(tag.contains("Stage") ? tag.getIntOr("Stage", 0) : 1, 1, LAST_STAGE));
        this.entityData.set(BROKEN, tag.getIntOr("BrokenHeads", 0));
        this.entityData.set(FACING, tag.contains("Facing") ? tag.getFloatOr("Facing", 0.0F) : this.getYRot());
        this.engaged = tag.getBooleanOr("Engaged", false);
        this.onTop = tag.getBooleanOr("OnTop", false);
        this.emptySince = tag.getLongOr("EmptySince", -1L);
        this.justLoaded = true;
        this.encounterHome = tag.contains("EncounterHome") ? BlockPos.of(tag.getLongOr("EncounterHome", 0L)) : null;
        if (tag.contains("NaturalTrailHome")) {
            this.naturalTrailSiteId = tag.getLongOr("NaturalTrailSiteId", 0L);
            this.naturalTrailHome = BlockPos.of(tag.getLongOr("NaturalTrailHome", 0L));
        }
        this.entityData.set(CAGE_SIZE, tag.getBooleanOr("CageSize", false) || this.naturalTrailSiteId != Long.MIN_VALUE);
        this.heads.load(tag);
        this.applyConfiguredStats();
        if (this.stage() == LAST_STAGE && !this.heads.split()) {
            this.heads.split(this.getHealth());
        }
        this.bossEvent.setVisible(this.engaged);
        if (this.fight != null) {
            this.fight.chooser().load(tag);
        }
        if (this.isDeadOrDying()) {
            this.startMove(QueenTrack.BODY, QueenMove.DEFEAT, this.level().getGameTime() - this.deathTime, 1.0F);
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
