package com.craisinlord.antarchy.content.entity.vortex;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.entity.ConfiguredMobSpawnUtil;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.EnumSet;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class VortexEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> ANIMATION_STATE =
            SynchedEntityData.defineId(VortexEntity.class, EntityDataSerializers.INT);

    private static final int ANIM_IDLE = 0;
    private static final int ANIM_FLY = 1;
    private static final int ANIM_ATTACK = 2;
    private static final int ANIM_DEATH = 3;

    private static final String ATTACK_COOLDOWN_KEY = "AttackCooldown";
    private static final String ATTACK_TICKS_KEY = "AttackTicks";

    private static final int ATTACK_WINDUP_TICKS = 18;
    private static final int ATTACK_RECOVERY_TICKS = 12;
    private static final int ATTACK_COOLDOWN_TICKS = 70;
    private static final int DEATH_TICKS = 15;
    private static final double ATTACK_RANGE = 14.0D;
    private static final double HOVER_RANGE = 8.0D;
    private static final double HOVER_HEIGHT = 2.5D;
    private static final double CAGE_GAP = 8.0D;
    private static final int CAGE_CHECK_TICKS = 10;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("wind_gust");
    private static final RawAnimation DEATH_ANIM = RawAnimation.begin().thenPlay("death");

    public static Supplier<EntityType<WindVortexEntity>> windVortexTypeSupplier;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int attackCooldown;
    private int attackTicks;
    private boolean spawnedAttackVortex;

    public VortexEntity(EntityType<? extends VortexEntity> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FlyingMoveControl(this, 2, true);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.vortexHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.vortexAttackDamage())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.vortexMovementSpeed())
                .add(Attributes.FLYING_SPEED, AntarchySettings.vortexFlyingSpeed())
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45D);
    }

    public static boolean canSpawn(EntityType<VortexEntity> entityType, ServerLevelAccessor level,
            EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (pos.getY() < ThoraxisUndersideManager.GRAVITY_FLIP_Y && ThoraxisUndersideManager.isThoraxis(level.getLevel())) {
            return false;
        }
        if (spawnReason != EntitySpawnReason.CHUNK_GENERATION
                && QueenCageLayout.touching(level.getLevel(), Vec3.atCenterOf(pos), CAGE_GAP) != null) {
            return false;
        }
        return level.getDifficulty() != Difficulty.PEACEFUL
                && level.isEmptyBlock(pos)
                && level.isEmptyBlock(pos.above())
                && level.isEmptyBlock(pos.above(2));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            EntitySpawnReason spawnReason, SpawnGroupData spawnData) {
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.vortexHealth());
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIMATION_STATE, ANIM_IDLE);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new VortexPatrolGoal());
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 20, true, false, (entity, level) -> this.canTargetEntity(entity)));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.getNodeEvaluator().setCanPassDoors(true);
        return nav;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<VortexEntity>("main_controller", 0, this::mainAnimController)
                .receiveTriggeredAnimations()
                .triggerableAnim("attack", ATTACK_ANIM)
                .triggerableAnim("death", DEATH_ANIM));
    }

    private PlayState mainAnimController(AnimationTest<VortexEntity> state) {
        if (state.controller().isPlayingTriggeredAnimation()) {
            return PlayState.CONTINUE;
        }
        return switch (this.getAnimationState()) {
            case ANIM_FLY -> state.setAndContinue(FLY_ANIM);
            case ANIM_ATTACK -> state.setAndContinue(ATTACK_ANIM);
            case ANIM_DEATH -> state.setAndContinue(DEATH_ANIM);
            default -> state.setAndContinue(IDLE_ANIM);
        };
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
            return;
        }

        if (this.isDeadOrDying()) {
            this.updateAnimationState();
            return;
        }

        if (this.tickCount % CAGE_CHECK_TICKS == 0 && !this.isPersistenceRequired() && QueenCageLayout.isInCage(this)) {
            this.spawnAnim();
            this.discard();
            return;
        }

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }

        LivingEntity target = this.getTarget();
        if (this.attackTicks > 0) {
            this.tickAttack(target);
            this.updateAnimationState();
            return;
        }

        if (target != null && this.canTargetEntity(target)) {
            this.tickCombatMovement(target);
        }

        this.updateAnimationState();
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isEffectiveAi() || this.isNoGravity()) {
            this.moveRelative(this.getSpeed(), travelVector);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.91D));
            return;
        }
        super.travel(travelVector);
    }

    private void tickCombatMovement(LivingEntity target) {
        this.faceTowards(target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D), 12.0F, 8.0F);
        Vec3 gravityUp = Vec3.atLowerCornerOf(
                GravityRotationUtil.getGravityDownDirection(this).getOpposite().getUnitVec3i());
        Vec3 hoverPosition = this.findHoverPosition(target, gravityUp);
        this.getMoveControl().setWantedPosition(hoverPosition.x, hoverPosition.y, hoverPosition.z, 0.38D);

        if (this.attackCooldown <= 0
                && this.distanceToSqr(target) <= ATTACK_RANGE * ATTACK_RANGE
                && this.hasLineOfSight(target)
                && this.countOwnedActiveVortexes() < AntarchySettings.vortexMaxActiveVortexes()) {
            this.startAttack();
        }
    }

    private Vec3 findHoverPosition(LivingEntity target, Vec3 gravityUp) {
        Vec3 overhead = target.position().add(gravityUp.scale(HOVER_HEIGHT));
        Vec3 offset = this.position().subtract(target.position());
        Vec3 away = offset.subtract(gravityUp.scale(offset.dot(gravityUp)));
        if (away.lengthSqr() < 0.25D) {
            Vec3 look = this.getLookAngle();
            away = look.subtract(gravityUp.scale(look.dot(gravityUp))).scale(-1.0D);
        }
        if (away.lengthSqr() < 1.0E-4D) {
            return overhead;
        }
        Vec3 standoff = overhead.add(away.normalize().scale(HOVER_RANGE));
        if (this.level().noCollision(this, this.getBoundingBox().move(standoff.subtract(this.position())))) {
            return standoff;
        }
        return overhead;
    }

    private void startAttack() {
        this.attackTicks = ATTACK_WINDUP_TICKS + ATTACK_RECOVERY_TICKS;
        this.spawnedAttackVortex = false;
        this.attackCooldown = ATTACK_COOLDOWN_TICKS;
        this.getNavigation().stop();
    }

    private void tickAttack(@Nullable LivingEntity target) {
        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().scale(0.84D));

        if (target == null || !this.canTargetEntity(target)) {
            this.attackTicks = 0;
            this.spawnedAttackVortex = false;
            return;
        }

        this.faceTowards(target.getEyePosition(), 16.0F, 10.0F);
        this.getMoveControl().setWantedPosition(this.getX(), Math.max(this.getY(), target.getY() + 2.5D), this.getZ(), 0.34D);

        int elapsed = ATTACK_WINDUP_TICKS + ATTACK_RECOVERY_TICKS - this.attackTicks;
        if (!this.spawnedAttackVortex && elapsed >= ATTACK_WINDUP_TICKS) {
            this.spawnAttackVortex(target);
            this.spawnedAttackVortex = true;
        }

        if (--this.attackTicks <= 0) {
            this.attackTicks = 0;
        }
    }

    private void spawnAttackVortex(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel serverLevel) || windVortexTypeSupplier == null) {
            return;
        }
        Vec3 targetPos = target.getBoundingBox().getCenter();
        Vec3 origin = this.getEyePosition().add(this.getViewVector(1.0F).scale(0.8D));
        Vec3 direction = targetPos.subtract(origin);
        double distance = direction.length();
        Vec3 drift = distance > 1.0E-6D ? direction.scale(0.24D / distance) : this.getViewVector(1.0F).scale(0.24D);
        WindVortexEntity vortex = WindVortexEntity.create(serverLevel, windVortexTypeSupplier.get(), origin, Vec3.ZERO, this, true);
        vortex.setAxis(GravityRotationUtil.getGravityDownDirection(this).getOpposite());
        vortex.setTravel(drift);
        vortex.setTravelDuration(Math.clamp((int) Math.ceil(distance / drift.length()), 8, 36));
        vortex.setHoming(false);
        serverLevel.addFreshEntity(vortex);
        serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BREEZE_SHOOT, this.getSoundSource(), 1.0F, 0.9F);
    }

    private int countOwnedActiveVortexes() {
        if (!(this.level() instanceof ServerLevel serverLevel) || windVortexTypeSupplier == null) {
            return 0;
        }
        return serverLevel.getEntities(windVortexTypeSupplier.get(), this.getBoundingBox().inflate(32.0D),
                vortex -> vortex.isAlive() && vortex.isDamaging() && vortex.isOwnedBy(this)).size();
    }

    private void faceTowards(Vec3 targetPos, float maxYawStep, float maxPitchStep) {
        Vec3 delta = targetPos.subtract(this.getEyePosition());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (horizontal < 1.0E-6D && Math.abs(delta.y) < 1.0E-6D) {
            return;
        }

        float targetYaw = (float) (Mth.atan2(delta.z, delta.x) * (180.0D / Math.PI)) - 90.0F;
        float targetPitch = (float) (-(Mth.atan2(delta.y, horizontal) * (180.0D / Math.PI)));
        float nextYaw = Mth.approachDegrees(this.getYRot(), targetYaw, maxYawStep);
        float nextPitch = Mth.approachDegrees(this.getXRot(), targetPitch, maxPitchStep);
        this.setYRot(nextYaw);
        this.setYHeadRot(nextYaw);
        this.yBodyRot = nextYaw;
        this.setXRot(nextPitch);
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide()) {
            this.setAnimationState(ANIM_DEATH);
            this.attackTicks = 0;
            this.spawnedAttackVortex = false;
            this.getNavigation().stop();
        }
        super.die(damageSource);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime == 1) {
            this.setAnimationState(ANIM_DEATH);
        }
        if (this.deathTime >= DEATH_TICKS) {
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.BREEZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BREEZE_DEATH;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt(ATTACK_COOLDOWN_KEY, this.attackCooldown);
        output.putInt(ATTACK_TICKS_KEY, this.attackTicks);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.attackCooldown = input.getIntOr(ATTACK_COOLDOWN_KEY, 0);
        this.attackTicks = 0;
        this.spawnedAttackVortex = false;
    }

    public int getAnimationState() {
        return this.entityData.get(ANIMATION_STATE);
    }

    private void setAnimationState(int state) {
        if (this.entityData.get(ANIMATION_STATE) != state) {
            this.entityData.set(ANIMATION_STATE, state);
            String trigger = switch (state) {
                case ANIM_ATTACK -> "wind_gust";
                case ANIM_DEATH -> "death";
                default -> null;
            };
            if (trigger != null) {
                this.triggerAnim("main_controller", trigger);
            }
        }
    }

    private void updateAnimationState() {
        if (this.isDeadOrDying()) {
            this.setAnimationState(ANIM_DEATH);
        } else if (this.attackTicks > 0) {
            this.setAnimationState(ANIM_ATTACK);
        } else if (this.getTarget() != null && this.canTargetEntity(this.getTarget())) {
            this.setAnimationState(ANIM_FLY);
        } else {
            this.setAnimationState(ANIM_IDLE);
        }
    }

    private boolean canTargetEntity(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == this || entity.getType() == this.getType()) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator()
                    && this.level().getDifficulty() != Difficulty.PEACEFUL
                    && !QueenCageLayout.isInCage(player);
        }
        return entity.isAttackable();
    }

    private final class VortexPatrolGoal extends Goal {
        private int retargetDelay;

        private VortexPatrolGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return VortexEntity.this.getTarget() == null
                    && VortexEntity.this.attackTicks <= 0
                    && VortexEntity.this.getNavigation().isDone();
        }

        @Override
        public boolean canContinueToUse() {
            return VortexEntity.this.getTarget() == null
                    && VortexEntity.this.attackTicks <= 0
                    && VortexEntity.this.getNavigation().isInProgress();
        }

        @Override
        public void start() {
            this.retargetDelay = Mth.nextInt(VortexEntity.this.random, 40, 80);
            this.moveToNewTarget();
        }

        @Override
        public void tick() {
            if (VortexEntity.this.getTarget() != null || VortexEntity.this.attackTicks > 0) {
                VortexEntity.this.getNavigation().stop();
                return;
            }
            if (VortexEntity.this.getNavigation().isDone() && this.retargetDelay-- <= 0) {
                this.retargetDelay = Mth.nextInt(VortexEntity.this.random, 40, 80);
                this.moveToNewTarget();
            }
        }

        private void moveToNewTarget() {
            Vec3 bias = VortexEntity.this.getViewVector(0.0F);
            Vec3 hover = HoverRandomPos.getPos(VortexEntity.this, 10, 5, bias.x, bias.z, (float) Math.PI / 2.0F, 3, 1);
            if (hover != null) {
                VortexEntity.this.getNavigation().moveTo(hover.x, hover.y, hover.z, 0.18D);
            }
        }
    }
}
