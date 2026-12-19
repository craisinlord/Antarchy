package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.entity.PendingSteps;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class KingCloudEntity extends KingProp {
    public static final double TALL = 1.0D;
    private static final int GATHER_TICKS = 6;
    private static final int FADE_TICKS = 10;
    private static final double SINKS = 0.5D;
    private static final double LONGEST_STEP = 2.5D;
    private static final int WISP_TICKS = 4;
    private static final EntityDataAccessor<String> MOTION = SynchedEntityData.defineId(KingCloudEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> BORN = SynchedEntityData.defineId(KingCloudEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> GONE = SynchedEntityData.defineId(KingCloudEntity.class, EntityDataSerializers.LONG);

    @Nullable
    private MotionPath path;

    public KingCloudEntity(EntityType<? extends KingCloudEntity> type, Level level) {
        super(type, level);
    }

    static boolean carries(Entity entity) {
        return entity.getVehicle() instanceof KingCloudEntity;
    }

    static void carry(ServerLevel level, Player player, MotionPath path) {
        KingCloudEntity cloud = new KingCloudEntity(AntarchyObjects.KING_CLOUD.get(), level);
        cloud.setPos(path.at(path.startTime()));
        cloud.entityData.set(BORN, level.getGameTime());
        cloud.follow(path);
        level.addFreshEntity(cloud);
        player.resetFallDistance();
        player.startRiding(cloud, true, true);
        level.playSound(null, cloud.getX(), cloud.getY(), cloud.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.NEUTRAL, 1.5F, 0.7F);
    }

    private static MotionPath down(ServerLevel level, Vec3 from) {
        double floor = Math.min(from.y, floorUnder(level, from));
        long ticks = Math.max(10L, Math.round((from.y - floor) / SINKS));
        return MotionPath.from(level.getGameTime(), from).to(ticks, new Vec3(from.x, floor, from.z), MotionPath.Ease.OUT).build();
    }

    private static double floorUnder(ServerLevel level, Vec3 from) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int x = Mth.floor(from.x);
        int z = Mth.floor(from.z);
        for (int y = Mth.floor(from.y); y > level.getMinY(); y--) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockState state = level.getBlockState(pos.set(x + dx, y, z + dz));
                    if (!state.getFluidState().isEmpty() || !state.getCollisionShape(level, pos).isEmpty()) {
                        return y + 1.0D;
                    }
                }
            }
        }
        return Math.min(from.y, level.getMinY());
    }

    private void follow(MotionPath path) {
        this.path = path;
        this.entityData.set(MOTION, BossSyncTags.encode(path.save()));
    }

    public float gathered(double time) {
        double grown = Math.clamp((time - this.entityData.get(BORN)) / GATHER_TICKS, 0.0D, 1.0D);
        double left = Math.clamp(1.0D - (time - this.entityData.get(GONE)) / FADE_TICKS, 0.0D, 1.0D);
        return (float) Math.min(grown, left);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isRemoved()) {
            return;
        }
        long now = BossClock.now(this.level());
        if (this.path != null) {
            this.setPos(this.path.at(now));
        }
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Entity rider = this.getFirstPassenger();
        if (rider != null) {
            rider.resetFallDistance();
            if (this.path == null) {
                this.follow(down(level, this.position()));
            }
            if (now % WISP_TICKS == 0) {
                level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 1, 0.8D, 0.1D, 0.8D, 0.0D);
            }
        }
        boolean arrived = this.path != null && now >= this.path.endTime();
        if (arrived && rider != null && this.getY() - floorUnder(level, this.position()) > LONGEST_STEP) {
            this.follow(down(level, this.position()));
            return;
        }
        if ((rider == null || arrived) && this.entityData.get(GONE) >= FOREVER) {
            this.ejectPassengers();
            this.entityData.set(GONE, now);
        }
    }

    @Override
    protected boolean finished(long now) {
        return now >= this.entityData.get(GONE) + FADE_TICKS;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MOTION.equals(key) && this.level().isClientSide()) {
            this.path = MotionPath.load(BossSyncTags.decode(this.entityData.get(MOTION)));
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return this.position().add(0.0D, TALL, 0.0D);
    }

    @Override
    public boolean saveAsPassenger(ValueOutput output) {
        return false;
    }

    @Override
    protected void followSteps() {
        if (this.path == null) {
            super.followSteps();
        } else {
            PendingSteps.take(this);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MOTION, "");
        builder.define(BORN, 0L);
        builder.define(GONE, FOREVER);
    }
}
