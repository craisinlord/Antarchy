package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.bug.BugTurn;
import com.craisinlord.antarchy.content.entity.bug.SpringbugFight;
import com.craisinlord.antarchy.content.entity.bug.SpringbugState;
import com.craisinlord.anthology.gravity.GravityApi;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SpringbugEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Boolean> CAMOUFLAGED =
            SynchedEntityData.defineId(SpringbugEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(SpringbugEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SURFACE =
            SynchedEntityData.defineId(SpringbugEntity.class, EntityDataSerializers.INT);

    private static final double DEFAULT_MOVEMENT_SPEED = 0.25D;
    private static final double DEFAULT_FOLLOW_RANGE = 24.0D;
    private static final float WIDTH = 3.0F;
    private static final double FULL_STRENGTH = 0.9D;
    private static final double HOLD_AHEAD = 1.25D;
    private static final double HOLD_PREY_DROP = 1.3D;
    private static final double HOLD_BUDDY_DROP = 2.7D;
    private static final int PREY_LIFT_TICKS = 4;
    private static final int BUDDY_LIFT_TICKS = 16;
    private static final int CLEAR_STEPS = 5;

    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation TUCK_ANIM = RawAnimation.begin().thenLoop("tuck");
    private static final Map<SpringbugState, RawAnimation> CLIPS = new EnumMap<>(SpringbugState.class);

    static {
        for (SpringbugState state : SpringbugState.values()) {
            CLIPS.put(state, state.loops() ? RawAnimation.begin().thenLoop(state.clip()) : RawAnimation.begin().thenPlayAndHold(state.clip()));
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final SpringbugFight fight = new SpringbugFight(this);
    private final BugTurn turn = new BugTurn();

    private float visualAlpha = 1.0F;
    private float previousVisualAlpha = 1.0F;
    private int heldTicks;
    @Nullable
    private Vec3 heldFrom;
    private int nextChaseRepathTick;
    @Nullable
    private Vec3 lastChaseTargetPos;

    public SpringbugEntity(EntityType<? extends SpringbugEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.springbugHealth())
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.springbugPounceDamage())
                .add(Attributes.MOVEMENT_SPEED, DEFAULT_MOVEMENT_SPEED)
                .add(Attributes.FOLLOW_RANGE, DEFAULT_FOLLOW_RANGE);
    }

    public static boolean canSpawn(EntityType<SpringbugEntity> entityType, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE || spawnReason == EntitySpawnReason.SPAWNER || spawnReason == EntitySpawnReason.TRIAL_SPAWNER || spawnReason == EntitySpawnReason.COMMAND) {
            return true;
        }
        return level.getDifficulty() != Difficulty.PEACEFUL
                && Monster.checkMonsterSpawnRules(entityType, level, spawnReason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CAMOUFLAGED, false);
        builder.define(STATE, SpringbugState.GROUND.ordinal());
        builder.define(SURFACE, Direction.DOWN.get3DDataValue());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return EntityDimensions.scalable(WIDTH, this.state().height());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FightGoal());
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, SpringbugEntity.class, SpitBugEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<SpringbugEntity>("main_controller", 3, this::mainAnimController));
    }

    private PlayState mainAnimController(AnimationTest<SpringbugEntity> state) {
        SpringbugState now = this.state();
        if (now == SpringbugState.GROUND && state.isMoving()) {
            return state.setAndContinue(WALK_ANIM);
        }
        if (now == SpringbugState.AIR && this.turn.turning()) {
            return state.setAndContinue(TUCK_ANIM);
        }
        return state.setAndContinue(CLIPS.get(now));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        this.setNoGravity(false);
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnGroupData) {
        AttributeInstance maxHealthAttribute = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealthAttribute != null) {
            maxHealthAttribute.setBaseValue(AntarchySettings.springbugHealth());
        }
        this.setHealth((float) AntarchySettings.springbugHealth());
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnGroupData);
    }

    @Override
    public void tick() {
        this.previousVisualAlpha = this.visualAlpha;
        this.visualAlpha += (this.getTargetVisualAlpha() - this.visualAlpha) * 0.25F;
        this.heldTicks = this.isVehicle() ? this.heldTicks + 1 : 0;
        if (!this.isVehicle()) {
            this.heldFrom = null;
        }

        super.tick();

        if (this.level().isClientSide()) {
            this.turn.tick(this.surface(), this.yBodyRot);
            return;
        }
        if (this.state() == SpringbugState.GROUND && !this.level().noCollision(this, this.getBoundingBox().setMaxY(this.getY() + SpringbugState.BACK.height()))) {
            CavarynBurrowingMobBehavior.moveOutOfBlocks(this);
        }
        if (this.isAlive() && !this.isNoAi()) {
            this.fight.tick();
        }
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.offTheFloor()) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        super.travel(this.state() == SpringbugState.GROUND ? travelVector : Vec3.ZERO);
    }

    private boolean offTheFloor() {
        return switch (this.state()) {
            case AIR, PERCH, CRAWL, GRAB, HOLD, CARRY -> !this.isDeadOrDying();
            case COIL -> this.surface() != Direction.DOWN && !this.isDeadOrDying();
            default -> false;
        };
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && this.isAlive()) {
            Entity attacker = source.getEntity();
            boolean melee = attacker instanceof LivingEntity && source.getDirectEntity() == attacker;
            this.fight.hit(attacker, source.is(DamageTypeTags.IS_PROJECTILE), melee, melee && isFullStrength((LivingEntity) attacker, amount));
        }
        return hurt;
    }

    private static boolean isFullStrength(LivingEntity attacker, float amount) {
        return attacker.getAttribute(Attributes.ATTACK_DAMAGE) == null || amount >= attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) * FULL_STRENGTH;
    }

    @Override
    public void die(DamageSource source) {
        this.letGo();
        super.die(source);
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    public boolean strike(LivingEntity target, float damage) {
        return this.level() instanceof ServerLevel serverLevel && target.hurtServer(serverLevel, AntarchyDamageSources.springbugJump(serverLevel, this), damage);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.SPRINGBUG_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AntarchySoundEvents.SPRINGBUG_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.SPRINGBUG_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState blockState) {
        this.playSound(SoundEvents.SPIDER_STEP, 0.12F, 1.1F);
    }

    public SpringbugFight fight() {
        return this.fight;
    }

    public SpringbugState state() {
        return SpringbugState.byId(this.entityData.get(STATE));
    }

    public void setState(SpringbugState state) {
        this.entityData.set(STATE, state.ordinal());
        this.setDeltaMovement(Vec3.ZERO);
        this.impulse();
    }

    public Direction surface() {
        return Direction.from3DDataValue(this.entityData.get(SURFACE));
    }

    public void setSurface(Direction surface) {
        this.entityData.set(SURFACE, surface.get3DDataValue());
    }

    public BugTurn turn() {
        return this.turn;
    }

    public int up() {
        return GravityApi.isGravityInverted(this) ? -1 : 1;
    }

    public void impulse() {
        this.needsSync = true;
    }

    public boolean isCamouflaged() {
        return this.entityData.get(CAMOUFLAGED);
    }

    public void setCamouflaged(boolean value) {
        this.entityData.set(CAMOUFLAGED, value);
    }

    public float getVisualAlpha(float partialTick) {
        return Mth.lerp(partialTick, this.previousVisualAlpha, this.visualAlpha);
    }

    private float getTargetVisualAlpha() {
        return this.isCamouflaged() ? (float) AntarchySettings.springbugCamouflageAlpha() : 1.0F;
    }

    public void chase(LivingEntity target, double speed) {
        if (this.tickCount < this.nextChaseRepathTick
                && this.lastChaseTargetPos != null
                && target.distanceToSqr(this.lastChaseTargetPos) <= 1.0D) {
            return;
        }
        this.lastChaseTargetPos = target.position();
        this.nextChaseRepathTick = this.tickCount + (this.getNavigation().moveTo(target, speed) ? 4 : 10);
    }

    public int heldTicks() {
        return this.heldTicks;
    }

    public boolean take(LivingEntity held) {
        if (held.isRemoved() || this.isVehicle()) {
            return false;
        }
        held.stopRiding();
        held.ejectPassengers();
        this.heldFrom = null;
        this.heldTicks = 0;
        return held.startRiding(this, true, true);
    }

    public void letGo() {
        for (Entity held : List.copyOf(this.getPassengers())) {
            held.stopRiding();
            held.fallDistance = 0.0F;
        }
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        if (this.heldFrom == null) {
            this.heldFrom = passenger.position().subtract(this.position());
        }
        boolean buddy = passenger instanceof SpitBugEntity;
        double drop = buddy ? HOLD_BUDDY_DROP : HOLD_PREY_DROP;
        double angle = Math.toRadians(this.yBodyRot);
        Vec3 claws = new Vec3(-Math.sin(angle) * HOLD_AHEAD, this.up() > 0 ? -drop : this.getBbHeight() + drop - passenger.getBbHeight(), Math.cos(angle) * HOLD_AHEAD);
        double lifted = Math.min(1.0D, this.heldTicks / (double) (buddy ? BUDDY_LIFT_TICKS : PREY_LIFT_TICKS));
        Vec3 wanted = this.position().add(this.heldFrom.lerp(claws, lifted));
        Vec3 at = wanted;
        for (int step = 1; step <= CLEAR_STEPS && !this.fits(passenger, at); step++) {
            at = wanted.lerp(this.position(), step / (double) CLEAR_STEPS);
        }
        move.accept(passenger, at.x, at.y, at.z);
    }

    private boolean fits(Entity passenger, Vec3 at) {
        return this.level().noCollision(passenger, passenger.getDimensions(passenger.getPose()).makeBoundingBox(at).deflate(0.02D));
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

    private final class FightGoal extends Goal {
        private FightGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return SpringbugEntity.this.fight.busy() && !SpringbugEntity.this.isInWater();
        }
    }
}
