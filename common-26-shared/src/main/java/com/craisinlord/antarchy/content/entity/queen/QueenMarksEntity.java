package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.boss.ground.GroundMarkSource;
import com.craisinlord.anthology.boss.ground.GroundMarks;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class QueenMarksEntity extends QueenPropEntity implements GroundMarkSource {
    private static final EntityDataAccessor<String> MARKS = SynchedEntityData.defineId(QueenMarksEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DRAWN = SynchedEntityData.defineId(QueenMarksEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> UPSIDE_DOWN = SynchedEntityData.defineId(QueenMarksEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int LEFTOVER_CHECK_TICKS = 100;

    private List<GroundMark> marks = List.of();
    private List<GroundMark> drawn = List.of();

    public QueenMarksEntity(EntityType<? extends QueenMarksEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    static QueenMarksEntity place(ServerLevel level, Vec3 at, boolean upsideDown) {
        QueenMarksEntity entity = new QueenMarksEntity(AntarchyObjects.QUEEN_MARKS.get(), level);
        entity.setPos(at);
        entity.entityData.set(UPSIDE_DOWN, upsideDown);
        level.addFreshEntity(entity);
        return entity;
    }

    public List<GroundMark> drawn() {
        return this.drawn;
    }

    public boolean upsideDown() {
        return this.entityData.get(UPSIDE_DOWN);
    }

    void show(List<GroundMark> marks, List<GroundMark> drawn) {
        this.drawn = List.copyOf(drawn);
        this.entityData.set(DRAWN, BossSyncTags.encode(GroundMarks.save(drawn)));
        this.marks = List.copyOf(marks);
        this.entityData.set(MARKS, BossSyncTags.encode(GroundMarks.save(marks)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount % LEFTOVER_CHECK_TICKS == 0 && this.spent(this.marks) && this.spent(this.drawn)) {
            this.discard();
        }
    }

    private boolean spent(List<GroundMark> shown) {
        long now = this.level().getGameTime();
        return shown.stream().allMatch(mark -> mark.expired(now));
    }

    @Override
    public List<GroundMark> groundMarks() {
        return this.marks;
    }

    @Override
    public boolean marksGround(GroundMark mark, Level level, BlockPos floor) {
        return QueenStrike.onMarkedPlane(mark, floor.getY(), this.upsideDown());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MARKS, "");
        builder.define(DRAWN, "");
        builder.define(UPSIDE_DOWN, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (UPSIDE_DOWN.equals(key)) {
            Vec3 at = this.position();
            GravityApi.setGravityDirection(this, this.upsideDown() ? GravityDirection.UP : GravityDirection.DOWN, true);
            this.setPos(at);
        }
        if (this.level().isClientSide() && DRAWN.equals(key)) {
            this.drawn = GroundMarks.load(BossSyncTags.decode(this.entityData.get(DRAWN)));
        }
        if (this.level().isClientSide() && MARKS.equals(key)) {
            this.marks = GroundMarks.load(BossSyncTags.decode(this.entityData.get(MARKS)));
        }
    }
}
