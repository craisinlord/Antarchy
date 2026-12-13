package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackLane;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import com.craisinlord.antarchy.content.entity.royal.beam.RoyalBeamElement;
import com.craisinlord.antarchy.content.entity.royal.decree.CloseQuartersDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.ComeNoCloserDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.DoNotFleeDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.FightMeCowardDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.HandsOffTheCrownDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.KneelDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.NoRespiteDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.RoyalDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.ShowNoMercyDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.SkyIsMineDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.StandYourGroundDecree;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerSite;
import com.craisinlord.antarchy.content.worldgen.elythia.KingsTreeGridFeature;
import com.craisinlord.anthology.beam.BeamSettings;
import com.craisinlord.anthology.beam.BeamTerrainMode;
import com.mojang.serialization.Codec;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class KingEntity extends RoyalBossEntity {
    static final DustParticleOptions KING_GOLD_DUST =
            new DustParticleOptions(ARGB.colorFromFloat(1.0F, 1.0F, 0.72F, 0.12F), 1.25F);
    static final DustParticleOptions KING_WHITE_DUST =
            new DustParticleOptions(ARGB.colorFromFloat(1.0F, 1.0F, 1.0F, 1.0F), 1.35F);
    public enum Behavior {
        AIRBORNE, SPRINTING, RETREATING, HUGGING, RANGED, KEEPING_FAR
    }

    private static final int STOMP_ANIMATION_IMPACT_TICKS = 16;
    private static final double STOMP_TRIGGER_DISTANCE = 12.0D;
    private static final int WING_GUST_WINDUP_TICKS = 14;
    static final double WING_GUST_RADIUS = 22.0D;
    private static final int CHAIN_LIGHTNING_INTERVAL = 12;
    private static final int BEHAVIOR_SCORE_CAP = 12;
    private static final double KING_DAMAGE_MULTIPLIER = 1.5D;
    private static final double KING_FOLLOW_RANGE = 216.0D;
    private static final double KING_MELEE_ATTACKER_REACH = 12.0D;
    private static final int COME_NO_CLOSER_PARTICLE_INTERVAL = 4;
    private static final int COME_NO_CLOSER_PARTICLE_COUNT = 40;
    private static final int CLOSE_QUARTERS_APPROACH_TICKS = 160;
    private static final int CLOSE_QUARTERS_WARNED_APPROACH_TICKS = 60;
    private static final int CLOSE_QUARTERS_EXIT_GRACE_TICKS = 40;
    private static final int PROJECTILE_PRESSURE_MAX = 60;
    private static final int PROJECTILE_PRESSURE_PER_HIT = 10;
    static final int LANDING_RETRY_TICKS = 40;
    private static final Predicate<BlockState> LEAVES_STATE =
            state -> state.is(BlockTags.LEAVES);
    private static final double TREE_PATROL_MIN_OFFSET = 24.0D;
    private static final double TREE_PATROL_MAX_OFFSET = 304.0D;
    @Nullable
    private Vec3 patrolCenter;
    @Nullable
    Vec3 treePatrolCenter;
    @Nullable
    Vec3 treePatrolWaypoint;
    double treePatrolMinimumY;
    double treePatrolMaximumY;
    double treePatrolAngle;
    boolean treePatrolBound;
    private int patrolCooldownTicks;
    @Nullable
    Vec3 treePatrolProgressPosition;
    int treePatrolProgressTicks;
    int treePatrolFailures;
    int treePatrolSearchCooldown;
    int decreeCooldownTicks;
    int activeDecreeTicks;
    int decreeAnnouncementTicks;
    int decreeResponseGraceTicks;
    private int stompCooldownTicks;
    private int wingGustCooldownTicks;
    int fireballCooldownTicks = 80;
    int iceballCooldownTicks = 120;
    int iceSpikeCooldownTicks = 160;
    int royalChargeOpeningDelayTicks = 35;
    boolean royalChargeActive;
    Vec3 royalChargeDirection = Vec3.ZERO;
    final Set<UUID> royalChargeHitTargets = new HashSet<>();
    boolean decreeRetreatPressure;
    final Set<UUID> closeQuartersEntered = new HashSet<>();
    final Map<UUID, Integer> closeQuartersOutsideTicks = new HashMap<>();
    final Set<UUID> decreeRecipients = new HashSet<>();
    final Set<UUID> decreeViolators = new HashSet<>();
    final Set<UUID> decreeObedient = new HashSet<>();
    final Map<UUID, Long> closeQuartersDeadlines = new HashMap<>();
    long decreeInForceGameTime;
    final ArrayDeque<UUID> pendingJudgmentTargets = new ArrayDeque<>();
    final List<RoyalDecree> decrees = List.of(
            new SkyIsMineDecree(), new DoNotFleeDecree(), new KneelDecree(), new CloseQuartersDecree(),
            new ComeNoCloserDecree(), new FightMeCowardDecree(), new NoRespiteDecree(),
            new StandYourGroundDecree(), new HandsOffTheCrownDecree(), new ShowNoMercyDecree());
    int projectilePressure;
    int groundAssaultCooldownTicks = 400;
    KingLandingStage kingLandingStage = KingLandingStage.AERIAL;
    @Nullable
    Vec3 kingCombatWaypoint;
    int kingStrafeDirection = 1;
    int kingLandingRetryTicks;
    int kingLandingSearchFailedTicks;
    private long sealUntil;
    private final Map<UUID, Long> judgmentCooldowns = new HashMap<>();
    final Map<UUID, Long> lastPlayerDamageTime = new HashMap<>();
    final Map<UUID, Integer> iceBuildup = new HashMap<>();
    private final EnumMap<Behavior, Integer> behaviorScores = new EnumMap<>(Behavior.class);
    @Nullable
    RoyalDecree activeDecree;
    private final KingPunishments punishments = new KingPunishments(this);
    final KingDecrees royalDecrees = new KingDecrees(this);
    final KingTreePatrol treePatrol = new KingTreePatrol(this);
    private final KingCombatMovement combatMovement = new KingCombatMovement(this);
    private final KingRoyalCharge royalCharge = new KingRoyalCharge(this);
    private final KingElementalAttacks elementalAttacks = new KingElementalAttacks(this);
    final KingBodyAttacks bodyAttacks = new KingBodyAttacks(this);
    static final Set<KingEntity> NO_RESPITE_KINGS = Collections.newSetFromMap(new WeakHashMap<>());

    enum KingLandingStage {
        AERIAL,
        TELEGRAPH,
        DESCENT,
        IMPACT,
        GROUND_COMBAT,
        TAKEOFF
    }

    public KingEntity(EntityType<? extends KingEntity> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseAttributes(AntarchySettings.kingHealth(),
                        AntarchySettings.kingAttackDamage() * KING_DAMAGE_MULTIPLIER, AntarchySettings.kingArmor())
                .add(Attributes.FOLLOW_RANGE, KING_FOLLOW_RANGE);
    }

    @Override
    public float scaleRoyalDamage(double damage) {
        return super.scaleRoyalDamage(damage) * (float) KING_DAMAGE_MULTIPLIER;
    }

    @Override
    protected double glimmerHealthMultiplier() {
        return AntarchySettings.glimmerKingHealthMultiplier();
    }

    @Override
    protected double glimmerDamageMultiplier() {
        return AntarchySettings.glimmerKingDamageMultiplier();
    }

    @Override
    protected double glimmerCooldownMultiplier() {
        return AntarchySettings.glimmerKingCooldownMultiplier();
    }

    @Override
    public void onGlimmerSummoned(ServerLevel level, GlimmerSite.Match site, ServerPlayer summoner) {
        if (!site.is(GlimmerSite.KINGS_TREE)) {
            return;
        }
        BlockPos anchor = site.anchor();
        int baseY = KingsTreeGridFeature.treeBaseY(level, anchor.getX(), anchor.getZ());
        Vec3 center = new Vec3(anchor.getX() + 0.5D, 0.0D, anchor.getZ() + 0.5D);
        double angle = Math.atan2(this.getZ() - center.z, this.getX() - center.x);
        this.setTreePatrolHome(center, baseY + TREE_PATROL_MIN_OFFSET, baseY + TREE_PATROL_MAX_OFFSET,
                Double.isFinite(angle) ? angle : 0.0D);
    }

    @Override
    protected void onGlimmerFade() {
        super.onGlimmerFade();
        if (this.activeDecree != null) {
            this.royalDecrees.endDecree(null);
        }
        this.pendingJudgmentTargets.clear();
        this.punishments.clearExile();
        this.punishments.clearTithe();
        this.punishments.clearTargetShot();
        this.punishments.clearSeal();
    }

    @Override
    protected int maxConcurrentHeadAttacks(Phase phase) {
        return phase.maxConcurrentHeadAttacks();
    }

    @Override
    protected boolean blocksRoyalAttacksForMovement() {
        return this.royalChargeActive
                || this.kingLandingStage == KingLandingStage.TELEGRAPH
                || this.kingLandingStage == KingLandingStage.DESCENT
                || this.kingLandingStage == KingLandingStage.IMPACT
                || this.kingLandingStage == KingLandingStage.TAKEOFF;
    }

    @Override
    protected boolean blocksRoyalBeamScheduling() {
        return this.royalChargeActive;
    }

    @Override
    protected SoundEvent royalWingBuffetSound() {
        return AntarchySoundEvents.KING_WING_FLAP.get();
    }

    @Override
    protected boolean royalShouldFaceTarget(LivingEntity target) {
        return !this.royalChargeActive;
    }

    @Override
    protected void onRoyalStuck(LivingEntity target) {
        switch (this.kingLandingStage) {
            case GROUND_COMBAT -> this.combatMovement.beginKingTakeoff(target);
            case TELEGRAPH, DESCENT -> {
                this.combatMovement.resetKingCombatMovement();
                this.kingLandingRetryTicks = LANDING_RETRY_TICKS;
                this.groundAssaultCooldownTicks = Math.max(this.groundAssaultCooldownTicks, 160);
                this.setRoyalFlying(true);
            }
            case AERIAL -> {
                this.kingCombatWaypoint = null;
                this.kingStrafeDirection *= -1;
            }
            default -> {
            }
        }
    }

    @Override
    protected void onRoyalPhaseTransitionStarted(Phase previousPhase, Phase nextPhase) {
        this.attackScheduler.cancel(RoyalAttackLane.MOVEMENT);
        this.royalChargeActive = false;
        this.royalChargeDirection = Vec3.ZERO;
        this.royalChargeHitTargets.clear();
        if (this.activeDecree != null) {
            this.royalDecrees.endDecree(null);
        }
        this.pendingJudgmentTargets.clear();
        this.combatMovement.resetKingCombatMovement();
        this.setRoyalFlying(true);
        this.setDeltaMovement(this.getDeltaMovement().add(0.0D, 0.25D, 0.0D));
        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().scale(0.35D));
        this.playRoyalSound(AntarchySoundEvents.KING_ROAR.get(), nextPhase == Phase.THREE ? 0.72F : 0.88F);
        if (this.level() instanceof ServerLevel level) {
            Component title = Component.translatable(nextPhase == Phase.TWO
                            ? "boss.antarchy.king.phase_two" : "boss.antarchy.king.phase_three")
                    .withStyle(style -> style.withColor(nextPhase == Phase.TWO
                            ? ChatFormatting.GOLD : ChatFormatting.YELLOW).withBold(true));
            for (ServerPlayer player : this.royalEncounterPlayers(level)) {
                player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 45, 10));
                player.connection.send(new ClientboundSetTitleTextPacket(title));
            }
        }
    }

    @Override
    protected void tickRoyalPhaseTransition(Phase nextPhase, int elapsedTicks, int remainingTicks) {
        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().scale(0.7D));
        if (this.level() instanceof ServerLevel level && elapsedTicks % 3 == 0) {
            level.sendParticles(this.royalParticle(nextPhase == Phase.THREE ? KING_GOLD_DUST : ParticleTypes.ELECTRIC_SPARK),
                    this.getX(), this.getY() + this.getBbHeight() * 0.55D, this.getZ(),
                    18, this.getBbWidth() * 0.25D, this.getBbHeight() * 0.25D,
                    this.getBbWidth() * 0.25D, 0.08D);
        }
    }

    @Override
    protected void onRoyalPhaseTransitionCompleted(Phase nextPhase) {
        this.decreeCooldownTicks = 0;
        this.groundAssaultCooldownTicks = nextPhase == Phase.THREE ? 0 : Math.min(this.groundAssaultCooldownTicks, 100);
        if (nextPhase == Phase.THREE) {
            this.fireballCooldownTicks = 0;
            this.iceballCooldownTicks = 0;
            this.iceSpikeCooldownTicks = 0;
        }
    }

    @Override
    protected boolean managesOwnCombatLocomotion() {
        return true;
    }

    public void setTreePatrolHome(Vec3 center, double minimumY, double maximumY, double angle) {
        this.treePatrolCenter = center;
        this.treePatrolMinimumY = minimumY;
        this.treePatrolMaximumY = maximumY;
        this.treePatrolAngle = angle;
        this.treePatrolWaypoint = null;
        this.treePatrolProgressPosition = null;
        this.treePatrolProgressTicks = 0;
        this.treePatrolFailures = 0;
        this.treePatrolSearchCooldown = 0;
        this.treePatrolBound = true;
    }

    public boolean isTreePatrolFor(Vec3 center) {
        return this.treePatrolBound && this.treePatrolCenter != null
                && this.treePatrolCenter.distanceToSqr(center) < 1.0D;
    }

    @Override
    protected boolean shouldClearObstruction() {
        return this.getTarget() != null;
    }

    @Override
    protected String geoName() {
        return "king";
    }

    @Override
    protected boolean isFlyingBoss() {
        return true;
    }

    @Override
    protected BossEvent.BossBarColor bossBarColor() {
        return BossEvent.BossBarColor.YELLOW;
    }

    @Override
    protected SoundEvent royalIdleSound() {
        return AntarchySoundEvents.KING_IDLE.get();
    }

    @Override
    protected SoundEvent royalHurtSound() {
        return AntarchySoundEvents.KING_HURT.get();
    }

    @Override
    protected SoundEvent royalDeathSound() {
        return AntarchySoundEvents.KING_DEATH.get();
    }

    @Override
    protected SoundEvent royalFlyLoopSound() {
        return AntarchySoundEvents.KING_FLY_LOOP.get();
    }

    @Override
    protected SoundEvent royalBiteSound() {
        return AntarchySoundEvents.KING_BITE.get();
    }

    @Override
    protected SoundEvent royalBeamShootSound() {
        return AntarchySoundEvents.KING_BEAM_SHOOT.get();
    }

    @Override
    protected SoundEvent royalBeamStartSound() {
        return AntarchySoundEvents.KING_BEAM_SHOOT.get();
    }

    @Override
    protected SoundEvent royalBeamStartSound(RoyalHead head) {
        return head.slot() == RoyalHead.Slot.LEFT
                ? AntarchySoundEvents.KING_FIREBALL_SHOOT.get()
                : AntarchySoundEvents.KING_BEAM_SHOOT.get();
    }

    @Override
    protected float royalBeamStartSoundVolume(RoyalHead head) {
        return head.slot() == RoyalHead.Slot.LEFT
                ? 0.18F : (float) AntarchySettings.royalBossSoundVolume();
    }

    @Override
    protected SoundEvent royalBeamLoopSound() {
        return AntarchySoundEvents.KING_BEAM_SHOOT.get();
    }

    @Override
    protected SoundEvent royalBeamEndSound() {
        return AntarchySoundEvents.KING_BEAM_SHOOT.get();
    }

    @Override
    protected BeamSettings royalBeamSettings() {
        return new BeamSettings(AntarchySettings.kingBeamRange(), AntarchySettings.kingBeamTracking(), 7.5D,
                AntarchySettings.kingBeamDurationTicks(), AntarchySettings.kingBeamTravelTicks(), AntarchySettings.kingBeamCooldownTicks(), 6.0F, 6.0F,
                (float) AntarchySettings.kingBeamDamage(), 1.0F, 3, 100.0D,
                (float) AntarchySettings.kingBeamTerrainRadius(), 4.0F, AntarchySettings.kingBeamTerrainCap(),
                1.0F, 0.08F, 15.0F, true, true);
    }

    @Override
    protected BeamTerrainMode royalBeamTerrainMode() {
        return BeamTerrainMode.BUILD_ICE;
    }

    @Override
    protected double royalBeamMinimumRange() {
        return Math.min(AntarchySettings.kingBeamMinimumRange(), 28.0D);
    }

    @Override
    protected boolean royalBeamUsesTrackedAim() {
        return false;
    }

    @Override
    protected BeamTerrainMode royalBeamTerrainMode(@Nullable RoyalHead head) {
        return head != null && head.slot() == RoyalHead.Slot.RIGHT ? BeamTerrainMode.BUILD_ICE : BeamTerrainMode.NONE;
    }

    @Override
    protected RoyalBeamElement royalBeamElement(@Nullable RoyalHead head) {
        if (head == null) {
            return RoyalBeamElement.GENERIC;
        }
        return switch (head.slot()) {
            case LEFT -> RoyalBeamElement.FIRE;
            case CENTER -> RoyalBeamElement.LIGHTNING;
            case RIGHT -> RoyalBeamElement.ICE;
        };
    }

    @Override
    protected void tickRoyalBeamEffects(RoyalHead head, Vec3 start, Vec3 end) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        var particle = switch (head.slot()) {
            case LEFT -> null;
            case CENTER -> ParticleTypes.ELECTRIC_SPARK;
            case RIGHT -> ParticleTypes.SNOWFLAKE;
        };
        Vec3 direction = end.subtract(start);
        double distance = direction.length();
        if (particle != null && distance > 0.001D) {
            direction = direction.scale(1.0D / distance);
            for (double walked = 0.0D; walked <= distance; walked += 2.5D) {
                Vec3 point = start.add(direction.scale(walked));
                level.sendParticles(this.royalParticle(particle), point.x, point.y, point.z, 2, 0.12D, 0.12D, 0.12D, 0.01D);
            }
        }
        LivingEntity target = head.target(this.level());
        switch (head.slot()) {
            case LEFT -> {
                if (target != null && target.isAlive()) {
                    target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 40));
                }
            }
            case CENTER -> {
                if (this.tickCount % CHAIN_LIGHTNING_INTERVAL == 0) {
                    this.elementalAttacks.chainLightning(level, end);
                }
            }
            case RIGHT -> {
                if (target != null && target.isAlive()) {
                    this.elementalAttacks.applyIceFreezePressure(target);
                }
            }
        }
    }

    @Override
    public boolean canDamageWithRoyalAttack(LivingEntity target) {
        if (target instanceof QueenEntity) {
            return target.isAlive() && !this.isAlliedTo(target);
        }
        return super.canDamageWithRoyalAttack(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || this.isRemoved()) {
            return;
        }
        if (!this.isDeadOrDying()) {
            this.treePatrol.tickRoyalBoundary((ServerLevel) this.level());
        }
        if (this.tickCount % 10 == 0 && this.isRoyalFlying() && this.getDeltaMovement().horizontalDistanceSqr() > 0.01D) {
            this.clearLeavesAhead((ServerLevel) this.level());
        }
        this.tickComeNoCloserIndicator();
        this.punishments.tickRoyalPunishment();
        this.punishments.tickPendingExileAnimation();
        long gameTime = this.level().getGameTime();
        if (!this.judgmentCooldowns.isEmpty()) {
            this.judgmentCooldowns.entrySet().removeIf(entry -> entry.getValue() <= gameTime);
        }
        if (!this.lastPlayerDamageTime.isEmpty()) {
            this.lastPlayerDamageTime.entrySet().removeIf(entry -> gameTime - entry.getValue() > 600L);
        }
        if (!this.iceBuildup.isEmpty()) {
            ServerLevel serverLevel = (ServerLevel) this.level();
            this.iceBuildup.entrySet().removeIf(entry -> serverLevel.getEntity(entry.getKey()) == null);
            if (this.iceBuildup.size() > 16) this.iceBuildup.clear();
        }
        if (this.tickCount % 10 == 0 && this.projectilePressure > 0) {
            this.projectilePressure--;
        }
        if (this.tickCount % 40 == 0) {
            this.bumpBehavior(Behavior.RANGED, -1);
        }
        if (this.tickCount % 20 == 0 && this.getArrowCount() > 6) {
            this.setArrowCount(6);
        }
        if (this.royalChargeOpeningDelayTicks > 0) {
            this.royalChargeOpeningDelayTicks--;
        }
        if (this.kingLandingRetryTicks > 0) {
            this.kingLandingRetryTicks--;
        }
        if (this.kingLandingSearchFailedTicks > 0) {
            this.kingLandingSearchFailedTicks--;
        }
        if (!this.isDeadOrDying()) {
            if (this.fireballCooldownTicks > 0) this.fireballCooldownTicks--;
            if (this.iceballCooldownTicks > 0) this.iceballCooldownTicks--;
            if (this.iceSpikeCooldownTicks > 0) this.iceSpikeCooldownTicks--;
        }
        if (this.isRoyalPhaseTransitionActive()) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive() && !this.isDeadOrDying() && this.level() instanceof ServerLevel level) {
            this.trackBehavior(target);
            this.royalDecrees.tickPendingJudgments(level);
            this.royalDecrees.tickDecree(level, target);
            this.combatMovement.tickKingCombatMovement(target);
            if (!this.blocksRoyalAttacksForMovement()) {
                this.tickKingWholeBody(level, target);
            }
            this.treePatrol.applyRoyalBoundaryPull();
            this.stabilizeKingRotation();
            return;
        }

        if (this.isDeadOrDying() || !(this.level() instanceof ServerLevel)) {
            return;
        }
        this.royalDecrees.tickPendingJudgments((ServerLevel) this.level());
        if (this.activeDecree != null) {
            this.royalDecrees.tickDecree((ServerLevel) this.level(), null);
        }
        this.setRoyalFlying(true);
        this.combatMovement.resetKingCombatMovement();
        this.decreeRetreatPressure = false;
        if (this.treePatrolBound && this.treePatrolCenter != null) {
            this.treePatrol.tickTreePatrol();
            this.treePatrol.applyRoyalBoundaryPull();
            return;
        }
        if (this.patrolCenter == null || this.position().distanceToSqr(this.patrolCenter) > 64.0D * 64.0D) {
            this.patrolCenter = this.position();
        }
        if (this.patrolCooldownTicks-- <= 0) {
            this.patrolCooldownTicks = 100 + this.random.nextInt(100);
            this.playRoyalSound(AntarchySoundEvents.KING_WING_FLAP.get(), 0.9F + this.random.nextFloat() * 0.15F);
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double radius = 12.0D + this.random.nextDouble() * 18.0D;
            double px = this.patrolCenter.x + Math.cos(angle) * radius;
            double pz = this.patrolCenter.z + Math.sin(angle) * radius;
            double py = this.groundYBelow(px, pz) + FLYING_PREFERRED_HOVER + this.random.nextDouble() * 5.0D;
            this.getMoveControl().setWantedPosition(px, py, pz, 1.0D);
        }
    }

    private void tickComeNoCloserIndicator() {
        boolean keepOut = this.activeDecree instanceof ComeNoCloserDecree;
        boolean closeQuarters = this.activeDecree instanceof CloseQuartersDecree;
        if ((!keepOut && !closeQuarters)
                || this.tickCount % COME_NO_CLOSER_PARTICLE_INTERVAL != 0
                || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        double radius = keepOut ? this.comeNoCloserRadius() : this.closeQuartersRadius();
        for (int index = 0; index < COME_NO_CLOSER_PARTICLE_COUNT; index++) {
            double angle = (Math.PI * 2.0D * index) / COME_NO_CLOSER_PARTICLE_COUNT;
            double x = this.getX() + Math.cos(angle) * radius;
            double z = this.getZ() + Math.sin(angle) * radius;
            serverLevel.sendParticles(this.royalParticle(keepOut ? ParticleTypes.END_ROD : KING_GOLD_DUST),
                    x, this.getY() + 0.25D, z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected boolean ignoresRoyalAltitudeCeiling() {
        return this.treePatrolBound && this.treePatrolCenter != null && this.getTarget() == null;
    }

    @Override
    protected boolean allowsRoyalTeleport() {
        return this.activeDecree == null;
    }

    @Override
    protected boolean isRoyalTeleportDestinationValid(double x, double z) {
        if (!this.treePatrolBound || this.treePatrolCenter == null) {
            return true;
        }
        double boundaryRadius = Math.max(32.0D, AntarchySettings.royalBoundaryRadius()) - this.getBbWidth() * 0.5D;
        double dx = x - this.treePatrolCenter.x;
        double dz = z - this.treePatrolCenter.z;
        return dx * dx + dz * dz <= boundaryRadius * boundaryRadius;
    }

    @Override
    protected boolean canRoyalReprisalTeleport(LivingEntity target) {
        if (!super.canRoyalReprisalTeleport(target)
                || this.royalChargeActive || this.kingLandingStage != KingLandingStage.AERIAL) {
            return false;
        }
        if (!this.treePatrolBound || this.treePatrolCenter == null) {
            return true;
        }
        double boundaryRadius = Math.max(32.0D, AntarchySettings.royalBoundaryRadius());
        return target.position().subtract(this.treePatrolCenter).multiply(1.0D, 0.0D, 1.0D).lengthSqr()
                <= boundaryRadius * boundaryRadius;
    }

    @Override
    protected void onRoyalReprisalTeleport() {
        this.combatMovement.resetKingCombatMovement();
    }

    private void clearLeavesAhead(ServerLevel level) {
        if (this.isGlimmerEcho() || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return;
        }
        Vec3 movement = this.getDeltaMovement().normalize().scale(1.5D);
        AABB forward = this.getBoundingBox().move(movement).inflate(0.2D, 0.0D, 0.2D);
        if (!RoyalSectionScan.mayContain(level, forward, LEAVES_STATE)) {
            return;
        }
        BlockPos min = BlockPos.containing(forward.minX, forward.minY, forward.minZ);
        BlockPos max = BlockPos.containing(forward.maxX, forward.maxY, forward.maxZ);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = min.getY(); y <= max.getY(); y++) {
            for (int x = min.getX(); x <= max.getX(); x++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    cursor.set(x, y, z);
                    if (level.getBlockState(cursor).is(BlockTags.LEAVES)) {
                        level.destroyBlock(cursor, true, this);
                        return;
                    }
                }
            }
        }
    }

    private void stabilizeKingRotation() {
        if (this.royalFacingPoint() != null) {
            return;
        }
        Vec3 movement = this.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D);
        if (movement.lengthSqr() < 0.0025D) {
            return;
        }
        float desiredYaw = (float) (Mth.atan2(movement.z, movement.x) * 180.0D / Math.PI) - 90.0F;
        float turn = Math.clamp(Mth.wrapDegrees(desiredYaw - this.getYRot()), -7.0F, 7.0F);
        this.setYRot(this.getYRot() + turn);
        this.yBodyRot = this.getYRot();
    }

    public void requestCloseQuartersAssault(LivingEntity target) {
        if (target != null && target.isAlive() && this.isRoyalFlying() && this.getTarget() != null
                && this.kingLandingStage == KingLandingStage.AERIAL
                && this.kingLandingRetryTicks <= 0
                && this.kingLandingSearchFailedTicks <= 0) {
            this.combatMovement.beginKingLanding(target);
        }
    }

    public RoyalDecree.Evaluation evaluateCloseQuarters(LivingEntity target) {
        UUID targetId = target.getUUID();
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double distanceSquared = dx * dx + dz * dz;
        if (distanceSquared <= this.closeQuartersRadius() * this.closeQuartersRadius()) {
            this.closeQuartersEntered.add(targetId);
            this.closeQuartersOutsideTicks.remove(targetId);
            return RoyalDecree.Evaluation.COMPLIANT;
        }
        if (!this.closeQuartersEntered.contains(targetId)) {
            return this.closeQuartersApproachRemaining(target) <= 0
                    ? RoyalDecree.Evaluation.VIOLATED : RoyalDecree.Evaluation.COMPLIANT;
        }
        int outsideTicks = this.closeQuartersOutsideTicks.merge(targetId, 1, Integer::sum);
        return outsideTicks > CLOSE_QUARTERS_EXIT_GRACE_TICKS
                ? RoyalDecree.Evaluation.VIOLATED : RoyalDecree.Evaluation.COMPLIANT;
    }

    public int closeQuartersCountdownTicks(LivingEntity target) {
        if (this.closeQuartersEntered.contains(target.getUUID())) {
            return -1;
        }
        return Math.max(0, this.closeQuartersApproachRemaining(target));
    }

    private int closeQuartersApproachRemaining(LivingEntity target) {
        Long deadline = this.closeQuartersDeadlines.get(target.getUUID());
        if (deadline != null) {
            return (int) (deadline - this.level().getGameTime());
        }
        return CLOSE_QUARTERS_APPROACH_TICKS - this.royalDecrees.activeDecreeElapsedTicks();
    }

    public void onCloseQuartersWarned(LivingEntity target) {
        UUID id = target.getUUID();
        this.closeQuartersOutsideTicks.remove(id);
        this.closeQuartersEntered.remove(id);
        this.closeQuartersDeadlines.put(id, this.level().getGameTime() + CLOSE_QUARTERS_WARNED_APPROACH_TICKS);
    }

    public boolean debugActivateDecree(String id, ServerPlayer target) {
        for (RoyalDecree decree : this.decrees) {
            String decreeId = decree.translationKey().substring(decree.translationKey().lastIndexOf('.') + 1);
            if (decreeId.equalsIgnoreCase(id.replace('-', '_'))) {
                this.royalDecrees.endDecree(this.getTarget());
                this.royalDecrees.setActiveDecree(decree);
                this.royalDecrees.startDecreeTimers((ServerLevel) this.level());
                this.decreeCooldownTicks = 0;
                this.royalDecrees.clearDecreeParticipantState();
                this.projectRoyalSound(AntarchySoundEvents.KING_DECREE.get(), 1.15F, 1.0F, target);
                this.royalDecrees.broadcastActiveDecree((ServerLevel) this.level());
                return true;
            }
        }
        return false;
    }

    public boolean debugTriggerPunishment(RoyalPunishmentType type, ServerPlayer target) {
        if (!(this.level() instanceof ServerLevel level) || !target.isAlive() || target.level() != level) {
            return false;
        }
        switch (type) {
            case ROYAL_EXILE -> {
                this.punishments.clearExile();
                this.punishments.exileTarget = target;
                this.punishments.exileTicks = 25;
                return true;
            }
            case ROYAL_TITHE -> {
                this.punishments.startTithe(target);
                return true;
            }
            case KINGS_TARGET -> {
                ServerPlayer victim = level.players().stream()
                        .filter(candidate -> candidate != target && candidate.isAlive() && candidate.distanceToSqr(target) <= 4096.0D)
                        .min((left, right) -> Double.compare(left.distanceToSqr(target), right.distanceToSqr(target)))
                        .orElse(null);
                if (victim == null) {
                    return false;
                }
                ItemStack ranged = findRoyalRangedItem(target);
                if (ranged.isEmpty()) {
                    return false;
                }
                target.sendOverlayMessage(Component.literal("The King chooses your target."));
                this.punishments.startTargetShot(target, victim);
                return true;
            }
            case KINGS_SEAL -> {
                this.sealUntil = level.getGameTime() + 100L;
                target.sendOverlayMessage(Component.literal("The King seals your inventory."));
                level.sendParticles(this.royalParticle(KING_GOLD_DUST), target.getX(), target.getY() + 1.0D, target.getZ(),
                        30, 0.6D, 1.0D, 0.6D, 0.1D);
                this.punishments.startSeal(target);
                return true;
            }
        }
        return false;
    }

    static ItemStack findRoyalRangedItem(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.getItem() instanceof BowItem
                    || stack.getItem() instanceof CrossbowItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private void trackBehavior(LivingEntity target) {
        double distance = target.distanceTo(this);
        this.bumpBehavior(Behavior.AIRBORNE, !target.onGround() && !target.isPassenger() ? 1 : -1);
        this.bumpBehavior(Behavior.SPRINTING, target.isSprinting() ? 1 : -1);
        this.bumpBehavior(Behavior.HUGGING, distance <= 10.0D ? 1 : -1);
        this.bumpBehavior(Behavior.KEEPING_FAR, distance >= 22.0D ? 1 : -1);
        this.bumpBehavior(Behavior.RETREATING, distance > 20.0D && target.getDeltaMovement().horizontalDistanceSqr() > 0.02D
                && target.position().subtract(this.position()).dot(target.getDeltaMovement()) > 0.0D ? 1 : -1);
    }

    private void bumpBehavior(Behavior behavior, int delta) {
        int updated = Math.max(0, Math.min(BEHAVIOR_SCORE_CAP, this.behaviorScores.getOrDefault(behavior, 0) + delta));
        this.behaviorScores.put(behavior, updated);
    }

    public int behaviorScore(Behavior behavior) {
        return this.behaviorScores.getOrDefault(behavior, 0);
    }

    public void setDecreeRetreatPressure(boolean value) {
        this.decreeRetreatPressure = value;
    }

    private void tickKingWholeBody(ServerLevel level, LivingEntity target) {
        if (this.isRoyalRecoveryActive()) {
            return;
        }
        boolean skyIsMine = this.activeDecree instanceof SkyIsMineDecree;
        boolean forceFar = this.decreeRetreatPressure
                || this.activeDecree instanceof ComeNoCloserDecree
                ;

        if (!forceFar && this.activeDecree == null && this.royalCharge.tryStartRoyalCharge(level, target)) {
            return;
        }

        {
            double distance = target.distanceTo(this);
            if (this.attackScheduler.ready("stomp", RoyalAttackLane.BODY)
                    && distance <= STOMP_TRIGGER_DISTANCE
                    && this.beginRoyalAttack("stomp", RoyalAttackLane.BODY,
                    this.bodyAttacks.stompCooldownForPhase(skyIsMine),
                    this.bodyAttacks.stompWindupTicks(), 1, 18, new RoyalAttackScheduler.Action() {
                        private boolean animated;
                        @Override public void onStart() {
                            KingEntity.this.playRoyalSound(AntarchySoundEvents.KING_ROAR.get(), 0.7F);
                            if (KingEntity.this.bodyAttacks.stompWindupTicks() <= STOMP_ANIMATION_IMPACT_TICKS) {
                                this.animated = true;
                                KingEntity.this.triggerAnim("body_action", "stomp");
                            }
                        }
                        @Override public void onWindup(int elapsedTicks, int remainingTicks) {
                            if (!this.animated && remainingTicks <= STOMP_ANIMATION_IMPACT_TICKS) {
                                this.animated = true;
                                KingEntity.this.triggerAnim("body_action", "stomp");
                            }
                            KingEntity.this.bodyAttacks.tickStompWindup(level, elapsedTicks, remainingTicks);
                        }
                        @Override public void onActive(int elapsedTicks) {
                            KingEntity.this.bodyAttacks.performStomp(level, target);
                        }
                    })) {
                if (skyIsMine) {
                    this.getMoveControl().setWantedPosition(this.getX(), target.getY(), this.getZ(), 1.2D);
                }
            } else if (this.attackScheduler.ready("wing_gust", RoyalAttackLane.BODY)
                    && distance <= WING_GUST_RADIUS && (forceFar || this.random.nextInt(this.phase() == Phase.ONE ? 3 : 2) == 0)
                    && this.beginRoyalAttack("wing_gust", RoyalAttackLane.BODY, this.bodyAttacks.wingGustCooldownForPhase(),
                    WING_GUST_WINDUP_TICKS, 1, this.animationRecovery(55, WING_GUST_WINDUP_TICKS, 1, 16), new RoyalAttackScheduler.Action() {
                        @Override public void onStart() {
                            KingEntity.this.triggerAnim("wing_action", "wing_gust");
                            KingEntity.this.playRoyalSound(AntarchySoundEvents.KING_WING_FLAP.get(), 0.85F);
                        }
                        @Override public void onActive(int elapsedTicks) {
                            KingEntity.this.bodyAttacks.performWingGust(level, target);
                        }
                    })) {
            } else if (this.attackScheduler.ready("royal_muster", RoyalAttackLane.BODY)
                    && !this.bodyAttacks.findRoyalMusterTargets(level).isEmpty()
                    && (forceFar || this.random.nextInt(this.phase() == Phase.THREE ? 3 : 4) == 0)
                    && this.beginRoyalAttack("royal_muster", RoyalAttackLane.BODY,
                    AntarchySettings.kingRoyalMusterCooldownTicks(),
                    AntarchySettings.kingRoyalMusterWindupTicks(), 1,
                    this.animationRecovery(59, AntarchySettings.kingRoyalMusterWindupTicks(), 1, 20),
                    new RoyalAttackScheduler.Action() {
                        @Override public void onStart() {
                            KingEntity.this.triggerAnim("body_action", "minion_spawn");
                            KingEntity.this.playRoyalSound(AntarchySoundEvents.KING_DECREE_CAST.get(), 0.34F, 0.72F);
                            level.sendParticles(KingEntity.this.royalParticle(KING_GOLD_DUST),
                                    KingEntity.this.getX(), KingEntity.this.getY() + 2.0D, KingEntity.this.getZ(),
                                    36, 5.0D, 2.0D, 5.0D, 0.12D);
                        }
                        @Override public void onActive(int elapsedTicks) {
                            KingEntity.this.bodyAttacks.performRoyalMuster(level);
                        }
                        @Override public void onComplete() {
                            KingEntity.this.playRoyalSound(AntarchySoundEvents.KING_ROAR.get(), 0.62F);
                        }
                    })) {
            }
        }

        if (forceFar && target.distanceTo(this) < 18.0D) {
            Vec3 away = this.position().subtract(target.position()).normalize().scale(24.0D);
            double ax = this.getX() + away.x;
            double az = this.getZ() + away.z;
            double ay = this.groundYBelow(ax, az) + FLYING_PREFERRED_HOVER + 6.0D;
            this.getMoveControl().setWantedPosition(ax, ay, az, 1.3D);
        }

        this.elementalAttacks.tickKingElementalProjectiles(level, target);
    }

    @Override
    protected boolean beginRoyalAttack(String id, RoyalAttackLane lane, int cooldownTicks, int windupTicks,
                                       int activeTicks, int recoveryTicks, RoyalAttackScheduler.Action action) {
        if (this.activeDecree != null && this.activeDecree.suppressesAttack(id)) {
            return false;
        }
        return super.beginRoyalAttack(id, lane, cooldownTicks, windupTicks, activeTicks, recoveryTicks, action);
    }

    @Override
    protected void onRoyalKnockedBack(LivingEntity living) {
        this.royalDecrees.markDecreeDisplaced(living);
    }

    public void clearActiveDecree() {
        this.clearActiveDecree(null);
    }

    public void clearActiveDecree(@Nullable LivingEntity target) {
        this.royalDecrees.endDecree(target);
    }

    public void violateDecree(ServerPlayer player) {
        if (this.activeDecree == null || !player.isAlive() || !this.decreeViolators.add(player.getUUID())) {
            return;
        }
        player.addEffect(new MobEffectInstance(
                AntarchyObjects.ROYAL_VITALITY_PENALTY_EFFECT.get(), Math.max(20, AntarchySettings.royalDecreeViolationPenaltyTicks()), 0, false, false, false));
        player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
        this.projectRoyalSound(AntarchySoundEvents.KING_JUDGEMENT.get(), 1.1F, 1.0F, player);
        player.sendOverlayMessage(Component.empty());
        this.royalDecrees.sendDecreeViolationTitle(player);
        this.pendingJudgmentTargets.add(player.getUUID());
    }

    public boolean blocksHealing() {
        return this.activeDecree instanceof NoRespiteDecree;
    }

    public double comeNoCloserRadius() {
        return Math.max(4.0D, AntarchySettings.royalComeNoCloserRadius());
    }

    public double closeQuartersRadius() {
        return Math.max(8.0D, AntarchySettings.royalCloseQuartersRadius());
    }

    public void resetDecreeDamageClock(LivingEntity target) {
        this.lastPlayerDamageTime.put(target.getUUID(), this.level().getGameTime());
    }

    public long ticksSincePlayerDamage(LivingEntity target) {
        long last = this.lastPlayerDamageTime.getOrDefault(target.getUUID(), 0L);
        return this.level().getGameTime() - last;
    }

    public void invokeJudgment(LivingEntity target) {
        if (target == null || !target.isAlive() || this.isDeadOrDying() || target.level() != this.level()) {
            return;
        }
        long now = this.level().getGameTime();
        if (this.judgmentCooldowns.getOrDefault(target.getUUID(), 0L) <= now) {
            this.judgmentCooldowns.put(target.getUUID(), now + this.scaledRoyalCooldown(20));
            this.projectRoyalSound(AntarchySoundEvents.KING_JUDGEMENT.get(), 1.1F, 1.0F, target);
            target.hurtServer((ServerLevel) this.level(), this.damageSources().magic(), this.scaleRoyalDamage(6.0D));
        }
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide()) {
            if (this.activeDecree != null) {
                this.royalDecrees.endDecree(null);
            }
            this.pendingJudgmentTargets.clear();
            this.royalChargeActive = false;
            this.royalChargeDirection = Vec3.ZERO;
            this.royalChargeHitTargets.clear();
        }
        super.die(damageSource);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!this.level().isClientSide() && source.getEntity() instanceof LivingEntity attacker) {
            long gameTime = this.level().getGameTime();
            this.lastPlayerDamageTime.put(attacker.getUUID(), gameTime);
            if (attacker instanceof OwnableEntity ownable && ownable.getOwnerReference() != null) {
                this.lastPlayerDamageTime.put(ownable.getOwnerReference().getUUID(), gameTime);
            }
            if (attacker instanceof ServerPlayer favoredPlayer && this.royalDecrees.hasRoyalFavor(favoredPlayer)) {
                amount *= (float) Math.max(1.0D, AntarchySettings.royalFavorDamageMultiplier());
                if (this.level() instanceof ServerLevel favorLevel) {
                    favorLevel.sendParticles(ParticleTypes.ENCHANTED_HIT, this.getX(), this.getY() + this.getBbHeight() * 0.6D,
                            this.getZ(), 10, this.getBbWidth() * 0.3D, 0.6D, this.getBbWidth() * 0.3D, 0.2D);
                }
            }
            boolean projectile = source.getDirectEntity() instanceof Projectile
                    || attacker.distanceTo(this) > this.getBbWidth() * 0.5D + KING_MELEE_ATTACKER_REACH;
            this.bumpBehavior(projectile ? Behavior.RANGED : Behavior.HUGGING, 2);
            if (projectile) {
                this.projectilePressure = Math.min(PROJECTILE_PRESSURE_MAX,
                        this.projectilePressure + PROJECTILE_PRESSURE_PER_HIT);
                if (this.isRoyalFlying() && !(this.activeDecree instanceof CloseQuartersDecree)) {
                    if (this.projectilePressure >= 40) {
                        amount *= 0.55F;
                    } else if (this.projectilePressure >= 20) {
                        amount *= 0.75F;
                    }
                }
            }
            if (attacker instanceof ServerPlayer player && this.activeDecree != null
                    && this.decreeRecipients.contains(player.getUUID())
                    && !this.decreeObedient.contains(player.getUUID())
                    && this.decreeResponseGraceTicks <= 0
                    && this.decreeAnnouncementTicks <= 0
                    && !this.isDecreeExemptHit(source, gameTime)) {
                if (this.activeDecree instanceof CloseQuartersDecree && projectile
                        || this.activeDecree instanceof ComeNoCloserDecree && !projectile
                        || this.activeDecree instanceof HandsOffTheCrownDecree) {
                    this.royalDecrees.breachDecree(player);
                }
            }
        }
        return super.hurtServer(level, source, amount);
    }

    private boolean isDecreeExemptHit(DamageSource source, long gameTime) {
        if (source.is(DamageTypes.THORNS)) {
            return true;
        }
        return source.getDirectEntity() instanceof Projectile shot
                && gameTime - shot.tickCount < this.decreeInForceGameTime;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("TreePatrolBound", this.treePatrolBound);
        if (this.treePatrolCenter != null) {
            tag.putDouble("TreePatrolCenterX", this.treePatrolCenter.x);
            tag.putDouble("TreePatrolCenterY", this.treePatrolCenter.y);
            tag.putDouble("TreePatrolCenterZ", this.treePatrolCenter.z);
            tag.putDouble("TreePatrolMinimumY", this.treePatrolMinimumY);
            tag.putDouble("TreePatrolMaximumY", this.treePatrolMaximumY);
            tag.putDouble("TreePatrolAngle", this.treePatrolAngle);
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        Optional<Double> centerX = tag.read("TreePatrolCenterX", Codec.DOUBLE);
        Optional<Double> centerY = tag.read("TreePatrolCenterY", Codec.DOUBLE);
        Optional<Double> centerZ = tag.read("TreePatrolCenterZ", Codec.DOUBLE);
        if (tag.getBooleanOr("TreePatrolBound", false) && centerX.isPresent()
                && centerY.isPresent() && centerZ.isPresent()) {
            this.setTreePatrolHome(
                    new Vec3(centerX.get(), centerY.get(), centerZ.get()),
                    tag.getDoubleOr("TreePatrolMinimumY", 0.0D), tag.getDoubleOr("TreePatrolMaximumY", 0.0D), tag.getDoubleOr("TreePatrolAngle", 0.0D));
        }
    }

    public static boolean blocksHealingAround(LivingEntity target) {
        if (target.level().isClientSide() || NO_RESPITE_KINGS.isEmpty()) {
            return false;
        }
        AABB area = target.getBoundingBox().inflate(128.0D);
        Iterator<KingEntity> kings = NO_RESPITE_KINGS.iterator();
        while (kings.hasNext()) {
            KingEntity king = kings.next();
            if (king.isRemoved() || !king.blocksHealing()) {
                kings.remove();
                continue;
            }
            if (king.level() == target.level() && king.isAlive() && king.getBoundingBox().intersects(area)) {
                return true;
            }
        }
        return false;
    }
}
