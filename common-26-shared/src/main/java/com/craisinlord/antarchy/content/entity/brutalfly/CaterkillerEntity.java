package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossGeometry;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class CaterkillerEntity extends Monster implements GeoEntity, GlimmerEcho {
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(CaterkillerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SPINNING = SynchedEntityData.defineId(CaterkillerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SPIT = RawAnimation.begin().thenPlay("silk_shoot");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
    private static final double IMPACT_UP = 0.1D;

    public static final int SKINS = 3;
    private static final int HITS = 3;
    private static final int DEATH_TICKS = 30;
    private static final double MOUTH_AHEAD = 0.65D;
    private static final double MOUTH_UP = 0.4D;
    private static final double SILK_SPEED = 24.0D;
    private static final double SILK_REACH = 8.8D;
    private static final double SILK_RADIUS = 0.8D;
    private static final int SILK_SLOW_TICKS = 60;
    private static final float SILK_DAMAGE = 3.0F;
    private static final int SILK_SLOW_LEVEL = 3;
    private static final int AIM_TICKS = 5;
    private static final int HEAD_TURN = 8;
    private static final int FIRE_TICKS = 15;
    private static final int SPIT_REST = 40;
    private static final int SPIT_REST_SPREAD = 30;
    private static final double SPIT_RANGE = 10.0D;
    private static final double KEEP_AWAY = 6.5D;
    private static final double FAN_SIDE = 4.2D;
    private static final double NEST_RANGE = 12.0D;
    private static final double NEST_CHASE = 16.0D;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int hits;
    private boolean spinner;
    private double side;
    private boolean glimmerEcho;
    @Nullable
    private UUID glimmerEchoOwner;
    @Nullable
    private BlockPos nest;
    @Nullable
    private Vec3 spinAt;

    public CaterkillerEntity(EntityType<? extends CaterkillerEntity> type, Level level) {
        super(type, level);
        this.xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ATTACK_DAMAGE, 0.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, 0);
        builder.define(SPINNING, false);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                        @Nullable SpawnGroupData data) {
        this.entityData.set(SKIN, this.random.nextInt(SKINS));
        this.side = (this.random.nextInt(3) - 1) * FAN_SIDE;
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new Spit(this));
        this.goalSelector.addGoal(2, new FanOut(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, CaterkillerEntity.class, BrutalflyEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (target, level) -> this.inReach(target)));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<CaterkillerEntity>("main", 3, state -> {
            if (this.isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            return state.setAndContinue(state.isMoving() ? WALK : IDLE);
        }).triggerableAnim("spit", SPIT));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public int skin() {
        return Math.clamp(this.entityData.get(SKIN), 0, SKINS - 1);
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.glimmerEcho;
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.glimmerEcho = glimmerEcho;
    }

    @Override
    public void setGlimmerEchoOwner(@Nullable UUID owner) {
        this.glimmerEchoOwner = owner;
    }

    public void setSide(double side) {
        this.side = side;
    }

    public void setNest(BlockPos nest) {
        this.nest = nest.immutable();
        this.setHomeTo(nest, (int) NEST_RANGE);
        this.setPersistenceRequired();
    }

    void spin(Vec3 cocoon) {
        this.spinAt = cocoon;
        this.spinner = true;
        this.entityData.set(SPINNING, true);
        this.getNavigation().stop();
        this.setTarget(null);
    }

    void unspin() {
        this.spinAt = null;
        this.entityData.set(SPINNING, false);
    }

    boolean wasSpinner() {
        return this.spinner;
    }

    public boolean spinning() {
        return this.entityData.get(SPINNING);
    }

    void spit(Vec3 to) {
        this.getLookControl().setLookAt(to.x, to.y, to.z);
        this.triggerAnim("main", "spit");
        this.playSound(AntarchySoundEvents.CATERKILLER_SPIT.get(), 1.2F, 1.4F);
        if (this.level() instanceof ServerLevel level) {
            Vec3 mouth = this.mouth();
            BrutalflyVfx.aim(level, BrutalflyVfx.SILK_LAUNCH, mouth, to);
            BrutalflyVfx.aim(level, BrutalflyVfx.SILK_TRAIL, mouth, to);
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return HEAD_TURN;
    }

    Vec3 mouth() {
        return BossGeometry.off(this.position(), Math.toRadians(-this.yHeadRot), MOUTH_AHEAD).add(0.0D, MOUTH_UP, 0.0D);
    }

    private boolean inReach(LivingEntity target) {
        return this.nest == null || target.distanceToSqr(Vec3.atCenterOf(this.nest)) < NEST_CHASE * NEST_CHASE;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.glimmerEcho && GlimmerEchoes.tickOwnedSummon(this, this.glimmerEchoOwner)) {
            return;
        }
        if (!this.level().isClientSide() && this.getTarget() != null && !this.inReach(this.getTarget())) {
            this.setTarget(null);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.spinAt != null) {
            this.getNavigation().stop();
            this.getLookControl().setLookAt(this.spinAt.x, this.spinAt.y, this.spinAt.z);
        }
    }

    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float amount) {
        super.actuallyHurt(level, source, amount);
        if (!this.isDeadOrDying() && amount > 0.0F && source.getEntity() != null && ++this.hits >= HITS) {
            this.setHealth(0.0F);
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= DEATH_TICKS && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.CATERKILLER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AntarchySoundEvents.CATERKILLER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AntarchySoundEvents.CATERKILLER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(AntarchySoundEvents.CATERKILLER_STEP.get(), 0.15F, 1.0F);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        CompoundTag tag = new CompoundTag();
        tag.putInt("Skin", this.skin());
        tag.putInt("Hits", this.hits);
        tag.putBoolean("Spinner", this.spinner);
        tag.putDouble("Side", this.side);
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.glimmerEcho);
        if (this.glimmerEchoOwner != null) {
            tag.store("GlimmerEchoOwner", UUIDUtil.CODEC, this.glimmerEchoOwner);
        }
        if (this.nest != null) {
            tag.putInt("NestX", this.nest.getX());
            tag.putInt("NestY", this.nest.getY());
            tag.putInt("NestZ", this.nest.getZ());
        }
        output.store("CaterkillerData", CompoundTag.CODEC, tag);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        CompoundTag tag = input.read("CaterkillerData", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        this.entityData.set(SKIN, Math.clamp(tag.getInt("Skin").orElse(0), 0, SKINS - 1));
        this.hits = Math.clamp(tag.getInt("Hits").orElse(0), 0, HITS - 1);
        this.spinner = tag.getBoolean("Spinner").orElse(false);
        this.side = tag.getDouble("Side").orElse(0.0D);
        this.glimmerEcho = tag.getBoolean(GlimmerEchoes.SAVE_KEY).orElse(false);
        this.glimmerEchoOwner = tag.read("GlimmerEchoOwner", UUIDUtil.CODEC).orElse(null);
        if (tag.contains("NestX")) {
            this.setNest(new BlockPos(tag.getInt("NestX").orElse(0), tag.getInt("NestY").orElse(0), tag.getInt("NestZ").orElse(0)));
        }
    }

    private static final class FanOut extends Goal {
        private static final int REPATH_TICKS = 10;

        private final CaterkillerEntity caterkiller;
        private int repathIn;

        FanOut(CaterkillerEntity caterkiller) {
            this.caterkiller = caterkiller;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.caterkiller.getTarget();
            return !this.caterkiller.spinning() && target != null && target.isAlive()
                    && this.caterkiller.distanceTo(target) > KEEP_AWAY + 1.0D;
        }

        @Override
        public void tick() {
            LivingEntity target = this.caterkiller.getTarget();
            if (target == null) {
                return;
            }
            this.caterkiller.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (--this.repathIn > 0) {
                return;
            }
            this.repathIn = REPATH_TICKS;
            double toward = BossGeometry.angleTo(target.position(), this.caterkiller.position());
            Vec3 spot = BossGeometry.off(target.position(), toward, KEEP_AWAY, this.caterkiller.side);
            this.caterkiller.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0D);
        }

        @Override
        public void stop() {
            this.caterkiller.getNavigation().stop();
        }
    }

    private static final class Spit extends Goal {
        private final CaterkillerEntity caterkiller;
        private int age;
        private int restUntil;
        private int hitAt;
        private Vec3 spot = Vec3.ZERO;

        Spit(CaterkillerEntity caterkiller) {
            this.caterkiller = caterkiller;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.caterkiller.getTarget();
            return !this.caterkiller.spinning() && this.caterkiller.tickCount >= this.restUntil && target != null && target.isAlive()
                    && this.caterkiller.distanceTo(target) <= SPIT_RANGE && this.caterkiller.getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return !this.caterkiller.spinning() && this.age <= this.hitAt;
        }

        @Override
        public void start() {
            this.age = 0;
            LivingEntity target = this.caterkiller.getTarget();
            this.spot = target == null ? this.caterkiller.position() : target.position();
            this.hitAt = Integer.MAX_VALUE;
            this.caterkiller.getNavigation().stop();
            this.caterkiller.playSound(AntarchySoundEvents.CATERKILLER_AMBIENT.get(), 1.0F, 1.6F);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            this.age++;
            LivingEntity target = this.caterkiller.getTarget();
            if (this.age <= AIM_TICKS && target != null) {
                this.spot = target.position();
            }
            this.caterkiller.getLookControl().setLookAt(this.spot.x, this.spot.y, this.spot.z, 60.0F, 60.0F);
            if (this.age == FIRE_TICKS) {
                Vec3 mouth = this.caterkiller.mouth();
                Vec3 flat = new Vec3(this.spot.x - mouth.x, 0.0D, this.spot.z - mouth.z);
                double reach = Math.min(SILK_REACH, flat.length());
                if (flat.length() > SILK_REACH) {
                    this.spot = new Vec3(mouth.x, this.spot.y, mouth.z).add(flat.normalize().scale(SILK_REACH));
                }
                this.caterkiller.spit(this.spot);
                this.hitAt = FIRE_TICKS + Math.max(1, (int) Math.round(-Math.log(1.0D - reach / SILK_SPEED) * 20.0D));
            }
            if (this.age == this.hitAt) {
                this.land();
            }
        }

        private void land() {
            Level level = this.caterkiller.level();
            if (level instanceof ServerLevel server) {
                Vec3 hit = this.spot.add(0.0D, IMPACT_UP, 0.0D);
                BrutalflyVfx.aim(server, BrutalflyVfx.SILK_IMPACT, hit, this.caterkiller.mouth());
                BrutalflyVfx.aim(server, BrutalflyVfx.SILK_FIBERS, hit, this.caterkiller.mouth());
            }
            double reach = SILK_RADIUS + GroundMark.PLAYER_PADDING;
            AABB area = new AABB(this.spot, this.spot).inflate(reach, 1.5D, reach);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, this::sticksTo)) {
                double dx = victim.getX() - this.spot.x;
                double dz = victim.getZ() - this.spot.z;
                if (dx * dx + dz * dz <= reach * reach) {
                    if (level instanceof ServerLevel serverLevel) {
                        victim.hurtServer(serverLevel, this.caterkiller.damageSources().mobAttack(this.caterkiller), SILK_DAMAGE);
                    }
                    victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SILK_SLOW_TICKS, SILK_SLOW_LEVEL), this.caterkiller);
                }
            }
        }

        private boolean sticksTo(LivingEntity entity) {
            return entity instanceof Player player && !player.isCreative() && !player.isSpectator();
        }

        @Override
        public void stop() {
            if (this.hitAt != Integer.MAX_VALUE && this.age < this.hitAt) {
                this.land();
            }
            this.hitAt = Integer.MAX_VALUE;
            this.restUntil = this.caterkiller.tickCount + SPIT_REST + this.caterkiller.random.nextInt(SPIT_REST_SPREAD);
        }
    }
}
