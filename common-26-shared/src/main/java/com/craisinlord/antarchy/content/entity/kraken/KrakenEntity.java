package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import com.craisinlord.antarchy.content.effect.InkedMobEffect;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.MissileSquidEntity;
import com.craisinlord.antarchy.content.entity.OctopusBombEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.multipart.MultipartEntityOwner;
import com.craisinlord.anthology.multipart.MultipartLayout;
import com.craisinlord.anthology.multipart.PassableParts;
import com.craisinlord.anthology.shake.CameraShakeSync;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class KrakenEntity extends Monster implements GeoEntity, MultipartEntityOwner, PassableParts, GlimmerEcho {
    private static final int STORM_CLEARED_TICKS = 6000;
    private static final String OLD_STAGE_KEY = "PhaseTwo";
    private static final int KILLER_REMEMBERED_TICKS = 100;
    private static final double KILLER_STAND_IN_RANGE = 96.0D;
    private static final double SUMMON_DEPTH = 30.0D;
    private static final double HIDDEN_PARTS_BELOW = 48.0D;
    private static final double EGG_USER_RANGE = 16.0D;
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> ACTION_START = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> ACTION_SPEED = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> MOTION = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> WATER = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> VOLLEY_ARMS = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> VOLLEY_TENTACLES = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> SHIELDED = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Vector3fc> FALL_MARK = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> FALL_MARKED = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FALL_LANDS = SynchedEntityData.defineId(KrakenEntity.class, EntityDataSerializers.LONG);
    private static final long NEVER = Long.MIN_VALUE / 2L;
    private static final int SHIELD_TICKS = 16;
    private static final int WASH_EVERY_TICKS = 4;
    private static final double TIP_PAST_LAST_BOX = 0.5D;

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
    static final double BODY_TOP = 40.0D;
    private static final double BODY_RADIUS = 4.5D;
    static final double LEGS_BOTTOM = 10.0D;
    private static final double LEGS_RADIUS = 3.75D;
    private static final float SQUID_SHARE = 0.025F;
    private static final double BODY_STEP = 0.5D;
    private static final double SOUND_HEIGHT = 26.0D;
    private static final float SHAKE_RADIUS = 96.0F;
    private static final float CLIENT_TURN_STEP = 6.0F;
    private static final float CLIENT_TURN_SHARE = 0.34F;
    private static final double SWAY_STEP = 0.05D;
    private static final float SWAY_TURN = 5.0F;
    private static final int LOOT_FALLBACK_TICKS = 3;
    private static final double GLIMMER_ABANDON_RANGE = 80.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, Antarchy.id("entities/kraken_glimmer"));

    private final ServerBossEvent bossEvent = new EntityLinkedServerBossEvent(this, Component.translatable("entity.antarchy.kraken"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private Entity[] multipartParts;
    private final KrakenHitboxes hitboxes = new KrakenHitboxes();
    private int partsMovedAt = -1;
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
    private KrakenConduits conduits = new KrakenConduits();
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
    private boolean ownsStorm;
    private final KrakenGlide glide = new KrakenGlide();
    private double swaying = -1.0D;
    private float swayYaw;
    private int rangeFeedbackTick;
    private int glimmerAbandonTicks;

    public KrakenEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = BASE_XP_REWARD;
        this.bossEvent.setDarkenScreen(false);
        this.noPhysics = true;
        this.setNoGravity(true);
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

    public static boolean canSpawn(EntityType<KrakenEntity> entityType, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    static boolean summon(ServerLevel level, BlockPos altar, int ink, @Nullable UUID summoner, boolean whirlpool) {
        KrakenEntity kraken = AntarchyObjects.KRAKEN.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (kraken == null) {
            return false;
        }
        kraken.callUp(altar, ink, summoner, whirlpool);
        kraken.finalizeSpawn(level, level.getCurrentDifficultyAt(altar), EntitySpawnReason.TRIGGERED, null);
        return level.addFreshEntity(kraken);
    }

    private void callUp(BlockPos altar, int ink, @Nullable UUID summoner, boolean whirlpool) {
        this.snapTo(altar.getX() + 0.5D, altar.getY() - SUMMON_DEPTH, altar.getZ() + 0.5D, this.random.nextFloat() * 360.0F, 0.0F);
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
        builder.define(MOTION, "");
        builder.define(FACING, 0.0F);
        builder.define(WATER, "");
        builder.define(VOLLEY_ARMS, NEVER);
        builder.define(VOLLEY_TENTACLES, NEVER);
        builder.define(SHIELDED, NEVER);
        builder.define(FALL_MARK, new Vector3f());
        builder.define(FALL_MARKED, NEVER);
        builder.define(FALL_LANDS, NEVER);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide()) {
            return;
        }
        if (MOTION.equals(key)) {
            this.changePath(MotionPath.load(BossSyncTags.decode(this.entityData.get(MOTION))));
        } else if (WATER.equals(key)) {
            this.water = KrakenWater.load(BossSyncTags.decode(this.entityData.get(WATER)));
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
        controllers.add(KrakenAnimationController.idle(), new KrakenAnimationController(this));
        controllers.add(new KrakenVolleyController(KrakenVolley.ARMS), new KrakenVolleyController(KrakenVolley.TENTACLES));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnData) {
        double health = AntarchySettings.krakenHealth();
        double attackDamage = AntarchySettings.krakenAttackDamage();
        if (this.isGlimmerEcho()) {
            health *= AntarchySettings.glimmerKrakenHealthMultiplier();
            attackDamage *= AntarchySettings.glimmerKrakenDamageMultiplier();
        }
        Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(health);
        this.setHealth((float) health);
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(attackDamage);
        if ((spawnReason == EntitySpawnReason.SPAWN_ITEM_USE || spawnReason == EntitySpawnReason.DISPENSER) && this.summons == null && !this.isGlimmerEcho()) {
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

    private static EntityDataAccessor<Long> accessor(KrakenVolley volley) {
        return volley == KrakenVolley.ARMS ? VOLLEY_ARMS : VOLLEY_TENTACLES;
    }

    void startVolley(KrakenVolley volley, long now) {
        this.entityData.set(accessor(volley), now);
    }

    long volleyStart(KrakenVolley volley) {
        return this.entityData.get(accessor(volley));
    }

    double volleyTime(KrakenVolley volley, double time) {
        return (time - this.volleyStart(volley)) / KrakenFight.TICKS;
    }

    public boolean volleyGlows(KrakenVolley volley, double time) {
        return KrakenVolley.glows(this.volleyTime(volley, time));
    }

    Vec3 limbTip(int limb) {
        Entity[] parts = this.multipartParts;
        int last = KrakenVolley.firstPart(limb) + KrakenVolley.limbParts(limb) - 1;
        if (parts == null || parts.length <= last) {
            return this.position().add(0.0D, BODY_TOP, 0.0D);
        }
        Vec3 end = parts[last].getBoundingBox().getCenter();
        return end.add(end.subtract(parts[last - 1].getBoundingBox().getCenter()).scale(TIP_PAST_LAST_BOX));
    }

    void raiseShield(long now) {
        this.entityData.set(SHIELDED, now);
    }

    void dropShield() {
        this.entityData.set(SHIELDED, NEVER);
    }

    public float shield(double time) {
        long from = this.entityData.get(SHIELDED);
        return from == NEVER ? 0.0F : (float) Math.clamp((time - from) / SHIELD_TICKS, 0.0D, 1.0D);
    }

    void markFall(Vec3 spot, long now, long lands) {
        this.entityData.set(FALL_MARK, spot.toVector3f());
        this.entityData.set(FALL_LANDS, lands);
        this.entityData.set(FALL_MARKED, now);
    }

    public Vec3 fallMark() {
        return new Vec3(this.entityData.get(FALL_MARK));
    }

    public double fallMarkRadius() {
        return KrakenPlunge.RADIUS;
    }

    public double fallMarkFill(double time) {
        long marked = this.entityData.get(FALL_MARKED);
        long lands = this.entityData.get(FALL_LANDS);
        return time < marked || time >= lands ? -1.0D : (time - marked) / Math.max(1.0D, lands - marked);
    }

    public double fallMarkAge(double time) {
        return time - this.entityData.get(FALL_MARKED);
    }

    public KrakenAction.Glow glowAt(double time) {
        return this.action().glowAt(this.actionTime(time));
    }

    public KrakenAction.Glow openAt(double time) {
        return this.action().openAt(this.actionTime(time));
    }

    private void changePath(@Nullable MotionPath next) {
        if (this.path != null) {
            this.glide.change(this.path, next, BossClock.now(this.level()));
        }
        this.path = next;
        if (this.action() == KrakenAction.GRIP_LEFT || this.action() == KrakenAction.GRIP_RIGHT) {
            double time = this.actionTime(BossClock.now(this.level()));
            if (time >= ArmLashAttack.GRIP_LAND && time < ArmLashAttack.GRIP_LET_GO) {
                this.glide.clear();
            }
        }
    }

    void followPath(MotionPath path) {
        this.changePath(path);
        this.entityData.set(MOTION, BossSyncTags.encode(path.save()));
    }

    @Nullable
    MotionPath path() {
        return this.path;
    }

    Vec3 base() {
        return this.base != null ? this.base : this.position();
    }

    Vec3 baseAt(double tick) {
        return this.path != null ? this.glide.at(this.path, tick) : this.base();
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
        this.entityData.set(WATER, BossSyncTags.encode(this.water.save()));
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
        double seconds = now / KrakenFight.TICKS;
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
        return along(from, to, this.position(), BODY_BOTTOM, BODY_RADIUS + margin);
    }

    double legsAlong(Vec3 from, Vec3 to, Vec3 feet, double margin) {
        return along(from, to, feet, LEGS_BOTTOM, LEGS_RADIUS + margin);
    }

    private static double along(Vec3 from, Vec3 to, Vec3 feet, double lowest, double radius) {
        Vec3 bottom = feet.add(0.0D, lowest, 0.0D);
        Vec3 top = feet.add(0.0D, BODY_TOP, 0.0D);
        double length = from.distanceTo(to);
        int steps = Math.max(1, (int) Math.ceil(length / BODY_STEP));
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            if (KrakenWater.distanceToSegment(at.x, at.y, at.z, bottom, top) < radius) {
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
        if (!this.level().isClientSide() && this.level().getDifficulty() == Difficulty.PEACEFUL) {
            this.giveBackInk();
            this.discard();
            return;
        }
        super.tick();
        this.setAirSupply(this.getMaxAirSupply());
        this.setDeltaMovement(Vec3.ZERO);
        this.resetFallDistance();
        long now = BossClock.now(this.level());
        this.sway();
        if (!this.level().isClientSide()) {
            this.place(now);
            this.tickServer();
        }
        this.place(now);
        this.holdFacing();
        this.anthology$syncMultipartParts();
        if (this.level().isClientSide()) {
            KrakenSpray.tick(this, now);
        }
    }

    private void sway() {
        double wanted = this.stage().fighting() && !this.isDeadOrDying() ? 1.0D : 0.0D;
        this.swayYaw = this.swaying < 0.0D ? this.facingYaw() : Mth.approachDegrees(this.swayYaw, this.facingYaw(), SWAY_TURN);
        this.swaying = this.swaying < 0.0D ? wanted : Math.max(this.swaying - SWAY_STEP, Math.min(this.swaying + SWAY_STEP, wanted));
    }

    private void place(long now) {
        if (this.path != null) {
            this.base = this.baseAt(now);
        }
        if (this.base != null) {
            this.setPos(this.base.add(KrakenMotion.sway(now, this.swayYaw).scale(this.swaying)));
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
        if (this.stage() == KrakenStage.CONDUITS && !this.fight.busy() && !this.isDeadOrDying()) {
            this.fight.start(new ConduitsAttack(this.fight, this.conduits));
        }
        if (this.tickCount % WASH_EVERY_TICKS == 0) {
            this.washPlayers(level);
        }
        if (this.isVehicle() && !this.fight.running(SkippingStoneAttack.class)) {
            this.ejectPassengers();
        }
        this.updateBossBar();
        if (this.isGlimmerEcho() && !this.isDeadOrDying()) {
            GlimmerEchoes.tickAmbient(this, 4, 8);
            this.tickGlimmerAbandonment();
        }
    }

    private void washPlayers(ServerLevel level) {
        if (this.water.isEmpty()) {
            return;
        }
        long now = BossClock.now(level);
        for (Player player : this.fight.players()) {
            Vec3 middle = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
            if (this.water.flow(middle, now).lengthSqr() > 0.0D) {
                InkedMobEffect.wash(player);
            }
        }
    }

    void loseToBacklash(float amount) {
        this.setHealth(Math.max(1.0F, this.getHealth() - amount));
        this.level().broadcastDamageEvent(this, this.damageSources().generic());
    }

    void fallFromConduits() {
        this.dropShield();
        Vec3 landing = KrakenFall.landing(this.fight);
        this.fight.cancel();
        if (landing == null) {
            this.fight.beginStage(KrakenStage.LAST);
            return;
        }
        this.fight.beginStage(KrakenStage.FALLING);
        this.fight.start(new KrakenPlunge(this.fight, landing));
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
        } else if (stage == KrakenStage.FALLING) {
            this.fight.sky().clear();
            this.fight.beginStage(KrakenStage.LAST_SEA);
        } else if (!this.loadedFromSave && !this.isDeadOrDying()) {
            this.fight.beginStage(this.fight.site().sea() ? KrakenStage.SEA : KrakenStage.SKY);
            this.fight.start(new KrakenArrival(this.fight));
        }
        return true;
    }

    void claimStorm() {
        this.ownsStorm = this.level() instanceof ServerLevel level && !KrakenEffects.storming(level);
    }

    void giveBackInk() {
        if (this.summons != null && this.level() instanceof ServerLevel level) {
            KrakenSummoning.refund(level, this.summons.altar(), this.summons.ink());
            this.summons = null;
        }
    }

    // dont recreate the parts, the level only picks them up when the kraken is added
    @Override
    public void anthology$syncMultipartParts() {
        if (this.multipartParts == null) {
            return;
        }
        long now = BossClock.now(this.level());
        Vec3 feet = this.stage().hidden() ? this.position().add(0.0D, -HIDDEN_PARTS_BELOW, 0.0D) : this.position();
        if (this.partsMovedAt != this.tickCount) {
            this.partsMovedAt = this.tickCount;
            KrakenHitboxes.remember(this.multipartParts);
        }
        this.hitboxes.idle(now);
        this.hitboxes.act(this.action(), this.actionTime(now));
        for (KrakenVolley volley : KrakenVolley.values()) {
            double time = this.volleyTime(volley, now);
            if (time >= 0.0D && time < KrakenVolley.SECONDS) {
                this.hitboxes.play(volley.clip, time * KrakenVolley.CLIP_SPEED, KrakenVolley.share(time));
            }
        }
        this.hitboxes.place(this.multipartParts, feet, this.yBodyRot);
    }

    private void holdFacing() {
        float facing = this.facingYaw();
        float yaw = this.level().isClientSide() ? Mth.approachDegrees(this.yBodyRot, facing, Math.max(CLIENT_TURN_STEP, Math.abs(Mth.wrapDegrees(facing - this.yBodyRot)) * CLIENT_TURN_SHARE)) : facing;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.setYHeadRot(yaw);
    }

    void emerged() {
        this.summons = null;
    }

    void bombBurstInHand() {
        if (this.fight != null && this.fight.running(BombThrowAttack.class) && this.stage().fighting()) {
            this.fight.replace(new BombThrowAttack.Recoil(this.fight));
        }
    }

    void struckBySquid(Entity cause) {
        if (!this.stage().fighting() || this.isDeadOrDying()) {
            return;
        }
        this.sound(AntarchySoundEvents.KRAKEN_HURT.get(), 2.4F, 0.9F);
        this.shake(0.35F, 8);
        if (this.fight != null) {
            this.fight.flinch();
        }
        this.hurtByOwn(cause, this.getMaxHealth() * SQUID_SHARE);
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
        EntityMotionSync.invulnerableTime(this, 0);
        return this.level() instanceof ServerLevel serverLevel && super.hurtServer(serverLevel, source, amount);
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        boolean bypasses = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!bypasses && !this.stage().fighting()) {
            if (this.stage() == KrakenStage.CONDUITS) {
                this.playRangeFeedback(source);
            }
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
        return super.hurtServer(serverLevel, source, amount);
    }

    @Override
    protected void actuallyHurt(ServerLevel serverLevel, DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(serverLevel, source, amount);
        if (this.fight == null) {
            return;
        }
        float rise = this.getMaxHealth() * RISE_AT;
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && this.stage() == KrakenStage.SEA && before > rise && this.getHealth() > 0.0F) {
            this.setHealth(Math.max(this.getHealth(), rise));
        }
        float last = this.getMaxHealth() * LAST_AT;
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && this.stage() == KrakenStage.SKY && before > last && this.getHealth() > 0.0F) {
            this.setHealth(Math.max(this.getHealth(), last));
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
            this.conduits = new KrakenConduits();
            this.fight.cancel();
            this.fight.beginStage(KrakenStage.CONDUITS);
            this.fight.start(new ConduitsAttack(this.fight, this.conduits));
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
        return (float) Math.clamp(1.0D - (distance - fullRange) / DAMAGE_RANGE_FALLOFF_SPAN, 0.0D, 1.0D);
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
            this.dropShield();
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
            this.killedByPlayer = this.lastHurtByPlayer != null && this.lastHurtByPlayerMemoryTime > 0;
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
                this.lastHurtByPlayer = EntityReference.of(killer);
                this.lastHurtByPlayerMemoryTime = KILLER_REMEMBERED_TICKS;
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
            this.ownsStorm = false;
        }
        this.remove(RemovalReason.KILLED);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level().isClientSide()) {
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
    protected boolean updateFluidInteraction() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    protected void applyEffectsFromBlocks() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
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
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        output.putInt("Stage", this.stage().ordinal());
        output.store("Conduits", CompoundTag.CODEC, this.conduits.save());
        output.putBoolean("KilledByPlayer", this.killedByPlayer);
        output.putBoolean("LootDropped", this.lootDropped);
        output.putBoolean("OwnsStorm", this.ownsStorm);
        output.storeNullable("DefeatKiller", UUIDUtil.CODEC, this.defeatKiller);
        output.putFloat("Facing", this.facingYaw());
        Vec3 base = this.base();
        output.putDouble("BaseX", base.x);
        output.putDouble("BaseY", base.y);
        output.putDouble("BaseZ", base.z);
        if (this.summons != null) {
            output.store("Altar", BlockPos.CODEC, this.summons.altar());
            output.putInt("Ink", this.summons.ink());
        }
        CompoundTag fight = new CompoundTag();
        if (this.fight != null) {
            this.fight.save(fight);
        } else if (this.savedFight != null) {
            fight = this.savedFight.copy();
        }
        output.store("Fight", CompoundTag.CODEC, fight);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setGlimmerEcho(input.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        Optional<KrakenStage> saved = input.getInt("Stage").map(KrakenStage::byId)
                .or(() -> input.read(OLD_STAGE_KEY, Codec.BOOL).map(old -> this.getHealth() <= this.getMaxHealth() * RISE_AT ? KrakenStage.RISING : KrakenStage.SEA));
        this.loadedFromSave = saved.isPresent();
        saved.ifPresent(this::setStage);
        this.ownsStorm = input.getBooleanOr("OwnsStorm", false);
        this.conduits = KrakenConduits.load(input.read("Conduits", CompoundTag.CODEC).orElseGet(CompoundTag::new));
        this.killedByPlayer = input.getBooleanOr("KilledByPlayer", false);
        this.lootDropped = input.getBooleanOr("LootDropped", false);
        this.defeatKiller = input.read("DefeatKiller", UUIDUtil.CODEC).orElse(null);
        this.entityData.set(FACING, input.getFloatOr("Facing", 0.0F));
        double baseX = input.getDoubleOr("BaseX", Double.NaN);
        if (!Double.isNaN(baseX)) {
            this.base = new Vec3(baseX, input.getDoubleOr("BaseY", 0.0D), input.getDoubleOr("BaseZ", 0.0D));
        }
        if (!this.freshSummons) {
            this.summons = input.read("Altar", BlockPos.CODEC).map(altar -> new Summons(altar, input.getIntOr("Ink", 0), null, false)).orElse(null);
        }
        this.savedFight = input.read("Fight", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        this.entityData.set(ACTION, KrakenAction.NONE.ordinal());
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (this.fight != null && !this.level().isClientSide()) {
            this.fight.cancel();
        }
        if (this.ownsStorm && reason.shouldDestroy() && this.level() instanceof ServerLevel level) {
            this.ownsStorm = false;
            KrakenEffects.weather(level, STORM_CLEARED_TICKS, 0, false, false);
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
    protected void dropFromLootTable(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        if (this.isGlimmerEcho()) {
            this.dropFromLootTable(level, damageSource, causedByPlayer, GLIMMER_LOOT_TABLE);
            return;
        }
        super.dropFromLootTable(level, damageSource, causedByPlayer);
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
    public boolean shouldRender(double x, double y, double z) {
        return !this.water.isEmpty() || super.shouldRender(x, y, z);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    private record Summons(BlockPos altar, int ink, @Nullable UUID summoner, boolean whirlpool) {
    }
}
