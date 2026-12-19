package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.boss.BossCombatUtil;
import com.craisinlord.antarchy.content.boss.BossFightCore;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.antarchy.content.entity.mantis.AlphaFight;
import com.craisinlord.antarchy.content.entity.mantis.AlphaMantisPartEntity;
import com.craisinlord.antarchy.content.entity.mantis.MantisAction;
import com.craisinlord.antarchy.content.entity.mantis.MantisGrip;
import com.craisinlord.antarchy.content.entity.mantis.MantisSounds;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.craisinlord.anthology.boss.ground.GroundMarks;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.shake.CameraShakeSync;
import com.geckolib.animation.RawAnimation;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class AlphaMantisEntity extends MantisEntity implements GroundMarkSource {
    private static final EntityDataAccessor<String> MARKS =
            SynchedEntityData.defineId(AlphaMantisEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> HELD_PATH =
            SynchedEntityData.defineId(AlphaMantisEntity.class, EntityDataSerializers.STRING);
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
    public static final double LEAST_LANDED = 0.13D;
    private static final double GOOD_HIT_SHARE = 0.75D;
    private static final int GOOD_HIT_SPACING_TICKS = 8;
    private static final float SHAKE_RADIUS = 48.0F;
    private static final int FRESH_TICKS = 8;
    private static final double DEEP_WATER = 1.2D;
    private static final double STALK_SPEED = 0.5D;
    private static final double CATCH_UP_SPEED = 0.72D;
    private static final double CATCH_UP_DISTANCE = 18.0D;
    private static final double STALK_CLOSEST = 5.0D;
    private static final double FACE_HEIGHT = 10.4D;
    private static final double FACE_AHEAD = 0.4D;
    private static final double FALLEN_HEAD_AHEAD = 5.5D;
    private static final double FALLEN_HEAD_TOP = 10.0D;
    private static final double DRAWN_PAST_SIDES = 5.0D;
    private static final double DRAWN_PAST_ENDS = 3.0D;
    private static final int GENTLE_FALL_TICKS = 120;
    private static final int GENTLE_FALL_REFRESH = 20;
    private static final double SAFE_DROP = 2.5D;
    private static final double STRIDE_TICKS_PER_BLOCK = 40.0D / 10.2D;
    private static final double STEP_BLOCKS = 10.2D / 4.0D;
    private static final double LONGEST_STRIDE = 1.0D;
    private static final double VOICE_HEIGHT = 9.0D;
    private static final int HURT_SOUND_SPACING = 10;
    private static final int SAME_CRY_TICKS = 3;
    private static final RawAnimation SLASH_ANIM = RawAnimation.begin().thenPlay("extra.slash");
    private static final RawAnimation FLYING_CUT_ANIM = RawAnimation.begin().thenPlay("extra.flying_cut");
    private static final int CLEAR_STEPS = 8;
    private static final double LOWEST_HOLD = 0.05D;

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
    private int quietUntil;
    private int criedOutAt = -100;
    private double walked;
    private Vec3 steppedFrom = Vec3.ZERO;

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
        builder.define(MARKS, "");
        builder.define(HELD_PATH, "");
        builder.define(STAGE, 1);
        builder.define(TORN, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide()) {
            return;
        }
        if (MARKS.equals(key)) {
            this.marks = GroundMarks.load(BossSyncTags.decode(this.entityData.get(MARKS)));
        } else if (HELD_PATH.equals(key)) {
            this.heldPath = MotionPath.load(BossSyncTags.decode(this.entityData.get(HELD_PATH)));
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnData) {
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
    public boolean sinksIntoSlopes() {
        return true;
    }

    @Override
    public double strideTicksPerBlock() {
        return STRIDE_TICKS_PER_BLOCK;
    }

    @Override
    public boolean walks() {
        return false;
    }

    @Override
    public boolean fallsDead() {
        return false;
    }

    @Override
    protected RawAnimation attackClip(boolean flying, boolean second) {
        return flying ? FLYING_CUT_ANIM : SLASH_ANIM;
    }

    @Override
    protected SoundEvent strikeSound() {
        return MantisSounds.SLASH.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isActing() || this.speaking() ? null : MantisSounds.CHATTER.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return (this.isOpen() ? MantisSounds.HURT_OPEN : MantisSounds.HURT).get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return MantisSounds.DEFEAT.get();
    }

    @Override
    protected float getSoundVolume() {
        return 2.0F;
    }

    @Override
    public float getVoicePitch() {
        return 0.96F + this.random.nextFloat() * 0.08F;
    }

    @Override
    protected void playHurtSound(DamageSource source) {
        if (!this.speaking()) {
            this.quietUntil = this.tickCount + HURT_SOUND_SPACING;
            this.criedOutAt = this.tickCount;
            super.playHurtSound(source);
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    private boolean speaking() {
        return this.tickCount < this.quietUntil;
    }

    private boolean isOpen() {
        return this.isActing() && this.action().openingAt(BossClock.now(this.level()) - this.actionStart()) != MantisAction.Opening.NONE;
    }

    public void voice(SoundEvent sound, float volume, int ticks) {
        this.voice(sound, volume, 1.0F, ticks);
    }

    public void voice(SoundEvent sound, float volume, float pitch, int ticks) {
        this.quietUntil = this.tickCount + ticks;
        if (sound == MantisSounds.HURT_OPEN.get()) {
            if (this.tickCount - this.criedOutAt <= SAME_CRY_TICKS) {
                return;
            }
            this.criedOutAt = this.tickCount;
        }
        this.soundAt(this.position().add(0.0D, VOICE_HEIGHT, 0.0D), sound, volume, pitch);
    }

    private void tickSteps() {
        double moved = Math.hypot(this.getX() - this.steppedFrom.x, this.getZ() - this.steppedFrom.z);
        this.steppedFrom = this.position();
        if (!this.onGround() || this.motion().aloft() || moved > LONGEST_STRIDE) {
            return;
        }
        this.walked += moved;
        if (this.walked >= STEP_BLOCKS) {
            this.walked = 0.0D;
            this.sound(MantisSounds.STEP.get(), 1.3F, 0.95F + this.random.nextFloat() * 0.1F);
        }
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
        this.entityData.set(MARKS, BossSyncTags.encode(GroundMarks.save(shown)));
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

    private Vec3 overFallenHead() {
        return AlphaFight.off(this.position(), this.facingAngle(), FALLEN_HEAD_AHEAD, 0.0D).add(0.0D, FALLEN_HEAD_TOP, 0.0D);
    }

    @Override
    public AABB drawnBox() {
        return this.getBoundingBox().inflate(DRAWN_PAST_SIDES, DRAWN_PAST_ENDS, DRAWN_PAST_SIDES);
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
        AlphaMantisPartEntity part = AntarchyObjects.ALPHA_MANTIS_PART.get().create(this.level(), EntitySpawnReason.MOB_SUMMONED);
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
        boolean hurt = this.level() instanceof ServerLevel serverLevel && this.hurtServer(serverLevel, source, amount);
        return good && this.isAlive() && this.fight.hitClaw() || hurt;
    }

    public boolean grab(LivingEntity prey) {
        return this.isAlive() && prey.isAlive() && this.take(prey);
    }

    public boolean take(LivingEntity prey) {
        if (prey.isRemoved() || this.isVehicle()) {
            return false;
        }
        prey.stopRiding();
        prey.ejectPassengers();
        this.heldPath = null;
        this.entityData.set(HELD_PATH, "");
        if (!prey.startRiding(this, true, true)) {
            return false;
        }
        if (prey instanceof MantisEntity mantis && mantis.isAlive()) {
            mantis.follower().caught(this.facingAngle() + Math.PI);
        }
        return true;
    }

    public boolean carries(Entity prey) {
        return prey.getVehicle() == this && !prey.isRemoved();
    }

    public boolean isHolding(Entity prey) {
        return this.carries(prey) && prey.isAlive();
    }

    public void moveHeld(Vec3 to, int ticks, boolean thrown) {
        Entity held = this.getFirstPassenger();
        if (held == null) {
            return;
        }
        this.heldPath = MotionPath.from(this.level().getGameTime(), held.position())
                .to(ticks, to, thrown ? MotionPath.Ease.IN : MotionPath.Ease.SMOOTH).build();
        this.entityData.set(HELD_PATH, BossSyncTags.encode(this.heldPath.save()));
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
            this.entityData.set(HELD_PATH, "");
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

    private Vec3 heldAt(Entity held) {
        double now = BossClock.now(this.level());
        if (this.heldPath != null) {
            return this.heldPath.at(now);
        }
        Vec3 grip = MantisGrip.at(this.action(), now - this.actionStart());
        return AlphaFight.off(this.position(), this.facingAngle(), grip.z, grip.x).add(0.0D, Math.max(LOWEST_HOLD, grip.y - held.getBbHeight() * 0.5D), 0.0D);
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        Vec3 wanted = this.heldAt(passenger);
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
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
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
            if (this.isOpen()) {
                amount *= OPENING_DAMAGE_MULTIPLIER;
            }
        }
        float before = this.getHealth();
        boolean hurt = super.hurtServer(serverLevel, source, amount);
        if (hurt && this.isAlive() && this.fight != null) {
            boolean counts = good && this.tickCount - this.lastGoodHitTick >= GOOD_HIT_SPACING_TICKS;
            if (counts) {
                this.lastGoodHitTick = this.tickCount;
            }
            this.fight.hurt(Math.max(0.0F, before - this.getHealth()), counts);
        }
        return hurt;
    }

    @Override
    protected void actuallyHurt(ServerLevel serverLevel, DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(serverLevel, source, amount);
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
        if (!this.level().isClientSide() && this.fight != null) {
            this.fight.cancel();
        }
        super.die(source);
        if (!this.level().isClientSide() && this.dead && this.diesSlowly()) {
            this.startAction(MantisAction.DEFEAT, this.level().getGameTime());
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
        if (this.level().isClientSide() || this.fight == null) {
            return;
        }
        if (!this.isActing()) {
            this.startAction(MantisAction.DEFEAT, this.level().getGameTime() - this.deathTime);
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

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean canTeleport(Level from, Level to) {
        return false;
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
        this.playSound(SoundEvents.SHIELD_BLOCK.value(), 1.5F, 0.6F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.ENCHANTED_HIT), this.getX(), this.getY() + this.getBbHeight() * 0.6D, this.getZ(),
                    10, this.getBbWidth() * 0.4D, this.getBbHeight() * 0.3D, this.getBbWidth() * 0.4D, 0.1D);
        }
    }

    public static boolean checkAlphaMantisSpawnRules(EntityType<AlphaMantisEntity> entityType, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE
                || spawnReason == EntitySpawnReason.SPAWNER
                || spawnReason == EntitySpawnReason.TRIAL_SPAWNER
                || spawnReason == EntitySpawnReason.COMMAND) {
            return true;
        }

        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }

        if (spawnReason != EntitySpawnReason.NATURAL) {
            return false;
        }

        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) > pos.getY()
                || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) {
            return false;
        }
        BlockState floor = level.getBlockState(pos.below());
        if (floor.getBlock() instanceof LeavesBlock || !floor.isFaceSturdy(level, pos.below(), Direction.UP)) {
            return false;
        }

        if (!level.getLevel().isDarkOutside() || !level.getBiome(pos).is(AntarchyTags.Biomes.MANTIS_SPAWN_BIOMES)) {
            return false;
        }
        if (!AntarchySettings.mantisIgnoreLightLevel() && !Monster.checkMonsterSpawnRules(entityType, level, spawnReason, pos, random)) {
            return false;
        }
        return level.getLevel().getEntitiesOfClass(AlphaMantisEntity.class, new AABB(pos).inflate(128.0D), Entity::isAlive).isEmpty();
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
        DamageSource source = this.damageSources().mobAttack(this);
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        boolean hit = this.level() instanceof ServerLevel serverLevel
                && target.hurtServer(serverLevel, source, BossFightCore.atLeast(serverLevel, target, source, damage, LEAST_LANDED));
        if (hit) {
            this.setLastHurtMob(target);
            float yawRadians = this.committedAttackYaw * Mth.DEG_TO_RAD;
            EntityMotionSync.knockback(target, KNOCKBACK_STRENGTH, Mth.sin(yawRadians), -Mth.cos(yawRadians), source, damage);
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
    protected void dropFromLootTable(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        if (this.isGlimmerEcho()) {
            this.dropFromLootTable(level, damageSource, causedByPlayer, GLIMMER_LOOT_TABLE);
            return;
        }
        super.dropFromLootTable(level, damageSource, causedByPlayer);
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
        if (this.level().isClientSide()) {
            MantisAction action = this.action();
            boolean fallen = action == MantisAction.CRASH || action == MantisAction.CRASHED || action == MantisAction.GET_UP;
            BossVfx.stunStars(this, fallen && this.isOpen(), this.overFallenHead());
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
        this.tickSteps();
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
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("SummonCooldownTicks", this.summonCooldownTicks);
        output.putBoolean("EncounterActive", this.encounterActive);
        output.putBoolean("Woken", this.woken);
        output.putInt("Stage", this.stage());
        output.putBoolean("Torn", this.isTorn());
        if (this.fight != null) {
            this.fight.chooser().save(output);
        }
        if (this.encounterHome != null) {
            output.putInt("EncounterHomeX", this.encounterHome.getX());
            output.putInt("EncounterHomeY", this.encounterHome.getY());
            output.putInt("EncounterHomeZ", this.encounterHome.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.getInt("SummonCooldownTicks").ifPresent(value -> this.summonCooldownTicks = Math.max(0, value));
        Optional<Integer> homeX = input.getInt("EncounterHomeX");
        Optional<Integer> homeY = input.getInt("EncounterHomeY");
        Optional<Integer> homeZ = input.getInt("EncounterHomeZ");
        if (homeX.isPresent() && homeY.isPresent() && homeZ.isPresent()) {
            this.encounterHome = new BlockPos(homeX.get(), homeY.get(), homeZ.get());
        }
        this.disengageTicks = 0;
        this.returningHome = false;
        this.encounterActive = input.getBooleanOr("EncounterActive", this.getHealth() < this.getMaxHealth());
        this.woken = input.getBooleanOr("Woken", this.encounterActive);
        this.entityData.set(STAGE, Math.clamp(input.getIntOr("Stage", 0), 1, LAST_STAGE));
        this.entityData.set(TORN, input.getBooleanOr("Torn", false));
        if (this.fight != null) {
            this.fight.chooser().load(input);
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

    void leaveFight() {
        if (this.fight != null) {
            this.fight.cancel();
            this.fight.colony().release();
        }
        this.finishCommittedAttack();
        this.stopFlightBurst();
    }

    void resetFight() {
        this.leaveFight();
        if (this.fight != null) {
            this.fight.chooser().reset();
        }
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
