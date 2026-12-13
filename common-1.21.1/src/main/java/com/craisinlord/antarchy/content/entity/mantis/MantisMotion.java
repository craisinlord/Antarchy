package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class MantisMotion {
    private static final double SINK_STEP = 0.08D;
    private static final double DEEPEST_SINK = 1.0D;
    private static final double FALL_STEP = 0.7D;
    private static final double RISE_STEP = 0.9D;
    private static final double SAMPLE_RISE = 1.1D;
    private static final double SAMPLE_DROP = 2.5D;
    private static final double SNAP_DISTANCE_SQR = 9.0D;
    private static final double SNAP_HEIGHT = 6.0D;
    private static final double MISSED_DISTANCE_SQR = 20.0D;
    private static final double NUDGE_STEP = 0.5D;
    private static final int NUDGE_RINGS = 8;
    private static final double STRIDE = 0.035D;
    private static final double TURN_STRIDE = 0.02D;
    private static final double STRIDE_TICKS_PER_BLOCK = 7.7D;
    private static final double BACKWARD = -0.3D;

    private final MantisEntity mantis;
    @Nullable
    private MantisPath path;
    @Nullable
    private Vec3 skipped;
    private double groundY;
    private double sink;
    private double sinkO;
    private double stride;
    private double phase;
    private double phaseO;

    public MantisMotion(MantisEntity mantis) {
        this.mantis = mantis;
    }

    public boolean aloft() {
        return this.path != null && !this.path.hugsGround();
    }

    public void follow(MantisPath next) {
        if (this.path == null) {
            this.groundY = this.mantis.getY() + this.sink;
            this.sink = 0.0D;
            this.sinkO = 0.0D;
        } else if (!this.path.hugsGround()) {
            this.groundY = this.mantis.getY();
        }
        this.path = next;
        this.mantis.noPhysics = true;
    }

    public void stop() {
        if (this.path == null) {
            return;
        }
        boolean grounded = this.path.hugsGround();
        Vec3 there = this.path.at(BossClock.now(this.mantis.level()));
        this.path = null;
        this.mantis.noPhysics = false;
        Vec3 at = grounded ? new Vec3(there.x, this.mantis.getY(), there.z) : there;
        double footing = this.highestFooting(at);
        this.mantis.setPos(this.clearOfWalls(new Vec3(at.x, grounded ? footing : Math.max(at.y, footing), at.z)));
        this.mantis.setDeltaMovement(Vec3.ZERO);
        this.mantis.setOnGround(grounded);
        this.mantis.clearPath();
    }

    public void appearAt(Vec3 at) {
        this.mantis.setPos(at);
        this.groundY = at.y;
        this.path = standing(BossClock.now(this.mantis.level()), at);
        this.mantis.noPhysics = true;
        this.mantis.follow(this.path);
    }

    public void receive(@Nullable MantisPath received) {
        if (received != null) {
            this.follow(received);
            Vec3 there = received.at(BossClock.now(this.mantis.level()));
            if (Mth.square(there.x - this.mantis.getX()) + Mth.square(there.z - this.mantis.getZ()) > SNAP_DISTANCE_SQR
                    || !received.hugsGround() && Math.abs(there.y - this.mantis.getY()) > SNAP_HEIGHT) {
                double y = received.hugsGround() ? this.ground(there, this.mantis.getY(), 4.0D, 4.0D) : there.y;
                this.groundY = y;
                this.mantis.setPos(there.x, y, there.z);
                this.mantis.setOldPosAndRot();
            }
            return;
        }
        if (this.path == null) {
            return;
        }
        this.path = null;
        this.mantis.noPhysics = false;
        double before = this.mantis.getY();
        boolean strayed = this.skipped != null && this.skipped.distanceToSqr(this.mantis.position()) > MISSED_DISTANCE_SQR;
        Vec3 at = strayed ? this.skipped : this.mantis.position();
        double footing = Math.max(at.y, this.highestFooting(at));
        this.mantis.setPos(this.clearOfWalls(new Vec3(at.x, footing, at.z)));
        this.mantis.setOldPosAndRot();
        this.sink = Mth.clamp(before - footing, -DEEPEST_SINK, 0.0D);
        this.sinkO = this.sink;
        this.skipped = null;
    }

    public boolean skipServerPosition(double x, double y, double z) {
        if (this.path == null) {
            return false;
        }
        this.skipped = new Vec3(x, y, z);
        return true;
    }

    public double swingFacing() {
        return this.path == null || !this.path.swings() ? Double.NaN : this.path.angle(BossClock.now(this.mantis.level())) + Math.PI;
    }

    public void catchUp() {
        if (this.path != null) {
            Vec3 at = this.path.at(BossClock.now(this.mantis.level()));
            this.mantis.setPos(at.x, this.path.hugsGround() ? this.mantis.getY() : at.y, at.z);
        }
    }

    public void tick() {
        Level level = this.mantis.level();
        if (this.path != null) {
            Vec3 at = this.path.at(BossClock.now(level));
            if (this.path.hugsGround()) {
                double ground = this.ground(at, this.groundY, SAMPLE_RISE, SAMPLE_DROP);
                this.groundY += Mth.clamp(ground - this.groundY, -FALL_STEP, RISE_STEP);
                this.mantis.setPos(at.x, this.groundY + at.y, at.z);
            } else {
                this.mantis.setPos(at);
            }
            this.mantis.setDeltaMovement(Vec3.ZERO);
            this.mantis.setOnGround(this.path.hugsGround() && at.y < 0.1D);
        }
        if (level.isClientSide && this.posed()) {
            this.tickPose();
        }
    }

    private boolean posed() {
        return this.mantis.getClass() != MantisEntity.class || this.mantis.hasAlpha() || this.mantis.isActing() || this.path != null;
    }

    private void tickPose() {
        this.sinkO = this.sink;
        double wanted = 0.0D;
        if (this.path == null && this.mantis.onGround() && !this.mantis.isVehicle() && GravityApi.getGravityDirection(this.mantis) == GravityDirection.DOWN) {
            double y = this.mantis.getY();
            wanted = Mth.clamp(this.ground(this.mantis.position(), y, 0.1D, DEEPEST_SINK) - y, -DEEPEST_SINK, 0.0D);
        }
        this.sink += Mth.clamp(wanted - this.sink, -SINK_STEP, SINK_STEP);

        double moved = Math.hypot(this.mantis.getX() - this.mantis.xo, this.mantis.getZ() - this.mantis.zo);
        double turned = Math.abs(Mth.wrapDegrees(this.mantis.yBodyRot - this.mantis.yBodyRotO));
        this.stride = this.stride * 0.6D + (moved + turned * TURN_STRIDE) * 0.4D;

        double yaw = Math.toRadians(this.mantis.yBodyRot);
        double ahead = (this.mantis.getZ() - this.mantis.zo) * Math.cos(yaw) - (this.mantis.getX() - this.mantis.xo) * Math.sin(yaw);
        double stepped = moved < 1.0D ? moved + turned * TURN_STRIDE : 0.0D;
        this.phaseO = this.phase;
        this.phase += (ahead < moved * BACKWARD ? -stepped : stepped) * STRIDE_TICKS_PER_BLOCK / this.mantis.modelShare();
    }

    public boolean striding() {
        return this.stride > STRIDE;
    }

    public double sink(float partialTick) {
        return Mth.lerp(partialTick, this.sinkO, this.sink);
    }

    public double phase(float partialTick) {
        return Mth.lerp(partialTick, this.phaseO, this.phase);
    }

    private double ground(Vec3 at, double reference, double rise, double drop) {
        double sum = 0.0D;
        int found = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                double height = GroundSurface.height(this.mantis.level(), Mth.floor(at.x + dx * 1.3D), Mth.floor(at.z + dz * 1.3D), reference);
                if (!Double.isNaN(height) && height <= reference + rise && height >= reference - drop) {
                    sum += height;
                    found++;
                }
            }
        }
        return found == 0 ? reference : sum / found;
    }

    private AABB boxAt(Vec3 at) {
        return this.mantis.getBoundingBox().move(at.subtract(this.mantis.position()));
    }

    private boolean fits(Vec3 at) {
        return this.mantis.level().noBlockCollision(this.mantis, this.boxAt(at).deflate(0.01D));
    }

    private Vec3 clearOfWalls(Vec3 at) {
        if (this.fits(at)) {
            return at;
        }
        for (int ring = 1; ring <= NUDGE_RINGS; ring++) {
            for (int turn = 0; turn < 16; turn++) {
                double angle = turn * Math.PI / 8.0D;
                Vec3 there = at.add(Math.sin(angle) * ring * NUDGE_STEP, 0.0D, Math.cos(angle) * ring * NUDGE_STEP);
                Vec3 spot = new Vec3(there.x, this.highestFooting(there), there.z);
                if (this.fits(spot) && this.openBetween(at, there, ring)) {
                    return spot;
                }
            }
        }
        return at;
    }

    private boolean openBetween(Vec3 from, Vec3 to, int steps) {
        for (int step = 0; step <= steps; step++) {
            Vec3 at = from.lerp(to, step / (double) steps);
            if (!GroundSurface.shape(this.mantis.level(), BlockPos.containing(at.x, at.y + 1.5D, at.z)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private double highestFooting(Vec3 at) {
        double highest = Double.NEGATIVE_INFINITY;
        AABB box = this.boxAt(at);
        for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++) {
            for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++) {
                double height = GroundSurface.height(this.mantis.level(), x, z, at.y);
                if (!Double.isNaN(height) && height <= at.y + SAMPLE_RISE) {
                    highest = Math.max(highest, height);
                }
            }
        }
        return highest == Double.NEGATIVE_INFINITY ? at.y : highest;
    }

    public static MantisPath standing(long now, Vec3 at) {
        return MantisPath.overGround(MotionPath.from(now, new Vec3(at.x, 0.0D, at.z)).build());
    }
}
