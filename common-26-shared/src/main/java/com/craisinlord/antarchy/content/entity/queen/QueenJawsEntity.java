package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class QueenJawsEntity extends QueenPropEntity implements GeoEntity, GlimmerEcho {
    public static final int SHOWN_TICKS = 10;
    private static final EntityDataAccessor<Long> SNAP = SynchedEntityData.defineId(QueenJawsEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(QueenJawsEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> UPSIDE_DOWN = SynchedEntityData.defineId(QueenJawsEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int MAX_LIFE_TICKS = 20 * 30;
    private static final double SNAP_CLIP_TICK = 10.0D;
    private static final double MOUTH_UP = 2.1D;
    private static final RawAnimation BITE = RawAnimation.begin().thenPlayAndHold("bite");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private boolean snapped;

    public QueenJawsEntity(EntityType<? extends QueenJawsEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static QueenJawsEntity snap(ServerLevel level, Vec3 at, double facing, long snapTick) {
        QueenJawsEntity jaws = new QueenJawsEntity(AntarchyObjects.QUEEN_JAWS.get(), level);
        jaws.setPos(at.x, at.y, at.z);
        jaws.entityData.set(SNAP, snapTick);
        jaws.entityData.set(FACING, (float) facing);
        level.addFreshEntity(jaws);
        return jaws;
    }

    public void setUpsideDown(boolean upsideDown) {
        this.entityData.set(UPSIDE_DOWN, upsideDown);
    }

    public boolean upsideDown() {
        return this.entityData.get(UPSIDE_DOWN);
    }

    public long snapTick() {
        return this.entityData.get(SNAP);
    }

    public double facing() {
        return this.entityData.get(FACING);
    }

    public boolean shown(double time) {
        return time >= this.snapTick() - SHOWN_TICKS && time <= this.snapTick() + SHOWN_TICKS;
    }

    public double clipTick(double time) {
        return time - this.snapTick() + SNAP_CLIP_TICK;
    }

    @Override
    public void tick() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        if (!this.snapped && now >= this.snapTick()) {
            this.snapped = true;
            double up = this.upsideDown() ? -MOUTH_UP : MOUTH_UP;
            level.playSound(null, this.getX(), this.getY() + up, this.getZ(), AntarchySoundEvents.NIGHTMARE_BITE.get(), SoundSource.HOSTILE,
                    1.4F, 0.86F + this.random.nextFloat() * 0.1F);
            level.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.CRIT), this.getX(), this.getY() + up, this.getZ(), 14, 0.8D, 0.6D, 0.8D, 0.35D);
        }
        if (now > this.snapTick() + SHOWN_TICKS || this.tickCount > MAX_LIFE_TICKS) {
            this.discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SNAP, 0L);
        builder.define(FACING, 0.0F);
        builder.define(UPSIDE_DOWN, false);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<QueenJawsEntity>("bite", 0, state -> {
            PlayState playing = state.setAndContinue(BITE);
            QueenAnimationController.seek(state.controller(), this.clipTick(BossClock.renderTime(state.renderState().getPartialTick())) / 20.0D);
            return playing;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
