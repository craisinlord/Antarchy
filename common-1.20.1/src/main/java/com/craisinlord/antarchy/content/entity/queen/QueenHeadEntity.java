package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class QueenHeadEntity extends QueenPropEntity implements GeoEntity {
    private static final EntityDataAccessor<Integer> HEAD = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> REST = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> UPSIDE_DOWN = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FALL_TICKS = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.FLOAT);
    private static final double GRAVITY = 30.0D / (20.0D * 20.0D);
    private static final float MIN_FALL_TICKS = 4.0F;
    private static final int QUEEN_CHECK_TICKS = 20;
    private static final int QUEEN_MISSING_LIMIT_TICKS = 600;
    private static final double QUEEN_SEARCH = 128.0D;
    private static final double CRASH_SPREAD = 3.0D;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private boolean landed;
    private int queenMissingTicks;

    public QueenHeadEntity(EntityType<? extends QueenHeadEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    public static QueenHeadEntity fall(ServerLevel level, QueenHead head, Vec3 from, Vec3 rest, float yaw, float scale, boolean upsideDown, boolean glimmer) {
        QueenHeadEntity piece = new QueenHeadEntity(AntarchyObjects.QUEEN_HEAD.get(), level);
        double height = Math.abs(from.y - rest.y);
        piece.entityData.set(HEAD, head.ordinal());
        piece.entityData.set(FROM, from.toVector3f());
        piece.entityData.set(REST, rest.toVector3f());
        piece.entityData.set(YAW, yaw);
        piece.entityData.set(SCALE, scale);
        piece.entityData.set(UPSIDE_DOWN, upsideDown);
        piece.setGlimmerEcho(glimmer);
        piece.entityData.set(START, level.getGameTime());
        piece.entityData.set(FALL_TICKS, Math.max(MIN_FALL_TICKS, (float) Math.sqrt(2.0D * height / GRAVITY)));
        piece.setPos(from.x, from.y, from.z);
        level.addFreshEntity(piece);
        return piece;
    }

    public QueenHead head() {
        return QueenHead.byId(this.entityData.get(HEAD));
    }

    public float yaw() {
        return this.entityData.get(YAW);
    }

    public float scale() {
        return this.entityData.get(SCALE);
    }

    public boolean upsideDown() {
        return this.entityData.get(UPSIDE_DOWN);
    }

    public boolean glimmer() {
        return this.isGlimmerEcho();
    }

    public float fallen(double time) {
        return Mth.clamp((float) ((time - this.entityData.get(START)) / this.entityData.get(FALL_TICKS)), 0.0F, 1.0F);
    }

    public double landedFor(double time) {
        return Math.max(0.0D, time - this.entityData.get(START) - this.entityData.get(FALL_TICKS));
    }

    public Vec3 placeAt(double time) {
        Vec3 from = new Vec3(this.entityData.get(FROM));
        Vec3 rest = new Vec3(this.entityData.get(REST));
        double fraction = this.fallen(time);
        return new Vec3(Mth.lerp(fraction, from.x, rest.x), Mth.lerp(fraction * fraction, from.y, rest.y), Mth.lerp(fraction, from.z, rest.z));
    }

    @Override
    public void tick() {
        double now = BossClock.now(this.level());
        Vec3 place = this.placeAt(now);
        this.setPos(place.x, place.y, place.z);
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (!this.landed && this.fallen(now) >= 1.0F) {
            this.landed = true;
            this.crash(level, place);
        }
        if (this.tickCount % QUEEN_CHECK_TICKS == 0) {
            boolean queenNear = !level.getEntitiesOfClass(QueenEntity.class, new AABB(place, place).inflate(QUEEN_SEARCH)).isEmpty();
            this.queenMissingTicks = queenNear ? 0 : this.queenMissingTicks + QUEEN_CHECK_TICKS;
            if (this.queenMissingTicks >= QUEEN_MISSING_LIMIT_TICKS) {
                this.discard();
            }
        }
    }

    private void crash(ServerLevel level, Vec3 at) {
        BlockState floor = level.getBlockState(BlockPos.containing(at.add(0.0D, this.upsideDown() ? 0.5D : -0.5D, 0.0D)));
        double up = this.upsideDown() ? -1.0D : 1.0D;
        if (!floor.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + up * 0.3D, at.z, 160,
                    CRASH_SPREAD, 0.4D, CRASH_SPREAD, 0.2D);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + up, at.z, 6, CRASH_SPREAD, 0.6D, CRASH_SPREAD, 0.0D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + up, at.z, 40, CRASH_SPREAD, 0.8D, CRASH_SPREAD, 0.04D);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y + up, at.z, 30, CRASH_SPREAD * 0.6D, 0.6D, CRASH_SPREAD * 0.6D, 0.5D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.5F, 0.55F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(HEAD, 0);
        this.entityData.define(FROM, new Vector3f());
        this.entityData.define(REST, new Vector3f());
        this.entityData.define(YAW, 0.0F);
        this.entityData.define(SCALE, 1.0F);
        this.entityData.define(UPSIDE_DOWN, false);
        this.entityData.define(START, 0L);
        this.entityData.define(FALL_TICKS, MIN_FALL_TICKS);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
