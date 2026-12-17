package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** A beam out of one of his mouths, from the first spark of its charge until it has faded. */
public class KingBeamEntity extends KingProp {
    private static final double GROW_TICKS = 2.0D;
    private static final double FADE_TICKS = 3.0D;
    private static final double SPLASH = 6.0D;
    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(KingBeamEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> TO = SynchedEntityData.defineId(KingBeamEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> HALF = SynchedEntityData.defineId(KingBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> HEAD = SynchedEntityData.defineId(KingBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> KING = SynchedEntityData.defineId(KingBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> BEGAN = SynchedEntityData.defineId(KingBeamEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FIRES = SynchedEntityData.defineId(KingBeamEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> UNTIL = SynchedEntityData.defineId(KingBeamEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(KingBeamEntity.class, EntityDataSerializers.BOOLEAN);
    private Vec3 start = Vec3.ZERO;
    private Vec3 startBefore = Vec3.ZERO;
    private Vec3 end = Vec3.ZERO;
    private Vec3 endBefore = Vec3.ZERO;
    private boolean placed;

    public KingBeamEntity(EntityType<? extends KingBeamEntity> type, Level level) {
        super(type, level);
    }

    static KingBeamEntity charge(ServerLevel level, KingEntity king, KingHead head, Vec3 from, Vec3 to, double half, long fires, long until) {
        KingBeamEntity beam = new KingBeamEntity(AntarchyObjects.KING_BEAM.get(), level);
        beam.entityData.set(HEAD, head.ordinal());
        beam.entityData.set(KING, king.getId());
        beam.entityData.set(HALF, (float) half);
        beam.entityData.set(BEGAN, level.getGameTime());
        beam.entityData.set(FIRES, fires);
        beam.entityData.set(UNTIL, until);
        beam.entityData.set(GLIMMER, king.isGlimmerEcho());
        beam.setPos(from);
        beam.aim(from, to);
        level.addFreshEntity(beam);
        return beam;
    }

    final void aim(Vec3 from, Vec3 to) {
        this.entityData.set(FROM, from.subtract(this.position()).toVector3f());
        this.entityData.set(TO, to.subtract(this.position()).toVector3f());
    }

    void fade() {
        this.entityData.set(UNTIL, Math.min(this.entityData.get(UNTIL), this.level().getGameTime()));
    }

    public KingHead head() {
        return KingHead.byId(this.entityData.get(HEAD));
    }

    public boolean glimmer() {
        return this.entityData.get(GLIMMER);
    }

    @Nullable
    public KingEntity king() {
        return this.level().getEntity(this.entityData.get(KING)) instanceof KingEntity king ? king : null;
    }

    public float half() {
        return this.entityData.get(HALF);
    }

    public double began() {
        return this.entityData.get(BEGAN);
    }

    public double fires() {
        return this.entityData.get(FIRES);
    }

    public boolean over(double time) {
        return time >= this.entityData.get(UNTIL);
    }

    public Vec3 from(float partialTick) {
        return this.position().add(this.placed ? this.startBefore.lerp(this.start, partialTick) : new Vec3(this.entityData.get(FROM)));
    }

    public Vec3 to(float partialTick) {
        return this.position().add(this.placed ? this.endBefore.lerp(this.end, partialTick) : new Vec3(this.entityData.get(TO)));
    }

    public float width(double time) {
        double grown = Mth.clamp((time - this.fires()) / GROW_TICKS, 0.0D, 1.0D);
        double left = Mth.clamp(1.0D - (time - this.entityData.get(UNTIL)) / FADE_TICKS, 0.0D, 1.0D);
        return (float) Math.min(grown, left);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            return;
        }
        Vec3 from = new Vec3(this.entityData.get(FROM));
        Vec3 to = new Vec3(this.entityData.get(TO));
        this.startBefore = this.placed ? this.start : from;
        this.endBefore = this.placed ? this.end : to;
        this.start = from;
        this.end = to;
        this.placed = true;
        KingEntity king = this.king();
        if (king != null) {
            king.gaze().fires(this);
        }
        double now = this.level().getGameTime();
        if (this.head() == KingHead.ICE && !this.glimmer() && now >= this.fires() && !this.over(now)) {
            Vec3 at = this.from(1.0F).lerp(this.to(1.0F), 0.1D + this.random.nextDouble() * 0.9D);
            this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y, at.z,
                    this.random.nextGaussian() * 0.2D, 0.3D, this.random.nextGaussian() * 0.2D);
        }
    }

    @Override
    protected boolean finished(long now) {
        return now >= this.entityData.get(UNTIL) + FADE_TICKS;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(this.from(1.0F), this.to(1.0F)).inflate(SPLASH);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FROM, new Vector3f());
        builder.define(TO, new Vector3f());
        builder.define(HALF, 1.0F);
        builder.define(HEAD, 0);
        builder.define(KING, -1);
        builder.define(BEGAN, 0L);
        builder.define(FIRES, 0L);
        builder.define(UNTIL, FOREVER);
        builder.define(GLIMMER, false);
    }
}
