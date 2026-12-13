package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.craisinlord.anthology.boss.ground.GroundMarks;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenAnimationController;
import com.craisinlord.antarchy.content.entity.queen.QueenCut;
import com.craisinlord.antarchy.content.entity.queen.QueenDefeat;
import com.craisinlord.antarchy.content.entity.queen.QueenFight;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenHeads;
import com.craisinlord.antarchy.content.entity.queen.QueenMove;
import com.craisinlord.antarchy.content.entity.queen.QueenOpening;
import com.craisinlord.antarchy.content.entity.queen.QueenTrack;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerSite;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.craisinlord.anthology.gravity.GravityTransition;
import com.craisinlord.anthology.multipart.MultipartEntityOwner;
import com.craisinlord.anthology.multipart.MultipartLayout;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class QueenEntity extends Monster implements GeoEntity, GlimmerEcho, GroundMarkSource, MultipartEntityOwner {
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
    private static final EntityDataAccessor<CompoundTag> MOTION = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> MARKS = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> CUT = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BROKEN = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OPENING = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> OPENING_UNTIL = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STRIDING = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> QUEEN_MUSIC_ACTIVE = SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int LAST_STAGE = 3;
    public static final float GAMEPLAY_WIDTH = 28.0F;
    public static final float GAMEPLAY_HEIGHT = 15.0F;
    public static final float UNBOUND_FLOOR = 0.35F;
    static final double TIME_FIELD_RADIUS_SCALE = 3.0D;
    private static final float[] STAGE_FLOORS = {0.7F, UNBOUND_FLOOR};
    private static final float OPENING_DAMAGE_MULTIPLIER = 2.0F;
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
    private static final double GLIMMER_ABANDON_RANGE = 64.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final int BOSS_BAR_FADE_TICKS = 60;
    private static final int PLAYER_KILL_MEMORY_TICKS = 100;
    private static final int SETTLE_REACH = 48;
    private static final double SETTLE_GAP = 0.02D;
    private static final int SETTLE_MISS_TICKS = 10;
    private static final double FALL_ACCELERATION = 0.08D;
    private static final double LOOT_CREDIT_RANGE = 96.0D;
    private static final String HELD_LOOT_KEY = "HeldLoot";
    private static final int[] HEAD_PARTS = {-1, QueenHead.LEFT.ordinal(), QueenHead.CENTER.ordinal(), QueenHead.RIGHT.ordinal(), -1, -1};
    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, Antarchy.id("entities/queen_glimmer"));

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new EntityLinkedServerBossEvent(this, this.getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final QueenHeads heads = new QueenHeads(this);
    @Nullable
    private final QueenFight fight;
    @Nullable
    private Entity[] multipartParts;
    private List<GroundMark> marks = List.of();
    @Nullable
    private QueenCut cut;
    @Nullable
    private MotionPath path;
    @Nullable
    private Vec3 skippedPosition;
    private double standingY = Double.NaN;
    @Nullable
    private Vec3 settleMissAt;
    private long settleMissTick;
    @Nullable
    private QueenHead struckHead;
    private int lastFeedbackTick = -FEEDBACK_INTERVAL_TICKS;
    private long naturalTrailSiteId = Long.MIN_VALUE;
    @Nullable
    private BlockPos naturalTrailHome;
    @Nullable
    private BlockPos encounterHome;
    private boolean engaged;
    private int disengageTicks;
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
        builder.define(MOTION, new CompoundTag());
        builder.define(MARKS, new CompoundTag());
        builder.define(CUT, new CompoundTag());
        builder.define(FACING, 0.0F);
        builder.define(STAGE, 1);
        builder.define(BROKEN, 0);
        builder.define(OPENING, QueenOpening.NONE.ordinal());
        builder.define(OPENING_UNTIL, 0L);
        builder.define(FLYING, false);
        builder.define(STRIDING, false);
        builder.define(GLIMMER_ECHO, false);
        builder.define(QUEEN_MUSIC_ACTIVE, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide) {
            return;
        }
        if (MARKS.equals(key)) {
            this.marks = GroundMarks.load(this.entityData.get(MARKS));
        } else if (CUT.equals(key)) {
            this.cut = QueenCut.load(this.entityData.get(CUT));
        } else if (MOTION.equals(key)) {
            this.path = MotionPath.load(this.entityData.get(MOTION));
            this.noPhysics = this.path != null;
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
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::canTargetEntity));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        for (QueenTrack track : QueenTrack.ALL) {
            controllers.add(new QueenAnimationController(this, track));
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public MultipartLayout anthology$getMultipartLayout() {
        return RoyalBossMultipartLayout.INSTANCE;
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
    public boolean anthology$hurtMultipartPart(Entity part, DamageSource source, float amount) {
        QueenHead head = null;
        Entity[] parts = this.multipartParts;
        if (parts != null) {
            for (int i = 0; i < parts.length && i < HEAD_PARTS.length; i++) {
                if (parts[i] == part && HEAD_PARTS[i] >= 0) {
                    head = QueenHead.byId(HEAD_PARTS[i]);
                }
            }
        }
        if (head != null && this.broken(head)) {
            return false;
        }
        this.struckHead = head;
        try {
            return this.hurt(source, amount);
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

    public QueenHeads heads() {
        return this.heads;
    }

    @Nullable
    public QueenCut cut() {
        return this.cut;
    }

    public void showCut(@Nullable QueenCut cut) {
        this.cut = cut;
        this.entityData.set(CUT, cut == null ? new CompoundTag() : cut.save());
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

    public boolean engaged() {
        return this.engaged;
    }

    public void followPath(MotionPath path) {
        this.path = path;
        this.noPhysics = true;
        this.entityData.set(MOTION, path.save());
    }

    public void stopPath() {
        if (this.path == null) {
            return;
        }
        this.path = null;
        this.noPhysics = false;
        this.entityData.set(MOTION, new CompoundTag());
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void settle() {
        if (this.path != null || this.isDeadOrDying()) {
            return;
        }
        long now = this.level().getGameTime();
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

    private double floorUnder(Vec3 at) {
        boolean upsideDown = this.upsideDown();
        int x = Mth.floor(at.x);
        int z = Mth.floor(at.z);
        double near = GroundSurface.height(this.level(), x, z, at.y, upsideDown);
        if (!Double.isNaN(near) || !this.level().hasChunk(x >> 4, z >> 4)) {
            return near;
        }
        int down = upsideDown ? 1 : -1;
        int from = Mth.floor(at.y);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int drop = GroundSurface.REACH_DOWN + 1; drop <= SETTLE_REACH; drop++) {
            VoxelShape shape = GroundSurface.shape(this.level(), pos.set(x, from + drop * down, z));
            if (!shape.isEmpty()) {
                return pos.getY() + (upsideDown ? shape.min(Direction.Axis.Y) : shape.max(Direction.Axis.Y));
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
        this.entityData.set(MARKS, GroundMarks.save(marks));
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
        victim.hurtMarked = true;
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
        if (entity == null || !entity.isAlive() || entity == this || entity.getType().is(AntarchyTags.Entities.QUEEN_DOES_NOT_ATTACK)) {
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
        if (this.encounterHome == null || entity == this.getLastHurtByMob() && this.tickCount - this.getLastHurtByMobTimestamp() < STRUCK_MEMORY_TICKS) {
            return true;
        }
        return entity.distanceToSqr(Vec3.atBottomCenterOf(this.encounterHome)) <= LEASH_RADIUS * LEASH_RADIUS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            this.entityData.set(QUEEN_MUSIC_ACTIVE, this.shouldPlayQueenMusic());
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
    }

    private void holdFacing() {
        if (this.isDeadOrDying()) {
            return;
        }
        float facing = this.entityData.get(FACING);
        float yaw = this.level().isClientSide ? Mth.approachDegrees(this.yBodyRot, facing, CLIENT_TURN_STEP) : facing;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    private void tickFight() {
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        this.heads.tick();
        if (this.isDeadOrDying()) {
            return;
        }
        if (this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 3, 6);
            if (this.tickGlimmerAbandonment()) {
                return;
            }
        }
        this.tickEncounter();
        this.raiseStage();
        this.fight.tick();
        this.getNavigation().stop();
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

    private void tickEncounter() {
        if (this.encounterHome == null) {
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
                this.bossEvent.setVisible(true);
                this.playSound(AntarchySoundEvents.QUEEN_ROAR.get(), 4.0F, 1.0F);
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
        this.fight.cancel();
        this.fight.chooser().reset();
        this.fight.clearLeftovers();
        if (this.level() instanceof ServerLevel level) {
            DimensionalTearEntity.discardQueenOwnedTears(level, this.getUUID());
            ManticoreEntity.discardSummonedBy(level, this.getUUID());
        }
        for (QueenTrack track : QueenTrack.ALL) {
            this.endMove(track);
        }
        this.entityData.set(BROKEN, 0);
        this.entityData.set(STAGE, 1);
        this.heads.join();
        this.open(QueenOpening.NONE, 0L);
        this.showCut(null);
        this.setFlying(false);
        this.engaged = false;
        this.disengageTicks = 0;
        this.setHealth(this.getMaxHealth());
        this.bossEvent.setVisible(false);
        BlockPos home = this.encounterHome;
        if (home != null && this.level().hasChunkAt(home)
                && this.distanceToSqr(Vec3.atBottomCenterOf(home)) > HOME_REACHED * HOME_REACHED) {
            this.puff();
            Vec3 destination = Vec3.atBottomCenterOf(home);
            this.moveTo(destination.x, destination.y, destination.z, this.getYRot(), this.getXRot());
            this.setDeltaMovement(Vec3.ZERO);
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
        if (!site.is(GlimmerSite.UNDERSIDE)) {
            return;
        }
        this.naturalTrailHome = this.blockPosition().immutable();
        this.encounterHome = this.naturalTrailHome;
        hangFromCeiling(this);
    }

    public void shareGravity(LivingEntity summon) {
        if (this.upsideDown()) {
            hangFromCeiling(summon);
        }
    }

    private static void hangFromCeiling(LivingEntity living) {
        ThoraxisUndersideManager.applyUndersideInversion(living);
        GravityApi.setAirborneGravityDirection(living, GravityDirection.UP, true, new GravityTransition(12));
        living.resetFallDistance();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnReason, @Nullable SpawnGroupData spawnData) {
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
            maxHealth.setBaseValue(maxHealth.getBaseValue() * Math.max(0.1D, AntarchySettings.glimmerQueenHealthMultiplier()));
            this.setHealth(this.getMaxHealth());
        }
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.queen.glimmer") : super.getTypeName();
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return this.isGlimmerEcho() ? GLIMMER_LOOT_TABLE : super.getDefaultLootTable();
    }

    @Nullable
    public static QueenEntity spawnFromUndersideTrail(ServerLevel level, BlockPos spawnPos, BlockPos homePos, long siteId, float yaw) {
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
        QueenEntity queen = AntarchyObjects.QUEEN.get().create(level);
        if (queen == null) {
            return null;
        }
        queen.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, yaw, 0.0F);
        if (!level.noCollision(queen, queen.getBoundingBox())) {
            return null;
        }
        queen.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.CHUNK_GENERATION, null);
        queen.naturalTrailSiteId = siteId;
        queen.naturalTrailHome = homePos.immutable();
        hangFromCeiling(queen);
        return level.addFreshEntity(queen) ? queen : null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.FALL)) {
            return false;
        }
        if (this.level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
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
                amount = this.heads.bodyShare(amount);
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
            hurt = super.hurt(source, amount);
        } finally {
            this.struckHead = struck;
        }
        if (hurt && source.getEntity() instanceof LivingEntity attacker && this.getTarget() == null && this.canTargetEntity(attacker)) {
            this.setTarget(attacker);
        }
        return hurt;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(source, amount);
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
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
        this.playSound(SoundEvents.SHIELD_BLOCK, 2.0F, 0.6F);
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
    public void travel(Vec3 travelVector) {
        if (this.path != null) {
            this.calculateEntityAnimation(false);
            return;
        }
        super.travel(Vec3.ZERO);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (this.path != null) {
            this.skippedPosition = new Vec3(x, y, z);
            return;
        }
        super.lerpTo(x, y, z, yRot, xRot, steps);
    }

    @Override
    public void knockback(double strength, double x, double z) {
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
            if (this.level() instanceof ServerLevel level) {
                DimensionalTearEntity.discardQueenOwnedTears(level, this.getUUID());
                ManticoreEntity.discardSummonedBy(level, this.getUUID());
            }
            this.fight.defeat().begin();
        }
        super.die(damageSource);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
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
        this.killedByPlayer = this.lastHurtByPlayerTime > 0;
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
        this.lastHurtByPlayer = credited;
        this.lastHurtByPlayerTime = this.killedByPlayer ? PLAYER_KILL_MEMORY_TICKS : 0;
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
            this.fight.defeat().end();
            this.fight.clearLeftovers();
        }
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
        this.heads.removeAllPlayers();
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
        return 4.0F;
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
        this.heads.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
        this.heads.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.path != null) {
            Vec3 landing = this.path.end();
            tag.put("Pos", this.newDoubleList(landing.x, landing.y, landing.z));
        }
        tag.putInt("Stage", this.stage());
        tag.putInt("BrokenHeads", this.brokenHeads());
        tag.putBoolean("Engaged", this.engaged);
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
                loot.putUUID("Killer", this.killer);
            }
            tag.put(HELD_LOOT_KEY, loot);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.glimmerHealthApplied = tag.getBoolean("GlimmerHealthApplied");
        this.setGlimmerEcho(tag.getBoolean(GlimmerEchoes.SAVE_KEY));
        this.entityData.set(STAGE, Mth.clamp(tag.contains("Stage", Tag.TAG_INT) ? tag.getInt("Stage") : 1, 1, LAST_STAGE));
        this.entityData.set(BROKEN, tag.getInt("BrokenHeads"));
        this.entityData.set(FACING, tag.contains("Facing") ? tag.getFloat("Facing") : this.getYRot());
        this.engaged = tag.getBoolean("Engaged");
        this.encounterHome = tag.contains("EncounterHome") ? BlockPos.of(tag.getLong("EncounterHome")) : null;
        if (tag.contains("NaturalTrailHome")) {
            this.naturalTrailSiteId = tag.getLong("NaturalTrailSiteId");
            this.naturalTrailHome = BlockPos.of(tag.getLong("NaturalTrailHome"));
        }
        this.heads.load(tag);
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
        if (tag.contains(HELD_LOOT_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag loot = tag.getCompound(HELD_LOOT_KEY);
            this.holdingLoot = true;
            this.killedByPlayer = loot.getBoolean("KilledByPlayer");
            this.killer = loot.hasUUID("Killer") ? loot.getUUID("Killer") : null;
        }
    }
}
