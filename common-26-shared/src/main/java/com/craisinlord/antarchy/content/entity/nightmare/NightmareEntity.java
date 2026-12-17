package com.craisinlord.antarchy.content.entity.nightmare;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.ConfiguredMobSpawnUtil;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.NearestFirstTargetGoal;
import com.craisinlord.antarchy.content.entity.SteadfastMonster;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.craisinlord.anthology.shake.client.CameraShake;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class NightmareEntity extends SteadfastMonster implements GeoEntity {
    private static final EntityDataAccessor<Integer> ANIMATION_STATE = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTIVE_SPECIAL_ANIMATION = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ROARING = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PHASE_TWO = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PHASE_TWO_TEXTURE = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PHASE_TRANSITIONING = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> BODY_PITCH = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> FACE_GLOW = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.BOOLEAN);

    private static final String TARGETLESS_TICKS_KEY = "TargetlessTicks";
    private static final String PHASE_TWO_KEY = "PhaseTwo";
    private static final String PHASE_TWO_TEXTURE_KEY = "PhaseTwoTexture";
    private static final String PHASE_TRANSITIONING_KEY = "PhaseTransitioning";
    private static final String PHASE_TRANSITION_TICKS_KEY = "PhaseTransitionTicks";
    private static final String PENDING_PHASE_TRANSITION_KEY = "PendingPhaseTransition";

    private static final int ANIM_IDLE = 0;
    private static final int ANIM_WALK = 1;
    private static final int ANIM_FLY = 2;
    private static final int SPECIAL_NONE = 0;
    static final int SPECIAL_ATTACK = 1;
    static final int SPECIAL_ATTACK_P2 = 2;
    static final int SPECIAL_FLY_ATTACK = 3;
    static final int SPECIAL_FLY_ATTACK_P2 = 4;
    static final int SPECIAL_ROAR = 5;
    static final int SPECIAL_ROAR_P2 = 6;
    private static final int SPECIAL_PHASE_TWO = 7;
    static final int SPECIAL_PORTAL_ENTER = 8;
    static final int SPECIAL_PORTAL_EXIT = 9;
    private static final int SPECIAL_DEATH = 10;
    private static final int DEATH_TICKS = 36;
    private static final int DEATH_FALL_LIMIT_TICKS = 200;
    private static final int MIN_AIRBORNE_TICKS_FOR_FLY_ANIM = 4;
    private static final int WEAKNESS_TICKS = 100;
    private static final int BLOCK_BREAK_TICKS = 10;
    private static final int PENDING_PHASE_TIMEOUT_TICKS = 100;
    private static final int TARGET_MEMORY_TICKS = 240;
    private static final int TARGET_HOLD_TICKS = 60;
    private static final int WING_BEAT_TICKS = 44;
    static final float FLIGHT_TURN_DEGREES = 7.0F;
    static final float GROUND_TURN_DEGREES = 12.0F;
    private static final float GROUND_FACE_TURN_DEGREES = 8.0F;
    static final float HEAD_YAW_DEGREES = 20.0F;
    static final float HEAD_PITCH_DEGREES = 15.0F;
    private static final float MAX_BODY_PITCH_DEGREES = 40.0F;
    private static final double GROUND_FACE_RANGE_SQR = 64.0D;
    static final double FLIGHT_ARRIVAL_SPEED_SCALE = 0.22D;
    static final double FLIGHT_ACCEL_SCALE = 1.5D;
    private static final int PHASE_TWO_TRANSITION_TICKS = 80;
    private static final int PHASE_TWO_TEXTURE_SWAP_TICKS = 53;

    static final double PATROL_SPEED = 0.34D;
    static final double GROUND_APPROACH_SPEED = 0.82D;
    private static final double PHASE_TWO_HEALTH_FRACTION = 0.5D;
    private static final double ANIMATION_MOVEMENT_THRESHOLD_SQR = 0.01D;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation PHASE_TWO_IDLE_ANIM = RawAnimation.begin().thenLoop("idle_P2");
    private static final RawAnimation PHASE_TWO_WALK_ANIM = RawAnimation.begin().thenLoop("walk_P2");
    private static final RawAnimation PHASE_TWO_FLY_ANIM = RawAnimation.begin().thenLoop("fly_P2");
    private static final String LOCOMOTION_CONTROLLER = "main_controller";
    private static final int LOCOMOTION_TRANSITION_TICKS = 5;
    private static final String SPECIAL_CONTROLLER = "special_controller";
    private static final String SPECIAL_ATTACK_TRIGGER = "attack";
    private static final String SPECIAL_ATTACK_P2_TRIGGER = "attack_P2";
    private static final String SPECIAL_FLY_ATTACK_TRIGGER = "attack2";
    private static final String SPECIAL_FLY_ATTACK_P2_TRIGGER = "attack2_P2";
    private static final String SPECIAL_ROAR_TRIGGER = "roar";
    private static final String SPECIAL_ROAR_P2_TRIGGER = "roar_P2";
    private static final String SPECIAL_PHASE_TWO_TRIGGER = "phase2";
    private static final String SPECIAL_PORTAL_ENTER_TRIGGER = "portal_enter";
    private static final String SPECIAL_PORTAL_EXIT_TRIGGER = "portal_out";
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation ATTACK_P2_ANIM = RawAnimation.begin().thenPlay("attack_P2");
    private static final RawAnimation FLY_ATTACK_ANIM = RawAnimation.begin().thenPlay("attack2");
    private static final RawAnimation FLY_ATTACK_P2_ANIM = RawAnimation.begin().thenPlay("attack2_P2");
    private static final RawAnimation ROAR_ANIM = RawAnimation.begin().thenPlay("roar");
    private static final RawAnimation ROAR_P2_ANIM = RawAnimation.begin().thenPlay("roar_P2");
    private static final RawAnimation PHASE_TWO_TRANSITION_ANIM = RawAnimation.begin().thenPlay("phase2");
    private static final RawAnimation PORTAL_ENTER_ANIM = RawAnimation.begin().thenPlay("portal_enter");
    private static final RawAnimation PORTAL_EXIT_ANIM = RawAnimation.begin().thenPlay("portal_out");
    private static final RawAnimation DEATH_ANIM = RawAnimation.begin().thenPlayAndHold("death");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private int pendingPhaseTicks;
    private int targetHoldTicks;
    private float clientBodyPitch;
    private float clientBodyPitchO;
    private int targetlessTicks;
    private int airborneTicks;
    private int groundMoveTicks;
    private int wingFlapCooldown;
    private int blockBreakCooldown;
    private int phaseTransitionTicks;
    int portalAttackTicks;
    int portalTravelTicks;
    private boolean pendingPhaseTransition;
    private int lastTriggeredSpecialAnimation = SPECIAL_NONE;
    private boolean diedInAir;
    private int fallTicks;
    final NightmareFight fight = new NightmareFight(this);

    public NightmareEntity(EntityType<? extends NightmareEntity> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new NightmareMoveControl(this);
        this.xpReward = 25;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.nightmareHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.nightmareAttackDamage())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.nightmareMovementSpeed())
                .add(Attributes.FLYING_SPEED, 0.375D)
                .add(Attributes.STEP_HEIGHT, 1.1D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75D)
                .add(Attributes.ARMOR, AntarchySettings.nightmareMobArmor())
                .add(Attributes.ARMOR_TOUGHNESS, AntarchySettings.nightmareMobArmorToughness());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            EntitySpawnReason spawnReason, SpawnGroupData spawnData) {
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.nightmareHealth());
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    public static boolean canSpawn(EntityType<NightmareEntity> entityType, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.TRIAL_SPAWNER) {
            return level.getDifficulty() != Difficulty.PEACEFUL;
        }
        boolean posEmpty = level.isEmptyBlock(pos);
        boolean floorSpawn = level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) && level.isEmptyBlock(pos.above());
        boolean ceilingSpawn = level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN) && level.isEmptyBlock(pos.below());
        return level.getDifficulty() != Difficulty.PEACEFUL && posEmpty && (floorSpawn || ceilingSpawn);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIMATION_STATE, ANIM_IDLE);
        builder.define(ACTIVE_SPECIAL_ANIMATION, SPECIAL_NONE);
        builder.define(ROARING, false);
        builder.define(PHASE_TWO, false);
        builder.define(PHASE_TWO_TEXTURE, false);
        builder.define(PHASE_TRANSITIONING, false);
        builder.define(BODY_PITCH, 0.0F);
        builder.define(FACE_GLOW, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new NightmarePhaseTransitionGoal());
        this.goalSelector.addGoal(2, new NightmareFightGoal());
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(9, new NightmareWanderGoal(this));
        this.targetSelector.addGoal(1, new NightmareHurtByTargetGoal().setAlertOthers().setUnseenMemoryTicks(TARGET_MEMORY_TICKS));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (entity, level) -> this.canTargetEntity(entity)).setUnseenMemoryTicks(TARGET_MEMORY_TICKS));
        this.targetSelector.addGoal(3, new NearestFirstTargetGoal<>(this, Mob.class, 10, true, false, (entity, level) -> this.canTargetEntity(entity)).setUnseenMemoryTicks(TARGET_MEMORY_TICKS));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<NightmareEntity>(LOCOMOTION_CONTROLLER, LOCOMOTION_TRANSITION_TICKS, this::mainAnimController));
        controllers.add(new AnimationController<NightmareEntity>(SPECIAL_CONTROLLER, 0, state -> PlayState.STOP)
                .triggerableAnim(SPECIAL_ATTACK_TRIGGER, ATTACK_ANIM)
                .triggerableAnim(SPECIAL_ATTACK_P2_TRIGGER, ATTACK_P2_ANIM)
                .triggerableAnim(SPECIAL_FLY_ATTACK_TRIGGER, FLY_ATTACK_ANIM)
                .triggerableAnim(SPECIAL_FLY_ATTACK_P2_TRIGGER, FLY_ATTACK_P2_ANIM)
                .triggerableAnim(SPECIAL_ROAR_TRIGGER, ROAR_ANIM)
                .triggerableAnim(SPECIAL_ROAR_P2_TRIGGER, ROAR_P2_ANIM)
                .triggerableAnim(SPECIAL_PHASE_TWO_TRIGGER, PHASE_TWO_TRANSITION_ANIM)
                .triggerableAnim(SPECIAL_PORTAL_ENTER_TRIGGER, PORTAL_ENTER_ANIM)
                .triggerableAnim(SPECIAL_PORTAL_EXIT_TRIGGER, PORTAL_EXIT_ANIM)
                .triggerableAnim("death", DEATH_ANIM));
    }

    private PlayState mainAnimController(AnimationTest<NightmareEntity> state) {
        if (this.shouldBlockLocomotionAnimation()) {
            state.controller().reset();
            return PlayState.STOP;
        }
        int animState = this.getAnimationState();
        state.controller().setAnimationSpeed(animState == ANIM_FLY ? 0.45D : 1.0D);
        boolean phaseTwo = this.isPhaseTwo();
        return switch (animState) {
            case ANIM_WALK -> state.setAndContinue(phaseTwo ? PHASE_TWO_WALK_ANIM : WALK_ANIM);
            case ANIM_FLY -> state.setAndContinue(phaseTwo ? PHASE_TWO_FLY_ANIM : FLY_ANIM);
            default -> state.setAndContinue(phaseTwo ? PHASE_TWO_IDLE_ANIM : IDLE_ANIM);
        };
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation navigation = new GroundPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.getNodeEvaluator().setCanPassDoors(true);
        return navigation;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide()) {
            this.syncSpecialAnimationTrigger();
            this.tickClientParticles();
            this.tickClientAnimationSpeed();
            this.clientBodyPitchO = this.clientBodyPitch;
            this.clientBodyPitch = Mth.approachDegrees(this.clientBodyPitch, this.entityData.get(BODY_PITCH), 4.0F);
            if (this.isRoaring()) {
                CameraShake.register(
                        this,
                        32.0D,
                        1.35F,
                        this::isRoaring
                );
            }
            return;
        }

        if (this.isDeadOrDying()) {
            this.setBodyPitch(0.0F);
            return;
        }

        this.setNoGravity(!this.pendingPhaseTransition && !this.isPhaseTransitioning() && this.fight.wantsFlight());

        this.airborneTicks = this.onGround() ? 0 : this.airborneTicks + 1;
        if (this.blockBreakCooldown > 0) this.blockBreakCooldown--;
        if (this.portalTravelTicks > 0) this.portalTravelTicks--;
        if (this.targetHoldTicks > 0) this.targetHoldTicks--;

        LivingEntity target = this.getTarget();
        if (!this.canTargetEntity(target)) {
            this.setTarget(null);
            target = null;
        }
        if (target == null) {
            this.targetlessTicks++;
        } else {
            this.targetlessTicks = 0;
        }

        if (this.pendingPhaseTransition) {
            this.tickPendingPhaseTransition(target);
        }

        if (this.isPhaseTransitioning()) {
            this.tickPhaseTransition(target);
        } else if (!this.pendingPhaseTransition) {
            if (target != null) {
                this.fight.tick(target);
            } else if (this.fight.busy()) {
                this.fight.cancel();
            }
        }

        this.updateAnimationState();
        this.syncSpecialAnimationTrigger();
        this.updateFacing(target);
        this.updateBodyPitch();
    }

    private void tickClientAnimationSpeed() {
        var manager = this.geoCache.getManagerForId(this.getId());
        var controller = manager.getAnimationControllers().get(SPECIAL_CONTROLLER);
        if (controller != null) {
            controller.setAnimationSpeed(this.isPhaseTwo() && !this.isPhaseTransitioning() && this.getActiveSpecialAnimation() != SPECIAL_DEATH ? 1.15D : 1.0D);
        }
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && target != this.getTarget()) {
            this.targetHoldTicks = TARGET_HOLD_TICKS;
        }
        super.setTarget(target);
    }

    public float getBodyPitch(float partialTick) {
        return Mth.lerp(partialTick, this.clientBodyPitchO, this.clientBodyPitch);
    }

    private void setBodyPitch(float pitch) {
        if (Math.abs(this.entityData.get(BODY_PITCH) - pitch) >= 1.5F || (pitch == 0.0F && this.entityData.get(BODY_PITCH) != 0.0F)) {
            this.entityData.set(BODY_PITCH, pitch);
        }
    }

    private void updateBodyPitch() {
        if (this.fight.pitch != null) {
            this.setBodyPitch(this.fight.pitch);
            return;
        }
        if (!this.isNoGravity()) {
            this.setBodyPitch(0.0F);
            return;
        }
        Vec3 velocity = this.toLocal(this.getDeltaMovement());
        if (velocity.lengthSqr() < 0.01D) {
            this.setBodyPitch(0.0F);
            return;
        }
        float pitch = (float) (Mth.atan2(velocity.y, velocity.horizontalDistance()) * (180.0D / Math.PI));
        this.setBodyPitch(Math.clamp(pitch, -MAX_BODY_PITCH_DEGREES, MAX_BODY_PITCH_DEGREES));
    }

    boolean isAttackBusy() {
        return this.fight.busy();
    }

    void setFaceGlow(boolean glow) {
        if (this.entityData.get(FACE_GLOW) != glow) {
            this.entityData.set(FACE_GLOW, glow);
        }
    }

    public boolean isFaceGlowing() {
        return this.entityData.get(FACE_GLOW);
    }

    void faceDirection(Vec3 worldDirection) {
        Vec3 local = this.toLocalPlane(worldDirection);
        if (local.lengthSqr() < 1.0E-6D) {
            return;
        }
        float yaw = (float) (Mth.atan2(local.z, local.x) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
    }

    float biteDamage(LivingEntity victim, float scale) {
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * scale;
        return victim.hasEffect(AntarchyObjects.DREAD.get()) ? damage * NightmareFight.DREAD_BITE : damage;
    }

    boolean isCombatLocked() {
        return this.isPhaseTransitioning() || this.pendingPhaseTransition;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isEffectiveAi() && this.isNoGravity()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.91D));
            return;
        }
        super.travel(travelVector);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= (1.0F - (float) AntarchySettings.bossMagicWardReductionFraction());
        }
        boolean bypassesProtection = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!bypassesProtection && (this.isCombatLocked() || this.portalTravelTicks > 0)) {
            return false;
        }
        if (!bypassesProtection && !this.isPhaseTwo() && amount > 0.0F) {
            float threshold = (float) (this.getMaxHealth() * PHASE_TWO_HEALTH_FRACTION);
            float mitigated = this.estimateMitigatedDamage(source, BossCombatUtil.cappedMagicBurst(this, source, amount));
            if (this.getHealth() > threshold && this.getHealth() - mitigated <= threshold) {
                float clampedAmount = this.getHealth() - threshold;
                boolean hurt = clampedAmount > 0.0F && super.hurtServer(level, source, clampedAmount);
                if (hurt || clampedAmount <= 0.0F) {
                    this.setHealth(threshold);
                    this.beginPhaseTransitionSequence();
                    return true;
                }
                return false;
            }
        }
        return super.hurtServer(level, source, amount);
    }

    private float estimateMitigatedDamage(DamageSource source, float amount) {
        float result = amount;
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            result = CombatRules.getDamageAfterAbsorb(this, result, source, (float) this.getArmorValue(), (float) this.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        }
        if (source.is(DamageTypeTags.BYPASSES_EFFECTS) || source.is(DamageTypeTags.BYPASSES_RESISTANCE)) {
            return result;
        }
        MobEffectInstance resistance = this.getEffect(MobEffects.RESISTANCE);
        if (resistance != null) {
            result = Math.max(result * (1.0F - (resistance.getAmplifier() + 1) * 0.2F), 0.0F);
        }
        return result;
    }

    @Override
    public boolean doHurtTarget(ServerLevel serverLevel, Entity target) {
        if (!(target instanceof LivingEntity livingTarget)) {
            return false;
        }
        boolean hurt = livingTarget.hurtServer(serverLevel, AntarchyDamageSources.nightmareMauling(serverLevel, this), this.biteDamage(livingTarget, 1.0F));
        if (hurt) {
            this.playNightmareBiteSound();
            this.applyNightmareStrikeEffects(livingTarget);
        }
        return hurt;
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public void lavaHurt() {
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return source.is(DamageTypes.DROWN) || super.isInvulnerableTo(level, source);
    }

    @Override
    protected boolean shrugsOff(MobEffectInstance effectInstance) {
        return effectInstance.getEffect() == MobEffects.WITHER;
    }

    @Override
    protected boolean landsHard() {
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return this.canTargetEntity(target) && super.canAttack(target);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.NIGHTMARE_IDLE.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.NIGHTMARE_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.25F;
    }

    @Override
    public float getVoicePitch() {
        return 0.75F + this.random.nextFloat() * 0.1F;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt(TARGETLESS_TICKS_KEY, this.targetlessTicks);
        output.putInt("AirborneTicks", this.airborneTicks);
        output.putBoolean(PHASE_TWO_KEY, this.isPhaseTwo());
        output.putBoolean(PHASE_TWO_TEXTURE_KEY, this.hasPhaseTwoTexture());
        output.putBoolean(PHASE_TRANSITIONING_KEY, this.isPhaseTransitioning());
        output.putInt(PHASE_TRANSITION_TICKS_KEY, this.phaseTransitionTicks);
        output.putBoolean(PENDING_PHASE_TRANSITION_KEY, this.pendingPhaseTransition);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.targetlessTicks = input.getIntOr(TARGETLESS_TICKS_KEY, 0);
        this.airborneTicks = input.getIntOr("AirborneTicks", 0);
        this.setPhaseTwo(input.getBooleanOr(PHASE_TWO_KEY, false));
        this.setPhaseTwoTexture(input.read(PHASE_TWO_TEXTURE_KEY, Codec.BOOL).orElse(this.isPhaseTwo() && !this.isPhaseTransitioning()));
        this.setPhaseTransitioning(input.getBooleanOr(PHASE_TRANSITIONING_KEY, false));
        this.phaseTransitionTicks = input.getIntOr(PHASE_TRANSITION_TICKS_KEY, 0);
        this.pendingPhaseTransition = input.getBooleanOr(PENDING_PHASE_TRANSITION_KEY, false);
        this.setActiveSpecialAnimation(this.isPhaseTransitioning() ? SPECIAL_PHASE_TWO : SPECIAL_NONE);
        this.setInvisible(false);
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide()) {
            this.fight.cancel();
            this.portalTravelTicks = 0;
            this.phaseTransitionTicks = 0;
            this.setPhaseTransitioning(false);
            this.pendingPhaseTransition = false;
            this.clearActiveSpecialAnimation();
            this.setRoaring(false);
            this.setFaceGlow(false);
            this.setNoGravity(false);
            this.setInvisible(false);
            this.getNavigation().stop();
            this.diedInAir = !this.onGround();
            if (this.diedInAir) {
                this.setAnimationState(ANIM_FLY);
            }
        }
        super.die(damageSource);
    }

    @Override
    protected void tickDeath() {
        this.setNoGravity(false);
        if (!this.onGround() && this.fallTicks < DEATH_FALL_LIMIT_TICKS) {
            this.fallTicks++;
            Vec3 fall = this.getDeltaMovement().multiply(0.8D, 1.0D, 0.8D);
            this.setDeltaMovement(this.toWorld(new Vec3(0, -0.08D, 0)).add(fall));
            this.needsSync = true;
            return;
        }
        this.setDeltaMovement(Vec3.ZERO);
        this.deathTime++;
        if (this.deathTime == 1 && !this.level().isClientSide()) {
            this.selectSpecialAnimation(SPECIAL_DEATH);
            if (this.fallTicks > 0) {
                this.playSound(SoundEvents.GENERIC_BIG_FALL, 1.4F, 0.6F);
            }
        }
        if (this.deathTime == 18 && this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(AntarchyObjects.NIGHTMARE_FIRE_FLAME.get(), this.getX(), this.getY() + 1.4D, this.getZ(), 40, 1.4D, 0.6D, 1.4D, 0.05D);
        }
        if (this.deathTime >= DEATH_TICKS && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    public float glowFade(float partialTick) {
        if (!this.isDeadOrDying()) {
            return 0.0F;
        }
        return Math.clamp((this.deathTime + partialTick - 6.0F) / 20.0F, 0.0F, 1.0F);
    }

    public boolean isRoaring() {
        return this.entityData.get(ROARING);
    }

    public int getAnimationState() {
        return this.entityData.get(ANIMATION_STATE);
    }

    public void setArchivePreviewFlying() {
        this.setAnimationState(ANIM_FLY);
    }

    public int getActiveSpecialAnimation() {
        return this.entityData.get(ACTIVE_SPECIAL_ANIMATION);
    }

    public boolean isPhaseTwo() {
        return this.entityData.get(PHASE_TWO);
    }

    public boolean hasPhaseTwoTexture() {
        return this.entityData.get(PHASE_TWO_TEXTURE);
    }

    public boolean isPhaseTransitioning() {
        return this.entityData.get(PHASE_TRANSITIONING);
    }

    void setRoaring(boolean roaring) {
        this.entityData.set(ROARING, roaring);
    }

    private void setAnimationState(int animationState) {
        if (this.entityData.get(ANIMATION_STATE) != animationState) {
            this.entityData.set(ANIMATION_STATE, animationState);
        }
    }

    private void setActiveSpecialAnimation(int specialAnimation) {
        if (this.entityData.get(ACTIVE_SPECIAL_ANIMATION) != specialAnimation) {
            this.entityData.set(ACTIVE_SPECIAL_ANIMATION, specialAnimation);
        }
    }

    private void setPhaseTwo(boolean phaseTwo) {
        this.entityData.set(PHASE_TWO, phaseTwo);
    }

    private void setPhaseTwoTexture(boolean phaseTwoTexture) {
        this.entityData.set(PHASE_TWO_TEXTURE, phaseTwoTexture);
    }

    private void setPhaseTransitioning(boolean phaseTransitioning) {
        this.entityData.set(PHASE_TRANSITIONING, phaseTransitioning);
    }

    private void beginPhaseTransitionSequence() {
        this.pendingPhaseTicks = 0;
        this.fight.cancel();
        this.portalTravelTicks = 0;
        this.pendingPhaseTransition = !this.onGround();
        this.getNavigation().stop();
        this.setRoaring(false);
        this.setInvisible(false);
        this.setNoGravity(false);
        if (this.pendingPhaseTransition) {
            Vec3 fall = this.getDeltaMovement();
            this.setDeltaMovement(fall.x * 0.25D, Math.min(fall.y, 0.0D) - 0.08D, fall.z * 0.25D);
            this.clearActiveSpecialAnimation();
            return;
        }
        this.startPhaseTransition();
    }

    private void startPhaseTransition() {
        this.setPhaseTwo(true);
        this.setPhaseTwoTexture(false);
        this.setPhaseTransitioning(true);
        this.pendingPhaseTransition = false;
        this.pendingPhaseTicks = 0;
        this.fight.cancel();
        this.selectSpecialAnimation(SPECIAL_PHASE_TWO);
        this.phaseTransitionTicks = PHASE_TWO_TRANSITION_TICKS;
        this.portalTravelTicks = 0;
        this.getNavigation().stop();
        this.setRoaring(false);
        this.setInvisible(false);
        this.setDeltaMovement(Vec3.ZERO);
        this.setNoGravity(false);
        this.playSound(AntarchySoundEvents.NIGHTMARE_ROAR.get(), 2.2F, 0.68F + this.random.nextFloat() * 0.06F);
    }

    private void tickPendingPhaseTransition(@Nullable LivingEntity target) {
        this.getNavigation().stop();
        this.setNoGravity(false);
        this.clearActiveSpecialAnimation();
        if (target != null) {
            this.getLookControl().setLookAt(target, HEAD_YAW_DEGREES, HEAD_PITCH_DEGREES);
        }
        if (!this.onGround() && ++this.pendingPhaseTicks < PENDING_PHASE_TIMEOUT_TICKS) {
            Vec3 fall = this.getDeltaMovement();
            this.setDeltaMovement(fall.x * 0.35D, Math.min(fall.y, 0.0D) - 0.08D, fall.z * 0.35D);
            this.needsSync = true;
            return;
        }
        this.setDeltaMovement(Vec3.ZERO);
        this.startPhaseTransition();
    }

    private void tickPhaseTransition(@Nullable LivingEntity target) {
        this.getNavigation().stop();
        this.setNoGravity(false);
        if (!this.onGround()) {
            Vec3 fall = this.getDeltaMovement();
            this.setDeltaMovement(fall.x * 0.2D, Math.min(fall.y, 0.0D) - 0.08D, fall.z * 0.2D);
            this.needsSync = true;
        } else {
            this.setDeltaMovement(Vec3.ZERO);
        }
        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0D);
        if (target != null) {
            this.getLookControl().setLookAt(target, HEAD_YAW_DEGREES, HEAD_PITCH_DEGREES);
        }
        if (this.phaseTransitionTicks % 8 == 0 && this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 1.9D, this.getZ(), 12, 1.0D, 0.7D, 1.0D, 0.01D);
            serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.9D, this.getZ(), 10, 0.8D, 0.5D, 0.8D, 0.02D);
        }
        if (!this.hasPhaseTwoTexture() && PHASE_TWO_TRANSITION_TICKS - this.phaseTransitionTicks >= PHASE_TWO_TEXTURE_SWAP_TICKS) {
            this.setPhaseTwoTexture(true);
            this.playSound(AntarchySoundEvents.NIGHTMARE_ROAR.get(), 2.2F, 0.8F);
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(AntarchyObjects.NIGHTMARE_FIRE_FLAME.get(), this.getX(), this.getY() + 1.8D, this.getZ(), 80, 2.2D, 1.2D, 2.2D, 0.12D);
            }
        }
        if (--this.phaseTransitionTicks <= 0) {
            this.phaseTransitionTicks = 0;
            this.setPhaseTwoTexture(true);
            this.setPhaseTransitioning(false);
            this.clearActiveSpecialAnimation();
        }
    }

    void playNightmareBiteSound() {
        this.playSound(AntarchySoundEvents.NIGHTMARE_BITE.get(), 1.3F, 0.72F + this.random.nextFloat() * 0.08F);
    }

    void applyNightmareStrikeEffects(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_TICKS, 0));
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(AntarchyObjects.NIGHTMARE_FIRE_FLAME.get(), target.getX(), target.getY(0.8D), target.getZ(), 10, 0.28D, 0.22D, 0.28D, 0.01D);
            serverLevel.sendParticles(ParticleTypes.SMOKE, target.getX(), target.getY(0.8D), target.getZ(), 6, 0.22D, 0.16D, 0.22D, 0.02D);
        }
    }

    void knockAway(LivingEntity target, double horizontalStrength, double verticalStrength) {
        GravityDirection direction = this.gravityDirection();
        Vec3 localDirection = this.toLocalPlane(target.position().subtract(this.position()));
        if (localDirection.lengthSqr() < 1.0E-4D) localDirection = this.toLocalPlane(this.getViewVector(1.0F));
        if (localDirection.lengthSqr() < 1.0E-4D) localDirection = new Vec3(1.0D, 0.0D, 0.0D);
        Vec3 localPush = localDirection.normalize().scale(horizontalStrength);
        Vec3 worldPush = GravityRotationUtil.vecPlayerToWorld(localPush.x, verticalStrength, localPush.z, direction);
        target.push(worldPush.x, worldPush.y, worldPush.z);
        EntityMotionSync.mark(target);
    }

    private GravityDirection gravityDirection() {
        return GravityApi.getGravityDirection(this);
    }

    Vec3 toLocal(Vec3 worldVector) {
        return GravityRotationUtil.vecWorldToPlayer(worldVector, this.gravityDirection());
    }

    Vec3 toWorld(Vec3 localVector) {
        return GravityRotationUtil.vecPlayerToWorld(localVector, this.gravityDirection());
    }

    Vec3 toLocalPlane(Vec3 worldVector) {
        Vec3 local = this.toLocal(worldVector);
        return new Vec3(local.x, 0.0D, local.z);
    }

    Vec3 localDeltaTo(Vec3 worldPosition) {
        return this.toLocal(worldPosition.subtract(this.position()));
    }

    double verticalOffsetTo(LivingEntity target) {
        return this.localDeltaTo(target.position()).y;
    }

    double overheadGapTo(LivingEntity target) {
        return -this.localDeltaTo(target.position()).y;
    }

    Vec3 getPlaneForward(Vec3 worldVector) {
        Vec3 local = this.toLocalPlane(worldVector);
        if (local.lengthSqr() < 1.0E-4D) {
            return Vec3.ZERO;
        }
        return this.toWorld(local.normalize());
    }

    Vec3 getLocalRight(Vec3 worldForward) {
        Vec3 localForward = this.toLocalPlane(worldForward);
        if (localForward.lengthSqr() < 1.0E-4D) {
            return Vec3.ZERO;
        }
        Vec3 normalized = localForward.normalize();
        return this.toWorld(new Vec3(-normalized.z, 0.0D, normalized.x));
    }

    DamageSource nightmareDamageSource() {
        return this.level() instanceof ServerLevel serverLevel
                ? AntarchyDamageSources.nightmareMauling(serverLevel, this)
                : this.damageSources().mobAttack(this);
    }

    void tryBreakBlocksToTarget() {
        if (this.blockBreakCooldown > 0 || !(this.level() instanceof ServerLevel griefLevel) || !griefLevel.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return;
        }
        Direction gravityDown = GravityRotationUtil.getGravityDownDirection(this);
        Direction sideA = gravityDown.getAxis() == Direction.Axis.X ? Direction.NORTH : Direction.EAST;
        Direction sideB = gravityDown.getAxis() == Direction.Axis.Y ? Direction.SOUTH : Direction.UP;
        BlockPos center = this.blockPosition().relative(gravityDown);
        int broken = 0;
        for (int a = -1; a <= 1 && broken < 3; a++) {
            for (int b = -1; b <= 1 && broken < 3; b++) {
                BlockPos pos = center.relative(sideA, a).relative(sideB, b);
                if (this.level().getBlockState(pos).is(AntarchyTags.Blocks.NIGHTMARE_BREAKABLE)
                        && this.level().getBlockEntity(pos) == null
                        && this.level().destroyBlock(pos, true, this)) {
                    broken++;
                }
            }
        }
        if (broken > 0) {
            this.blockBreakCooldown = BLOCK_BREAK_TICKS;
        }
    }

    boolean canTargetEntity(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == this || entity.getType() == this.getType() || entity.level() != this.level()) {
            return false;
        }
        if (entity.is(AntarchyTags.Entities.NIGHTMARE_NO_ATTACK)) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator() && this.level().getDifficulty() != Difficulty.PEACEFUL;
        }
        return entity instanceof Mob && entity.isAttackable();
    }

    double horizontalDistanceToSqr(LivingEntity target) {
        Vec3 delta = this.localDeltaTo(target.position());
        double dx = delta.x;
        double dz = delta.z;
        return dx * dx + dz * dz;
    }

    boolean isInFront(Vec3 position, double minimumDot) {
        Vec3 forward = this.toLocalPlane(this.getViewVector(1.0F));
        Vec3 toTarget = this.toLocalPlane(position.subtract(this.position()));
        if (forward.lengthSqr() < 1.0E-4D || toTarget.lengthSqr() < 1.0E-4D) {
            return true;
        }
        return forward.normalize().dot(toTarget.normalize()) >= minimumDot;
    }

    void faceTowardTarget(LivingEntity target, float maxTurnDegrees) {
        Vec3 toTarget = this.toLocal(target.getEyePosition().subtract(this.getEyePosition()));
        double horizontal = Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z);
        if (horizontal > 1.0E-4D) {
            float targetYaw = (float) (Mth.atan2(toTarget.z, toTarget.x) * (180.0D / Math.PI)) - 90.0F;
            float nextYaw = Mth.approachDegrees(this.getYRot(), targetYaw, maxTurnDegrees);
            this.setYRot(nextYaw);
            this.yBodyRot = nextYaw;
        }
    }

    private void tickClientParticles() {
        int special = this.getActiveSpecialAnimation();
        if ((this.isRoaring() || (special != SPECIAL_NONE && special != SPECIAL_DEATH) || this.isPhaseTransitioning()) && this.tickCount % 3 == 0) {
            this.level().addParticle(
                    ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX() + (this.random.nextDouble() - 0.5D) * this.getBbWidth(),
                    this.getY() + 1.2D + this.random.nextDouble() * 1.1D,
                    this.getZ() + (this.random.nextDouble() - 0.5D) * this.getBbWidth(),
                    0.0D, 0.03D, 0.0D
            );
        }
    }

    private void updateFacing(@Nullable LivingEntity target) {
        if (this.isCombatLocked() || this.fight.busy() || this.isRoaring()) {
            return;
        }
        boolean flying = this.isNoGravity();
        Vec3 direction = null;
        if (target != null && (flying || (this.getNavigation().isDone() && this.horizontalDistanceToSqr(target) <= GROUND_FACE_RANGE_SQR))) {
            direction = this.localDeltaTo(target.position());
        } else if (flying) {
            direction = this.toLocal(this.getDeltaMovement());
        }
        if (direction == null || direction.horizontalDistanceSqr() < 1.0E-4D) {
            return;
        }
        float targetYaw = (float) (Mth.atan2(direction.z, direction.x) * (180.0D / Math.PI)) - 90.0F;
        float nextYaw = Mth.approachDegrees(this.getYRot(), targetYaw, flying ? FLIGHT_TURN_DEGREES : GROUND_FACE_TURN_DEGREES);
        this.setYRot(nextYaw);
        if (flying) {
            this.yBodyRot = nextYaw;
        }
    }

    private void updateAnimationState() {
        if (this.isDeadOrDying()) {
            this.groundMoveTicks = 0;
            this.wingFlapCooldown = 0;
            return;
        }
        if (this.hasActiveSpecialAnimation()) {
            if (this.shouldBlockLocomotionAnimation()) {
                this.groundMoveTicks = 0;
                this.tickWingFlapSound();
                return;
            }
        }
        if (this.shouldUseFlyingLocomotion()) {
            this.groundMoveTicks = 0;
            this.setAnimationState(ANIM_FLY);
            this.tickWingFlapSound();
            return;
        }
        Vec3 horizontalVelocity = this.toLocalPlane(this.getDeltaMovement());
        if (horizontalVelocity.lengthSqr() > ANIMATION_MOVEMENT_THRESHOLD_SQR) {
            this.groundMoveTicks = 6;
        }
        if (this.groundMoveTicks > 0) {
            this.groundMoveTicks--;
            this.setAnimationState(ANIM_WALK);
            this.wingFlapCooldown = 0;
            return;
        }
        this.setAnimationState(ANIM_IDLE);
        this.wingFlapCooldown = 0;
    }

    private void tickWingFlapSound() {
        if (!(this.level() instanceof ServerLevel)) {
            return;
        }
        if (this.onGround() || this.isRoaring() || this.isDeadOrDying()) {
            this.wingFlapCooldown = 0;
            return;
        }
        Vec3 movement = this.getDeltaMovement();
        if (movement.lengthSqr() < 0.01D) {
            return;
        }
        if (this.wingFlapCooldown > 0) {
            this.wingFlapCooldown--;
            return;
        }
        this.playSound(AntarchySoundEvents.NIGHTMARE_FLAP.get(), 1.25F, 0.85F + this.random.nextFloat() * 0.08F);
        this.wingFlapCooldown = WING_BEAT_TICKS;
    }

    private boolean hasActiveSpecialAnimation() {
        return this.getActiveSpecialAnimation() != SPECIAL_NONE;
    }

    private boolean shouldBlockLocomotionAnimation() {
        int specialAnimation = this.getActiveSpecialAnimation();
        if (specialAnimation == SPECIAL_NONE) {
            return false;
        }
        if (specialAnimation == SPECIAL_ROAR || specialAnimation == SPECIAL_ROAR_P2) {
            return false;
        }
        if (specialAnimation == SPECIAL_PORTAL_EXIT) {
            return false;
        }
        if (specialAnimation == SPECIAL_PHASE_TWO) {
            return true;
        }
        return true;
    }

    private boolean shouldUseFlyingLocomotion() {
        return this.isNoGravity() || this.airborneTicks >= MIN_AIRBORNE_TICKS_FOR_FLY_ANIM;
    }

    void selectSpecialAnimation(int specialAnimation) {
        this.setActiveSpecialAnimation(specialAnimation);
    }

    void clearActiveSpecialAnimation() {
        this.setActiveSpecialAnimation(SPECIAL_NONE);
    }

    private void syncSpecialAnimationTrigger() {
        int activeSpecialAnimation = this.getActiveSpecialAnimation();
        if (activeSpecialAnimation != SPECIAL_NONE && this.lastTriggeredSpecialAnimation != activeSpecialAnimation) {
            String triggerName = this.specialAnimationTrigger(activeSpecialAnimation);
            if (triggerName != null) {
                this.triggerAnim(SPECIAL_CONTROLLER, triggerName);
            }
            this.lastTriggeredSpecialAnimation = activeSpecialAnimation;
            return;
        }
        if (activeSpecialAnimation == SPECIAL_NONE) {
            this.lastTriggeredSpecialAnimation = SPECIAL_NONE;
        }
    }

    @Nullable
    private String specialAnimationTrigger(int specialAnimation) {
        return switch (specialAnimation) {
            case SPECIAL_ATTACK -> SPECIAL_ATTACK_TRIGGER;
            case SPECIAL_ATTACK_P2 -> SPECIAL_ATTACK_P2_TRIGGER;
            case SPECIAL_FLY_ATTACK -> SPECIAL_FLY_ATTACK_TRIGGER;
            case SPECIAL_FLY_ATTACK_P2 -> SPECIAL_FLY_ATTACK_P2_TRIGGER;
            case SPECIAL_ROAR -> SPECIAL_ROAR_TRIGGER;
            case SPECIAL_ROAR_P2 -> SPECIAL_ROAR_P2_TRIGGER;
            case SPECIAL_PHASE_TWO -> SPECIAL_PHASE_TWO_TRIGGER;
            case SPECIAL_PORTAL_ENTER -> SPECIAL_PORTAL_ENTER_TRIGGER;
            case SPECIAL_PORTAL_EXIT -> SPECIAL_PORTAL_EXIT_TRIGGER;
            case SPECIAL_DEATH -> "death";
            default -> null;
        };
    }

    private final class NightmarePhaseTransitionGoal extends Goal {
        NightmarePhaseTransitionGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return NightmareEntity.this.isCombatLocked();
        }

        @Override
        public boolean canContinueToUse() {
            return NightmareEntity.this.isCombatLocked();
        }
    }

    private final class NightmareFightGoal extends Goal {
        NightmareFightGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return NightmareEntity.this.getTarget() != null && !NightmareEntity.this.isCombatLocked();
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse() || NightmareEntity.this.fight.busy();
        }

        @Override
        public void stop() {
            NightmareEntity.this.getNavigation().stop();
        }
    }

    private final class NightmareHurtByTargetGoal extends HurtByTargetGoal {
        NightmareHurtByTargetGoal() {
            super(NightmareEntity.this);
        }

        @Override
        public boolean canUse() {
            LivingEntity current = NightmareEntity.this.getTarget();
            if (current != null && NightmareEntity.this.canTargetEntity(current)
                    && (NightmareEntity.this.targetHoldTicks > 0 || NightmareEntity.this.isAttackBusy())) {
                return false;
            }
            return super.canUse();
        }
    }
}
