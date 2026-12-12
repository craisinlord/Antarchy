package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class QueenTearEntity extends Entity implements GeoEntity, GlimmerEcho {
    public static final int SHUT_TICKS = 6;
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GROW_TO = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> GROW_FROM = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> GROW_UNTIL = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> GLOW_FROM = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> GLOW_UNTIL = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> GOLD_FROM = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> GOLD_UNTIL = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> OPENED = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> SHUT = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> UPSIDE_DOWN = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(QueenTearEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation OPENING = RawAnimation.begin().thenPlay("opening").thenLoop("idle2");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle2");
    private static final RawAnimation CLOSING = RawAnimation.begin().thenPlayAndHold("closing");
    private static final Size[] SIZES = Size.values();
    private static final int OPEN_TICKS = 4;
    private static final int OPENING_CLIP_TICKS = 20;
    private static final int MAX_LIFE_TICKS = 20 * 60 * 5;
    private static final double HALF_EXTENT = 2.5D;
    private static final long NEVER = Long.MIN_VALUE;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int life = MAX_LIFE_TICKS;
    private long growSoundAt = NEVER;

    public QueenTearEntity(EntityType<? extends QueenTearEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    public static QueenTearEntity open(ServerLevel level, Vec3 center, double facing, Size size, int lifeTicks) {
        QueenTearEntity tear = new QueenTearEntity(AntarchyObjects.QUEEN_TEAR.get(), level);
        tear.setPos(center.x, center.y, center.z);
        tear.life = Mth.clamp(lifeTicks, 1, MAX_LIFE_TICKS);
        tear.entityData.set(SIZE, size.ordinal());
        tear.entityData.set(GROW_TO, size.ordinal());
        tear.entityData.set(OPENED, level.getGameTime());
        tear.entityData.set(FACING, (float) facing);
        level.addFreshEntity(tear);
        tear.sound(AntarchySoundEvents.DIMENSIONAL_TEAR_OPEN.get(), 1.0F);
        return tear;
    }

    public void grow(Size to, long from, long until) {
        this.entityData.set(SIZE, this.size(BossClock.now(this.level())).ordinal());
        this.entityData.set(GROW_TO, to.ordinal());
        this.entityData.set(GROW_FROM, from);
        this.entityData.set(GROW_UNTIL, until);
        this.growSoundAt = Math.max(from, this.level().getGameTime());
    }

    public void glow(long from, long until) {
        this.entityData.set(GLOW_FROM, from);
        this.entityData.set(GLOW_UNTIL, until);
    }

    public void gold(long from, long until) {
        this.entityData.set(GOLD_FROM, from);
        this.entityData.set(GOLD_UNTIL, until);
    }

    public void shut() {
        if (this.entityData.get(SHUT) != NEVER || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.entityData.set(SHUT, level.getGameTime());
        this.sound(AntarchySoundEvents.DIMENSIONAL_TEAR_CLOSE.get(), 1.0F);
    }

    public void setUpsideDown(boolean upsideDown) {
        this.entityData.set(UPSIDE_DOWN, upsideDown);
    }

    public boolean upsideDown() {
        return this.entityData.get(UPSIDE_DOWN);
    }

    public Vec3 center() {
        return this.position();
    }

    public double facing() {
        return this.entityData.get(FACING);
    }

    public boolean shutting() {
        return this.entityData.get(SHUT) != NEVER;
    }

    private Size size(double time) {
        return time >= this.entityData.get(GROW_FROM) ? SIZES[this.entityData.get(GROW_TO)] : SIZES[this.entityData.get(SIZE)];
    }

    public float scale(double time) {
        float from = SIZES[this.entityData.get(SIZE)].scale();
        float to = SIZES[this.entityData.get(GROW_TO)].scale();
        float scale = from + (to - from) * window(time, this.entityData.get(GROW_FROM), this.entityData.get(GROW_UNTIL));
        scale *= Mth.clamp((float) (time - this.entityData.get(OPENED)) / OPEN_TICKS, 0.0F, 1.0F);
        long shut = this.entityData.get(SHUT);
        if (shut != NEVER) {
            scale *= Mth.clamp(1.0F - (float) (time - shut) / SHUT_TICKS, 0.0F, 1.0F);
        }
        return scale;
    }

    public boolean growing(double time) {
        return time >= this.entityData.get(GROW_FROM) && time < this.entityData.get(GROW_UNTIL);
    }

    public boolean glowing(double time) {
        return time >= this.entityData.get(GLOW_FROM) && time < this.entityData.get(GLOW_UNTIL);
    }

    public boolean golden(double time) {
        return time >= this.entityData.get(GOLD_FROM) && time < this.entityData.get(GOLD_UNTIL);
    }

    private static float window(double time, long from, long until) {
        if (time <= from) {
            return 0.0F;
        }
        if (time >= until || until <= from) {
            return 1.0F;
        }
        float fraction = (float) ((time - from) / (until - from));
        return fraction * fraction * (3.0F - 2.0F * fraction);
    }

    private void sound(SoundEvent sound, float pitch) {
        float volume = SIZES[this.entityData.get(GROW_TO)] == Size.DOOR ? 3.0F : 1.5F;
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    @Override
    public void tick() {
        long now = BossClock.now(this.level());
        if (this.level().isClientSide) {
            this.glints(now);
            return;
        }
        long shut = this.entityData.get(SHUT);
        if (shut != NEVER && now - shut >= SHUT_TICKS) {
            this.discard();
            return;
        }
        if (this.growSoundAt != NEVER && now >= this.growSoundAt) {
            this.growSoundAt = NEVER;
            this.sound(AntarchySoundEvents.DIMENSIONAL_TEAR_OPEN.get(), 0.75F);
        }
        if (now - this.entityData.get(OPENED) >= this.life) {
            this.shut();
        }
    }

    private void glints(long now) {
        boolean growing = this.growing(now);
        if (!growing && !this.glowing(now)) {
            return;
        }
        ParticleOptions particle = GlimmerEchoes.particle(this, growing ? AntarchyObjects.TEMPORAL_GLINT_FAST.get() : ParticleTypes.END_ROD);
        double extent = HALF_EXTENT * this.scale(now);
        double sideX = Math.cos(this.facing());
        double sideZ = -Math.sin(this.facing());
        int count = growing ? 6 : 3;
        for (int i = 0; i < count; i++) {
            double angle = this.random.nextDouble() * Mth.TWO_PI;
            double reach = extent * (0.4D + this.random.nextDouble() * 0.7D);
            double across = Math.cos(angle) * reach * 0.6D;
            double up = Math.sin(angle) * reach;
            this.level().addParticle(particle, this.getX() + sideX * across, this.getY() + up, this.getZ() + sideZ * across,
                    Math.sin(this.facing()) * 0.05D, 0.0D, Math.cos(this.facing()) * 0.05D);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER, glimmerEcho);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, Size.NORMAL.ordinal());
        builder.define(GROW_TO, Size.NORMAL.ordinal());
        builder.define(GROW_FROM, Long.MAX_VALUE);
        builder.define(GROW_UNTIL, Long.MAX_VALUE);
        builder.define(GLOW_FROM, NEVER);
        builder.define(GLOW_UNTIL, NEVER);
        builder.define(GOLD_FROM, NEVER);
        builder.define(GOLD_UNTIL, NEVER);
        builder.define(OPENED, 0L);
        builder.define(SHUT, NEVER);
        builder.define(FACING, 0.0F);
        builder.define(UPSIDE_DOWN, false);
        builder.define(GLIMMER, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "tear", 0, this::animate));
    }

    private PlayState animate(AnimationState<QueenTearEntity> state) {
        if (this.shutting()) {
            return state.setAndContinue(CLOSING);
        }
        boolean young = BossClock.now(this.level()) - this.entityData.get(OPENED) < OPENING_CLIP_TICKS;
        return state.setAndContinue(young || state.isCurrentAnimation(OPENING) ? OPENING : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public enum Size {
        SMALL(0.5F),
        NORMAL(1.0F),
        DOOR(3.0F);

        private final float scale;

        Size(float scale) {
            this.scale = scale;
        }

        public float scale() {
            return this.scale;
        }
    }
}
