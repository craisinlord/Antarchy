package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.entity.bug.SpitBugFight;
import com.craisinlord.antarchy.content.entity.bug.SpitBugState;
import com.craisinlord.anthology.gravity.GravityApi;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SpitBugEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(SpitBugEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final Map<SpitBugState, RawAnimation> CLIPS = new EnumMap<>(SpitBugState.class);

    static {
        for (SpitBugState state : SpitBugState.values()) {
            CLIPS.put(state, state.loops() ? RawAnimation.begin().thenLoop(state.clip()) : RawAnimation.begin().thenPlayAndHold(state.clip()));
        }
    }

    private static final double MAX_HEALTH = 50.0D;
    private static final double MOVEMENT_SPEED = 0.23D;
    private static final double ATTACK_DAMAGE = 5.0D;
    private static final double FOLLOW_RANGE = 24.0D;
    private static final float HEAVY_ARROW = 8.0F;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final SpitBugFight fight = new SpitBugFight(this);

    private int nextChaseRepathTick;
    private Vec3 lastChaseTargetPos;

    public SpitBugEntity(EntityType<? extends SpitBugEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED)
                .add(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(Attributes.FOLLOW_RANGE, FOLLOW_RANGE)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2D);
    }

    public static boolean canSpawn(EntityType<SpitBugEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == MobSpawnType.SPAWN_EGG || spawnReason == MobSpawnType.SPAWNER || spawnReason == MobSpawnType.TRIAL_SPAWNER || spawnReason == MobSpawnType.COMMAND) {
            return true;
        }
        return level.getDifficulty() != Difficulty.PEACEFUL
                && level.isEmptyBlock(pos)
                && (level.isEmptyBlock(pos.above()) || level.isEmptyBlock(pos.below()))
                && Monster.checkMonsterSpawnRules(entityType, level, spawnReason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, SpitBugState.NONE.ordinal());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FightGoal());
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, SpringbugEntity.class, SpitBugEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 2, this::mainAnimController));
    }

    private PlayState mainAnimController(AnimationState<SpitBugEntity> state) {
        SpitBugState now = this.state();
        return state.setAndContinue(now == SpitBugState.NONE && state.isMoving() && !this.isPassenger() ? WALK_ANIM : CLIPS.get(now));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.state() == SpitBugState.NONE && !this.isPassenger()) {
            CavarynBurrowingMobBehavior.moveOutOfBlocks(this);
        }
        if (this.isAlive() && !this.isNoAi()) {
            this.fight.tick();
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        SpitBugState now = this.state();
        if ((now == SpitBugState.SLIDE || now == SpitBugState.RECOIL) && !this.isDeadOrDying()) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        super.travel(now == SpitBugState.NONE ? travelVector : Vec3.ZERO);
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && this.isAlive() && !this.level().isClientSide) {
            boolean arrow = source.is(DamageTypeTags.IS_PROJECTILE);
            this.fight.hit(arrow && amount >= HEAVY_ARROW, source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker);
        }
        return hurt;
    }

    public boolean strike(LivingEntity target, float damage) {
        return this.level() instanceof ServerLevel serverLevel && target.hurt(AntarchyDamageSources.spitBugDisrespect(serverLevel, this, this), damage);
    }

    public float baseDamage() {
        return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.SPIT_BUG_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return AntarchySoundEvents.SPIT_BUG_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.SPIT_BUG_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState blockState) {
        this.playSound(SoundEvents.SPIDER_STEP, 0.18F, 0.95F);
    }

    public SpitBugFight fight() {
        return this.fight;
    }

    public SpitBugState state() {
        return SpitBugState.byId(this.entityData.get(STATE));
    }

    public void setState(SpitBugState state) {
        this.entityData.set(STATE, state.ordinal());
    }

    public int up() {
        return GravityApi.isGravityInverted(this) ? -1 : 1;
    }

    public void impulse() {
        this.hasImpulse = true;
    }

    @SuppressWarnings("unchecked")
    public SpitBugProjectileEntity newGoo() {
        EntityType<SpitBugProjectileEntity> type = (EntityType<SpitBugProjectileEntity>) BuiltInRegistries.ENTITY_TYPE.get(Antarchy.id("spit_bug_projectile"));
        return new SpitBugProjectileEntity(type, this, this.level());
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

    private final class FightGoal extends Goal {
        private FightGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return SpitBugEntity.this.fight.busy() && !SpitBugEntity.this.isInWater();
        }
    }
}
