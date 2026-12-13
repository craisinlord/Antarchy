package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EmperorScorpionEntity extends Monster implements GeoEntity, GlimmerEcho {
    private static final EntityDataAccessor<Integer> ANIMATION_STATE =
            SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HARDEN_PHASE =
            SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO =
            SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ACTION_SERIAL =
            SynchedEntityData.defineId(EmperorScorpionEntity.class, EntityDataSerializers.INT);

    private static final int DEATH_ANIM_TICKS = 40;
    private static final int ANIM_IDLE = 0;
    private static final int ANIM_WALK = 1;
    private static final int ANIM_CLAW_ATTACK = 2;
    private static final int ANIM_STING_ATTACK = 3;
    private static final int ANIM_DEATH = 4;
    private static final int ANIM_HARDEN_START = 5;
    private static final int ANIM_HARDEN_ACTIVE = 6;
    private static final int ANIM_HARDEN_END = 7;
    private static final int ANIM_PHASE_ROAR = 8;
    private static final int ANIM_HARDEN_CAST = 9;
    private static final double WALK_ANIM_SPEED_SQR = 1.0E-3D;
    private static final double CLAW_LUNGE_SPEED = 0.12D;
    private static final double CLAW_LUNGE_LIFT = 0.02D;
    private static final double STING_LUNGE_SPEED = 0.08D;
    private static final double STING_LUNGE_LIFT = 0.01D;
    static final double CLAW_REACH = 5.0D;
    private static final double STING_REACH = 6.0D;
    private static final double CLAW_HIT_REACH = 6.25D;
    private static final double STING_HIT_REACH = 7.5D;
    static final double DIRECT_APPROACH_RANGE = 12.0D;
    static final float DIRECT_APPROACH_TURN_RATE = 7.0F;
    static final double DIRECT_APPROACH_SPEED_SCALE = 0.77D;
    static final int DIRECT_APPROACH_BLOCKED_TICKS = 20;
    static final float MELEE_TURN_RATE = 8.0F;
    private static final float MELEE_FACING_DEADBAND = 5.0F;
    private static final int ATTACK_COMMIT_LEAD_TICKS = 6;
    private static final double ATTACK_ARC_COS = -0.34D;
    private static final int ATTACK_RECOVERY_TICKS = 6;
    private static final int PHASE_TWO_ATTACK_RECOVERY_TICKS = 4;
    private static final double PHASE_TWO_ATTACK_COOLDOWN_MULTIPLIER = 0.8D;
    private static final double PHASE_TWO_HARDEN_COOLDOWN_MULTIPLIER = 0.7D;
    private static final int PHASE_TWO_EXTRA_SCORPIONS = 1;
    private static final int PHASE_TRANSITION_TICKS = 30;
    private static final int PHASE_TRANSITION_SHOVE_TICK = 18;
    private static final double PHASE_TRANSITION_SHOVE_RADIUS = 8.0D;
    private static final int PHASE_TRANSITION_SUMMONS = 2;
    private static final int PHASE_TRANSITION_HARDEN_COOLDOWN_TICKS = 600;
    private static final int VENOM_AIM_TICKS = 15;
    private static final int VENOM_LOCK_LEAD_TICKS = 8;
    private static final int VENOM_COOLDOWN_TICKS = 140;
    private static final int VENOM_PRESSURE_THRESHOLD_TICKS = 60;
    static final int VENOM_PRESSURE_MAX_TICKS = 200;
    static final double VENOM_ELEVATION_THRESHOLD = 3.0D;
    private static final double VENOM_MAX_RANGE = 32.0D;
    private static final float VENOM_SPEED = 1.4F;
    private static final double VENOM_GRAVITY = 0.03D;
    private static final double RANGE_FALLOFF_MAX_RATIO = 80.0D / 48.0D;
    private static final int RANGE_FEEDBACK_INTERVAL_TICKS = 20;
    static final float DIRECT_APPROACH_ALIGN_THRESHOLD = 45.0F;
    private static final double ENCOUNTER_HOME_RADIUS = 72.0D;
    static final double NEARBY_SCORPION_CHECK_RADIUS = 32.0D;
    private static final int GLIMMER_XP_MULTIPLIER = 5;
    private static final int GLIMMER_EXTRA_SCORPIONS = 2;
    private static final double GLIMMER_EFFECT_DURATION_MULTIPLIER = 1.5D;
    private static final double GLIMMER_ABANDON_RANGE = 48.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE,
            Antarchy.id("entities/emperor_scorpion_glimmer"));

    private static final double NATURAL_SPAWN_SEPARATION = 128.0D;
    private static final ResourceKey<Level> THORAXIS_KEY =
            ResourceKey.create(Registries.DIMENSION,
                    Antarchy.id("thoraxis"));
    private static final ResourceKey<Biome> DREAM_DUNES = ResourceKey.create(
            Registries.BIOME, Antarchy.id("dream_dunes"));

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation CLAW_ATTACK_ANIM = RawAnimation.begin().thenPlay("snap");
    private static final RawAnimation STING_ATTACK_ANIM = RawAnimation.begin().thenPlay("sting");
    private static final RawAnimation HARDEN_START_ANIM = RawAnimation.begin().thenPlay("harden");
    private static final RawAnimation HARDEN_ACTIVE_ANIM = RawAnimation.begin().thenLoop("harden_state");
    private static final RawAnimation HARDEN_END_ANIM = RawAnimation.begin().thenPlay("end_of_harden_state");
    private static final RawAnimation DEATH_ANIM = RawAnimation.begin().thenPlay("death");
    private static final RawAnimation PHASE_ROAR_ANIM = RawAnimation.begin().thenPlay("agro");
    private static final RawAnimation HARDEN_CAST_ANIM = RawAnimation.begin().thenLoop("agro");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int animatedActionSerial;
    private final ServerBossEvent bossEvent =
            new EntityLinkedServerBossEvent(this, this.getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    private int attackAnimTicks;
    private int clawCooldownTicks;
    private int stingCooldownTicks;
    int hardenCooldownTicks = AntarchySettings.emperorScorpionHardenCooldownTicks();
    int hardenCastTicks;
    int hardenCastTotalTicks;
    int hardenCastSpawnTicks;
    int hardenStateTicks;
    int hardenDurationTicks;
    int hardenHealTicks;
    int hardenSummonedScorpions;
    int disengageTicks;
    private boolean attackDamageApplied;
    private AttackType currentAttack = AttackType.NONE;
    private HardenPhase hardenPhase = HardenPhase.NONE;
    AttackType previousAttack = AttackType.NONE;
    @Nullable BlockPos encounterHome;
    @Nullable private LivingEntity attackTarget;
    final Set<UUID> summonedScorpionIds = new HashSet<>();
    boolean hasTakenDamage;
    private int glimmerAbandonTicks;
    boolean phaseTwo;
    int phaseTransitionTicks;
    int attackRecoveryTicks;
    int venomCooldownTicks;
    int venomPressureTicks;
    private boolean venomAimLocked;
    @Nullable private Vec3 venomAimPoint;
    private int lastRangeFeedbackTick = -RANGE_FEEDBACK_INTERVAL_TICKS;
    boolean encounterActive;
    boolean leashReturning;
    private final EmperorScorpionHarden harden = new EmperorScorpionHarden(this);
    private final EmperorScorpionEncounter encounter = new EmperorScorpionEncounter(this);
    final EmperorScorpionSummons summons = new EmperorScorpionSummons(this);

    public EmperorScorpionEntity(EntityType<? extends EmperorScorpionEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = AntarchySettings.emperorScorpionXpReward();
        this.bossEvent.setDarkenScreen(false);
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

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIMATION_STATE, ANIM_IDLE);
        builder.define(HARDEN_PHASE, HardenPhase.NONE.ordinal());
        builder.define(GLIMMER_ECHO, false);
        builder.define(ACTION_SERIAL, 0);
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

    private int scaledCooldown(int ticks) {
        if (!this.isGlimmerEcho()) {
            return ticks;
        }
        return Math.max(10, (int) Math.round(ticks * AntarchySettings.glimmerEmperorScorpionCooldownMultiplier()));
    }

    int maxNearbyScorpions() {
        return AntarchySettings.emperorScorpionMaxNearbyScorpions() + this.extraScorpions();
    }

    int extraScorpions() {
        return (this.isGlimmerEcho() ? GLIMMER_EXTRA_SCORPIONS : 0) + (this.phaseTwo ? PHASE_TWO_EXTRA_SCORPIONS : 0);
    }

    private int attackCooldown(int ticks) {
        return this.scaledCooldown(this.phaseTwo ? (int) Math.round(ticks * PHASE_TWO_ATTACK_COOLDOWN_MULTIPLIER) : ticks);
    }

    int hardenCooldown() {
        int ticks = Math.max(1, AntarchySettings.emperorScorpionHardenCooldownTicks());
        return this.phaseTwo ? Math.max(1, (int) Math.round(ticks * PHASE_TWO_HARDEN_COOLDOWN_MULTIPLIER)) : ticks;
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
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new EmperorScorpionCombatGoal(this));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8D) {
            @Override
            public boolean canUse() {
                return !EmperorScorpionEntity.this.encounterActive && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !EmperorScorpionEntity.this.encounterActive && super.canContinueToUse();
            }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= (1.0F - (float) AntarchySettings.bossMagicWardReductionFraction());
        }
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (this.isHardenedStateActive() || this.phaseTransitionTicks > 0) {
                this.playResistFeedback();
                return false;
            }
            double fullRange = AntarchySettings.emperorScorpionDamageRange();
            float falloff = BossCombatUtil.damageRangeMultiplier(this, source, fullRange, fullRange * RANGE_FALLOFF_MAX_RATIO);
            if (falloff < 1.0F) {
                this.playResistFeedback();
                if (falloff <= 0.0F) {
                    return false;
                }
                amount *= falloff;
            }
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) {
            this.hasTakenDamage = true;
            this.tryBeginPhaseTransition();
        }
        return hurt;
    }

    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float amount) {
        float preHealth = this.getHealth();
        super.actuallyHurt(level, source, amount);
        if (!this.phaseTwo) {
            BossCombatUtil.clampHalfHealthCrossing(this, preHealth, source);
        }
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.isInvulnerableTo(level, source);
        }
        return this.isHardenedStateActive() || this.phaseTransitionTicks > 0 || super.isInvulnerableTo(level, source);
    }

    private void playResistFeedback() {
        if (this.tickCount - this.lastRangeFeedbackTick < RANGE_FEEDBACK_INTERVAL_TICKS) {
            return;
        }
        this.lastRangeFeedbackTick = this.tickCount;
        this.playSound(SoundEvents.SHIELD_BLOCK.value(), 1.5F, 0.6F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.ENCHANTED_HIT), this.getX(), this.getY() + this.getBbHeight() * 0.6D, this.getZ(),
                    10, this.getBbWidth() * 0.4D, this.getBbHeight() * 0.3D, this.getBbWidth() * 0.4D, 0.1D);
        }
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide()) {
            this.resetAttackState();
            this.setHardenPhase(HardenPhase.NONE);
            this.phaseTransitionTicks = 0;
            this.getNavigation().stop();
        }
        super.die(damageSource);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        if (this.isGlimmerEcho() || this.hasTakenDamage || this.tickCount < AntarchySettings.emperorScorpionMinDespawnTicks()) {
            return false;
        }
        return super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    public void lavaHurt() {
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
    public float maxUpStep() {
        return 1.5F;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }
        if (this.isDeadOrDying()) {
            this.bossEvent.setProgress(0.0F);
            this.updateAnimationState();
            return;
        }
        if (this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 3, 4);
            if (this.tickGlimmerAbandonment()) {
                return;
            }
        }
        this.encounter.tickEncounterState();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        this.bossEvent.setVisible(this.shouldShowBossBar());

        if (this.clawCooldownTicks > 0) {
            this.clawCooldownTicks--;
        }
        if (this.stingCooldownTicks > 0) {
            this.stingCooldownTicks--;
        }
        if (this.venomCooldownTicks > 0) {
            this.venomCooldownTicks--;
        }
        if (this.attackRecoveryTicks > 0) {
            this.attackRecoveryTicks--;
        }
        if (this.attackAnimTicks > 0) {
            this.tickActiveAttack();
            if (this.attackAnimTicks > 0 && --this.attackAnimTicks <= 0) {
                this.resetAttackState();
                this.attackRecoveryTicks = this.phaseTwo ? PHASE_TWO_ATTACK_RECOVERY_TICKS : ATTACK_RECOVERY_TICKS;
            }
        }
        this.tryBeginPhaseTransition();
        this.tickPhaseTransition();
        this.harden.tickHardenState();

        this.updateAnimationState();
    }

    private void tryBeginPhaseTransition() {
        if (this.level().isClientSide()
                || this.phaseTwo
                || this.isDeadOrDying()
                || this.getHealth() > this.getMaxHealth() * 0.5F
                || this.isHardenedStateActive()) {
            return;
        }
        this.phaseTwo = true;
        this.phaseTransitionTicks = PHASE_TRANSITION_TICKS;
        this.resetAttackState();
        this.attackRecoveryTicks = 0;
        this.setHardenPhase(HardenPhase.NONE);
        this.getNavigation().stop();
        this.setAggressive(false);
        this.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 2.0F, 0.7F);
    }

    private void tickPhaseTransition() {
        if (this.phaseTransitionTicks <= 0) {
            return;
        }
        this.haltHorizontalMovement();
        this.phaseTransitionTicks--;
        if (this.phaseTransitionTicks == PHASE_TRANSITION_SHOVE_TICK) {
            this.applyPhaseTransitionShove();
        }
        if (this.phaseTransitionTicks == 0) {
            this.hardenCooldownTicks = Math.min(this.hardenCooldown(), PHASE_TRANSITION_HARDEN_COOLDOWN_TICKS);
            for (int i = 0; i < PHASE_TRANSITION_SUMMONS && this.summons.countOwnedNearbyScorpionMinions() < this.maxNearbyScorpions(); i++) {
                this.summons.summonScorpionMinion();
            }
        }
    }

    private void applyPhaseTransitionShove() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        double rangeSqr = PHASE_TRANSITION_SHOVE_RADIUS * PHASE_TRANSITION_SHOVE_RADIUS;
        for (ServerPlayer player : serverLevel.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()
                    || player.distanceToSqr(this) > rangeSqr || !this.hasLineOfSight(player)) {
                continue;
            }
            this.pushAway(player, 1.1D, 0.35D);
        }
        this.sendRing(serverLevel, ParticleTypes.CRIT, PHASE_TRANSITION_SHOVE_RADIUS);
    }

    void pushAway(ServerPlayer player, double horizontalStrength, double lift) {
        Vec3 offset = player.position().subtract(this.position());
        Vec3 horizontal = new Vec3(offset.x, 0.0D, offset.z);
        if (horizontal.lengthSqr() > 1.0E-4D) {
            horizontal = horizontal.normalize();
            player.push(horizontal.x * horizontalStrength, lift, horizontal.z * horizontalStrength);
            player.needsSync = true;
        }
    }

    void sendRing(ServerLevel serverLevel, ParticleOptions particle, double radius) {
        ParticleOptions resolved = GlimmerEchoes.particle(this, particle);
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2.0D * i / 8.0D;
            serverLevel.sendParticles(resolved, this.getX() + Math.cos(angle) * radius, this.getY() + 0.2D, this.getZ() + Math.sin(angle) * radius,
                    3, 0.6D, 0.05D, 0.6D, 0.0D);
        }
    }

    void haltHorizontalMovement() {
        this.getNavigation().stop();
        GravityDirection direction = GravityApi.getGravityDirection(this);
        Vec3 motion = GravityRotationUtil.vecWorldToPlayer(this.getDeltaMovement(), direction);
        this.setDeltaMovement(GravityRotationUtil.vecPlayerToWorld(0.0D, motion.y, 0.0D, direction));
    }

    void faceTarget(LivingEntity target, float maxTurn) {
        GravityDirection direction = GravityApi.getGravityDirection(this);
        Vec3 localDelta = GravityRotationUtil.vecWorldToPlayer(target.position().subtract(this.position()), direction);
        if (localDelta.x * localDelta.x + localDelta.z * localDelta.z < 1.0D) {
            return;
        }
        float targetYaw = (float) (Mth.atan2(localDelta.z, localDelta.x) * (180.0D / Math.PI)) - 90.0F;
        float currentYaw = this.getYRot();
        if (Math.abs(Mth.wrapDegrees(targetYaw - currentYaw)) <= MELEE_FACING_DEADBAND) {
            return;
        }
        float newYaw = this.approachYaw(currentYaw, targetYaw, maxTurn);
        this.setYRot(newYaw);
        this.setYHeadRot(newYaw);
        this.yBodyRot = newYaw;
        this.yBodyRotO = newYaw;
    }

    private boolean isInFrontArc(LivingEntity target) {
        GravityDirection direction = GravityApi.getGravityDirection(this);
        Vec3 localDelta = GravityRotationUtil.vecWorldToPlayer(target.position().subtract(this.position()), direction);
        Vec3 horizontal = new Vec3(localDelta.x, 0.0D, localDelta.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            return true;
        }
        return Vec3.directionFromRotation(0.0F, this.getYRot()).dot(horizontal.normalize()) >= ATTACK_ARC_COS;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        if (!hurt) {
            return false;
        }
        this.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ATTACK.get(), 0.9F, 0.95F + this.random.nextFloat() * 0.08F);
        return true;
    }

    private boolean doStingAttack(LivingEntity target) {
        boolean hurt;
        if (this.level() instanceof ServerLevel serverLevel) {
            hurt = target.hurtServer(
                    serverLevel,
                    AntarchyDamageSources.emperorScorpionSting(serverLevel, this),
                    (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE)
            );
        } else {
            hurt = false;
        }

        if (!hurt) {
            return false;
        }

        int poisonDuration = this.level().getDifficulty() == Difficulty.HARD
                ? AntarchySettings.emperorScorpionPoisonTicks() * 2
                : AntarchySettings.emperorScorpionPoisonTicks();
        int weaknessDuration = AntarchySettings.emperorScorpionWeaknessTicks();
        if (this.isGlimmerEcho()) {
            poisonDuration = (int) Math.round(poisonDuration * GLIMMER_EFFECT_DURATION_MULTIPLIER);
            weaknessDuration = (int) Math.round(weaknessDuration * GLIMMER_EFFECT_DURATION_MULTIPLIER);
        }
        target.addEffect(new MobEffectInstance(MobEffects.POISON, poisonDuration, 1));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, weaknessDuration, 0));
        this.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ATTACK.get(), 1.0F, 0.88F + this.random.nextFloat() * 0.08F);
        return true;
    }

    void beginAttack(LivingEntity target, AttackType attackType) {
        if (this.isHardenSequenceActive() || this.phaseTransitionTicks > 0) {
            return;
        }
        this.attackTarget = target;
        this.currentAttack = attackType;
        this.previousAttack = attackType;
        this.attackAnimTicks = attackType.animTicks();
        this.attackDamageApplied = false;
        this.venomAimLocked = false;
        this.venomAimPoint = null;
        this.getNavigation().stop();
        if (attackType == AttackType.CLAW) {
            this.clawCooldownTicks = this.attackCooldown(AntarchySettings.emperorScorpionClawCooldownTicks());
            this.commitLunge(target, CLAW_LUNGE_SPEED, CLAW_LUNGE_LIFT);
        } else if (attackType == AttackType.STING) {
            this.stingCooldownTicks = this.attackCooldown(AntarchySettings.emperorScorpionStingCooldownTicks());
            this.commitLunge(target, STING_LUNGE_SPEED, STING_LUNGE_LIFT);
        } else if (attackType == AttackType.VENOM) {
            this.venomCooldownTicks = this.attackCooldown(VENOM_COOLDOWN_TICKS);
            this.venomPressureTicks = 0;
            this.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 1.4F, 1.2F);
        }
    }

    private void tickActiveAttack() {
        LivingEntity target = this.attackTarget;
        if (target == null || !target.isAlive() || this.isHardenSequenceActive() || this.phaseTransitionTicks > 0) {
            this.resetAttackState();
            return;
        }

        if (this.currentAttack == AttackType.VENOM) {
            this.tickVenomAttack(target);
            return;
        }

        if (this.attackAnimTicks > this.currentAttack.hitTick() + ATTACK_COMMIT_LEAD_TICKS) {
            this.faceTarget(target, MELEE_TURN_RATE);
        }

        if (!this.attackDamageApplied
                && this.attackAnimTicks == this.currentAttack.hitTick()
                && this.canHitAttackTarget(target, this.currentAttack)) {
            this.attackDamageApplied = true;
            if (this.currentAttack == AttackType.STING) {
                this.doStingAttack(target);
            } else {
                if (this.level() instanceof ServerLevel serverLevel) {
                    this.doHurtTarget(serverLevel, target);
                }
            }
        }
    }

    private void tickVenomAttack(LivingEntity target) {
        this.haltHorizontalMovement();
        int hitTick = AttackType.VENOM.hitTick();
        if (!this.venomAimLocked) {
            this.faceTarget(target, MELEE_TURN_RATE);
            if (this.attackAnimTicks <= hitTick + VENOM_LOCK_LEAD_TICKS) {
                this.venomAimLocked = true;
                this.venomAimPoint = target.getEyePosition();
            }
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 origin = this.venomOrigin();
        if (this.attackAnimTicks % 3 == 0) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.ITEM_SLIME), origin.x, origin.y, origin.z, 6, 0.4D, 0.4D, 0.4D, 0.02D);
        }
        Vec3 aimPoint = this.venomAimPoint;
        if (aimPoint == null) {
            return;
        }
        if (this.attackAnimTicks == hitTick + VENOM_LOCK_LEAD_TICKS) {
            Vec3 step = aimPoint.subtract(origin).scale(1.0D / 12.0D);
            for (int i = 1; i <= 12; i++) {
                Vec3 point = origin.add(step.scale(i));
                serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.ITEM_SLIME), point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        if (!this.attackDamageApplied && this.attackAnimTicks == hitTick) {
            this.attackDamageApplied = true;
            this.fireVenom(serverLevel, origin, aimPoint);
        }
    }

    private Vec3 venomOrigin() {
        GravityDirection direction = GravityApi.getGravityDirection(this);
        Vec3 up = GravityRotationUtil.vecPlayerToWorld(0.0D, this.getBbHeight() + 0.4D, 0.0D, direction);
        return this.position().add(up);
    }

    @SuppressWarnings("unchecked")
    private void fireVenom(ServerLevel serverLevel, Vec3 origin, Vec3 aimPoint) {
        EntityType<SpitBugProjectileEntity> projectileType = (EntityType<SpitBugProjectileEntity>) BuiltInRegistries.ENTITY_TYPE.getOptional(
                Antarchy.id("spit_bug_projectile")
        ).orElse(null);
        if (projectileType == null) {
            return;
        }
        SpitBugProjectileEntity projectile = new SpitBugProjectileEntity(projectileType, this, serverLevel);
        double flightTicks = aimPoint.distanceTo(origin) / VENOM_SPEED;
        Vec3 direction = aimPoint.add(0.0D, 0.5D * VENOM_GRAVITY * flightTicks * flightTicks, 0.0D).subtract(origin).normalize();
        projectile.setDirectHitDamage(SpitBugProjectileEntity.DEFAULT_DIRECT_HIT_DAMAGE * this.glimmerEchoDamageMultiplier());
        projectile.setPos(origin.x, origin.y, origin.z);
        projectile.shoot(direction.x, direction.y, direction.z, VENOM_SPEED, 0.0F);
        serverLevel.addFreshEntity(projectile);
        this.playSound(AntarchySoundEvents.EMPEROR_SCORPION_ATTACK.get(), 1.2F, 0.75F + this.random.nextFloat() * 0.08F);
    }

    private boolean canHitAttackTarget(LivingEntity target, AttackType attackType) {
        if (!target.isAlive() || !this.isInFrontArc(target) || !this.hasLineOfSight(target)) {
            return false;
        }
        double reach = attackType == AttackType.STING ? STING_HIT_REACH : CLAW_HIT_REACH;
        return this.distanceToSqr(target) <= reach * reach;
    }

    void resetAttackState() {
        this.attackAnimTicks = 0;
        this.attackDamageApplied = false;
        this.currentAttack = AttackType.NONE;
        this.attackTarget = null;
        this.venomAimLocked = false;
        this.venomAimPoint = null;
    }

    float approachYaw(float current, float target, float maxDeltaPerTick) {
        float delta = Mth.wrapDegrees(target - current);
        delta = Math.max(-maxDeltaPerTick, Math.min(maxDeltaPerTick, delta));
        return current + delta;
    }

    private void commitLunge(LivingEntity target, double horizontalSpeed, double verticalSpeed) {
        GravityDirection direction = GravityApi.getGravityDirection(this);
        Vec3 localLunge = GravityRotationUtil.vecWorldToPlayer(target.position().subtract(this.position()), direction);
        Vec3 horizontal = new Vec3(localLunge.x, 0.0D, localLunge.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            return;
        }
        horizontal = horizontal.normalize().scale(horizontalSpeed);
        Vec3 localImpulse = new Vec3(horizontal.x, verticalSpeed, horizontal.z);
        Vec3 worldImpulse = GravityRotationUtil.vecPlayerToWorld(localImpulse, direction);
        this.setDeltaMovement(this.getDeltaMovement().add(worldImpulse.x, worldImpulse.y, worldImpulse.z));
        this.needsSync = true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<EmperorScorpionEntity>("main", 3, this::mainController));
    }

    private PlayState mainController(AnimationTest<EmperorScorpionEntity> state) {
        int actionSerial = this.entityData.get(ACTION_SERIAL);
        if (actionSerial != this.animatedActionSerial) {
            this.animatedActionSerial = actionSerial;
            state.controller().reset();
        }
        return switch (this.getAnimationState()) {
            case ANIM_WALK -> state.setAndContinue(WALK_ANIM);
            case ANIM_CLAW_ATTACK -> state.setAndContinue(CLAW_ATTACK_ANIM);
            case ANIM_STING_ATTACK -> state.setAndContinue(STING_ATTACK_ANIM);
            case ANIM_HARDEN_START -> state.setAndContinue(HARDEN_START_ANIM);
            case ANIM_HARDEN_ACTIVE -> state.setAndContinue(HARDEN_ACTIVE_ANIM);
            case ANIM_HARDEN_END -> state.setAndContinue(HARDEN_END_ANIM);
            case ANIM_DEATH -> state.setAndContinue(DEATH_ANIM);
            case ANIM_PHASE_ROAR -> state.setAndContinue(PHASE_ROAR_ANIM);
            case ANIM_HARDEN_CAST -> state.setAndContinue(HARDEN_CAST_ANIM);
            default -> state.setAndContinue(IDLE_ANIM);
        };
    }

    private int getAnimationState() {
        return this.entityData.get(ANIMATION_STATE);
    }

    HardenPhase getHardenPhase() {
        HardenPhase[] phases = HardenPhase.values();
        int phaseOrdinal = this.entityData.get(HARDEN_PHASE);
        return phaseOrdinal >= 0 && phaseOrdinal < phases.length ? phases[phaseOrdinal] : HardenPhase.NONE;
    }

    public int getHardenPhaseIndex() {
        return this.entityData.get(HARDEN_PHASE);
    }

    private void setAnimationState(int animationState) {
        if (this.entityData.get(ANIMATION_STATE) != animationState) {
            this.entityData.set(ANIMATION_STATE, animationState);
            if (animationState != ANIM_IDLE && animationState != ANIM_WALK) {
                this.entityData.set(ACTION_SERIAL, this.entityData.get(ACTION_SERIAL) + 1);
            }
        }
    }

    void setHardenPhase(HardenPhase phase) {
        this.hardenPhase = phase;
        this.entityData.set(HARDEN_PHASE, phase.ordinal());
    }

    private void updateAnimationState() {
        if (this.isDeadOrDying()) {
            this.setAnimationState(ANIM_DEATH);
            return;
        }
        if (this.phaseTransitionTicks > 0) {
            this.setAnimationState(ANIM_PHASE_ROAR);
            return;
        }
        HardenPhase currentHardenPhase = this.getHardenPhase();
        if (currentHardenPhase == HardenPhase.START) {
            this.setAnimationState(ANIM_HARDEN_START);
            return;
        }
        if (currentHardenPhase == HardenPhase.ACTIVE) {
            this.setAnimationState(ANIM_HARDEN_ACTIVE);
            return;
        }
        if (currentHardenPhase == HardenPhase.END) {
            this.setAnimationState(ANIM_HARDEN_END);
            return;
        }
        if (currentHardenPhase == HardenPhase.CASTING) {
            this.setAnimationState(ANIM_HARDEN_CAST);
            return;
        }
        if (this.attackAnimTicks > 0) {
            if (this.currentAttack == AttackType.VENOM && this.attackAnimTicks > AntarchySettings.emperorScorpionStingAnimTicks()) {
                this.setAnimationState(ANIM_IDLE);
            } else {
                this.setAnimationState(this.currentAttack == AttackType.CLAW ? ANIM_CLAW_ATTACK : ANIM_STING_ATTACK);
            }
            return;
        }
        if (this.getDeltaMovement().horizontalDistanceSqr() > WALK_ANIM_SPEED_SQR) {
            this.setAnimationState(ANIM_WALK);
            return;
        }
        this.setAnimationState(ANIM_IDLE);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= DEATH_ANIM_TICKS && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.EMPEROR_SCORPION_AMBIENT.get();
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
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("HardenPhase", this.hardenPhase.ordinal());
        output.putInt("HardenCooldownTicks", this.hardenCooldownTicks);
        output.putInt("HardenCastTicks", this.hardenCastTicks);
        output.putInt("HardenCastSpawnTicks", this.hardenCastSpawnTicks);
        output.putInt("HardenStateTicks", this.hardenStateTicks);
        output.putInt("HardenDurationTicks", this.hardenDurationTicks);
        output.putInt("HardenHealTicks", this.hardenHealTicks);
        output.putInt("HardenSummonedScorpions", this.hardenSummonedScorpions);
        output.putBoolean("HasTakenDamage", this.hasTakenDamage);
        output.putBoolean("PhaseTwo", this.phaseTwo);
        output.putInt("PhaseTransitionTicks", this.phaseTransitionTicks);
        output.putBoolean("EncounterActive", this.encounterActive);
        output.putBoolean("LeashReturning", this.leashReturning);
        output.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        if (this.encounterHome != null) {
            output.putInt("EncounterHomeX", this.encounterHome.getX());
            output.putInt("EncounterHomeY", this.encounterHome.getY());
            output.putInt("EncounterHomeZ", this.encounterHome.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setGlimmerEcho(input.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        input.getInt("HardenPhase").ifPresent(phaseOrdinal -> {
            HardenPhase[] phases = HardenPhase.values();
            this.setHardenPhase(phaseOrdinal >= 0 && phaseOrdinal < phases.length ? phases[phaseOrdinal] : HardenPhase.NONE);
        });
        input.getInt("HardenCooldownTicks").ifPresent(value -> this.hardenCooldownTicks = Math.min(value, Math.max(1, AntarchySettings.emperorScorpionHardenCooldownTicks())));
        input.getInt("HardenCastTicks").ifPresent(value -> this.hardenCastTicks = value);
        input.getInt("HardenCastSpawnTicks").ifPresent(value -> this.hardenCastSpawnTicks = value);
        input.getInt("HardenStateTicks").ifPresent(value -> this.hardenStateTicks = value);
        input.getInt("HardenDurationTicks").ifPresent(value -> this.hardenDurationTicks = value);
        input.getInt("HardenHealTicks").ifPresent(value -> this.hardenHealTicks = value);
        input.getInt("HardenSummonedScorpions").ifPresent(value -> this.hardenSummonedScorpions = value);
        this.hasTakenDamage = input.getBooleanOr("HasTakenDamage", this.hasTakenDamage);
        Optional<Integer> homeX = input.getInt("EncounterHomeX");
        Optional<Integer> homeY = input.getInt("EncounterHomeY");
        Optional<Integer> homeZ = input.getInt("EncounterHomeZ");
        if (homeX.isPresent() && homeY.isPresent() && homeZ.isPresent()) {
            this.encounterHome = new BlockPos(homeX.get(), homeY.get(), homeZ.get());
        }
        this.phaseTwo = input.getBooleanOr("PhaseTwo", false);
        this.phaseTransitionTicks = Math.max(0, Math.min(PHASE_TRANSITION_TICKS, input.getIntOr("PhaseTransitionTicks", 0)));
        this.encounterActive = input.getBooleanOr("EncounterActive", this.getHealth() < this.getMaxHealth());
        this.leashReturning = input.getBooleanOr("LeashReturning", false);
        this.resetAttackState();
        this.attackRecoveryTicks = 0;
        this.venomPressureTicks = 0;
        if (this.getHardenPhase() == HardenPhase.CASTING) {
            this.setHardenPhase(HardenPhase.NONE);
        }
        this.disengageTicks = 0;
        this.summonedScorpionIds.clear();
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
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide()) {
            this.encounter.discardOwnedScorpions();
        }
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
    }

    boolean isAttackLocked() {
        return this.attackAnimTicks > 0;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !this.leashReturning && this.encounter.isValidEncounterTarget(target) && super.canAttack(target);
    }

    private boolean shouldShowBossBar() {
        return this.getTarget() != null
                || this.isAttackLocked()
                || this.isHardenSequenceActive()
                || this.phaseTransitionTicks > 0
                || this.encounterActive;
    }

    public boolean isHardenSequenceActive() {
        return this.getHardenPhase() != HardenPhase.NONE;
    }

    public boolean isHardenedStateActive() {
        HardenPhase currentHardenPhase = this.getHardenPhase();
        return currentHardenPhase == HardenPhase.START
                || currentHardenPhase == HardenPhase.ACTIVE
                || currentHardenPhase == HardenPhase.END;
    }

    public boolean isHardened() {
        return this.getHardenPhase() == HardenPhase.ACTIVE;
    }

    public boolean shouldUseHardenTexture() {
        return this.getHardenPhase() == HardenPhase.START
                || this.getHardenPhase() == HardenPhase.ACTIVE
                || this.getHardenPhase() == HardenPhase.END;
    }

    boolean isActionBlocked() {
        return this.isHardenSequenceActive() || this.phaseTransitionTicks > 0;
    }

    boolean isWithinStrikeRange(double distSqr) {
        return distSqr <= CLAW_REACH * CLAW_REACH
                || (this.stingCooldownTicks <= 0 && distSqr <= STING_REACH * STING_REACH);
    }

    boolean canFireVenom(double distSqr) {
        return this.venomPressureTicks >= VENOM_PRESSURE_THRESHOLD_TICKS
                && this.venomCooldownTicks <= 0
                && this.attackRecoveryTicks <= 0
                && distSqr <= VENOM_MAX_RANGE * VENOM_MAX_RANGE;
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return this.distanceToSqr(target) <= STING_REACH * STING_REACH;
    }

    AttackType selectAttack(double distSqr) {
        boolean canClaw = this.clawCooldownTicks <= 0 && distSqr <= CLAW_REACH * CLAW_REACH;
        boolean canSting = this.stingCooldownTicks <= 0 && distSqr <= STING_REACH * STING_REACH;
        if (canClaw && canSting) {
            float stingChance = this.previousAttack == AttackType.CLAW ? 0.6F : this.previousAttack == AttackType.STING ? 0.2F : 0.35F;
            return this.random.nextFloat() < stingChance ? AttackType.STING : AttackType.CLAW;
        }
        if (canSting) {
            return AttackType.STING;
        }
        if (canClaw) {
            return AttackType.CLAW;
        }
        return AttackType.NONE;
    }

    enum AttackType {
        NONE,
        CLAW,
        STING,
        VENOM;

        private int animTicks() {
            return switch (this) {
                case CLAW -> AntarchySettings.emperorScorpionClawAnimTicks();
                case STING -> AntarchySettings.emperorScorpionStingAnimTicks();
                case VENOM -> AntarchySettings.emperorScorpionStingAnimTicks() + VENOM_AIM_TICKS;
                default -> 0;
            };
        }

        private int hitTick() {
            return switch (this) {
                case CLAW -> Math.clamp(AntarchySettings.emperorScorpionClawHitTick(), 1, Math.max(1, AntarchySettings.emperorScorpionClawAnimTicks()));
                case STING, VENOM -> Math.clamp(AntarchySettings.emperorScorpionStingHitTick(), 1, Math.max(1, AntarchySettings.emperorScorpionStingAnimTicks()));
                default -> 0;
            };
        }
    }

    enum HardenPhase {
        NONE,
        CASTING,
        START,
        ACTIVE,
        END
    }
}
