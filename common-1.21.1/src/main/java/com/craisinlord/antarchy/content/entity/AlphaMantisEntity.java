package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.boss.ground.GroundMarkSource;
import com.craisinlord.antarchy.content.boss.ground.GroundMarks;
import com.craisinlord.antarchy.content.entity.mantis.AlphaFight;
import com.craisinlord.antarchy.content.entity.mantis.AlphaMantisPartEntity;
import com.craisinlord.antarchy.content.entity.mantis.MantisAction;
import com.craisinlord.antarchy.content.entity.mantis.MantisGrip;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.shake.CameraShakeSync;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class AlphaMantisEntity extends MantisEntity implements GroundMarkSource {
    private static final EntityDataAccessor<CompoundTag> MARKS =
            SynchedEntityData.defineId(AlphaMantisEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> HELD_PATH =
            SynchedEntityData.defineId(AlphaMantisEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> STAGE =
            SynchedEntityData.defineId(AlphaMantisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TORN =
            SynchedEntityData.defineId(AlphaMantisEntity.class, EntityDataSerializers.BOOLEAN);

    private static final double ALPHA_ATTACK_START_RANGE = 5.5D;
    private static final double ALPHA_ATTACK_HIT_REACH = 6.5D;
    private static final double ALPHA_ATTACK_HALF_WIDTH = 2.5D;
    private static final double ALPHA_ATTACK_VERTICAL_TOLERANCE = 4.25D;
    private static final int UNSEEN_MEMORY_TICKS = 300;
    private static final int BASE_XP_REWARD = 60;
    private static final int GLIMMER_XP_REWARD = 300;
    private static final double GLIMMER_ABANDON_RANGE = 48.0D;
    private static final int GLIMMER_ABANDON_TICKS = 600;
    private static final double RANGE_FALLOFF_MAX_RATIO = 80.0D / 48.0D;
    private static final int RANGE_FEEDBACK_INTERVAL_TICKS = 20;
    private static final double CHASE_SPEED_PHASE_ONE = 0.79D;
    private static final double CHASE_SPEED_PHASE_TWO = 0.89D;
    private static final float KNOCKBACK_STRENGTH = 0.5F;

    private static final int LAST_STAGE = 3;
    private static final float[] STAGE_FLOORS = {0.6F, 0.25F};
    private static final double LATER_SUMMON_PACE = 0.75D;
    private static final float OPENING_DAMAGE_MULTIPLIER = 1.25F;
    private static final float FOLDED_CLAWS_DAMAGE_MULTIPLIER = 0.4F;
    private static final double FOLDED_CLAWS_ARC = 0.64D;
    private static final double GOOD_HIT_SHARE = 0.75D;
    private static final int GOOD_HIT_SPACING_TICKS = 8;
    private static final float SHAKE_RADIUS = 48.0F;
    private static final int FRESH_TICKS = 8;
    private static final double DEEP_WATER = 1.2D;
    private static final double STALK_SPEED = 0.5D;
    private static final double CATCH_UP_SPEED = 0.72D;
    private static final double CATCH_UP_DISTANCE = 18.0D;
    private static final double STALK_CLOSEST = 5.0D;
    private static final double HELD_FEET = 1.0D;
    private static final double FACE_HEIGHT = 5.0D;
    private static final double FACE_AHEAD = 2.4D;
    private static final int GENTLE_FALL_TICKS = 120;
    private static final int GENTLE_FALL_REFRESH = 20;
    private static final double SAFE_DROP = 2.5D;
    private static final int CLEAR_STEPS = 8;

    private static final ResourceKey<LootTable> GLIMMER_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE,
            Antarchy.id("entities/alpha_mantis_glimmer"));

    private final ServerBossEvent bossEvent =
            new EntityLinkedServerBossEvent(this, Component.translatable("entity.antarchy.alpha_mantis"), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
    private final AlphaMantisEncounter encounter = new AlphaMantisEncounter(this);
    @Nullable
    private final AlphaFight fight;
    private List<GroundMark> marks = List.of();
    @Nullable
    private MotionPath heldPath;
    @Nullable
    private AlphaMantisPartEntity face;
    @Nullable
    private AlphaMantisPartEntity claw;

    private int summonCooldownTicks;
    int disengageTicks;
    private int glimmerAbandonTicks;
    @Nullable
    BlockPos encounterHome;
    boolean encounterActive;
    boolean returningHome;
    private boolean woken;
    private boolean justSpawned;
    private boolean fighting;
    private boolean lentGentleFall;
    private int lastGoodHitTick = -GOOD_HIT_SPACING_TICKS;
    private int lastRangeFeedbackTick;

    public AlphaMantisEntity(EntityType<? extends AlphaMantisEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = BASE_XP_REWARD;
        this.summonCooldownTicks = AntarchySettings.alphaMantisSummonIntervalTicks() / 2;
        this.fight = level instanceof ServerLevel serverLevel ? new AlphaFight(this, serverLevel) : null;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.alphaMantisHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.alphaMantisAttackDamage())
                .add(Attributes.MOVEMENT_SPEED, AntarchySettings.alphaMantisMovementSpeed())
                .add(Attributes.FLYING_SPEED, AntarchySettings.alphaMantisFlyingSpeed())
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ARMOR_TOUGHNESS, AntarchySettings.alphaMantisArmorToughness())
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MARKS, new CompoundTag());
        builder.define(HELD_PATH, new CompoundTag());
        builder.define(STAGE, 1);
        builder.define(TORN, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide) {
            return;
        }
        if (MARKS.equals(key)) {
            this.marks = GroundMarks.load(this.entityData.get(MARKS));
        } else if (HELD_PATH.equals(key)) {
            this.heldPath = MotionPath.load(this.entityData.get(HELD_PATH));
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnReason, @Nullable SpawnGroupData spawnData) {
        this.justSpawned = true;
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    private boolean fightsForReal() {
        return GravityApi.getGravityDirection(this) == GravityDirection.DOWN;
    }

    public int stage() {
        return this.entityData.get(STAGE);
    }

    public boolean isTorn() {
        return this.entityData.get(TORN);
    }

    public void tearWings() {
        this.entityData.set(TORN, true);
    }

    public boolean hasWoken() {
        return this.woken;
    }

    public void wake() {
        this.woken = true;
    }

    public boolean isFresh() {
        return this.justSpawned && this.tickCount < FRESH_TICKS;
    }

    public boolean readyToFight() {
        return this.onGround() && !this.isInLava() && this.getFluidHeight(FluidTags.WATER) < DEEP_WATER;
    }

    boolean isBusy() {
        return this.isAttackLocked() || this.fight != null && this.fight.busy();
    }

    public boolean awes() {
        return this.encounterActive && this.fight != null && this.stage() < LAST_STAGE && !this.fight.colony().fighting();
    }

    public boolean isFalling() {
        return this.isDeadOrDying() && this.diesSlowly() && !this.isRemoved();
    }

    public boolean isEncounterActive() {
        return this.encounterActive;
    }

    public boolean allowsMinionAttack(MantisEntity minion) {
        return !this.fightsForReal();
    }

    public boolean canFight(LivingEntity target) {
        if (target == this || !target.isAlive() || target.level() != this.level() || target.isSpectator()) {
            return false;
        }
        if (target instanceof Player player) {
            return !player.isCreative();
        }
        if (target instanceof MantisEntity mantis && mantis.isOwnedBy(this.getUUID())) {
            return false;
        }
        return target == this.getTarget() || target instanceof Mob mob && mob.getTarget() == this;
    }

    @Override
    public boolean walksUpright() {
        int state = this.getAnimationState();
        return this.fightsForReal() && (state == ANIM_IDLE || state == ANIM_WALK);
    }

    @Override
    public float modelShare() {
        return 1.0F;
    }

    public void sound(SoundEvent sound, float volume, float pitch) {
        this.soundAt(this.position().add(0.0D, 1.0D, 0.0D), sound, volume, pitch);
    }

    public void soundAt(Vec3 at, SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, at.x, at.y, at.z, sound, this.getSoundSource(), volume, pitch);
    }

    public void shake(Vec3 at, float strength, int ticks) {
        if (this.level() instanceof ServerLevel serverLevel) {
            CameraShakeSync.sendNearby(serverLevel, at, strength, ticks, SHAKE_RADIUS);
        }
    }

    public void showMarks(List<GroundMark> shown) {
        this.marks = List.copyOf(shown);
        this.entityData.set(MARKS, GroundMarks.save(shown));
    }

    @Override
    public List<GroundMark> groundMarks() {
        return this.marks;
    }

    public void appear(Vec3 at) {
        this.motion().appearAt(at);
    }

    public Vec3 facePoint() {
        return AlphaFight.off(this.position(), this.facingAngle(), FACE_AHEAD, 0.0D).add(0.0D, FACE_HEIGHT, 0.0D);
    }

    public void showFace() {
        this.face = this.showPart(this.face, AlphaMantisPartEntity.Kind.FACE, this.facePoint());
    }

    public void showClaw(Vec3 at) {
        this.claw = this.showPart(this.claw, AlphaMantisPartEntity.Kind.CLAW, at);
    }

    private AlphaMantisPartEntity showPart(@Nullable AlphaMantisPartEntity before, AlphaMantisPartEntity.Kind kind, Vec3 at) {
        if (before != null) {
            before.discard();
        }
        AlphaMantisPartEntity part = AntarchyObjects.ALPHA_MANTIS_PART.get().create(this.level());
        if (part != null) {
            part.belongTo(this, kind, at);
            this.level().addFreshEntity(part);
        }
        return part;
    }

    public void hideParts() {
        if (this.face != null) {
            this.face.discard();
            this.face = null;
        }
        if (this.claw != null) {
            this.claw.discard();
            this.claw = null;
        }
    }

    public boolean shows(AlphaMantisPartEntity part) {
        return part == this.face || part == this.claw;
    }

    public boolean hurtPart(AlphaMantisPartEntity.Kind kind, DamageSource source, float amount) {
        if (this.fight == null || this.isDeadOrDying()) {
            return false;
        }
        boolean good = kind == AlphaMantisPartEntity.Kind.CLAW && this.isGoodHit(source, amount);
        boolean hurt = this.hurt(source, amount);
        return good && this.isAlive() && this.fight.hitClaw() || hurt;
    }

    public boolean grab(LivingEntity prey) {
        if (!prey.isAlive() || this.isVehicle()) {
            return false;
        }
        prey.stopRiding();
        prey.ejectPassengers();
        this.heldPath = null;
        this.entityData.set(HELD_PATH, new CompoundTag());
        if (!prey.startRiding(this, true)) {
            return false;
        }
        if (prey instanceof MantisEntity mantis) {
            mantis.follower().caught(this.facingAngle() + Math.PI);
        }
        return true;
    }

    public boolean isHolding(Entity prey) {
        return prey.getVehicle() == this && prey.isAlive() && !prey.isRemoved();
    }

    public void moveHeld(Vec3 to, int ticks, boolean thrown) {
        Entity held = this.getFirstPassenger();
        if (held == null) {
            return;
        }
        this.heldPath = MotionPath.from(this.level().getGameTime(), held.position())
                .to(ticks, to, thrown ? MotionPath.Ease.IN : MotionPath.Ease.SMOOTH).build();
        this.entityData.set(HELD_PATH, this.heldPath.save());
    }

    public void letGo() {
        for (Entity held : List.copyOf(this.getPassengers())) {
            held.stopRiding();
            held.fallDistance = 0.0F;
            if (held instanceof LivingEntity living && this.lentGentleFall && !living.level().noCollision(living, living.getBoundingBox().expandTowards(0.0D, -SAFE_DROP, 0.0D))) {
                living.removeEffect(MobEffects.SLOW_FALLING);
            }
        }
        this.lentGentleFall = false;
        if (this.heldPath != null) {
            this.heldPath = null;
            this.entityData.set(HELD_PATH, new CompoundTag());
        }
    }

    private void holdGently() {
        if (!(this.getFirstPassenger() instanceof Player player)) {
            return;
        }
        MobEffectInstance falling = player.getEffect(MobEffects.SLOW_FALLING);
        if (falling == null) {
            this.lentGentleFall = true;
        }
        if (this.lentGentleFall && (falling == null || falling.getDuration() < GENTLE_FALL_TICKS - GENTLE_FALL_REFRESH)) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, GENTLE_FALL_TICKS, 0, true, false, false));
        }
    }

    private Vec3 heldAt() {
        double now = BossClock.now(this.level());
        if (this.heldPath != null) {
            return this.heldPath.at(now);
        }
        Vec3 grip = MantisGrip.at(this.action(), now - this.actionStart());
        return AlphaFight.off(this.position(), this.facingAngle(), grip.z, grip.x).add(0.0D, grip.y - HELD_FEET, 0.0D);
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        Vec3 wanted = this.heldAt();
        Vec3 safe = this.position().add(0.0D, 0.1D, 0.0D);
        Vec3 at = wanted;
        for (int step = 1; step <= CLEAR_STEPS && !this.fits(passenger, at); step++) {
            at = wanted.lerp(safe, step / (double) CLEAR_STEPS);
        }
        move.accept(passenger, at.x, at.y, at.z);
    }

    private boolean fits(Entity passenger, Vec3 at) {
        AABB box = passenger.getDimensions(passenger.getPose()).makeBoundingBox(at).deflate(0.02D);
        return this.level().noBlockCollision(passenger, box);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }

    @Override
    public boolean hasExactlyOnePlayerPassenger() {
        return false;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    private boolean isGoodHit(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            return true;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker) {
            return false;
        }
        return attacker.getAttribute(Attributes.ATTACK_DAMAGE) == null
                || amount >= attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) * GOOD_HIT_SHARE;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) {
            return super.hurt(source, amount);
        }
        boolean bypass = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        boolean good = this.isGoodHit(source, amount);
        if (BossCombatUtil.isMagicWarded(this) && BossCombatUtil.isMagicBurstSource(source)) {
            amount *= (1.0F - (float) AntarchySettings.bossMagicWardReductionFraction());
        }
        if (!bypass) {
            float falloff = this.rangeFalloff(source);
            if (falloff < 1.0F) {
                this.playRangeResistFeedback();
                if (falloff <= 0.0F) {
                    return false;
                }
                amount *= falloff;
            }
            if (this.action().guards() && this.comesFromFront(source)) {
                amount *= FOLDED_CLAWS_DAMAGE_MULTIPLIER;
                this.sound(SoundEvents.SHIELD_BLOCK, 1.4F, 1.3F);
            } else if (this.isActing() && this.action().openingAt(BossClock.now(this.level()) - this.actionStart()) != MantisAction.Opening.NONE) {
                amount *= OPENING_DAMAGE_MULTIPLIER;
            }
        }
        float before = this.getHealth();
        boolean hurt = super.hurt(source, amount);
        if (hurt && this.isAlive() && this.fight != null) {
            boolean counts = good && this.tickCount - this.lastGoodHitTick >= GOOD_HIT_SPACING_TICKS;
            if (counts) {
                this.lastGoodHitTick = this.tickCount;
            }
            this.fight.hurt(Math.max(0.0F, before - this.getHealth()), counts);
        }
        return hurt;
    }

    private boolean comesFromFront(DamageSource source) {
        Vec3 from = source.getSourcePosition();
        if (from == null) {
            return false;
        }
        double off = AlphaFight.angleTo(this.position(), from) - this.facingAngle();
        return Math.cos(off) > FOLDED_CLAWS_ARC;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(source, amount);
        int stage = this.stage();
        if (stage < LAST_STAGE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            float floor = this.getMaxHealth() * STAGE_FLOORS[stage - 1];
            if (before > floor && this.getHealth() < floor) {
                this.setHealth(floor);
            }
        }
    }

    private void raiseStage() {
        int stage = this.stage();
        while (stage < LAST_STAGE && this.getHealth() <= this.getMaxHealth() * STAGE_FLOORS[stage - 1]) {
            stage++;
        }
        this.entityData.set(STAGE, stage);
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide && this.fight != null) {
            this.fight.cancel();
        }
        super.die(source);
        if (!this.level().isClientSide && this.dead && this.diesSlowly()) {
            this.startAction(MantisAction.DEFEAT, this.level().getGameTime());
            this.sound(AntarchySoundEvents.MANTIS_AMBIENT.get(), 3.0F, 0.4F);
        }
    }

    @Override
    protected boolean diesSlowly() {
        return this.fightsForReal();
    }

    @Override
    protected void tickDeath() {
        if (!this.diesSlowly()) {
            super.tickDeath();
            return;
        }
        this.deathTime++;
        if (this.level().isClientSide || this.fight == null) {
            return;
        }
        if (this.deathTime == MantisAction.DEFEAT_THUD) {
            this.fight.thud();
        }
        if (this.deathTime >= MantisAction.DEFEAT_LENGTH) {
            this.fight.colony().release();
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    private float rangeFalloff(DamageSource source) {
        double fullRange = AntarchySettings.alphaMantisDamageRange();
        Entity attacker = source.getEntity();
        if (fullRange <= 0.0D || attacker == null) {
            return 1.0F;
        }
        double distance = attacker.distanceTo(this);
        if (distance <= fullRange) {
            return 1.0F;
        }
        double maxRange = fullRange * RANGE_FALLOFF_MAX_RATIO;
        if (distance >= maxRange) {
            return 0.0F;
        }
        return (float) ((maxRange - distance) / (maxRange - fullRange));
    }

    private void playRangeResistFeedback() {
        if (this.tickCount - this.lastRangeFeedbackTick < RANGE_FEEDBACK_INTERVAL_TICKS) {
            return;
        }
        this.lastRangeFeedbackTick = this.tickCount;
        this.playSound(SoundEvents.SHIELD_BLOCK, 1.5F, 0.6F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.ENCHANTED_HIT), this.getX(), this.getY() + this.getBbHeight() * 0.6D, this.getZ(),
                    10, this.getBbWidth() * 0.4D, this.getBbHeight() * 0.3D, this.getBbWidth() * 0.4D, 0.1D);
        }
    }

    public static boolean checkAlphaMantisSpawnRules(EntityType<AlphaMantisEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == MobSpawnType.SPAWN_EGG
                || spawnReason == MobSpawnType.SPAWNER
                || spawnReason == MobSpawnType.TRIAL_SPAWNER
                || spawnReason == MobSpawnType.COMMAND) {
            return true;
        }

        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }

        if (spawnReason != MobSpawnType.NATURAL) {
            return false;
        }

        boolean atSurface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos).getY() <= pos.getY();
        boolean hasFloorClearance = level.isEmptyBlock(pos.above());
        boolean hasCeilingClearance = level.isEmptyBlock(pos.below());
        boolean floorSupport = level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                && !(level.getBlockState(pos.below()).getBlock() instanceof LeavesBlock);
        boolean ceilingSupport = level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN)
                && !(level.getBlockState(pos.above()).getBlock() instanceof LeavesBlock);
        boolean posOpen = level.isEmptyBlock(pos) && (hasFloorClearance || hasCeilingClearance) && level.getFluidState(pos).isEmpty();
        boolean onSolidGround = floorSupport || ceilingSupport;

        if (!posOpen || !onSolidGround || !atSurface) {
            return false;
        }

        if (!level.getLevel().getEntitiesOfClass(AlphaMantisEntity.class, new AABB(pos).inflate(128.0D), Entity::isAlive).isEmpty()) {
            return false;
        }

        boolean ignoreLightLevel = AntarchySettings.mantisIgnoreLightLevel();

        if (level.getLevel().isNight() && level.getBiome(pos).is(AntarchyTags.Biomes.MANTIS_SPAWN_BIOMES)) {
            return ignoreLightLevel || Monster.checkMonsterSpawnRules(entityType, level, spawnReason, pos, random);
        }

        return false;
    }

    @Override
    protected Goal createCombatGoal() {
        return new AlphaCombatGoal(super.createCombatGoal());
    }

    @Override
    protected int targetUnseenMemoryTicks() {
        return UNSEEN_MEMORY_TICKS;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !this.returningHome && super.canAttack(target);
    }

    @Override
    protected double getCombatSpeed() {
        return this.stage() > 1 ? CHASE_SPEED_PHASE_TWO : CHASE_SPEED_PHASE_ONE;
    }

    @Override
    protected double getAttackStartRange() {
        return ALPHA_ATTACK_START_RANGE;
    }

    @Override
    protected double getAttackHitReach() {
        return ALPHA_ATTACK_HIT_REACH;
    }

    @Override
    protected double getAttackHalfWidth() {
        return ALPHA_ATTACK_HALF_WIDTH;
    }

    @Override
    protected double getAttackVerticalTolerance() {
        return ALPHA_ATTACK_VERTICAL_TOLERANCE;
    }

    @Override
    protected boolean applyCommittedAttackDamage(LivingEntity target) {
        boolean hit = target.hurt(this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (hit) {
            this.setLastHurtMob(target);
            float yawRadians = this.committedAttackYaw * Mth.DEG_TO_RAD;
            target.knockback(KNOCKBACK_STRENGTH, Mth.sin(yawRadians), -Mth.cos(yawRadians));
        }
        return hit;
    }

    @Override
    protected double configuredMaxHealth() {
        double health = AntarchySettings.alphaMantisHealth();
        return this.isGlimmerEcho() ? health * AntarchySettings.glimmerAlphaMantisHealthMultiplier() : health;
    }

    @Override
    protected double configuredAttackDamage() {
        return AntarchySettings.alphaMantisAttackDamage() * this.glimmerEchoDamageMultiplier();
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        super.setGlimmerEcho(glimmerEcho);
        this.xpReward = glimmerEcho ? GLIMMER_XP_REWARD : BASE_XP_REWARD;
        this.bossEvent.setName(this.getDisplayName());
        this.bossEvent.setColor(glimmerEcho ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.GREEN);
        if (glimmerEcho) {
            this.summonCooldownTicks = Math.min(this.summonCooldownTicks, this.summonIntervalTicks() / 2);
        }
    }

    @Override
    public float glimmerEchoDamageMultiplier() {
        return this.isGlimmerEcho() ? (float) AntarchySettings.glimmerAlphaMantisDamageMultiplier() : 1.0F;
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.alpha_mantis.glimmer") : super.getTypeName();
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return this.isGlimmerEcho() ? GLIMMER_LOOT_TABLE : super.getDefaultLootTable();
    }

    int summonIntervalTicks() {
        int interval = AntarchySettings.alphaMantisSummonIntervalTicks();
        if (!this.isGlimmerEcho()) {
            return interval;
        }
        return Math.min(interval, Math.max(20, (int) Math.round(interval * AntarchySettings.glimmerAlphaMantisCooldownMultiplier())));
    }

    public boolean summonReady() {
        return this.summonCooldownTicks <= 0;
    }

    public void restartSummonCooldown() {
        int interval = this.summonIntervalTicks();
        this.summonCooldownTicks = this.stage() > 1 ? (int) Math.round(interval * LATER_SUMMON_PACE) : interval;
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
    protected double configuredMovementSpeed() {
        return AntarchySettings.alphaMantisMovementSpeed();
    }

    @Override
    protected double configuredFlyingSpeed() {
        return AntarchySettings.alphaMantisFlyingSpeed();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }

        if (this.isDeadOrDying()) {
            this.bossEvent.setProgress(0.0F);
            return;
        }

        if (this.isGlimmerEcho() && this.tickGlimmerAbandonment()) {
            return;
        }

        this.encounter.tickEncounterState();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        this.bossEvent.setVisible(this.shouldShowBossBar());
        if (this.summonCooldownTicks > 0 && this.getTarget() != null) {
            this.summonCooldownTicks--;
        }
    }

    @Override
    protected void tickFight() {
        if (this.fight == null) {
            return;
        }
        if (!this.fightsForReal()) {
            if (this.fighting) {
                this.fighting = false;
                this.fight.cancel();
            }
            return;
        }
        this.fighting = true;
        this.raiseStage();
        this.fight.tick((this.getTarget() != null || this.isFresh()) && !this.returningHome);
        if (this.isVehicle()) {
            if (this.fight.busy()) {
                this.holdGently();
            } else {
                this.letGo();
            }
        }
        if (this.isActing()) {
            this.getNavigation().stop();
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    protected void onActiveTarget(LivingEntity target) {
        if (this.flyBurstTicks > 0 || this.flyCooldownTicks > 0) {
            this.stopFlightBurst();
        }
    }

    @Override
    protected boolean shouldStartFlightBurst() {
        return false;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && this.returningHome) {
            return;
        }
        super.setTarget(target);
        if (target != null) {
            this.setPersistenceRequired();
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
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

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SummonCooldownTicks", this.summonCooldownTicks);
        tag.putBoolean("EncounterActive", this.encounterActive);
        tag.putBoolean("Woken", this.woken);
        tag.putInt("Stage", this.stage());
        tag.putBoolean("Torn", this.isTorn());
        if (this.fight != null) {
            this.fight.chooser().save(tag);
        }
        if (this.encounterHome != null) {
            tag.putInt("EncounterHomeX", this.encounterHome.getX());
            tag.putInt("EncounterHomeY", this.encounterHome.getY());
            tag.putInt("EncounterHomeZ", this.encounterHome.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SummonCooldownTicks")) {
            this.summonCooldownTicks = Math.max(0, tag.getInt("SummonCooldownTicks"));
        }
        if (tag.contains("EncounterHomeX") && tag.contains("EncounterHomeY") && tag.contains("EncounterHomeZ")) {
            this.encounterHome = new BlockPos(tag.getInt("EncounterHomeX"), tag.getInt("EncounterHomeY"), tag.getInt("EncounterHomeZ"));
        }
        this.disengageTicks = 0;
        this.returningHome = false;
        this.encounterActive = tag.contains("EncounterActive") ? tag.getBoolean("EncounterActive") : this.getHealth() < this.getMaxHealth();
        this.woken = tag.contains("Woken") ? tag.getBoolean("Woken") : this.encounterActive;
        this.entityData.set(STAGE, Mth.clamp(tag.getInt("Stage"), 1, LAST_STAGE));
        this.entityData.set(TORN, tag.getBoolean("Torn"));
        if (this.fight != null) {
            this.fight.chooser().load(tag);
        }
        this.finishCommittedAttack();
        this.stopFlightBurst();
    }

    @Override
    public void remove(RemovalReason reason) {
        this.hideParts();
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
    }

    void resetFight() {
        if (this.fight != null) {
            this.fight.cancel();
            this.fight.chooser().reset();
            this.fight.colony().release();
        }
        this.finishCommittedAttack();
        this.stopFlightBurst();
        this.woken = false;
        this.justSpawned = false;
        this.entityData.set(STAGE, 1);
        this.entityData.set(TORN, false);
        this.summonCooldownTicks = Math.max(1, this.summonIntervalTicks() / 2);
        this.setHealth(this.getMaxHealth());
    }

    private boolean shouldShowBossBar() {
        return this.getTarget() != null || this.isBusy() || this.returningHome;
    }

    private final class AlphaCombatGoal extends Goal {
        private final Goal everyday;
        private int repathTicks;

        private AlphaCombatGoal(Goal everyday) {
            this.everyday = everyday;
            this.setFlags(everyday.getFlags());
        }

        @Override
        public boolean canUse() {
            return !AlphaMantisEntity.this.returningHome && this.everyday.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return AlphaMantisEntity.this.isBusy() || this.canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.repathTicks = 0;
            this.everyday.start();
        }

        @Override
        public void stop() {
            this.everyday.stop();
        }

        @Override
        public void tick() {
            if (!AlphaMantisEntity.this.fightsForReal()) {
                this.everyday.tick();
                return;
            }
            LivingEntity target = AlphaMantisEntity.this.getTarget();
            if (target == null || AlphaMantisEntity.this.isActing()) {
                return;
            }
            AlphaMantisEntity.this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (--this.repathTicks > 0) {
                return;
            }
            this.repathTicks = 4 + AlphaMantisEntity.this.random.nextInt(5);
            double distance = AlphaFight.flatDistance(target.position(), AlphaMantisEntity.this.position());
            if (distance < STALK_CLOSEST && Math.abs(target.getY() - AlphaMantisEntity.this.getY()) < STALK_CLOSEST) {
                AlphaMantisEntity.this.getNavigation().stop();
            } else {
                AlphaMantisEntity.this.getNavigation().moveTo(target, distance > CATCH_UP_DISTANCE ? CATCH_UP_SPEED : STALK_SPEED);
            }
        }
    }
}
