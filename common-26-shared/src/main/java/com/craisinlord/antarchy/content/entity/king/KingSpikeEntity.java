package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.BossClock;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public class KingSpikeEntity extends Entity implements GeoEntity {
    public static final int RISE_TICKS = 5;
    public static final int SINK_TICKS = 5;
    private static final EntityDataAccessor<Long> RISE = SynchedEntityData.defineId(KingSpikeEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> UNTIL = SynchedEntityData.defineId(KingSpikeEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> POST = SynchedEntityData.defineId(KingSpikeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(KingSpikeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(KingSpikeEntity.class, EntityDataSerializers.FLOAT);
    private static final int MAX_LIFE_TICKS = 20 * 120;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private boolean risen;
    @Nullable
    private KingEntity king;

    public KingSpikeEntity(EntityType<? extends KingSpikeEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static KingSpikeEntity spike(ServerLevel level, Vec3 at, long rise, int holdTicks, float size, boolean glimmer) {
        return make(level, at, rise, rise + RISE_TICKS + holdTicks, false, size, glimmer);
    }

    public static KingSpikeEntity post(ServerLevel level, Vec3 at, long rise, boolean glimmer, KingEntity king) {
        KingSpikeEntity post = make(level, at, rise, Long.MAX_VALUE / 4, true, 0.55F, glimmer);
        post.king = king;
        return post;
    }

    private static KingSpikeEntity make(ServerLevel level, Vec3 at, long rise, long until, boolean post, float size, boolean glimmer) {
        KingSpikeEntity spike = new KingSpikeEntity(AntarchyObjects.KING_SPIKE.get(), level);
        spike.entityData.set(RISE, rise);
        spike.entityData.set(UNTIL, until);
        spike.entityData.set(POST, post);
        spike.entityData.set(SIZE, size);
        spike.entityData.set(GLIMMER, glimmer);
        spike.setPos(at.x, at.y, at.z);
        spike.setYRot(level.getRandom().nextFloat() * 360.0F);
        level.addFreshEntity(spike);
        return spike;
    }

    public boolean post() {
        return this.entityData.get(POST);
    }

    public boolean glimmer() {
        return this.entityData.get(GLIMMER);
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    public float raised(double time) {
        double rise = this.entityData.get(RISE);
        double until = this.entityData.get(UNTIL);
        float up = (float) Math.clamp((time - rise) / RISE_TICKS, 0.0D, 1.0D);
        float down = (float) Math.clamp((time - until) / SINK_TICKS, 0.0D, 1.0D);
        return up * (1.0F - down);
    }

    public void shatter() {
        if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) {
            return;
        }
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL), this.getX(), this.getY() + 1.5D, this.getZ(), 18, 0.4D, 1.0D, 0.4D, 0.15D);
        level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.0D, this.getZ(), 6, 0.3D, 1.0D, 0.3D, 0.05D);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), BlockSounds.vanilla("block.glass.break"), SoundSource.HOSTILE, 1.2F, 1.3F);
        this.discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        long now = BossClock.now(level);
        if (!this.risen && now >= this.entityData.get(RISE)) {
            this.risen = true;
            if (!this.post()) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.5D, this.getZ(), 8, 0.5D, 0.4D, 0.5D, 0.04D);
            }
        }
        if (now >= this.entityData.get(UNTIL) + SINK_TICKS || !this.post() && this.tickCount > MAX_LIFE_TICKS || this.king != null && this.king.isRemoved()) {
            this.discard();
        }
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return EntityMotionSync.UNPUSHED;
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
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RISE, 0L);
        builder.define(UNTIL, 0L);
        builder.define(POST, false);
        builder.define(GLIMMER, false);
        builder.define(SIZE, 0.7F);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
