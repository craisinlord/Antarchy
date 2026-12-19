package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class KingHazardEntity extends KingProp {
    private static final double FADE_TICKS = 7.0D;
    private static final double TALL = 46.0D;
    private static final EntityDataAccessor<String> SHAPE = SynchedEntityData.defineId(KingHazardEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> COURT = SynchedEntityData.defineId(KingHazardEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(KingHazardEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> UNTIL = SynchedEntityData.defineId(KingHazardEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> KING = SynchedEntityData.defineId(KingHazardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(KingHazardEntity.class, EntityDataSerializers.BOOLEAN);
    private KingShape shape = new KingShape.Patch(false);
    private Vec3 court = Vec3.ZERO;

    public KingHazardEntity(EntityType<? extends KingHazardEntity> type, Level level) {
        super(type, level);
    }

    static KingHazardEntity show(ServerLevel level, KingEntity king, KingCourt court, Vec3 at, KingShape shape, long start) {
        KingHazardEntity shown = new KingHazardEntity(AntarchyObjects.KING_HAZARD.get(), level);
        shown.shape(shape);
        shown.court = court.centre();
        CompoundTag middle = new CompoundTag();
        middle.putDouble("X", shown.court.x);
        middle.putDouble("Y", shown.court.y);
        middle.putDouble("Z", shown.court.z);
        shown.entityData.set(COURT, BossSyncTags.encode(middle));
        shown.entityData.set(START, start);
        shown.entityData.set(UNTIL, start + Math.round(shape.lasts() * KingFight.TICKS));
        shown.entityData.set(KING, king.getId());
        shown.entityData.set(GLIMMER, king.isGlimmerEcho());
        shown.setPos(at);
        level.addFreshEntity(shown);
        return shown;
    }

    final void shape(KingShape shape) {
        this.shape = shape;
        this.entityData.set(SHAPE, BossSyncTags.encode(shape.save()));
    }

    void fade() {
        this.entityData.set(UNTIL, Math.min(this.entityData.get(UNTIL), this.level().getGameTime()));
    }

    public KingShape shape() {
        return this.shape;
    }

    public boolean glimmer() {
        return this.entityData.get(GLIMMER);
    }

    @Nullable
    public KingEntity king() {
        return this.level().getEntity(this.entityData.get(KING)) instanceof KingEntity king ? king : null;
    }

    public double age(double time) {
        return (time - this.entityData.get(START)) / KingFight.TICKS;
    }

    public float strength(double time) {
        return (float) Math.clamp(1.0D - (time - this.entityData.get(UNTIL)) / FADE_TICKS, 0.0D, 1.0D);
    }

    public Vec3 court() {
        return this.court;
    }

    public boolean onCourt(double x, double z) {
        return KingCourt.out(this.getX() + x - this.court.x, this.getZ() + z - this.court.z) < KingCourt.HALF;
    }

    @Override
    protected boolean finished(long now) {
        return now > this.entityData.get(UNTIL) + FADE_TICKS;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!this.level().isClientSide()) {
            return;
        }
        if (SHAPE.equals(key)) {
            this.shape = KingShape.load(BossSyncTags.decode(this.entityData.get(SHAPE)));
        } else if (COURT.equals(key)) {
            CompoundTag middle = BossSyncTags.decode(this.entityData.get(COURT));
            this.court = new Vec3(middle.getDoubleOr("X", 0.0D), middle.getDoubleOr("Y", 0.0D), middle.getDoubleOr("Z", 0.0D));
        }
    }

    public AABB getBoundingBoxForCulling() {
        return AABB.ofSize(this.court, KingCourt.HALF * 3.0D, 4.0D, KingCourt.HALF * 3.0D).expandTowards(0.0D, TALL, 0.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHAPE, "");
        builder.define(COURT, "");
        builder.define(START, 0L);
        builder.define(UNTIL, FOREVER);
        builder.define(KING, -1);
        builder.define(GLIMMER, false);
    }
}
