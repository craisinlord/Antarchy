package com.craisinlord.antarchy.content.entity.basilisk;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.ConfiguredMobSpawnUtil;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.keyframehandler.AutoPlayingSoundKeyframeHandler;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class BasiliskEntity extends Monster implements GeoEntity, GlimmerEcho {
    private static final EntityDataAccessor<Integer> ANIMATION_STATE =
            SynchedEntityData.defineId(BasiliskEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO =
            SynchedEntityData.defineId(BasiliskEntity.class, EntityDataSerializers.BOOLEAN);
    private static final String GLIMMER_ECHO_OWNER_KEY = "GlimmerEchoOwner";
    private static final byte ATTACK_ENTITY_EVENT = 4;
    private static final ResourceKey<Biome> FUNGAL_RESERVE = ResourceKey.create(
            Registries.BIOME,
            Identifier.fromNamespaceAndPath(Antarchy.MODID, "fungal_reserve"));
    private static final int DEATH_TICKS = 25;
    private static final String TAG_HISS_COOLDOWN = "BasiliskHissCooldown";
    private static final String TAG_PREY_PETRIFY_COOLDOWN = "BasiliskPreyPetrifyCooldown";

    private static final int ANIM_IDLE = 0;
    private static final int ANIM_WALK = 1;
    private static final int ANIM_ATTACK = 2;
    private static final int ANIM_DEATH = 3;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation DEATH_ANIM = RawAnimation.begin().thenPlay("death");

    private static final float MIN_TURN_RATE_DEG_PER_TICK = 5.5F;
    private static final float MAX_TURN_RATE_DEG_PER_TICK = 13.5F;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private int attackAnimTicks = 0;
    private boolean attackDamagePending = false;
    private int attackCooldown = 0;
    private float committedAttackYaw = Float.NaN;

    private int hissCooldown = AntarchySettings.basiliskHissCooldownTicks();
    private int hissChargeTimer = 0;
    @Nullable private UUID pendingTargetId;

    private int preyPetrifyCooldown = AntarchySettings.basiliskPreyPetrifyCooldownTicks();
    @Nullable private UUID glimmerEchoOwner;

    public BasiliskEntity(EntityType<? extends BasiliskEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = AntarchySettings.basiliskXpReward();
        this.moveControl = new BasiliskMoveControl(this);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIMATION_STATE, ANIM_IDLE);
        builder.define(GLIMMER_ECHO, false);
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        this.xpReward = glimmerEcho ? 0 : AntarchySettings.basiliskXpReward();
    }

    @Override
    public void setGlimmerEchoOwner(@Nullable UUID owner) {
        this.glimmerEchoOwner = owner;
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.basilisk.glimmer") : super.getTypeName();
    }

    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        if (!this.isGlimmerEcho()) {
            super.dropFromLootTable(level, damageSource, causedByPlayer);
        }
    }

    private float biteDamage() {
        return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE)
                * GlimmerEchoes.ownerDamageMultiplier(this, this.glimmerEchoOwner);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.basiliskHealth())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.basiliskMovementSpeed())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.basiliskAttackDamage())
                .add(Attributes.ARMOR, AntarchySettings.basiliskArmor())
                .add(Attributes.KNOCKBACK_RESISTANCE, AntarchySettings.basiliskKnockbackResistance())
                .add(Attributes.FOLLOW_RANGE, AntarchySettings.basiliskFollowRange())
                .add(Attributes.ARMOR_TOUGHNESS, AntarchySettings.basiliskArmorToughness());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= (1.0F - (float) AntarchySettings.bossMagicWardReductionFraction());
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData spawnData) {
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.basiliskHealth());
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    public static boolean canSpawn(EntityType<BasiliskEntity> entityType, ServerLevelAccessor level,
                                   EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE
                || spawnReason == EntitySpawnReason.SPAWNER
                || spawnReason == EntitySpawnReason.TRIAL_SPAWNER
                || spawnReason == EntitySpawnReason.COMMAND) {
            return true;
        }

        return level.getDifficulty() != Difficulty.PEACEFUL
                && (pos.getY() >= 100 && pos.getY() <= 140 || level.getBiome(pos).is(FUNGAL_RESERVE))
                && level.getMaxLocalRawBrightness(pos) <= AntarchySettings.basiliskSpawnMaxLightLevel()
                && Monster.checkMonsterSpawnRules(entityType, level, spawnReason, pos, random)
                && level.getEntitiesOfClass(BasiliskEntity.class, new AABB(pos).inflate(36.0D), Entity::isAlive).isEmpty();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BasiliskMeleeAttackGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new PersistentNearestAttackableTargetGoal<>(Player.class, 5,
                entity -> entity instanceof Player player && this.canTargetPlayer(player)));
        this.targetSelector.addGoal(3, new PersistentNearestAttackableTargetGoal<>(LivingEntity.class, 20,
                entity -> entity != this && entity.is(AntarchyTags.Entities.BASILISK_PREY)));
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hurt;
        if (this.level() instanceof ServerLevel serverLevel) {
            hurt = target.hurtServer(
                    serverLevel,
                    AntarchyDamageSources.basiliskBite(serverLevel, this),
                    this.biteDamage()
            );
        } else {
            hurt = super.doHurtTarget(level, target);
        }

        if (hurt) {
            this.level().broadcastEntityEvent(this, ATTACK_ENTITY_EVENT);
        }

        return hurt;
    }

    private void performAoeAttack() {
        if (this.level().isClientSide()) {
            return;
        }
        this.committedAttackYaw = this.resolveCommittedAttackYaw();
        this.attackAnimTicks = AntarchySettings.basiliskAttackAnimTicks();
        this.attackDamagePending = true;
        this.stopActiveMovement();
        this.lockBodyYaw(this.committedAttackYaw);
        this.setAnimationState(ANIM_ATTACK);
        this.level().broadcastEntityEvent(this, ATTACK_ENTITY_EVENT);
    }

    private void tickAoeDamage() {
        if (!this.attackDamagePending) {
            return;
        }
        if (this.attackAnimTicks > AntarchySettings.basiliskAttackDamageTick()) {
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        this.attackDamagePending = false;

        float attackYaw = Float.isNaN(this.committedAttackYaw) ? this.yBodyRot : this.committedAttackYaw;
        Vec3 forward = Vec3.directionFromRotation(0, attackYaw);
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        Vec3 attackOrigin = this.position();
        double attackReach = AntarchySettings.basiliskAttackReach() + 4.0D;
        double verticalMin = attackOrigin.y - 0.9D;
        double verticalMax = attackOrigin.y + 2.6D;

        List<LivingEntity> candidates = this.level().getEntitiesOfClass(
                LivingEntity.class,
                new AABB(attackOrigin, attackOrigin).inflate(attackReach + 1.5D, 3.0D, attackReach + 1.5D),
                e -> e != this && e.isAlive()
        );

        for (LivingEntity entity : candidates) {
            if (!this.canAttack(entity) || this.isAlliedTo(entity) || !this.hasLineOfSight(entity)) {
                continue;
            }

            AABB entityBox = entity.getBoundingBox();
            if (entityBox.maxY < verticalMin || entityBox.minY > verticalMax) {
                continue;
            }

            Vec3 toEntity = entityBox.getCenter().subtract(attackOrigin);
            double fwdDist = toEntity.dot(forward);
            double sideDist = toEntity.dot(right);
            double sideAllowance = 1.35D + entity.getBbWidth() * 0.5D + Math.max(0.0D, fwdDist * 0.2D);
            if (fwdDist < 1.0D || fwdDist > attackReach || Math.abs(sideDist) > sideAllowance) {
                continue;
            }

            entity.hurt(
                    AntarchyDamageSources.basiliskBite(serverLevel, this),
                    this.biteDamage()
            );
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (this.attackAnimTicks > 0) {
            this.attackAnimTicks--;
        }
        if (this.level() instanceof ServerLevel && this.attackAnimTicks > 0 && !Float.isNaN(this.committedAttackYaw)) {
            this.lockBodyYaw(this.committedAttackYaw);
        }
        if (this.attackAnimTicks <= 0) {
            this.committedAttackYaw = Float.NaN;
        }

        if (this.isDeadOrDying()) {
            this.updateAnimationState();
            return;
        }

        if (!this.level().isClientSide() && this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 8, 2);
            if (GlimmerEchoes.tickOwnedSummon(this, this.glimmerEchoOwner)) {
                return;
            }
        }

        if (this.level().isClientSide()) {
            return;
        }

        if (this.attackCooldown > 0) this.attackCooldown--;
        this.tickPlayerPetrification();
        this.tickPreyPetrification();
        this.tickAoeDamage();
        this.updateAnimationState();
    }

    private void tickPlayerPetrification() {
        if (this.isCommittedAttackActive()) {
            return;
        }

        if (this.hissChargeTimer > 0) {
            Player target = this.getPendingPlayerTarget();
            if (!this.canMaintainGazeOn(target)) {
                this.pendingTargetId = null;
                this.hissChargeTimer = 0;
                return;
            }

            this.stopActiveMovement();
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.hissChargeTimer--;
            if (this.hissChargeTimer == 0) {
                this.pendingTargetId = null;
                target.addEffect(new MobEffectInstance(
                        AntarchyObjects.PARALYZED_EFFECT.get(),
                        AntarchySettings.basiliskPlayerParalyzeTicks(),
                        0,
                        false,
                        true,
                        true
                ));
            }
            return;
        }

        if (this.hissCooldown > 0) {
            this.hissCooldown--;
            return;
        }

        if (!AntarchySettings.basiliskPetrifyingGazeEnabled()) {
            this.hissCooldown = AntarchySettings.basiliskHissCooldownTicks();
            return;
        }

        Player target = this.findGazingPlayer();
        if (target == null) {
            this.hissCooldown = AntarchySettings.basiliskHissCooldownTicks();
            return;
        }

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                AntarchySoundEvents.BASILISK_HISS.get(), this.getSoundSource(), 1.4F, 0.92F);
        this.pendingTargetId = target.getUUID();
        this.hissChargeTimer = AntarchySettings.basiliskHissChargeTicks();
        this.hissCooldown = AntarchySettings.basiliskHissCooldownTicks();
        this.stopActiveMovement();
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    private void tickPreyPetrification() {
        if (this.preyPetrifyCooldown > 0) {
            this.preyPetrifyCooldown--;
            return;
        }

        if (this.getTarget() != null || this.hissChargeTimer > 0 || this.isCommittedAttackActive()) {
            return;
        }

        this.preyPetrifyCooldown = AntarchySettings.basiliskPreyPetrifyCooldownTicks();
        LivingEntity prey = this.findNearestPrey();
        if (prey == null) {
            return;
        }

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                AntarchySoundEvents.BASILISK_HISS.get(), this.getSoundSource(), 1.35F, 0.95F);
        this.getLookControl().setLookAt(prey, 30.0F, 30.0F);
        prey.addEffect(new MobEffectInstance(
                AntarchyObjects.PARALYZED_EFFECT.get(),
                AntarchySettings.basiliskPreyPetrifyTicks(),
                0,
                false,
                true,
                true
        ));
    }

    @Nullable
    private Player getPendingPlayerTarget() {
        if (!(this.level() instanceof ServerLevel serverLevel) || this.pendingTargetId == null) {
            return null;
        }

        return serverLevel.getPlayerByUUID(this.pendingTargetId);
    }

    @Nullable
    private Player findGazingPlayer() {
        LivingEntity currentTarget = this.getTarget();
        if (currentTarget instanceof Player player && this.canMaintainGazeOn(player)) {
            return player;
        }

        Player nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Player player : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(AntarchySettings.basiliskGazeRange()))) {
            if (!this.canMaintainGazeOn(player)) {
                continue;
            }

            double distance = player.distanceToSqr(this);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = player;
            }
        }

        return nearest;
    }

    private boolean canMaintainGazeOn(@Nullable Player player) {
        if (!this.canTargetPlayer(player)) {
            return false;
        }
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN)) {
            return false;
        }
        if (player.distanceToSqr(this) > AntarchySettings.basiliskGazeRange() * AntarchySettings.basiliskGazeRange()) {
            return false;
        }

        return this.isPlayerGazingAtMe(player) && this.isFacingPlayerForGaze(player) && this.hasLineOfSight(player);
    }

    private boolean isPlayerGazingAtMe(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 toMe = this.getEyePosition().subtract(eye).normalize();
        return player.getLookAngle().dot(toMe) >= AntarchySettings.basiliskGazeDotThreshold();
    }

    private boolean isFacingPlayerForGaze(Player player) {
        Vec3 toPlayer = player.getEyePosition().subtract(this.getEyePosition());
        if (toPlayer.lengthSqr() < 1.0E-6D) {
            return true;
        }

        return this.getViewVector(1.0F).normalize().dot(toPlayer.normalize()) >= AntarchySettings.basiliskGazeFacingThreshold();
    }

    private boolean canTargetPlayer(@Nullable Player player) {
        return player != null
                && player.isAlive()
                && !player.isDeadOrDying()
                && !player.isSpectator()
                && !player.isCreative();
    }

    @Nullable
    private LivingEntity findNearestPrey() {
        LivingEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(AntarchySettings.basiliskPreyPetrifyRange()))) {
            if (entity == this || entity instanceof Player || entity.isDeadOrDying()) {
                continue;
            }
            if (!entity.is(AntarchyTags.Entities.BASILISK_PREY)) {
                continue;
            }
            if (entity.is(AntarchyTags.Entities.PARALYSIS_IMMUNE)) {
                continue;
            }
            if (!this.hasLineOfSight(entity)) {
                continue;
            }

            double distance = entity.distanceToSqr(this);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = entity;
            }
        }

        return nearest;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<BasiliskEntity>("main", 3, this::mainController)
                .receiveTriggeredAnimations()
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler<>())
                .triggerableAnim("attack", ATTACK_ANIM));
    }

    private PlayState mainController(AnimationTest<BasiliskEntity> state) {
        if (state.controller().isPlayingTriggeredAnimation()) {
            return PlayState.CONTINUE;
        }
        if (this.isDeadOrDying()) {
            return state.setAndContinue(DEATH_ANIM);
        }
        if (this.attackAnimTicks > 0) {
            return state.setAndContinue(ATTACK_ANIM);
        }
        if (this.getAnimationState() == ANIM_WALK || state.isMoving()) {
            return state.setAndContinue(WALK_ANIM);
        }
        return state.setAndContinue(IDLE_ANIM);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == ATTACK_ENTITY_EVENT) {
            this.attackAnimTicks = AntarchySettings.basiliskAttackAnimTicks();
            this.setAnimationState(ANIM_ATTACK);
            return;
        }
        super.handleEntityEvent(id);
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide()) {
            this.setAnimationState(ANIM_DEATH);
            this.resetTransientCombatState();
            this.hissCooldown = AntarchySettings.basiliskHissCooldownTicks();
            this.preyPetrifyCooldown = AntarchySettings.basiliskPreyPetrifyCooldownTicks();
            this.setDeltaMovement(Vec3.ZERO);
        }
        super.die(damageSource);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt(TAG_HISS_COOLDOWN, this.hissCooldown);
        output.putInt(TAG_PREY_PETRIFY_COOLDOWN, this.preyPetrifyCooldown);
        output.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        if (this.glimmerEchoOwner != null) {
            output.putString(GLIMMER_ECHO_OWNER_KEY, this.glimmerEchoOwner.toString());
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.hissCooldown = input.getInt(TAG_HISS_COOLDOWN)
                .map(value -> Math.max(0, value))
                .orElseGet(AntarchySettings::basiliskHissCooldownTicks);
        this.preyPetrifyCooldown = input.getInt(TAG_PREY_PETRIFY_COOLDOWN)
                .map(value -> Math.max(0, value))
                .orElseGet(AntarchySettings::basiliskPreyPetrifyCooldownTicks);
        this.setGlimmerEcho(input.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        this.glimmerEchoOwner = input.getString(GLIMMER_ECHO_OWNER_KEY).flatMap(value -> {
            try {
                return Optional.of(UUID.fromString(value));
            } catch (IllegalArgumentException exception) {
                return Optional.<UUID>empty();
            }
        }).orElse(null);
        this.resetTransientCombatState();
        this.setAnimationState(ANIM_IDLE);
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

    private void updateAnimationState() {
        if (this.isDeadOrDying()) {
            this.setAnimationState(ANIM_DEATH);
            return;
        }
        if (this.attackAnimTicks > 0) {
            this.setAnimationState(ANIM_ATTACK);
            return;
        }
        if (this.getTarget() != null || this.hissChargeTimer > 0 || this.pendingTargetId != null) {
            this.setAnimationState(ANIM_WALK);
            return;
        }
        if (this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4D) {
            this.setAnimationState(ANIM_WALK);
            return;
        }
        this.setAnimationState(ANIM_IDLE);
    }

    private int getAnimationState() {
        return this.entityData.get(ANIMATION_STATE);
    }

    private void setAnimationState(int state) {
        if (this.entityData.get(ANIMATION_STATE) != state) {
            this.entityData.set(ANIMATION_STATE, state);
            if (state == ANIM_ATTACK) {
                this.triggerAnim("main", "attack");
            }
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return 20;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (target instanceof Player player) {
            return this.canTargetPlayer(player) && super.canAttack(target);
        }
        return super.canAttack(target);
    }

    @Override
    public float maxUpStep() {
        return 1.5F;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effectInstance) {
        Holder<MobEffect> effect = effectInstance.getEffect();
        if (effect == MobEffects.POISON) {
            return false;
        }
        if (effect == AntarchyObjects.PARALYZED_EFFECT.get()) {
            return false;
        }
        return super.canBeAffected(effectInstance);
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        double reach = AntarchySettings.basiliskAttackReach() + 4.0D;
        return this.distanceToSqr(target) <= reach * reach;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AntarchySoundEvents.BASILISK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.BASILISK_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    private boolean isCommittedAttackActive() {
        return this.attackAnimTicks > 0;
    }

    private boolean isBusyWithAction() {
        return this.hissChargeTimer > 0 || this.isCommittedAttackActive();
    }

    private float resolveCommittedAttackYaw() {
        LivingEntity target = this.getTarget();
        if (target != null) {
            Vec3 toTarget = target.position().subtract(this.position());
            if (toTarget.horizontalDistanceSqr() > 1.0E-6D) {
                return (float)(Mth.atan2(toTarget.z, toTarget.x) * (180.0D / Math.PI)) - 90.0F;
            }
        }
        return this.yBodyRot;
    }

    private void lockBodyYaw(float yaw) {
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
    }

    private void stopActiveMovement() {
        this.getNavigation().stop();
        if (this.getMoveControl() instanceof BasiliskMoveControl moveControl) {
            moveControl.halt();
        }
        this.setSpeed(0.0F);
        this.setZza(0.0F);
    }

    private void resetTransientCombatState() {
        this.attackAnimTicks = 0;
        this.attackDamagePending = false;
        this.attackCooldown = 0;
        this.committedAttackYaw = Float.NaN;
        this.hissChargeTimer = 0;
        this.pendingTargetId = null;
        this.stopActiveMovement();
    }

    private static final class BasiliskMoveControl extends MoveControl {
        private BasiliskMoveControl(Mob mob) {
            super(mob);
        }

        public void halt() {
            this.operation = MoveControl.Operation.WAIT;
        }

        @Override
        public void tick() {
            if (((BasiliskEntity) this.mob).isBusyWithAction()) {
                this.mob.setZza(0.0F);
                return;
            }
            if (this.operation == MoveControl.Operation.MOVE_TO) {
                this.operation = MoveControl.Operation.WAIT;
                double dx = this.wantedX - this.mob.getX();
                double dz = this.wantedZ - this.mob.getZ();
                double dy = this.wantedY - this.mob.getY();
                if (dx * dx + dy * dy + dz * dz < 2.5E-7D) {
                    this.mob.setZza(0.0F);
                    return;
                }
                float turnRate = this.getDynamicTurnRate();
                float targetYaw = (float)(Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
                this.mob.setYRot(this.rotlerp(this.mob.getYRot(), targetYaw, turnRate));
                this.mob.setSpeed((float)(this.speedModifier * this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));
                this.mob.setZza(1.0F);
            }
        }

        private float getDynamicTurnRate() {
            double baseSpeed = Math.max(0.01D, this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
            double intendedSpeed = Math.max(0.0D, this.speedModifier * baseSpeed);
            double normalizedSpeed = Mth.clamp(intendedSpeed / (baseSpeed * 1.2D), 0.0D, 1.0D);
            return Mth.lerp((float) normalizedSpeed, MAX_TURN_RATE_DEG_PER_TICK, MIN_TURN_RATE_DEG_PER_TICK);
        }
    }

    private final class PersistentNearestAttackableTargetGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
        PersistentNearestAttackableTargetGoal(Class<T> targetType, int randomInterval, Predicate<LivingEntity> predicate) {
            super(BasiliskEntity.this, targetType, randomInterval, true, false, (target, level) -> predicate.test(target));
            this.unseenMemoryTicks = 200;
        }
    }

    private final class BasiliskMeleeAttackGoal extends MeleeAttackGoal {
        private boolean wasInMeleeRange;

        private BasiliskMeleeAttackGoal() {
            super(BasiliskEntity.this, 1.2D, true);
        }

        @Override
        public void tick() {
            if (BasiliskEntity.this.hissChargeTimer > 0 || BasiliskEntity.this.attackAnimTicks > 0) {
                this.stopMovement();
                return;
            }

            LivingEntity target = BasiliskEntity.this.getTarget();
            if (target != null) {
                BasiliskEntity.this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }

            if (target != null && BasiliskEntity.this.isWithinMeleeAttackRange(target)) {
                this.wasInMeleeRange = true;
                this.stopMovement();
                this.checkAndPerformAttack(target);
                return;
            }

            if (this.wasInMeleeRange && target != null) {
                this.wasInMeleeRange = false;
                BasiliskEntity.this.getNavigation().moveTo(target, 1.2D);
            }

            super.tick();
        }

        private void stopMovement() {
            BasiliskEntity.this.stopActiveMovement();
        }

        @Override
        public boolean canUse() {
            if (BasiliskEntity.this.isBusyWithAction()) {
                return false;
            }
            LivingEntity target = BasiliskEntity.this.getTarget();
            if (target == null || !target.isAlive()) {
                return false;
            }
            if (target instanceof Player p && (p.isCreative() || p.isSpectator())) {
                return false;
            }
            return true;
        }

        @Override
        public void start() {
            this.wasInMeleeRange = false;
            LivingEntity target = BasiliskEntity.this.getTarget();
            if (target != null && !BasiliskEntity.this.isBusyWithAction()) {
                BasiliskEntity.this.getNavigation().moveTo(target, 1.2D);
            }
            BasiliskEntity.this.setAggressive(true);
        }

        @Override
        public boolean canContinueToUse() {
            return BasiliskEntity.this.isBusyWithAction() || super.canContinueToUse();
        }

        @Override
        public void stop() {
            super.stop();
            BasiliskEntity.this.setAggressive(false);
            this.stopMovement();
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target) {
            if (BasiliskEntity.this.attackAnimTicks > 0) {
                return;
            }
            if (BasiliskEntity.this.attackCooldown > 0) {
                return;
            }
            if (!BasiliskEntity.this.isWithinMeleeAttackRange(target)) {
                return;
            }
            if (!BasiliskEntity.this.getSensing().hasLineOfSight(target)) {
                return;
            }

            BasiliskEntity.this.attackCooldown = 20;
            BasiliskEntity.this.performAoeAttack();
        }
    }
}
