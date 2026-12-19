package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.shake.CameraShakeSync;
import java.util.UUID;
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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class QueenHeadEntity extends QueenPropEntity implements GeoEntity {
    private static final EntityDataAccessor<Integer> HEAD = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> TOP = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> REST = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> UPSIDE_DOWN = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> RISE_TICKS = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HANG_TICKS = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LIMP = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> FALL_TICKS = SynchedEntityData.defineId(QueenHeadEntity.class, EntityDataSerializers.FLOAT);
    private static final double GRAVITY = 44.0D / (20.0D * 20.0D);
    private static final double RISE_TURN = 130.0D;
    private static final double HANG_TURN = 25.0D;
    private static final double BOUNCE = 0.7D;
    private static final double BOUNCE_TICKS = 8.0D;
    private static final double TOSS_HEIGHT = 5.0D;
    private static final int TOSS_RISE_TICKS = 8;
    private static final double LONG_DEAD_TICKS = 1000.0D;
    private static final float SHAKE_RADIUS = 64.0F;
    private static final float MIN_FALL_TICKS = 4.0F;
    private static final int QUEEN_MISSING_LIMIT_TICKS = 100;
    private static final double CRASH_SPREAD = 3.0D;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private boolean landed;
    private int queenMissingTicks;
    private boolean queenDying;
    @Nullable
    private UUID queenId;

    public QueenHeadEntity(EntityType<? extends QueenHeadEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    public static QueenHeadEntity fall(ServerLevel level, QueenEntity queen, QueenHead head, Vec3 from, Vec3 top, Vec3 rest, float yaw, int rise, int hang, int wait) {
        QueenHeadEntity piece = new QueenHeadEntity(AntarchyObjects.QUEEN_HEAD.get(), level);
        piece.queenId = queen.getUUID();
        piece.entityData.set(HEAD, head.ordinal());
        piece.entityData.set(YAW, yaw);
        piece.entityData.set(SCALE, queen.cageScale());
        piece.entityData.set(UPSIDE_DOWN, queen.upsideDown());
        piece.setGlimmerEcho(queen.isGlimmerEcho());
        piece.fly(level.getGameTime() + wait, from, top, rest, rise, hang);
        piece.setPos(from.x, from.y, from.z);
        level.addFreshEntity(piece);
        return piece;
    }

    private void fly(long start, Vec3 from, Vec3 top, Vec3 rest, int rise, int hang) {
        double height = Math.abs(top.y - rest.y);
        this.landed = false;
        this.entityData.set(FROM, from.toVector3f());
        this.entityData.set(TOP, top.toVector3f());
        this.entityData.set(REST, rest.toVector3f());
        this.entityData.set(START, start);
        this.entityData.set(RISE_TICKS, rise);
        this.entityData.set(HANG_TICKS, hang);
        this.entityData.set(FALL_TICKS, Math.max(MIN_FALL_TICKS, (float) Math.sqrt(2.0D * height / GRAVITY)));
    }

    private void toss(ServerLevel level, Vec3 from) {
        boolean under = this.upsideDown();
        Vec3 rest = HeadRest.near(level, from, under);
        Vec3 top = from.lerp(rest, 0.5D).add(0.0D, under ? -TOSS_HEIGHT : TOSS_HEIGHT, 0.0D);
        this.entityData.set(LIMP, true);
        this.fly(level.getGameTime(), from, top, rest, TOSS_RISE_TICKS, 0);
    }

    public void vanish() {
        if (this.isRemoved()) {
            return;
        }
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.POOF), this.getX(), this.getY() + (this.upsideDown() ? -1.0D : 1.0D), this.getZ(),
                    40, 3.0D, 0.8D, 3.0D, 0.04D);
        }
        this.discard();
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

    private double fallsAt() {
        return this.entityData.get(START) + this.entityData.get(RISE_TICKS) + this.entityData.get(HANG_TICKS);
    }

    private double landsAt() {
        return this.fallsAt() + this.entityData.get(FALL_TICKS);
    }

    private double dropped(double time) {
        return Mth.clamp((time - this.fallsAt()) / this.entityData.get(FALL_TICKS), 0.0D, 1.0D);
    }

    public boolean waiting(double time) {
        return time < this.entityData.get(START);
    }

    public float fallen(double time) {
        if (this.entityData.get(LIMP)) {
            return 1.0F;
        }
        double start = this.entityData.get(START);
        return Mth.clamp((float) ((time - start) / (this.landsAt() - start)), 0.0F, 1.0F);
    }

    public double landedFor(double time) {
        return this.entityData.get(LIMP) ? LONG_DEAD_TICKS : Math.max(0.0D, time - this.landsAt());
    }

    public float tumble(double time) {
        int rise = this.entityData.get(RISE_TICKS);
        int hang = this.entityData.get(HANG_TICKS);
        double since = time - this.entityData.get(START);
        double left = rise <= 0 ? 1.0D : 1.0D - Mth.clamp(since / rise, 0.0D, 1.0D);
        double hung = hang <= 0 ? 0.0D : Mth.clamp((since - rise) / hang, 0.0D, 1.0D);
        double before = RISE_TURN * (1.0D - left * left) + HANG_TURN * hung;
        return (float) (before + (360.0D - before) * this.dropped(time));
    }

    public Vec3 placeAt(double time) {
        Vec3 from = new Vec3(this.entityData.get(FROM));
        Vec3 top = new Vec3(this.entityData.get(TOP));
        Vec3 rest = new Vec3(this.entityData.get(REST));
        int rise = this.entityData.get(RISE_TICKS);
        double since = time - this.entityData.get(START);
        if (since < rise) {
            double left = 1.0D - Math.max(0.0D, since / rise);
            return from.lerp(top, 1.0D - left * left);
        }
        double dropped = this.dropped(time);
        double landed = time - this.landsAt();
        double bounce = landed <= 0.0D || landed >= BOUNCE_TICKS ? 0.0D : BOUNCE * Math.sin(Math.PI * landed / BOUNCE_TICKS);
        return new Vec3(Mth.lerp(dropped, top.x, rest.x), Mth.lerp(dropped * dropped, top.y, rest.y) + (this.upsideDown() ? -bounce : bounce),
                Mth.lerp(dropped, top.z, rest.z));
    }

    @Override
    public void tick() {
        double now = BossClock.now(this.level());
        Vec3 place = this.placeAt(now);
        this.setPos(place.x, place.y, place.z);
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (!this.landed && now >= this.landsAt()) {
            this.landed = true;
            this.crash(level, place);
        }
        if (this.landed && now >= this.landsAt() + BOUNCE_TICKS && HeadRest.lost(level, place, this.upsideDown())) {
            this.toss(level, place);
        }
        this.lookForQueen(level);
    }

    private void lookForQueen(ServerLevel level) {
        if (this.queenId != null && level.getEntity(this.queenId) instanceof QueenEntity queen) {
            this.queenMissingTicks = 0;
            this.queenDying = queen.isDeadOrDying();
            if (!queen.broken(this.head())) {
                this.vanish();
            }
            return;
        }
        if (this.queenDying || ++this.queenMissingTicks >= QUEEN_MISSING_LIMIT_TICKS) {
            this.vanish();
        }
    }

    private void crash(ServerLevel level, Vec3 at) {
        BlockState floor = level.getBlockState(BlockPos.containing(at.add(0.0D, this.upsideDown() ? 0.5D : -0.5D, 0.0D)));
        double up = this.upsideDown() ? -1.0D : 1.0D;
        if (!floor.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + up * 0.3D, at.z, 220,
                    CRASH_SPREAD, 0.4D, CRASH_SPREAD, 0.2D);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + up, at.z, 6, CRASH_SPREAD, 0.6D, CRASH_SPREAD, 0.0D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + up, at.z, 40, CRASH_SPREAD, 0.8D, CRASH_SPREAD, 0.04D);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y + up, at.z, 30, CRASH_SPREAD * 0.6D, 0.6D, CRASH_SPREAD * 0.6D, 0.5D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
        BossVfx.play(level, BossVfx.QUEEN_STOMP_DUST, at, this.scale(), this.upsideDown());
        CameraShakeSync.sendNearby(level, at, 1.1F, 16, SHAKE_RADIUS);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(HEAD, 0);
        this.entityData.define(FROM, new Vector3f());
        this.entityData.define(TOP, new Vector3f());
        this.entityData.define(REST, new Vector3f());
        this.entityData.define(RISE_TICKS, 0);
        this.entityData.define(HANG_TICKS, 0);
        this.entityData.define(LIMP, false);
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
