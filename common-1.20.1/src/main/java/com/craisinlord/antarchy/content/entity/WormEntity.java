package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.worm.WormAct;
import com.craisinlord.antarchy.content.entity.worm.WormClods;
import com.craisinlord.antarchy.content.entity.worm.WormCrawl;
import com.craisinlord.antarchy.content.entity.worm.WormEar;
import com.craisinlord.antarchy.content.entity.worm.WormHunt;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class WormEntity extends Monster implements GeoEntity {
    public enum GrowthStage {
        SMALL(0, EntityDimensions.scalable(0.55F, 0.8F), 8.0D, 0.29D, 2.0D, 20.0D, 0.05D, 2),
        MEDIUM(1, EntityDimensions.scalable(0.9F, 1.5F), 20.0D, 0.25D, 4.0D, 24.0D, 0.2D, 5),
        LARGE(2, EntityDimensions.scalable(1.35F, 2.75F), 36.0D, 0.22D, 7.0D, 28.0D, 0.45D, 8);
        private static final GrowthStage[] STAGES = values();

        private final int id;
        private final EntityDimensions dimensions;
        private final double health;
        private final double speed;
        private final double damage;
        private final double followRange;
        private final double knockbackResistance;
        private final int xp;

        GrowthStage(int id, EntityDimensions dimensions, double health, double speed, double damage,
                    double followRange, double knockbackResistance, int xp) {
            this.id = id;
            this.dimensions = dimensions;
            this.health = health;
            this.speed = speed;
            this.damage = damage;
            this.followRange = followRange;
            this.knockbackResistance = knockbackResistance;
            this.xp = xp;
        }

        public static GrowthStage byId(int id) {
            for (GrowthStage stage : STAGES) {
                if (stage.id == id) {
                    return stage;
                }
            }
            return LARGE;
        }
    }

    private static final ResourceKey<Biome> WORMY_CAVES = ResourceKey.create(
            Registries.BIOME,
            Antarchy.id("wormy_caves")
    );
    private static final ResourceLocation LOAM_ID = Antarchy.id("loam");
    private static final ResourceLocation MUCUS_ID = Antarchy.id("mucus");
    private static Block cachedMucusBlock;
    private static final int MUCUS_TRAIL_INTERVAL = 6;
    private static final double MUCUS_TRAIL_MIN_DISTANCE_SQR = 0.36D;
    private static final EntityDataAccessor<Integer> ANIMATION_STATE = SynchedEntityData.defineId(WormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GROWTH_STAGE = SynchedEntityData.defineId(WormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(WormEntity.class, EntityDataSerializers.INT);
    private static final Map<WormAct, RawAnimation> ACT_ANIMS = new EnumMap<>(WormAct.class);
    private static final int ANIM_INGROUND = 0;
    private static final int ANIM_CRAWL = 1;
    private static final int ANIM_RUSH = 2;
    private static final double RUN_PLAYBACK = 3.75D;
    private static final double RUSH_PLAYBACK = 2.0D;
    private static final RawAnimation INGROUND_ANIM = RawAnimation.begin().thenLoop("inground");
    private static final RawAnimation CRAWL_ANIM = RawAnimation.begin().thenLoop("crawl");
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");

    static {
        for (WormAct act : WormAct.values()) {
            if (act.clip != null) {
                ACT_ANIMS.put(act, RawAnimation.begin().thenPlayAndHold(act.clip));
            }
        }
    }

    private final WormHunt hunt = new WormHunt(this);
    private final WormClods clods = new WormClods(this);
    private final WormCrawl crawl = new WormCrawl(this);
    private final DynamicGameEventListener<WormEar> ear = new DynamicGameEventListener<>(new WormEar(this));
    private int actTicks;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int mucusTrailCooldown;
    private Vec3 lastMucusTrailPosition;

    public WormEntity(EntityType<? extends WormEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 36.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45D);
    }

    public static boolean canSpawn(EntityType<WormEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnReason, BlockPos pos, RandomSource random) {
        if ((spawnReason == MobSpawnType.NATURAL || spawnReason == MobSpawnType.CHUNK_GENERATION)
                && !level.getBiome(pos).is(WORMY_CAVES)) {
            return false;
        }

        Optional<Block> loam = BuiltInRegistries.BLOCK.getOptional(LOAM_ID);
        BlockState floor = level.getBlockState(pos.below());
        if (!floor.is(Blocks.MUD) && (loam.isEmpty() || !floor.is(loam.get()))) {
            return false;
        }

        return level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty()
                && Monster.checkMonsterSpawnRules(entityType, level, spawnReason, pos, random);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ANIMATION_STATE, ANIM_INGROUND);
        this.entityData.define(GROWTH_STAGE, GrowthStage.LARGE.id);
        this.entityData.define(ACT, WormAct.SURFACE.ordinal());
    }

    public WormAct act() {
        return WormAct.byId(this.entityData.get(ACT));
    }

    public int actTicks() {
        return this.actTicks;
    }

    public void setAct(WormAct act) {
        this.entityData.set(ACT, act.ordinal());
        this.actTicks = 0;
    }

    public WormHunt hunt() {
        return this.hunt;
    }

    public WormClods clods() {
        return this.clods;
    }

    public WormCrawl crawl() {
        return this.crawl;
    }

    public GoalSelector goalSelector() {
        return this.goalSelector;
    }

    public float loudness() {
        return switch (this.getGrowthStage()) {
            case SMALL -> 0.45F;
            case MEDIUM -> 0.7F;
            case LARGE -> 1.0F;
        };
    }

    public float shrillness() {
        return switch (this.getGrowthStage()) {
            case SMALL -> 1.8F;
            case MEDIUM -> 1.35F;
            case LARGE -> 1.0F;
        };
    }

    @Override
    protected float getSoundVolume() {
        return super.getSoundVolume() * this.loudness();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * this.shrillness();
    }

    public boolean strike(LivingEntity victim, float damage) {
        return victim.hurt(this.damageSources().mobAttack(this), damage);
    }

    public void fling(LivingEntity victim, Vec3 motion) {
        victim.setDeltaMovement(motion);
        victim.hurtMarked = true;
        victim.hasImpulse = true;
    }

    public SoundEvent breakSound(BlockState state) {
        return state.getSoundType().getBreakSound();
    }

    public SoundEvent dirtSound() {
        return this.breakSound(Blocks.ROOTED_DIRT.defaultBlockState());
    }

    public boolean isFood(ItemStack stack) {
        return stack.isEdible();
    }

    public void munch() {
        this.playSound(SoundEvents.GENERIC_EAT, 0.7F, 0.75F);
    }

    public boolean mayTakeItems() {
        return this.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    public boolean isLarge() {
        return this.getGrowthStage() == GrowthStage.LARGE;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(this.getGrowthStage() == GrowthStage.MEDIUM && this.act() == WormAct.SURFACE ? target : null);
    }

    @Override
    public float maxUpStep() {
        return this.isLarge() || this.act() == WormAct.RUN ? 1.1F : super.maxUpStep();
    }

    @Override
    protected void jumpFromGround() {
        if (!this.isLarge()) {
            super.jumpFromGround();
        }
    }

    @Override
    public boolean onClimbable() {
        return this.isLarge() && !this.isBurrower() && this.horizontalCollision && this.hunt.isClimbing() || super.onClimbable();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
            this.hunt.hurtBy(attacker.position());
        }
        return hurt;
    }

    public void face(float yaw) {
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    public Vec3 forwardFlat() {
        return Vec3.directionFromRotation(0.0F, this.getYRot());
    }

    private boolean isBurrower() {
        return !this.act().isAbove();
    }

    @Override
    public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> update) {
        if (this.level() instanceof ServerLevel server) {
            update.accept(this.ear, server);
        }
    }

    @Override
    protected boolean isImmobile() {
        return this.isBurrower() || super.isImmobile();
    }

    @Override
    public void travel(Vec3 input) {
        if (!this.isBurrower()) {
            super.travel(input);
        }
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!this.isBurrower()) {
            super.knockback(strength, x, z);
        }
    }

    @Override
    public boolean isPushable() {
        return !this.isBurrower() && super.isPushable();
    }

    @Override
    protected void pushEntities() {
        if (!this.isBurrower()) {
            super.pushEntities();
        }
    }

    @Override
    public boolean isPickable() {
        return !this.act().leavesItsSpot() && super.isPickable();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return this.act() == WormAct.BURIED && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getGrowthStage() == GrowthStage.LARGE ? this.getBoundingBox().inflate(11.0D) : super.getBoundingBoxForCulling();
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide) {
            this.hunt.hideParts();
        }
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        this.hunt.hideParts();
        super.die(source);
    }

    public GrowthStage getGrowthStage() {
        return GrowthStage.byId(this.entityData.get(GROWTH_STAGE));
    }

    public void setGrowthStage(GrowthStage stage) {
        if (this.entityData.get(GROWTH_STAGE) == stage.id) {
            return;
        }
        this.entityData.set(GROWTH_STAGE, stage.id);
        this.refreshDimensions();
        this.applyStageAttributes();
    }

    private void applyStageAttributes() {
        GrowthStage stage = this.getGrowthStage();
        if (this.getAttribute(Attributes.MAX_HEALTH) != null) this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(stage.health);
        if (this.getAttribute(Attributes.MOVEMENT_SPEED) != null) this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(stage.speed);
        if (this.getAttribute(Attributes.ATTACK_DAMAGE) != null) this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(stage.damage);
        if (this.getAttribute(Attributes.FOLLOW_RANGE) != null) this.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(stage.followRange);
        if (this.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null) this.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(stage.knockbackResistance);
        this.xpReward = stage.xp;
        if (!this.level().isClientSide) this.setHealth(Math.min(this.getHealth(), (float) stage.health));
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        if (!this.isLarge()) {
            EntityDimensions mine = this.getGrowthStage().dimensions;
            return (this.act() == WormAct.BURIED ? EntityDimensions.scalable(mine.width, 0.3F) : mine).scale(this.getScale());
        }
        EntityDimensions dimensions = switch (this.act()) {
            case SURFACE, RUN -> EntityDimensions.scalable(1.35F, 1.2F);
            case BURIED, GAPE -> EntityDimensions.scalable(1.35F, 0.6F);
            default -> EntityDimensions.scalable(1.35F, 1.2F);
        };
        return dimensions.scale(this.getScale());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (GROWTH_STAGE.equals(key)) this.refreshDimensions();
        if (ACT.equals(key)) {
            this.actTicks = 0;
            this.noPhysics = this.isBurrower();
            this.refreshDimensions();
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnReason, SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnReason, spawnData, dataTag);
        if (spawnReason == MobSpawnType.NATURAL || spawnReason == MobSpawnType.CHUNK_GENERATION || spawnReason == MobSpawnType.SPAWN_EGG) {
            float roll = this.random.nextFloat();
            this.setGrowthStage(roll < 0.4F ? GrowthStage.SMALL : roll < 0.6F ? GrowthStage.MEDIUM : GrowthStage.LARGE);
        }
        return result;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("GrowthStage", this.getGrowthStage().id);
        tag.putInt("Meals", this.hunt.meal().eaten());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(GROWTH_STAGE, tag.contains("GrowthStage") ? tag.getInt("GrowthStage") : GrowthStage.LARGE.id);
        this.hunt.meal().setEaten(tag.getInt("Meals"));
        this.refreshDimensions();
        this.applyStageAttributes();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05D, false));
        this.goalSelector.addGoal(3, new RandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 0, this::mainAnimController));
    }

    private PlayState mainAnimController(AnimationState<WormEntity> state) {
        state.getController().transitionLength(this.act() == WormAct.SURFACE ? 3 : this.act().blend);
        state.getController().setAnimationSpeed(this.playback());
        RawAnimation acting = ACT_ANIMS.get(this.act());
        if (acting != null) {
            return state.setAndContinue(acting);
        }
        if (this.act() == WormAct.SURFACE && this.entityData.get(ANIMATION_STATE) == ANIM_INGROUND) {
            return state.setAndContinue(this.isLarge() ? INGROUND_ANIM : IDLE_ANIM);
        }
        return state.setAndContinue(CRAWL_ANIM);
    }

    private double playback() {
        if (this.act() == WormAct.RUN) {
            return RUN_PLAYBACK;
        }
        return this.act() == WormAct.SURFACE && this.entityData.get(ANIMATION_STATE) == ANIM_RUSH ? RUSH_PLAYBACK : 1.0D;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity) {
            this.playSound(AntarchySoundEvents.MOLEWORM_ATTACK.get(), 0.45F, 1.15F + this.random.nextFloat() * 0.2F);
        }
        return hurt;
    }

    @Override
    public void tick() {
        this.noPhysics = this.isBurrower();
        super.tick();
        this.actTicks++;
        if (this.isBurrower()) {
            this.setDeltaMovement(Vec3.ZERO);
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();
        }
        if (this.level().isClientSide) {
            this.clods.tick();
            this.crawl.tick();
            return;
        }
        if (this.isAlive()) {
            this.hunt.tick();
        }
        this.tickMucusTrail();
        this.updateAnimationState();
    }

    public void laySlime() {
        if (this.onGround()) {
            Vec3 back = this.position().subtract(this.forwardFlat().scale(0.8D));
            this.placeFloorMucus(BlockPos.containing(back.x, this.getBoundingBox().minY + 0.01D, back.z));
        }
    }

    private void tickMucusTrail() {
        if (this.getGrowthStage() == GrowthStage.SMALL || this.act() != WormAct.SURFACE) {
            return;
        }
        if (this.mucusTrailCooldown > 0) {
            this.mucusTrailCooldown--;
        }

        Vec3 velocity = this.getDeltaMovement();
        if (this.mucusTrailCooldown > 0
                || !this.isAlive()
                || !this.onGround()
                || this.isInWaterOrBubble()
                || this.isPassenger()
                || velocity.horizontalDistanceSqr() < 0.0025D) {
            return;
        }

        Vec3 currentPosition = this.position();
        if (this.lastMucusTrailPosition != null
                && this.lastMucusTrailPosition.distanceToSqr(currentPosition) < MUCUS_TRAIL_MIN_DISTANCE_SQR) {
            return;
        }

        this.lastMucusTrailPosition = currentPosition;
        this.mucusTrailCooldown = MUCUS_TRAIL_INTERVAL;

        Vec3 horizontalDirection = new Vec3(velocity.x, 0.0D, velocity.z).normalize();
        BlockPos trailPos = BlockPos.containing(
                this.getX() - horizontalDirection.x * 0.45D,
                this.getBoundingBox().minY + 0.01D,
                this.getZ() - horizontalDirection.z * 0.45D
        );
        boolean placed = this.placeFloorMucus(trailPos);

        if (placed && this.random.nextFloat() < 0.35F) {
            Vec3 side = new Vec3(-horizontalDirection.z, 0.0D, horizontalDirection.x);
            double sideOffset = this.random.nextBoolean() ? 0.55D : -0.55D;
            this.placeFloorMucus(BlockPos.containing(
                    trailPos.getX() + 0.5D + side.x * sideOffset,
                    trailPos.getY(),
                    trailPos.getZ() + 0.5D + side.z * sideOffset
            ));
        }

    }

    private boolean placeFloorMucus(BlockPos pos) {
        if (!this.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return false;
        }
        if (cachedMucusBlock == null) {
            cachedMucusBlock = BuiltInRegistries.BLOCK.getOptional(MUCUS_ID).orElse(null);
        }
        if (!(cachedMucusBlock instanceof MultifaceBlock mucusBlock)) {
            return false;
        }

        BlockState existing = this.level().getBlockState(pos);
        var floorFace = MultifaceBlock.getFaceProperty(Direction.DOWN);
        if (existing.is(mucusBlock)) {
            if (existing.getValue(floorFace)) {
                return true;
            }
            BlockState merged = existing.setValue(floorFace, true);
            if (merged.canSurvive(this.level(), pos)) {
                this.level().setBlock(pos, merged, Block.UPDATE_ALL);
                return true;
            }
            return false;
        }

        if (!existing.isAir()) {
            return false;
        }

        BlockPos supportPos = pos.below();
        BlockState support = this.level().getBlockState(supportPos);
        if (!support.isFaceSturdy(this.level(), supportPos, Direction.UP)) {
            return false;
        }

        BlockState mucusState = mucusBlock.defaultBlockState().setValue(floorFace, true);
        if (!mucusState.canSurvive(this.level(), pos)) {
            return false;
        }

        this.level().setBlock(pos, mucusState, Block.UPDATE_ALL);
        return true;
    }

    private void updateAnimationState() {
        if (this.isLarge()) {
            this.entityData.set(ANIMATION_STATE, ANIM_CRAWL);
            return;
        }
        if (this.hunt.isScared()) {
            this.entityData.set(ANIMATION_STATE, ANIM_RUSH);
            return;
        }
        Vec3 velocity = this.getDeltaMovement();
        if (this.getTarget() != null || this.hunt.meal().isBusy() || velocity.horizontalDistanceSqr() > 1.0E-4D || this.walkAnimation.speed() > 0.03F) {
            this.entityData.set(ANIMATION_STATE, ANIM_CRAWL);
            return;
        }
        this.entityData.set(ANIMATION_STATE, ANIM_INGROUND);
    }

    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.EVENTS;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.MOLEWORM_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AntarchySoundEvents.MOLEWORM_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.MOLEWORM_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(AntarchySoundEvents.MOLEWORM_DIG.get(), 0.15F, 0.9F + this.random.nextFloat() * 0.2F);
    }
}
