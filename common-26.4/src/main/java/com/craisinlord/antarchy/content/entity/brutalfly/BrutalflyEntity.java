package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class BrutalflyEntity extends Monster implements GeoEntity, GlimmerEcho {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation SPIT_ANIM = RawAnimation.begin().thenPlay("spit");
    private static final RawAnimation SWIPE_ANIM = RawAnimation.begin().thenPlay("swipe");
    private static final RawAnimation DEATH_ANIM = RawAnimation.begin().thenPlay("death");
    private static final RawAnimation COOCON_ANIM = RawAnimation.begin().thenPlay("Coocon");
    private static final RawAnimation COOCON_HIT_ANIM = RawAnimation.begin().thenPlay("Coocon_hit");
    private static final RawAnimation COOCON_IDLE_ANIM = RawAnimation.begin().thenLoop("Coocon_idle");
    private static final RawAnimation COOCON_HATCH_ANIM = RawAnimation.begin().thenPlay("Coocon_hatch");

    private static final EntityDataAccessor<Integer> ANIMATION_STATE =
            SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Boolean> IS_COCOONED =
            SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO =
            SynchedEntityData.defineId(BrutalflyEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int ANIM_IDLE = 0;
    static final int ANIM_FLY = 1;
    static final int ANIM_SPIT = 2;
    static final int ANIM_SWIPE = 3;
    private static final int ANIM_DEATH = 4;
    static final int ANIM_COCOON = 5;
    static final int ANIM_COCOON_HIT = 6;
    static final int ANIM_COCOON_IDLE = 7;
    static final int ANIM_COCOON_HATCH = 8;

    private static final int DEATH_ANIM_TICKS = 60;
    static final int SWIPE_TICKS = 30;
    private static final int SWIPE_LOCK_ELAPSED = 6;
    private static final int SWIPE_HIT_ELAPSED = 12;
    private static final int SWIPE_LUNGE_END_ELAPSED = 14;
    private static final double SWIPE_LUNGE_DISTANCE = 2.5D;
    private static final double SWIPE_REACH = 5.0D;
    private static final double SWIPE_ARC_COS = 0.2588D;
    private static final double SWIPE_REACH_BELOW = 3.0D;
    private static final double SWIPE_REACH_ABOVE = 1.5D;
    private static final double SWIPE_MAX_START_YAW_ERROR = 60.0D;
    private static final float SWIPE_KNOCKBACK = 2.8F;
    static final int DIVE_NONE = 0;
    static final int DIVE_TELEGRAPH = 1;
    static final int DIVE_ACTIVE = 2;
    static final int DIVE_RECOVERY = 3;
    private static final float PHASE_TWO_THRESHOLD = 0.70F;
    private static final float PHASE_THREE_THRESHOLD = 0.35F;
    private static final int PHASE_TRANSITION_TICKS = 30;
    private static final int PHASE_TRANSITION_CLIP_TICKS = 20;
    private static final double PHASE_SHOVE_RADIUS = 6.0D;
    private static final float PHASE_SHOVE_STRENGTH = 1.4F;
    static final double FLY_ACCELERATION = 0.045D;
    static final double FLY_ARRIVAL_RATE = 0.18D;
    private static final float YAW_COMBAT_STEP = 8.0F;
    private static final float YAW_COMMIT_STEP = 20.0F;
    private static final float YAW_PATROL_STEP = 6.0F;
    private static final float PITCH_STEP = 5.0F;
    private static final float MAX_PITCH = 35.0F;
    private static final int SIGHT_CHECK_INTERVAL_TICKS = 5;
    private static final int PURSUE_AFTER_UNSEEN_TICKS = 40;
    private static final int DISENGAGE_AFTER_UNSEEN_TICKS = 240;
    private static final int PATH_RETRY_TICKS = 20;
    private static final int PATH_FAILED_RETRY_TICKS = 40;
    private static final double TARGET_DROP_RANGE_SQR = 5184.0D;
    private static final double SWIPE_BENEATH_RANGE_SQR = 16.0D;
    private static final double SWIPE_BENEATH_BELOW = 4.0D;
    private static final double SWIPE_BENEATH_ABOVE = 2.0D;
    private static final double RANGE_FALLOFF_RATIO = 1.67D;
    private static final int RANGE_FEEDBACK_INTERVAL_TICKS = 20;
    private static final int COCOON_HIT_THRESHOLD = 5;
    private static final int COCOON_HIT_COOLDOWN_TICKS = 60;
    static final int COCOON_HIT_ANIM_TICKS = 30;
    private static final int BASE_XP_REWARD = 80;
    private static final int GLIMMER_XP_REWARD = BASE_XP_REWARD * 5;
    private static final double GLIMMER_ABANDON_RANGE = 48.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE,
            Antarchy.id("entities/brutalfly_glimmer"));

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    final ServerBossEvent bossEvent =
            new EntityLinkedServerBossEvent(this, this.getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);

    @Nullable
    Vec3 patrolTarget;
    int animationTicks;
    int spitWindupTicks;
    int spitCooldown = 50;
    private int meleeCooldown = 35;
    int diveCooldown = 80;
    private int deathAnimationTicks;
    double orbitAngle;
    double orbitRate;
    int orbitTargetId = -1;
    int orbitStuckTicks;
    @Nullable
    Vec3 orbitPoint;
    int noSightTicks;
    private int pathRetryTicks;
    boolean yawLocked;
    float lockedYaw;
    @Nullable
    private Vec3 swipeAnchor;
    int diveStage = DIVE_NONE;
    final Set<Integer> diveHits = new HashSet<>();
    private int phaseStage;
    private int phaseTransitionTicks;
    private int lastRangeFeedbackTick = -RANGE_FEEDBACK_INTERVAL_TICKS;
    private boolean spawnedDeathButterflies;

    @Nullable
    BlockPos anchorPos;
    int cocoonHits;
    int cocoonHitCooldownTicks;
    boolean isHatching;
    int cocoonAnimTicks;
    boolean pendingHatchAnim;
    int postCocoonInvulnerableTicks;
    boolean autoHatch;
    int autoHatchTicks;
    private int glimmerAbandonTicks;
    private final BrutalflyDiveAttack diveAttack = new BrutalflyDiveAttack(this);
    private final BrutalflySpitAttack spitAttack = new BrutalflySpitAttack(this);
    private final BrutalflyCocoon cocoon = new BrutalflyCocoon(this);
    final BrutalflyFlight flight = new BrutalflyFlight(this);

    public BrutalflyEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new BrutalflyMoveControl(this);
        this.xpReward = BASE_XP_REWARD;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.brutalflyHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.brutalflySwipeDamage())
                .add(Attributes.ARMOR, AntarchySettings.brutalflyArmor())
                .add(Attributes.ARMOR_TOUGHNESS, AntarchySettings.brutalflyArmorToughness())
                .add(Attributes.KNOCKBACK_RESISTANCE, AntarchySettings.brutalflyKnockbackResistance())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.brutalflyMovementSpeed())
                .add(Attributes.FLYING_SPEED, AntarchySettings.brutalflyFlyingSpeed())
                .add(Attributes.FOLLOW_RANGE, 72.0D);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnData) {
        double maxHealth = AntarchySettings.brutalflyHealth();
        double swipeDamage = AntarchySettings.brutalflySwipeDamage();
        if (this.isGlimmerEcho()) {
            maxHealth *= AntarchySettings.glimmerBrutalflyHealthMultiplier();
            swipeDamage *= AntarchySettings.glimmerBrutalflyDamageMultiplier();
        }
        Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(maxHealth);
        this.setHealth((float) maxHealth);
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(swipeDamage);
        this.setPersistenceRequired();
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIMATION_STATE, ANIM_IDLE);
        builder.define(IS_COCOONED, false);
        builder.define(GLIMMER_ECHO, false);
    }

    @Override
    protected void registerGoals() {
        HurtByTargetGoal hurtByTargetGoal = new HurtByTargetGoal(this);
        hurtByTargetGoal.setAlertOthers(BrutalflyEntity.class);
        hurtByTargetGoal.setUnseenMemoryTicks(DISENGAGE_AFTER_UNSEEN_TICKS + 20);
        this.targetSelector.addGoal(1, hurtByTargetGoal);
        NearestAttackableTargetGoal<Player> playerTargetGoal = new NearestAttackableTargetGoal<>(this, Player.class, true);
        playerTargetGoal.setUnseenMemoryTicks(DISENGAGE_AFTER_UNSEEN_TICKS + 20);
        this.targetSelector.addGoal(2, playerTargetGoal);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (IS_COCOONED.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public boolean isInWall() {
        return !this.isCocooned() && super.isInWall();
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        navigation.getNodeEvaluator().setCanPassDoors(true);
        navigation.setCanOpenDoors(false);
        return navigation;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (this.isCocooned()) {
            return;
        }
        super.customServerAiStep(level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<BrutalflyEntity>("main_controller", 0, state -> {
            if (state.controller().isPlayingTriggeredAnimation()) {
                return PlayState.CONTINUE;
            }
            int transitionTicks = this.isCocooned() ? 0 : 3;
            if (state.controller().getTransitionTicks() != transitionTicks) {
                state.controller().setTransitionTicks(transitionTicks);
                return state.controller().getCurrentRawAnimation() == null ? PlayState.STOP : PlayState.CONTINUE;
            }
            return switch (this.getAnimationState()) {
                case ANIM_SPIT -> state.setAndContinue(SPIT_ANIM);
                case ANIM_SWIPE -> state.setAndContinue(SWIPE_ANIM);
                case ANIM_DEATH -> state.setAndContinue(DEATH_ANIM);
                case ANIM_FLY -> state.setAndContinue(FLY_ANIM);
                case ANIM_COCOON -> state.setAndContinue(COOCON_ANIM);
                case ANIM_COCOON_HIT -> state.setAndContinue(COOCON_HIT_ANIM);
                case ANIM_COCOON_IDLE -> state.setAndContinue(COOCON_IDLE_ANIM);
                case ANIM_COCOON_HATCH -> state.setAndContinue(COOCON_HATCH_ANIM);
                default -> state.setAndContinue(IDLE_ANIM);
            };
        })
                .receiveTriggeredAnimations()
                .triggerableAnim("death", DEATH_ANIM)
                .triggerableAnim("Coocon", COOCON_ANIM)
                .triggerableAnim("Coocon_hit", COOCON_HIT_ANIM)
                .triggerableAnim("Coocon_idle", COOCON_IDLE_ANIM)
                .triggerableAnim("Coocon_hatch", COOCON_HATCH_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void tick() {
        super.tick();
        this.setNoGravity(true);

        if (this.level().isClientSide()) {
            if (!this.isCocooned()) {
                this.yBodyRot = this.getYRot();
                this.yHeadRot = this.getYRot();
            }
            return;
        }

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (this.isDeadOrDying()) {
            this.setAnimationState(ANIM_DEATH);
            return;
        }

        if (this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 3, 4);
            if (!this.isCocooned() && this.tickGlimmerAbandonment()) {
                return;
            }
        }

        if (this.isCocooned()) {
            this.cocoon.tickCocoon();
            return;
        }

        if (this.animationTicks > 0) {
            this.animationTicks--;
        }
        if (this.spitCooldown > 0) {
            this.spitCooldown--;
        }
        if (this.meleeCooldown > 0) {
            this.meleeCooldown--;
        }
        if (this.diveCooldown > 0) {
            this.diveCooldown--;
        }
        if (this.postCocoonInvulnerableTicks > 0) {
            this.postCocoonInvulnerableTicks--;
        }

        if (this.phaseTransitionTicks <= 0 && this.phaseStage < this.stageForHealth()) {
            this.beginPhaseTransition();
        }
        if (this.phaseTransitionTicks > 0) {
            this.tickPhaseTransition();
            this.updateBaseAnimationState();
            this.updateFlightRotation(this.getTarget());
            return;
        }

        if (this.spitWindupTicks > 0 && --this.spitWindupTicks == 0) {
            this.spitAttack.fireCurrentSpitPattern();
        }

        LivingEntity target = this.getTarget();
        if (target != null && !this.isValidCombatTarget(target)) {
            this.setTarget(null);
            target = null;
        }
        if (target == null && this.tickCount % 10 == 0) {
            Player nearbyPlayer = this.level().getNearestPlayer(this, 40.0D);
            if (nearbyPlayer != null && this.isValidCombatTarget(nearbyPlayer) && this.hasLineOfSight(nearbyPlayer)) {
                this.setTarget(nearbyPlayer);
                target = nearbyPlayer;
            }
        }

        if (this.diveStage != DIVE_NONE) {
            this.diveAttack.tickDive(target);
        } else if (this.getAnimationState() == ANIM_SWIPE && this.animationTicks > 0) {
            this.tickSwipe(target);
        } else {
            this.yawLocked = false;
            this.swipeAnchor = null;
            if (target != null) {
                this.tickCombat(target);
            } else {
                this.resetPursuitState();
                this.flight.tickPatrol();
            }
        }

        this.updateBaseAnimationState();
        this.updateFlightRotation(target);
    }

    private boolean isValidCombatTarget(LivingEntity target) {
        if (!target.isAlive() || target.level() != this.level() || !this.canAttack(target)
                || this.distanceToSqr(target) > TARGET_DROP_RANGE_SQR) {
            return false;
        }
        return !(target instanceof Player player) || (!player.isCreative() && !player.isSpectator());
    }

    public float getDamageScale() {
        double base = AntarchySettings.brutalflySwipeDamage();
        return base <= 0.0D ? 1.0F : (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) / base);
    }

    public boolean isCocooned() {
        return this.entityData.get(IS_COCOONED);
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        boolean becameGlimmer = glimmerEcho && !this.isGlimmerEcho();
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        if (becameGlimmer) {
            this.spitCooldown = this.scaledCooldown(this.spitCooldown);
            this.meleeCooldown = this.scaledCooldown(this.meleeCooldown);
            this.diveCooldown = this.scaledCooldown(this.diveCooldown);
        }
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

    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        if (!this.isGlimmerEcho()) {
            super.dropFromLootTable(level, damageSource, causedByPlayer);
            return;
        }
        this.dropFromLootTable(level, damageSource, causedByPlayer, GLIMMER_LOOT_TABLE);
    }

    int scaledCooldown(int ticks) {
        if (!this.isGlimmerEcho()) {
            return ticks;
        }
        return Math.max(10, (int) Math.round(ticks * AntarchySettings.glimmerBrutalflyCooldownMultiplier()));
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
    public EntityDimensions getDefaultDimensions(Pose pose) {
        if (isCocooned()) {
            return EntityDimensions.scalable(2.0F, 5.0F);
        }
        return super.getDefaultDimensions(pose);
    }

    public void setCocooned(boolean cocooned, @Nullable BlockPos anchor) {
        this.entityData.set(IS_COCOONED, cocooned);
        this.bossEvent.setVisible(!cocooned);
        this.anchorPos = anchor;
        this.refreshDimensions();
        if (cocooned) {
            this.cocoonHits = 0;
            this.cocoonHitCooldownTicks = 0;
            this.isHatching = false;
            this.pendingHatchAnim = false;
            this.setAnimationState(ANIM_COCOON);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= (1.0F - (float) AntarchySettings.bossMagicWardReductionFraction());
        }
        boolean bypassesInvulnerability = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (this.postCocoonInvulnerableTicks > 0 && !bypassesInvulnerability) {
            return false;
        }

        if (this.isCocooned() && !this.isHatching && !bypassesInvulnerability) {
            if (this.level().isClientSide() || this.cocoonHitCooldownTicks > 0 || !(source.getEntity() instanceof LivingEntity)) {
                return false;
            }
            this.hurtTime = this.hurtDuration;
            this.cocoonHits++;
            this.cocoonHitCooldownTicks = COCOON_HIT_COOLDOWN_TICKS;
            if (this.cocoonHits >= COCOON_HIT_THRESHOLD) {
                this.cocoon.startHatching();
            } else {
                this.setAnimationState(ANIM_COCOON_HIT);
                this.cocoonAnimTicks = COCOON_HIT_ANIM_TICKS;
            }
            SoundEvent hurtSound = this.getHurtSound(source);
            if (hurtSound != null) {
                this.playSound(hurtSound, this.getSoundVolume(), 1.0F);
            }
            return true;
        }
        if (!bypassesInvulnerability) {
            double fullRange = AntarchySettings.brutalflyDamageRange();
            float rangeMultiplier = BossCombatUtil.damageRangeMultiplier(this, source, fullRange, fullRange * RANGE_FALLOFF_RATIO);
            if (rangeMultiplier < 1.0F) {
                this.playRangeResistFeedback();
            }
            if (rangeMultiplier <= 0.0F) {
                return false;
            }
            amount *= rangeMultiplier;
        }
        return super.hurtServer(level, source, amount);
    }

    private void playRangeResistFeedback() {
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
    protected void actuallyHurt(ServerLevel level, DamageSource source, float amount) {
        float preHealth = this.getHealth();
        super.actuallyHurt(level, source, amount);
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || this.phaseTransitionTicks > 0 || this.phaseStage >= 2) {
            return;
        }
        float threshold = this.getMaxHealth() * (this.phaseStage == 0 ? PHASE_TWO_THRESHOLD : PHASE_THREE_THRESHOLD);
        if (preHealth > threshold && this.getHealth() <= threshold) {
            this.setHealth(threshold);
            this.beginPhaseTransition();
        }
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        if (super.isInvulnerableTo(level, source)) {
            return true;
        }
        return (this.postCocoonInvulnerableTicks > 0 || this.phaseTransitionTicks > 0)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    private int stageForHealth() {
        float healthRatio = this.getHealth() / this.getMaxHealth();
        if (healthRatio < PHASE_THREE_THRESHOLD) {
            return 2;
        }
        return healthRatio < PHASE_TWO_THRESHOLD ? 1 : 0;
    }

    private void beginPhaseTransition() {
        this.phaseStage = Math.min(2, this.phaseStage + 1);
        this.phaseTransitionTicks = PHASE_TRANSITION_TICKS;
        this.cancelActions();
        this.setAnimationState(ANIM_SPIT);
        this.animationTicks = PHASE_TRANSITION_CLIP_TICKS;
    }

    private void cancelActions() {
        this.diveStage = DIVE_NONE;
        this.diveHits.clear();
        this.yawLocked = false;
        this.swipeAnchor = null;
        this.spitWindupTicks = 0;
        this.animationTicks = 0;
        this.getNavigation().stop();
    }

    private void tickPhaseTransition() {
        if (this.phaseTransitionTicks == PHASE_TRANSITION_TICKS) {
            this.playSound(AntarchySoundEvents.BRUTALFLY_IDLE.get(), 3.0F, 0.6F);
            this.playSound(SoundEvents.PHANTOM_SWOOP, 2.5F, 0.7F);
            this.shoveNearbyEntities();
        }
        if (this.phaseTransitionTicks % 5 == 0 && this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.CLOUD), this.getX(), this.getY() + this.getBbHeight() * 0.5D, this.getZ(),
                    14, this.getBbWidth() * 0.7D, this.getBbHeight() * 0.5D, this.getBbWidth() * 0.7D, 0.06D);
        }
        this.phaseTransitionTicks--;
        if (this.phaseTransitionTicks <= 0) {
            this.spitCooldown = Math.max(this.spitCooldown, 20);
            this.meleeCooldown = Math.max(this.meleeCooldown, 20);
            this.diveCooldown = Math.min(this.diveCooldown, 40);
        }
    }

    private void shoveNearbyEntities() {
        AABB area = this.getBoundingBox().inflate(PHASE_SHOVE_RADIUS);
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area, this::isAttackableBySwing)) {
            double dx = entity.getX() - this.getX();
            double dz = entity.getZ() - this.getZ();
            if (dx * dx + dz * dz > PHASE_SHOVE_RADIUS * PHASE_SHOVE_RADIUS || !this.hasLineOfSight(entity)) {
                continue;
            }
            if (dx * dx + dz * dz < 1.0E-4D) {
                dx = this.random.nextDouble() - 0.5D;
                dz = this.random.nextDouble() - 0.5D;
            }
            entity.knockback(PHASE_SHOVE_STRENGTH, -dx, -dz, this.damageSources().mobAttack(this), 0.0F);
            entity.syncVelocity = true;
        }
    }

    boolean isAttackableBySwing(LivingEntity entity) {
        if (!entity.isAlive() || entity == this || entity instanceof BrutalflyEntity) {
            return false;
        }
        return !(entity instanceof Player player) || (!player.isCreative() && !player.isSpectator());
    }

    private void tickCombat(LivingEntity target) {
        FightPhase phase = this.getFightPhase();
        this.updateTargetSight(target);

        if (this.noSightTicks >= DISENGAGE_AFTER_UNSEEN_TICKS) {
            this.disengage();
            return;
        }

        if (this.getAnimationState() == ANIM_SPIT && this.animationTicks > 0) {
            this.flight.tickStrafeMovement(target, phase, 0.72D);
            return;
        }

        if (this.noSightTicks >= PURSUE_AFTER_UNSEEN_TICKS) {
            this.tickPursuit(target, phase);
            return;
        }

        if (this.getNavigation().isInProgress()) {
            this.getNavigation().stop();
        }
        this.flight.tickStrafeMovement(target, phase, phase.moveSpeed);

        if (this.meleeCooldown <= 0 && this.shouldSwipe(target, phase)) {
            this.startSwipe();
            return;
        }

        if (this.diveAttack.canStartDive(target)) {
            this.diveAttack.startDive();
            return;
        }

        if (this.spitAttack.canStartSpit(target)) {
            this.spitAttack.startSpit();
        }
    }

    void updateTargetSight(LivingEntity target) {
        if (target.getId() != this.orbitTargetId) {
            this.orbitTargetId = target.getId();
            this.noSightTicks = 0;
            this.orbitPoint = null;
            this.orbitRate = 0.0D;
            this.orbitAngle = Math.atan2(this.getZ() - target.getZ(), this.getX() - target.getX());
        }
        if (this.tickCount % SIGHT_CHECK_INTERVAL_TICKS == 0) {
            this.noSightTicks = this.hasLineOfSight(target) ? 0 : this.noSightTicks + SIGHT_CHECK_INTERVAL_TICKS;
        }
    }

    private void tickPursuit(LivingEntity target, FightPhase phase) {
        if (--this.pathRetryTicks <= 0) {
            boolean started = this.getNavigation().moveTo(target, phase.moveSpeed);
            this.pathRetryTicks = started ? PATH_RETRY_TICKS : PATH_FAILED_RETRY_TICKS;
        }
        if (!this.getNavigation().isInProgress()) {
            this.flight.tickStrafeMovement(target, phase, phase.moveSpeed);
        }
    }

    private void disengage() {
        this.playSound(SoundEvents.PHANTOM_AMBIENT, 2.5F, 0.7F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.CLOUD), this.getX(), this.getY() + this.getBbHeight() * 0.5D, this.getZ(),
                    12, this.getBbWidth() * 0.5D, this.getBbHeight() * 0.4D, this.getBbWidth() * 0.5D, 0.04D);
        }
        this.setTarget(null);
        this.getNavigation().stop();
        this.patrolTarget = null;
        this.resetPursuitState();
    }

    private void resetPursuitState() {
        this.noSightTicks = 0;
        this.pathRetryTicks = 0;
        this.orbitTargetId = -1;
        this.orbitPoint = null;
        this.orbitStuckTicks = 0;
    }

    private boolean shouldSwipe(LivingEntity target, FightPhase phase) {
        Vec3 localDelta = GravityRotationUtil.vecWorldToPlayer(target.position().subtract(this.position()), GravityApi.getGravityDirection(this));
        double horizontalDistanceSqr = new Vec3(localDelta.x, 0.0D, localDelta.z).lengthSqr();
        boolean beneathBoss = horizontalDistanceSqr <= SWIPE_BENEATH_RANGE_SQR
                && localDelta.y >= -SWIPE_BENEATH_BELOW
                && localDelta.y <= SWIPE_BENEATH_ABOVE;
        if (!beneathBoss && this.distanceToSqr(target) > phase.swipeRangeSqr) {
            return false;
        }
        return Math.abs(Mth.degreesDifference(this.getYRot(), this.yawTowards(target.position()))) <= SWIPE_MAX_START_YAW_ERROR
                && this.hasLineOfSight(target);
    }

    float yawTowards(Vec3 point) {
        return (float) (Mth.atan2(point.z - this.getZ(), point.x - this.getX()) * (180.0F / Math.PI)) - 90.0F;
    }

    private void startSwipe() {
        this.setAnimationState(ANIM_SWIPE);
        this.animationTicks = SWIPE_TICKS;
        this.meleeCooldown = SWIPE_TICKS + this.scaledCooldown(this.getFightPhase().nextMeleeCooldown(this.random));
        this.swipeAnchor = null;
        this.getNavigation().stop();
    }

    private void tickSwipe(@Nullable LivingEntity target) {
        int elapsed = SWIPE_TICKS - this.animationTicks;
        if (elapsed == SWIPE_LOCK_ELAPSED) {
            this.lockedYaw = target != null ? this.yawTowards(target.position()) : this.getYRot();
            this.yawLocked = true;
            Vec3 heading = Vec3.directionFromRotation(0.0F, this.lockedYaw);
            double lift = target != null ? Math.clamp(target.getY() - this.getY(), -1.5D, 1.5D) : 0.0D;
            Vec3 anchor = this.position().add(heading.x * SWIPE_LUNGE_DISTANCE, lift, heading.z * SWIPE_LUNGE_DISTANCE);
            this.swipeAnchor = this.flight.isFlightPointClear(anchor.x, anchor.y, anchor.z) ? anchor : null;
        }

        Vec3 anchor = this.swipeAnchor;
        if (anchor != null && elapsed >= SWIPE_LOCK_ELAPSED && elapsed < SWIPE_LUNGE_END_ELAPSED) {
            this.getMoveControl().setWantedPosition(anchor.x, anchor.y, anchor.z, 1.45D);
        }

        if (elapsed == SWIPE_HIT_ELAPSED) {
            this.performSwipeHit();
        }
    }

    private void performSwipeHit() {
        float swipeDamage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        boolean finalPhase = this.getFightPhase() == FightPhase.PHASE_THREE;
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.yawLocked ? this.lockedYaw : this.getYRot());
        AABB attackBox = this.getBoundingBox().inflate(SWIPE_REACH, SWIPE_REACH_BELOW, SWIPE_REACH);
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.8F);
        for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, attackBox, this::isAttackableBySwing)) {
            double offsetX = target.getX() - this.getX();
            double offsetZ = target.getZ() - this.getZ();
            double horizontal = Math.sqrt(offsetX * offsetX + offsetZ * offsetZ);
            if (horizontal - target.getBbWidth() * 0.5D > SWIPE_REACH) {
                continue;
            }
            if (horizontal > 1.0E-3D && (offsetX * forward.x + offsetZ * forward.z) / horizontal < SWIPE_ARC_COS) {
                continue;
            }
            if (target.getBoundingBox().maxY < this.getY() - SWIPE_REACH_BELOW
                    || target.getBoundingBox().minY > this.getBoundingBox().maxY + SWIPE_REACH_ABOVE
                    || !this.hasLineOfSight(target)) {
                continue;
            }

            DamageSource swipeSource = this.damageSources().mobAttack(this);
            if (!(this.level() instanceof ServerLevel serverLevel) || !target.hurtServer(serverLevel, swipeSource, swipeDamage)) {
                continue;
            }
            if (finalPhase) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1, false, true));
            }

            double dx = target.getX() - this.getX();
            double dz = target.getZ() - this.getZ();
            if (dx * dx + dz * dz < 1.0E-4D) {
                dx = this.random.nextDouble() - 0.5D;
                dz = this.random.nextDouble() - 0.5D;
            }
            target.knockback(SWIPE_KNOCKBACK, -dx, -dz, swipeSource, swipeDamage);
            target.setDeltaMovement(target.getDeltaMovement().add(GravityRotationUtil.vecPlayerToWorld(0.0D, 0.3D, 0.0D, GravityApi.getGravityDirection(this))));
        }
    }

    FightPhase getFightPhase() {
        return switch (this.phaseStage) {
            case 0 -> FightPhase.PHASE_ONE;
            case 1 -> FightPhase.PHASE_TWO;
            default -> FightPhase.PHASE_THREE;
        };
    }

    int getAnimationState() {
        return this.entityData.get(ANIMATION_STATE);
    }

    void setAnimationState(int animationState) {
        int previous = this.entityData.get(ANIMATION_STATE);
        if (previous != animationState) {
            this.entityData.set(ANIMATION_STATE, animationState);
            String trigger = switch (animationState) {
                case ANIM_DEATH -> "death";
                case ANIM_COCOON -> "Coocon";
                case ANIM_COCOON_HIT -> "Coocon_hit";
                case ANIM_COCOON_IDLE -> "Coocon_idle";
                case ANIM_COCOON_HATCH -> "Coocon_hatch";
                default -> null;
            };
            if (trigger != null) {
                this.triggerAnim("main_controller", trigger);
            }
            if (previous == ANIM_COCOON_IDLE && animationState != ANIM_COCOON_IDLE) {
                this.stopTriggeredAnim("main_controller", "Coocon_idle");
            }
            if (previous == ANIM_COCOON_HATCH && animationState != ANIM_COCOON_HATCH) {
                this.stopTriggeredAnim("main_controller", "Coocon_hatch");
            }
        }
    }

    private void updateBaseAnimationState() {
        if (this.isDeadOrDying()) {
            this.setAnimationState(ANIM_DEATH);
            return;
        }

        if (this.animationTicks > 0 && (this.getAnimationState() == ANIM_SPIT || this.getAnimationState() == ANIM_SWIPE)) {
            return;
        }

        if (this.onGround()) {
            this.setAnimationState(ANIM_IDLE);
        } else {
            this.setAnimationState(ANIM_FLY);
        }
    }

    private void updateFlightRotation(@Nullable LivingEntity target) {
        Vec3 movement = this.getDeltaMovement();
        float yaw = this.getYRot();
        if (this.yawLocked) {
            yaw = Mth.approachDegrees(yaw, this.lockedYaw, YAW_COMMIT_STEP);
        } else if (target != null) {
            yaw = Mth.approachDegrees(yaw, this.yawTowards(target.position()), YAW_COMBAT_STEP);
        } else if (movement.horizontalDistanceSqr() > 1.0E-3D) {
            float travelYaw = (float) (Mth.atan2(movement.z, movement.x) * (180.0F / Math.PI)) - 90.0F;
            yaw = Mth.approachDegrees(yaw, travelYaw, YAW_PATROL_STEP);
        }
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;

        float travelPitch = movement.lengthSqr() < 4.0E-4D
                ? 0.0F
                : (float) (-(Mth.atan2(movement.y, movement.horizontalDistance()) * (180.0F / Math.PI)));
        this.setXRot(Mth.approachDegrees(this.getXRot(), Math.clamp(travelPitch, -MAX_PITCH, MAX_PITCH), PITCH_STEP));
    }

    @Override
    protected void tickDeath() {
        this.deathAnimationTicks++;
        this.setDeltaMovement(Vec3.ZERO);
        if (this.level().isClientSide()) {
            return;
        }
        this.setAnimationState(ANIM_DEATH);

        if (!this.spawnedDeathButterflies && this.deathAnimationTicks >= DEATH_ANIM_TICKS - 10) {
            this.spawnDeathButterflies();
            this.spawnedDeathButterflies = true;
        }

        if (this.deathAnimationTicks >= DEATH_ANIM_TICKS) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(Entity.RemovalReason.KILLED);
            this.gameEvent(GameEvent.ENTITY_DIE);
        }
    }

    private void spawnDeathButterflies() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        int count = 5 + this.random.nextInt(6);
        for (int i = 0; i < count; i++) {
            var butterfly = AntarchyObjects.BUTTERFLY.get().create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
            if (butterfly == null) {
                continue;
            }

            butterfly.snapTo(
                    this.getX() + (this.random.nextDouble() - 0.5D) * 2.5D,
                    this.getY() + 1.0D + this.random.nextDouble() * 1.5D,
                    this.getZ() + (this.random.nextDouble() - 0.5D) * 2.5D,
                    this.random.nextFloat() * 360.0F,
                    0.0F
            );
            butterfly.setDeltaMovement(
                    (this.random.nextDouble() - 0.5D) * 0.35D,
                    0.12D + this.random.nextDouble() * 0.15D,
                    (this.random.nextDouble() - 0.5D) * 0.35D
            );
            GlimmerEchoes.markSummon(this, butterfly);
            serverLevel.addFreshEntity(butterfly);
        }
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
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
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        tag.putBoolean("IsCocooned", this.isCocooned());
        tag.putInt("CocoonHits", this.cocoonHits);
        tag.putInt("CocoonHitCooldown", this.cocoonHitCooldownTicks);
        tag.putBoolean("IsHatching", this.isHatching);
        tag.putBoolean("PendingHatchAnim", this.pendingHatchAnim);
        tag.putInt("CocoonAnimTicks", this.cocoonAnimTicks);
        tag.putInt("PostCocoonInvulnerableTicks", this.postCocoonInvulnerableTicks);
        tag.putBoolean("AutoHatch", this.autoHatch);
        tag.putInt("AutoHatchTicks", this.autoHatchTicks);
        tag.putInt("PhaseStage", this.phaseStage);
        tag.putInt("PhaseTransitionTicks", this.phaseTransitionTicks);
        if (this.anchorPos != null) {
            tag.putInt("AnchorX", this.anchorPos.getX());
            tag.putInt("AnchorY", this.anchorPos.getY());
            tag.putInt("AnchorZ", this.anchorPos.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        this.setGlimmerEcho(tag.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        this.phaseStage = tag.getInt("PhaseStage").isPresent() ? Math.clamp(tag.getIntOr("PhaseStage", 0), 0, 2) : this.stageForHealth();
        this.phaseTransitionTicks = Math.clamp(tag.getIntOr("PhaseTransitionTicks", 0), 0, PHASE_TRANSITION_TICKS);
        this.postCocoonInvulnerableTicks = Math.max(0, tag.getIntOr("PostCocoonInvulnerableTicks", 0));
        if (tag.getBooleanOr("IsCocooned", false)) {
            BlockPos anchor = null;
            if (tag.getInt("AnchorX").isPresent()) {
                anchor = new BlockPos(tag.getIntOr("AnchorX", 0), tag.getIntOr("AnchorY", 0), tag.getIntOr("AnchorZ", 0));
            } else {
                anchor = BlockPos.containing(this.getX(), this.getY() + 1.5D, this.getZ());
            }
            this.setCocooned(true, anchor);
            this.autoHatch = tag.getBooleanOr("AutoHatch", false) || this.isGlimmerEcho();
            this.autoHatchTicks = Math.max(0, tag.getIntOr("AutoHatchTicks", 0));
            this.cocoonHits = tag.getIntOr("CocoonHits", 0);
            this.cocoonHitCooldownTicks = tag.getIntOr("CocoonHitCooldown", 0);
            if (tag.getBooleanOr("IsHatching", false)) {
                this.isHatching = true;
                this.pendingHatchAnim = tag.getBooleanOr("PendingHatchAnim", false);
                this.cocoonAnimTicks = Math.max(0, tag.getIntOr("CocoonAnimTicks", 0));
                this.setAnimationState(this.pendingHatchAnim ? ANIM_COCOON_HIT : ANIM_COCOON_HATCH);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.BRUTALFLY_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.BRUTALFLY_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.4F;
    }

    enum FightPhase {
        PHASE_ONE(0.95D, 24, 34, 7.0D, 9.0D, 3.5D, 4.6D, 22.0D),
        PHASE_TWO(1.12D, 18, 28, 5.3D, 7.0D, 2.4D, 3.2D, 19.0D),
        PHASE_THREE(1.28D, 14, 22, 3.8D, 5.4D, 1.3D, 2.1D, 26.0D);

        final double moveSpeed;
        final int minStrafeTicks;
        final int maxStrafeTicks;
        final double minRadius;
        final double maxRadius;
        final double minHeight;
        final double maxHeight;
        final double swipeRangeSqr;

        FightPhase(double moveSpeed, int minStrafeTicks, int maxStrafeTicks, double minRadius, double maxRadius, double minHeight, double maxHeight, double swipeRange) {
            this.moveSpeed = moveSpeed;
            this.minStrafeTicks = minStrafeTicks;
            this.maxStrafeTicks = maxStrafeTicks;
            this.minRadius = minRadius;
            this.maxRadius = maxRadius;
            this.minHeight = minHeight;
            this.maxHeight = maxHeight;
            this.swipeRangeSqr = swipeRange;
        }

        int nextSpitCooldown(RandomSource random) {
            return switch (this) {
                case PHASE_ONE -> 70 + random.nextInt(26);
                case PHASE_TWO -> 42 + random.nextInt(19);
                case PHASE_THREE -> 26 + random.nextInt(15);
            };
        }

        int nextMeleeCooldown(RandomSource random) {
            return switch (this) {
                case PHASE_ONE -> 42 + random.nextInt(10);
                case PHASE_TWO -> 30 + random.nextInt(8);
                case PHASE_THREE -> 20 + random.nextInt(7);
            };
        }

        int nextDiveCooldown(RandomSource random) {
            return switch (this) {
                case PHASE_ONE -> 180 + random.nextInt(61);
                case PHASE_TWO -> 130 + random.nextInt(41);
                case PHASE_THREE -> 90 + random.nextInt(31);
            };
        }
    }
}
