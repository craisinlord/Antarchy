package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class QueenFireballEntity extends Entity implements GeoEntity, GlimmerEcho {
    public static final double HALF_HEIGHT = 0.5D;
    private static final EntityDataAccessor<CompoundTag> PATH = SynchedEntityData.defineId(QueenFireballEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(QueenFireballEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> FLICKER_FROM = SynchedEntityData.defineId(QueenFireballEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FLICKER_UNTIL = SynchedEntityData.defineId(QueenFireballEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> DEFLECTABLE = SynchedEntityData.defineId(QueenFireballEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DEFLECTED = SynchedEntityData.defineId(QueenFireballEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(QueenFireballEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation BURN = RawAnimation.begin().thenLoop("idle");
    private static final int MAX_LIFE_TICKS = 20 * 60;
    private static final int LINGER_TICKS = 100;
    private static final int RETURN_TICKS = 100;
    private static final double RETURN_SPEED = 1.4D;
    private static final double OWNER_REACH = 1.5D;
    private static final float RETURN_DAMAGE = 0.06F;
    private static final long NEVER = Long.MIN_VALUE;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private MotionPath path;
    @Nullable
    private LivingEntity owner;
    @Nullable
    private Entity attacker;
    private int returning;

    public QueenFireballEntity(EntityType<? extends QueenFireballEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    public static QueenFireballEntity launch(ServerLevel level, @Nullable LivingEntity owner, MotionPath path, float size) {
        QueenFireballEntity fireball = new QueenFireballEntity(AntarchyObjects.QUEEN_FIREBALL.get(), level);
        fireball.owner = owner;
        fireball.path = path;
        fireball.entityData.set(PATH, path.save());
        fireball.entityData.set(SIZE, size);
        fireball.place(path.at(level.getGameTime()));
        level.addFreshEntity(fireball);
        return fireball;
    }

    public void flicker(long from, long until) {
        this.entityData.set(FLICKER_FROM, from);
        this.entityData.set(FLICKER_UNTIL, until);
    }

    public boolean flickering(double time) {
        return time >= this.entityData.get(FLICKER_FROM) && time < this.entityData.get(FLICKER_UNTIL);
    }

    public void setDeflectable(boolean deflectable) {
        this.entityData.set(DEFLECTABLE, deflectable);
    }

    public boolean deflected() {
        return this.entityData.get(DEFLECTED);
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    @Nullable
    public Vec3 placeAt(double time) {
        return this.deflected() || this.path == null ? null : this.path.at(time);
    }

    public void burst() {
        if (this.isRemoved() || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        double spread = 0.4D * this.size();
        Vec3 center = this.center();
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 2, spread, spread, spread, 0.0D);
        level.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.CRIT), center.x, center.y, center.z, 16, spread, spread, spread, 0.5D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y, center.z, 8, spread, spread, spread, 0.05D);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE,
                1.2F, 1.1F + this.random.nextFloat() * 0.2F);
        this.discard();
    }

    private void deflect(Entity by) {
        this.attacker = by;
        this.returning = 0;
        this.entityData.set(DEFLECTED, true);
        this.playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 1.4F);
    }

    @Override
    public void tick() {
        long now = BossClock.now(this.level());
        if (this.level().isClientSide) {
            Vec3 place = this.placeAt(now);
            if (place != null) {
                this.place(place);
            }
            return;
        }
        if (this.deflected()) {
            this.fly();
            return;
        }
        boolean lingered = this.path == null || now > this.path.endTime() + LINGER_TICKS;
        if (lingered || this.tickCount > MAX_LIFE_TICKS) {
            this.discard();
            return;
        }
        this.place(this.path.at(now));
    }

    private void place(Vec3 center) {
        this.setPos(center.x, center.y - HALF_HEIGHT, center.z);
    }

    public Vec3 center() {
        return this.position().add(0.0D, HALF_HEIGHT, 0.0D);
    }

    private void fly() {
        if (this.owner == null || this.owner.isRemoved() || !this.owner.isAlive() || ++this.returning > RETURN_TICKS) {
            this.burst();
            return;
        }
        Vec3 target = this.owner.getBoundingBox().getCenter();
        Vec3 offset = target.subtract(this.center());
        double distance = offset.length();
        if (distance <= RETURN_SPEED * OWNER_REACH || this.owner.getBoundingBox().inflate(OWNER_REACH).contains(this.center())) {
            Entity by = this.attacker != null ? this.attacker : this;
            this.owner.hurt(this.damageSources().indirectMagic(this, by), this.owner.getMaxHealth() * RETURN_DAMAGE);
            this.burst();
            return;
        }
        Vec3 step = offset.scale(RETURN_SPEED / distance);
        this.setDeltaMovement(step);
        this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isRemoved() || !this.entityData.get(DEFLECTABLE) || this.deflected()) {
            return false;
        }
        if (!(source.getEntity() instanceof Player player)) {
            return false;
        }
        this.deflect(player);
        return true;
    }

    @Override
    public boolean isPickable() {
        return this.entityData.get(DEFLECTABLE) && !this.deflected() && !this.isRemoved();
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
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PATH.equals(key) && this.level().isClientSide) {
            this.path = MotionPath.load(this.entityData.get(PATH));
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (this.deflected()) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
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
        builder.define(PATH, new CompoundTag());
        builder.define(SIZE, 1.0F);
        builder.define(FLICKER_FROM, NEVER);
        builder.define(FLICKER_UNTIL, NEVER);
        builder.define(DEFLECTABLE, false);
        builder.define(DEFLECTED, false);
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
        controllers.add(new AnimationController<>(this, "burn", 0, state -> state.setAndContinue(BURN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
