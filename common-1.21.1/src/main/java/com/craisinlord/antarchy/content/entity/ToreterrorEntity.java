package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.craisinlord.anthology.boss.ground.GroundMarks;
import com.craisinlord.antarchy.content.entity.toreterror.ToreterrorAction;
import com.craisinlord.antarchy.content.entity.toreterror.ToreterrorAnimationController;
import com.craisinlord.antarchy.content.entity.toreterror.ToreterrorFight;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.shake.CameraShakeSync;
import java.util.EnumSet;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ToreterrorEntity extends Monster implements GeoEntity, GlimmerEcho, GroundMarkSource {

    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(ToreterrorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> ACTION_START = SynchedEntityData.defineId(ToreterrorEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<CompoundTag> MOTION = SynchedEntityData.defineId(ToreterrorEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> MARKS = SynchedEntityData.defineId(ToreterrorEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(ToreterrorEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(ToreterrorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO = SynchedEntityData.defineId(ToreterrorEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int LAST_STAGE = 3;
    private static final float[] STAGE_FLOORS = {0.5F, 0.2F};
    private static final float OPENING_DAMAGE_MULTIPLIER = 1.25F;
    private static final float TUCKED_DAMAGE_MULTIPLIER = 0.5F;
    private static final double ALOFT_HEIGHT = 3.0D;
    private static final double LANDED_SNAP_DISTANCE_SQR = 0.25D;
    private static final float CLIENT_TURN_STEP = 18.0F;
    private static final int BOSS_BAR_FADE_TICKS = 40;
    private static final float SHAKE_RADIUS = 48.0F;

    private static final int RANGE_FEEDBACK_INTERVAL_TICKS = 20;
    private static final int RETURN_DELAY_TICKS = 60;
    private static final int RESET_DELAY_TICKS = 400;
    private static final int TARGET_UNSEEN_MEMORY_TICKS = 300;
    static final int CHASE_REPATH_TICKS = 8;
    static final int CHASE_REPATH_FAIL_TICKS = 16;
    static final int RETURN_REPATH_TICKS = 20;

    static final double CHASE_STOP_RANGE_SQR = 20.25D;
    private static final double WAKE_RANGE = 14.0D;
    private static final String OLD_SAVE_KEY = "ShootCooldown";
    private static final String HELD_LOOT_KEY = "HeldLoot";
    private static final int PLAYER_KILL_MEMORY_TICKS = 100;
    private static final double LOOT_CREDIT_RANGE = 64.0D;
    private static final double GLIMMER_WAKE_RANGE = 40.0D;
    private static final double RETURN_ARRIVAL_RANGE_SQR = 81.0D;
    private static final double PARTICIPATION_RANGE = 48.0D;
    private static final double RANGE_FALLOFF_MAX_RATIO = 1.67D;

    private static final int BASE_XP_REWARD = 50;
    private static final int GLIMMER_XP_REWARD = 250;
    private static final double GLIMMER_ABANDON_RANGE = 48.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE,
            Antarchy.id("entities/toreterror_glimmer"));

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new EntityLinkedServerBossEvent(this, Component.translatable("entity.antarchy.toreterror"), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);

    @Nullable
    private final ToreterrorFight fight;
    private List<GroundMark> marks = List.of();
    @Nullable
    private MotionPath path;
    @Nullable
    private Vec3 groundSpot;
    @Nullable
    private Vec3 skippedPosition;
    private int lastRangeFeedbackTick = -RANGE_FEEDBACK_INTERVAL_TICKS;
    private boolean encounterActive;
    private int disengageTicks;
    @Nullable
    BlockPos encounterHome;
    private int glimmerAbandonTicks;
    private boolean holdingLoot;
    private boolean killedByPlayer;
    @Nullable
    private UUID killer;
    @Nullable
    private DamageSource killingBlow;

    public ToreterrorEntity(EntityType<? extends ToreterrorEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = BASE_XP_REWARD;
        this.fight = level instanceof ServerLevel serverLevel ? new ToreterrorFight(this, serverLevel) : null;
        this.bossEvent.setVisible(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.toreterrorHealth())
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.325D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D)
                .add(Attributes.ARMOR, 16.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            MobSpawnType spawnReason, SpawnGroupData spawnData) {
        double health = AntarchySettings.toreterrorHealth();
        if (this.isGlimmerEcho()) {
            health *= AntarchySettings.glimmerToreterrorHealthMultiplier();
        }
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, health);
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    public static boolean canSpawn(EntityType<ToreterrorEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnReason, BlockPos pos, RandomSource random) {
        boolean sturdy = level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        return level.getDifficulty() != Difficulty.PEACEFUL && sturdy;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, ToreterrorAction.SLEEP.ordinal());
        builder.define(ACTION_START, 0L);
        builder.define(MOTION, new CompoundTag());
        builder.define(MARKS, new CompoundTag());
        builder.define(FACING, 0.0F);
        builder.define(STAGE, 1);
        builder.define(GLIMMER_ECHO, false);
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
            if (this.path == null && this.skippedPosition != null) {
                if (this.skippedPosition.distanceToSqr(this.position()) > LANDED_SNAP_DISTANCE_SQR) {
                    this.setPos(this.skippedPosition);
                    this.setOldPosAndRot();
                }
                this.skippedPosition = null;
            }
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new ToreterrorFloatGoal());
        this.goalSelector.addGoal(1, new ToreterrorBusyGoal(this));
        this.goalSelector.addGoal(3, new ToreterrorChaseGoal(this));
        this.goalSelector.addGoal(4, new ToreterrorReturnGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.5D));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, ToreterrorEntity.class).setAlertOthers().setUnseenMemoryTicks(TARGET_UNSEEN_MEMORY_TICKS));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::canTargetEntity).setUnseenMemoryTicks(TARGET_UNSEEN_MEMORY_TICKS));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new ToreterrorAnimationController(this));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public ToreterrorAction action() {
        return ToreterrorAction.byId(this.entityData.get(ACTION));
    }

    public long actionStart() {
        return this.entityData.get(ACTION_START);
    }

    public double actionTick(float partialTick) {
        return BossClock.renderTime(partialTick) - this.actionStart();
    }

    private int actionTick() {
        return (int) (BossClock.now(this.level()) - this.actionStart());
    }

    public void startAction(ToreterrorAction action, long start) {
        if (this.action() == ToreterrorAction.NONE || this.action() == ToreterrorAction.SLEEP) {
            this.entityData.set(FACING, this.yBodyRot);
        }
        this.entityData.set(ACTION_START, start);
        this.entityData.set(ACTION, action.ordinal());
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
    }

    public void endAction() {
        this.stopPath();
        if (!this.isAsleep() && this.action() != ToreterrorAction.DEFEAT) {
            this.entityData.set(ACTION, ToreterrorAction.NONE.ordinal());
        }
    }

    public boolean isAsleep() {
        return this.action() == ToreterrorAction.SLEEP;
    }

    private void fallAsleep() {
        this.entityData.set(FACING, this.yBodyRot);
        this.entityData.set(ACTION_START, this.level().getGameTime());
        this.entityData.set(ACTION, ToreterrorAction.SLEEP.ordinal());
        this.bossEvent.setVisible(false);
    }

    private void wakeUp() {
        this.fight.wake();
    }

    public void revealBossBar() {
        this.bossEvent.setVisible(true);
    }

    private boolean isActing() {
        return this.action() != ToreterrorAction.NONE;
    }

    public int stage() {
        return this.entityData.get(STAGE);
    }

    public void followPath(MotionPath path, Vec3 landing) {
        this.path = path;
        this.groundSpot = landing;
        this.noPhysics = true;
        this.entityData.set(MOTION, path.save());
    }

    public void stopPath() {
        if (this.path == null) {
            return;
        }
        Vec3 landing = this.landingSpot();
        this.path = null;
        this.groundSpot = null;
        this.noPhysics = false;
        this.entityData.set(MOTION, new CompoundTag());
        this.setPos(landing);
        this.setDeltaMovement(Vec3.ZERO);
        this.setOnGround(true);
    }

    public Vec3 groundSpot() {
        return this.groundSpot != null ? this.groundSpot : this.position();
    }

    private Vec3 landingSpot() {
        Vec3 spot = this.groundSpot();
        return this.isAloft() || spot.subtract(this.position()).horizontalDistanceSqr() < 1.0D ? spot : this.position();
    }

    public boolean isAloft() {
        return this.path != null && this.getY() - this.path.at(this.path.startTime()).y > ALOFT_HEIGHT;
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
        double angle = -Math.toRadians(this.isActing() ? this.entityData.get(FACING) : this.yBodyRot);
        return new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
    }

    public void sound(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(), sound, this.getSoundSource(), volume, pitch);
    }

    public void shake(float strength, int ticks) {
        if (this.level() instanceof ServerLevel serverLevel) {
            CameraShakeSync.sendNearby(serverLevel, this.groundSpot(), strength, ticks, SHAKE_RADIUS);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            this.tickFight();
        }
        if (this.path != null) {
            this.setPos(this.path.at(BossClock.now(this.level())));
            this.setDeltaMovement(Vec3.ZERO);
            this.setOnGround(!this.isAloft());
        }
        if (this.isActing()) {
            this.holdFacing();
        }
        BossVfx.stunStars(this, this.action().openingAt(this.actionTick()) != ToreterrorAction.Opening.NONE);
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
        if (this.isDeadOrDying()) {
            return;
        }
        if (this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 3, 4);
            if (this.tickGlimmerAbandonment()) {
                return;
            }
        }
        this.tickEncounter();
        this.raiseStage();
        if (this.isAsleep() && this.hasParticipantWithin(this.isGlimmerEcho() ? GLIMMER_WAKE_RANGE : WAKE_RANGE)) {
            this.wakeUp();
        }
        this.fight.tick();
        if (this.isActing()) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        }
    }

    private void raiseStage() {
        int stage = this.stage();
        while (stage < LAST_STAGE && this.getHealth() <= this.getMaxHealth() * STAGE_FLOORS[stage - 1]) {
            stage++;
        }
        this.entityData.set(STAGE, stage);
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
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (this.path != null) {
            this.skippedPosition = new Vec3(x, y, z);
            return;
        }
        super.lerpTo(x, y, z, yRot, xRot, steps);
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
        return !this.isAloft() && super.isPickable();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return !this.isAloft() && super.canBeHitByProjectile();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !this.isAloft() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= (1.0F - (float) AntarchySettings.bossMagicWardReductionFraction());
        }
        if (source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)) {
            return false;
        }
        if (source.getEntity() instanceof BomberEntity || source.getDirectEntity() instanceof BomberEntity) {
            return false;
        }
        boolean bypass = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!bypass) {
            if (this.isAloft()) {
                return false;
            }
            if (this.fight != null && source.getEntity() instanceof LivingEntity attacker) {
                this.fight.reactions().noteHit(attacker);
            }
            double fullRange = AntarchySettings.toreterrorDamageRange();
            if (source.getEntity() == null && fullRange > 0.0D && !this.hasParticipantWithin(fullRange)) {
                return false;
            }
            float rangeMultiplier = BossCombatUtil.damageRangeMultiplier(this, source, fullRange, fullRange * RANGE_FALLOFF_MAX_RATIO);
            if (rangeMultiplier < 1.0F) {
                this.playRangeResistFeedback();
                if (rangeMultiplier <= 0.0F) {
                    return false;
                }
                amount *= rangeMultiplier;
            }
            amount *= this.poseDamageMultiplier();
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            amount *= (float) AntarchySettings.toreterrorProjectileDamageMultiplier();
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && this.isAsleep() && this.isAlive()) {
            this.wakeUp();
        }
        return hurt;
    }

    public boolean isTucked() {
        return this.action().tuckedAt(this.actionTick());
    }

    private float poseDamageMultiplier() {
        ToreterrorAction action = this.action();
        int tick = this.actionTick();
        if (action.openingAt(tick) != ToreterrorAction.Opening.NONE) {
            return OPENING_DAMAGE_MULTIPLIER;
        }
        return action.tuckedAt(tick) ? TUCKED_DAMAGE_MULTIPLIER : 1.0F;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        int stage = this.stage();
        if (stage < LAST_STAGE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            float limit = this.getMaxHealth() * STAGE_FLOORS[stage - 1];
            if (this.getHealth() < limit) {
                this.setHealth(limit);
            }
        }
    }

    private boolean hasParticipantWithin(double range) {
        double rangeSqr = range * range;
        for (Player player : this.level().players()) {
            if (player.isAlive() && !player.isCreative() && !player.isSpectator() && this.distanceToSqr(player) <= rangeSqr) {
                return true;
            }
        }
        return false;
    }

    private void playRangeResistFeedback() {
        if (this.tickCount - this.lastRangeFeedbackTick < RANGE_FEEDBACK_INTERVAL_TICKS) {
            return;
        }
        this.lastRangeFeedbackTick = this.tickCount;
        this.playSound(AntarchySoundEvents.TORETERROR_CLANK.get(), 1.5F, 0.8F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.ENCHANTED_HIT), this.getX(), this.getY() + this.getBbHeight() * 0.6D, this.getZ(),
                    10, this.getBbWidth() * 0.4D, this.getBbHeight() * 0.3D, this.getBbWidth() * 0.4D, 0.1D);
        }
    }

    private void tickEncounter() {
        if (this.isGlimmerEcho()) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target != null && this.canTargetEntity(target)) {
            if (!this.encounterActive) {
                this.encounterActive = true;
                this.encounterHome = this.blockPosition();
            }
            this.disengageTicks = 0;
            return;
        }
        if (!this.encounterActive || this.isBusy()) {
            return;
        }
        if (this.hasParticipantWithin(PARTICIPATION_RANGE)) {
            this.disengageTicks = 0;
            return;
        }
        BlockPos home = this.encounterHome;
        boolean displaced = home != null && this.distanceToSqr(Vec3.atBottomCenterOf(home)) > RETURN_ARRIVAL_RANGE_SQR;
        if (!this.needsReset() && !displaced) {
            this.encounterActive = false;
            this.disengageTicks = 0;
            return;
        }
        this.disengageTicks++;
        if (this.disengageTicks >= RESET_DELAY_TICKS) {
            if (this.getHealth() >= this.getMaxHealth()) {
                this.resetEncounter();
            } else {
                this.leaveEncounter();
            }
        }
    }

    private boolean needsReset() {
        return this.stage() > 1 || this.getHealth() < this.getMaxHealth();
    }

    boolean shouldReturnHome() {
        return this.encounterActive
                && this.encounterHome != null
                && this.disengageTicks >= RETURN_DELAY_TICKS
                && this.getTarget() == null
                && !this.isBusy()
                && this.distanceToSqr(Vec3.atBottomCenterOf(this.encounterHome)) > RETURN_ARRIVAL_RANGE_SQR;
    }

    private void resetEncounter() {
        this.leaveEncounter();
        this.fight.chooser().reset();
        this.entityData.set(STAGE, 1);
        this.setHealth(this.getMaxHealth());
        this.fallAsleep();
    }

    private void leaveEncounter() {
        this.fight.cancel();
        this.fight.reactions().reset();
        this.encounterActive = false;
        this.disengageTicks = 0;
        this.getNavigation().stop();
        this.sendResetEffects();
        BlockPos home = this.encounterHome;
        if (home != null && this.distanceToSqr(Vec3.atBottomCenterOf(home)) > RETURN_ARRIVAL_RANGE_SQR && this.level().hasChunkAt(home)) {
            Vec3 destination = Vec3.atBottomCenterOf(home);
            AABB box = this.getBoundingBox().move(destination.subtract(this.position()));
            if (this.level().noCollision(this, box)) {
                this.moveTo(destination.x, destination.y, destination.z, this.getYRot(), this.getXRot());
                this.setDeltaMovement(Vec3.ZERO);
                this.sendResetEffects();
            }
        }
        this.encounterHome = null;
    }

    private void sendResetEffects() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 1.0D, this.getZ(), 40, 1.2D, 1.0D, 1.2D, 0.1D);
        this.playSound(AntarchySoundEvents.TORETERROR_JUMP_LAND.get(), 1.0F, 0.6F);
    }

    boolean isBusy() {
        return this.isActing() || this.fight != null && this.fight.busy();
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        this.xpReward = glimmerEcho ? GLIMMER_XP_REWARD : BASE_XP_REWARD;
        this.bossEvent.setName(this.getTypeName());
        this.bossEvent.setColor(glimmerEcho ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.GREEN);
    }

    @Override
    public float glimmerEchoDamageMultiplier() {
        return this.isGlimmerEcho() ? (float) AntarchySettings.glimmerToreterrorDamageMultiplier() : 1.0F;
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.toreterror.glimmer") : super.getTypeName();
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return this.isGlimmerEcho() ? GLIMMER_LOOT_TABLE : super.getDefaultLootTable();
    }

    public int restTicks(int ticks) {
        double scaled = this.isGlimmerEcho() ? ticks * AntarchySettings.glimmerToreterrorCooldownMultiplier() : ticks;
        return Math.max(5, (int) Math.round(scaled));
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
    @Nullable
    protected SoundEvent getAmbientSound() {
        return this.isActing() ? null : AntarchySoundEvents.TORETERROR_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AntarchySoundEvents.TORETERROR_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.TORETERROR_DEATH.get();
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
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.path != null) {
            Vec3 landing = this.landingSpot();
            tag.put("Pos", this.newDoubleList(landing.x, landing.y, landing.z));
        }
        tag.putInt("Stage", this.stage());
        tag.putBoolean("Asleep", this.isAsleep());
        tag.putBoolean("EncounterActive", this.encounterActive);
        if (this.encounterHome != null) {
            tag.putLong("EncounterHome", this.encounterHome.asLong());
        }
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
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.encounterActive = tag.getBoolean("EncounterActive");
        this.encounterHome = tag.contains("EncounterHome") ? BlockPos.of(tag.getLong("EncounterHome")) : null;
        boolean untouched = tag.contains(OLD_SAVE_KEY) && !this.encounterActive;
        if (untouched) {
            this.setHealth(this.getMaxHealth());
        }
        int stage = tag.contains("Stage", Tag.TAG_INT) ? tag.getInt("Stage") : tag.getBoolean("Phase2") && !untouched ? 2 : 1;
        this.entityData.set(STAGE, Mth.clamp(stage, 1, LAST_STAGE));
        this.raiseStage();
        this.setGlimmerEcho(tag.getBoolean(GlimmerEchoes.SAVE_KEY));
        if (this.fight != null) {
            this.fight.chooser().load(tag);
        }
        boolean asleep = tag.contains("Asleep") ? tag.getBoolean("Asleep") : !this.encounterActive && !this.needsReset();
        this.entityData.set(ACTION, (asleep ? ToreterrorAction.SLEEP : ToreterrorAction.NONE).ordinal());
        this.entityData.set(FACING, this.getYRot());
        this.bossEvent.setVisible(!asleep);
        if (this.isDeadOrDying()) {
            this.entityData.set(ACTION_START, this.level().getGameTime() - this.deathTime);
            this.entityData.set(ACTION, ToreterrorAction.DEFEAT.ordinal());
            this.bossEvent.setVisible(this.deathTime < BOSS_BAR_FADE_TICKS);
        }
        if (tag.contains(HELD_LOOT_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag loot = tag.getCompound(HELD_LOOT_KEY);
            this.holdingLoot = true;
            this.killedByPlayer = loot.getBoolean("KilledByPlayer");
            this.killer = loot.hasUUID("Killer") ? loot.getUUID("Killer") : null;
        }
    }

    @Override
    public void die(DamageSource damageSource) {
        boolean first = !this.dead;
        if (first && this.fight != null) {
            this.fight.cancel();
            this.startAction(ToreterrorAction.DEFEAT, this.level().getGameTime());
            this.revealBossBar();
        }
        super.die(damageSource);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level().isClientSide) {
            return;
        }
        this.fight.tickDefeat(this.deathTime);
        if (this.deathTime == BOSS_BAR_FADE_TICKS) {
            this.bossEvent.setVisible(false);
        }
        if (this.deathTime >= ToreterrorAction.DEFEAT.length()) {
            this.releaseLoot((ServerLevel) this.level());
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

    public boolean canTargetEntity(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == this || entity.getType() == this.getType()) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator() && this.level().getDifficulty() != Difficulty.PEACEFUL;
        }
        return entity instanceof Mob && entity.isAttackable();
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    private final class ToreterrorFloatGoal extends Goal {
        ToreterrorFloatGoal() {
            this.setFlags(EnumSet.of(Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return ToreterrorEntity.this.isInWater() && !ToreterrorEntity.this.onGround();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            Vec3 vel = ToreterrorEntity.this.getDeltaMovement();
            ToreterrorEntity.this.setDeltaMovement(vel.x, Math.min(vel.y + 0.08D, 0.2D), vel.z);
        }
    }
}
