package com.craisinlord.antarchy.content.entity.basilisk;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchyOptions;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.ClipClockController;
import com.craisinlord.antarchy.content.entity.ConfiguredMobSpawnUtil;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.SteadfastMonster;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.item.BasiliskStatues;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.keyframehandler.AutoPlayingSoundKeyframeHandler;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

public class BasiliskEntity extends SteadfastMonster implements GeoEntity, GlimmerEcho, GroundMarkSource {
    private static final EntityDataAccessor<Integer> ANIMATION =
            SynchedEntityData.defineId(BasiliskEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_SERIAL =
            SynchedEntityData.defineId(BasiliskEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> STARE_YAW =
            SynchedEntityData.defineId(BasiliskEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STARE_RANGE =
            SynchedEntityData.defineId(BasiliskEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SECOND_HALF =
            SynchedEntityData.defineId(BasiliskEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO =
            SynchedEntityData.defineId(BasiliskEntity.class, EntityDataSerializers.BOOLEAN);
    private static final String GLIMMER_ECHO_OWNER_KEY = "GlimmerEchoOwner";
    private static final ResourceKey<Biome> FUNGAL_RESERVE = ResourceKey.create(Registries.BIOME, Antarchy.id("fungal_reserve"));
    private static final String TAG_PREY_PETRIFY_COOLDOWN = "BasiliskPreyPetrifyCooldown";
    private static final String TAG_SECOND_HALF = "BasiliskSecondHalf";
    private static final String TAG_STARE_COOLDOWN = "BasiliskStareCooldown";

    public static final int ANIM_IDLE = 0;
    public static final int ANIM_WALK = 1;
    public static final int ANIM_STRIKE = 2;
    public static final int ANIM_DEATH = 3;
    public static final int ANIM_SPIT = 4;
    public static final int ANIM_STARE = 5;
    public static final int ANIM_SWEEP = 6;
    public static final int ANIM_WRITHE = 7;
    public static final int ANIM_RUSH = 8;
    public static final int ANIM_BITE = 9;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation STARE_ANIM = RawAnimation.begin().thenPlay("stare");
    private static final RawAnimation SWEEP_ANIM = RawAnimation.begin().thenPlay("tail_sweep");
    private static final RawAnimation DEATH_ANIM = RawAnimation.begin().thenPlayAndHold("death");

    private static final int STRIKE_FACE = 12;
    private static final int STRIKE_HIT_FROM = STRIKE_FACE + 10;
    private static final int STRIKE_HIT_TO = STRIKE_FACE + 17;
    private static final int STRIKE_END = STRIKE_FACE + 25;
    private static final double STRIKE_REACH = 7.5D;
    private static final int WRITHE = 20;
    private static final int WRITHE_AFTER_STARE = 27;
    private static final double RUSH_SPEED = 0.52D;
    private static final double RUSH_MAX = 16.0D;
    private static final int BITE_HIT_FROM = 8;
    private static final int BITE_HIT_TO = 14;
    private static final int BITE_END = 20;
    private static final int SPIT_FACE = 10;
    private static final int SPIT_RELEASE = SPIT_FACE + 10;
    private static final int SPIT_END = SPIT_FACE + 20;
    private static final double SPIT_MIN = 8.0D;
    private static final double SPIT_MAX = 24.0D;
    private static final int SWEEP_HIT_FROM = 26;
    private static final int SWEEP_HIT_TO = 33;
    private static final int SWEEP_END = 42;
    private static final double SWEEP_REACH = 8.0D;
    private static final int RECOVER = 10;
    private static final float TURN_PER_TICK = 15.0F;

    private static final float MIN_TURN_RATE_DEG_PER_TICK = 5.5F;
    private static final float MAX_TURN_RATE_DEG_PER_TICK = 13.5F;

    private enum Act { NONE, STRIKE, RUSH, SPIT, STARE, SWEEP }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final EntityLinkedServerBossEvent bossEvent;
    private final List<BasiliskGlob> globs = new ArrayList<>();
    private final Set<UUID> struck = new HashSet<>();

    private Act act = Act.NONE;
    private int actTick;
    private float lockedYaw;
    private int writhe;
    private int rushTicks;
    private boolean biting;
    private int recover;
    private int stareCooldown = 100;
    private int spitCooldown;
    private int rushCooldown;
    private int sweepCooldown;
    private int chaseRepath;

    private int preyPetrifyCooldown = AntarchySettings.basiliskPreyPetrifyCooldownTicks();
    @Nullable private UUID glimmerEchoOwner;
    @Nullable private UUID statueWitness;
    private boolean deadStatue;

    private int clientActionAge;
    private int clientSerial = -1;
    private int lastSerial = -1;
    @Nullable private ClipClockController<BasiliskEntity> clip;
    @Nullable
    private GroundMark stareMark;

    public BasiliskEntity(EntityType<? extends BasiliskEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = AntarchySettings.basiliskXpReward();
        this.moveControl = new BasiliskMoveControl(this);
        this.bossEvent = new EntityLinkedServerBossEvent(this, this.getDisplayName(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
        this.bossEvent.setVisible(false);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIMATION, ANIM_IDLE);
        builder.define(ACTION_SERIAL, 0);
        builder.define(STARE_YAW, 0.0F);
        builder.define(STARE_RANGE, 32.0F);
        builder.define(SECOND_HALF, false);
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

    private float scaled(double damage) {
        return (float) damage * GlimmerEchoes.ownerDamageMultiplier(this, this.glimmerEchoOwner);
    }

    private float biteDamage() {
        return this.scaled(this.getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.basiliskHealth())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.basiliskMovementSpeed())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.basiliskAttackDamage())
                .add(Attributes.ARMOR, AntarchySettings.basiliskArmor())
                .add(Attributes.KNOCKBACK_RESISTANCE, AntarchySettings.basiliskKnockbackResistance())
                .add(Attributes.FOLLOW_RANGE, Math.max(AntarchySettings.basiliskFollowRange(), 32.0D))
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
        this.goalSelector.addGoal(1, new BasiliskFightGoal());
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
        return target.hurtServer(level, AntarchyDamageSources.basiliskBite(level, this), this.biteDamage());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            int serial = this.entityData.get(ACTION_SERIAL);
            if (serial != this.clientSerial) {
                this.clientSerial = serial;
                this.clientActionAge = 0;
                this.stareMark = this.animation() == ANIM_STARE ? this.stareWedge(BossClock.now(this.level())) : null;
            } else {
                this.clientActionAge++;
            }
            return;
        }
        if (this.isDeadOrDying()) {
            return;
        }
        if (this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 8, 2);
            if (GlimmerEchoes.tickOwnedSummon(this, this.glimmerEchoOwner)) {
                return;
            }
        }
        ServerLevel level = (ServerLevel) this.level();
        if (this.stareCooldown > 0) this.stareCooldown--;
        if (this.spitCooldown > 0) this.spitCooldown--;
        if (this.rushCooldown > 0) this.rushCooldown--;
        if (this.sweepCooldown > 0) this.sweepCooldown--;
        if (this.recover > 0) this.recover--;

        float spitDamage = this.scaled(AntarchyOptions.BASILISK_SPIT_DAMAGE.get());
        for (BasiliskGlob glob : List.copyOf(this.globs)) {
            glob.tick(level, this, spitDamage);
        }
        this.globs.removeIf(BasiliskGlob::done);

        if (!this.isSecondHalf() && this.getHealth() <= this.getMaxHealth() * 0.5F && !this.isGlimmerEcho()) {
            this.entityData.set(SECOND_HALF, true);
            this.playSound(AntarchySoundEvents.BASILISK_HURT.get(), 1.6F, 0.75F);
            this.playSound(AntarchySoundEvents.BASILISK_HISS.get(), 1.6F, 0.85F);
        }

        if (this.act != Act.NONE) {
            this.tickAct(level);
        }
        this.tickPreyPetrification(level);
        this.tickBossBar(level);
        if (this.act == Act.NONE) {
            boolean moving = this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4D || !this.getNavigation().isDone();
            this.setAnimation(moving ? ANIM_WALK : ANIM_IDLE, false);
        }
    }

    public boolean isSecondHalf() {
        return this.entityData.get(SECOND_HALF);
    }

    private boolean busy() {
        return this.act != Act.NONE;
    }

    private void choose(LivingEntity target) {
        if (!(target instanceof Player) && this.preyPetrifyCooldown <= 0) {
            return;
        }
        double distance = this.position().subtract(target.position()).horizontalDistance();
        boolean sees = this.getSensing().hasLineOfSight(target);
        double stareRange = AntarchyOptions.BASILISK_STARE_RANGE.get();
        if (sees && this.stareCooldown <= 0 && distance <= stareRange && target instanceof Player
                && AntarchySettings.basiliskPetrifyingGazeEnabled() && !this.isGlimmerEcho()) {
            this.startStare(target);
            return;
        }
        if (this.isSecondHalf() && this.sweepCooldown <= 0 && distance < SWEEP_REACH && this.ahead(target) < 1.5D) {
            this.start(Act.SWEEP, ANIM_SWEEP);
            this.lockedYaw = this.yBodyRot;
            this.hiss(0.6F, 1.2F);
            return;
        }
        if (distance <= STRIKE_REACH - 1.0D) {
            this.start(Act.STRIKE, ANIM_IDLE);
            this.hiss(0.9F, 1.0F);
            return;
        }
        boolean rushReady = sees && this.rushCooldown <= 0 && distance > 9.0D && distance <= 26.0D;
        boolean spitReady = sees && this.spitCooldown <= 0 && distance >= SPIT_MIN && distance <= SPIT_MAX;
        if (rushReady && (!spitReady || this.random.nextBoolean())) {
            this.startRush(WRITHE);
            return;
        }
        if (spitReady) {
            this.start(Act.SPIT, ANIM_IDLE);
            this.hiss(0.8F, 1.5F);
            return;
        }
        this.chase(target);
    }

    private void chase(LivingEntity target) {
        if (--this.chaseRepath <= 0 || this.getNavigation().isDone()) {
            this.chaseRepath = 10;
            this.getNavigation().moveTo(target, 1.2D);
        }
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    private void start(Act act, int animation) {
        this.act = act;
        this.actTick = 0;
        this.struck.clear();
        this.biting = false;
        this.stopActiveMovement();
        this.setAnimation(animation, true);
    }

    private void startStare(LivingEntity target) {
        this.start(Act.STARE, ANIM_STARE);
        this.lockedYaw = yawTo(this.position(), target.position());
        this.lockBodyYaw(this.lockedYaw);
        this.entityData.set(STARE_YAW, this.lockedYaw);
        this.entityData.set(STARE_RANGE, (float) AntarchyOptions.BASILISK_STARE_RANGE.get());
        this.stareCooldown = 220 + this.random.nextInt(60);
        this.hiss(1.4F, 0.8F);
    }

    private void startRush(int writheTicks) {
        this.start(Act.RUSH, ANIM_WRITHE);
        this.writhe = writheTicks;
        this.rushTicks = 0;
        this.hiss(1.0F, 1.3F);
    }

    private void end(int cooldown) {
        this.act = Act.NONE;
        this.recover = cooldown;
        this.stopActiveMovement();
        this.setAnimation(ANIM_IDLE, false);
    }

    private void tickAct(ServerLevel level) {
        LivingEntity target = this.getTarget();
        int t = this.actTick++;
        switch (this.act) {
            case STRIKE -> {
                if (t < STRIKE_FACE - 1) {
                    this.face(target);
                } else if (t == STRIKE_FACE - 1) {
                    this.lockedYaw = this.yBodyRot;
                } else if (t == STRIKE_FACE) {
                    this.setAnimation(ANIM_STRIKE, true);
                }
                if (t >= STRIKE_FACE - 1) {
                    this.lockBodyYaw(this.lockedYaw);
                }
                if (t >= STRIKE_HIT_FROM && t <= STRIKE_HIT_TO) {
                    this.bite(level, this.biteDamage());
                }
                if (t >= STRIKE_END) {
                    this.end(RECOVER + this.random.nextInt(8));
                }
            }
            case SPIT -> {
                if (t < SPIT_FACE) {
                    this.face(target);
                } else {
                    if (t == SPIT_FACE) {
                        this.lockedYaw = this.yBodyRot;
                        this.setAnimation(ANIM_SPIT, true);
                    }
                    this.lockBodyYaw(this.lockedYaw);
                }
                if (t == SPIT_RELEASE && target != null) {
                    this.lockedYaw = yawTo(this.position(), target.position());
                    this.lockBodyYaw(this.lockedYaw);
                    Vec3 mouth = this.position().add(BasiliskStare.forward(this.lockedYaw).scale(2.6D)).add(0.0D, 2.6D, 0.0D);
                    this.globs.add(new BasiliskGlob(mouth, target.position().add(0.0D, 0.1D, 0.0D)));
                    this.playSound(SoundEvents.LLAMA_SPIT, 1.2F, 0.7F);
                }
                if (t >= SPIT_END) {
                    this.spitCooldown = 30;
                    this.end(RECOVER);
                }
            }
            case STARE -> {
                this.lockBodyYaw(this.lockedYaw);
                if (t == BasiliskStare.LAND) {
                    this.hiss(1.6F, 1.15F);
                }
                if (t >= BasiliskStare.LAND && t < BasiliskStare.LAND + BasiliskStare.HOLD) {
                    this.gaze(level);
                }
                if (t >= BasiliskStare.LENGTH) {
                    if (this.isSecondHalf() && target != null && this.random.nextFloat() < 0.6F) {
                        this.startRush(WRITHE_AFTER_STARE);
                    } else {
                        this.end(RECOVER);
                    }
                }
            }
            case RUSH -> this.tickRush(level, target, t);
            case SWEEP -> {
                this.lockBodyYaw(this.lockedYaw);
                if (t >= SWEEP_HIT_FROM && t <= SWEEP_HIT_TO) {
                    this.sweep(level, t);
                }
                if (t >= SWEEP_END) {
                    this.sweepCooldown = 80;
                    this.end(RECOVER + 5);
                }
            }
            case NONE -> {
            }
        }
    }

    private void tickRush(ServerLevel level, @Nullable LivingEntity target, int t) {
        if (t < this.writhe) {
            if (t < this.writhe - 4) {
                this.face(target);
                this.lockedYaw = this.yBodyRot;
            }
            this.lockBodyYaw(this.lockedYaw);
            if (t == this.writhe - 1) {
                double distance = target == null ? 8.0D : this.position().subtract(target.position()).horizontalDistance();
                double length = Math.clamp(distance - 5.0D, 3.0D, RUSH_MAX);
                this.rushTicks = Mth.ceil(length / RUSH_SPEED);
                this.setAnimation(ANIM_RUSH, true);
            }
            return;
        }
        this.lockBodyYaw(this.lockedYaw);
        int moving = t - this.writhe;
        if (!this.biting) {
            Vec3 forward = BasiliskStare.forward(this.lockedYaw);
            this.setDeltaMovement(forward.x * RUSH_SPEED, this.getDeltaMovement().y, forward.z * RUSH_SPEED);
            EntityMotionSync.mark(this);
            this.rushContact(level, forward);
            if (moving >= this.rushTicks || (moving > 2 && this.horizontalCollision)) {
                this.biting = true;
                this.rushTicks = moving;
                this.actTick = this.writhe + this.rushTicks + 1;
                this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
                this.struck.clear();
                this.setAnimation(ANIM_BITE, true);
            }
            return;
        }
        int bite = t - this.writhe - this.rushTicks - 1;
        if (bite >= BITE_HIT_FROM && bite <= BITE_HIT_TO) {
            this.bite(level, this.biteDamage());
        }
        if (bite >= BITE_END) {
            this.rushCooldown = 60;
            this.end(RECOVER + 5);
        }
    }

    private void face(@Nullable LivingEntity target) {
        if (target == null) {
            return;
        }
        float want = yawTo(this.position(), target.position());
        float yaw = Mth.approachDegrees(this.yBodyRot, want, TURN_PER_TICK);
        this.lockBodyYaw(yaw);
    }

    private void bite(ServerLevel level, float damage) {
        Vec3 forward = BasiliskStare.forward(this.lockedYaw);
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        Vec3 origin = this.position();
        for (LivingEntity entity : this.victims(STRIKE_REACH + 1.5D)) {
            AABB box = entity.getBoundingBox();
            if (box.maxY < origin.y - 0.9D || box.minY > origin.y + 3.2D) {
                continue;
            }
            Vec3 to = box.getCenter().subtract(origin);
            double ahead = to.dot(forward);
            double side = Math.abs(to.dot(right));
            if (ahead < 1.0D || ahead > STRIKE_REACH || side > 0.9D + entity.getBbWidth() * 0.5D + Math.max(0.0D, ahead * 0.08D)) {
                continue;
            }
            if (this.struck.add(entity.getUUID())) {
                entity.hurtServer(level, AntarchyDamageSources.basiliskBite(level, this), damage);
            }
        }
    }

    private void rushContact(ServerLevel level, Vec3 forward) {
        Vec3 front = this.position().add(forward.scale(2.2D));
        float damage = this.scaled(AntarchyOptions.BASILISK_RUSH_DAMAGE.get());
        for (LivingEntity entity : this.victims(4.0D)) {
            Vec3 at = entity.position();
            if (Math.abs(at.y - this.getY()) > 2.5D || at.subtract(front).horizontalDistance() > 1.6D + entity.getBbWidth() * 0.5D) {
                continue;
            }
            if (this.struck.add(entity.getUUID()) && entity.hurtServer(level, AntarchyDamageSources.basiliskBite(level, this), damage)) {
                EntityMotionSync.knockback(entity, 0.8D, -forward.x, -forward.z, AntarchyDamageSources.basiliskBite(level, this), damage);
            }
        }
    }

    private void sweep(ServerLevel level, int t) {
        Vec3 forward = BasiliskStare.forward(this.lockedYaw);
        if (t == SWEEP_HIT_FROM) {
            this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.6F);
        }
        float damage = this.scaled(AntarchyOptions.BASILISK_SWEEP_DAMAGE.get());
        for (LivingEntity entity : this.victims(SWEEP_REACH + 1.0D)) {
            Vec3 to = entity.position().subtract(this.position());
            if (Math.abs(to.y) > 2.5D || to.horizontalDistance() > SWEEP_REACH + entity.getBbWidth() * 0.5D || to.dot(forward) > 1.0D) {
                continue;
            }
            if (this.struck.add(entity.getUUID()) && entity.hurtServer(level, AntarchyDamageSources.basiliskBite(level, this), damage)) {
                Vec3 away = new Vec3(to.x, 0.0D, to.z).normalize();
                EntityMotionSync.knockback(entity, 1.6D, -away.x, -away.z, AntarchyDamageSources.basiliskBite(level, this), damage);
            }
        }
    }

    private void gaze(ServerLevel level) {
        double range = AntarchyOptions.BASILISK_STARE_RANGE.get();
        Vec3 apex = BasiliskStare.apex(this.position(), this.lockedYaw);
        Vec3 eyes = apex.add(0.0D, 3.4D, 0.0D);
        for (Player player : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(range + 2.0D, 16.0D, range + 2.0D))) {
            if (!this.canTargetPlayer(player) || player.hasEffect(AntarchyObjects.PARALYZED_EFFECT.get())
                    || player.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN)
                    || !BasiliskStare.inside(apex, this.lockedYaw, range, player.position(), 0.3D)) {
                continue;
            }
            HitResult wall = level.clip(new ClipContext(eyes, player.getEyePosition(), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this));
            if (wall.getType() != HitResult.Type.MISS) {
                continue;
            }
            player.addEffect(new MobEffectInstance(AntarchyObjects.PARALYZED_EFFECT.get(),
                    AntarchySettings.basiliskPlayerParalyzeTicks(), 0, false, true, true), this);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                    player.getX(), player.getY() + 1.0D, player.getZ(), 30, 0.3D, 0.6D, 0.3D, 0.1D);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), BlockSounds.vanilla("block.basalt.place"), this.getSoundSource(), 1.3F, 0.6F);
        }
    }

    private List<LivingEntity> victims(double radius) {
        return this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius, 3.0D, radius),
                entity -> entity != this && entity.isAlive() && this.canAttack(entity) && !this.isAlliedTo(entity)
                        && !(entity instanceof Player player && !this.canTargetPlayer(player)));
    }

    private double ahead(LivingEntity target) {
        Vec3 forward = BasiliskStare.forward(this.yBodyRot);
        Vec3 to = target.position().subtract(this.position());
        return to.x * forward.x + to.z * forward.z;
    }

    private void hiss(float volume, float pitch) {
        this.playSound(AntarchySoundEvents.BASILISK_HISS.get(), volume, pitch);
    }

    private void tickPreyPetrification(ServerLevel level) {
        if (this.preyPetrifyCooldown > 0) {
            this.preyPetrifyCooldown--;
            return;
        }
        if (this.getTarget() instanceof Player || this.busy()) {
            return;
        }
        this.preyPetrifyCooldown = AntarchySettings.basiliskPreyPetrifyCooldownTicks();
        LivingEntity prey = this.findNearestPrey();
        if (prey == null) {
            return;
        }
        this.playSound(AntarchySoundEvents.BASILISK_HISS.get(), 1.35F, 0.95F);
        this.getLookControl().setLookAt(prey, 30.0F, 30.0F);
        if (prey instanceof Mob mob && level.getGameRules().get(GameRules.MOB_GRIEFING)
                && !this.isGlimmerEcho() && BasiliskStatues.petrifyPrey(level, mob)) {
            if (this.getTarget() == prey) {
                this.setTarget(null);
            }
            return;
        }
        prey.addEffect(new MobEffectInstance(AntarchyObjects.PARALYZED_EFFECT.get(),
                AntarchySettings.basiliskPreyPetrifyTicks(), 0, false, true, true));
    }

    @Nullable
    private LivingEntity findNearestPrey() {
        LivingEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(AntarchySettings.basiliskPreyPetrifyRange()))) {
            if (entity == this || entity instanceof Player || entity.isDeadOrDying()
                    || !entity.is(AntarchyTags.Entities.BASILISK_PREY)
                    || entity.is(AntarchyTags.Entities.PARALYSIS_IMMUNE)
                    || !this.hasLineOfSight(entity)) {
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

    private void tickBossBar(ServerLevel level) {
        if (this.isGlimmerEcho()) {
            return;
        }
        boolean fighting = this.getTarget() instanceof Player;
        this.bossEvent.setVisible(fighting);
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.tickCount % 10 != 0) {
            return;
        }
        for (ServerPlayer player : List.copyOf(this.bossEvent.getPlayers())) {
            if (!player.isAlive() || player.level() != level || player.distanceToSqr(this) > 48.0D * 48.0D) {
                this.bossEvent.removePlayer(player);
            }
        }
        if (fighting) {
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(40.0D))) {
                this.bossEvent.addPlayer(player);
            }
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    private void setAnimation(int animation, boolean restart) {
        if (restart || this.entityData.get(ANIMATION) != animation) {
            this.entityData.set(ANIMATION, animation);
            this.entityData.set(ACTION_SERIAL, this.entityData.get(ACTION_SERIAL) + 1);
        }
    }

    public int animation() {
        return this.entityData.get(ANIMATION);
    }

    public boolean eyesBurning() {
        return this.animation() == ANIM_STARE && this.clientActionAge <= BasiliskStare.LAND + BasiliskStare.HOLD + 6;
    }

    private GroundMark stareWedge(long now) {
        float yaw = this.stareYaw();
        Vec3 forward = BasiliskStare.forward(yaw);
        double back = BasiliskStare.BASE / Math.tan(BasiliskStare.HALF_ANGLE);
        Vec3 point = BasiliskStare.apex(this.position(), yaw).subtract(forward.scale(back));
        return GroundMark.wedge(point, this.stareRange() + back, BasiliskStare.HALF_ANGLE, -yaw * Mth.DEG_TO_RAD,
                now, now + BasiliskStare.LAND, BasiliskStare.HOLD, 0.0D);
    }

    @Override
    public List<GroundMark> groundMarks() {
        return this.stareMark != null && this.animation() == ANIM_STARE ? List.of(this.stareMark) : List.of();
    }

    @Override
    public boolean marksGround(GroundMark mark, Level level, BlockPos floor) {
        float yaw = this.stareYaw();
        Vec3 apex = BasiliskStare.apex(this.position(), yaw);
        Vec3 spot = new Vec3(floor.getX() + 0.5D, floor.getY() + 1.0D, floor.getZ() + 0.5D);
        if (spot.y > this.getY() + 1.6D || !BasiliskStare.inside(apex, yaw, this.stareRange(), spot, 0.75D)) {
            return false;
        }
        Vec3 eyes = apex.add(0.0D, 3.4D, 0.0D);
        return level.clip(new ClipContext(eyes, spot.add(0.0D, 1.6D, 0.0D), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }

    public float stareYaw() {
        return this.entityData.get(STARE_YAW);
    }

    public float stareRange() {
        return this.entityData.get(STARE_RANGE);
    }

    public boolean isDeadStatue() {
        return this.deadStatue;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        this.clip = new ClipClockController<BasiliskEntity>("main", 3, this::mainController);
        controllers.add(this.clip.setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler<>()));
    }

    public double sweepTick() {
        return this.clip == null || this.animation() != ANIM_SWEEP ? ClipClockController.NOT_PLAYING : this.clip.clipTick();
    }

    private PlayState mainController(AnimationTest<BasiliskEntity> state) {
        AnimationController<BasiliskEntity> controller = state.controller();
        if (this.isDeadOrDying()) {
            controller.setAnimationSpeed(1.0D);
            return state.setAndContinue(DEATH_ANIM);
        }
        int animation = this.animation();
        int serial = this.entityData.get(ACTION_SERIAL);
        boolean oneShot = animation == ANIM_STRIKE || animation == ANIM_SPIT || animation == ANIM_BITE
                || animation == ANIM_STARE || animation == ANIM_SWEEP;
        if (serial != this.lastSerial) {
            this.lastSerial = serial;
            if (oneShot) {
                controller.reset();
            }
        }
        switch (animation) {
            case ANIM_STRIKE -> {
                controller.setAnimationSpeed(0.8D);
                return state.setAndContinue(ATTACK_ANIM);
            }
            case ANIM_SPIT, ANIM_BITE -> {
                controller.setAnimationSpeed(1.0D);
                return state.setAndContinue(ATTACK_ANIM);
            }
            case ANIM_STARE -> {
                controller.setAnimationSpeed(1.0D);
                return state.setAndContinue(STARE_ANIM);
            }
            case ANIM_SWEEP -> {
                controller.setAnimationSpeed(1.0D);
                return state.setAndContinue(SWEEP_ANIM);
            }
            case ANIM_RUSH -> {
                controller.setAnimationSpeed(2.6D);
                return state.setAndContinue(WALK_ANIM);
            }
            case ANIM_WRITHE, ANIM_WALK -> {
                controller.setAnimationSpeed(1.0D);
                return state.setAndContinue(WALK_ANIM);
            }
            default -> {
                controller.setAnimationSpeed(1.0D);
                return state.isMoving() ? state.setAndContinue(WALK_ANIM) : state.setAndContinue(IDLE_ANIM);
            }
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    private static final int DEATH_CLIP_TICKS = 25;
    public static final int STONE_TICK = 27;
    private static final int CAPTURE_TICK = 30;
    private static final int STATUE_TICK = 40;

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide()) {
            this.setAnimation(ANIM_DEATH, true);
            this.resetTransientCombatState();
            this.setDeltaMovement(Vec3.ZERO);
            this.bossEvent.removeAllPlayers();
            Entity killer = damageSource.getEntity();
            Player witness = killer instanceof Player player ? player : this.level().getNearestPlayer(this, 64.0D);
            this.statueWitness = witness == null ? null : witness.getUUID();
        }
        super.die(damageSource);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        boolean statue = !this.isGlimmerEcho();
        if (this.level().isClientSide()) {
            if (statue && this.deathTime == CAPTURE_TICK) {
                BasiliskStatues.captureOnClient(this);
            }
            return;
        }
        if (!statue) {
            if (this.deathTime >= DEATH_CLIP_TICKS) {
                this.remove(RemovalReason.KILLED);
            }
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        if (this.deathTime == STONE_TICK) {
            Vec3 forward = BasiliskStare.forward(this.yBodyRot);
            for (int i = -2; i <= 3; i++) {
                Vec3 at = this.position().add(forward.scale(i * 1.4D));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                        at.x, at.y + 0.6D, at.z, 12, 0.4D, 0.3D, 0.4D, 0.08D);
            }
            this.playSound(BlockSounds.vanilla("block.basalt.place"), 1.4F, 0.5F);
        }
        if (this.deathTime >= STATUE_TICK) {
            Player witness = this.statueWitness == null ? null : level.getPlayerByUUID(this.statueWitness);
            if (level.getGameRules().get(GameRules.MOB_GRIEFING) || witness != null) {
                BasiliskStatues.petrifyDead(level, this, witness);
            }
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt(TAG_PREY_PETRIFY_COOLDOWN, this.preyPetrifyCooldown);
        output.putInt(TAG_STARE_COOLDOWN, this.stareCooldown);
        output.putBoolean(TAG_SECOND_HALF, this.isSecondHalf());
        output.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        if (this.glimmerEchoOwner != null) {
            output.putString(GLIMMER_ECHO_OWNER_KEY, this.glimmerEchoOwner.toString());
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.preyPetrifyCooldown = input.getInt(TAG_PREY_PETRIFY_COOLDOWN)
                .map(value -> Math.max(0, value))
                .orElseGet(AntarchySettings::basiliskPreyPetrifyCooldownTicks);
        this.stareCooldown = Math.max(0, input.getIntOr(TAG_STARE_COOLDOWN, 100));
        this.entityData.set(SECOND_HALF, input.getBooleanOr(TAG_SECOND_HALF, false));
        this.setGlimmerEcho(input.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        this.glimmerEchoOwner = input.getString(GLIMMER_ECHO_OWNER_KEY).flatMap(value -> {
            try {
                return Optional.of(UUID.fromString(value));
            } catch (IllegalArgumentException exception) {
                return Optional.<UUID>empty();
            }
        }).orElse(null);
        this.deadStatue = input.getBooleanOr(BasiliskStatues.DEAD_STATUE_KEY, false);
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
        this.resetTransientCombatState();
        this.setAnimation(ANIM_IDLE, false);
    }

    @Override
    public int getMaxHeadYRot() {
        return 20;
    }

    private boolean canTargetPlayer(@Nullable Player player) {
        return player != null && player.isAlive() && !player.isDeadOrDying() && !player.isSpectator() && !player.isCreative();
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
    protected boolean shrugsOff(MobEffectInstance effectInstance) {
        Holder<MobEffect> effect = effectInstance.getEffect();
        return effect == MobEffects.POISON || effect == AntarchyObjects.PARALYZED_EFFECT.get();
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return this.distanceToSqr(target) <= STRIKE_REACH * STRIKE_REACH;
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

    private static float yawTo(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        return (float) (Mth.atan2(d.z, d.x) * (180.0D / Math.PI)) - 90.0F;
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
        this.act = Act.NONE;
        this.actTick = 0;
        this.biting = false;
        this.recover = 0;
        this.globs.clear();
        this.struck.clear();
        this.stopActiveMovement();
    }

    @Override
    public boolean fireImmune() {
        return true;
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
            if (((BasiliskEntity) this.mob).busy()) {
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
                float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
                this.mob.setYRot(this.rotlerp(this.mob.getYRot(), targetYaw, turnRate));
                this.mob.setSpeed((float) (this.speedModifier * this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));
                this.mob.setZza(1.0F);
            }
        }

        private float getDynamicTurnRate() {
            double baseSpeed = Math.max(0.01D, this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
            double intendedSpeed = Math.max(0.0D, this.speedModifier * baseSpeed);
            double normalizedSpeed = Math.clamp(intendedSpeed / (baseSpeed * 1.2D), 0.0D, 1.0D);
            return Mth.lerp((float) normalizedSpeed, MAX_TURN_RATE_DEG_PER_TICK, MIN_TURN_RATE_DEG_PER_TICK);
        }
    }

    private final class PersistentNearestAttackableTargetGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
        PersistentNearestAttackableTargetGoal(Class<T> targetType, int randomInterval, Predicate<LivingEntity> predicate) {
            super(BasiliskEntity.this, targetType, randomInterval, true, false, (target, level) -> predicate.test(target));
            this.unseenMemoryTicks = 200;
        }
    }

    private final class BasiliskFightGoal extends Goal {
        private BasiliskFightGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = BasiliskEntity.this.getTarget();
            return target != null && target.isAlive() && !(target instanceof Player player && !BasiliskEntity.this.canTargetPlayer(player));
        }

        @Override
        public boolean canContinueToUse() {
            return BasiliskEntity.this.busy() || this.canUse();
        }

        @Override
        public void start() {
            BasiliskEntity.this.setAggressive(true);
            BasiliskEntity.this.chaseRepath = 0;
        }

        @Override
        public void stop() {
            BasiliskEntity.this.setAggressive(false);
            BasiliskEntity.this.stopActiveMovement();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = BasiliskEntity.this.getTarget();
            if (BasiliskEntity.this.busy() || target == null) {
                return;
            }
            if (BasiliskEntity.this.recover > 0) {
                BasiliskEntity.this.getLookControl().setLookAt(target, 30.0F, 30.0F);
                return;
            }
            BasiliskEntity.this.choose(target);
        }
    }
}
