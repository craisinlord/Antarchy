package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import com.craisinlord.antarchy.content.entity.MissileSquidEntity;
import com.craisinlord.antarchy.content.entity.OctopusBombEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.multipart.MultipartEntityOwner;
import com.craisinlord.anthology.multipart.MultipartLayout;
import com.craisinlord.anthology.shake.CameraShakeSync;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class KrakenEntity extends Monster implements GeoEntity, MultipartEntityOwner, GlimmerEcho {
    private static final int KILLER_REMEMBERED_TICKS = 100;
    private static final double KILLER_STAND_IN_RANGE = 96.0D;
    private static final double SUMMON_DEPTH = 30.0D;
    private static final double EGG_USER_RANGE = 16.0D;
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> ACTION_START = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> ACTION_SPEED = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<CompoundTag> MOTION = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<CompoundTag> WATER = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.COMPOUND_TAG);

    private static final int BASE_XP_REWARD = 60;
    private static final int GLIMMER_XP_REWARD = BASE_XP_REWARD * 5;
    private static final float RISE_AT = 0.6F;
    private static final float FACING_STEP = 0.5F;
    private static final long ARM_HIT_COOLDOWN_TICKS = 10L;
    private static final float LAST_AT = 0.25F;
    private static final double DAMAGE_RANGE_FALLOFF_SPAN = 45.0D;
    private static final double HITBOX_CREST_HEIGHT = 8.0D;
    private static final int RANGE_FEEDBACK_INTERVAL = 20;
    private static final double BODY_BOTTOM = 22.0D;
    private static final double BODY_TOP = 40.0D;
    private static final double BODY_RADIUS = 4.5D;
    private static final double BODY_STEP = 0.5D;
    private static final double SOUND_HEIGHT = 26.0D;
    private static final float SHAKE_RADIUS = 96.0F;
    private static final float CLIENT_TURN_STEP = 6.0F;
    private static final int LEAVE_TICKS = 70;
    private static final int LOOT_FALLBACK_TICKS = 3;
    private static final double GLIMMER_ABANDON_RANGE = 80.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, Antarchy.id("entities/kraken_glimmer"));

    private final ServerBossEvent bossEvent = new EntityLinkedServerBossEvent(this, Component.translatable("entity.antarchy.kraken"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private Entity[] multipartParts;
    @Nullable
    private KrakenFight fight;
    @Nullable
    private CompoundTag savedFight;
    @Nullable
    private MotionPath path;
    private KrakenWater water = new KrakenWater();
    @Nullable
    private Vec3 base;
    @Nullable
    private Summons summons;
    private boolean freshSummons;
    private boolean started;
    @Nullable
    private DamageSource defeatSource;
    @Nullable
    private UUID defeatKiller;
    private boolean killedByPlayer;
    private long armHitAt = Long.MIN_VALUE / 2L;
    private boolean lootDropped;
    private boolean finished;
    private boolean loadedFromSave;
    private long leaveAt = Long.MAX_VALUE;
    private int rangeFeedbackTick;
    private int glimmerAbandonTicks;

    public KrakenEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = BASE_XP_REWARD;
        this.bossEvent.setDarkenScreen(false);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.noCulling = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.krakenHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.krakenAttackDamage())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.krakenMovementSpeed())
                .add(Attributes.FLYING_SPEED, AntarchySettings.krakenFlyingSpeed())
                .add(Attributes.FOLLOW_RANGE, AntarchySettings.krakenFollowRange())
                .add(Attributes.KNOCKBACK_RESISTANCE, AntarchySettings.krakenKnockbackResistance())
                .add(Attributes.ARMOR, AntarchySettings.krakenArmor())
                .add(Attributes.ARMOR_TOUGHNESS, AntarchySettings.krakenArmorToughness());
    }

    public static boolean canSpawn(EntityType<KrakenEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnReason, BlockPos pos, RandomSource random) {
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    static boolean summon(ServerLevel level, BlockPos altar, int ink, @Nullable UUID summoner, boolean whirlpool) {
        KrakenEntity kraken = AntarchyObjects.KRAKEN.get().create(level);
        if (kraken == null) {
            return false;
        }
        kraken.callUp(altar, ink, summoner, whirlpool);
        kraken.finalizeSpawn(level, level.getCurrentDifficultyAt(altar), MobSpawnType.TRIGGERED, null);
        return level.addFreshEntity(kraken);
    }

    private void callUp(BlockPos altar, int ink, @Nullable UUID summoner, boolean whirlpool) {
        this.moveTo(altar.getX() + 0.5D, altar.getY() - SUMMON_DEPTH, altar.getZ() + 0.5D, this.random.nextFloat() * 360.0F, 0.0F);
        this.summons = new Summons(altar, ink, summoner, whirlpool);
        this.freshSummons = true;
        this.entityData.set(STAGE, KrakenStage.SUMMONING.ordinal());
        this.setPersistenceRequired();
    }

    private void callUpFromEgg(ServerLevel level) {
        BlockPos spot = this.blockPosition();
        Player user = level.getNearestPlayer(this, EGG_USER_RANGE);
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, spot.getX(), spot.getZ());
        boolean sea = level.getFluidState(new BlockPos(spot.getX(), surface - 1, spot.getZ())).is(FluidTags.WATER);
        this.callUp(spot, 0, user == null ? null : user.getUUID(), sea && AntarchySettings.krakenWhirlpoolEnabled());
    }

    @Override
    public MultipartLayout anthology$getMultipartLayout() {
        return KrakenMultipartLayout.INSTANCE;
    }

    @Override
    @Nullable
    public Entity[] anthology$getMultipartParts() {
        return this.multipartParts;
    }

    @Override
    public void anthology$setMultipartParts(@Nullable Entity[] parts) {
        this.multipartParts = parts;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GLIMMER_ECHO, false);
        builder.define(STAGE, KrakenStage.SEA.ordinal());
        builder.define(ACTION, KrakenAction.NONE.ordinal());
        builder.define(ACTION_START, 0L);
        builder.define(ACTION_SPEED, 1.0F);
        builder.define(MOTION, new CompoundTag());
        builder.define(FACING, 0.0F);
        builder.define(WATER, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide) {
            return;
        }
        if (MOTION.equals(key)) {
            this.path = MotionPath.load(this.entityData.get(MOTION));
        } else if (WATER.equals(key)) {
            this.water = KrakenWater.load(this.entityData.get(WATER));
            if (this.water.isEmpty()) {
                KrakenWaters.remove(this);
            } else {
                KrakenWaters.add(this);
            }
        }
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(KrakenAnimationController.idle(this), new KrakenAnimationController(this));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public double getBoneResetTime() {
        return KrakenAnimationController.FADE_TICKS;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnReason, @Nullable SpawnGroupData spawnData) {
        double health = AntarchySettings.krakenHealth();
        double attackDamage = AntarchySettings.krakenAttackDamage();
        if (this.isGlimmerEcho()) {
            health *= AntarchySettings.glimmerKrakenHealthMultiplier();
            attackDamage *= AntarchySettings.glimmerKrakenDamageMultiplier();
        }
        Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(health);
        this.setHealth((float) health);
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(attackDamage);
        if ((spawnReason == MobSpawnType.SPAWN_EGG || spawnReason == MobSpawnType.DISPENSER) && this.summons == null && !this.isGlimmerEcho()) {
            this.callUpFromEgg(level.getLevel());
        }
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    public KrakenStage stage() {
        return KrakenStage.byId(this.entityData.get(STAGE));
    }

    void setStage(KrakenStage stage) {
        this.entityData.set(STAGE, stage.ordinal());
    }

    public KrakenAction action() {
        return KrakenAction.byId(this.entityData.get(ACTION));
    }

    public double actionTime(double time) {
        return (time - this.entityData.get(ACTION_START)) / KrakenFight.TICKS * this.entityData.get(ACTION_SPEED);
    }

    public long actionStart() {
        return this.entityData.get(ACTION_START);
    }

    void startAction(KrakenAction action, long start, float speed) {
        this.entityData.set(ACTION_START, start);
        this.entityData.set(ACTION_SPEED, speed);
        this.entityData.set(ACTION, action.ordinal());
    }

    void endAction() {
        if (this.action() != KrakenAction.DEFEAT) {
            this.entityData.set(ACTION, KrakenAction.NONE.ordinal());
        }
    }

    public KrakenAction.Glow glowAt(double time) {
        return this.action().glowAt(this.actionTime(time));
    }

    public KrakenAction.Glow openAt(double time) {
        return this.action().openAt(this.actionTime(time));
    }

    void followPath(MotionPath path) {
        this.path = path;
        this.entityData.set(MOTION, path.save());
    }

    @Nullable
    MotionPath path() {
        return this.path;
    }

    Vec3 base() {
        return this.base != null ? this.base : this.position();
    }

    public float facingYaw() {
        return this.entityData.get(FACING);
    }

    void turnTo(float yaw, float maxDegrees) {
        float facing = this.facingYaw();
        float next = Mth.wrapDegrees(Mth.approachDegrees(facing, yaw, maxDegrees));
        if (Math.abs(Mth.wrapDegrees(next - facing)) < FACING_STEP && Math.abs(Mth.wrapDegrees(yaw - next)) > 1.0E-3F) {
            return;
        }
        this.entityData.set(FACING, next);
    }

    public KrakenWater water() {
        return this.water;
    }

    void waterChanged() {
        this.entityData.set(WATER, this.water.save());
        if (this.water.isEmpty()) {
            KrakenWaters.remove(this);
        } else {
            KrakenWaters.add(this);
        }
    }

    public Vec3 hand(long now) {
        double time = this.actionTime(now);
        KrakenAction.Cut cut = this.action().cutAt(time);
        KrakenArms.Clip clip = KrakenArms.Clip.IDLE_LEFT;
        double seconds = this.tickCount / KrakenFight.TICKS;
        if (cut != null && cut.clip() != null) {
            switch (cut.clip()) {
                case "grab" -> clip = KrakenArms.Clip.GRAB;
                case "swing_left" -> clip = KrakenArms.Clip.SWING_LEFT;
                case "swing_right" -> clip = KrakenArms.Clip.SWING_RIGHT;
                default -> {
                }
            }
            if (clip != KrakenArms.Clip.IDLE_LEFT) {
                seconds = cut.clipTime(time);
            }
        }
        return KrakenArms.world(clip, seconds, this.position(), this.facingYaw())[KrakenArms.HAND];
    }

    double bodyAlong(Vec3 from, Vec3 to, double margin) {
        Vec3 bottom = this.position().add(0.0D, BODY_BOTTOM, 0.0D);
        Vec3 top = this.position().add(0.0D, BODY_TOP, 0.0D);
        double length = from.distanceTo(to);
        int steps = Math.max(1, (int) Math.ceil(length / BODY_STEP));
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            if (KrakenWater.distanceToSegment(at.x, at.y, at.z, bottom, top) < BODY_RADIUS + margin) {
                return length * i / steps;
            }
        }
        return Double.MAX_VALUE;
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.getX(), this.getY() + SOUND_HEIGHT, this.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    void shake(float strength, int ticks) {
        if (this.level() instanceof ServerLevel serverLevel) {
            CameraShakeSync.sendNearby(serverLevel, this.position(), strength, ticks, SHAKE_RADIUS);
        }
    }

    int scaledCooldown(int ticks) {
        if (!this.isGlimmerEcho()) {
            return ticks;
        }
        return Math.max(10, (int) Math.round(ticks * AntarchySettings.glimmerKrakenCooldownMultiplier()));
    }

    @Nullable
    KrakenFight fight() {
        return this.fight;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && this.level().getDifficulty() == Difficulty.PEACEFUL) {
            this.giveBackInk();
            this.discard();
            return;
        }
        super.tick();
        this.setAirSupply(this.getMaxAirSupply());
        this.setDeltaMovement(Vec3.ZERO);
        this.resetFallDistance();
        this.placeParts();
        if (!this.level().isClientSide) {
            this.tickServer();
        }
        long now = BossClock.now(this.level());
        if (this.path != null) {
            this.base = this.path.at(now);
        }
        if (this.base != null) {
            Vec3 sway = this.stage().fighting() && !this.isDeadOrDying() ? KrakenMotion.sway(now, this.facingYaw()) : Vec3.ZERO;
            this.setPos(this.base.add(sway));
        }
        this.holdFacing();
        if (this.level().isClientSide) {
            KrakenSpray.tick(this, now);
        }
    }

    private void tickServer() {
        ServerLevel level = (ServerLevel) this.level();
        if (this.base == null) {
            this.base = this.position();
        }
        if (this.fight == null) {
            this.fight = new KrakenFight(this, level);
            if (this.savedFight != null) {
                this.fight.load(this.savedFight);
                this.savedFight = null;
            }
        }
        if (!this.started) {
            this.started = true;
            if (!this.begin()) {
                return;
            }
        }
        this.fight.tick();
        if (this.isRemoved()) {
            return;
        }
        this.checkStage();
        if (this.isVehicle() && !this.fight.running(SkippingStoneAttack.class)) {
            this.ejectPassengers();
        }
        if (BossClock.now(level) >= this.leaveAt) {
            this.discard();
            return;
        }
        this.updateBossBar();
        if (this.isGlimmerEcho() && !this.isDeadOrDying()) {
            GlimmerEchoes.tickAmbient(this, 4, 8);
            this.tickGlimmerAbandonment();
        }
    }

    private boolean begin() {
        KrakenStage stage = this.stage();
        this.fight.site().settle(this.position());
        if (stage == KrakenStage.SUMMONING) {
            if (!this.freshSummons || this.summons == null) {
                this.giveBackInk();
                this.discard();
                return false;
            }
            this.fight.start(new KrakenSummoning(this.fight, this.summons.altar(), this.summons.ink(), this.summons.summoner(), this.summons.whirlpool()));
            return true;
        }
        if (stage == KrakenStage.RISING) {
            this.fight.beginStage(KrakenStage.SKY);
        } else if (!this.loadedFromSave && !this.isDeadOrDying()) {
            this.fight.beginStage(this.fight.site().sea() ? KrakenStage.SEA : KrakenStage.SKY);
            this.fight.start(new KrakenArrival(this.fight));
        }
        return true;
    }

    private void giveBackInk() {
        if (this.summons != null && this.level() instanceof ServerLevel level) {
            KrakenSummoning.refund(level, this.summons.altar(), this.summons.ink());
            this.summons = null;
        }
    }

    private void placeParts() {
        boolean hidden = this.stage().hidden();
        if (hidden && this.multipartParts != null) {
            this.anthology$discardMultipartParts();
        } else if (!hidden && this.multipartParts == null && !this.isRemoved()) {
            this.anthology$spawnMultipartParts();
        }
    }

    private void holdFacing() {
        float facing = this.facingYaw();
        float yaw = this.level().isClientSide ? Mth.approachDegrees(this.yBodyRot, facing, CLIENT_TURN_STEP) : facing;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    void sinkAway(double depth) {
        Vec3 from = this.base();
        long now = BossClock.now(this.level());
        this.followPath(MotionPath.from(now, from).to(LEAVE_TICKS, from.add(0.0D, -depth, 0.0D), MotionPath.Ease.IN).build());
        this.water.burstAll(now, 3.0D);
        this.waterChanged();
        this.leaveAt = now + LEAVE_TICKS;
    }

    void emerged() {
        this.summons = null;
    }

    void bombBurstInHand() {
        if (this.fight != null && this.fight.running(BombThrowAttack.class) && this.stage().fighting()) {
            this.fight.replace(new BombThrowAttack.Recoil(this.fight));
        }
    }

    void hurtByOwn(Entity cause, float amount) {
        DamageSource source = cause instanceof Player player ? this.damageSources().playerAttack(player) : this.damageSources().explosion(cause, cause);
        this.takeHit(source, amount);
    }

    boolean hurtThroughArm(DamageSource source, float amount) {
        long now = BossClock.now(this.level());
        if (now - this.armHitAt < ARM_HIT_COOLDOWN_TICKS) {
            return false;
        }
        this.armHitAt = now;
        return this.takeHit(source, amount);
    }

    private boolean takeHit(DamageSource source, float amount) {
        if (!this.stage().fighting() || this.isDeadOrDying()) {
            return false;
        }
        this.invulnerableTime = 0;
        return super.hurt(source, amount);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean bypasses = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!bypasses && !this.stage().fighting()) {
            return false;
        }
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.LIGHTNING_BOLT) || source.is(AntarchyDamageTypes.KRAKEN_LIGHTNING)
                || source.getEntity() instanceof KrakenEntity || source.getDirectEntity() instanceof KrakenProp
                || source.getEntity() instanceof MissileSquidEntity || source.getEntity() instanceof OctopusBombEntity) {
            return false;
        }
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= 1.0F - (float) AntarchySettings.bossMagicWardReductionFraction();
        }
        if (!bypasses) {
            float range = this.damageRangeMultiplier(source);
            if (range < 1.0F) {
                this.playRangeFeedback(source);
            }
            if (range <= 0.0F) {
                return false;
            }
            amount *= range;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(source, amount);
        if (this.fight == null) {
            return;
        }
        float rise = this.getMaxHealth() * RISE_AT;
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && this.stage() == KrakenStage.SEA && before > rise && this.getHealth() > 0.0F) {
            this.setHealth(Math.max(this.getHealth(), rise));
        }
        this.checkStage();
    }

    private void checkStage() {
        if (this.fight == null || this.isDeadOrDying()) {
            return;
        }
        float max = this.getMaxHealth();
        KrakenStage stage = this.stage();
        if (stage == KrakenStage.SEA && this.getHealth() <= max * RISE_AT) {
            this.fight.cancel();
            this.fight.beginStage(KrakenStage.RISING);
            this.fight.start(new KrakenRise(this.fight));
        } else if (stage == KrakenStage.SKY && this.getHealth() <= max * LAST_AT) {
            this.fight.beginStage(KrakenStage.LAST);
        }
    }

    private float damageRangeMultiplier(DamageSource source) {
        double fullRange = AntarchySettings.krakenDamageRange();
        if (fullRange <= 0.0D || !(source.getEntity() instanceof LivingEntity attacker)) {
            return 1.0F;
        }
        double distance = this.distanceToHitbox(attacker);
        if (distance <= fullRange) {
            return 1.0F;
        }
        return (float) Mth.clamp(1.0D - (distance - fullRange) / DAMAGE_RANGE_FALLOFF_SPAN, 0.0D, 1.0D);
    }

    private double distanceToHitbox(Entity entity) {
        AABB box = this.getBoundingBox();
        double dx = Math.max(Math.max(box.minX - entity.getX(), 0.0D), entity.getX() - box.maxX);
        double dy = Math.max(Math.max(box.minY - entity.getY(), 0.0D), entity.getY() - (box.maxY + HITBOX_CREST_HEIGHT));
        double dz = Math.max(Math.max(box.minZ - entity.getZ(), 0.0D), entity.getZ() - box.maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private void playRangeFeedback(DamageSource source) {
        if (this.tickCount - this.rangeFeedbackTick < RANGE_FEEDBACK_INTERVAL || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        this.rangeFeedbackTick = this.tickCount;
        Entity attacker = source.getEntity();
        if (attacker != null) {
            serverLevel.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.8F, 0.6F);
        }
        Entity direct = source.getDirectEntity();
        if (direct != null) {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, direct.getX(), direct.getY(), direct.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.05D);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (this.fight != null && !this.dead && !this.isRemoved() && this.stage() != KrakenStage.DEFEATED) {
            this.fight.cancel();
            if (this.isRemoved()) {
                return;
            }
            this.fight.beginStage(KrakenStage.DEFEATED);
            this.fight.start(new KrakenDefeat(this.fight));
            this.bossEvent.setProgress(0.0F);
        }
        super.die(source);
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        if (this.fight != null && this.stage() == KrakenStage.DEFEATED && this.defeatSource == null && !this.lootDropped) {
            this.defeatSource = source;
            this.killedByPlayer = this.lastHurtByPlayer != null && this.lastHurtByPlayerTime > 0;
            this.defeatKiller = this.killedByPlayer ? this.lastHurtByPlayer.getUUID() : null;
            return;
        }
        super.dropAllDeathLoot(level, source);
    }

    void dropDefeatLoot(Vec3 at) {
        if (this.lootDropped || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.lootDropped = true;
        DamageSource source = this.defeatSource != null ? this.defeatSource : this.damageSources().generic();
        Vec3 here = this.position();
        if (this.killedByPlayer) {
            Player killer = this.defeatKiller != null ? level.getPlayerByUUID(this.defeatKiller) : null;
            if (killer == null) {
                killer = level.getNearestPlayer(this, KILLER_STAND_IN_RANGE);
            }
            if (killer != null) {
                this.lastHurtByPlayer = killer;
                this.lastHurtByPlayerTime = KILLER_REMEMBERED_TICKS;
            }
        }
        this.setPosRaw(at.x, at.y + 1.0D, at.z);
        super.dropAllDeathLoot(level, source);
        this.setPosRaw(here.x, here.y, here.z);
    }

    void finishDefeat(Vec3 at) {
        if (this.finished || this.isRemoved()) {
            return;
        }
        this.finished = true;
        this.dropDefeatLoot(at);
        this.water.clear();
        this.waterChanged();
        if (this.level() instanceof ServerLevel level) {
            KrakenEffects.weather(level, 12000, 0, false, false);
        }
        this.remove(RemovalReason.KILLED);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level().isClientSide) {
            return;
        }
        boolean defeating = this.fight != null && this.fight.running(KrakenDefeat.class);
        if (!defeating && this.deathTime >= LOOT_FALLBACK_TICKS) {
            this.finishDefeat(this.position());
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
    }

    @Override
    public boolean hasExactlyOnePlayerPassenger() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected boolean updateInWaterStateAndDoFluidPushing() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    protected void checkInsideBlocks() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !this.stage().hidden() && super.isPickable();
    }

    @Override
    public boolean isInvisible() {
        return this.stage().hidden() || super.isInvisible();
    }

    @Override
    public boolean isAttackable() {
        return !this.stage().hidden();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty() && passenger instanceof LivingEntity;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        Vec3 hand = this.hand(BossClock.now(this.level()));
        move.accept(passenger, hand.x, hand.y - passenger.getBbHeight() * 0.5D, hand.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position();
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AntarchySoundEvents.KRAKEN_HURT.get();
    }

    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected float getSoundVolume() {
        return 1.5F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        tag.putInt("Stage", this.stage().ordinal());
        tag.putBoolean("KilledByPlayer", this.killedByPlayer);
        tag.putBoolean("LootDropped", this.lootDropped);
        if (this.defeatKiller != null) {
            tag.putUUID("DefeatKiller", this.defeatKiller);
        }
        tag.putFloat("Facing", this.facingYaw());
        Vec3 base = this.base();
        tag.putDouble("BaseX", base.x);
        tag.putDouble("BaseY", base.y);
        tag.putDouble("BaseZ", base.z);
        if (this.summons != null) {
            tag.put("Altar", NbtUtils.writeBlockPos(this.summons.altar()));
            tag.putInt("Ink", this.summons.ink());
        }
        CompoundTag fight = new CompoundTag();
        if (this.fight != null) {
            this.fight.save(fight);
        } else if (this.savedFight != null) {
            fight = this.savedFight.copy();
        }
        tag.put("Fight", fight);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.loadedFromSave = true;
        this.setGlimmerEcho(tag.getBoolean(GlimmerEchoes.SAVE_KEY));
        if (tag.contains("Stage")) {
            this.setStage(KrakenStage.byId(tag.getInt("Stage")));
        } else {
            this.setStage(this.getHealth() <= this.getMaxHealth() * RISE_AT ? KrakenStage.RISING : KrakenStage.SEA);
        }
        this.killedByPlayer = tag.getBoolean("KilledByPlayer");
        this.lootDropped = tag.getBoolean("LootDropped");
        this.defeatKiller = tag.hasUUID("DefeatKiller") ? tag.getUUID("DefeatKiller") : null;
        this.entityData.set(FACING, tag.getFloat("Facing"));
        if (tag.contains("BaseX")) {
            this.base = new Vec3(tag.getDouble("BaseX"), tag.getDouble("BaseY"), tag.getDouble("BaseZ"));
        }
        this.summons = NbtUtils.readBlockPos(tag, "Altar").map(altar -> new Summons(altar, tag.getInt("Ink"), null, false)).orElse(null);
        this.freshSummons = false;
        this.savedFight = tag.getCompound("Fight");
        this.entityData.set(ACTION, KrakenAction.NONE.ordinal());
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (this.fight != null && !this.level().isClientSide) {
            this.fight.cancel();
        }
        this.ejectPassengers();
        KrakenWaters.remove(this);
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
    }

    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        KrakenWaters.remove(this);
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        this.xpReward = glimmerEcho ? GLIMMER_XP_REWARD : BASE_XP_REWARD;
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public float glimmerEchoDamageMultiplier() {
        return this.isGlimmerEcho() ? (float) AntarchySettings.glimmerKrakenDamageMultiplier() : 1.0F;
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.kraken.glimmer") : super.getTypeName();
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return this.isGlimmerEcho() ? GLIMMER_LOOT_TABLE : super.getDefaultLootTable();
    }

    private void tickGlimmerAbandonment() {
        if (this.tickCount % 20 != 0) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive() || GlimmerEchoes.hasPlayerWithin(this, GLIMMER_ABANDON_RANGE)) {
            this.glimmerAbandonTicks = 0;
            return;
        }
        this.glimmerAbandonTicks += 20;
        if (this.glimmerAbandonTicks >= GLIMMER_ABANDON_TICKS) {
            GlimmerEchoes.fadeAway(this);
        }
    }

    private void updateBossBar() {
        this.bossEvent.setProgress(this.isDeadOrDying() ? 0.0F : this.getHealth() / this.getMaxHealth());
        if (this.tickCount % 20 != 0 || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        double range = Math.max(40.0D, AntarchySettings.krakenBossBarRange());
        List<ServerPlayer> nearby = new ArrayList<>();
        if (!this.stage().hidden()) {
            for (ServerPlayer player : serverLevel.players()) {
                double dx = player.getX() - this.getX();
                double dz = player.getZ() - this.getZ();
                if (player.isAlive() && !player.isSpectator() && (dx * dx + dz * dz <= range * range || player == this.getTarget())) {
                    nearby.add(player);
                }
            }
        }
        for (ServerPlayer player : List.copyOf(this.bossEvent.getPlayers())) {
            if (!nearby.contains(player)) {
                this.bossEvent.removePlayer(player);
            }
        }
        for (ServerPlayer player : nearby) {
            this.bossEvent.addPlayer(player);
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    private record Summons(BlockPos altar, int ink, @Nullable UUID summoner, boolean whirlpool) {
    }
}
