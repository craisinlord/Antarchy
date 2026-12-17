package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.emperor.SmallScorpionAnimationController;
import com.craisinlord.antarchy.content.entity.emperor.SmallStance;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class ScorpionEntity extends Monster implements GeoEntity, GlimmerEcho {
    private static final ResourceKey<Biome> DREAM_DUNES = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("dream_dunes")
    );
    private static final byte ATTACK_ANIM_EVENT = 4;
    private static final EntityDataAccessor<Integer> TEXTURE_VARIANT =
            SynchedEntityData.defineId(ScorpionEntity.class, EntityDataSerializers.INT);
    private static final String TEXTURE_VARIANT_KEY = "TextureVariant";
    private static final String SUMMON_OWNER_KEY = "SummonOwner";
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO =
            SynchedEntityData.defineId(ScorpionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ENLISTED =
            SynchedEntityData.defineId(ScorpionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SEAT =
            SynchedEntityData.defineId(ScorpionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STANCE =
            SynchedEntityData.defineId(ScorpionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STANCE_TICKS =
            SynchedEntityData.defineId(ScorpionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> STANCE_START =
            SynchedEntityData.defineId(ScorpionEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> MOTION =
            SynchedEntityData.defineId(ScorpionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> FACING =
            SynchedEntityData.defineId(ScorpionEntity.class, EntityDataSerializers.FLOAT);
    private static final double ENLISTED_SCALE = 0.74D;
    private static final String ENLISTED_KEY = "Enlisted";
    private static final String SEAT_KEY = "Seat";
    private static final float CLIENT_TURN_STEP = 30.0F;
    private static final String GLIMMER_ECHO_OWNER_KEY = "GlimmerEchoOwner";
    private static final int BASE_XP_REWARD = 5;
    public static final int BLUE_VARIANT = 0;
    public static final int GREEN_VARIANT = 1;

    private static final int ATTACK_ANIM_TICKS = 12;
    private static final int ATTACK_HIT_TICK = 6;
    private static final int ATTACK_COOLDOWN_TICKS = 16;
    private static final int POISON_DURATION_TICKS = 80;
    private static final int SUMMON_OWNER_CHECK_TICKS = 20;
    private static final int SUMMON_OWNER_MISSING_GRACE_TICKS = 600;

    private static final RawAnimation IDLE_ANIM   = RawAnimation.begin().thenLoop("Idle");
    private static final RawAnimation WALK_ANIM   = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation BOW_ANIM    = RawAnimation.begin().thenPlayAndHold("bow");
    private static final RawAnimation RIDE_ANIM   = RawAnimation.begin().thenLoop("ride");
    private static final RawAnimation SLEEP_ANIM  = RawAnimation.begin().thenLoop("sleep");
    private static final RawAnimation TUMBLE_ANIM = RawAnimation.begin().thenPlay("tumble");
    private static final double TUMBLE_CLIP_TICKS = 20.0D;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private int attackAnimTicks = 0;
    private int attackCooldownTicks = 0;
    private boolean attackDamageApplied = false;
    @Nullable private LivingEntity attackTarget;
    @Nullable private UUID summonOwner;
    @Nullable private UUID glimmerEchoOwner;
    private int summonOwnerMissingTicks;
    @Nullable private MotionPath path;
    private long pathUntil;
    private double pace;

    public ScorpionEntity(EntityType<? extends ScorpionEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = BASE_XP_REWARD;
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        this.xpReward = glimmerEcho ? 0 : BASE_XP_REWARD;
    }

    @Override
    public void setGlimmerEchoOwner(@Nullable UUID owner) {
        this.glimmerEchoOwner = owner;
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.scorpion.glimmer") : super.getTypeName();
    }

    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        if (!this.isGlimmerEcho()) {
            super.dropFromLootTable(level, damageSource, causedByPlayer);
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.scorpionHealth())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.scorpionMovementSpeed())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.scorpionAttackDamage())
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.ARMOR, AntarchySettings.scorpionArmor())
                .add(Attributes.KNOCKBACK_RESISTANCE, AntarchySettings.scorpionKnockbackResistance());
    }

    public static boolean canSpawn(EntityType<ScorpionEntity> entityType, ServerLevelAccessor level,
                                   EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE
                || spawnReason == EntitySpawnReason.SPAWNER
                || spawnReason == EntitySpawnReason.TRIAL_SPAWNER
                || spawnReason == EntitySpawnReason.COMMAND) {
            return true;
        }
        if (pos.getY() >= 0 && level.getBiome(pos).is(DREAM_DUNES) && random.nextBoolean()) {
            return false;
        }
        if (ThoraxisUndersideManager.isUndersideCeilingSpawn(entityType, level, pos)) {
            return level.getDifficulty() != Difficulty.PEACEFUL;
        }
        return level.getDifficulty() != Difficulty.PEACEFUL
                && Monster.checkMonsterSpawnRules(entityType, level, spawnReason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TEXTURE_VARIANT, BLUE_VARIANT);
        builder.define(GLIMMER_ECHO, false);
        builder.define(ENLISTED, false);
        builder.define(SEAT, 0);
        builder.define(STANCE, SmallStance.FREE.ordinal());
        builder.define(STANCE_TICKS, 0);
        builder.define(STANCE_START, 0L);
        builder.define(MOTION, "");
        builder.define(FACING, 0.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MOTION.equals(key) && this.level().isClientSide()) {
            this.path = MotionPath.load(BossSyncTags.decode(this.entityData.get(MOTION)));
        }
    }

    public boolean enlisted() {
        return this.entityData.get(ENLISTED);
    }

    public void enlist() {
        this.entityData.set(ENLISTED, true);
        AttributeInstance size = this.getAttribute(Attributes.SCALE);
        if (size != null) {
            size.setBaseValue(ENLISTED_SCALE);
        }
        this.setTarget(null);
        this.getNavigation().stop();
    }

    public int seat() {
        return this.entityData.get(SEAT);
    }

    public void setSeat(int seat) {
        this.entityData.set(SEAT, seat);
    }

    public SmallStance stance() {
        return SmallStance.byId(this.entityData.get(STANCE));
    }

    public void setStance(SmallStance stance, int ticks) {
        this.entityData.set(STANCE_START, this.level().getGameTime());
        this.entityData.set(STANCE_TICKS, ticks);
        this.entityData.set(STANCE, stance.ordinal());
    }

    public long stanceAge() {
        return BossClock.now(this.level()) - this.entityData.get(STANCE_START);
    }

    public double stanceAge(float partialTick) {
        return BossClock.renderTime(partialTick) - this.entityData.get(STANCE_START);
    }

    public int stanceTicks() {
        return this.entityData.get(STANCE_TICKS);
    }

    public double pace() {
        return this.pace;
    }

    public void turnTo(double angle) {
        this.entityData.set(FACING, (float) -Math.toDegrees(angle));
    }

    public boolean scripted() {
        return this.path != null;
    }

    public void followPath(MotionPath path, long until) {
        this.path = path;
        this.pathUntil = until;
        this.entityData.set(MOTION, BossSyncTags.encode(path.save()));
    }

    public void stopPath() {
        if (this.path != null) {
            this.path = null;
            this.entityData.set(MOTION, "");
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    public void drop(Vec3 ground) {
        this.stopPath();
        this.setPos(ground);
        this.setStance(SmallStance.WAIT, 0);
    }

    private void tickEnlisted() {
        Vec3 before = this.position();
        if (this.path != null && this.getVehicle() == null) {
            long now = BossClock.now(this.level());
            this.setPos(this.path.at(now));
            this.setDeltaMovement(Vec3.ZERO);
            this.resetFallDistance();
            if (!this.level().isClientSide() && now >= this.pathUntil) {
                this.stopPath();
            }
        }
        this.pace = this.position().subtract(before).horizontalDistance();
        if (this.level().isClientSide() && this.stance() == SmallStance.DAZED && this.tickCount % 3 == 0) {
            double turn = this.tickCount * 0.25D;
            this.level().addParticle(ParticleTypes.CRIT, this.getX() + Math.cos(turn) * 0.6D, this.getY() + 1.3D, this.getZ() + Math.sin(turn) * 0.6D, 0.0D, 0.0D, 0.0D);
        }
        if (this.getVehicle() == null) {
            float facing = this.entityData.get(FACING);
            float yaw = this.level().isClientSide() ? Mth.approachDegrees(this.yBodyRot, facing, CLIENT_TURN_STEP) : facing;
            this.setYRot(yaw);
            this.yBodyRot = yaw;
            this.setYHeadRot(yaw);
        }
    }

    @Override
    public boolean isEffectiveAi() {
        return !this.enlisted() && super.isEffectiveAi();
    }

    @Override
    public boolean isPushable() {
        return !this.enlisted() && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!this.enlisted()) {
            super.doPush(entity);
        }
    }

    public boolean riding() {
        return this.getVehicle() instanceof EmperorScorpionEntity;
    }

    @Override
    public boolean isPickable() {
        return !this.riding() && super.isPickable();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return !this.riding() && super.canBeHitByProjectile();
    }

    @Override
    public void die(DamageSource source) {
        boolean first = !this.dead;
        super.die(source);
        if (first && this.summonOwner != null && this.level() instanceof ServerLevel serverLevel
                && serverLevel.getEntity(this.summonOwner) instanceof EmperorScorpionEntity emperor) {
            emperor.scorpionDied(this);
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new ScorpionMeleeAttackGoal());
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnType, @Nullable SpawnGroupData spawnGroupData) {
        this.assignRandomTextureVariant();
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.scorpionHealth());
        if (ThoraxisUndersideManager.isUndersideCeilingSpot(level, this.blockPosition(), this.getType())) {
            ThoraxisUndersideManager.applyUndersideInversion(this);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 8, 2);
            if (GlimmerEchoes.tickOwnedSummon(this, this.glimmerEchoOwner)) {
                return;
            }
        }
        if (this.tickSummonOwner()) {
            return;
        }
        if (this.enlisted()) {
            this.tickEnlisted();
            return;
        }
        if (this.attackCooldownTicks > 0) {
            this.attackCooldownTicks--;
        }
        if (this.attackAnimTicks > 0) {
            if (!this.isAlive()) {
                this.resetAttackState();
                return;
            }
            if (!this.level().isClientSide()) {
                this.tickAttackWindup();
            }
            this.attackAnimTicks--;
            if (this.attackAnimTicks <= 0) {
                this.resetAttackState();
            }
        }
    }

    private boolean tickSummonOwner() {
        if (this.summonOwner == null
                || this.isGlimmerEcho()
                || this.tickCount % SUMMON_OWNER_CHECK_TICKS != 0
                || !(this.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        Entity owner = serverLevel.getEntity(this.summonOwner);
        if (owner != null) {
            this.summonOwnerMissingTicks = 0;
            if (owner.isAlive() || owner instanceof LivingEntity living && living.isDeadOrDying() && !owner.isRemoved()) {
                return false;
            }
        } else {
            this.summonOwnerMissingTicks += SUMMON_OWNER_CHECK_TICKS;
            if (this.summonOwnerMissingTicks < SUMMON_OWNER_MISSING_GRACE_TICKS) {
                return false;
            }
        }
        this.discard();
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (this.enlisted() && source.is(DamageTypes.IN_WALL) || this.riding() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (this.summonOwner != null && attacker != null && this.summonOwner.equals(attacker.getUUID())) {
            return false;
        }
        return super.hurtServer(serverLevel, source, amount);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        this.syncGlimmerAttackDamage();
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt && target instanceof LivingEntity living) {
            int duration = this.level().getDifficulty() == Difficulty.HARD
                    ? POISON_DURATION_TICKS * 2
                    : POISON_DURATION_TICKS;
            living.addEffect(new MobEffectInstance(MobEffects.POISON, duration, 0));
            this.playSound(AntarchySoundEvents.SCORPION_ATTACK.get(), 0.65F, 0.95F + this.random.nextFloat() * 0.1F);
        }
        return hurt;
    }

    private void syncGlimmerAttackDamage() {
        if (!this.isGlimmerEcho()) {
            return;
        }
        AttributeInstance attackDamage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackDamage != null) {
            attackDamage.setBaseValue(AntarchySettings.scorpionAttackDamage() * GlimmerEchoes.ownerDamageMultiplier(this, this.glimmerEchoOwner));
        }
    }

    private int attackCooldownTicks() {
        if (!this.isGlimmerEcho()) {
            return ATTACK_COOLDOWN_TICKS;
        }
        return Math.max(1, (int) Math.round(ATTACK_COOLDOWN_TICKS * AntarchySettings.glimmerEmperorScorpionCooldownMultiplier()));
    }

    private void beginAttack(LivingEntity target) {
        this.attackTarget = target;
        this.attackAnimTicks = ATTACK_ANIM_TICKS;
        this.attackCooldownTicks = this.attackCooldownTicks();
        this.attackDamageApplied = false;
        this.getNavigation().stop();
        this.level().broadcastEntityEvent(this, ATTACK_ANIM_EVENT);
        this.triggerAnim("main", "attack");
        this.commitLunge(target, 0.48D, 0.12D);
    }

    private void tickAttackWindup() {
        if (this.attackTarget == null || !this.attackTarget.isAlive()) {
            this.resetAttackState();
            return;
        }

        this.getLookControl().setLookAt(this.attackTarget, 30.0F, 30.0F);
        if (this.level() instanceof ServerLevel serverLevel
                && !this.attackDamageApplied
                && this.attackAnimTicks > 0
                && this.attackAnimTicks <= ATTACK_HIT_TICK
                && this.distanceToSqr(this.attackTarget) <= this.getAttackReachSqr(this.attackTarget)) {
            this.attackDamageApplied = true;
            this.doHurtTarget(serverLevel, this.attackTarget);
        }

        if (this.attackAnimTicks <= 0) {
            this.resetAttackState();
        }
    }

    private double getAttackReachSqr(LivingEntity target) {
        double reach = this.getBbWidth() * 1.7D + target.getBbWidth();
        return reach * reach + 1.0D;
    }

    private void resetAttackState() {
        this.attackAnimTicks = 0;
        this.attackDamageApplied = false;
        this.attackTarget = null;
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

    private boolean isAttackLocked() {
        return this.attackAnimTicks > 0;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == ATTACK_ANIM_EVENT) {
            this.attackAnimTicks = ATTACK_ANIM_TICKS;
            this.attackDamageApplied = false;
            return;
        }
        super.handleEntityEvent(id);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<ScorpionEntity>("main", 3, this::mainController)
                .triggerableAnim("attack", ATTACK_ANIM));
        controllers.add(new AnimationController<ScorpionEntity>("stance", 0, this::stanceController));
    }

    private PlayState stanceController(AnimationTest<ScorpionEntity> state) {
        RawAnimation pose = !this.enlisted() ? null : switch (this.stance()) {
            case RIDE -> RIDE_ANIM;
            case SLEEP -> SLEEP_ANIM;
            case TUMBLE -> TUMBLE_ANIM;
            default -> null;
        };
        if (pose == null) {
            state.controller().reset();
            return PlayState.STOP;
        }
        state.controller().setAnimationSpeed(pose == TUMBLE_ANIM ? TUMBLE_CLIP_TICKS / Math.max(1, this.stanceTicks()) : 1.0D);
        return state.setAndContinue(pose);
    }

    private PlayState mainController(AnimationTest<ScorpionEntity> state) {
        if (this.enlisted()) {
            SmallStance stance = this.stance();
            if (stance == SmallStance.AIM || stance == SmallStance.RUN) {
                return SmallScorpionAnimationController.sting(this, state);
            }
            if (stance == SmallStance.BOW) {
                return state.setAndContinue(BOW_ANIM);
            }
            return state.setAndContinue(stance == SmallStance.WAIT && this.pace > 0.02D ? WALK_ANIM : IDLE_ANIM);
        }
        if (this.attackAnimTicks > 0) {
            return state.setAndContinue(ATTACK_ANIM);
        }
        if (state.isMoving()) {
            return state.setAndContinue(WALK_ANIM);
        }
        return state.setAndContinue(IDLE_ANIM);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        CompoundTag tag = new CompoundTag();
        tag.putInt(TEXTURE_VARIANT_KEY, this.getTextureVariant());
        if (this.summonOwner != null) {
            tag.store(SUMMON_OWNER_KEY, UUIDUtil.CODEC, this.summonOwner);
        }
        tag.putBoolean(ENLISTED_KEY, this.enlisted());
        tag.putInt(SEAT_KEY, this.seat());
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        if (this.glimmerEchoOwner != null) {
            tag.store(GLIMMER_ECHO_OWNER_KEY, UUIDUtil.CODEC, this.glimmerEchoOwner);
        }
        output.store("ScorpionData", CompoundTag.CODEC, tag);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        CompoundTag tag = input.read("ScorpionData", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        if (tag.contains(TEXTURE_VARIANT_KEY)) {
            this.setTextureVariant(tag.getIntOr(TEXTURE_VARIANT_KEY, 0));
        } else {
            this.assignRandomTextureVariant();
        }
        this.summonOwner = tag.read(SUMMON_OWNER_KEY, UUIDUtil.CODEC).orElse(null);
        this.entityData.set(ENLISTED, tag.getBooleanOr(ENLISTED_KEY, false));
        this.setSeat(Math.clamp(tag.getIntOr(SEAT_KEY, 0), 0, 5));
        this.setGlimmerEcho(tag.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        this.glimmerEchoOwner = tag.read(GLIMMER_ECHO_OWNER_KEY, UUIDUtil.CODEC).orElse(null);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.SCORPION_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AntarchySoundEvents.SCORPION_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.SCORPION_HURT.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    public int getTextureVariant() {
        return this.entityData.get(TEXTURE_VARIANT);
    }

    public void setTextureVariant(int variant) {
        this.entityData.set(TEXTURE_VARIANT, variant == GREEN_VARIANT ? GREEN_VARIANT : BLUE_VARIANT);
    }

    public void setSummonOwner(@Nullable UUID summonOwner) {
        this.summonOwner = summonOwner;
    }

    public boolean isSummonedFor(UUID ownerId) {
        return ownerId.equals(this.summonOwner);
    }

    public void assignRandomTextureVariant() {
        this.setTextureVariant(this.random.nextBoolean() ? BLUE_VARIANT : GREEN_VARIANT);
    }

    private final class ScorpionMeleeAttackGoal extends MeleeAttackGoal {
        private ScorpionMeleeAttackGoal() {
            super(ScorpionEntity.this, 1.15D, true);
        }

        @Override
        public void tick() {
            if (ScorpionEntity.this.attackTarget != null) {
                ScorpionEntity.this.getLookControl().setLookAt(ScorpionEntity.this.attackTarget, 30.0F, 30.0F);
            }
            if (ScorpionEntity.this.isAttackLocked()) {
                ScorpionEntity.this.getNavigation().stop();
                return;
            }
            LivingEntity target = ScorpionEntity.this.getTarget();
            if (target != null && ThoraxisUndersideManager.shouldInvertInUnderside(ScorpionEntity.this)) {
                ScorpionEntity.this.getNavigation().stop();
                ScorpionEntity.this.getMoveControl().setWantedPosition(
                        target.getX(), target.getY(), target.getZ(), 1.15D);
                this.checkAndPerformAttack(target);
                return;
            }
            super.tick();
        }

        @Override
        public boolean canContinueToUse() {
            return ScorpionEntity.this.isAttackLocked() || super.canContinueToUse();
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity enemy) {
            if (ScorpionEntity.this.isAttackLocked()) {
                return;
            }
            if (this.canPerformAttack(enemy) && ScorpionEntity.this.attackCooldownTicks <= 0) {
                ScorpionEntity.this.beginAttack(enemy);
            }
        }
    }
}
