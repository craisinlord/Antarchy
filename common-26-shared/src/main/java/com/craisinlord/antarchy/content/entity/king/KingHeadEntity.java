package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.joml.Vector3fc;

public class KingHeadEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> HEAD = SynchedEntityData.defineId(KingHeadEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3fc> FROM = SynchedEntityData.defineId(KingHeadEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> REST = SynchedEntityData.defineId(KingHeadEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(KingHeadEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(KingHeadEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(KingHeadEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FALL_TICKS = SynchedEntityData.defineId(KingHeadEntity.class, EntityDataSerializers.FLOAT);
    private static final double GRAVITY = 30.0D / (20.0D * 20.0D);
    private static final float MIN_FALL_TICKS = 4.0F;
    private static final int KING_CHECK_TICKS = 20;
    private static final int KING_MISSING_LIMIT_TICKS = 600;
    private static final double KING_SEARCH = 128.0D;
    private static final double CRASH_SPREAD = 3.0D;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private boolean landed;
    private int kingMissingTicks;
    @Nullable
    private UUID kingId;
    @Nullable
    private KingEntity king;

    public KingHeadEntity(EntityType<? extends KingHeadEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static KingHeadEntity fall(ServerLevel level, KingEntity king, KingHead head, Vec3 from, Vec3 rest, float yaw, boolean glimmer) {
        KingHeadEntity piece = new KingHeadEntity(AntarchyObjects.KING_HEAD.get(), level);
        piece.kingId = king.getUUID();
        piece.king = king;
        double height = Math.abs(from.y - rest.y);
        piece.entityData.set(HEAD, head.ordinal());
        piece.entityData.set(FROM, from.toVector3f());
        piece.entityData.set(REST, rest.toVector3f());
        piece.entityData.set(YAW, yaw);
        piece.entityData.set(GLIMMER, glimmer);
        piece.entityData.set(START, level.getGameTime());
        piece.entityData.set(FALL_TICKS, Math.max(MIN_FALL_TICKS, (float) Math.sqrt(2.0D * height / GRAVITY)));
        piece.setPos(from.x, from.y, from.z);
        level.addFreshEntity(piece);
        return piece;
    }

    public KingHead head() {
        return KingHead.byId(this.entityData.get(HEAD));
    }

    public float yaw() {
        return this.entityData.get(YAW);
    }

    public boolean glimmer() {
        return this.entityData.get(GLIMMER);
    }

    public float fallen(double time) {
        return Math.clamp((float) ((time - this.entityData.get(START)) / this.entityData.get(FALL_TICKS)), 0.0F, 1.0F);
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
        if (this.tickCount % KING_CHECK_TICKS == 0) {
            boolean kingNear = this.kingNear(level, place);
            this.kingMissingTicks = kingNear ? 0 : this.kingMissingTicks + KING_CHECK_TICKS;
            if (this.kingMissingTicks >= KING_MISSING_LIMIT_TICKS) {
                this.discard();
            }
        }
    }

    private boolean kingNear(ServerLevel level, Vec3 place) {
        if (this.kingId == null) {
            return !level.getEntitiesOfClass(KingEntity.class, new AABB(place, place).inflate(KING_SEARCH)).isEmpty();
        }
        KingEntity king = this.king;
        if (king == null || king.isRemoved()) {
            king = level.getEntity(this.kingId) instanceof KingEntity found ? found : null;
            this.king = king;
        }
        return king != null && !king.isRemoved() && Math.abs(king.getX() - place.x) <= KING_SEARCH
                && Math.abs(king.getY() - place.y) <= KING_SEARCH && Math.abs(king.getZ() - place.z) <= KING_SEARCH;
    }

    private void crash(ServerLevel level, Vec3 at) {
        BlockState floor = level.getBlockState(BlockPos.containing(at.add(0.0D, -0.5D, 0.0D)));
        if (!floor.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x, at.y + 0.3D, at.z, 160,
                    CRASH_SPREAD, 0.4D, CRASH_SPREAD, 0.2D);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 1.0D, at.z, 6, CRASH_SPREAD, 0.6D, CRASH_SPREAD, 0.0D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1.0D, at.z, 40, CRASH_SPREAD, 0.8D, CRASH_SPREAD, 0.04D);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 1.0D, at.z, 30, CRASH_SPREAD * 0.6D, 0.6D, CRASH_SPREAD * 0.6D, 0.5D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.5F, 0.55F);
        level.playSound(null, at.x, at.y, at.z, BlockSounds.vanilla("block.deepslate.break"), SoundSource.HOSTILE, 3.0F, 0.5F);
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
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HEAD, 0);
        builder.define(FROM, new Vector3f());
        builder.define(REST, new Vector3f());
        builder.define(YAW, 0.0F);
        builder.define(GLIMMER, false);
        builder.define(START, 0L);
        builder.define(FALL_TICKS, MIN_FALL_TICKS);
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
