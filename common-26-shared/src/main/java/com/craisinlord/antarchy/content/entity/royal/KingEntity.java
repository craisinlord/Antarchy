package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.SteadfastMonster;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.craisinlord.anthology.boss.ground.GroundMarks;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.antarchy.content.entity.king.KingAnimationController;
import com.craisinlord.antarchy.content.entity.king.KingDecree;
import com.craisinlord.antarchy.content.entity.king.KingDefeat;
import com.craisinlord.antarchy.content.entity.king.KingFight;
import com.craisinlord.antarchy.content.entity.king.KingGaze;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingHeads;
import com.craisinlord.antarchy.content.entity.king.KingMove;
import com.craisinlord.antarchy.content.entity.king.KingMultipartLayout;
import com.craisinlord.antarchy.content.entity.king.KingOpening;
import com.craisinlord.antarchy.content.entity.king.KingTrack;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerSite;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.craisinlord.anthology.multipart.MultipartEntityOwner;
import com.craisinlord.anthology.multipart.MultipartLayout;
import com.craisinlord.anthology.multipart.PassableParts;
import java.util.List;
import java.util.Locale;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class KingEntity extends SteadfastMonster implements GeoEntity, GlimmerEcho, GroundMarkSource, MultipartEntityOwner, PassableParts {
    private static final EntityDataAccessor<Integer> BODY_MOVE = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FIRE_MOVE = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CROWN_MOVE = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ICE_MOVE = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> BODY_START = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FIRE_START = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> CROWN_START = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> ICE_START = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> BODY_SPEED = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FIRE_SPEED = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CROWN_SPEED = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ICE_SPEED = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> MOTION = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> MARKS = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BROKEN = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OPENING = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> OPENING_UNTIL = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STRIDING = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> FIRE_GAZE = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CROWN_GAZE = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ICE_GAZE = SynchedEntityData.defineId(KingEntity.class, EntityDataSerializers.INT);

    public static final int LAST_STAGE = 3;
    public static final float GAMEPLAY_WIDTH = 28.0F;
    public static final float GAMEPLAY_HEIGHT = 15.0F;
    private static final float OPENING_DAMAGE_MULTIPLIER = 3.0F;
    private static final float RECESS_SHARE = 0.6F;
    private static final double HEAD_LOWERS = 1.4D;
    private static final double HEAD_LOWER_RAMP = 0.4D;
    private static final double KING_DAMAGE_MULTIPLIER = 1.5D;
    private static final double KING_FOLLOW_RANGE = 96.0D;
    private static final float CLIENT_TURN_STEP = 30.0F;
    private static final int SETTLE_RECHECK_TICKS = 10;
    private static final double STARS_BACK = 3.0D;
    private static final double STARS_UP = 4.0D;
    private static final int FEEDBACK_INTERVAL_TICKS = 10;
    private static final int BASE_XP_REWARD = 600;
    private static final int GLIMMER_XP_REWARD = BASE_XP_REWARD * 5;
    private static final double LEASH_RADIUS = 96.0D;
    private static final double TREE_LEASH_RADIUS = 300.0D;
    private static final double HOME_REACHED = 4.0D;
    private static final double RESET_PARTICIPANT_RADIUS = 96.0D;
    private static final double WAKE_RANGE = 64.0D;
    private static final int RESET_DELAY_TICKS = 240;
    private static final double GLIMMER_ABANDON_RANGE = 64.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final int PLAYER_KILL_MEMORY_TICKS = 100;
    private static final int SETTLE_REACH = 48;
    private static final double SETTLE_GAP = 0.02D;
    private static final double FALL_ACCELERATION = 0.08D;
    private static final int SETTLE_RETRY_TICKS = 10;
    private static final int FOOTPRINT_POINTS = 8;
    private static final double FOOTPRINT_RING = GAMEPLAY_WIDTH * 0.25D;
    private static final double LOOT_CREDIT_RANGE = 128.0D;
    private static final String HELD_LOOT_KEY = "HeldLoot";
    private static final int[] HEAD_PARTS = {-1, KingHead.FIRE.ordinal(), KingHead.CROWN.ordinal(), KingHead.ICE.ordinal(), -1, -1, -1, -1};
    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, Antarchy.id("entities/king_glimmer"));

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final KingHeads heads = new KingHeads(this);
    private final KingGaze gaze = new KingGaze();
    private Vec3 settledAt = Vec3.ZERO;
    private int settledTick;
    @Nullable
    private final KingFight fight;
    @Nullable
    private Entity[] multipartParts;
    private List<GroundMark> marks = List.of();
    @Nullable
    private MotionPath path;
    @Nullable
    private KingHead struckHead;
    private int lastFeedbackTick = -FEEDBACK_INTERVAL_TICKS;
    @Nullable
    private BlockPos encounterHome;
    private boolean engaged;
    private int disengageTicks;
    private int glimmerAbandonTicks;
    private int settleRetryAt;
    private boolean glimmerHealthApplied;
    private boolean holdingLoot;
    private boolean killedByPlayer;
    @Nullable
    private UUID killer;
    @Nullable
    private DamageSource killingBlow;

    public KingEntity(EntityType<? extends KingEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = BASE_XP_REWARD;
        this.fight = level instanceof ServerLevel serverLevel ? new KingFight(this, serverLevel) : null;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.kingHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.kingAttackDamage() * KING_DAMAGE_MULTIPLIER)
                .add(Attributes.ARMOR, AntarchySettings.kingArmor())
                .add(Attributes.FOLLOW_RANGE, KING_FOLLOW_RANGE)
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.royalBossMovementSpeed())
                .add(Attributes.FLYING_SPEED, AntarchySettings.royalBossMovementSpeed())
                .add(Attributes.KNOCKBACK_RESISTANCE, AntarchySettings.royalBossKnockbackResistance())
                .add(Attributes.STEP_HEIGHT, AntarchySettings.royalBossStepHeight());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BODY_MOVE, 0);
        builder.define(FIRE_MOVE, 0);
        builder.define(CROWN_MOVE, 0);
        builder.define(ICE_MOVE, 0);
        builder.define(BODY_START, 0L);
        builder.define(FIRE_START, 0L);
        builder.define(CROWN_START, 0L);
        builder.define(ICE_START, 0L);
        builder.define(BODY_SPEED, 1.0F);
        builder.define(FIRE_SPEED, 1.0F);
        builder.define(CROWN_SPEED, 1.0F);
        builder.define(ICE_SPEED, 1.0F);
        builder.define(MOTION, "");
        builder.define(MARKS, "");
        builder.define(FACING, 0.0F);
        builder.define(STAGE, 1);
        builder.define(BROKEN, 0);
        builder.define(OPENING, KingOpening.NONE.ordinal());
        builder.define(OPENING_UNTIL, 0L);
        builder.define(FLYING, false);
        builder.define(STRIDING, false);
        builder.define(GLIMMER_ECHO, false);
        builder.define(FIRE_GAZE, -1);
        builder.define(CROWN_GAZE, -1);
        builder.define(ICE_GAZE, -1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide()) {
            return;
        }
        if (MARKS.equals(key)) {
            this.marks = GroundMarks.load(BossSyncTags.decode(this.entityData.get(MARKS)));
        } else if (MOTION.equals(key)) {
            this.path = MotionPath.load(BossSyncTags.decode(this.entityData.get(MOTION)));
            this.noPhysics = this.path != null;
        }
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false,
                (entity, level) -> this.distanceToSqr(entity) <= WAKE_RANGE * WAKE_RANGE && this.canTargetEntity(entity)) {
            {
                this.targetConditions.ignoreLineOfSight();
            }
        });
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (entity, level) -> this.canTargetEntity(entity)));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        for (KingTrack track : KingTrack.ALL) {
            controllers.add(KingAnimationController.create(this, track));
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public MultipartLayout anthology$getMultipartLayout() {
        return KingMultipartLayout.INSTANCE;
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
        double time = BossClock.now(this.level());
        for (int i = 0; i < parts.length && i < HEAD_PARTS.length; i++) {
            if (HEAD_PARTS[i] >= 0) {
                double drop = this.lowered(KingHead.byId(HEAD_PARTS[i]), time) * HEAD_LOWERS;
                if (drop > 0.0D) {
                    parts[i].setPos(parts[i].getX(), parts[i].getY() - drop, parts[i].getZ());
                }
            }
        }
    }

    private double lowered(KingHead head, double time) {
        double most = 0.0D;
        for (KingTrack track : KingTrack.ALL) {
            KingMove move = this.move(track);
            double at = this.moveTime(track, time);
            if (move.lowers(head, track.head()) && move.playing(at)) {
                most = Math.max(most, Math.clamp(Math.min(at, move.length() - at) / HEAD_LOWER_RAMP, 0.0D, 1.0D));
            }
        }
        return most;
    }

    @Override
    public boolean anthology$hurtMultipartPart(Entity part, DamageSource source, float amount) {
        KingHead head = null;
        Entity[] parts = this.multipartParts;
        if (parts != null) {
            for (int i = 0; i < parts.length && i < HEAD_PARTS.length; i++) {
                if (parts[i] == part && HEAD_PARTS[i] >= 0) {
                    head = KingHead.byId(HEAD_PARTS[i]);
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

    public KingMove move(KingTrack track) {
        return KingMove.byId(this.entityData.get(moveKey(track)));
    }

    public double moveTime(KingTrack track, double time) {
        return (time - this.entityData.get(startKey(track))) / KingFight.TICKS * this.entityData.get(speedKey(track));
    }

    public void startMove(KingTrack track, KingMove move, long start, float speed) {
        this.entityData.set(moveKey(track), move.ordinal());
        this.entityData.set(startKey(track), start);
        this.entityData.set(speedKey(track), speed);
    }

    public void endMove(KingTrack track) {
        this.entityData.set(moveKey(track), KingMove.NONE.ordinal());
    }

    private static EntityDataAccessor<Integer> moveKey(KingTrack track) {
        return switch (track) {
            case BODY -> BODY_MOVE;
            case FIRE -> FIRE_MOVE;
            case CROWN -> CROWN_MOVE;
            case ICE -> ICE_MOVE;
        };
    }

    private static EntityDataAccessor<Long> startKey(KingTrack track) {
        return switch (track) {
            case BODY -> BODY_START;
            case FIRE -> FIRE_START;
            case CROWN -> CROWN_START;
            case ICE -> ICE_START;
        };
    }

    private static EntityDataAccessor<Float> speedKey(KingTrack track) {
        return switch (track) {
            case BODY -> BODY_SPEED;
            case FIRE -> FIRE_SPEED;
            case CROWN -> CROWN_SPEED;
            case ICE -> ICE_SPEED;
        };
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

    public int brokenHeads() {
        return this.entityData.get(BROKEN);
    }

    public boolean broken(KingHead head) {
        return (this.brokenHeads() & head.bit()) != 0;
    }

    public void breakHead(KingHead head) {
        this.entityData.set(BROKEN, this.brokenHeads() | head.bit());
    }

    public KingHeads heads() {
        return this.heads;
    }

    private Vec3 starsOver(KingHead head) {
        double angle = -Math.toRadians(this.yBodyRot);
        Vec3 forward = new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        return this.position().add(forward.scale(head.mouthAhead() - STARS_BACK)).add(right.scale(head.mouthOut()))
                .add(0.0D, head.mouthUp() + STARS_UP, 0.0D);
    }

    public KingGaze gaze() {
        return this.gaze;
    }

    @Nullable
    public Entity gazeTarget(KingHead head) {
        int id = this.entityData.get(gazeKey(head));
        return id < 0 ? null : this.level().getEntity(id);
    }

    private static EntityDataAccessor<Integer> gazeKey(KingHead head) {
        return switch (head) {
            case FIRE -> FIRE_GAZE;
            case CROWN -> CROWN_GAZE;
            case ICE -> ICE_GAZE;
        };
    }

    @Nullable
    public KingFight fight() {
        return this.fight;
    }

    public KingOpening openingAt(double time) {
        return time < this.entityData.get(OPENING_UNTIL) ? KingOpening.byId(this.entityData.get(OPENING)) : KingOpening.NONE;
    }

    public void open(KingOpening opening, long until) {
        this.entityData.set(OPENING, opening.ordinal());
        this.entityData.set(OPENING_UNTIL, until);
    }

    public int stage() {
        return this.entityData.get(STAGE);
    }

    public void raiseStage() {
        int stage = 1;
        if (this.broken(KingHead.FIRE)) {
            stage++;
        }
        if (this.broken(KingHead.ICE)) {
            stage++;
        }
        this.entityData.set(STAGE, Math.clamp(stage, 1, LAST_STAGE));
    }

    public boolean engaged() {
        return this.engaged;
    }

    public int deathTicks() {
        return this.deathTime;
    }

    public boolean hasPath() {
        return this.path != null && BossClock.now(this.level()) < this.path.endTime();
    }

    public void followPath(MotionPath path) {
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

    private void settle() {
        if (this.path != null && BossClock.now(this.level()) >= this.path.endTime()) {
            Vec3 end = this.path.end();
            this.stopPath();
            this.setPos(end);
        }
        if (this.path != null || this.isDeadOrDying() || this.isFlying() || this.tickCount < this.settleRetryAt) {
            return;
        }
        if (this.onGround() && this.position().equals(this.settledAt) && this.tickCount - this.settledTick < SETTLE_RECHECK_TICKS) {
            return;
        }
        double floor = this.footprintFloor(this.getX(), this.getY(), this.getZ());
        if (Double.isNaN(floor)) {
            this.settleRetryAt = this.tickCount + SETTLE_RETRY_TICKS;
            this.fallWithoutFloor();
            return;
        }
        double drop = Math.abs(this.getY() - floor);
        if (drop < SETTLE_GAP) {
            if (this.getY() != floor) {
                this.setPos(this.getX(), floor, this.getZ());
            }
            this.setOnGround(true);
            this.settledAt = this.position();
            this.settledTick = this.tickCount;
            return;
        }
        long ticks = Math.max(1L, Math.round(Math.sqrt(2.0D * drop / FALL_ACCELERATION)));
        this.followPath(MotionPath.from(BossClock.now(this.level()), this.position())
                .to(ticks, new Vec3(this.getX(), floor, this.getZ()), MotionPath.Ease.IN).build());
    }

    private void fallWithoutFloor() {
        if (!this.level().hasChunk(Mth.floor(this.getX()) >> 4, Mth.floor(this.getZ()) >> 4)) {
            return;
        }
        double target = this.getY() - SETTLE_REACH;
        if (target > this.level().getMinY() + 1) {
            long ticks = Math.max(1L, Math.round(Math.sqrt(2.0D * SETTLE_REACH / FALL_ACCELERATION)));
            this.followPath(MotionPath.from(BossClock.now(this.level()), this.position())
                    .to(ticks, new Vec3(this.getX(), target, this.getZ()), MotionPath.Ease.IN).build());
            return;
        }
        BlockPos home = this.encounterHome;
        if (home != null && this.level().hasChunkAt(home)) {
            this.puff();
            Vec3 destination = Vec3.atBottomCenterOf(home);
            this.snapTo(destination.x, destination.y, destination.z, this.getYRot(), this.getXRot());
            this.setDeltaMovement(Vec3.ZERO);
            this.puff();
        }
    }

    private double footprintFloor(double x, double y, double z) {
        double best = this.columnFloor(Mth.floor(x), Mth.floor(z), y);
        for (int i = 0; i < FOOTPRINT_POINTS; i++) {
            double angle = Mth.TWO_PI * i / FOOTPRINT_POINTS;
            double height = this.columnFloor(Mth.floor(x + Math.sin(angle) * FOOTPRINT_RING), Mth.floor(z + Math.cos(angle) * FOOTPRINT_RING), y);
            if (!Double.isNaN(height) && (Double.isNaN(best) || height > best)) {
                best = height;
            }
        }
        return best;
    }

    private double columnFloor(int x, int z, double fromY) {
        double near = GroundSurface.height(this.level(), x, z, fromY, false);
        if (!Double.isNaN(near) || !this.level().hasChunk(x >> 4, z >> 4)) {
            return near;
        }
        int from = Mth.floor(fromY);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int drop = GroundSurface.REACH_DOWN + 1; drop <= SETTLE_REACH; drop++) {
            VoxelShape shape = GroundSurface.shape(this.level(), pos.set(x, from - drop, z));
            if (!shape.isEmpty()) {
                return pos.getY() + shape.max(Direction.Axis.Y);
            }
        }
        return Double.NaN;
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
        this.entityData.set(FACING, Mth.wrapDegrees(Mth.approachDegrees(this.entityData.get(FACING), desired, maxDegrees)));
    }

    public Vec3 facing() {
        double angle = -Math.toRadians(this.entityData.get(FACING));
        return new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
    }

    public Vec3 footing(Vec3 at) {
        double height = this.footprintFloor(at.x, at.y, at.z);
        if (Double.isNaN(height)) {
            height = GroundSurface.height(this.level(), Mth.floor(at.x), Mth.floor(at.z), this.getY(), false);
        }
        return new Vec3(at.x, Double.isNaN(height) ? at.y : height, at.z);
    }

    public Vec3 groundAt(Vec3 at) {
        int x = Mth.floor(at.x);
        int z = Mth.floor(at.z);
        double height = this.columnFloor(x, z, at.y);
        if (Double.isNaN(height)) {
            height = GroundSurface.height(this.level(), x, z, this.getY(), false);
        }
        return new Vec3(at.x, Double.isNaN(height) ? at.y : height, at.z);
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

    public boolean canTargetEntity(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == this) {
            return false;
        }
        if (entity instanceof KingEntity || entity instanceof RoyalMountEntity || entity instanceof QueenEntity) {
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
        if (this.fight != null && this.fight.tree().hasHome()) {
            return entity.distanceTo(this) < TREE_LEASH_RADIUS;
        }
        return entity.distanceToSqr(this) <= LEASH_RADIUS * LEASH_RADIUS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            this.tickFight();
            this.settle();
        }
        if (this.path != null) {
            this.setPos(this.path.at(BossClock.now(this.level())));
            this.setDeltaMovement(Vec3.ZERO);
            this.setOnGround(!this.isFlying());
            this.resetFallDistance();
        }
        this.holdFacing();
        KingOpening opening = this.openingAt(this.level().getGameTime());
        KingHead stunned = opening == KingOpening.ALL ? KingHead.CROWN : opening.head();
        BossVfx.stunStars(this, stunned != null, stunned == null ? this.position() : this.starsOver(stunned));
    }

    private void holdFacing() {
        if (this.isDeadOrDying()) {
            return;
        }
        float facing = this.entityData.get(FACING);
        float yaw = this.level().isClientSide() ? Mth.approachDegrees(this.yBodyRot, facing, CLIENT_TURN_STEP) : facing;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    private void tickFight() {
        this.heads.tick();
        if (this.isDeadOrDying() || this.fight == null) {
            return;
        }
        if (this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 3, 6);
            if (this.tickGlimmerAbandonment()) {
                return;
            }
        }
        this.tickEncounter();
        this.fight.tree().tickMelting();
        if (this.engaged) {
            this.fight.tick();
        } else if (this.fight.tree().hasHome()) {
            this.fight.tree().patrol(BossClock.now(this.level()));
        }
        for (KingHead head : KingHead.values()) {
            LivingEntity watched = this.fight.gazeFor(head);
            this.entityData.set(gazeKey(head), watched == null ? -1 : watched.getId());
        }
        this.getNavigation().stop();
    }

    private void tickEncounter() {
        if (this.encounterHome == null) {
            this.encounterHome = this.blockPosition();
        }
        LivingEntity target = this.getTarget();
        if (target != null && (!this.canTargetEntity(target) || !this.withinLeash(target))) {
            this.setTarget(null);
            target = null;
        }
        if (target != null) {
            if (!this.engaged) {
                this.engaged = true;
                this.heads.fill(this.getHealth());
                this.heads.show(true);
                this.stopPath();
                this.playSound(AntarchySoundEvents.KING_ROAR.get(), 5.0F, 1.0F);
            }
            this.disengageTicks = 0;
            return;
        }
        if (!this.engaged) {
            return;
        }
        if (this.hasParticipantWithin(RESET_PARTICIPANT_RADIUS)) {
            this.disengageTicks = 0;
            return;
        }
        if (++this.disengageTicks >= RESET_DELAY_TICKS) {
            this.resetEncounter();
        }
    }

    private boolean hasParticipantWithin(double range) {
        for (Player player : this.level().players()) {
            if (this.canTargetEntity(player) && this.distanceToSqr(player) <= range * range) {
                return true;
            }
        }
        return false;
    }

    private void resetEncounter() {
        if (this.fight == null) {
            return;
        }
        this.fight.cancel();
        this.fight.chooser().reset();
        this.fight.clearLeftovers();
        for (KingTrack track : KingTrack.ALL) {
            this.endMove(track);
        }
        this.entityData.set(BROKEN, 0);
        this.entityData.set(STAGE, 1);
        this.heads.reset();
        this.heads.show(false);
        this.open(KingOpening.NONE, 0L);
        this.engaged = false;
        this.disengageTicks = 0;
        this.setHealth(this.getMaxHealth());
        if (this.fight.tree().hasHome()) {
            this.setFlying(true);
            return;
        }
        this.setFlying(false);
        BlockPos home = this.encounterHome;
        if (home != null && this.level().hasChunkAt(home) && this.distanceToSqr(Vec3.atBottomCenterOf(home)) > HOME_REACHED * HOME_REACHED) {
            this.puff();
            Vec3 destination = Vec3.atBottomCenterOf(home);
            this.snapTo(destination.x, destination.y, destination.z, this.getYRot(), this.getXRot());
            this.setDeltaMovement(Vec3.ZERO);
        }
        this.puff();
    }

    private void puff() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.POOF), this.getX(), this.getY() + 2.0D, this.getZ(), 60, 6.0D, 2.0D, 6.0D, 0.05D);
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
        if (this.fight != null) {
            this.fight.cancel();
            this.fight.clearLeftovers();
        }
        GlimmerEchoes.fadeAway(this);
        return true;
    }

    public void setTreePatrolHome(Vec3 center, double minimumY, double maximumY, double angle) {
        if (this.fight != null) {
            this.fight.tree().setHome(center, minimumY, angle);
            this.setFlying(true);
        }
    }

    public boolean isTreePatrolFor(Vec3 center) {
        return this.fight != null && this.fight.tree().isFor(center);
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        this.xpReward = glimmerEcho ? GLIMMER_XP_REWARD : BASE_XP_REWARD;
    }

    @Override
    public float glimmerEchoDamageMultiplier() {
        return this.isGlimmerEcho() ? (float) AntarchySettings.glimmerKingDamageMultiplier() : 1.0F;
    }

    @Override
    public void onGlimmerSummoned(ServerLevel level, GlimmerSite.Match site, ServerPlayer summoner) {
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
        this.entityData.set(FACING, this.getYRot());
        this.applyGlimmerHealth();
        return data;
    }

    private void applyGlimmerHealth() {
        if (!this.isGlimmerEcho() || this.glimmerHealthApplied) {
            return;
        }
        this.glimmerHealthApplied = true;
        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(maxHealth.getBaseValue() * Math.max(0.1D, AntarchySettings.glimmerKingHealthMultiplier()));
            this.setHealth(this.getMaxHealth());
        }
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.king.glimmer") : super.getTypeName();
    }

    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        if (this.isGlimmerEcho()) {
            this.dropFromLootTable(level, damageSource, causedByPlayer, GLIMMER_LOOT_TABLE);
            return;
        }
        super.dropFromLootTable(level, damageSource, causedByPlayer);
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.FALL) || source.is(DamageTypes.LIGHTNING_BOLT)) {
            return false;
        }
        if (this.level().isClientSide() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurtServer(serverLevel, source, amount);
        }
        if (source.getEntity() instanceof KingEntity) {
            return false;
        }
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= 1.0F - (float) AntarchySettings.bossMagicWardReductionFraction();
        }
        if (!this.engaged && source.getEntity() instanceof LivingEntity attacker && this.canTargetEntity(attacker)) {
            this.setTarget(attacker);
            this.tickEncounter();
        }
        this.heads.fill(this.getHealth());
        KingHead head = this.struckHead;
        KingOpening opening = this.openingAt(this.level().getGameTime());
        if (opening != KingOpening.NONE && this.fight != null && source.getEntity() instanceof Player breaker && this.fight.court().barred(breaker)) {
            opening = KingOpening.NONE;
        }
        KingHead inPlay = this.heads.inPlay();
        if (opening == KingOpening.CHEST) {
            head = inPlay;
            amount *= OPENING_DAMAGE_MULTIPLIER;
        } else if (opening == KingOpening.ALL && (head == null || !this.broken(head))) {
            head = head == null ? inPlay : head;
            amount *= OPENING_DAMAGE_MULTIPLIER;
        } else if (opening != KingOpening.NONE && opening.head() != null && !this.broken(opening.head())) {
            head = opening.head();
            amount *= OPENING_DAMAGE_MULTIPLIER;
        } else {
            if (head == null) {
                head = inPlay;
                amount = this.heads.bodyShare(amount);
            }
            amount *= this.fight != null && source.getEntity() instanceof Player player && this.fight.court().steadfast(player, this.level().getGameTime())
                    ? OPENING_DAMAGE_MULTIPLIER : RECESS_SHARE;
        }
        if (head == null || this.broken(head) || this.heads.shielded(head)) {
            this.glance();
            return false;
        }
        KingHead struck = this.struckHead;
        this.struckHead = head;
        boolean hurt;
        try {
            hurt = super.hurtServer(serverLevel, source, amount);
        } finally {
            this.struckHead = struck;
        }
        if (hurt && source.getEntity() instanceof LivingEntity attacker && this.getTarget() == null && this.canTargetEntity(attacker)) {
            this.setTarget(attacker);
        }
        return hurt;
    }

    @Override
    protected void actuallyHurt(ServerLevel serverLevel, DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(serverLevel, source, amount);
        if (this.fight == null) {
            return;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            KingHead inPlay = this.heads.inPlay();
            if (inPlay != null) {
                this.heads.wound(inPlay, before - this.getHealth());
            }
            return;
        }
        KingHead head = this.struckHead;
        if (head == null) {
            return;
        }
        float lost = before - this.getHealth();
        boolean gone = this.heads.wound(head, lost);
        this.setHealth(head == KingHead.CROWN && gone ? 0.0F : Math.max(1.0F, this.heads.total()));
        if (gone) {
            this.fight.breakHead(head);
        } else if (lost > 0.0F) {
            this.fight.flinch(head);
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
        if (!this.dead && this.fight != null && !this.level().isClientSide()) {
            this.fight.cancel();
            this.fight.clearLeftovers();
            this.fight.defeat().begin();
        }
        super.die(damageSource);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level) || this.fight == null) {
            return;
        }
        KingDefeat defeat = this.fight.defeat();
        defeat.tick(this.deathTime);
        if (defeat.landed(this.deathTime) && this.deathTime >= defeat.landedAt() + KingDefeat.LOOT_TICK_AFTER_LANDING) {
            this.releaseLoot(level);
        }
        if (defeat.landed(this.deathTime) && this.deathTime >= defeat.landedAt() + KingDefeat.AFTER_LANDING && !this.isRemoved()) {
            level.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.POOF), this.getX(), this.getY() + 2.0D, this.getZ(), 80, 6.0D, 1.5D, 6.0D, 0.04D);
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
            this.fight.clearLeftovers();
        }
        super.remove(reason);
        this.heads.removeAllPlayers();
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return this.engaged ? null : AntarchySoundEvents.KING_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AntarchySoundEvents.KING_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.KING_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 4.0F;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.heads.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.heads.removePlayer(player);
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
        tag.putBoolean("Engaged", this.engaged);
        tag.putBoolean("Flying", this.isFlying());
        tag.putBoolean("GlimmerHealthApplied", this.glimmerHealthApplied);
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        tag.putFloat("Facing", this.entityData.get(FACING));
        if (this.encounterHome != null) {
            tag.putLong("EncounterHome", this.encounterHome.asLong());
        }
        this.heads.save(tag);
        if (this.fight != null) {
            this.fight.tree().save(tag);
            this.fight.law().save(tag);
        }
        if (this.holdingLoot) {
            CompoundTag loot = new CompoundTag();
            loot.putBoolean("KilledByPlayer", this.killedByPlayer);
            if (this.killer != null) {
                loot.store("Killer", UUIDUtil.CODEC, this.killer);
            }
            tag.put(HELD_LOOT_KEY, loot);
        }
        output.store("KingData", CompoundTag.CODEC, tag);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        CompoundTag tag = input.read("KingData", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        this.glimmerHealthApplied = tag.getBooleanOr("GlimmerHealthApplied", false);
        this.setGlimmerEcho(tag.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        this.entityData.set(BROKEN, tag.getIntOr("BrokenHeads", 0));
        this.entityData.set(STAGE, Math.clamp(tag.contains("Stage") ? tag.getIntOr("Stage", 0) : 1, 1, LAST_STAGE));
        this.entityData.set(FACING, tag.contains("Facing") ? tag.getFloatOr("Facing", 0.0F) : this.getYRot());
        this.setFlying(tag.getBooleanOr("Flying", false));
        this.engaged = tag.getBooleanOr("Engaged", false);
        this.encounterHome = tag.contains("EncounterHome") ? BlockPos.of(tag.getLongOr("EncounterHome", 0L)) : null;
        this.heads.load(tag);
        this.heads.show(this.engaged);
        if (this.fight != null) {
            this.fight.tree().load(tag);
            this.fight.law().load(tag);
        }
        if (tag.contains(HELD_LOOT_KEY)) {
            CompoundTag loot = tag.getCompoundOrEmpty(HELD_LOOT_KEY);
            this.holdingLoot = true;
            this.killedByPlayer = loot.getBooleanOr("KilledByPlayer", false);
            this.killer = loot.read("Killer", UUIDUtil.CODEC).orElse(null);
        }
    }

    public boolean debugActivateDecree(String id, ServerPlayer target) {
        if (this.fight == null) {
            return false;
        }
        KingDecree decree;
        try {
            decree = KingDecree.valueOf(id.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return false;
        }
        this.setTarget(target);
        this.tickEncounter();
        return this.fight.chooser().speak(decree, target);
    }
}
