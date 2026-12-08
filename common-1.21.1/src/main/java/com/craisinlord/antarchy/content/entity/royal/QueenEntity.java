package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.NearestFirstTargetGoal;
import com.craisinlord.antarchy.content.entity.nightmare.NightmareBiteEntity;
import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackLane;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalEffectController;
import com.craisinlord.antarchy.content.entity.royal.beam.RoyalBeamElement;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerSite;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import com.craisinlord.anthology.beam.BeamSettings;
import com.craisinlord.anthology.beam.BeamTerrainMode;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.craisinlord.anthology.gravity.GravityTransition;
import com.craisinlord.anthology.time.TimeDilationApi;
import com.craisinlord.anthology.time.TimeDilationFieldEntity;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class QueenEntity extends RoyalBossEntity {
    private static final EntityDataAccessor<Boolean> QUEEN_MUSIC_ACTIVE =
            SynchedEntityData.defineId(QueenEntity.class, EntityDataSerializers.BOOLEAN);
    static final double TIME_FIELD_RADIUS_SCALE = 3.0D;
    private static final String SUMMON_COOLDOWN_KEY = "ManticoreSummonCooldownTicks";

    static final ResourceLocation ACCEL_SPEED_ID = Antarchy.id("queen_royal_acceleration_speed");
    static final ResourceLocation ACCEL_FLY_ID = Antarchy.id("queen_royal_acceleration_fly");
    static final DustParticleOptions ACCEL_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.15F), 2.0F);

    private static final int GRAVITY_STOMP_COOLDOWN = 180;
    static final int MOMENTUM_LOCK_COOLDOWN = 420;
    static final double MOMENTUM_LOCK_RADIUS = 40.0D;
    private static final int CRUSHING_GRAVITY_COOLDOWN = 360;
    private static final int CRUSHING_GRAVITY_DURATION = 120;
    static final double CRUSHING_GRAVITY_RADIUS = 36.0D;
    static final int ACCELERATION_COOLDOWN = 500;
    private static final int QUEEN_CHRONOSPHERE_COOLDOWN = 500;
    private static final int QUEEN_CHRONOSPHERE_DURATION = 200;
    private static final double QUEEN_CHRONOSPHERE_RADIUS = 40.0D;
    private static final double QUEEN_CHRONOSPHERE_RATE = 0.14D;
    private static final int BLACK_HOLE_COOLDOWN = 340;
    private static final double QUEEN_BITE_COOLDOWN_MULTIPLIER = 1.5D;
    private static final int GRAVITY_STOMP_TELEGRAPH_TICKS = 22;
    private static final int BLACK_HOLE_TELEGRAPH_TICKS = 24;
    private static final int MOMENTUM_LOCK_TELEGRAPH_TICKS = 40;
    private static final int CRUSHING_GRAVITY_TELEGRAPH_TICKS = 28;
    private static final int ACCELERATION_TELEGRAPH_TICKS = 32;
    private static final int DEBRIS_CYCLONE_COOLDOWN = 260;
    static final int DEBRIS_CYCLONE_TELEGRAPH_TICKS = 45;
    private static final int GRAVITIC_UPHEAVAL_COOLDOWN = 420;
    static final int GRAVITIC_UPHEAVAL_TELEGRAPH_TICKS = 50;
    private static final int BLACK_HOLE_FOLLOW_UP_DELAY = 22;
    private static final int CRUSHING_LANDING_DELAY = 40;
    private static final int ACCELERATION_VOLLEY_DELAY = 18;
    private static final int ACCELERATION_LANDING_DELAY = 55;
    private static final int DIRECTED_LANDING_RETRY_TICKS = 60;
    static final int LANDING_TIMEOUT_COOLDOWN_TICKS = 160;
    private static final int GLIMMER_MANTICORE_CAP_BONUS = 2;
    private static final double QUEEN_BITE_SCALE = 1.33D;
    private static final double GRAVITY_STOMP_DAMAGE = 19.0D;
    static final double GRAVITY_STOMP_RADIUS = 24.0D;
    private static final int STOMP_CLIP_LEAD_TICKS = 6;
    private static final int SHOOT_CLIP_LEAD_TICKS = 10;
    static final double CRUSHING_PLAYER_MAX_SPEED = 2.0D;

    int manticoreSummonCooldownTicks;
    private int gravityStompCooldownTicks;
    int momentumLockCooldownTicks;
    private int crushingGravityCooldownTicks;
    int accelerationCooldownTicks;
    private int queenChronosphereCooldownTicks;
    private int blackHoleCooldownTicks;
    private int gravityStompTelegraphTicks;
    private int blackHoleTelegraphTicks;
    private int momentumLockTelegraphTicks;
    private int crushingGravityTelegraphTicks;
    private int accelerationTelegraphTicks;
    private int queenChronosphereTelegraphTicks;
    private int debrisCycloneCooldownTicks;
    int debrisCycloneTelegraphTicks;
    private int graviticUpheavalCooldownTicks;
    int graviticUpheavalTelegraphTicks;
    int frozenVolleyReleaseTicks;
    int accelerationMajorBlockTicks;
    private boolean strandedDebrisSweepPending;
    @Nullable
    Vec3 graviticUpheavalCenter;
    @Nullable
    private Vec3 pendingBlackHoleAnchor;
    int queenLandingCooldownTicks = 200;
    int queenGroundChargeWindupTicks;
    int queenGroundChargeTicks;
    QueenLandingStage queenLandingStage = QueenLandingStage.AERIAL;
    @Nullable
    private Phase pendingPhaseSignature;
    private boolean pendingPhaseTwoCrushingGravity;
    private boolean pendingPhaseThreeChronosphere;
    private QueenFollowUp queuedQueenFollowUp = QueenFollowUp.NONE;
    private int queuedQueenFollowUpTicks;
    private int queuedQueenLandingRetryTicks;
    private int directedFireballVolleyTicks;
    @Nullable
    private String lastQueenMajorAttack;
    private final int[] dreamFireballCooldownTicks = new int[3];
    private int idleWanderCooldownTicks;
    final RoyalEffectController royalEffects = new RoyalEffectController();
    final Map<UUID, Vec3> frozenVelocities = new HashMap<>();
    final Map<UUID, Vec3> frozenPositions = new HashMap<>();
    private long naturalTrailSiteId = Long.MIN_VALUE;
    @Nullable
    private BlockPos naturalTrailHome;
    final QueenTelegraphEffects telegraphEffects = new QueenTelegraphEffects(this);
    private final QueenGroundAssault groundAssault = new QueenGroundAssault(this);
    private final QueenDebrisAttacks debrisAttacks = new QueenDebrisAttacks(this);
    private final QueenManticoreSummons manticoreSummons = new QueenManticoreSummons(this);
    final QueenFrozenVolley frozenVolley = new QueenFrozenVolley(this);
    private final QueenGravityEffects gravityEffects = new QueenGravityEffects(this);

    public record FrozenBolt(RoyalElementalProjectileEntity projectile, Vec3 velocity) {
    }

    enum QueenLandingStage {
        AERIAL,
        TELEGRAPH,
        DESCENT,
        IMPACT,
        GROUND_COMBAT,
        TAKEOFF
    }

    private enum QueenFollowUp {
        NONE,
        FIREBALL_VOLLEY,
        LANDING,
        ACCELERATION_VOLLEY
    }

    public QueenEntity(EntityType<? extends QueenEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(QUEEN_MUSIC_ACTIVE, false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseAttributes(AntarchySettings.queenHealth(), AntarchySettings.queenAttackDamage());
    }

    @Override
    protected double glimmerHealthMultiplier() {
        return AntarchySettings.glimmerQueenHealthMultiplier();
    }

    @Override
    protected double glimmerDamageMultiplier() {
        return AntarchySettings.glimmerQueenDamageMultiplier();
    }

    @Override
    protected double glimmerCooldownMultiplier() {
        return AntarchySettings.glimmerQueenCooldownMultiplier();
    }

    @Override
    public void onGlimmerSummoned(ServerLevel level, GlimmerSite.Match site, ServerPlayer summoner) {
        if (!site.is(GlimmerSite.UNDERSIDE)) {
            return;
        }
        this.naturalTrailHome = this.blockPosition().immutable();
        this.setNoGravity(false);
        ThoraxisUndersideManager.applyUndersideInversion(this);
        GravityApi.setAirborneGravityDirection(this, GravityDirection.UP, true, new GravityTransition(12));
        this.resetFallDistance();
    }

    @Override
    protected void onGlimmerFade() {
        super.onGlimmerFade();
        if (this.level() instanceof ServerLevel level) {
            DimensionalTearEntity.discardQueenOwnedTears(level, this.getUUID());
        }
        this.clearQueenAbilityTelegraphs();
        this.clearQueenAttackDirector();
        this.royalEffects.clear();
        this.frozenVelocities.clear();
        this.frozenPositions.clear();
        this.debrisAttacks.releaseQueenDebris();
        this.frozenVolley.discardFrozenVolley();
        if (this.level() instanceof ServerLevel level) {
            RoyalBlackHoleEntity.discardOwnedBy(level, this.getUUID(), this.getBoundingBox().inflate(128.0D));
        }
        this.setRoyalAccelerated(false);
        QueenGravityEffects.removeAccelModifier(this.getAttribute(Attributes.MOVEMENT_SPEED), ACCEL_SPEED_ID);
        QueenGravityEffects.removeAccelModifier(this.getAttribute(Attributes.FLYING_SPEED), ACCEL_FLY_ID);
    }

    public int manticoreCap() {
        int cap = AntarchySettings.queenManticoreCap();
        return this.isGlimmerEcho() ? cap + GLIMMER_MANTICORE_CAP_BONUS : cap;
    }

    @Override
    protected String geoName() {
        return "queen";
    }

    @Override
    protected boolean isFlyingBoss() {
        return true;
    }

    @Override
    protected double groundCombatBias() {
        return 0.72D;
    }

    @Override
    protected boolean managesOwnCombatLocomotion() {
        return true;
    }

    @Override
    protected boolean blocksRoyalAttacksForMovement() {
        return this.queenLandingStage == QueenLandingStage.TELEGRAPH
                || this.queenLandingStage == QueenLandingStage.DESCENT
                || this.queenLandingStage == QueenLandingStage.IMPACT
                || this.queenLandingStage == QueenLandingStage.TAKEOFF
                || this.queenGroundChargeWindupTicks > 0
                || this.queenGroundChargeTicks > 0
                || this.royalEffects.active("momentum_lock")
                || this.isQueenAbilityTelegraphActive();
    }

    @Override
    protected int royalBeamVolleyGapTicks() {
        return AntarchySettings.queenBeamVolleyGapTicks();
    }

    @Override
    protected boolean blocksRoyalBeamScheduling() {
        return this.directedFireballVolleyTicks > 0 || this.royalEffects.active("momentum_lock");
    }

    @Override
    protected boolean acceptsRetaliationFrom(LivingEntity attacker) {
        return attacker instanceof Player || attacker instanceof KingEntity;
    }

    @Override
    protected void onRoyalPhaseTransitionStarted(Phase previousPhase, Phase nextPhase) {
        this.groundAssault.resetQueenLandingSequence();
        this.clearQueenAbilityTelegraphs();
        this.clearQueenAttackDirector();
        this.pendingPhaseSignature = null;
        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().scale(0.35D));
        this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), nextPhase == Phase.THREE ? 0.66F : 0.82F);
    }

    @Override
    protected void tickRoyalPhaseTransition(Phase nextPhase, int elapsedTicks, int remainingTicks) {
        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().scale(0.7D));
        if (this.level() instanceof ServerLevel level && elapsedTicks % 3 == 0) {
            level.sendParticles(this.royalParticle(nextPhase == Phase.THREE ? ACCEL_DUST : ParticleTypes.REVERSE_PORTAL),
                    this.getX(), this.getY() + this.getBbHeight() * 0.55D, this.getZ(),
                    20, this.getBbWidth() * 0.25D, this.getBbHeight() * 0.25D,
                    this.getBbWidth() * 0.25D, 0.08D);
        }
    }

    @Override
    protected void onRoyalPhaseTransitionCompleted(Phase nextPhase) {
        if (nextPhase == Phase.TWO) {
            this.momentumLockCooldownTicks = 0;
            this.pendingPhaseSignature = Phase.TWO;
            this.pendingPhaseTwoCrushingGravity = true;
            this.queenLandingCooldownTicks = Math.min(this.queenLandingCooldownTicks, 100);
        } else if (nextPhase == Phase.THREE) {
            this.accelerationCooldownTicks = 0;
            this.queenChronosphereCooldownTicks = 0;
            this.pendingPhaseSignature = Phase.THREE;
            this.pendingPhaseThreeChronosphere = true;
            this.queenLandingCooldownTicks = 0;
        }
    }

    @Override
    protected double biteApproachSpeed() {
        return this.queenLandingStage == QueenLandingStage.GROUND_COMBAT && !this.isRoyalFlying()
                ? 1.9D : 1.55D;
    }

    @Override
    protected double combatStandoffDistance() {
        if (this.queenLandingStage == QueenLandingStage.GROUND_COMBAT && !this.isRoyalFlying()) {
            return super.combatStandoffDistance();
        }
        return Math.max(super.combatStandoffDistance(), AntarchySettings.queenBeamMinimumRange() + 6.0D);
    }

    @Override
    protected SoundEvent royalWingBuffetSound() {
        return AntarchySoundEvents.QUEEN_FLY_LOOP.get();
    }

    @Override
    protected boolean royalShouldFaceTarget(LivingEntity target) {
        return this.queenGroundChargeWindupTicks <= 0 && this.queenGroundChargeTicks <= 0;
    }

    @Override
    protected void onRoyalStuck(LivingEntity target) {
        switch (this.queenLandingStage) {
            case GROUND_COMBAT -> this.groundAssault.beginQueenTakeoff();
            case TELEGRAPH, DESCENT -> {
                this.groundAssault.resetQueenLandingSequence();
                this.queenLandingCooldownTicks = this.scaledRoyalCooldown(LANDING_TIMEOUT_COOLDOWN_TICKS);
            }
            default -> {
            }
        }
    }

    @Override
    protected double biteDamageMultiplier() {
        return super.biteDamageMultiplier() * QUEEN_BITE_SCALE;
    }

    @Override
    protected int maxConcurrentHeadAttacks(Phase phase) {
        return switch (phase) {
            case ONE, TWO -> 1;
            case THREE -> 2;
        };
    }

    @Override
    protected int biteCooldownTicks(Phase phase) {
        return Math.max(10, (int) Math.ceil(super.biteCooldownTicks(phase) * QUEEN_BITE_COOLDOWN_MULTIPLIER));
    }

    protected void registerRoyalTargetGoals() {
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, KingEntity.class, true));
        this.targetSelector.addGoal(2, new RoyalRetaliationTargetGoal().setUnseenMemoryTicks(ROYAL_UNSEEN_MEMORY_TICKS));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true)
                .setUnseenMemoryTicks(ROYAL_UNSEEN_MEMORY_TICKS));
        this.targetSelector.addGoal(4, new NearestFirstTargetGoal<>(
                this, Mob.class, 10, true, false,
                living -> !(living instanceof AmbientCreature) && !(living instanceof WaterAnimal)
                        && this.canAttack(living)));
    }

    @Override
    protected int selectBeamVolleyLimit(Phase phase) {
        return switch (phase) {
            case ONE -> AntarchySettings.queenBeamPhaseOneCap();
            case TWO -> AntarchySettings.queenBeamPhaseTwoCap();
            case THREE -> this.random.nextDouble() < AntarchySettings.queenBeamPhaseThreeMaxVolleyChance()
                    ? AntarchySettings.queenBeamPhaseThreeCap()
                    : Math.min(2, AntarchySettings.queenBeamPhaseThreeCap());
        };
    }

    @Override
    protected boolean shouldDistributeHeadTargets(LivingEntity primaryTarget) {
        return !(primaryTarget instanceof KingEntity);
    }

    public boolean canAttack(LivingEntity target) {
        return !target.getType().is(AntarchyTags.Entities.QUEEN_DOES_NOT_ATTACK)
                && super.canAttack(target);
    }

    public boolean canDamageWithRoyalAttack(LivingEntity target) {
        return target != this
                && target.isAlive()
                && (!(target instanceof Player player) || !player.isCreative() && !player.isSpectator())
                && !target.getType().is(AntarchyTags.Entities.QUEEN_DOES_NOT_ATTACK)
                && !this.isAlliedTo(target);
    }

    public boolean shouldPlayQueenMusic() {
        LivingEntity target = this.getTarget();
        return !this.isDeadOrDying() && target != null && target.isAlive() && this.canAttack(target);
    }

    public boolean isQueenMusicActive() {
        return this.entityData.get(QUEEN_MUSIC_ACTIVE);
    }

    @Override
    protected SoundEvent royalFlyLoopSound() {
        return AntarchySoundEvents.QUEEN_FLY_LOOP.get();
    }

    @Override
    protected BossEvent.BossBarColor bossBarColor() {
        return BossEvent.BossBarColor.PURPLE;
    }

    @Override
    protected SoundEvent royalIdleSound() {
        return AntarchySoundEvents.QUEEN_IDLE.get();
    }

    @Override
    protected SoundEvent royalHurtSound() {
        return AntarchySoundEvents.QUEEN_HURT.get();
    }

    @Override
    protected SoundEvent royalDeathSound() {
        return AntarchySoundEvents.QUEEN_DEATH.get();
    }

    @Override
    protected SoundEvent royalBiteSound() {
        return AntarchySoundEvents.QUEEN_BITE.get();
    }

    @Override
    protected SoundEvent royalBeamShootSound() {
        return AntarchySoundEvents.QUEEN_BEAM_SHOOT.get();
    }

    @Override
    protected SoundEvent royalBeamStartSound() {
        return AntarchySoundEvents.QUEEN_BEAM_START.get();
    }

    @Override
    protected SoundEvent royalBeamLoopSound() {
        return AntarchySoundEvents.QUEEN_BEAM_LOOP.get();
    }

    @Override
    protected SoundEvent royalBeamEndSound() {
        return AntarchySoundEvents.QUEEN_BEAM_END.get();
    }

    @Override
    protected BeamSettings royalBeamSettings() {
        return new BeamSettings(AntarchySettings.queenBeamRange(), AntarchySettings.queenBeamTracking(), 7.5D,
                AntarchySettings.queenBeamDurationTicks(), AntarchySettings.queenBeamTravelTicks(), AntarchySettings.queenBeamCooldownTicks(), 6.0F, 6.0F,
                (float) AntarchySettings.queenBeamDamage(), 1.0F, 3, 100.0D,
                (float) AntarchySettings.queenBeamTerrainRadius(), 4.0F, AntarchySettings.queenBeamTerrainCap(),
                1.0F, 0.08F, 15.0F, true, true);
    }

    @Override
    protected BeamTerrainMode royalBeamTerrainMode() {
        return BeamTerrainMode.DESTROY;
    }

    @Override
    protected RoyalBeamElement royalBeamElement(@Nullable RoyalHead head) {
        if (head == null) {
            return RoyalBeamElement.QUEEN_BLACK;
        }
        return switch (head.slot()) {
            case LEFT -> RoyalBeamElement.QUEEN_PURPLE;
            case CENTER -> RoyalBeamElement.QUEEN_BLACK;
            case RIGHT -> RoyalBeamElement.QUEEN_RED;
        };
    }

    @Override
    protected boolean royalBeamUsesTrackedAim() {
        return false;
    }

    public static boolean isFieldImmune(Entity entity) {
        return entity.getType().is(AntarchyTags.Entities.QUEEN_DOES_NOT_ATTACK);
    }

    AABB queenEffectBounds(double radius) {
        double centerY = this.getY() + this.getBbHeight() * 0.5D;
        return new AABB(this.getX() - radius, centerY - radius, this.getZ() - radius,
                this.getX() + radius, centerY + radius, this.getZ() + radius);
    }

    boolean withinQueenEffectRange(Entity entity, double radius) {
        double dx = entity.getX() - this.getX();
        double dz = entity.getZ() - this.getZ();
        double centerY = this.getY() + this.getBbHeight() * 0.5D;
        double entityY = entity.getY() + entity.getBbHeight() * 0.5D;
        return dx * dx + dz * dz <= radius * radius && Math.abs(entityY - centerY) <= radius;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            this.entityData.set(QUEEN_MUSIC_ACTIVE, this.shouldPlayQueenMusic());
        }
        if (this.level().isClientSide || this.isDeadOrDying() || this.isRemoved()) {
            return;
        }
        if (this.strandedDebrisSweepPending && this.level() instanceof ServerLevel sweepLevel) {
            this.strandedDebrisSweepPending = false;
            this.debrisAttacks.sweepStrandedDebris(sweepLevel);
        }
        this.frozenVolley.tickFrozenVolley();
        this.debrisAttacks.tickTrackedDebris();
        if (this.isRoyalPhaseTransitionActive()) {
            this.royalEffects.tick();
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || !this.canAttack(target)) {
            this.clearQueenAttackDirector();
            this.groundAssault.resetQueenLandingSequence();
            this.tickIdleWander();
        } else {
            this.tickQueenAttackDirector(target);
            this.groundAssault.tickQueenLandingSequence(target);
        }
        this.tickQueenAbilityTelegraphs();
        if (this.blocksRoyalAttacksForMovement()) {
            this.royalEffects.tick();
            return;
        }
        this.manticoreSummons.tickManticoreSummon();
        this.manticoreSummons.tickPendingManticoreAnimation();
        this.tickQueenAbilities();
        if (this.isQueenAbilityTelegraphActive()) {
            this.royalEffects.tick();
            return;
        }
        this.tickDreamFireballs();
        this.tickDirectedFireballVolley();
        this.royalEffects.tick();
    }

    private void tickDreamFireballs() {
        if (this.isRoyalRecoveryActive()) {
            return;
        }
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || !this.canAttack(target)) {
            return;
        }
        for (RoyalHead head : new RoyalHead[] {this.royalHead(RoyalHead.Slot.LEFT), this.royalHead(RoyalHead.Slot.CENTER), this.royalHead(RoyalHead.Slot.RIGHT)}) {
            int index = head.slot().ordinal();
            if (this.dreamFireballCooldownTicks[index] > 0) {
                this.dreamFireballCooldownTicks[index]--;
                continue;
            }
            double minimumRange = this.directedFireballVolleyTicks > 0 ? 6.0D : 12.0D;
            double maximumRange = this.directedFireballVolleyTicks > 0 ? 64.0D : 52.0D;
            if (!head.readyToAttack() || this.distanceTo(target) < minimumRange
                    || this.distanceTo(target) > maximumRange) continue;
            int cooldown = this.cooldown(180);
            RoyalHead.Slot slot = head.slot();
            LivingEntity fireballTarget = target;
            if (this.directedFireballVolleyTicks > 0) {
                LivingEntity assignedTarget = head.target(level);
                if (assignedTarget != null && this.canAttack(assignedTarget)) {
                    fireballTarget = assignedTarget;
                }
            }
            final LivingEntity committedTarget = fireballTarget;
            if (!this.beginRoyalAttack("dream_fireball_" + slot.name(), this.headLane(head), cooldown, 12, 1, 5,
                    new RoyalAttackScheduler.Action() {
                        @Override public void onStart() {
                            head.startShoot();
                            QueenEntity.this.triggerAnim(slot.controllerName(), "shoot");
                        }
                        @Override public void onActive(int elapsedTicks) {
                            Vec3 origin = QueenEntity.this.headAnchor(head);
                            Vec3 direction = committedTarget.getEyePosition().subtract(origin).normalize();
                            RoyalElementalProjectileEntity projectile = RoyalElementalProjectileEntity.create(
                                    level, QueenEntity.this, RoyalBeamElement.DREAM_FIRE, origin, direction);
                            level.addFreshEntity(projectile);
                            QueenEntity.this.playRoyalSound(AntarchySoundEvents.QUEEN_BEAM_SHOOT.get(), 0.9F);
                        }
                        @Override public void onComplete() {
                            head.stopShoot();
                        }
                    })) {
                this.dreamFireballCooldownTicks[index] = this.scaledRoyalCooldown(cooldown);
            }
        }
    }

    private void tickQueenAttackDirector(LivingEntity target) {
        if (this.queuedQueenFollowUp == QueenFollowUp.NONE) {
            return;
        }
        if (this.queuedQueenFollowUpTicks-- > 0) {
            return;
        }
        QueenFollowUp followUp = this.queuedQueenFollowUp;
        switch (followUp) {
            case FIREBALL_VOLLEY -> {
                this.clearQueuedQueenFollowUp();
                this.primeDirectedFireballVolley();
            }
            case LANDING -> {
                if (this.queenLandingStage == QueenLandingStage.AERIAL
                        && this.isRoyalFlying()) {
                    this.clearQueuedQueenFollowUp();
                    this.queenLandingCooldownTicks = 0;
                } else if (--this.queuedQueenLandingRetryTicks <= 0) {
                    this.clearQueuedQueenFollowUp();
                } else {
                    this.queuedQueenFollowUpTicks = 0;
                }
            }
            case ACCELERATION_VOLLEY -> {
                this.clearQueuedQueenFollowUp();
                this.primeDirectedFireballVolley();
                this.queueQueenFollowUp(QueenFollowUp.LANDING, ACCELERATION_LANDING_DELAY);
            }
            case NONE -> {
            }
        }
    }

    private void queueQueenFollowUp(QueenFollowUp followUp, int delayTicks) {
        this.queuedQueenFollowUp = followUp;
        this.queuedQueenFollowUpTicks = Math.max(0, delayTicks);
        this.queuedQueenLandingRetryTicks = followUp == QueenFollowUp.LANDING
                ? DIRECTED_LANDING_RETRY_TICKS : 0;
    }

    private void clearQueuedQueenFollowUp() {
        this.queuedQueenFollowUp = QueenFollowUp.NONE;
        this.queuedQueenFollowUpTicks = 0;
        this.queuedQueenLandingRetryTicks = 0;
    }

    private void clearQueenAttackDirector() {
        this.clearQueuedQueenFollowUp();
        this.directedFireballVolleyTicks = 0;
    }

    private void primeDirectedFireballVolley() {
        this.directedFireballVolleyTicks = 60;
        this.stopRoyalBeamsForDirectedAttack();
        for (RoyalHead.Slot slot : RoyalHead.Slot.values()) {
            int index = slot.ordinal();
            this.dreamFireballCooldownTicks[index] = 0;
            this.attackScheduler.resetCooldown("dream_fireball_" + slot.name());
        }
    }

    private void tickDirectedFireballVolley() {
        if (this.directedFireballVolleyTicks <= 0 || this.isRoyalRecoveryActive()) {
            return;
        }
        boolean allCommitted = true;
        for (int cooldown : this.dreamFireballCooldownTicks) {
            if (cooldown <= 0) {
                allCommitted = false;
                break;
            }
        }
        if (allCommitted || --this.directedFireballVolleyTicks <= 0) {
            this.directedFireballVolleyTicks = 0;
        }
    }

    private void tickIdleWander() {
        if (this.idleWanderCooldownTicks-- > 0) {
            return;
        }
        this.idleWanderCooldownTicks = 80 + this.random.nextInt(80);
        if (this.naturalTrailHome != null) {
            double distanceSquared = this.distanceToSqr(
                    this.naturalTrailHome.getX() + 0.5D,
                    this.naturalTrailHome.getY() + 0.5D,
                    this.naturalTrailHome.getZ() + 0.5D
            );
            if (distanceSquared > 48.0D * 48.0D) {
                this.getMoveControl().setWantedPosition(
                        this.naturalTrailHome.getX() + 0.5D,
                        this.naturalTrailHome.getY() + 0.5D,
                        this.naturalTrailHome.getZ() + 0.5D,
                        1.0D
                );
                return;
            }
            double angle = this.random.nextDouble() * Mth.TWO_PI;
            double radius = 6.0D + this.random.nextDouble() * 22.0D;
            double wx = this.naturalTrailHome.getX() + 0.5D + Math.cos(angle) * radius;
            double wz = this.naturalTrailHome.getZ() + 0.5D + Math.sin(angle) * radius;
            double wy = this.naturalTrailHome.getY() - 2.0D - this.random.nextDouble() * 7.0D;
            this.getMoveControl().setWantedPosition(wx, wy, wz, 0.7D);
            return;
        }
        BlockPos summonHome = this.summonHome();
        double originX = this.getX();
        double originZ = this.getZ();
        if (summonHome != null) {
            double dx = summonHome.getX() + 0.5D - this.getX();
            double dz = summonHome.getZ() + 0.5D - this.getZ();
            if (dx * dx + dz * dz > 32.0D * 32.0D) {
                double hx = summonHome.getX() + 0.5D;
                double hz = summonHome.getZ() + 0.5D;
                this.getMoveControl().setWantedPosition(hx, this.groundYBelow(hx, hz), hz, 1.0D);
                return;
            }
            originX = summonHome.getX() + 0.5D;
            originZ = summonHome.getZ() + 0.5D;
        }
        double angle = this.random.nextDouble() * Mth.TWO_PI;
        double radius = 6.0D + this.random.nextDouble() * 14.0D;
        double wx = originX + Math.cos(angle) * radius;
        double wz = originZ + Math.sin(angle) * radius;
        this.getMoveControl().setWantedPosition(wx, this.groundYBelow(wx, wz), wz, 0.7D);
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
        queen.setPersistenceRequired();
        queen.setNoGravity(false);
        ThoraxisUndersideManager.applyUndersideInversion(queen);
        GravityApi.setAirborneGravityDirection(queen, GravityDirection.UP, true, new GravityTransition(12));
        queen.resetFallDistance();
        return level.addFreshEntity(queen) ? queen : null;
    }

    int cooldown(int base) {
        return this.royalEffects.active("acceleration") ? Math.max(20, base / 2) : base;
    }

    private void tickQueenAbilities() {
        if (this.isRoyalRecoveryActive()) {
            return;
        }
        if (this.gravityStompCooldownTicks > 0) this.gravityStompCooldownTicks--;
        if (this.momentumLockCooldownTicks > 0) this.momentumLockCooldownTicks--;
        if (this.crushingGravityCooldownTicks > 0) this.crushingGravityCooldownTicks--;
        if (this.accelerationCooldownTicks > 0) this.accelerationCooldownTicks--;
        if (this.queenChronosphereCooldownTicks > 0) this.queenChronosphereCooldownTicks--;
        if (this.blackHoleCooldownTicks > 0) this.blackHoleCooldownTicks--;
        if (this.debrisCycloneCooldownTicks > 0) this.debrisCycloneCooldownTicks--;
        if (this.graviticUpheavalCooldownTicks > 0) this.graviticUpheavalCooldownTicks--;

        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        if (this.queuedQueenFollowUp != QueenFollowUp.NONE || this.directedFireballVolleyTicks > 0) {
            return;
        }

        Phase phase = this.phase();
        boolean accelerationBlocksMajor = this.accelerationMajorBlockTicks > 0
                && !this.pendingPhaseThreeChronosphere;
        boolean majorBusy = this.royalEffects.active("momentum_lock")
                || this.royalEffects.active("crushing_gravity")
                || accelerationBlocksMajor
                || this.royalEffects.active("gravitic_upheaval");
        String[] candidates = switch (phase) {
            case ONE -> new String[] {"gravity_stomp", "black_hole"};
            case TWO -> new String[] {"gravity_stomp", "black_hole", "momentum_lock", "crushing_gravity", "debris_cyclone", "gravitic_upheaval"};
            case THREE -> new String[] {"gravity_stomp", "black_hole", "momentum_lock", "crushing_gravity", "acceleration", "queen_chronosphere", "debris_cyclone", "gravitic_upheaval"};
        };
        String forcedAttack = this.pendingPhaseSignature == Phase.TWO ? "momentum_lock"
                : this.pendingPhaseSignature == Phase.THREE ? "acceleration"
                : phase == Phase.TWO && this.pendingPhaseTwoCrushingGravity ? "crushing_gravity"
                : phase == Phase.THREE && this.pendingPhaseThreeChronosphere ? "queen_chronosphere" : null;
        String chosen = forcedAttack != null
                && this.queenAttackReady(forcedAttack, phase, majorBusy)
                ? forcedAttack : this.attackScheduler.chooseWeighted(candidates, id -> {
                    if (!this.queenAttackReady(id, phase, majorBusy)
                            || id.equals(this.lastQueenMajorAttack)) return 0;
                    return this.queenAttackWeight(id, phase);
                }, this.random);
        if (chosen == null && this.lastQueenMajorAttack != null
                && this.queenAttackReady(this.lastQueenMajorAttack, phase, majorBusy)
                && Arrays.asList(candidates).contains(this.lastQueenMajorAttack)
                && this.queenAttackWeight(this.lastQueenMajorAttack, phase) > 0) {
            chosen = this.lastQueenMajorAttack;
        }
        if (chosen == null) {
            return;
        }
        final String selected = chosen;
        int cooldown = switch (selected) {
            case "gravity_stomp" -> GRAVITY_STOMP_COOLDOWN;
            case "black_hole" -> BLACK_HOLE_COOLDOWN;
            case "momentum_lock" -> MOMENTUM_LOCK_COOLDOWN;
            case "crushing_gravity" -> CRUSHING_GRAVITY_COOLDOWN;
            case "queen_chronosphere" -> QUEEN_CHRONOSPHERE_COOLDOWN;
            case "debris_cyclone" -> DEBRIS_CYCLONE_COOLDOWN;
            case "gravitic_upheaval" -> GRAVITIC_UPHEAVAL_COOLDOWN;
            default -> ACCELERATION_COOLDOWN;
        };
        RoyalAttackLane lane = "black_hole".equals(selected) ? RoyalAttackLane.CENTER_HEAD : RoyalAttackLane.HAZARD;
        int actionWindup = this.queenAbilityWindup(selected);
        int actionAnimationTicks = "momentum_lock".equals(selected)
                || "crushing_gravity".equals(selected) || "acceleration".equals(selected)
                || "queen_chronosphere".equals(selected) || "debris_cyclone".equals(selected)
                || "gravitic_upheaval".equals(selected) ? 55 : 25;
        int actionRecovery = this.animationRecovery(actionAnimationTicks, actionWindup, 1, 14);
        if (!this.beginRoyalAttack(selected, lane, this.cooldown(cooldown),
                actionWindup, 1, actionRecovery, new RoyalAttackScheduler.Action() {
                    @Override public void onStart() {
                        if ("momentum_lock".equals(selected)
                                || "crushing_gravity".equals(selected)
                                || "acceleration".equals(selected)
                                || "queen_chronosphere".equals(selected)
                                || "debris_cyclone".equals(selected)
                                || "gravitic_upheaval".equals(selected)) {
                            QueenEntity.this.triggerAnim("wing_action", "wing_gust");
                        } else if ("black_hole".equals(selected)) {
                            QueenEntity.this.royalHead(RoyalHead.Slot.CENTER).startShoot();
                        }
                        QueenEntity.this.startQueenAbilityTelegraph(selected, target);
                    }
                    @Override public void onWindup(int elapsedTicks, int remainingTicks) {
                        if ("gravity_stomp".equals(selected) && remainingTicks == STOMP_CLIP_LEAD_TICKS) {
                            QueenEntity.this.triggerAnim("body_action", "stomp");
                        } else if ("black_hole".equals(selected) && remainingTicks == SHOOT_CLIP_LEAD_TICKS) {
                            QueenEntity.this.triggerAnim(RoyalHead.Slot.CENTER.controllerName(), "shoot");
                        }
                    }
                    @Override public void onActive(int elapsedTicks) {
                        QueenEntity.this.finishQueenAbilityTelegraph(selected);
                        if ("momentum_lock".equals(selected) || "crushing_gravity".equals(selected)
                                || "acceleration".equals(selected)) {
                            QueenEntity.this.spawnQueenWingPressure(level);
                        }
                        QueenEntity.this.performSelectedQueenAttack(selected, cooldown, level, target);
                    }
                    @Override public void onComplete() {
                        if ("black_hole".equals(selected)) {
                            QueenEntity.this.royalHead(RoyalHead.Slot.CENTER).stopShoot();
                        }
                    }
                })) return;
        this.lastQueenMajorAttack = selected;
        if (selected.equals(forcedAttack)) {
            if ("momentum_lock".equals(selected) || "acceleration".equals(selected)) {
                this.pendingPhaseSignature = null;
            } else if ("crushing_gravity".equals(selected)) {
                this.pendingPhaseTwoCrushingGravity = false;
            } else if ("queen_chronosphere".equals(selected)) {
                this.pendingPhaseThreeChronosphere = false;
            }
        }
    }

    private void performSelectedQueenAttack(String selected, int cooldown,
                                            ServerLevel level, LivingEntity target) {
        switch (selected) {
            case "gravity_stomp" -> {
                this.gravityStompCooldownTicks = this.scaledRoyalCooldown(cooldown);
                this.performGravityStomp(level, target, false);
                this.startRoyalRecovery(18);
            }
            case "black_hole" -> {
                this.blackHoleCooldownTicks = this.scaledRoyalCooldown(cooldown);
                this.castBlackHole(level, target);
                this.startRoyalRecovery(16);
                if (this.phase() == Phase.ONE) {
                    this.queueQueenFollowUp(QueenFollowUp.FIREBALL_VOLLEY, BLACK_HOLE_FOLLOW_UP_DELAY);
                }
            }
            case "momentum_lock" -> {
                this.momentumLockCooldownTicks = this.scaledRoyalCooldown(cooldown);
                this.gravityEffects.startMomentumLock(level);
            }
            case "crushing_gravity" -> {
                this.crushingGravityCooldownTicks = this.scaledRoyalCooldown(cooldown);
                this.royalEffects.start("crushing_gravity", CRUSHING_GRAVITY_DURATION,
                        () -> {}, this.gravityEffects::tickCrushingGravity, () -> this.startRoyalRecovery(35));
                this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.6F);
                if (this.phase() == Phase.TWO) {
                    this.queueQueenFollowUp(QueenFollowUp.LANDING, CRUSHING_LANDING_DELAY);
                }
            }
            case "acceleration" -> {
                this.accelerationCooldownTicks = this.scaledRoyalCooldown(cooldown);
                this.gravityEffects.startRoyalAcceleration();
                this.queueQueenFollowUp(QueenFollowUp.ACCELERATION_VOLLEY, ACCELERATION_VOLLEY_DELAY);
            }
            case "queen_chronosphere" -> {
                this.queenChronosphereCooldownTicks = this.scaledRoyalCooldown(cooldown);
                TimeDilationFieldEntity field = TimeDilationApi.createField(level, this.position(),
                        QUEEN_CHRONOSPHERE_RADIUS, QUEEN_CHRONOSPHERE_RATE,
                        QUEEN_CHRONOSPHERE_DURATION, this.getUUID());
                field.configureOwnerAnchored(this);
                this.startRoyalRecovery(35);
            }
            case "debris_cyclone" -> {
                this.debrisCycloneCooldownTicks = this.scaledRoyalCooldown(cooldown);
                this.debrisAttacks.performDebrisCycloneLaunch(level, target);
                this.startRoyalRecovery(20);
            }
            case "gravitic_upheaval" -> {
                this.graviticUpheavalCooldownTicks = this.scaledRoyalCooldown(cooldown);
                this.debrisAttacks.startGraviticUpheaval(level);
            }
        }
    }

    void spawnQueenWingPressure(ServerLevel level) {
        GravityDirection gravity = GravityApi.getGravityDirection(this);
        for (int ring = 1; ring <= 3; ring++) {
            double radius = ring * 3.2D;
            int samples = 14 + ring * 4;
            for (int sample = 0; sample < samples; sample++) {
                double angle = Mth.TWO_PI * sample / samples;
                double localX = Math.cos(angle) * radius;
                double localZ = Math.sin(angle) * radius;
                Vec3 point = this.position().add(GravityRotationUtil.vecPlayerToWorld(
                        localX, this.getBbHeight() * 0.45D, localZ, gravity));
                Vec3 velocity = GravityRotationUtil.vecPlayerToWorld(
                        Math.cos(angle) * 0.2D, 0.025D, Math.sin(angle) * 0.2D, gravity);
                level.sendParticles(this.royalParticle(ACCEL_DUST), point.x, point.y, point.z,
                        0, velocity.x, velocity.y, velocity.z, 1.0D);
            }
        }
    }

    private boolean queenAttackReady(String id, Phase phase, boolean majorBusy) {
        if (majorBusy) {
            return false;
        }
        return switch (id) {
            case "gravity_stomp" -> this.gravityStompCooldownTicks <= 0
                    && !this.isRoyalFlying() && this.queenLandingStage == QueenLandingStage.GROUND_COMBAT;
            case "black_hole" -> this.blackHoleCooldownTicks <= 0
                    && this.royalHead(RoyalHead.Slot.CENTER).readyToAttack()
                    && !this.attackScheduler.laneBusy(RoyalAttackLane.CENTER_HEAD);
            case "momentum_lock" -> !this.royalEffects.active("momentum_lock") && this.momentumLockCooldownTicks <= 0;
            case "crushing_gravity" -> phase != Phase.ONE && !this.royalEffects.active("crushing_gravity") && this.crushingGravityCooldownTicks <= 0;
            case "acceleration" -> phase == Phase.THREE && !this.royalEffects.active("acceleration") && this.accelerationCooldownTicks <= 0;
            case "queen_chronosphere" -> phase == Phase.THREE && this.queenChronosphereCooldownTicks <= 0;
            case "debris_cyclone" -> this.debrisCycloneCooldownTicks <= 0;
            case "gravitic_upheaval" -> phase != Phase.ONE && this.graviticUpheavalCooldownTicks <= 0
                    && !this.royalEffects.active("gravitic_upheaval");
            default -> false;
        };
    }

    private int queenAttackWeight(String id, Phase phase) {
        return switch (phase) {
            case ONE -> "black_hole".equals(id) ? 6 : 3;
            case TWO -> switch (id) {
                case "crushing_gravity" -> 12;
                case "momentum_lock" -> 7;
                case "debris_cyclone" -> 5;
                case "gravitic_upheaval" -> 4;
                case "gravity_stomp" -> 3;
                case "black_hole" -> 2;
                default -> 0;
            };
            case THREE -> switch (id) {
                case "acceleration" -> 7;
                case "queen_chronosphere", "crushing_gravity" -> 10;
                case "black_hole" -> 5;
                case "debris_cyclone", "gravitic_upheaval" -> 5;
                case "gravity_stomp" -> 4;
                case "momentum_lock" -> 7;
                default -> 0;
            };
        };
    }

    void performGravityStomp(ServerLevel level, LivingEntity target, boolean triggerAnimation) {
        if (triggerAnimation) {
            this.triggerAnim("body_action", "stomp");
        }
        this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.7F);
        DamageSource source = this.damageSources().mobAttack(this);
        AABB bounds = new AABB(this.position(), this.position()).inflate(GRAVITY_STOMP_RADIUS, 12.0D, GRAVITY_STOMP_RADIUS);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, bounds, this::canDamageWithRoyalAttack)) {
            Vec3 offset = living.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            double distance = offset.length();
            if (distance > GRAVITY_STOMP_RADIUS || !this.hasLineOfSight(living)) {
                continue;
            }
            living.hurt(source, this.scaleRoyalDamage(GRAVITY_STOMP_DAMAGE * Math.max(0.25D, 1.0D - distance / GRAVITY_STOMP_RADIUS)));
            Vec3 push = (distance > 1.0E-4D ? offset.scale(1.0D / distance) : Vec3.ZERO).scale(1.3D);
            Vec3 vertical = GravityRotationUtil.vecPlayerToWorld(
                    0.0D, 0.65D, 0.0D, GravityApi.getGravityDirection(living));
            this.addGravityAwareImpulse(living, push.add(vertical));
            living.hasImpulse = true;
            living.hurtMarked = true;
        }
        level.sendParticles(this.royalParticle(ParticleTypes.EXPLOSION), this.getX(), this.getY() + 1.0D, this.getZ(),
                18, 5.0D, 0.6D, 5.0D, 0.08D);
    }

    private void castBlackHole(ServerLevel level, LivingEntity target) {
        Vec3 anchor = this.pendingBlackHoleAnchor != null
                ? this.pendingBlackHoleAnchor : this.selectBlackHoleAnchor(target);
        this.pendingBlackHoleAnchor = null;
        Vec3 mouth = this.beamAnchor(this.royalHead(RoyalHead.Slot.CENTER));
        RoyalBlackHoleEntity hole = RoyalBlackHoleEntity.createProjectile(level, mouth, anchor, this.getUUID());
        hole.setGravityInverted(GravityApi.isGravityInverted(this));
        GlimmerEchoes.markSummon(this, hole);
        level.addFreshEntity(hole);
        this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 1.0F);
        level.sendParticles(this.royalParticle(ParticleTypes.REVERSE_PORTAL), mouth.x, mouth.y, mouth.z,
                30, 0.6D, 0.6D, 0.6D, 0.25D);
    }

    private Vec3 selectBlackHoleAnchor(LivingEntity target) {
        double vertical = 2.0D + this.random.nextDouble() * 2.0D;
        if (GravityApi.isGravityInverted(this)) {
            vertical = -vertical;
        }
        return target.position().add(
                (this.random.nextDouble() - 0.5D) * 4.0D,
                vertical,
                (this.random.nextDouble() - 0.5D) * 4.0D);
    }

    private int queenAbilityWindup(String ability) {
        return switch (ability) {
            case "gravity_stomp" -> GRAVITY_STOMP_TELEGRAPH_TICKS;
            case "black_hole" -> BLACK_HOLE_TELEGRAPH_TICKS;
            case "momentum_lock" -> MOMENTUM_LOCK_TELEGRAPH_TICKS;
            case "crushing_gravity" -> CRUSHING_GRAVITY_TELEGRAPH_TICKS;
            case "acceleration" -> ACCELERATION_TELEGRAPH_TICKS;
            case "queen_chronosphere" -> 40;
            case "debris_cyclone" -> DEBRIS_CYCLONE_TELEGRAPH_TICKS;
            case "gravitic_upheaval" -> GRAVITIC_UPHEAVAL_TELEGRAPH_TICKS;
            default -> 10;
        };
    }

    private void startQueenAbilityTelegraph(String ability, LivingEntity target) {
        switch (ability) {
            case "gravity_stomp" -> {
                this.gravityStompTelegraphTicks = GRAVITY_STOMP_TELEGRAPH_TICKS;
                this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.82F);
            }
            case "black_hole" -> {
                this.pendingBlackHoleAnchor = this.selectBlackHoleAnchor(target);
                this.blackHoleTelegraphTicks = BLACK_HOLE_TELEGRAPH_TICKS;
                this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.48F);
            }
            case "momentum_lock" -> {
                this.momentumLockTelegraphTicks = MOMENTUM_LOCK_TELEGRAPH_TICKS;
                this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.58F);
            }
            case "crushing_gravity" -> {
                this.crushingGravityTelegraphTicks = CRUSHING_GRAVITY_TELEGRAPH_TICKS;
                this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.42F);
            }
            case "acceleration" -> {
                this.accelerationTelegraphTicks = ACCELERATION_TELEGRAPH_TICKS;
                this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 1.22F);
            }
            case "queen_chronosphere" -> {
                this.queenChronosphereTelegraphTicks = 40;
                this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.85F);
            }
            case "debris_cyclone" -> {
                this.debrisCycloneTelegraphTicks = DEBRIS_CYCLONE_TELEGRAPH_TICKS;
                if (this.level() instanceof ServerLevel level) {
                    this.debrisAttacks.gatherDebrisCycloneBlocks(level);
                }
                this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.9F);
            }
            case "gravitic_upheaval" -> {
                this.graviticUpheavalCenter = target.position();
                this.graviticUpheavalTelegraphTicks = GRAVITIC_UPHEAVAL_TELEGRAPH_TICKS;
                this.playRoyalSound(AntarchySoundEvents.QUEEN_ROAR.get(), 0.5F);
            }
        }
    }

    private void finishQueenAbilityTelegraph(String ability) {
        switch (ability) {
            case "gravity_stomp" -> this.gravityStompTelegraphTicks = 0;
            case "black_hole" -> this.blackHoleTelegraphTicks = 0;
            case "momentum_lock" -> this.momentumLockTelegraphTicks = 0;
            case "crushing_gravity" -> this.crushingGravityTelegraphTicks = 0;
            case "acceleration" -> this.accelerationTelegraphTicks = 0;
            case "queen_chronosphere" -> this.queenChronosphereTelegraphTicks = 0;
            case "debris_cyclone" -> this.debrisCycloneTelegraphTicks = 0;
            case "gravitic_upheaval" -> this.graviticUpheavalTelegraphTicks = 0;
        }
    }

    boolean isQueenAbilityTelegraphActive() {
        return this.gravityStompTelegraphTicks > 0 || this.blackHoleTelegraphTicks > 0
                || this.momentumLockTelegraphTicks > 0 || this.crushingGravityTelegraphTicks > 0
                || this.accelerationTelegraphTicks > 0 || this.queenChronosphereTelegraphTicks > 0
                || this.debrisCycloneTelegraphTicks > 0 || this.graviticUpheavalTelegraphTicks > 0;
    }

    private void clearQueenAbilityTelegraphs() {
        this.gravityStompTelegraphTicks = 0;
        this.blackHoleTelegraphTicks = 0;
        this.momentumLockTelegraphTicks = 0;
        this.crushingGravityTelegraphTicks = 0;
        this.accelerationTelegraphTicks = 0;
        this.queenChronosphereTelegraphTicks = 0;
        this.debrisCycloneTelegraphTicks = 0;
        this.graviticUpheavalTelegraphTicks = 0;
        this.pendingBlackHoleAnchor = null;
        this.debrisAttacks.discardDebrisCycloneBlocks();
    }

    private void tickQueenAbilityTelegraphs() {
        if (!this.isQueenAbilityTelegraphActive() || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.tickGravityStompTelegraph(level);
        this.tickBlackHoleTelegraph(level);
        this.tickMomentumLockTelegraph(level);
        this.tickCrushingGravityTelegraph(level);
        this.tickAccelerationTelegraph(level);
        this.tickQueenChronosphereTelegraph(level);
        this.debrisAttacks.tickDebrisCycloneTelegraph(level);
        this.debrisAttacks.tickGraviticUpheavalTelegraph(level);
    }

    private void tickGravityStompTelegraph(ServerLevel level) {
        if (this.gravityStompTelegraphTicks <= 0) {
            return;
        }
        int elapsed = GRAVITY_STOMP_TELEGRAPH_TICKS - this.gravityStompTelegraphTicks;
        if (this.tickCount % 2 == 0) {
            double radius = Mth.lerp(elapsed / (double) GRAVITY_STOMP_TELEGRAPH_TICKS, 3.0D, GRAVITY_STOMP_RADIUS);
            Vec3 surfaceCenter = this.position().add(GravityRotationUtil.vecPlayerToWorld(
                    0.0D, 0.2D, 0.0D, GravityApi.getGravityDirection(this)));
            this.telegraphEffects.spawnQueenTelegraphSpokes(level, surfaceCenter, radius);
        }
        this.telegraphEffects.playQueenTelegraphBeat(level, this.gravityStompTelegraphTicks,
                GRAVITY_STOMP_TELEGRAPH_TICKS, 0.72F);
        this.gravityStompTelegraphTicks--;
    }

    private void tickBlackHoleTelegraph(ServerLevel level) {
        if (this.blackHoleTelegraphTicks <= 0 || this.pendingBlackHoleAnchor == null) {
            return;
        }
        int elapsed = BLACK_HOLE_TELEGRAPH_TICKS - this.blackHoleTelegraphTicks;
        double progress = elapsed / (double) BLACK_HOLE_TELEGRAPH_TICKS;
        double fieldRadius = Math.max(4.0D, AntarchySettings.queenBlackHoleRadius());
        if (this.tickCount % 2 == 0) {
            this.telegraphEffects.spawnQueenTelegraphRing(level, this.pendingBlackHoleAnchor, fieldRadius, 40, ParticleTypes.WITCH);
            this.telegraphEffects.spawnBlackHoleFunnel(level, this.pendingBlackHoleAnchor, fieldRadius, progress);
            level.sendParticles(this.royalParticle(AntarchyObjects.LUCID_BOLT_IMPACT_LARGE.get()),
                    this.pendingBlackHoleAnchor.x, this.pendingBlackHoleAnchor.y, this.pendingBlackHoleAnchor.z,
                    2, 0.12D, 0.12D, 0.12D, 0.01D);
        }
        this.telegraphEffects.playQueenTelegraphBeat(level, this.blackHoleTelegraphTicks,
                BLACK_HOLE_TELEGRAPH_TICKS, 0.48F);
        this.blackHoleTelegraphTicks--;
    }

    private void tickMomentumLockTelegraph(ServerLevel level) {
        if (this.momentumLockTelegraphTicks <= 0) {
            return;
        }
        int elapsed = MOMENTUM_LOCK_TELEGRAPH_TICKS - this.momentumLockTelegraphTicks;
        if (this.tickCount % 2 == 0) {
            this.telegraphEffects.spawnMomentumLockCage(level, elapsed / (double) MOMENTUM_LOCK_TELEGRAPH_TICKS);
        }
        if (this.momentumLockTelegraphTicks <= 14) {
            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class,
                    this.queenEffectBounds(MOMENTUM_LOCK_RADIUS),
                    living -> this.canDamageWithRoyalAttack(living)
                            && this.withinQueenEffectRange(living, MOMENTUM_LOCK_RADIUS))) {
                this.telegraphEffects.spawnMomentumTargetCage(level, living);
                if (this.momentumLockTelegraphTicks == 12) {
                    NightmareBiteEntity.spawnTelegraphAt(level, living, true);
                }
            }
        }
        if (this.momentumLockTelegraphTicks == 40 || this.momentumLockTelegraphTicks == 20
                || this.momentumLockTelegraphTicks == 10 || this.momentumLockTelegraphTicks == 4) {
            float pitch = 0.65F + elapsed / (float) MOMENTUM_LOCK_TELEGRAPH_TICKS;
            level.playSound(null, this.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                    SoundSource.HOSTILE, 2.0F, pitch);
        }
        this.momentumLockTelegraphTicks--;
    }

    private void tickCrushingGravityTelegraph(ServerLevel level) {
        if (this.crushingGravityTelegraphTicks <= 0) {
            return;
        }
        int elapsed = CRUSHING_GRAVITY_TELEGRAPH_TICKS - this.crushingGravityTelegraphTicks;
        double progress = elapsed / (double) CRUSHING_GRAVITY_TELEGRAPH_TICKS;
        if (this.tickCount % 2 == 0) {
            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class,
                    this.queenEffectBounds(CRUSHING_GRAVITY_RADIUS),
                    living -> this.canDamageWithRoyalAttack(living)
                            && this.withinQueenEffectRange(living, CRUSHING_GRAVITY_RADIUS))) {
                double downSign = GravityApi.isGravityInverted(living) ? 1.0D : -1.0D;
                this.spawnCrushingGravityArrow(level, living, downSign, progress);
            }
        }
        if (elapsed % 7 == 0) {
            level.playSound(null, this.blockPosition(), SoundEvents.BEACON_AMBIENT,
                    SoundSource.HOSTILE, 1.8F, 0.55F + (float) progress * 0.35F);
        }
        this.crushingGravityTelegraphTicks--;
    }

    private void tickAccelerationTelegraph(ServerLevel level) {
        if (this.accelerationTelegraphTicks <= 0) {
            return;
        }
        int elapsed = ACCELERATION_TELEGRAPH_TICKS - this.accelerationTelegraphTicks;
        double progress = elapsed / (double) ACCELERATION_TELEGRAPH_TICKS;
        this.telegraphEffects.spawnAccelerationHelix(level, progress);
        this.telegraphEffects.playQueenTelegraphBeat(level, this.accelerationTelegraphTicks,
                ACCELERATION_TELEGRAPH_TICKS, 1.0F);
        this.accelerationTelegraphTicks--;
    }

    private void tickQueenChronosphereTelegraph(ServerLevel level) {
        if (this.queenChronosphereTelegraphTicks <= 0) {
            return;
        }
        int elapsed = 40 - this.queenChronosphereTelegraphTicks;
        Vec3 center = this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        if (this.tickCount % 2 == 0) {
            double radius = Mth.lerp(elapsed / 40.0D, 3.0D, QUEEN_CHRONOSPHERE_RADIUS);
            this.telegraphEffects.spawnQueenTelegraphRing(level, center, radius, 96, ParticleTypes.REVERSE_PORTAL);
        }
        this.telegraphEffects.playQueenTelegraphBeat(level, this.queenChronosphereTelegraphTicks, 40, 0.5F);
        this.queenChronosphereTelegraphTicks--;
    }

    void spawnCrushingGravityArrow(ServerLevel level, LivingEntity living,
                                            double downSign, double progress) {
        double centerY = living.getY(0.5D);
        double shaftStartY = centerY - downSign * Mth.lerp(progress, 7.0D, 4.5D);
        for (int segment = 0; segment < 6; segment++) {
            level.sendParticles(this.royalParticle(ParticleTypes.REVERSE_PORTAL), living.getX(),
                    shaftStartY + downSign * segment * 0.75D, living.getZ(),
                    1, 0.04D, 0.02D, 0.04D, 0.0D);
        }
        double tipY = shaftStartY + downSign * 4.5D;
        double headY = tipY - downSign * 0.85D;
        level.sendParticles(this.royalParticle(ParticleTypes.WITCH), living.getX() + 0.7D, headY, living.getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(this.royalParticle(ParticleTypes.WITCH), living.getX() - 0.7D, headY, living.getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(this.royalParticle(ParticleTypes.WITCH), living.getX(), headY, living.getZ() + 0.7D,
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(this.royalParticle(ParticleTypes.WITCH), living.getX(), headY, living.getZ() - 0.7D,
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(this.royalParticle(AntarchyObjects.LUCID_BOLT_IMPACT_SMALL.get()),
                living.getX(), tipY, living.getZ(), 1, 0.05D, 0.05D, 0.05D, 0.0D);
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide && this.level() instanceof ServerLevel level) {
            DimensionalTearEntity.discardQueenOwnedTears(level, this.getUUID());
            RoyalBlackHoleEntity.discardOwnedBy(level, this.getUUID(), this.getBoundingBox().inflate(128.0D));
            ManticoreEntity.discardSummonedBy(level, this.getUUID());
        }
        this.frozenVolley.discardFrozenVolley();
        this.debrisAttacks.releaseQueenDebris();
        this.royalEffects.clear();
        this.frozenVelocities.clear();
        this.frozenPositions.clear();
        QueenGravityEffects.removeAccelModifier(this.getAttribute(Attributes.MOVEMENT_SPEED), ACCEL_SPEED_ID);
        QueenGravityEffects.removeAccelModifier(this.getAttribute(Attributes.FLYING_SPEED), ACCEL_FLY_ID);
        super.die(damageSource);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(SUMMON_COOLDOWN_KEY, this.manticoreSummonCooldownTicks);
        tag.putInt("GravityStompCooldownTicks", this.gravityStompCooldownTicks);
        tag.putInt("MomentumLockCooldownTicks", this.momentumLockCooldownTicks);
        tag.putInt("CrushingGravityCooldownTicks", this.crushingGravityCooldownTicks);
        tag.putInt("AccelerationCooldownTicks", this.accelerationCooldownTicks);
        tag.putInt("QueenChronosphereCooldownTicks", this.queenChronosphereCooldownTicks);
        tag.putInt("BlackHoleCooldownTicks", this.blackHoleCooldownTicks);
        tag.putInt("DebrisCycloneCooldownTicks", this.debrisCycloneCooldownTicks);
        tag.putInt("GraviticUpheavalCooldownTicks", this.graviticUpheavalCooldownTicks);
        tag.putInt("QueenLandingCooldownTicks", this.queenLandingCooldownTicks);
        tag.putBoolean("PendingPhaseTwoCrushingGravity", this.pendingPhaseTwoCrushingGravity);
        tag.putBoolean("PendingPhaseThreeChronosphere", this.pendingPhaseThreeChronosphere);
        tag.putString("QueuedQueenFollowUp", this.queuedQueenFollowUp.name());
        tag.putInt("QueuedQueenFollowUpTicks", this.queuedQueenFollowUpTicks);
        tag.putInt("QueuedQueenLandingRetryTicks", this.queuedQueenLandingRetryTicks);
        tag.putInt("DirectedFireballVolleyTicks", this.directedFireballVolleyTicks);
        if (this.lastQueenMajorAttack != null) {
            tag.putString("LastQueenMajorAttack", this.lastQueenMajorAttack);
        }
        if (this.naturalTrailHome != null) {
            tag.putLong("NaturalTrailSiteId", this.naturalTrailSiteId);
            tag.putLong("NaturalTrailHome", this.naturalTrailHome.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.strandedDebrisSweepPending = true;
        this.manticoreSummonCooldownTicks = Math.max(0, tag.getInt(SUMMON_COOLDOWN_KEY));
        this.gravityStompCooldownTicks = Math.max(0, tag.getInt("GravityStompCooldownTicks"));
        this.momentumLockCooldownTicks = Math.max(0, tag.getInt("MomentumLockCooldownTicks"));
        this.crushingGravityCooldownTicks = Math.max(0, tag.getInt("CrushingGravityCooldownTicks"));
        this.accelerationCooldownTicks = Math.max(0, tag.getInt("AccelerationCooldownTicks"));
        this.queenChronosphereCooldownTicks = Math.max(0, tag.getInt("QueenChronosphereCooldownTicks"));
        this.blackHoleCooldownTicks = Math.max(0, tag.getInt("BlackHoleCooldownTicks"));
        this.debrisCycloneCooldownTicks = Math.max(0, tag.getInt("DebrisCycloneCooldownTicks"));
        this.graviticUpheavalCooldownTicks = Math.max(0, tag.getInt("GraviticUpheavalCooldownTicks"));
        this.queenLandingCooldownTicks = tag.contains("QueenLandingCooldownTicks")
                ? Math.max(0, tag.getInt("QueenLandingCooldownTicks")) : 200;
        this.pendingPhaseTwoCrushingGravity = tag.getBoolean("PendingPhaseTwoCrushingGravity");
        this.pendingPhaseThreeChronosphere = tag.getBoolean("PendingPhaseThreeChronosphere");
        if (tag.contains("QueuedQueenFollowUp")) {
            try {
                this.queuedQueenFollowUp = QueenFollowUp.valueOf(tag.getString("QueuedQueenFollowUp"));
            } catch (IllegalArgumentException ignored) {
                this.queuedQueenFollowUp = QueenFollowUp.NONE;
            }
        }
        this.queuedQueenFollowUpTicks = Math.max(0, tag.getInt("QueuedQueenFollowUpTicks"));
        this.queuedQueenLandingRetryTicks = Math.max(0, tag.getInt("QueuedQueenLandingRetryTicks"));
        if (this.queuedQueenFollowUp == QueenFollowUp.LANDING && this.queuedQueenLandingRetryTicks == 0) {
            this.queuedQueenLandingRetryTicks = DIRECTED_LANDING_RETRY_TICKS;
        }
        this.directedFireballVolleyTicks = Math.max(0, tag.getInt("DirectedFireballVolleyTicks"));
        this.lastQueenMajorAttack = tag.contains("LastQueenMajorAttack")
                ? tag.getString("LastQueenMajorAttack") : null;
        if (tag.contains("NaturalTrailHome")) {
            this.naturalTrailSiteId = tag.getLong("NaturalTrailSiteId");
            this.naturalTrailHome = BlockPos.of(tag.getLong("NaturalTrailHome"));
        }
    }
}
